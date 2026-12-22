package com.nuvio.tv.core.watchfirst

import org.junit.Assert
import org.junit.Test
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class WatchfirstAccessModelTest {
    private fun assertEquals(expected: Any?, actual: Any?, message: String? = null) = Assert.assertEquals(message, expected, actual)
    private fun assertNull(value: Any?, message: String? = null) = Assert.assertNull(message, value)

    private val day = 86_400_000L
    private val end = 1_800_000_000_000L

    private fun access(days: Int?, startedDaysBefore: Int = 30, renewal: String? = null) = WatchfirstAccessInfo(
        startedAt = end - startedDaysBefore * day, expiresAt = if (days == null) null else end, daysLeft = days,
        trial = false, maxDevices = 1, devices = emptyList(), renewal = renewal, whatsapp = WATCHFIRST_WHATSAPP,
    )

    @Test
    fun warnsAtSevenTwoAndOneDays() {
        assertNull(watchfirstReminder(access(8), null))
        val seven = watchfirstReminder(access(7), null)
        assertEquals("$end:7", seven)
        for (days in 3..6) assertNull(watchfirstReminder(access(days), seven), "$days")
        assertEquals("$end:7", watchfirstReminder(access(5), null), "opened the app late")
        val two = watchfirstReminder(access(2), seven)
        assertEquals("$end:2", two)
        assertNull(watchfirstReminder(access(2), two))
        assertEquals("$end:1", watchfirstReminder(access(1), two))
        assertNull(watchfirstReminder(access(1), "$end:1"))
    }

    @Test
    fun staysQuietWhenThereIsNothingToAsk() {
        assertNull(watchfirstReminder(null, null))
        assertNull(watchfirstReminder(access(null), null))
        assertNull(watchfirstReminder(access(2, renewal = "pending"), null))
        assertNull(watchfirstReminder(access(0), null))
        assertNull(watchfirstReminder(access(3, startedDaysBefore = 3), null), "a 3-day trial just started")
        assertEquals("$end:1", watchfirstReminder(access(1, startedDaysBefore = 3), null))
    }

    @Test
    fun aRenewedAccessWarnsAgain() {
        assertEquals("$end:7", watchfirstReminder(access(7), "${end - 30 * day}:1"))
    }

    @Test
    fun readsTheServiceAnswer() {
        val data = Json.parseToJsonElement(
            """{"access":{"startedAt":1,"expiresAt":null,"daysLeft":null,"trial":true,"maxDevices":2,"devices":[{"name":"TV Aiwa","kind":null,"lastSeen":5,"current":true}],"renewal":null,"whatsapp":"https://evil.example"}}""",
        ).jsonObject
        val access = parseWatchfirstAccess(data)!!
        assertNull(access.expiresAt)
        assertNull(access.renewal)
        assertEquals("", access.devices.single().kind)
        assertEquals(WATCHFIRST_WHATSAPP, access.whatsapp)
        assertNull(parseWatchfirstAccess(Json.parseToJsonElement("{}").jsonObject))
    }

    @Test
    fun writesDatesInPortuguese() {
        assertEquals("1 de janeiro de 1970", watchfirstDate(3 * 3_600_000L))
        assertEquals("20 de janeiro de 2027", watchfirstDate(1_800_500_000_000L))
        assertEquals("29 de fevereiro de 2028", watchfirstDate(1_835_449_200_000L))
        assertEquals("visto agora", watchfirstSeen(0, 60_000))
        assertEquals("visto há 3 dias", watchfirstSeen(0, 3 * day))
    }

    @Test
    fun renewalLinkCarriesTheMessageAndTheEmail() {
        val link = watchfirstRenewalLink(WATCHFIRST_WHATSAPP, " ana+tv@exemplo.com ")
        assertEquals(
            "https://wa.me/5513996115219?text=Ol%C3%A1%21%20Pedi%20a%20renova%C3%A7%C3%A3o%20do%20meu%20acesso%20WATCHFIRST%2E%0AMeu%20e%2Dmail%3A%20ana%2Btv%40exemplo%2Ecom",
            link,
        )
        assertEquals(false, watchfirstRenewalLink(WATCHFIRST_WHATSAPP, "").contains("mail"))
    }
}
