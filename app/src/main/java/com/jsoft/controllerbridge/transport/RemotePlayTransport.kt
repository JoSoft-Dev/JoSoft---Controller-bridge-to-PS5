package com.jsoft.controllerbridge.transport

import com.jsoft.controllerbridge.model.PlayStationControllerState
import kotlinx.coroutines.flow.StateFlow

enum class ConsoleType { PS4, PS5 }

data class ConsoleInfo(
    val id: String,
    val name: String,
    val host: String,
    val type: ConsoleType,
    val standby: Boolean,
    val requestPort: Int = 0,
    val systemVersion: String? = null,
)

enum class ConnectionStatus { Disconnected, Discovering, Connecting, Connected, Error }

data class TransportStats(
    val packetsSent: Long = 0,
    val packetsPerSecond: Int = 0,
    val lastError: String? = null,
)

/**
 * Boundary between the input/UI layers and the network layer.
 * The production transport is backed by the vendored Chiaki-ng engine. Hardware behavior still
 * requires verification on a physical console.
 */
interface RemotePlayTransport {
    /** True only for the local simulator; never represents a real console session. */
    val isSimulation: Boolean get() = false
    val status: StateFlow<ConnectionStatus>
    val consoles: StateFlow<List<ConsoleInfo>>
    val connectedConsole: StateFlow<ConsoleInfo?>
    val stats: StateFlow<TransportStats>

    suspend fun discover(timeoutMs: Long = 3_000)
    suspend fun wake(console: ConsoleInfo)
    suspend fun register(console: ConsoleInfo, pin: String, psnAccountIdBase64: String) {
        throw UnsupportedOperationException("Registration is not supported by this transport.")
    }
    fun isRegistered(console: ConsoleInfo): Boolean = false
    suspend fun connect(console: ConsoleInfo)
    suspend fun disconnect()

    /** Must be non-blocking and thread-safe; called from the 120 Hz input loop. */
    fun sendControllerState(state: PlayStationControllerState)
}
