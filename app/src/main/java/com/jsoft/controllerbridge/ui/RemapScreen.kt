package com.jsoft.controllerbridge.ui

import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jsoft.controllerbridge.model.PsButton
import kotlinx.coroutines.flow.first

@Composable
fun RemapScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val controller by vm.controllerState.collectAsStateWithLifecycle()
    var listening by remember { mutableStateOf<PsButton?>(null) }

    // Learn the next physical key press for the button being rebound.
    LaunchedEffect(listening) {
        val target = listening ?: return@LaunchedEffect
        val keyCode = vm.rawKeys.first()
        vm.rebind(keyCode, target)
        listening = null
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard("Analog sticks") {
            DeadzoneSlider("Left stick deadzone", profile.leftDeadzone, vm::setLeftDeadzone)
            DeadzoneSlider("Right stick deadzone", profile.rightDeadzone, vm::setRightDeadzone)
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                StickView("L", controller.leftStick)
                StickView("R", controller.rightStick)
            }
        }

        SectionCard("Presets") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = vm::applyNintendoLayout) { Text("Nintendo layout") }
                OutlinedButton(onClick = vm::resetBindings) { Text("Reset all") }
            }
            Text(
                "Nintendo layout swaps A↔B and X↔Y so physical positions match PlayStation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard("Button mapping") {
            PsButton.entries.forEachIndexed { i, button ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                val keys = profile.keysFor(button)
                val isListening = listening == button
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${button.symbol}  ${button.label}", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            when {
                                isListening -> "Press a button on your controller…"
                                keys.isEmpty() -> "Unbound"
                                else -> keys.joinToString(" + ") { KeyEvent.keyCodeToString(it).removePrefix("KEYCODE_") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isListening) {
                        OutlinedButton(onClick = { listening = null }) { Text("Cancel") }
                    } else {
                        Button(onClick = { listening = button }) { Text("Rebind") }
                    }
                }
            }
            Text(
                "Analog triggers and sticks are detected automatically; remapping applies to digital buttons.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DeadzoneSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text("${(value * 100).toInt()}%", color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = 0f..0.5f)
    }
}
