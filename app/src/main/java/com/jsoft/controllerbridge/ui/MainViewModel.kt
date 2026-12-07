package com.jsoft.controllerbridge.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jsoft.controllerbridge.data.ProfileRepository
import com.jsoft.controllerbridge.input.GamepadInputManager
import com.jsoft.controllerbridge.model.ConsoleKey
import com.jsoft.controllerbridge.model.InputProfile
import com.jsoft.controllerbridge.model.KeyboardEvent
import com.jsoft.controllerbridge.model.Macro
import com.jsoft.controllerbridge.model.PsButton
import com.jsoft.controllerbridge.model.TouchPoint
import com.jsoft.controllerbridge.transport.ConnectionStatus
import com.jsoft.controllerbridge.transport.ConsoleInfo
import com.jsoft.controllerbridge.transport.ChiakiSessionTransport
import com.jsoft.controllerbridge.transport.MockRemotePlayTransport
import com.jsoft.controllerbridge.transport.TransportConfig
import com.jsoft.controllerbridge.transport.RemotePlayTransport
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = ProfileRepository(app)

    private val _profile = MutableStateFlow(InputProfile.default())
    val profile: StateFlow<InputProfile> = _profile.asStateFlow()

    /** Real Chiaki-ng PS5 transport; simulator remains opt-in for local UI testing. */
    val transport: RemotePlayTransport =
        if (TransportConfig.USE_MOCK_TRANSPORT) MockRemotePlayTransport(viewModelScope)
        else ChiakiSessionTransport(app)

    val inputManager = GamepadInputManager(_profile)
    val controllerState = inputManager.state
    val rawKeys = inputManager.rawKeyPresses
    val activeDevice = inputManager.activeDevice

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _sentLog = MutableStateFlow<List<String>>(emptyList())
    val sentLog: StateFlow<List<String>> = _sentLog.asStateFlow()

    init {
        viewModelScope.launch { _profile.value = repository.load() }
        viewModelScope.launch { _profile.drop(1).debounce(400).collect { repository.save(it) } }
        inputManager.start(
            scope = viewModelScope,
            canSend = { transport.status.value == ConnectionStatus.Connected },
            sink = transport::sendControllerState,
        )
    }

    override fun onCleared() {
        inputManager.stop()
    }

    // ---- Connection

    fun discover() = runBusy { transport.discover() }
    fun wake(console: ConsoleInfo) = runBusy { transport.wake(console) }
    fun register(console: ConsoleInfo, pin: String, psnAccountIdBase64: String) =
        runBusy { transport.register(console, pin, psnAccountIdBase64) }
    fun isRegistered(console: ConsoleInfo): Boolean = transport.isRegistered(console)
    fun connect(console: ConsoleInfo) = runBusy { transport.connect(console) }
    fun disconnect() = runBusy { transport.disconnect() }

    private fun runBusy(block: suspend () -> Unit) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Transport exposes the failure through its status and diagnostic state.
            } finally {
                _busy.value = false
            }
        }
    }

    // ---- Keyboard / chat

    /** Types [text] on the console, then presses Enter. Returns false if not connected. */
    fun sendChat(text: String): Boolean {
        val clean = text.trim()
        if (clean.isEmpty() || transport.status.value != ConnectionStatus.Connected) return false
        inputManager.queueKeyboard(listOf(KeyboardEvent.Text(clean), KeyboardEvent.Key(ConsoleKey.ENTER)))
        _sentLog.update { (listOf(clean) + it).take(8) }
        return true
    }

    fun sendKey(key: ConsoleKey) {
        if (transport.status.value == ConnectionStatus.Connected) {
            inputManager.queueKeyboard(listOf(KeyboardEvent.Key(key)))
        }
    }

    // ---- Touchpad

    fun setTouch(points: List<TouchPoint>) = inputManager.setTouchPoints(points)

    fun pulseTouchpadClick() {
        viewModelScope.launch {
            inputManager.setTouchpadClick(true)
            delay(90)
            inputManager.setTouchpadClick(false)
        }
    }

    fun releaseAllInputs() = inputManager.releaseAll()

    // ---- Profile editing

    fun setLeftDeadzone(v: Float) = _profile.update { it.copy(leftDeadzone = v.coerceIn(0f, 0.6f)) }
    fun setRightDeadzone(v: Float) = _profile.update { it.copy(rightDeadzone = v.coerceIn(0f, 0.6f)) }
    fun rebind(keyCode: Int, button: PsButton) = _profile.update { it.withBinding(keyCode, button) }
    fun applyNintendoLayout() = _profile.update { it.withNintendoLayout() }
    fun resetBindings() = _profile.update { it.copy(buttonMap = InputProfile.DefaultButtonMap, leftDeadzone = 0.08f, rightDeadzone = 0.08f) }

    fun addMacro(m: Macro) = _profile.update { it.copy(macros = it.macros + m) }
    fun updateMacro(index: Int, m: Macro) = _profile.update { p ->
        if (index in p.macros.indices) p.copy(macros = p.macros.toMutableList().also { it[index] = m }) else p
    }
    fun deleteMacro(index: Int) = _profile.update { p ->
        if (index in p.macros.indices) p.copy(macros = p.macros.toMutableList().also { it.removeAt(index) }) else p
    }
}
