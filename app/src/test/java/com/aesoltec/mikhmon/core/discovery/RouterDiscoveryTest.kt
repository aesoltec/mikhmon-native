package com.aesoltec.mikhmon.core.discovery

import org.junit.Assert.*
import org.junit.Test

class RouterDiscoveryTest {
    private fun field(type: Int, value: ByteArray) =
        byteArrayOf((type shr 8).toByte(), type.toByte(), (value.size shr 8).toByte(), value.size.toByte()) + value

    @Test fun decodesAnnouncement() {
        val packet = ByteArray(4) + field(1, byteArrayOf(0, 17, 34, 51, 68, 85)) +
            field(5, "Office".toByteArray()) + field(7, "7.21".toByteArray()) + field(12, "RB951".toByteArray())
        val router = RouterDiscovery.decode(packet, packet.size, "10.0.0.1")!!
        assertEquals("00:11:22:33:44:55", router.mac)
        assertEquals("Office", router.identity)
        assertEquals("10.0.0.1", router.address)
        assertEquals("7.21", router.version)
        assertEquals("RB951", router.board)
    }

    @Test fun rejectsTruncatedOrUnrelatedPackets() {
        assertNull(RouterDiscovery.decode(ByteArray(3), 3, ""))
        assertNull(RouterDiscovery.decode(ByteArray(4), 4, ""))
        val packet = ByteArray(4) + byteArrayOf(0, 1, 0, 6, 1, 2)
        assertNull(RouterDiscovery.decode(packet, packet.size, ""))
        assertNull(RouterDiscovery.decode(packet, packet.size + 1, ""))
    }
    @Test fun validatesRoutedRanges() {
        assertEquals(listOf("172.25.74.1", "172.25.74.2"), RouterDiscovery.routedTargets("172.25.74.1,172.25.74.2"))
        assertEquals(254, RouterDiscovery.ipv4Targets("172.25.74.42/24")!!.size)
        assertEquals(listOf("10.0.0.0", "10.0.0.1"), RouterDiscovery.ipv4Targets("10.0.0.0/31"))
        assertNull(RouterDiscovery.routedTargets("172.25.0.0/16"))
        assertNull(RouterDiscovery.routedTargets("999.0.0.1"))
        assertNull(RouterDiscovery.routedTargets(""))
    }
}
