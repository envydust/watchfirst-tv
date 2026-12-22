package com.nuvio.tv.core.watchfirst

import com.nuvio.tv.domain.model.Addon
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.nuvio.tv.core.plugin.PluginManager
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.domain.repository.AddonRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Same service and origin the WATCHFIRST Windows and phone apps use. */
const val WATCHFIRST_ORIGIN = "https://membros.watchfirst.com.br"

private const val TAG = "WatchfirstAccess"
private const val LIFETIME = 253402300799000L
private const val PREFS = "watchfirst_access"
private const val KEY_TOKEN = "session_token"
private const val KEY_DEVICE = "device_id"
private const val KEY_NAME = "name"
private const val KEY_EMAIL = "email"
private const val KEY_PLAN = "plan"
private const val KEY_LIVE_ADDONS = "live_addons"
private const val KEY_FAVORITE_CHANNELS = "favorite_channels"
private const val KEY_REQUEST = "request"
private const val KEY_STOPPED = "stopped"
private const val KEY_REMINDER = "reminder"
private const val NO_ANSWER = "O serviço de acesso não respondeu. Tente novamente."
/** The plan is re-read when the app opens and then every 3 hours; sooner only when the access ends before that. */
private const val CHECK_INTERVAL_MS = 3 * 60 * 60 * 1000L
private val GATEWAY_URL = Regex("^https://[a-z0-9-]+\\.watchfirst\\.com\\.br/gateway/")
private val TOKEN_FORMAT = Regex("[a-f0-9]{48}")

data class WatchfirstMember(
    val id: String,
    val name: String,
    val plan: String,
    val expiresAt: Long,
    val lifetime: Boolean,
)

data class WatchfirstAddon(
    val id: String,
    val name: String,
    val kind: String,
    val content: String,
    val url: String,
)

data class WatchfirstAccessState(
    /** A session token exists on this device. Content is reachable only through it. */
    val granted: Boolean,
    val member: WatchfirstMember? = null,
    val addons: List<WatchfirstAddon> = emptyList(),
    /** What the entry screen shows while [granted] is false. */
    val gate: WatchfirstGate = WatchfirstGate.Form(),
    /** The open QR code beside the form, waiting for someone to fill it in on a phone. */
    val pairing: WatchfirstRequest? = null,
    /** Plan end, devices and renewal; null until the service answers. */
    val access: WatchfirstAccessInfo? = null,
    /** The 7, 2 or 1 day warning to show now, or null. */
    val reminder: String? = null,
    /** Last known plan ("basic" or "max"), kept on the device so it is known before the first check. */
    val plan: String = "",
    /** Gateway URLs of the addons the administrator marked as live TV (MAX only). */
    val liveAddonUrls: Set<String> = emptySet(),
) {
    /** The "TV ao vivo" section: MAX members only, as on the PC and phone. */
    val liveTvEnabled: Boolean get() = granted && plan == "max"
}

class WatchfirstAccessException(message: String) : Exception(message)

/**
 * The live-TV addons of the current plan, by URL key. Live channels belong only in the "TV ao vivo" section,
 * so Home, Search/Discover and the catalog settings leave these addons out (same rule as the PC and phone).
 */
object WatchfirstLiveTv {
    internal val keys = MutableStateFlow<Set<String>>(emptySet())
    val liveKeys: StateFlow<Set<String>> = keys.asStateFlow()
}

/** These addons without the live-TV ones. */
fun List<Addon>.withoutWatchfirstLiveTv(live: Set<String> = WatchfirstLiveTv.liveKeys.value): List<Addon> =
    if (live.isEmpty()) this else filterNot { watchfirstAddonUrlKey(it.baseUrl) in live }

/** Stored addon URLs may gain "/manifest.json", a slash or a query; compare them by this key. */
fun watchfirstAddonUrlKey(url: String): String =
    url.trim().substringBefore("#").substringBefore("?").trimEnd('/')
        .removeSuffix("/manifest.json").trimEnd('/').lowercase()

/**
 * WATCHFIRST access for the TV app, with the same rules as the Windows and phone apps: the person asks for
 * access (on the phone, through the QR code, or here with the remote) and waits; only the owner lets this TV
 * in. The service then returns a session token; the member's addons arrive as gateway URLs bound to that token
 * and are kept in sync with the active profile.
 */
@OptIn(FlowPreview::class)
@Singleton
class WatchfirstAccess @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val addonRepository: AddonRepository,
    private val pluginManager: PluginManager,
    private val profileManager: ProfileManager,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncLock = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(
        WatchfirstAccessState(
            granted = token() != null && prefs.getString(KEY_STOPPED, null) == null,
            gate = initialGate(),
            plan = prefs.getString(KEY_PLAN, null).orEmpty(),
            liveAddonUrls = prefs.getString(KEY_LIVE_ADDONS, null).toLineSet(),
        ),
    )
    val state: StateFlow<WatchfirstAccessState> = _state.asStateFlow()

    private fun publish(next: WatchfirstAccessState) {
        WatchfirstLiveTv.keys.value = next.liveAddonUrls.mapTo(HashSet(), ::watchfirstAddonUrlKey)
        _state.value = next
    }

    val savedName: String get() = prefs.getString(KEY_NAME, null).orEmpty()
    val savedEmail: String get() = prefs.getString(KEY_EMAIL, null).orEmpty()

    init {
        WatchfirstLiveTv.keys.value = _state.value.liveAddonUrls.mapTo(HashSet(), ::watchfirstAddonUrlKey)
        // Keep the active profile's addons in line with the plan whenever the plan or the profile changes.
        scope.launch {
            combine(_state, profileManager.activeProfileId) { access, profileId ->
                Triple(access.granted, access.addons, profileId)
            }
                .distinctUntilChanged()
                .debounce(800)
                .collect { syncContent() }
        }
    }

    fun isLiveAddon(baseUrl: String): Boolean {
        val live = _state.value.liveAddonUrls
        return live.isNotEmpty() && watchfirstAddonUrlKey(baseUrl) in live.mapTo(HashSet(), ::watchfirstAddonUrlKey)
    }

    fun loadFavoriteChannels(): Set<String> = prefs.getString(KEY_FAVORITE_CHANNELS, null).toLineSet()

    fun saveFavoriteChannels(keys: Set<String>) {
        prefs.edit().putString(KEY_FAVORITE_CHANNELS, keys.joinToString("\n").ifEmpty { null }).apply()
    }

    private fun initialGate(): WatchfirstGate {
        val stopped = prefs.getString(KEY_STOPPED, null)
        if (stopped != null && token() != null) return WatchfirstGate.Stopped(stopped)
        return loadRequest()?.let { WatchfirstGate.Waiting(it) } ?: WatchfirstGate.Form()
    }

    /** Sends the request typed with the remote. The answer arrives through [poll]. */
    suspend fun request(name: String, email: String) {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        prefs.edit().putString(KEY_NAME, cleanName).putString(KEY_EMAIL, cleanEmail).apply()
        val data = call(
            method = "POST",
            path = "/api/approval/request",
            body = buildJsonObject {
                put("v", 2)
                put("name", cleanName)
                put("email", cleanEmail)
                putDevice()
            },
        )
        val request = WatchfirstRequest(data.string("id"), data.string("proof"), data.int("number"), cleanEmail)
        if (request.id.isBlank() || request.proof.isBlank()) throw WatchfirstAccessException(NO_ANSWER)
        saveRequest(request)
        publish(WatchfirstAccessState(granted = false, gate = WatchfirstGate.Waiting(request)))
    }

    /** Opens the QR code shown beside the form. False when the service could not be reached. */
    suspend fun openPairing(): Boolean {
        val data = try {
            call("POST", "/api/approval/request", buildJsonObject { put("v", 2); put("pair", true); putDevice() })
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Exception) {
            return false
        }
        val pairing = WatchfirstRequest(data.string("id"), data.string("proof"), null, "", pairUrl = data.textOrNull("pairUrl"))
        if (pairing.id.isBlank() || pairing.proof.isBlank() || pairing.pairUrl == null) return false
        // The person may have sent the form with the remote in the meantime.
        if (!_state.value.granted && _state.value.gate is WatchfirstGate.Form) publish(_state.value.copy(pairing = pairing))
        return true
    }

    /**
     * One look at the open request or QR code. Returns false when the service could not be reached.
     * [onApproved] runs right before the app opens.
     */
    suspend fun poll(onApproved: () -> Unit): Boolean {
        val waiting = openRequest() ?: return true
        val data = try {
            call("POST", "/api/approval/poll", buildJsonObject { put("id", waiting.id); put("proof", waiting.proof) })
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: HttpFailure) {
            if (failure.status == 429 || failure.status >= 500) return false
            return endRequest(waiting, WatchfirstGate.Form(failure.message.takeIf { waiting.pairUrl == null }))
        } catch (failure: Exception) {
            return false
        }
        if (openRequest()?.id != waiting.id) return true
        when (data.string("status")) {
            "pairing" -> Unit
            "pending" -> {
                val next = waiting.copy(
                    number = data.int("number") ?: waiting.number,
                    email = data.textOrNull("email") ?: waiting.email,
                    paid = data.flag("paid"),
                    pairUrl = null,
                )
                if (next != waiting) {
                    keepIdentity(data)
                    saveRequest(next)
                    publish(WatchfirstAccessState(granted = false, gate = WatchfirstGate.Waiting(next)))
                }
            }
            "approved" -> {
                val token = data.string("token")
                if (!token.matches(TOKEN_FORMAT)) return false
                keepIdentity(data)
                prefs.edit().putString(KEY_TOKEN, token).putString(KEY_PLAN, data.string("plan"))
                    .remove(KEY_STOPPED).remove(KEY_REQUEST).apply()
                onApproved()
                publish(WatchfirstAccessState(granted = true, plan = data.string("plan")))
                // Not in this coroutine: the entry screen that runs it leaves now.
                scope.launch { refreshNow() }
            }
            "rejected" -> endRequest(waiting, WatchfirstGate.Denied)
            else -> endRequest(
                waiting,
                WatchfirstGate.Form("Seu pedido passou de 24 horas sem resposta. Peça de novo.".takeIf { waiting.pairUrl == null }),
            )
        }
        return true
    }

    private fun openRequest(): WatchfirstRequest? =
        (_state.value.gate as? WatchfirstGate.Waiting)?.request ?: _state.value.pairing

    /** Name and e-mail filled in on the phone. */
    private fun keepIdentity(data: JsonObject) {
        val name = data.textOrNull("name")
        val email = data.textOrNull("email")
        if (name != null || email != null) {
            prefs.edit().putString(KEY_NAME, name ?: savedName).putString(KEY_EMAIL, email ?: savedEmail).apply()
        }
    }

    private fun endRequest(request: WatchfirstRequest, next: WatchfirstGate): Boolean {
        if (openRequest()?.id != request.id) return true
        saveRequest(null)
        // An expired QR code only gives way to a new one; what the form says stays.
        if (request.pairUrl != null) publish(_state.value.copy(pairing = null))
        else publish(WatchfirstAccessState(granted = false, gate = next))
        return true
    }

    /** Back to the form. A new request from this TV replaces the previous one on the service. */
    fun backToForm() {
        saveRequest(null)
        publish(WatchfirstAccessState(granted = false))
    }

    /**
     * Asks the owner for more time. Works with the access running or already ended.
     * [asked] runs once the service has the request: here, before the screen that asked goes away.
     */
    suspend fun renew(asked: () -> Unit = {}) {
        val token = token() ?: throw WatchfirstAccessException("Entre novamente para pedir a renovação.")
        call("POST", "/api/approval/request", buildJsonObject { put("v", 2); put("renew", true); put("token", token) })
        asked()
        fun WatchfirstAccessInfo?.asked() = this?.copy(renewal = renewal ?: "pending")
        val current = _state.value
        publish(
            current.copy(
                access = current.access.asked(),
                reminder = null,
                gate = (current.gate as? WatchfirstGate.Stopped)?.let { it.copy(access = it.access.asked()) } ?: current.gate,
            ),
        )
        refreshNow()
    }

    fun closeReminder() {
        val key = _state.value.reminder ?: return
        prefs.edit().putString(KEY_REMINDER, key).apply()
        publish(_state.value.copy(reminder = null))
    }

    /** How long after the last check the next one is due. */
    fun nextCheckMs(sinceLastCheckMs: Long, now: Long = System.currentTimeMillis()): Long {
        val regular = (CHECK_INTERVAL_MS - sinceLastCheckMs).coerceAtLeast(0L)
        val end = _state.value.access?.expiresAt?.takeIf { _state.value.granted } ?: return regular
        // Not less than 2 s, so a clock that is ahead does not turn into a flood of checks.
        return minOf(regular, (end - now + 1_500).coerceAtLeast(2_000L))
    }

    private fun loadRequest(): WatchfirstRequest? = runCatching {
        val o = Json.parseToJsonElement(prefs.getString(KEY_REQUEST, null) ?: return null).jsonObject
        WatchfirstRequest(o.textOrNull("id") ?: return null, o.textOrNull("proof") ?: return null, o.int("number"), o.textOrNull("email").orEmpty(), o.flag("paid"))
    }.getOrNull()

    private fun saveRequest(request: WatchfirstRequest?) {
        val text = request?.let {
            buildJsonObject {
                put("id", it.id)
                put("proof", it.proof)
                put("number", it.number)
                put("email", it.email)
                put("paid", it.paid)
            }.toString()
        }
        prefs.edit().putString(KEY_REQUEST, text).apply()
    }

    private fun JsonObjectBuilder.putDevice() {
        put("deviceId", deviceId())
        put("deviceKind", "tv")
        put("deviceModel", deviceModel())
    }

    /** The name given to the TV in its settings, or maker and model. */
    private fun deviceModel(): String {
        val given = runCatching { Settings.Global.getString(context.contentResolver, "device_name") }.getOrNull()?.trim()
        if (!given.isNullOrBlank()) return given
        val maker = Build.MANUFACTURER.orEmpty().trim().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty().trim()
        return if (model.startsWith(maker, ignoreCase = true)) model else "$maker $model".trim()
    }

    /** Ends the session on the service and on this device. */
    suspend fun signOut() {
        token()?.let { runCatching { call("DELETE", "/api/session", token = it) } }
        lockLocally(WatchfirstGate.Form())
    }

    /** [signOut] that finishes even if the screen that asked for it closes. */
    fun leave() {
        scope.launch { signOut() }
    }

    /** Checks the stored session now: refreshes plan and addons, or locks when the service ended it. */
    suspend fun refreshNow() {
        val token = token() ?: return
        try {
            val data = call("GET", "/api/session", token = token)
            if (token() == token) apply(data)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: HttpFailure) {
            // Only the service saying the session is over locks the app; network trouble keeps access.
            if (failure.status != 401 && failure.status != 403) return
            // A slow answer about a session that was already replaced says nothing about the new one.
            if (token() != token) return
            val reason = failure.data?.textOrNull("code")
            if (failure.status == 403 && reason in WATCHFIRST_STOP_REASONS) {
                stopLocally(WatchfirstGate.Stopped(reason!!, parseWatchfirstAccess(failure.data)))
            } else {
                lockLocally(WatchfirstGate.Form(failure.message))
            }
        } catch (failure: Exception) {
            Log.w(TAG, "Access check failed; keeping the current session", failure)
        }
    }

    /**
     * Installs the gateway URLs the plan grants on the active profile and removes WATCHFIRST gateway URLs that
     * are no longer granted. Addons and plugins that are not WATCHFIRST gateway URLs are never touched.
     */
    suspend fun syncContent() = syncLock.withLock {
        val current = _state.value
        // Until the service answers in this session the plan's addons are unknown (offline start, or the
        // first check still running): keep what is installed instead of removing it.
        if (current.granted && current.member == null) return@withLock
        val desired = if (current.granted) current.addons else emptyList()
        runCatching {
            val wanted = desired.filter { it.kind == "stremio" }.map { it.url }
            val wantedKeys = wanted.mapTo(HashSet(), ::watchfirstAddonUrlKey)
            val installed = addonRepository.getInstalledAddons().first().map { it.baseUrl }
            val installedKeys = installed.mapTo(HashSet(), ::watchfirstAddonUrlKey)
            installed.filter { GATEWAY_URL.containsMatchIn(it) && watchfirstAddonUrlKey(it) !in wantedKeys }
                .forEach { addonRepository.removeAddon(it) }
            wanted.filter { watchfirstAddonUrlKey(it) !in installedKeys }
                .forEach { addonRepository.addAddon(it) }
        }.onFailure { if (it is CancellationException) throw it; Log.w(TAG, "Addon sync failed", it) }
        runCatching {
            val wanted = desired.filter { it.kind == "plugin" }.map { it.url }
            val wantedKeys = wanted.mapTo(HashSet(), ::watchfirstAddonUrlKey)
            val installed = pluginManager.repositories.first()
            val installedKeys = installed.mapTo(HashSet()) { watchfirstAddonUrlKey(it.url) }
            installed.filter { GATEWAY_URL.containsMatchIn(it.url) && watchfirstAddonUrlKey(it.url) !in wantedKeys }
                .forEach { pluginManager.removeRepository(it.id) }
            wanted.filter { watchfirstAddonUrlKey(it) !in installedKeys }
                .forEach { pluginManager.addRepository(it) }
        }.onFailure { if (it is CancellationException) throw it; Log.w(TAG, "Plugin sync failed", it) }
        Unit
    }

    private fun apply(data: JsonObject) {
        val m = data["member"]?.jsonObject ?: throw WatchfirstAccessException("O serviço de acesso não respondeu. Tente novamente.")
        val expiresAt = m["expiresAt"]?.jsonPrimitive?.longOrNull ?: 0L
        val member = WatchfirstMember(
            id = m.string("id"),
            name = m.string("name"),
            plan = m.string("plan"),
            expiresAt = expiresAt,
            lifetime = m["lifetime"]?.jsonPrimitive?.booleanOrNull == true || expiresAt == LIFETIME,
        )
        val addons = data["addons"]?.jsonArray.orEmpty().map { element ->
            val a = element.jsonObject
            WatchfirstAddon(a.string("id"), a.string("name"), a.string("kind"), a.string("content"), a.string("url"))
        }.filter { it.url.startsWith("https://") && (it.content != "live" || member.plan == "max") }
        val liveUrls = addons.filter { it.kind == "stremio" && it.content == "live" }.mapTo(LinkedHashSet()) { it.url }
        // Checked every minute: only touch storage when something changed.
        val liveValue = liveUrls.joinToString("\n").ifEmpty { null }
        if (prefs.getString(KEY_PLAN, null) != member.plan || prefs.getString(KEY_LIVE_ADDONS, null) != liveValue) {
            prefs.edit().putString(KEY_PLAN, member.plan).putString(KEY_LIVE_ADDONS, liveValue).apply()
        }
        if (prefs.contains(KEY_STOPPED)) prefs.edit().remove(KEY_STOPPED).apply()
        val access = parseWatchfirstAccess(data)
        publish(WatchfirstAccessState(
            granted = true,
            access = access,
            reminder = watchfirstReminder(access, prefs.getString(KEY_REMINDER, null)),
            member = member,
            addons = addons,
            plan = member.plan,
            liveAddonUrls = liveUrls,
        ))
    }

    /** The time ended or the owner stopped it: nothing plays, but the TV keeps its place and comes back alone. */
    private fun stopLocally(gate: WatchfirstGate.Stopped) {
        prefs.edit().putString(KEY_STOPPED, gate.reason).apply()
        publish(WatchfirstAccessState(granted = false, gate = gate))
    }

    private fun lockLocally(gate: WatchfirstGate) {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_STOPPED).remove(KEY_PLAN).remove(KEY_LIVE_ADDONS).apply()
        publish(WatchfirstAccessState(granted = false, gate = gate))
    }

    private fun token(): String? = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    private fun deviceId(): String = prefs.getString(KEY_DEVICE, null)
        ?: ("androidtv-" + UUID.randomUUID()).also { prefs.edit().putString(KEY_DEVICE, it).apply() }

    private class HttpFailure(val status: Int, message: String, val data: JsonObject?) : Exception(message)

    private suspend fun call(
        method: String,
        path: String,
        body: JsonObject? = null,
        token: String? = null,
    ): JsonObject = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(WATCHFIRST_ORIGIN + path)
            .header("Accept", "application/json")
            .apply { if (token != null) header("Authorization", "Bearer $token") }
            .method(method, body?.toString()?.toRequestBody("application/json".toMediaType()))
            .build()
        val (status, text) = try {
            okHttpClient.newCall(request).execute().use { it.code to it.body?.string().orEmpty() }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Exception) {
            throw WatchfirstAccessException("Sem conexão com o WATCHFIRST. Verifique a internet e tente de novo.")
        }
        val data = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
        if (status !in 200..299) {
            val message = data?.string("error")?.ifBlank { null }
                ?: "Não foi possível validar o acesso (erro $status). Tente novamente."
            throw HttpFailure(status, message, data)
        }
        data ?: throw WatchfirstAccessException("O serviço de acesso não respondeu. Tente novamente.")
    }

    private fun JsonObject.string(key: String): String = this[key]?.jsonPrimitive?.content.orEmpty()

    private fun String?.toLineSet(): Set<String> =
        this?.lineSequence()?.map(String::trim)?.filter(String::isNotEmpty)?.toCollection(LinkedHashSet()).orEmpty()
}
