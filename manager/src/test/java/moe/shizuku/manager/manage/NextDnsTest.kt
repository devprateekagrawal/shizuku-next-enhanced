package moe.shizuku.manager.manage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NextDnsTest {

    @Test
    fun spacesBecomeDoubleDash() {
        assertEquals("OnePlus--13R-abc123.dns.nextdns.io", NextDns.hostname("abc123", "OnePlus 13R"))
    }

    @Test
    fun symbolsDroppedAndIdLowered() {
        assertEquals("Pixel--8a-abc123.dns.nextdns.io", NextDns.hostname("ABC123", " Pixel  8a! "))
    }

    @Test
    fun noDeviceGivesBareId() {
        assertEquals("abc123.dns.nextdns.io", NextDns.hostname("abc123", "  "))
    }

    @Test
    fun parseRoundTrips() {
        val config = NextDns.parse("OnePlus--13R-abc123.dns.nextdns.io")
        assertEquals(NextDns.Config("abc123", "OnePlus 13R"), config)
        assertEquals(NextDns.Config("f00d42", ""), NextDns.parse("f00d42.dns.nextdns.io"))
    }

    @Test
    fun otherHostsAreNotNextDns() {
        assertNull(NextDns.parse("dns.nextdns.io"))
        assertNull(NextDns.parse("dns.adguard-dns.com"))
        assertFalse(NextDns.isNextDns("one.one.one.one"))
        assertTrue(NextDns.isNextDns("phone-abc123.dns.nextdns.io"))
    }

    @Test
    fun configIdCheck() {
        assertTrue(NextDns.isValidConfigId("abc123"))
        assertFalse(NextDns.isValidConfigId("abc12"))
        assertFalse(NextDns.isValidConfigId("xyz123"))
    }
}
