package com.nuvio.tv.core.watchfirst

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

// Access rules shared by the phone, PC and TV apps. No screen and no network here: keep the three copies equal.

data class WatchfirstDevice(val name: String, val kind: String, val lastSeen: Long, val current: Boolean)

/** What the owner granted: shown in "Conta" and used for the warnings before the end. */
data class WatchfirstAccessInfo(
    val startedAt: Long,
    /** null = no end date. */
    val expiresAt: Long?,
    val daysLeft: Int?,
    val trial: Boolean,
    val maxDevices: Int,
    val devices: List<WatchfirstDevice>,
    /** null, "pending" (asked, waiting for the owner) or "paid" (payment arrived, waiting for the owner). */
    val renewal: String?,
    val whatsapp: String,
)

/** A request this device sent. The proof is what lets only this device collect the answer. */
data class WatchfirstRequest(
    val id: String,
    val proof: String,
    val number: Int?,
    val email: String,
    val paid: Boolean = false,
    /** TV only: the code inside the QR code, while nobody filled in name and e-mail yet. */
    val pairUrl: String? = null,
)

/** What the entry screen shows while the person has no access. */
sealed interface WatchfirstGate {
    data class Form(val notice: String? = null) : WatchfirstGate
    data class Waiting(val request: WatchfirstRequest) : WatchfirstGate
    data object Denied : WatchfirstGate
    /** PC only: the saved session is being confirmed. */
    data class Checking(val offline: Boolean = false) : WatchfirstGate
    /** reason: "expired", "paused" or "blocked". The device stays connected and returns by itself. */
    data class Stopped(val reason: String, val access: WatchfirstAccessInfo? = null) : WatchfirstGate
}

internal const val WATCHFIRST_WHATSAPP = "https://wa.me/5513996115219"

/** Opens the owner's WhatsApp with the renewal message already written; the e-mail is how the request is found in the panel. */
internal fun watchfirstRenewalLink(whatsapp: String, email: String): String {
    val message = "Olá! Pedi a renovação do meu acesso WATCHFIRST." + if (email.isBlank()) "" else "\nMeu e-mail: " + email.trim()
    val text = message.encodeToByteArray().joinToString("") { byte ->
        val code = byte.toInt() and 0xFF
        val char = code.toChar()
        if (char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9') char.toString() else "%" + code.toString(16).uppercase().padStart(2, '0')
    }
    return whatsapp.substringBefore('?') + "?text=" + text
}

internal val WATCHFIRST_STOP_REASONS = setOf("expired", "paused", "blocked")
internal val WATCHFIRST_EMAIL = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")
private const val DAY_MS = 86_400_000L

internal fun JsonObject.textOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

internal fun JsonObject.flag(key: String): Boolean = (this[key] as? JsonPrimitive)?.booleanOrNull == true

internal fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull

internal fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull

/** Older servers do not send this block; the app then behaves as before. */
internal fun parseWatchfirstAccess(data: JsonObject?): WatchfirstAccessInfo? {
    val a = data?.get("access") as? JsonObject ?: return null
    return WatchfirstAccessInfo(
        startedAt = a.long("startedAt") ?: 0L,
        expiresAt = a.long("expiresAt"),
        daysLeft = a.int("daysLeft"),
        trial = a.flag("trial"),
        maxDevices = a.int("maxDevices") ?: 1,
        devices = (a["devices"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.map { d ->
            WatchfirstDevice(d.textOrNull("name") ?: "Aparelho", d.textOrNull("kind").orEmpty(), d.long("lastSeen") ?: 0L, d.flag("current"))
        },
        renewal = a.textOrNull("renewal"),
        whatsapp = a.textOrNull("whatsapp")?.takeIf { it.startsWith("https://wa.me/") } ?: WATCHFIRST_WHATSAPP,
    )
}

/**
 * Which warning (7, 2 or 1 day) is due now, or null. Someone who skipped day 7 still gets it on day 5. A short
 * access, such as a 3-day trial, does not open with a warning. [seen] is the key of the last one closed.
 */
internal fun watchfirstReminder(access: WatchfirstAccessInfo?, seen: String?): String? {
    val end = access?.expiresAt ?: return null
    val days = access.daysLeft ?: return null
    if (access.renewal != null || days < 1) return null
    val step = when {
        days == 1 -> 1
        days == 2 -> 2
        days <= 7 -> 7
        else -> return null
    }
    if (access.startedAt > 0 && end - access.startedAt <= step * DAY_MS) return null
    val key = "$end:$step"
    // Closing the 1-day warning also settles the earlier ones for the same end date.
    val last = seen?.split(":")?.takeIf { it.size == 2 && it[0] == end.toString() }?.get(1)?.toIntOrNull()
    return key.takeIf { last == null || step < last }
}

internal fun watchfirstDaysText(days: Int): String = if (days == 1) "Falta 1 dia" else "Faltam $days dias"

internal fun watchfirstPlanName(plan: String): String = if (plan == "max") "MAX" else "Básico"

/** "21 de janeiro de 2027", in Brazilian time (UTC-3 all year). */
internal fun watchfirstDate(epochMs: Long): String {
    val months = listOf("janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")
    // Civil date from the day count (Howard Hinnant's algorithm), so it works the same on every platform.
    val z = (epochMs - 3 * 3_600_000L).floorDiv(DAY_MS) + 719_468
    val era = z.floorDiv(146_097L)
    val doe = z - era * 146_097
    val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val day = doy - (153 * mp + 2) / 5 + 1
    val month = if (mp < 10) mp + 3 else mp - 9
    val year = yoe + era * 400 + if (month <= 2) 1 else 0
    return "$day de ${months[(month - 1).toInt()]} de $year"
}

internal fun watchfirstSeen(lastSeen: Long, now: Long): String {
    val minutes = (now - lastSeen) / 60_000
    return when {
        minutes < 3 -> "visto agora"
        minutes < 60 -> "visto há $minutes minutos"
        minutes < 120 -> "visto há 1 hora"
        minutes < 1440 -> "visto há ${minutes / 60} horas"
        minutes < 2880 -> "visto há 1 dia"
        else -> "visto há ${minutes / 1440} dias"
    }
}
