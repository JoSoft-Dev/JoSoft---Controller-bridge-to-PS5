// SPDX-License-Identifier: AGPL-3.0-only
package com.jsoft.controllerbridge.transport

import android.content.Context
import com.jsoft.controllerbridge.model.PlayStationControllerState
import com.jsoft.controllerbridge.transport.lan.ConsoleDiscovery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Discovery-only transport. It deliberately does not claim Remote Play session support.
 * Pending (next steps): PIN registration, wake (needs the registration credential), session
 * TCP request, Takion handshake + ECDH/GMAC crypto, controller feedback sender.
 */
class DiscoveryOnlyRemotePlayTransport(context: Context) : RemotePlayTransport {

    private val discovery = ConsoleDiscovery(context)

    private val _status = MutableStateFlow(ConnectionStatus.Disconnected)
    override val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _consoles = MutableStateFlow<List<ConsoleInfo>>(emptyList())
    override val consoles: StateFlow<List<ConsoleInfo>> = _consoles.asStateFlow()

    private val _connected = MutableStateFlow<ConsoleInfo?>(null)
    override val connectedConsole: StateFlow<ConsoleInfo?> = _connected.asStateFlow()

    private val _stats = MutableStateFlow(TransportStats())
    override val stats: StateFlow<TransportStats> = _stats.asStateFlow()

    override suspend fun discover(timeoutMs: Long) {
        _status.value = ConnectionStatus.Discovering
        try {
            _consoles.value = discovery.search(timeoutMs)
            _stats.update { it.copy(lastError = if (_consoles.value.isEmpty()) "No consoles found on this network" else null) }
            _status.value = ConnectionStatus.Disconnected
        } catch (e: Exception) {
            _stats.update { it.copy(lastError = "Discovery failed: ${e.message}") }
            _status.value = ConnectionStatus.Error
        }
    }

    override suspend fun wake(console: ConsoleInfo) {
        _stats.update {
            it.copy(lastError = "Wake is unavailable until Remote Play registration credentials are implemented.")
        }
    }

    override suspend fun connect(console: ConsoleInfo) {
        // Never simulate success: discovery is not a Remote Play session.
        _connected.value = null
        _status.value = ConnectionStatus.Error
        _stats.update {
            it.copy(lastError = "Console discovered, but pairing and the authenticated Remote Play session engine are not integrated yet. No controller packets were sent.")
        }
    }

    override suspend fun disconnect() {
        _connected.value = null
        _status.value = ConnectionStatus.Disconnected
    }

    override fun sendControllerState(state: PlayStationControllerState) = Unit
}
