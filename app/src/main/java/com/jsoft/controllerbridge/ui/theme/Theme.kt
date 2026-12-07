package com.jsoft.controllerbridge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PsBlue = Color(0xFF4A91FF)
val OledBlack = Color(0xFF0B0F14)
val CardSurface = Color(0xFF141A22)
val CardSurfaceHigh = Color(0xFF1D2632)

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
    outline = Color(0xFF293544),
    error = Color(0xFFFF6B6B),
)

@Composable
fun JsoftTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
