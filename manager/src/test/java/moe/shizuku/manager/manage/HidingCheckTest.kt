package moe.shizuku.manager.manage

import java.util.Calendar
import moe.shizuku.manager.manage.HidingCheck.Kind
import moe.shizuku.manager.ui.screen.WhenDay
import moe.shizuku.manager.ui.screen.whenDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HidingCheckTest {

    private fun reason(
        listed: Boolean = true,
        enabled: Boolean = true,
        session: Boolean = false,
        vpn: Boolean = false,
        keyboard: Boolean = false
    ) = HidingCheck.setupReason(listed, enabled, session, vpn, keyboard)

    @Test
    fun `a listed setting with nothing in the way is hidden`() = assertNull(reason())

    @Test
    fun `the list comes before every other reason`() =
        assertEquals(Kind.LIST, reason(listed = false, enabled = false, session = true, vpn = true, keyboard = true))

    @Test
    fun `each later reason shows once the ones before it are gone`() {
        assertEquals(Kind.SIGNAL_OFF, reason(enabled = false, session = true, vpn = true, keyboard = true))
        assertEquals(Kind.SESSION, reason(session = true, vpn = true, keyboard = true))
        assertEquals(Kind.VPN_CHOICE, reason(vpn = true, keyboard = true))
        assertEquals(Kind.KEYBOARD_CHOICE, reason(keyboard = true))
    }

    @Test
    fun `a setting already off is nothing to hide, whatever the lists say`() {
        assertEquals(Kind.NONE, HidingCheck.knownBefore(phoneOn = false, redacted = true, reason = Kind.LIST))
        assertEquals(Kind.NONE, HidingCheck.knownBefore(phoneOn = false, redacted = false, reason = null))
    }

    @Test
    fun `a setting Android never shows is hidden even for an unlisted app`() =
        assertEquals(Kind.SYS, HidingCheck.knownBefore(phoneOn = true, redacted = true, reason = Kind.LIST))

    @Test
    fun `only a setting that should be hidden is left for the test`() {
        assertEquals(Kind.LIST, HidingCheck.knownBefore(phoneOn = true, redacted = false, reason = Kind.LIST))
        assertNull(HidingCheck.knownBefore(phoneOn = true, redacted = false, reason = null))
    }

    @Test
    fun `a fixed reason leaves the visible ones`() {
        assertNull(HidingCheck.since(Kind.LIST, now = null, usageAccess = false))
        assertEquals(Kind.SIGNAL_OFF, HidingCheck.since(Kind.LIST, now = Kind.SIGNAL_OFF, usageAccess = true))
    }

    @Test
    fun `a setting that came back stays visible until the next test`() =
        assertEquals(Kind.CAME_BACK, HidingCheck.since(Kind.CAME_BACK, now = null, usageAccess = true))

    @Test
    fun `the session reason is only gone with usage access`() {
        assertEquals(Kind.SESSION, HidingCheck.since(Kind.SESSION, now = null, usageAccess = false))
        assertNull(HidingCheck.since(Kind.SESSION, now = null, usageAccess = true))
    }

    @Test
    fun `services are counted and none is off`() {
        assertEquals("off", HidingCheck.serviceCount(null))
        assertEquals("off", HidingCheck.serviceCount(""))
        assertEquals("off", HidingCheck.serviceCount(":"))
        assertEquals("2", HidingCheck.serviceCount("a/.B:c/.D"))
    }

    @Test
    fun `private dns shows its host, or how it is set`() {
        assertEquals("off", HidingCheck.dnsValue("off", "dns.example"))
        assertEquals("dns.example", HidingCheck.dnsValue("hostname", "dns.example"))
        assertEquals("on", HidingCheck.dnsValue("hostname", ""))
        assertEquals("automatic", HidingCheck.dnsValue("opportunistic", null))
        assertEquals("automatic", HidingCheck.dnsValue(null, null))
    }

    private fun result(kind: Kind, safe: String? = "Gboard") = HidingCheck.Result(
        at = 1234L,
        kinds = Signal.entries.associateWith { kind },
        phone = Signal.entries.associateWith { "on" },
        safeKeyboard = safe,
        setup = "A=on;B=off"
    )

    @Test
    fun `results survive being saved`() {
        val all = Kind.entries.associate { "app.${it.name}" to result(it, if (it.seen) null else "Gboard") }
        assertEquals(all, HidingCheck.decode(HidingCheck.encode(all)))
    }

    @Test
    fun `a broken result is left out and the others stay`() {
        val good = HidingCheck.encode(mapOf("good" to result(Kind.OK)))
        assertEquals(setOf("good"), HidingCheck.decode(good.dropLast(1) + ",\"bad\":{\"at\":1}}").keys)
        assertTrue(HidingCheck.decode("not json").isEmpty())
        assertTrue(HidingCheck.decode(null).isEmpty())
    }

    @Test
    fun `visible settings are listed in the order of the page`() {
        val r = result(Kind.OK).copy(
            kinds = Signal.entries.associateWith { if (it == Signal.VPN || it == Signal.USB_DEBUGGING) Kind.LIST else Kind.OK }
        )
        assertEquals(Signal.entries.filter { it == Signal.VPN || it == Signal.USB_DEBUGGING }, r.seen)
    }

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int) =
        Calendar.getInstance().apply { clear(); set(y, m, d, h, min) }.timeInMillis

    @Test
    fun `a test is dated by calendar day, also across new year`() {
        val now = at(2027, Calendar.JANUARY, 1, 9, 0)
        assertEquals(WhenDay.NOW, whenDay(now - 60_000, now))
        assertEquals(WhenDay.TODAY, whenDay(at(2027, Calendar.JANUARY, 1, 0, 5), now))
        assertEquals(WhenDay.YESTERDAY, whenDay(at(2026, Calendar.DECEMBER, 31, 23, 59), now))
        assertEquals(WhenDay.OLDER, whenDay(at(2026, Calendar.DECEMBER, 30, 23, 59), now))
        assertEquals(WhenDay.OLDER, whenDay(at(2026, Calendar.JANUARY, 1, 9, 0), now))
    }
}
