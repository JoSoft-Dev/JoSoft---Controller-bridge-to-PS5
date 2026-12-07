package com.jsoft.controllerbridge.model

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

/** Logical PlayStation controls. L2/R2 are here so they can be remapped from digital keys. */
enum class PsButton(val label: String, val symbol: String) {
    CROSS("Cross", "✕"),
    CIRCLE("Circle", "○"),
    SQUARE("Square", "□"),
    TRIANGLE("Triangle", "△"),
    L1("L1", "L1"),
    R1("R1", "R1"),
    L2("L2 (trigger)", "L2"),
    R2("R2 (trigger)", "R2"),
    L3("L3 (stick click)", "L3"),
    R3("R3 (stick click)", "R3"),
    SHARE("Create / Share", "SHR"),
    OPTIONS("Options", "OPT"),
    PS("PS", "PS"),
    TOUCHPAD_CLICK("Touchpad click", "PAD"),
    DPAD_UP("D-Pad Up", "↑"),
    DPAD_DOWN("D-Pad Down", "↓"),
    DPAD_LEFT("D-Pad Left", "←"),
    DPAD_RIGHT("D-Pad Right", "→");

    /** L2/R2 never appear in [PlayStationControllerState.pressed]; they drive the analog triggers. */
    val isTrigger: Boolean get() = this == L2 || this == R2
}

/** Stick deflection in [-1, 1]. Android convention: +y is DOWN. */
@Immutable
data class StickState(val x: Float = 0f, val y: Float = 0f) {
    companion object { val Zero = StickState() }
}

/** Touchpad finger position, normalized to [0, 1] across the pad. */
@Immutable
data class TouchPoint(val id: Int, val x: Float, val y: Float)

enum class ConsoleKey { ENTER, BACKSPACE, ESCAPE, TAB }

/** One-shot keyboard/text input destined for the console's on-screen keyboard. */
sealed interface KeyboardEvent {
    data class Text(val text: String) : KeyboardEvent
    data class Key(val key: ConsoleKey) : KeyboardEvent
}

@Immutable
data class PlayStationControllerState(
    val pressed: Set<PsButton> = emptySet(),
    val l2: Float = 0f,
    val r2: Float = 0f,
    val leftStick: StickState = StickState.Zero,
    val rightStick: StickState = StickState.Zero,
    val touchPoints: List<TouchPoint> = emptyList(),
    /** Delivered exactly once, in the first frame that is handed to the transport. */
    val pendingKeyboardEvents: List<KeyboardEvent> = emptyList(),
    val sequence: Long = 0L,
) {
    fun isPressed(button: PsButton): Boolean = button in pressed

    /** True when everything except the frame counter is identical. */
    fun sameInputAs(other: PlayStationControllerState): Boolean =
        copy(sequence = 0L) == other.copy(sequence = 0L)

    companion object { val Neutral = PlayStationControllerState() }
}

// Wire-format helpers for Phase 2 (DualShock/DualSense report bytes, 0..255, 128 = center).
val StickState.xByte: Int get() = ((x + 1f) * 127.5f).roundToInt().coerceIn(0, 255)
val StickState.yByte: Int get() = ((y + 1f) * 127.5f).roundToInt().coerceIn(0, 255)
val Float.triggerByte: Int get() = (this * 255f).roundToInt().coerceIn(0, 255)
