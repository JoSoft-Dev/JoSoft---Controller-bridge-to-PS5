package com.jsoft.controllerbridge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PsBlue = Color(0xFF3D8BFF)
val OledBlack = Color(0xFF000000)
val CardSurface = Color(0xFF0E0E12)
val CardSurfaceHigh = Color(0xFF181820)

private val Scheme = darkColorScheme(
    primary = PsBlue,
    onPrimary = Color.Black,
    secondary = Color(0xFF7BE0C3),
    background = OledBlack,
    onBackground = Color(0xFFECECF1),
    surface = CardSurface,
    onSurface = Color(0xFFECECF1),
    surfaceVariant = CardSurfaceHigh,
    onSurfaceVariant = Color(0xFF9A9AA8),
    outline = Color(0xFF3A3A46),
    error = Color(0xFFFF6B6B),
)

@Composable
fun JsoftTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
