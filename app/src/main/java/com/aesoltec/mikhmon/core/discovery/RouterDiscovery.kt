package com.aesoltec.mikhmon.core.discovery

import com.aesoltec.mikhmon.core.routeros.RouterOsClient
import com.aesoltec.mikhmon.data.model.RouterProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.util.Collections

data class DiscoveredRouter(
    val identity: String = "",
    val address: String = "",
    val mac: String = "",
    val version: String = "",
    val board: String = "",
    val source: String = "MNDP",
    val detail: String = "",
)

object RouterDiscovery {
    /** Decode an MNDP announcement. Ignore malformed and non-MNDP packets. */
    fun decode(bytes: ByteArray, length: Int, sourceAddress: String): DiscoveredRouter? {
        if (length !in 4..bytes.size) return null
        var pos = 4
        val fields = mutableMapOf<Int, ByteArray>()
        while (pos + 4 <= length) {
            val type = ((bytes[pos].toInt() and 255) shl 8) or (bytes[pos + 1].toInt() and 255)
            val size = ((bytes[pos + 2].toInt() and 255) shl 8) or (bytes[pos + 3].toInt() and 255)
            pos += 4
            if (size > length - pos) return null
            fields[type] = bytes.copyOfRange(pos, pos + size)
            pos += size
        }
        if (pos != length) return null
        val mac = fields[1]?.takeIf { it.size == 6 }?.joinToString(":") { "%02X".format(it.toInt() and 255) }.orEmpty()
        if (mac.isEmpty()) return null
        fun text(type: Int) = fields[type]?.toString(Charsets.UTF_8)?.trim('\u0000', ' ').orEmpty()
        return DiscoveredRouter(text(5), sourceAddress, mac, text(7), text(12))
    }

    suspend fun local(): List<DiscoveredRouter> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, DiscoveredRouter>()
        DatagramSocket(null).use { socket ->
            socket.reuseAddress = true
            socket.broadcast = true
            socket.bind(InetSocketAddress(5678))
            socket.soTimeout = 500
            val broadcasts = runCatching {
                Collections.list(NetworkInterface.getNetworkInterfaces())
                    .filter { it.isUp && !it.isLoopback }
                    .flatMap { it.interfaceAddresses }.mapNotNull { it.broadcast }.distinct()
            }.getOrDefault(emptyList())
            (broadcasts + InetAddress.getByName("255.255.255.255")).distinct().forEach { target ->
                runCatching { socket.send(DatagramPacket(ByteArray(4), 4, target, 5678)) }
            }
            val deadline = System.nanoTime() + 10_000_000_000L
            val buffer = ByteArray(8192)
            while (System.nanoTime() < deadline) {
                currentCoroutineContext().ensureActive()
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                    decode(buffer, packet.length, packet.address.hostAddress.orEmpty())?.let { found[it.mac + "|" + it.address] = it }
                } catch (_: SocketTimeoutException) {
                    // Continue listening until the scan window closes.
                }
            }
        }
        found.values.toList()
    }

    data class AgentResult(val routers: List<DiscoveredRouter>, val warning: String? = null)

    /** Read neighbors through an authenticated, IP-reachable agent without changing the active session. */
    suspend fun viaAgent(profile: RouterProfile, romon: Boolean): AgentResult = withContext(Dispatchers.IO) {
        val client = RouterOsClient(profile.host, profile.port, profile.useTls, profile.allowInsecureTls, readTimeoutMs = 8_000)
        client.use {
            it.connect(profile.username, profile.password)
            val rows = if (romon) {
                // Some RouterOS versions expose discovery only as a terminal command.
                try {
                    it.command("/tool/romon/discover", "=duration=3s")
                } catch (e: Exception) {
                    return@withContext AgentResult(emptyList(), "Découverte RoMON indisponible via API : ${e.message}")
                }
            } else it.command("/ip/neighbor/print")
            val routers = rows.mapNotNull { row ->
                val mac = row["mac-address"] ?: row["address"]?.takeIf { value -> value.matches(Regex("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}")) }.orEmpty()
                val address = if (romon) "" else (row["address"] ?: row["address4"]).orEmpty().substringBefore(",")
                if (mac.isBlank() && address.isBlank()) null else DiscoveredRouter(
                    identity = row["identity"].orEmpty(), address = address, mac = mac,
                    version = row["version"].orEmpty(), board = (row["board"] ?: row["board-name"]).orEmpty(),
                    source = if (romon) "RoMON" else "Agent IP",
                    detail = if (romon) listOfNotNull(row["hops"]?.let { "Sauts : $it" }, row["cost"]?.let { "Coût : $it" }).joinToString(" · ") else row["interface"].orEmpty(),
                )
            }
            AgentResult(routers.distinctBy { it.mac + "|" + it.address })
        }
    }
}
