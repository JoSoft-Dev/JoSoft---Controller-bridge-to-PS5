package com.jsoft.controllerbridge.transport

import com.jsoft.controllerbridge.model.PlayStationControllerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/** Simulates a console so input capture, remapping and UI can be tested without networking. */
class MockRemotePlayTransport(scope: CoroutineScope) : RemotePlayTransport {

    override val isSimulation: Boolean = true

    private val sent = AtomicLong(0)

    private val _status = MutableStateFlow(ConnectionStatus.Disconnected)
    override val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _consoles = MutableStateFlow<List<ConsoleInfo>>(emptyList())
    override val consoles: StateFlow<List<ConsoleInfo>> = _consoles.asStateFlow()

    private val _connected = MutableStateFlow<ConsoleInfo?>(null)
    override val connectedConsole: StateFlow<ConsoleInfo?> = _connected.asStateFlow()

    private val _stats = MutableStateFlow(TransportStats())
    override val stats: StateFlow<TransportStats> = _stats.asStateFlow()

    init {
        scope.launch {
            var previous = 0L
            while (isActive) {
                delay(1_000)
                val now = sent.get()
                _stats.value = TransportStats(packetsSent = now, packetsPerSecond = (now - previous).toInt())
                previous = now
            }
        }
    }

    override suspend fun discover(timeoutMs: Long) {
        val wasConnected = _status.value == ConnectionStatus.Connected
        if (!wasConnected) _status.value = ConnectionStatus.Discovering
        delay(900)
        _consoles.value = listOf(
            ConsoleInfo("mock-ps5", "Living Room PS5", "192.168.1.50", ConsoleType.PS5, standby = true),
            ConsoleInfo("mock-ps4", "Office PS4 Pro", "192.168.1.51", ConsoleType.PS4, standby = false),
        )
        if (!wasConnected) _status.value = ConnectionStatus.Disconnected
    }

    override suspend fun wake(console: ConsoleInfo) {
        delay(800)
        _consoles.update { list -> list.map { if (it.id == console.id) it.copy(standby = false) else it } }
    }

    override suspend fun connect(console: ConsoleInfo) {
        _status.value = ConnectionStatus.Connecting
        delay(700)
        sent.set(0)
        _connected.value = console
        _status.value = ConnectionStatus.Connected
    }

    override suspend fun disconnect() {
        _connected.value = null
        _status.value = ConnectionStatus.Disconnected
    }

    override fun sendControllerState(state: PlayStationControllerState) {
        sent.incrementAndGet()
    }
}
