package app.kainchi.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import app.kainchi.model.SWATCH
import app.kainchi.render.parseColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

fun hexColor(s: String?) = Color(parseColor(s, 0xffffffff.toInt()))

fun Color.toHex(): String {
    val r = (red * 255).roundToInt(); val g = (green * 255).roundToInt(); val b = (blue * 255).roundToInt()
    return "#%02x%02x%02x".format(r, g, b)
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface,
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
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(46.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(92.dp))
        ThinSlider(value.coerceIn(range.start, range.endInclusive), range,
            { v -> onChange(if (step >= 1f) v.roundToInt().toFloat() else (v / step).roundToInt() * step) }, onDone, Modifier.weight(1f).semantics { contentDescription = label })
        Text((if (step < 1f) (value * 100).roundToInt() else value.roundToInt()).toString(),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
    }
}

/** A thin track and a round thumb. */
@Composable
fun ThinSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val state = remember(range.start, range.endInclusive) { SliderState(value = value, trackRange = range) }
    state.value = value
    val src = remember { MutableInteractionSource() }
    Slider(state = state, onValueChange = onChange, modifier = modifier, onValueChangeFinished = onDone,
        interactionSource = src,
        thumb = {
            val held by src.collectIsDraggedAsState(); val k by animateFloatAsState(if (held) 1.18f else 1f, touch(), label = "thumb")
            Box(Modifier.graphicsLayer { scaleX = k; scaleY = k }.shadow(4.dp, CircleShape, ambientColor = Shade, spotColor = Shade).size(24.dp).background(cs.onPrimary, CircleShape).padding(3.dp).background(cs.primary, CircleShape))
        },
        track = { st ->
            SliderDefaults.Track(sliderState = st, modifier = Modifier.height(3.dp), thumbTrackGapSize = 0.dp, drawStopIndicator = null, drawTick = { _, _ -> },
                colors = SliderDefaults.colors(activeTrackColor = cs.primary, inactiveTrackColor = cs.surfaceContainerHighest))
        })
}

/** What quiet controls are filled with: pearl on a panel or sheet, rose on the page. */
val LocalQuiet = compositionLocalOf { Look.paper.bg3 }

/** Single choice: segments in one track, with a pill that glides to the chosen one. */
@Composable
fun <T> Choice(options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val at = options.indexOfFirst { it.first == selected }
    val x by animateFloatAsState(at.coerceAtLeast(0).toFloat(), lively(), label = "segment")
    Row(modifier.height(44.dp).clip(Pill).background(LocalQuiet.current).padding(4.dp).drawBehind {
        if (at >= 0) { val w = size.width / options.size; drawRoundRect(cs.primary, Offset((x * w).coerceIn(0f, size.width - w), 0f), Size(w, size.height), CornerRadius(size.height / 2)) }
    }) {
        options.forEach { (v, l) ->
            val on = v == selected
            val ink by animateColorAsState(if (on) cs.onPrimary else cs.onSurfaceVariant, label = "segment ink")
            Box(Modifier.weight(1f).fillMaxHeight().clip(Pill).selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton) { onSelect(v) }, contentAlignment = Alignment.Center) {
                Text(l, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = ink)
            }
        }
    }
}

@Composable
fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
fun Chip(label: String, on: Boolean, fill: Color = LocalQuiet.current, onColor: Color = MaterialTheme.colorScheme.primary, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme; val src = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (on) onColor else fill, label = "chip")
    val ink by animateColorAsState(if (on) cs.onPrimary else cs.onSurface, label = "chip ink")
    Box(Modifier.pressScale(src).height(40.dp).clip(Pill).background(bg).selectable(on, src, null, role = Role.Button, onClick = onClick).padding(horizontal = 17.dp), contentAlignment = Alignment.Center) {
        Text(label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

/* ---- Buttons: the accent for the one main action, quiet pills for the rest ---- */
@Composable
private fun PillButton(onClick: () -> Unit, modifier: Modifier, enabled: Boolean, fill: Color, ink: Color, big: Boolean, content: @Composable RowScope.() -> Unit) {
    val src = remember { MutableInteractionSource() }; val cs = MaterialTheme.colorScheme
    M3Button(onClick, modifier.pressScale(src).heightIn(min = if (big) 54.dp else 42.dp), enabled, Pill,
        ButtonDefaults.buttonColors(containerColor = fill, contentColor = ink, disabledContainerColor = cs.surfaceContainer, disabledContentColor = cs.onSurfaceVariant),
        elevation = null, contentPadding = PaddingValues(horizontal = if (big) 24.dp else 17.dp), interactionSource = src) {
        CompositionLocalProvider(LocalTextStyle provides if (big) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall) { content() }
    }
}

@Composable
fun Button(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, big: Boolean = false, content: @Composable RowScope.() -> Unit) =
    PillButton(onClick, modifier, enabled, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, big, content)

@Composable
fun QuietButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, big: Boolean = false, content: @Composable RowScope.() -> Unit) =
    PillButton(onClick, modifier, enabled, LocalQuiet.current, MaterialTheme.colorScheme.onSurface, big, content)

/** An on or off button, such as bold. */
@Composable
fun ToggleButton(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (checked) cs.primary else LocalQuiet.current, label = "toggle")
    PillButton({ onCheckedChange(!checked) }, modifier.semantics { selected = checked }, true, bg, if (checked) cs.onPrimary else cs.onSurface, false, content)
}

/** A round icon button with the same give as the rest. */
@Composable
fun RoundButton(icon: ImageVector, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, on: Boolean = false, tint: Color = MaterialTheme.colorScheme.onSurface, size: Dp = 44.dp, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }; val cs = MaterialTheme.colorScheme
    Box(modifier.pressScale(src, .9f).size(size).clip(CircleShape).background(if (on) cs.primary else Color.Transparent).clickable(src, ripple(), enabled, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(22.dp), tint = (if (on) cs.onPrimary else tint).copy(alpha = if (enabled) 1f else .35f))
    }
}

/**
 * A sheet that springs up from the bottom, for questions and small forms.
 * [content] gets a function that slides the sheet away first, then does what it is given.
 */
@Composable
fun BottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit) {
    val a = remember { Animatable(0f) }; val scope = rememberCoroutineScope(); val cs = MaterialTheme.colorScheme
    var going by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { a.animateTo(1f, lively()) }
    val close = { then: () -> Unit -> if (!going) { going = true; scope.launch { a.animateTo(0f, tween(180)); onDismiss(); then() } } }
    Dialog({ close {} }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val w = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { w?.setDimAmount(0f); w?.setWindowAnimations(0)
            w?.let { WindowCompat.getInsetsController(it, it.decorView) }?.apply { isAppearanceLightStatusBars = Look.paper.light; isAppearanceLightNavigationBars = Look.paper.light } }
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Scrim, alpha = a.value.coerceIn(0f, 1f)) }.pointerInput(Unit) { detectTapGestures { close {} } }, contentAlignment = Alignment.BottomCenter) {
            // the paper runs a little past the edge, so the spring never shows a gap
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().offset(y = 40.dp).graphicsLayer { translationY = (1 - a.value) * size.height }
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)).background(cs.surfaceContainer).pointerInput(Unit) { detectTapGestures { } }
                .imePadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 64.dp)) {
                CompositionLocalProvider(LocalQuiet provides cs.surfaceContainerHighest, LocalContentColor provides cs.onSurface) { content(close) }
            }
        }
    }
}

/** Light status bar icons while this is on screen. */
@Composable
fun PaleBars() {
    val w = LocalActivity.current?.window ?: return
    DisposableEffect(w) {
        val bars = WindowCompat.getInsetsController(w, w.decorView)
        bars.isAppearanceLightStatusBars = false; bars.isAppearanceLightNavigationBars = false
        onDispose { bars.isAppearanceLightStatusBars = Look.paper.light; bars.isAppearanceLightNavigationBars = Look.paper.light }
    }
}

/** A question with two answers. */
@Composable
fun AskSheet(title: String, body: String, yes: String, no: String, onDismiss: () -> Unit, onYes: () -> Unit) = BottomSheet(onDismiss) { close ->
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuietButton({ close {} }, big = true) { Text(no) }
        Button({ close(onYes) }, Modifier.weight(1f), big = true) { Text(yes) }
    }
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
            Modifier.size(40.dp).clip(CircleShape)
                .background(Brush.sweepGradient(listOf(Color(0xFFFF5A4E), Color(0xFFFFD23F), Color(0xFF4CD6A1), Color(0xFF3A86FF), Color(0xFF8E6CFF), Color(0xFFFF5A4E))))
                .then(if (custom) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape).border(5.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape) else Modifier)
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
        Modifier.size(40.dp).clip(CircleShape)
            .then(if (c == null) Modifier.background(Brush.linearGradient(listOf(Color.White, Color.White, Color(0xFFEE4444), Color.White), start = Offset(0f, 0f), end = Offset(40f, 40f))) else Modifier.background(hexColor(c)))
            .then(if (on) Modifier.border(3.dp, ring, CircleShape).border(5.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape) else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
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
    BottomSheet(onDismiss) { close ->
        Text("Pick a color", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 16.dp))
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
            Box(Modifier.size(48.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(hex, { t ->
                hex = t
                if (Regex("^#?[0-9a-fA-F]{6}$").matches(t)) {
                    val f = FloatArray(3); android.graphics.Color.colorToHSV(parseColor(if (t.startsWith("#")) t else "#$t"), f); h = f[0]; s = f[1]; v = f[2]
                }
            }, singleLine = true, label = { Text("Hex") }, shape = ControlShape, modifier = Modifier.weight(1f))
        }
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton({ close {} }, big = true) { Text("Cancel") }
            Button({ close { onPick(color.toHex()) } }, Modifier.weight(1f), big = true) { Text("Use color") }
        }
    }
}

private fun Modifier.matchParentSize() = this.then(Modifier.fillMaxWidth().aspectRatio(1f, matchHeightConstraintsFirst = true))
