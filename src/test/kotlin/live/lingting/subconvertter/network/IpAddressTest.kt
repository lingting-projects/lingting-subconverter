package live.lingting.subconvertter.network

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * @author lingting 2024-08-01 19:47
 */
class IpAddressTest {


    @Test
    fun ipv4() {
        val ip = IpAddress.of("10.0.0.0/16")
        assertTrue(ip.isIpv4)
        assertTrue(ip.includes("10.0.1.1"))
        assertTrue(ip.includes("10.0.0.0/24"))
        assertFalse(ip.includes("10.0.0.0/8"))
        assertEquals("00000000", IpAddress.toBinary("0", true))
    }

    @Test
    fun ipv6() {
        val raw = "2606:4700:4700::1001/32"
        val ip = IpAddress.of(raw)
        assertEquals(raw, ip.raw)
        assertFalse(ip.isIpv4)
        assertEquals(32, ip.digits)
        assertFalse(ip.binary.isEmpty())
        assertTrue(ip.includes("2606:4700:4700::1001"))
        assertTrue(ip.includes("2606:4700:4700::1001/64"))
        assertFalse(ip.includes("2606:4700:4700::1001/16"))
        assertEquals("0000000000000000", IpAddress.toBinary("0", false))
    }

}