package com.jsoft.controllerbridge.input

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.jsoft.controllerbridge.model.InputProfile
import com.jsoft.controllerbridge.model.KeyboardEvent
import com.jsoft.controllerbridge.model.PlayStationControllerState
import com.jsoft.controllerbridge.model.PsButton
import com.jsoft.controllerbridge.model.StickState
import com.jsoft.controllerbridge.model.TouchPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.EnumSet
import kotlin.math.hypot
import kotlin.math.max

/**
 * Captures external gamepad input (KeyEvent / MotionEvent), applies the user's remapping and
 * deadzones, and publishes [PlayStationControllerState] snapshots.
 *
 * Wiring: forward Activity.dispatchKeyEvent / dispatchGenericMotionEvent to [onKeyEvent] /
 * [onMotionEvent]; call [start] once with a sink (the transport).
 *
 * The loop ticks every 8 ms (125 Hz). A frame is sent immediately on any change and at least
 * every 16 ms (>= 60 Hz) as a heartbeat while the sink is ready.
 */
class GamepadInputManager(private val profile: StateFlow<InputProfile>) {

    private val lock = Any()
    private val heldKeys = HashSet<Int>()
    private var leftX = 0f
    private var leftY = 0f
    private var rightX = 0f
    private var rightY = 0f
    private var analogL2 = 0f
    private var analogR2 = 0f
    private var hatX = 0f
    private var hatY = 0f
    private var touchPoints: List<TouchPoint> = emptyList()
    private var touchpadClick = false
    private val keyboardQueue = ArrayDeque<KeyboardEvent>()

    private val _state = MutableStateFlow(PlayStationControllerState.Neutral)
    /** Latest input snapshot, for UI feedback. Updated only when something changes. */
    val state: StateFlow<PlayStationControllerState> = _state.asStateFlow()

    private val _rawKeys = MutableSharedFlow<Int>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** Raw Android keyCodes as they are pressed; used by the remap screen to learn bindings. */
    val rawKeyPresses: SharedFlow<Int> = _rawKeys.asSharedFlow()

    private val _activeDevice = MutableStateFlow<String?>(null)
    val activeDevice: StateFlow<String?> = _activeDevice.asStateFlow()

    private var job: Job? = null

    // ---------------------------------------------------------------- Android event entry points

    /** Returns true if the event came from a gamepad and was consumed. */
    fun onKeyEvent(event: KeyEvent): Boolean {
        if (!isGamepadSource(event.source)) return false
        noteDevice(event.device)
        val code = event.keyCode
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                synchronized(lock) { heldKeys.add(code) }
                if (event.repeatCount == 0) _rawKeys.tryEmit(code)
            }
            KeyEvent.ACTION_UP -> synchronized(lock) { heldKeys.remove(code) }
        }
        return true
    }

    /** Returns true if the event came from a joystick and was consumed. */
    fun onMotionEvent(event: MotionEvent): Boolean {
        if (!hasSource(event.source, InputDevice.SOURCE_JOYSTICK) || event.action != MotionEvent.ACTION_MOVE) {
            return false
        }
        noteDevice(event.device)
        // Pads expose the right stick as RX/RY (Xbox, Switch Pro) or Z/RZ (DualShock-style).
        val hasRx = event.device?.getMotionRange(MotionEvent.AXIS_RX, event.source) != null
        val rxAxis = if (hasRx) MotionEvent.AXIS_RX else MotionEvent.AXIS_Z
        val ryAxis = if (hasRx) MotionEvent.AXIS_RY else MotionEvent.AXIS_RZ

        var lt = max(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))
        var rt = max(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))
        if (hasRx) { // triggers may be reported on Z / RZ
            lt = max(lt, event.getAxisValue(MotionEvent.AXIS_Z))
            rt = max(rt, event.getAxisValue(MotionEvent.AXIS_RZ))
        }

        synchronized(lock) {
            leftX = event.getAxisValue(MotionEvent.AXIS_X)
            leftY = event.getAxisValue(MotionEvent.AXIS_Y)
            rightX = event.getAxisValue(rxAxis)
            rightY = event.getAxisValue(ryAxis)
            analogL2 = lt.coerceIn(0f, 1f)
            analogR2 = rt.coerceIn(0f, 1f)
            hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        }
        return true
    }

    // ---------------------------------------------------------------- On-screen inputs

    fun setTouchPoints(points: List<TouchPoint>) = synchronized(lock) { touchPoints = points }

    fun setTouchpadClick(down: Boolean) = synchronized(lock) { touchpadClick = down }

    fun queueKeyboard(events: List<KeyboardEvent>) = synchronized(lock) {
        keyboardQueue.addAll(events)
        while (keyboardQueue.size > MAX_QUEUED_KEYBOARD_EVENTS) keyboardQueue.removeFirst()
    }

    /** Clears all held inputs (call when the activity pauses so nothing sticks). */
    fun releaseAll() = synchronized(lock) {
        heldKeys.clear()
        leftX = 0f; leftY = 0f; rightX = 0f; rightY = 0f
        analogL2 = 0f; analogR2 = 0f; hatX = 0f; hatY = 0f
        touchPoints = emptyList(); touchpadClick = false
    }

    // ---------------------------------------------------------------- Emission loop

    /**
     * @param canSend whether the sink currently accepts frames (e.g. transport is connected);
     *                keyboard events stay queued until it is true.
     * @param sink    receives frames at >= 60 Hz while [canSend] is true.
     */
    fun start(scope: CoroutineScope, canSend: () -> Boolean, sink: (PlayStationControllerState) -> Unit) {
        stop()
        job = scope.launch(Dispatchers.Default) {
            var last = PlayStationControllerState.Neutral
            var lastSendAt = 0L
            var sequence = 0L
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                val sending = canSend()
                val snap = snapshot(drainKeyboard = sending)
                val changed = !snap.sameInputAs(last)
                if (changed) _state.value = snap.copy(sequence = sequence)
                if (sending && (changed || now - lastSendAt >= HEARTBEAT_MS)) {
                    sequence++
                    sink(snap.copy(sequence = sequence))
                    lastSendAt = now
                }
                last = snap
                delay(TICK_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    // ---------------------------------------------------------------- Internals

    private fun snapshot(drainKeyboard: Boolean): PlayStationControllerState {
        val p = profile.value
        synchronized(lock) {
            val pressed = EnumSet.noneOf(PsButton::class.java)
            var l2Digital = false
            var r2Digital = false
            for (key in heldKeys) {
                when (val button = p.buttonMap[key]) {
                    null -> Unit
                    PsButton.L2 -> l2Digital = true
                    PsButton.R2 -> r2Digital = true
                    else -> pressed.add(button)
                }
            }
            if (hatX < -HAT_THRESHOLD) pressed.add(PsButton.DPAD_LEFT)
            if (hatX > HAT_THRESHOLD) pressed.add(PsButton.DPAD_RIGHT)
            if (hatY < -HAT_THRESHOLD) pressed.add(PsButton.DPAD_UP)
            if (hatY > HAT_THRESHOLD) pressed.add(PsButton.DPAD_DOWN)
            if (touchpadClick) pressed.add(PsButton.TOUCHPAD_CLICK)

            val keyboard = if (drainKeyboard && keyboardQueue.isNotEmpty()) {
                keyboardQueue.toList().also { keyboardQueue.clear() }
            } else emptyList()

            return PlayStationControllerState(
                pressed = pressed.toSet(),
                l2 = trigger(max(analogL2, if (l2Digital) 1f else 0f)),
                r2 = trigger(max(analogR2, if (r2Digital) 1f else 0f)),
                leftStick = radialDeadzone(leftX, leftY, p.leftDeadzone),
                rightStick = radialDeadzone(rightX, rightY, p.rightDeadzone),
                touchPoints = touchPoints,
                pendingKeyboardEvents = keyboard,
            )
        }
    }

    private fun noteDevice(device: InputDevice?) {
        val name = device?.name ?: return
        if (_activeDevice.value != name) _activeDevice.value = name
    }

    private fun trigger(v: Float) = if (v < TRIGGER_DEADZONE) 0f else v

    private fun isGamepadSource(source: Int) =
        hasSource(source, InputDevice.SOURCE_GAMEPAD) ||
            hasSource(source, InputDevice.SOURCE_JOYSTICK) ||
            hasSource(source, InputDevice.SOURCE_DPAD)

    private fun hasSource(source: Int, mask: Int) = (source and mask) == mask

    private companion object {
        const val TICK_MS = 8L
        const val HEARTBEAT_MS = 16L
        const val HAT_THRESHOLD = 0.5f
        const val TRIGGER_DEADZONE = 0.04f
        const val MAX_QUEUED_KEYBOARD_EVENTS = 64
    }
}

/** Radial deadzone with rescaling so output ramps smoothly from 0 at the edge of the deadzone. */
internal fun radialDeadzone(x: Float, y: Float, deadzone: Float): StickState {
    val magnitude = hypot(x, y)
    if (magnitude <= deadzone || magnitude == 0f) return StickState.Zero
    val scaled = ((magnitude - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
    val factor = scaled / magnitude
    return StickState(x * factor, y * factor)
}
