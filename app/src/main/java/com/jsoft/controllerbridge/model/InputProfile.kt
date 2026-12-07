package com.jsoft.controllerbridge.model

import android.view.KeyEvent
import androidx.compose.runtime.Immutable

@Immutable
data class Macro(val label: String, val text: String)

/** User-editable mapping + tuning, persisted in DataStore. */
@Immutable
data class InputProfile(
    /** Android keyCode -> PlayStation control. */
    val buttonMap: Map<Int, PsButton>,
    val leftDeadzone: Float,
    val rightDeadzone: Float,
    val macros: List<Macro>,
) {
    fun keysFor(button: PsButton): List<Int> =
        buttonMap.filterValues { it == button }.keys.sorted()

    /** Binds [keyCode] to [button], replacing any previous keys bound to that button. */
    fun withBinding(keyCode: Int, button: PsButton): InputProfile {
        val cleaned = buttonMap.filterValues { it != button }.toMutableMap()
        cleaned[keyCode] = button
        return copy(buttonMap = cleaned)
    }

    /** Swaps A<->B and X<->Y (Nintendo physical layout -> PS face buttons). */
    fun withNintendoLayout(): InputProfile = copy(
        buttonMap = buttonMap + mapOf(
            KeyEvent.KEYCODE_BUTTON_A to PsButton.CIRCLE,
            KeyEvent.KEYCODE_BUTTON_B to PsButton.CROSS,
            KeyEvent.KEYCODE_BUTTON_X to PsButton.TRIANGLE,
            KeyEvent.KEYCODE_BUTTON_Y to PsButton.SQUARE,
        )
    )

    companion object {
        val DefaultButtonMap: Map<Int, PsButton> = mapOf(
            KeyEvent.KEYCODE_BUTTON_A to PsButton.CROSS,
            KeyEvent.KEYCODE_BUTTON_B to PsButton.CIRCLE,
            KeyEvent.KEYCODE_BUTTON_X to PsButton.SQUARE,
            KeyEvent.KEYCODE_BUTTON_Y to PsButton.TRIANGLE,
            KeyEvent.KEYCODE_BUTTON_L1 to PsButton.L1,
            KeyEvent.KEYCODE_BUTTON_R1 to PsButton.R1,
            KeyEvent.KEYCODE_BUTTON_L2 to PsButton.L2,
            KeyEvent.KEYCODE_BUTTON_R2 to PsButton.R2,
            KeyEvent.KEYCODE_BUTTON_THUMBL to PsButton.L3,
            KeyEvent.KEYCODE_BUTTON_THUMBR to PsButton.R3,
            KeyEvent.KEYCODE_BUTTON_SELECT to PsButton.SHARE,
            KeyEvent.KEYCODE_BUTTON_START to PsButton.OPTIONS,
            KeyEvent.KEYCODE_BUTTON_MODE to PsButton.PS,
            KeyEvent.KEYCODE_DPAD_UP to PsButton.DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN to PsButton.DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT to PsButton.DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT to PsButton.DPAD_RIGHT,
        )

        val DefaultMacros: List<Macro> = listOf(
            Macro("Ready", "/p Ready!"),
            Macro("Thanks", "/p Thanks everyone, GG!"),
            Macro("o/", "/s o/"),
            Macro("FC hello", "/fc Hello FC!"),
            Macro("BRB", "/p brb 2 min"),
        )

        fun default() = InputProfile(DefaultButtonMap, 0.08f, 0.08f, DefaultMacros)
    }
}
