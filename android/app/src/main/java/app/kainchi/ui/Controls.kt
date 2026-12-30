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
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.OutlinedButton as M3OutlinedButton
import androidx.compose.material3.TextButton as M3TextButton
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(top = 20.dp, bottom = 8.dp))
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
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(92.dp))
        ThinSlider(value.coerceIn(range.start, range.endInclusive), range,
            { v -> onChange(if (step >= 1f) v.roundToInt().toFloat() else (v / step).roundToInt() * step) }, onDone, Modifier.weight(1f).semantics { contentDescription = label })
        Text((if (step < 1f) (value * 100).roundToInt() else value.roundToInt()).toString(),
            style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
    }
}

/** A thin track and a round thumb. */
@Composable
fun ThinSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val state = remember(range.start, range.endInclusive) { SliderState(value = value, trackRange = range) }
    state.value = value
    Slider(state = state, onValueChange = onChange, modifier = modifier, onValueChangeFinished = onDone,
        thumb = { Box(Modifier.size(20.dp).clip(CircleShape).background(cs.primary)) },
        track = { st ->
            SliderDefaults.Track(sliderState = st, modifier = Modifier.height(3.dp), thumbTrackGapSize = 0.dp, drawStopIndicator = null, drawTick = { _, _ -> },
                colors = SliderDefaults.colors(activeTrackColor = cs.primary, inactiveTrackColor = cs.outlineVariant))
        })
}

/** Single choice: segments in one quiet track. */
@Composable
fun <T> Choice(options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(modifier.height(44.dp).clip(ControlShape).background(cs.surfaceContainerHigh).padding(3.dp)) {
        options.forEach { (v, l) ->
            val on = v == selected
            val bg by animateColorAsState(if (on) cs.primary else Color.Transparent, tween(120), label = "segment")
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(9.dp)).background(bg)
                .selectable(on, role = Role.RadioButton) { onSelect(v) }, contentAlignment = Alignment.Center) {
                Text(l, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = if (on) cs.onPrimary else cs.onSurfaceVariant)
            }
        }
    }
}

/** Gives a little under the finger. */
@Composable
fun Modifier.pressScale(source: InteractionSource, down: Float = .97f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) down else 1f, tween(if (pressed) 90 else 160), label = "press")
    return this.graphicsLayer { scaleX = s; scaleY = s }
}

@Composable
fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (on) cs.primary else cs.surfaceContainerHigh, tween(120), label = "chip")
    Box(Modifier.height(40.dp).clip(ControlShape).background(bg).selectable(on, role = Role.Button, onClick = onClick).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        Text(label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge, color = if (on) cs.onPrimary else cs.onSurface)
    }
}

/* ---- Buttons: ink for the one main action, tonal and outlined for the rest ---- */
private val ButtonPad = PaddingValues(horizontal = 18.dp, vertical = 8.dp)

@Composable
fun Button(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonPad, content: @Composable RowScope.() -> Unit) =
    M3Button(onClick, modifier, enabled, ControlShape, colors, elevation = null, contentPadding = contentPadding, content = content)

@Composable
fun FilledTonalButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, contentPadding: PaddingValues = ButtonPad, content: @Composable RowScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    M3Button(onClick, modifier, enabled, ControlShape, ButtonDefaults.buttonColors(containerColor = cs.surfaceContainerHighest, contentColor = cs.onSurface), elevation = null, contentPadding = contentPadding, content = content)
}

@Composable
fun OutlinedButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, contentPadding: PaddingValues = ButtonPad, content: @Composable RowScope.() -> Unit) =
    M3OutlinedButton(onClick, modifier, enabled, ControlShape, ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), contentPadding = contentPadding, content = content)

@Composable
fun TextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    M3TextButton(onClick, modifier, enabled, ControlShape, ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), content = content)

/** An on or off button, such as bold. */
@Composable
fun ToggleButton(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    M3Button({ onCheckedChange(!checked) }, modifier.semantics { selected = checked }, true, ControlShape,
        ButtonDefaults.buttonColors(containerColor = if (checked) cs.primary else cs.surfaceContainerHighest, contentColor = if (checked) cs.onPrimary else cs.onSurface),
        elevation = null, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), content = content)
}

/** The grip at the top of a sheet. */
@Composable
fun SheetHandle(modifier: Modifier = Modifier) = Box(Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.Center) {
    Box(modifier.size(32.dp, 4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
}

/** A plain ring while something is being worked on. */
@Composable
fun Busy(modifier: Modifier = Modifier) = CircularProgressIndicator(modifier, strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurface, trackColor = Color.Transparent)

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
                .then(if (custom) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape).border(5.dp, MaterialTheme.colorScheme.surface, CircleShape) else Modifier)
                .clickable { picker = true }.semantics { contentDescription = "Custom color" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Colorize, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
    }
    if (picker) ColorPickerDialog(current ?: "#ffffff", onDismiss = { picker = false }) { onPick(it); picker = false }
}

@Composable
private fun SwatchDot(c: String?, on: Boolean, onClick: () -> Unit) {
    val ring = MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(36.dp).clip(CircleShape)
            .then(if (c == null) Modifier.background(Brush.linearGradient(listOf(Color.White, Color.White, Color(0xFFEE4444), Color.White), start = Offset(0f, 0f), end = Offset(40f, 40f))) else Modifier.background(hexColor(c)))
            .then(if (on) Modifier.border(3.dp, ring, CircleShape).border(5.dp, MaterialTheme.colorScheme.surface, CircleShape) else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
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
                Box(Modifier.fillMaxWidth().aspectRatio(1.4f).clip(ControlShape)) {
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
                Box(Modifier.fillMaxWidth().height(28.dp).clip(ControlShape)) {
                    Canvas(Modifier.matchParentSize()
                        .pointerInput(Unit) { detectTapGestures { h = (it.x / size.width * 360f).coerceIn(0f, 359.9f) } }
                        .pointerInput(Unit) { detectDragGestures { c, _ -> h = (c.position.x / size.width * 360f).coerceIn(0f, 359.9f) } }) {
                        drawRect(Brush.horizontalGradient((0..6).map { Color.hsv(it * 59.99f, 1f, 1f) }))
                        drawCircle(Color.White, 11.dp.toPx(), Offset(h / 360f * size.width, size.height / 2), style = Stroke(3.dp.toPx()))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(ControlShape).background(color))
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
