package com.jsoft.controllerbridge.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jsoft.controllerbridge.model.Macro
import com.jsoft.controllerbridge.model.PsButton
import com.jsoft.controllerbridge.model.StickState
import com.jsoft.controllerbridge.model.TouchPoint
import kotlin.math.hypot

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.weight(1f),
                )
                action?.invoke()
            }
            content()
        }
    }
}

@Composable
fun StickView(label: String, stick: StickState, size: Dp = 88.dp) {
    val ring = MaterialTheme.colorScheme.outline
    val dot = MaterialTheme.colorScheme.primary
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f
            drawCircle(ring, radius = r - 2f, style = Stroke(width = 3f))
            drawCircle(
                dot,
                radius = r * 0.22f,
                center = Offset(center.x + stick.x * r * 0.78f, center.y + stick.y * r * 0.78f),
            )
        }
        Text(
            "$label  ${"%+.2f".format(stick.x)} ${"%+.2f".format(stick.y)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ButtonChip(button: PsButton, pressed: Boolean) {
    val bg = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (pressed) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(button.symbol, color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

/** DualSense-style touchpad. Swipes publish normalized finger positions; a quick tap is a click. */
@Composable
fun TouchpadArea(
    points: List<TouchPoint>,
    onTouch: (List<TouchPoint>) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnTouch by rememberUpdatedState(onTouch)
    val currentOnClick by rememberUpdatedState(onClick)
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    var moved = false
                    var lastTime = down.uptimeMillis
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    currentOnTouch(
                        listOf(TouchPoint(0, (down.position.x / w).coerceIn(0f, 1f), (down.position.y / h).coerceIn(0f, 1f)))
                    )
                    do {
                        val event = awaitPointerEvent()
                        val active = event.changes.filter { it.pressed }.take(2)
                        currentOnTouch(
                            active.mapIndexed { i, c ->
                                TouchPoint(i, (c.position.x / w).coerceIn(0f, 1f), (c.position.y / h).coerceIn(0f, 1f))
                            }
                        )
                        event.changes.forEach { c ->
                            lastTime = c.uptimeMillis
                            val d = c.position - down.position
                            if (hypot(d.x, d.y) > viewConfiguration.touchSlop) moved = true
                            c.consume()
                        }
                    } while (event.changes.any { it.pressed })
                    currentOnTouch(emptyList())
                    if (!moved && lastTime - down.uptimeMillis < 250L) currentOnClick()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "TOUCHPAD  ·  swipe  ·  tap to click",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
        Canvas(Modifier.fillMaxSize()) {
            points.forEach {
                drawCircle(accent.copy(alpha = 0.35f), radius = 44f, center = Offset(it.x * size.width, it.y * size.height))
                drawCircle(accent, radius = 14f, center = Offset(it.x * size.width, it.y * size.height))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MacroChip(macro: Macro, enabled: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(
        Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(50))
            .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(macro.label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StatusDot(color: Color) {
    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
}

/** Create / edit / delete a quick-chat macro. [initial] == null means "new". */
@Composable
fun MacroDialog(
    initial: Macro?,
    onSave: (Macro) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var label by remember { mutableStateOf(initial?.label.orEmpty()) }
    var text by remember { mutableStateOf(initial?.text.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(if (initial == null) "New quick chat" else "Edit quick chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(label, { label = it }, label = { Text("Button label") }, singleLine = true)
                OutlinedTextField(text, { text = it }, label = { Text("Text sent (Enter is added)") }, minLines = 2)
            }
        },
        confirmButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                TextButton(
                    enabled = label.isNotBlank() && text.isNotBlank(),
                    onClick = { onSave(Macro(label.trim(), text.trim())) },
                ) { Text("Save") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
