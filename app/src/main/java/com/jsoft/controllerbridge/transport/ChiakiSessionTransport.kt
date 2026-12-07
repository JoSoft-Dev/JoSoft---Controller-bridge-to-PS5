// SPDX-License-Identifier: AGPL-3.0-only
package com.jsoft.controllerbridge.transport

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.jsoft.controllerbridge.model.ConsoleKey
import com.jsoft.controllerbridge.model.PlayStationControllerState
import com.jsoft.controllerbridge.model.PsButton
import com.jsoft.controllerbridge.transport.lan.ConsoleDiscovery
import com.metallic.chiaki.lib.ChiakiLog
import com.metallic.chiaki.lib.Codec
import com.metallic.chiaki.lib.ConnectInfo
import com.metallic.chiaki.lib.ConnectVideoProfile
import com.metallic.chiaki.lib.ConnectedEvent
import com.metallic.chiaki.lib.ControllerState
import com.metallic.chiaki.lib.ControllerTouch
import com.metallic.chiaki.lib.CreateError
import com.metallic.chiaki.lib.LoginPinRequestEvent
import com.metallic.chiaki.lib.QuitEvent
import com.metallic.chiaki.lib.Regist
import com.metallic.chiaki.lib.RegistEvent
import com.metallic.chiaki.lib.RegistEventCanceled
import com.metallic.chiaki.lib.RegistEventFailed
import com.metallic.chiaki.lib.RegistEventSuccess
import com.metallic.chiaki.lib.RegistInfo
import com.metallic.chiaki.lib.Session
import com.metallic.chiaki.lib.Target
import com.metallic.chiaki.lib.VideoFPSPreset
import com.metallic.chiaki.lib.VideoResolutionPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Real Chiaki-ng PS5 session transport. The native session runs headless: it suppresses
 * audio/video payloads but retains the Remote Play control and feedback channels.
 */
class ChiakiSessionTransport(context: Context) : RemotePlayTransport {

    private val appContext = context.applicationContext
    private val discovery = ConsoleDiscovery(appContext)
    private val credentials = ConsoleCredentialStore(appContext)

    private val _status = MutableStateFlow(ConnectionStatus.Disconnected)
    override val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _consoles = MutableStateFlow<List<ConsoleInfo>>(emptyList())
    override val consoles: StateFlow<List<ConsoleInfo>> = _consoles.asStateFlow()

    private val _connected = MutableStateFlow<ConsoleInfo?>(null)
    override val connectedConsole: StateFlow<ConsoleInfo?> = _connected.asStateFlow()

    private val _stats = MutableStateFlow(TransportStats())
    override val stats: StateFlow<TransportStats> = _stats.asStateFlow()

    @Volatile private var session: Session? = null
    @Volatile private var activeConsole: ConsoleInfo? = null
    private val sessionLock = Any()
    private val rateLock = Any()
    private var rateWindowStartedAt = SystemClock.elapsedRealtime()
    private var rateWindowFrames = 0
    private var totalInputFrames = 0L

    override fun isRegistered(console: ConsoleInfo): Boolean =
        console.type == ConsoleType.PS5 && credentials.has(console.host)

    override suspend fun discover(timeoutMs: Long) {
        _status.value = ConnectionStatus.Discovering
        try {
            _consoles.value = discovery.search(timeoutMs)
            _stats.update {
                it.copy(lastError = if (_consoles.value.isEmpty()) "No PlayStation consoles found on this Wi-Fi network." else null)
            }
            _status.value = ConnectionStatus.Disconnected
        } catch (e: Exception) {
            _stats.update { it.copy(lastError = "Discovery failed: ${e.message}") }
            _status.value = ConnectionStatus.Error
        }
    }

    override suspend fun register(console: ConsoleInfo, pin: String, psnAccountIdBase64: String) {
        if (console.type != ConsoleType.PS5) {
            throw UnsupportedOperationException("This first hardware integration supports PS5 registration only.")
        }
        val cleanPin = pin.trim()
        require(cleanPin.length == 8 && cleanPin.all(Char::isDigit)) { "Enter the 8-digit PIN shown by the PS5." }
        val accountId = try {
            Base64.decode(psnAccountIdBase64.trim(), Base64.DEFAULT)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("The PSN Account ID must be valid Base64.")
        }
        require(accountId.size == RegistInfo.ACCOUNT_ID_SIZE) {
            "The PSN Account ID must decode to exactly 8 bytes."
        }

        _status.value = ConnectionStatus.Connecting
        _stats.update { it.copy(lastError = "Pairing with PS5…") }

        var activeRegist: Regist? = null
        try {
            withContext(Dispatchers.IO) {
                suspendCancellableCoroutine<Unit> { continuation ->
                    try {
                        val log = ChiakiLog(ChiakiLog.Level.ALL.value) { _, _ -> }
                        activeRegist = Regist(
                            RegistInfo(
                                target = Target.PS5_1,
                                host = console.host,
                                broadcast = false,
                                psnOnlineId = null,
                                psnAccountId = accountId,
                                pin = cleanPin.toInt(),
                            ),
                            log,
                        ) { event: RegistEvent ->
                            when (event) {
                                is RegistEventSuccess -> {
                                    try {
                                        credentials.save(console.host, event.host.rpRegistKey, event.host.rpKey)
                                        if (continuation.isActive) continuation.resume(Unit)
                                    } catch (e: Exception) {
                                        if (continuation.isActive) continuation.resumeWithException(e)
                                    }
                                }
                                RegistEventFailed -> {
                                    if (continuation.isActive) continuation.resumeWithException(
                                        IllegalStateException("PS5 pairing failed. Check the PIN, PSN Account ID, and same-Wi-Fi connection.")
                                    )
                                }
                                RegistEventCanceled -> {
                                    if (continuation.isActive) continuation.resumeWithException(
                                        IllegalStateException("PS5 pairing was cancelled.")
                                    )
                                }
                            }
                        }
                        continuation.invokeOnCancellation { activeRegist?.stop() }
                    } catch (e: CreateError) {
                        continuation.resumeWithException(IllegalStateException("Could not start PS5 pairing: ${e.errorCode}"))
                    } catch (e: Exception) {
                        continuation.resumeWithException(e)
                    }
                }
            }
            _stats.update { it.copy(lastError = "PS5 paired. Registration credentials are stored encrypted on this device.") }
            _status.value = ConnectionStatus.Disconnected
        } catch (e: Exception) {
            _stats.update { it.copy(lastError = e.message ?: "PS5 pairing failed.") }
            _status.value = ConnectionStatus.Error
            throw e
        } finally {
            activeRegist?.dispose()
            activeRegist = null
        }
    }

    override suspend fun wake(console: ConsoleInfo) {
        _stats.update {
            it.copy(lastError = "Wake from standby is not wired into this first hardware-test build. Turn the PS5 on, then connect.")
        }
    }

    override suspend fun connect(console: ConsoleInfo) {
        if (console.type != ConsoleType.PS5) {
            _status.value = ConnectionStatus.Error
            _stats.update { it.copy(lastError = "PS4 support is planned for a later phase; this build targets PS5.") }
            return
        }
        val keys = credentials.load(console.host)
        if (keys == null) {
            _status.value = ConnectionStatus.Error
            _stats.update { it.copy(lastError = "Pair this PS5 first using its 8-digit Link Device PIN and your PSN Account ID.") }
            return
        }

        disconnect()
        _status.value = ConnectionStatus.Connecting
        _stats.update { it.copy(lastError = null) }

        var createdSession: Session? = null
        try {
            withContext(Dispatchers.IO) {
                val profile = ConnectVideoProfile.preset(
                    VideoResolutionPreset.RES_720P,
                    VideoFPSPreset.FPS_30,
                    Codec.CODEC_H264,
                )
                val connectInfo = ConnectInfo(
                    ps5 = true,
                    host = console.host,
                    registKey = keys.first,
                    morning = keys.second,
                    videoProfile = profile,
                    headless = true,
                )
                val nativeSession = Session(connectInfo, null, false)
                createdSession = nativeSession
                nativeSession.eventCallback = { event ->
                    when (event) {
                        is ConnectedEvent -> {
                            activeConsole = console
                            _connected.value = console
                            _status.value = ConnectionStatus.Connected
                            _stats.update { it.copy(lastError = null) }
                        }
                        is LoginPinRequestEvent -> {
                            _status.value = ConnectionStatus.Error
                            _connected.value = null
                            _stats.update { it.copy(lastError = "The PS5 requested a Remote Play login PIN. Disconnect and retry pairing if this persists.") }
                        }
                        is QuitEvent -> {
                            activeConsole = null
                            _connected.value = null
                            _status.value = if (event.reason.isError) ConnectionStatus.Error else ConnectionStatus.Disconnected
                            _stats.update { it.copy(lastError = event.reasonString ?: event.reason.toString()) }
                        }
                        else -> Unit
                    }
                }
                synchronized(sessionLock) {
                    session = nativeSession
                    activeConsole = console
                }
                val result = nativeSession.start()
                if (!result.isSuccess) {
                    throw IllegalStateException("Chiaki session could not start: $result")
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.IO) {
                synchronized(sessionLock) {
                    if (session === createdSession) session = null
                    activeConsole = null
                    createdSession?.let {
                        it.stop()
                        it.dispose()
                    }
                }
            }
            _connected.value = null
            _status.value = ConnectionStatus.Error
            _stats.update { it.copy(lastError = e.message ?: "Remote Play session failed to start.") }
            throw e
        }
    }

    override suspend fun disconnect() {
        withContext(Dispatchers.IO) {
            synchronized(sessionLock) {
                val old = session
                session = null
                activeConsole = null
                if (old != null) {
                    old.stop()
                    old.dispose()
                }
            }
        }
        _connected.value = null
        _status.value = ConnectionStatus.Disconnected
    }

    override fun sendControllerState(state: PlayStationControllerState) {
        try {
            synchronized(sessionLock) {
                val active = session ?: return
                active.setControllerState(state.toChiakiState())
                state.pendingKeyboardEvents.forEach { event ->
                    when (event) {
                        is com.jsoft.controllerbridge.model.KeyboardEvent.Text -> active.keyboardSetText(event.text)
                        is com.jsoft.controllerbridge.model.KeyboardEvent.Key -> when (event.key) {
                            ConsoleKey.ENTER -> active.keyboardAccept()
                            ConsoleKey.ESCAPE -> active.keyboardReject()
                            ConsoleKey.BACKSPACE, ConsoleKey.TAB -> Unit
                        }
                    }
                }
            }
            synchronized(rateLock) {
                val now = SystemClock.elapsedRealtime()
                rateWindowFrames++
                totalInputFrames++
                if (now - rateWindowStartedAt >= 1_000L) {
                    val framesPerSecond = rateWindowFrames
                    rateWindowFrames = 0
                    rateWindowStartedAt = now
                    _stats.update {
                        it.copy(packetsSent = totalInputFrames, packetsPerSecond = framesPerSecond)
                    }
                }
            }
        } catch (e: Exception) {
            _stats.update { it.copy(lastError = "Controller input send failed: ${e.message}") }
        }
    }

    private fun PlayStationControllerState.toChiakiState(): ControllerState {
        var mask = 0U
        fun add(button: PsButton, nativeMask: UInt) {
            if (button in pressed) mask = mask or nativeMask
        }
        add(PsButton.CROSS, ControllerState.BUTTON_CROSS)
        add(PsButton.CIRCLE, ControllerState.BUTTON_MOON)
        add(PsButton.SQUARE, ControllerState.BUTTON_BOX)
        add(PsButton.TRIANGLE, ControllerState.BUTTON_PYRAMID)
        add(PsButton.DPAD_LEFT, ControllerState.BUTTON_DPAD_LEFT)
        add(PsButton.DPAD_RIGHT, ControllerState.BUTTON_DPAD_RIGHT)
        add(PsButton.DPAD_UP, ControllerState.BUTTON_DPAD_UP)
        add(PsButton.DPAD_DOWN, ControllerState.BUTTON_DPAD_DOWN)
        add(PsButton.L1, ControllerState.BUTTON_L1)
        add(PsButton.R1, ControllerState.BUTTON_R1)
        add(PsButton.L3, ControllerState.BUTTON_L3)
        add(PsButton.R3, ControllerState.BUTTON_R3)
        add(PsButton.OPTIONS, ControllerState.BUTTON_OPTIONS)
        add(PsButton.SHARE, ControllerState.BUTTON_SHARE)
        add(PsButton.TOUCHPAD_CLICK, ControllerState.BUTTON_TOUCHPAD)
        add(PsButton.PS, ControllerState.BUTTON_PS)

        val nativeTouches = Array(2) { ControllerTouch() }
        touchPoints.take(2).forEachIndexed { index, point ->
            nativeTouches[index] = ControllerTouch(
                x = (point.x.coerceIn(0f, 1f) * ControllerState.TOUCHPAD_WIDTH.toFloat()).toInt().toUShort(),
                y = (point.y.coerceIn(0f, 1f) * ControllerState.TOUCHPAD_HEIGHT.toFloat()).toInt().toUShort(),
                id = (point.id and 0x7f).toByte(),
            )
        }
        fun Float.axis(): Short = (coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()

        return ControllerState(
            buttons = mask,
            l2State = (l2.coerceIn(0f, 1f) * 255f).toInt().toUByte(),
            r2State = (r2.coerceIn(0f, 1f) * 255f).toInt().toUByte(),
            leftX = leftStick.x.axis(),
            leftY = leftStick.y.axis(),
            rightX = rightStick.x.axis(),
            rightY = rightStick.y.axis(),
            touches = nativeTouches,
        )
    }
}

/** App-private registration credentials encrypted with a per-install Android Keystore AES key. */
private class ConsoleCredentialStore(context: Context) {
    private val prefs = context.getSharedPreferences("jsoft_console_credentials", Context.MODE_PRIVATE)
    private val alias = "jsoft-chiaki-credential-key-v1"

    fun has(host: String): Boolean = prefs.contains(storageKey(host))

    fun save(host: String, registKey: ByteArray, rpKey: ByteArray) {
        require(registKey.size == 16 && rpKey.size == 16) { "Unexpected Chiaki registration key length." }
        val plain = registKey + rpKey
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.iv + cipher.doFinal(plain)
        prefs.edit().putString(storageKey(host), Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    fun load(host: String): Pair<ByteArray, ByteArray>? {
        val encoded = prefs.getString(storageKey(host), null) ?: return null
        return try {
            val blob = Base64.decode(encoded, Base64.DEFAULT)
            require(blob.size > 12)
            val iv = blob.copyOfRange(0, 12)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(blob, 12, blob.size - 12)
            require(plain.size == 32)
            plain.copyOfRange(0, 16) to plain.copyOfRange(16, 32)
        } catch (_: Exception) {
            null
        }
    }

    private fun storageKey(host: String): String =
        "host_" + Base64.encodeToString(host.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
