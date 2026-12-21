package app.kainchi.ui

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.kainchi.model.SWATCH
import app.kainchi.render.parseColor
import kotlin.math.roundToInt

fun hexColor(s: String?) = Color(parseColor(s, 0xffffffff.toInt()))

fun Color.toHex(): String {
    val r = (red * 255).roundToInt(); val g = (green * 255).roundToInt(); val b = (blue * 255).roundToInt()
    return "#%02x%02x%02x".format(r, g, b)
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 14.dp, bottom = 8.dp))
}

@Composable
fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
}

/** A labeled slider. [scale100] shows fractions as 0..100 like the web app. */
@Composable
fun LabeledSlider(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float = 1f,
    onChange: (Float) -> Unit, onDone: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(44.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(92.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive), valueRange = range,
            onValueChange = { v -> onChange(if (step >= 1f) v.roundToInt().toFloat() else (v / step).roundToInt() * step) },
            onValueChangeFinished = onDone, modifier = Modifier.weight(1f),
        )
        Text((if (step < 1f) (value * 100).roundToInt() else value.roundToInt()).toString(),
            style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
    }
}

/** Single choice as a connected row of expressive toggle buttons. */
@Composable
fun <T> Choice(options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween), modifier = modifier) {
        options.forEachIndexed { i, (v, l) ->
            ToggleButton(
                checked = v == selected, onCheckedChange = { onSelect(v) },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier.weight(1f),
            ) { Text(l, maxLines = 1) }
        }
    }
}

/** Shrinks a little while pressed and springs back, so taps feel physical. */
@Composable
fun Modifier.pressScale(source: androidx.compose.foundation.interaction.InteractionSource, down: Float = .94f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val s by androidx.compose.animation.core.animateFloatAsState(if (pressed) down else 1f,
        androidx.compose.animation.core.spring(dampingRatio = .45f, stiffness = 700f), label = "press")
    return this.graphicsLayer { scaleX = s; scaleY = s }
}

@Composable
fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) { content() }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    FilterChip(selected = on, onClick = onClick, label = { Text(label) },
        leadingIcon = if (on) ({ Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }) else null)
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** The 12 swatches, an optional "none", and a custom color picker. */
@Composable
fun Swatches(current: String?, allowNone: Boolean = false, onPick: (String?) -> Unit) {
    var picker by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (allowNone) SwatchDot(null, current == null) { onPick(null) }
        SWATCH.forEach { c -> SwatchDot(c, current.equals(c, true)) { onPick(c) } }
        val custom = current != null && SWATCH.none { it.equals(current, true) }
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .background(Brush.sweepGradient(listOf(Color(0xFFFF5A4E), Color(0xFFFFD23F), Color(0xFF4CD6A1), Color(0xFF3A86FF), Color(0xFF8E6CFF), Color(0xFFFF5A4E))))
                .border(if (custom) 3.dp else 0.dp, MaterialTheme.colorScheme.primary, CircleShape)
                .clickable { picker = true }.semantics { contentDescription = "Custom color" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Colorize, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
    }
    if (picker) ColorPickerDialog(current ?: "#ffffff", onDismiss = { picker = false }) { onPick(it); picker = false }
}

@Composable
private fun SwatchDot(c: String?, on: Boolean, onClick: () -> Unit) {
    val ring = MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(36.dp).clip(CircleShape)
            .then(if (c == null) Modifier.background(Brush.linearGradient(listOf(Color.White, Color.White, Color(0xFFEE4444), Color.White), start = Offset(0f, 0f), end = Offset(40f, 40f))) else Modifier.background(hexColor(c)))
            .border(BorderStroke(if (on) 3.dp else 1.dp, if (on) ring else MaterialTheme.colorScheme.outlineVariant), CircleShape)
            .clickable(onClick = onClick).semantics { contentDescription = c ?: "None" },
    )
}

/** Hue, saturation and brightness, plus a hex field. */
@Composable
fun ColorPickerDialog(initial: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(parseColor(initial), it) } }
    var h by remember { mutableFloatStateOf(hsv[0]) }
    var s by remember { mutableFloatStateOf(hsv[1]) }
    var v by remember { mutableFloatStateOf(hsv[2]) }
    val color = Color.hsv(h, s, v)
    var hex by remember(h, s, v) { mutableStateOf(color.toHex()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pick a color") },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(16.dp))) {
                    val update = { o: Offset, w: Float, hh: Float -> s = (o.x / w).coerceIn(0f, 1f); v = 1f - (o.y / hh).coerceIn(0f, 1f) }
                    Canvas(Modifier.matchParentSize()
                        .pointerInput(Unit) { detectTapGestures { update(it, size.width.toFloat(), size.height.toFloat()) } }
                        .pointerInput(Unit) { detectDragGestures { c, _ -> update(c.position, size.width.toFloat(), size.height.toFloat()) } }) {
                        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(h, 1f, 1f))))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        val c = Offset(s * size.width, (1 - v) * size.height)
                        drawCircle(Color.White, 12.dp.toPx(), c, style = Stroke(3.dp.toPx()))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(14.dp))) {
                    Canvas(Modifier.matchParentSize()
                        .pointerInput(Unit) { detectTapGestures { h = (it.x / size.width * 360f).coerceIn(0f, 359.9f) } }
                        .pointerInput(Unit) { detectDragGestures { c, _ -> h = (c.position.x / size.width * 360f).coerceIn(0f, 359.9f) } }) {
                        drawRect(Brush.horizontalGradient((0..6).map { Color.hsv(it * 59.99f, 1f, 1f) }))
                        drawCircle(Color.White, 11.dp.toPx(), Offset(h / 360f * size.width, size.height / 2), style = Stroke(3.dp.toPx()))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(color))
                    Spacer(Modifier.width(12.dp))
                    OutlinedTextField(hex, { t ->
                        hex = t
                        if (Regex("^#?[0-9a-fA-F]{6}$").matches(t)) {
                            val f = FloatArray(3); android.graphics.Color.colorToHSV(parseColor(if (t.startsWith("#")) t else "#$t"), f); h = f[0]; s = f[1]; v = f[2]
                        }
                    }, singleLine = true, label = { Text("Hex") }, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = { TextButton({ onPick(color.toHex()) }) { Text("Use color") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

private fun Modifier.matchParentSize() = this.then(Modifier.fillMaxWidth().aspectRatio(1f, matchHeightConstraintsFirst = true))
