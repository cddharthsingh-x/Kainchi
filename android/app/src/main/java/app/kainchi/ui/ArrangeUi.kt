package app.kainchi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.kainchi.data.ImageCache
import app.kainchi.editor.Editor
import app.kainchi.model.Project
import app.kainchi.model.json
import app.kainchi.model.pic
import app.kainchi.render.Ph
import app.kainchi.render.Render
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val HOW = "Drag a slide to its new place, or tap it and use the arrows."
private val GAP = 10.dp

/** Where the slides sit in the sheet: [c] in a row, each [w] by [h] pixels, the first one [x] from the left. */
private data class Grid(val n: Int, val c: Int, val w: Float, val h: Float, val x: Float, val gap: Float) {
    val rows get() = (n + c - 1) / c
    val height get() = rows * h + (rows - 1) * gap
    fun at(k: Int) = Offset(x + k % c * (w + gap), k / c * (h + gap))
    /** The slide under [o], or -1. */
    fun hit(o: Offset): Int = (0 until n).firstOrNull { val p = at(it); o.x >= p.x && o.x <= p.x + w && o.y >= p.y && o.y <= p.y + h } ?: -1
    /** The place closest to a slide whose corner is at [o]. */
    fun near(o: Offset): Int = min(n - 1, (o.y / (h + gap)).roundToInt().coerceIn(0, rows - 1) * c + ((o.x - x) / (w + gap)).roundToInt().coerceIn(0, c - 1))
}

/** As few rows as can be, as long as the slides stay big enough to tell apart. */
private fun gridFor(n: Int, ratio: Float, wide: Float, high: Float, dp: Float): Grid {
    val gap = GAP.value * dp; var best = Grid(n, n, 0f, 0f, 0f, gap)
    for (rows in 1..n) {
        if (best.w >= 76 * dp) break
        val c = (n + rows - 1) / rows; val w = minOf(132 * dp * max(1f, ratio), (wide - gap * (c - 1)) / c, (high - gap * (rows - 1)) / rows * ratio)
        if (w > best.w) best = Grid(n, c, w, w / ratio, (wide - w * c - gap * (c - 1)) / 2, gap)
    }
    return best
}

/** Every slide as it is now, side by side in one picture. [order] tells which slide is where. */
private class Strip(val image: ImageBitmap, val order: List<Int>)

/** The sheet where slides are dragged into order. Same as openArrange in app.js. */
@Composable
fun ArrangeSheet(ed: Editor, onDismiss: () -> Unit) = BottomSheet(onDismiss) { close ->
    val cs = MaterialTheme.colorScheme; val n = remember { ed.p.n }; val start = remember { List(n) { it } }
    val session = remember { ed.Arranging() }
    var order by remember { mutableStateOf(start) }; var set by remember { mutableStateOf(start) } // what is under the finger, and what the canvas shows
    var pick by remember { mutableIntStateOf(ed.curSlide()) }; var note by remember { mutableStateOf(HOW) }
    fun moved(i: Int, k: Int) = order.toMutableList().apply { remove(i); add(k.coerceIn(0, n - 1), i) }.toList()
    fun keep(o: List<Int>) {
        order = o; if (o == set) return; set = o
        val cuts = session.put(o, o.indexOf(pick)); val what = if (cuts.all { it.pic != null }) "photo" else "thing"
        note = when {
            cuts.isNotEmpty() -> (if (cuts.size > 1) "${cuts.size} ${what}s" else "One $what") + " ran across slides you moved apart. Each slide keeps its part."
            o != start && (ed.p.bg.img != null || ed.p.bg.type != "solid") -> "The backdrop runs across every slide, so it stays where it is."
            else -> HOW
        }
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Arrange slides", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
        AnimatedVisibility(set != start, enter = fadeIn(tween(160)), exit = fadeOut(tween(100))) { QuietButton({ keep(start) }) { Text("Put back") } }
    }
    Text(note, Modifier.padding(top = 4.dp, bottom = 18.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, minLines = 2)
    val dp = LocalDensity.current.density; val room = LocalWindowInfo.current.containerSize.height * .92f - 240 * dp - WindowInsets.navigationBars.getBottom(LocalDensity.current) // what the rest of the sheet leaves
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = constraints.maxWidth.toFloat()
        val grid = remember(wide, room) { gridFor(n, ed.W / ed.H, wide, max(90 * dp, room), dp) }
        Slides(ed, grid, order, set, pick, { pick = it }, { i, k -> order = moved(i, k) }) { keep(order) }
    }
    Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val at = order.indexOf(pick); val round = Modifier.background(LocalQuiet.current, CircleShape)
        RoundButton(Ic.back, "Move slide earlier", round, enabled = at > 0, size = 54.dp) { keep(moved(pick, at - 1)) }
        RoundButton(Ic.go, "Move slide later", round, enabled = at < n - 1, size = 54.dp) { keep(moved(pick, at + 1)) }
        Button({ close {} }, Modifier.weight(1f), big = true) { Text("Done") }
    }
}

@Composable
private fun Slides(ed: Editor, grid: Grid, order: List<Int>, set: List<Int>, pick: Int, onPick: (Int) -> Unit, onMove: (Int, Int) -> Unit, onDrop: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    var held by remember { mutableIntStateOf(-1) }; var heldAt by remember { mutableStateOf(Offset.Zero) }
    val now by rememberUpdatedState(order); val drop by rememberUpdatedState(onDrop)
    ed.tick; val ready = ed.p.assets.keys.count { ImageCache.get(it) != null }
    var strip by remember { mutableStateOf<Strip?>(null) }
    LaunchedEffect(set, grid, ready) {
        val copy = json.decodeFromString(Project.serializer(), json.encodeToString(Project.serializer(), ed.p)); val one = min(grid.w, 4096f / grid.n).roundToInt().coerceAtLeast(1)
        strip = withContext(Dispatchers.Default) { Strip(Render.renderBitmap(copy, ed.images, one / copy.W, ph = Ph.SOFT).asImageBitmap(), set) }
    }
    Box(Modifier.fillMaxWidth().height(with(LocalDensity.current) { grid.height.toDp() }).pointerInput(grid) {
        awaitEachGesture {
            val down = awaitFirstDown(); val k = grid.hit(down.position); if (k < 0) return@awaitEachGesture
            val i = now[k]; val from = grid.at(k); var on = false; var mine = k; down.consume(); onPick(i)
            while (true) {
                val c = awaitPointerEvent().changes.find { it.id == down.id } ?: break
                if (!c.pressed) { c.consume(); break }
                val d = c.position - down.position; c.consume()
                if (!on && d.getDistance() < viewConfiguration.touchSlop) continue
                heldAt = from + d; if (!on) { on = true; held = i }
                val to = grid.near(heldAt); if (to != mine) { mine = to; onMove(i, to); haptic.performHapticFeedback(HapticFeedbackType.SegmentTick) }
            }
            held = -1; if (on) drop()
        }
    }) {
        for (i in 0 until grid.n) key(i) {
            val k = order.indexOf(i); val home = grid.at(k); val pos = remember { Animatable(home, Offset.VectorConverter) }
            // under the finger it goes where the finger goes; otherwise it springs to its place
            LaunchedEffect(home, held == i) { if (held == i) snapshotFlow { heldAt }.collect { pos.snapTo(it) } else pos.animateTo(home, lively()) }
            SlideTile(k, grid, strip, i, i == pick, held == i, { onPick(i) }, Modifier.zIndex(if (held == i) 1f else 0f).offset { val o = if (held == i) heldAt else pos.value; IntOffset(o.x.roundToInt(), o.y.roundToInt()) })
        }
    }
}

@Composable
private fun SlideTile(place: Int, grid: Grid, strip: Strip?, slide: Int, on: Boolean, held: Boolean, onPick: () -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme; val d = LocalDensity.current; val w: Dp; val h: Dp; with(d) { w = grid.w.toDp(); h = grid.h.toDp() }; val shape = RoundedCornerShape(10.dp)
    val ring by animateFloatAsState(if (on) 1f else 0f, touch(), label = "ring"); val lift by animateFloatAsState(if (held) 1f else 0f, touch(), label = "lift")
    Box(modifier.size(w, h).graphicsLayer { val s = 1 + .07f * lift; scaleX = s; scaleY = s }.drawBehind {
        val out = 3.dp.toPx() * ring; drawRoundRect(cs.primary, Offset(-out, -out), Size(size.width + out * 2, size.height + out * 2), CornerRadius(10.dp.toPx() + out), Stroke(2.dp.toPx()), alpha = ring.coerceIn(0f, 1f))
    }.semantics { contentDescription = "Slide ${place + 1} of ${grid.n}"; selected = on; role = Role.Button; onClick("Pick") { onPick(); true } }) {
        Canvas(Modifier.fillMaxSize().shadow((3 + 11 * lift.coerceIn(0f, 1f)).dp, shape, ambientColor = Shade, spotColor = Shade).clip(shape).background(cs.surface)) {
            val s = strip ?: return@Canvas; val one = s.image.width / grid.n
            drawImage(s.image, IntOffset(s.order.indexOf(slide) * one, 0), IntSize(one, s.image.height), IntOffset.Zero, IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium)
        }
        Box(Modifier.padding(5.dp).heightIn(min = 22.dp).widthIn(min = 22.dp).background(if (on) cs.primary else cs.surface, Pill).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
            Text("${place + 1}", style = MaterialTheme.typography.labelMedium, color = if (on) cs.onPrimary else cs.onSurface, softWrap = false)
        }
    }
}
