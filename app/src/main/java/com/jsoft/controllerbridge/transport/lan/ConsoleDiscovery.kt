// SPDX-License-Identifier: AGPL-3.0-only
//
// Derived from Chiaki (lib/src/discovery.c), AGPL-3.0, Copyright (C) Florian Märkl and contributors.
package com.jsoft.controllerbridge.transport.lan

import android.content.Context
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import com.jsoft.controllerbridge.transport.ConsoleInfo
import com.jsoft.controllerbridge.transport.ConsoleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException

/** Plain-text, HTTP-like UDP discovery. Ports 987 (PS4) and 9302 (PS5). */
object DiscoveryProtocol {
    const val PS4_PORT = 987
    const val PS5_PORT = 9302
    const val PS4_VERSION = "00020020"
    const val PS5_VERSION = "00030010"
    const val STATUS_OK = 200
    const val STATUS_STANDBY = 620

    fun buildSearch(version: String): ByteArray =
        "SRCH * HTTP/1.1\ndevice-discovery-protocol-version:$version\n".toByteArray(Charsets.US_ASCII)

    /** Returns null if [data] is not a valid host response. */
    fun parseResponse(data: ByteArray, length: Int, from: InetAddress): ConsoleInfo? {
        val lines = String(data, 0, length, Charsets.US_ASCII).split('\n').map { it.trimEnd('\r') }
        val statusLine = lines.firstOrNull()?.split(' ') ?: return null
        if (statusLine.size < 2 || !statusLine[0].startsWith("HTTP/")) return null
        val status = statusLine[1].toIntOrNull() ?: return null
        if (status != STATUS_OK && status != STATUS_STANDBY) return null

        val headers = lines.drop(1).mapNotNull { line ->
            val i = line.indexOf(':')
            if (i <= 0) null else line.substring(0, i).trim().lowercase() to line.substring(i + 1).trim()
        }.toMap()

        val type = when (headers["host-type"]?.uppercase()) {
            "PS4" -> ConsoleType.PS4
            "PS5" -> ConsoleType.PS5
            else -> return null
        }
        val id = headers["host-id"] ?: return null
        return ConsoleInfo(
            id = id,
            name = headers["host-name"] ?: "PlayStation",
            host = from.hostAddress ?: return null,
            type = type,
            standby = status == STATUS_STANDBY,
            requestPort = headers["host-request-port"]?.toIntOrNull() ?: 0,
            systemVersion = headers["system-version"],
        )
    }
}

class ConsoleDiscovery(context: Context) {

    private val appContext = context.applicationContext

    suspend fun search(timeoutMs: Long = 3_000): List<ConsoleInfo> = withContext(Dispatchers.IO) {
        val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val lock = wifi.createMulticastLock("couchbridge-discovery").apply {
            setReferenceCounted(false)
            acquire()
        }
        val found = LinkedHashMap<String, ConsoleInfo>()
        try {
            DatagramSocket(null).use { socket ->
                socket.reuseAddress = true
                socket.broadcast = true
                socket.bind(InetSocketAddress(0))
                socket.soTimeout = 200

                val targets = broadcastTargets()
                for (target in targets) {
                    send(socket, DiscoveryProtocol.buildSearch(DiscoveryProtocol.PS4_VERSION), target, DiscoveryProtocol.PS4_PORT)
                    send(socket, DiscoveryProtocol.buildSearch(DiscoveryProtocol.PS5_VERSION), target, DiscoveryProtocol.PS5_PORT)
                }

                val deadline = System.currentTimeMillis() + timeoutMs
                val buf = ByteArray(2048)
                while (System.currentTimeMillis() < deadline) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(packet)
                    } catch (e: SocketTimeoutException) {
                        continue
                    }
                    DiscoveryProtocol.parseResponse(buf, packet.length, packet.address)?.let { found[it.id] = it }
                }
            }
        } finally {
            if (lock.isHeld) lock.release()
        }
        found.values.toList()
    }

    private fun send(socket: DatagramSocket, payload: ByteArray, to: InetAddress, port: Int) {
        try {
            socket.send(DatagramPacket(payload, payload.size, to, port))
        } catch (e: java.io.IOException) {
            // Some networks reject one of the broadcast targets; the other still works.
        }
    }

    /** Global broadcast plus the directed broadcast of the active network's IPv4 subnet. */
    private fun broadcastTargets(): List<InetAddress> {
        val targets = mutableListOf(InetAddress.getByName("255.255.255.255"))
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val props = cm.getLinkProperties(cm.activeNetwork) ?: return targets
        for (la in props.linkAddresses) {
            val addr = la.address as? Inet4Address ?: continue
            val bytes = addr.address
            val prefix = la.prefixLength
            if (prefix !in 1..30) continue
            val mask = (-1 shl (32 - prefix))
            val ip = ((bytes[0].toInt() and 0xff) shl 24) or ((bytes[1].toInt() and 0xff) shl 16) or
                ((bytes[2].toInt() and 0xff) shl 8) or (bytes[3].toInt() and 0xff)
            val bc = ip or mask.inv()
            targets += InetAddress.getByAddress(
                byteArrayOf((bc ushr 24).toByte(), (bc ushr 16).toByte(), (bc ushr 8).toByte(), bc.toByte())
            )
        }
        return targets.distinct()
    }
}
