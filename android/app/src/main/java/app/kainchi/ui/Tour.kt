package app.kainchi.ui

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kainchi.AppVM
import app.kainchi.editor.Editor
import app.kainchi.editor.Sheet
import app.kainchi.model.El
import app.kainchi.model.FRAMES
import app.kainchi.model.frameBox
import app.kainchi.model.frameKey
import app.kainchi.editor.rot
import app.kainchi.render.Samples
import java.lang.ref.WeakReference
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Learning Kainchi by making a post.
 * Seven moves on the real app, with a light on the one thing to tap. Every finished move cuts a slide off a strip, until all seven are loose.
 * The steps watch the app instead of being told by it: each one says what to light, what may be touched and when it is done.
 * Same steps and words as tour.js on the web.
 */

/** What the rest of the app knows about it: whether it is running, and where things are on the screen. */
object Touring {
    var on by mutableStateOf(false); internal set
    /** Something was touched since the app opened. */
    internal var touched = false
    private val spots = HashMap<String, WeakReference<LayoutCoordinates>>()
    internal fun put(key: String, c: LayoutCoordinates) { spots[key] = WeakReference(c) }
    /** Where [key] is, as far as it can be seen. */
    fun at(key: String): Rect? = spots[key]?.get()?.takeIf { it.isAttached }?.boundsInRoot()?.takeIf { it.width > 1 && it.height > 1 }
}

/** Gives a thing on the screen a name the tutorial can find it by. */
fun Modifier.spot(key: String) = onGloballyPositioned { Touring.put(key, it) }

private const val MOVES = 7
internal enum class Side { AUTO, TOP, BOTTOM }

/** One thing to do. [move] is the cut it belongs to; [wait] lets the result be seen before the next one. */
internal class Step(
    val move: Int, val title: String, val text: Tour.() -> String,
    val light: Tour.() -> Rect?, val also: Tour.() -> Rect? = { null }, val dot: Tour.() -> Offset? = { null }, val path: (Tour.() -> Pair<Offset, Offset>)? = null,
    val may: List<String>, val inside: Boolean = false, val round: Dp = 0.dp, val pad: Dp = 5.dp,
    /** On a wide screen the card sits over [over], or beside [by], instead of in the way. */
    val over: String? = null, val by: String? = null, val side: Side = Side.AUTO, val slim: Boolean = false, val swipe: Boolean = false, val open: Boolean = false, val quiet: Boolean = false,
    val button: String? = null, val press: Tour.() -> Unit = {}, val main: Boolean = false, val other: String? = null, val pass: Tour.() -> Unit = {},
    val begin: Tour.() -> Unit = {}, val needed: Tour.() -> Boolean = { true }, val back: Tour.() -> Boolean = { false },
    val done: Tour.() -> Boolean, val after: Tour.() -> Unit = {}, val wait: Int = 0,
)

private val STEPS = listOf(
    Step(0, "Pick a design", { "Swipe to see a few, then tap the one you like. You can look before you use it." },
        light = { card() }, round = 26.dp, may = listOf("flow"), done = { at("use") != null }),
    Step(0, "Pick a design", { "Swipe through its slides. Tap Use template when you are ready." }, slim = true, side = Side.TOP,
        light = { at("use") }, also = { at("look") }, by = "look slide", round = 27.dp, may = listOf("lookpage"), back = { at("use") == null && ed == null }, done = { ed?.p?.els?.isNotEmpty() == true }, wait = 1000),
    Step(1, "Put your photo in", { "Tap the plus and choose a photo, or a few at once. Each one takes the shape of its frame." }, begin = { rest() },
        light = { empty()?.let { want = it.id; onStage(it) } }, dot = { empty()?.let(::middle) }, round = 10.dp, may = listOf("stage"), inside = true, button = "Use sample photos", press = { samples() },
        done = { photos().isNotEmpty() }, after = { photo = (photos().find { it.id == want } ?: photos()[0]).id }, wait = 900),
    Step(1, "Fill the rest", { "Your other photos are waiting. One tap puts them in the empty frames." }, needed = { spare() }, side = Side.TOP, slim = true,
        light = { at("fill") }, also = { at("stage") }, round = 27.dp, may = listOf("fill"), done = { !spare() || at("fill") == null }, wait = 1100),
    Step(1, "Fill the rest", { "There is room for more. Put sample photos in the other frames for now, or leave them empty." }, needed = { gaps() > 0 && !spare() }, begin = { left = false; rest() },
        light = { at("stage") }, open = true, quiet = true, over = "panel", side = Side.BOTTOM, may = emptyList(), button = "Use sample photos", main = true, press = { samples() }, other = "Leave them", pass = { left = true },
        done = { left || gaps() == 0 }, wait = 700),
    Step(2, "Cross the line", { val w = hero?.t == "text"
            if (tried) "A little further, until ${if (w) "they lie" else "it lies"} on both sides of the dashed line."
            else "The dashed line is where Instagram swipes. Drag ${if (w) "the words over it, and they run" else "your photo over it, and it runs"} on to the next slide." },
        begin = { hold() }, light = { at("stage") }, open = true, over = "panel", side = Side.BOTTOM, may = listOf("stage"), path = { way() }, done = { crossed() }, wait = 800),
    Step(3, "Change its frame", { "Tap Frames. There are 25 to try, from a thin gold line to film." }, begin = { rest(mine()?.id) },
        light = { at("tool:Frames") }, round = 26.dp, may = listOf("tool:Frames"), done = { ed?.tab == "frame" }),
    Step(3, "Change its frame", { "Swipe the row and tap any frame. It goes straight on your photo." }, slim = true, side = Side.TOP, begin = { was = looks() },
        light = { at("frames") }, also = { at("stage") }, dot = { nextFrame() }, round = 18.dp, pad = 2.dp, may = listOf("frames", "frame groups"), back = { ed?.tab != "frame" }, done = { looks() != was }, wait = 1300),
    Step(4, "Add a few words", { "Tap Text. Each style is ready to use." }, begin = { rest(); had = words() },
        light = { at("tool:Text") }, round = 26.dp, may = listOf("tool:Text"), done = { ed?.tab == "text" }),
    Step(4, "Add a few words", { "Tap a style you like. It lands on the slide you are looking at." }, slim = true, side = Side.TOP,
        light = { at("panel") }, also = { at("stage") }, dot = { at("style")?.center }, round = 28.dp, pad = 0.dp, may = listOf("styles"), back = { ed?.tab != "text" && words() <= had }, done = { words() > had }, wait = 900),
    Step(4, "Add a few words", { "Write your own here, or keep these. Drag the words on the slide to move them." }, slim = true, side = Side.TOP, button = "Next", main = true, press = { said = true }, begin = { said = false },
        light = { at("text") }, also = { at("stage") }, round = 18.dp, quiet = true, may = listOf("text", "stage"), done = { said || ed?.selEl()?.t != "text" }),
    Step(5, "See it swipe", { "Tap the eye to see your post the way Instagram shows it." }, begin = { rest() },
        light = { at("eye") }, round = 22.dp, may = listOf("eye"), done = { at("slide0") != null }),
    Step(5, "See it swipe", { "Swipe to the next slide. Your photo carries on across the cut." }, slim = true, side = Side.BOTTOM,
        light = { at("post") }, by = "post", round = 4.dp, swipe = true, may = listOf("post"), back = { at("post") == null }, done = { val p = at("post"); val s = at("slide1"); p != null && s != null && s.width > p.width * .6f }, wait = 1100),
    Step(6, "Make the cut", { "Tap Export. Kainchi cuts the strip into slides, in the order you post them." }, begin = { vm.preview = false },
        light = { at("export") }, round = 22.dp, may = listOf("export"), done = { vm.export }),
)

/** Runs the tutorial. It lives beside the editor, so turning the phone does not end it. */
class Tour(internal val vm: AppVM) {
    private val prefs: SharedPreferences = vm.getApplication<android.app.Application>().getSharedPreferences("kainchi", Context.MODE_PRIVATE)
    private var finished by mutableIntStateOf(prefs.getInt("tour-done", 0)); private var best by mutableLongStateOf(prefs.getLong("tour-best", 0L))
    // the app can be closed in the middle of it and opened again while the phone still has it in memory
    init { Touring.on = false; Touring.touched = false }
    val seen get() = prefs.getBoolean("tour-seen", false)
    val known get() = finished > 0
    /** What the menu says beside it. */
    val note get() = if (known) "Best ${took(best)}" else "Seven moves"

    val on get() = Touring.on
    /** The welcome, and the end. */
    var greeting by mutableStateOf(false); internal set
    internal class End(val again: Boolean, val ms: Long, val best: Long)
    internal var end by mutableStateOf<End?>(null)

    var index by mutableIntStateOf(0); private set
    internal var cuts by mutableIntStateOf(0); private set
    internal var busy by mutableStateOf(false); private set
    /** The light is up, to see what happened. */
    internal var up by mutableStateOf(false); private set
    /** Nothing more to do but wait for the slides. */
    internal var away by mutableStateOf(false); private set
    internal var nudge by mutableIntStateOf(0)
    internal var saying by mutableStateOf(""); private set
    private var t0 = 0L

    // what was true when the step began
    internal var want: String? = null; internal var photo: String? = null; internal var hero: El? = null; private var from = emptyMap<String, Offset>()
    internal var tried = false; internal var left = false; internal var said = false; internal var was = ""; internal var had = 0
    private var filling = false

    /* ---- what the steps look at ---- */
    internal val ed get() = vm.editor
    internal fun at(key: String) = Touring.at(key)
    private val els get() = ed?.p?.els.orEmpty()
    internal fun photos() = els.filter { it.t == "img" && it.src != null && it.src in ed!!.p.assets }
    /** The middle card of the first page, whichever it is. */
    internal fun card(): Rect? { val f = at("flow") ?: return null; return (0 until 12).mapNotNull { at("card$it") }.minByOrNull { abs(it.center.x - f.center.x) } }
    /** An element of the design, where it is on the screen. */
    internal fun onStage(e: El): Rect { val d = ed!!; val o = d.stageOrigin; val s = Rect(o, Size(d.stageW, d.stageH)); return Rect(Offset(o.x + d.ox + e.x * d.z, o.y + d.oy + e.y * d.z), Size(e.w * d.z, e.h * d.z)).intersect(s) }
    /** The middle of the photo inside its frame, where the plus is. */
    internal fun middle(e: El): Offset { val d = ed!!; val b = e.frameBox(); val r = rot(b.x, b.y, e.r); return d.stageOrigin + Offset(d.ox + (e.x + e.w / 2 + r.x) * d.z, d.oy + (e.y + e.h / 2 + r.y) * d.z) }
    /** The frame to fill: a big one on the first slide that does not cross its edge yet. */
    internal fun empty(): El? { val w = ed?.W ?: return null
        return els.filter { it.t == "img" && it.src == null && !it.lock && it.cut == null }.maxByOrNull { e -> val c = e.x + e.w / 2; (if (c > 0 && c < w) 4f else 0f) + (if (e.x > -w * .05f && e.x + e.w < w * 1.05f) 2f else 0f) + minOf(1f, e.w * e.h / (w * w)) } }
    internal fun mine() = els.find { it.id == photo } ?: photos().firstOrNull()
    internal fun gaps() = els.count { it.t == "img" && it.src == null }
    internal fun spare() = ed?.let { d -> gaps() > 0 && d.trayPhotos().any { d.uses(it) == 0 } } == true
    internal fun words() = els.count { it.t == "text" }
    internal fun looks() = els.filter { it.t == "img" }.joinToString { "${it.id} ${it.frameKey()}" }
    /** The frame after the one it wears. */
    internal fun nextFrame(): Offset? { val now = ed?.selEl()?.frameKey(); val i = FRAMES.indexOfFirst { it.key == now }; return FRAMES.getOrNull(i + 1)?.let { at("frame:${it.key}") }?.center }

    /* ---- what they do ---- */
    /** Everything put away, with [id] selected or nothing. */
    internal fun rest(id: String? = null) { val d = ed ?: return; if (d.cropMode) d.setCrop(false); d.tab = null; d.select(id); d.sheet = if (id != null) Sheet.MIN else Sheet.HALF; d.unhold() }
    internal fun samples() { val d = ed ?: return; if (filling) return; filling = true; vm.fillWithSamples(d) { filling = false } }
    private fun loose() = els.filter { !it.lock && it.t != "trans" }
    /** Takes hold of the photo, with the cut beside it in the middle of the screen. Or of the biggest words, when the photo is a small one. */
    internal fun hold() {
        val d = ed ?: return; val e = mine() ?: return; tried = false; from = loose().associate { it.id to Offset(it.x, it.y) }
        val h = if (e.w > d.W * .25f) e else loose().filter { it.t == "text" && it.x + it.w < d.W }.maxByOrNull { it.w * it.h } ?: e
        hero = h; rest(h.id); d.hold(seam(h))
    }
    /** The next cut to the right, or the last one. */
    private fun seam(e: El): Float { val d = ed!!; return ((e.x + e.w / 2) / d.W + .5f).roundToInt().coerceIn(1, maxOf(1, d.p.n - 1)) * d.W }
    internal fun way(): Pair<Offset, Offset> { val d = ed!!; val e = hero!!; val r = onStage(e); val dp = d.density
        return r.center to Offset(minOf(d.stageOrigin.x + d.stageW - 30 * dp, d.stageOrigin.x + d.ox + seam(e) * d.z + 6 * dp), r.center.y - 8 * dp) }
    internal fun crossed(): Boolean {
        val d = ed ?: return false; if (d.cropMode) d.setCrop(false); if (d.dragging) return false
        val moved = loose().filter { e -> from[e.id]?.let { hypot(e.x - it.x, e.y - it.y) > 4 } == true }; tried = moved.isNotEmpty(); val w = d.W
        val e = moved.find { e -> (1 until d.p.n).any { e.x < it * w - w * .06f && e.x + e.w > it * w + w * .06f } } ?: return false
        if (e.t == "img" && e.src != null) photo = e.id; return true
    }

    /* ---- running it ---- */
    internal val step get() = STEPS[index]
    private fun keep(block: SharedPreferences.Editor.() -> Unit) = prefs.edit().apply(block).apply()

    /** Once, for someone with nothing here yet. */
    fun greet() { if (on || seen) return; keep { putBoolean("tour-seen", true) }; greeting = true }
    fun start() {
        if (on) return; greeting = false; end = null; photo = null; cuts = 0; away = false; filling = false; t0 = SystemClock.elapsedRealtime()
        keep { putBoolean("tour-seen", true) }; enter(0); Touring.on = true
    }
    fun stop(skipped: Boolean = false) { if (!on) return; Touring.on = false; if (skipped) vm.toast("You can pick this up again from the menu") }
    internal fun jump(i: Int) = enter(i)
    private fun enter(i: Int) { index = i; busy = false; up = false; step.begin(this); saying = step.text(this) }

    /** Looks at the app. Gives back how long to wait before [go], or null when there is nothing to do yet. */
    internal fun watch(): Long? {
        if (!on || busy) return null; val s = step
        if (s.back(this)) { enter(index - 1); return null }
        if (!s.done(this)) { saying = s.text(this); return null }
        busy = true; s.after(this)
        val then = STEPS.drop(index + 1).find { it.needed(this) }; val ends = then == null || then.move != s.move
        if (ends) cuts++; up = s.wait > 0
        return (if (s.wait > 0) s.wait else if (ends) 600 else 120).toLong()
    }
    internal fun go() { if (!on || !busy) return; val n = (index + 1 until STEPS.size).firstOrNull { STEPS[it].needed(this) }; if (n == null) { up = true; away = true } else enter(n) }
    internal fun finish() {
        if (!on) return; val ms = SystemClock.elapsedRealtime() - t0; val again = known; best = if (best > 0) minOf(best, ms) else ms; finished++
        keep { putInt("tour-done", finished); putLong("tour-best", best) }; Touring.on = false; end = End(again, ms, best)
    }

    /** Whether a finger may land at [o]. Only the lit thing can be touched. */
    internal fun lets(o: Offset, lit: Rect?): Boolean = !busy && step.may.any { at(it)?.contains(o) == true } && (!step.inside || lit?.contains(o) == true)
}

internal fun took(ms: Long): String { val s = maxOf(1, (ms / 1000f).roundToInt()); return if (s < 60) "$s s" else "${s / 60} min" + if (s % 60 > 0) " ${s % 60} s" else "" }

/** Keeps fingers off everything that is not lit, before anything below hears of them. */
fun Modifier.tourGate(tour: Tour, lit: () -> Rect?, card: () -> Rect?) = pointerInput(tour) {
    awaitPointerEventScope {
        val off = HashSet<Long>()
        while (true) {
            val ev = awaitPointerEvent(PointerEventPass.Initial); Touring.touched = true
            for (c in ev.changes) {
                val id = c.id.value
                if (c.changedToDownIgnoreConsumed()) { off -= id; if (tour.on && card()?.contains(c.position) != true && !tour.lets(c.position, lit())) { off += id; if (!tour.busy) tour.nudge++ } }
                if (id in off) { c.consume(); if (!c.pressed) off -= id }
            }
        }
    }
}

private fun near(a: Float, b: Float, f: Float) = if (abs(b - a) < .5f) b else a + (b - a) * f
private fun near(a: Rect, b: Rect, f: Float) = Rect(near(a.left, b.left, f), near(a.top, b.top, f), near(a.right, b.right, f), near(a.bottom, b.bottom, f))

/** Where the light and the card are, gliding from one thing to the next. */
class TourView {
    var lit by mutableStateOf<Rect?>(null); var also by mutableStateOf<Rect?>(null); var tip by mutableStateOf<Offset?>(null); var size by mutableStateOf(IntSize.Zero); var width by mutableStateOf(366.dp); var now by mutableLongStateOf(0L)
    val card get() = tip?.let { Rect(it, Size(size.width.toFloat(), size.height.toFloat())) }
    fun clear() { lit = null; also = null; tip = null }
}

/** The light, the finger and the card, over the whole app. */
@Composable
fun TourLayer(tour: Tour, v: TourView) {
    val ctx = LocalContext.current; val still = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val den = LocalDensity.current; val haptic = LocalHapticFeedback.current; val cs = MaterialTheme.colorScheme
    val top = WindowInsets.statusBars.getTop(den); val foot = maxOf(WindowInsets.navigationBars.getBottom(den), WindowInsets.ime.getBottom(den))
    var room by remember { mutableStateOf(IntSize.Zero) }; val wide = with(den) { room.width.toDp() } >= 840.dp; val low = with(den) { room.height.toDp() } < 480.dp
    Box(Modifier.fillMaxSize().onSizeChanged { room = it })
    LaunchedEffect(tour.cuts) { if (tour.on && tour.cuts > 0) { delay(200); haptic.performHapticFeedback(HapticFeedbackType.Confirm) } }
    LaunchedEffect(tour.on) {
        if (!tour.on) { v.clear(); return@LaunchedEffect }
        var last = 0L
        while (true) withFrameNanos { t -> val dt = if (last == 0L) 0f else minOf(.05f, (t - last) / 1e9f); last = t; v.now = t / 1_000_000; if (room.width > 0) { tour.watch()?.let { ms -> launch { delay(if (still) 0 else ms); tour.go() } }; v.follow(tour, room, den.density, top, foot, wide, if (still) 1f else 1 - exp(-dt * 13)) } }
    }
    // once the last cut is made: wait for the slides, and for them to come apart
    LaunchedEffect(tour.away) { if (tour.away) { while (tour.on && tour.vm.export && tour.at("share") == null) delay(100); if (tour.vm.export) { delay(if (still) 0 else 1100); tour.finish() } else tour.stop() } }

    val shown by animateFloatAsState(if (tour.on && !tour.up) 1f else 0f, tween(260), label = "light")
    val blink = remember { Animatable(0f) }; LaunchedEffect(tour.nudge) { if (tour.nudge > 0 && !still) { blink.snapTo(1f); blink.animateTo(0f, tween(460)) } }
    val path = remember { Path() }; val paper = Pale; val scrim = Scrim; val acc = cs.primary
    if (v.lit != null) Canvas(Modifier.fillMaxSize()) {
        val q = v.lit ?: return@Canvas; val s = tour.step; val r = s.round.toPx(); val t = v.now; val a = shown
        fun hole(b: Rect, r: Float) = path.addRoundRect(RoundRect(b, CornerRadius(minOf(r, b.width / 2, b.height / 2))))
        path.reset(); path.fillType = PathFillType.EvenOdd; path.addRect(Rect(Offset.Zero, size)); val b = v.also
        // two lights can overlap, and must not cancel each other out
        if (b == null) { hole(q, r); drawPath(path, scrim, a) } else { path.reset(); path.addRect(Rect(Offset.Zero, size)); val x = Path().apply { addRoundRect(RoundRect(q, CornerRadius(minOf(r, q.width / 2, q.height / 2)))) }; val y = Path().apply { addRect(b) }; drawPath(path - x - y, scrim, a) }
        val small = minOf(q.width, q.height) < 70.dp.toPx() && s.path == null
        if (!s.open) {
            val beat = if (small && !tour.busy && !s.quiet && !still) .5f - .5f * kotlin.math.cos(t % 1700 / 1700f * 6.2832f) else 0f
            val g = (4 + 5 * beat + 7 * blink.value).dp.toPx(); drawRoundRect(paper, Offset(q.left - g, q.top - g), Size(q.width + 2 * g, q.height + 2 * g), CornerRadius(minOf(r + g, (q.height + 2 * g) / 2)), Stroke(2.dp.toPx()), alpha = a * (.9f - .35f * beat).coerceIn(0f, 1f))
        }
        // where the finger goes
        if (tour.busy || a < .5f || tour.ed?.dragging == true && (s.path != null)) return@Canvas
        val line = s.path?.let { if (tour.hero != null && tour.ed != null) it(tour) else null } ?: if (s.swipe) Offset(q.left + q.width * .78f, q.top + q.height * .55f) to Offset(q.left + q.width * .24f, q.top + q.height * .55f) else null
        if (line != null) {
            val k = if (still) .5f else t % 2200 / 2200f; val e = ((k - .16f) / .5f).coerceIn(0f, 1f); val m = if (e < .5f) 4 * e.pow(3) else 1 - (2 - 2 * e).pow(3) / 2
            val fade = if (still) 1f else if (k < .1f) k * 10 else if (k > .82f) maxOf(0f, 1 - (k - .82f) / .1f) else 1f; val to = line.first + (line.second - line.first) * m
            if (s.path != null) { drawLine(Color.Black, line.first, to, 3.5.dp.toPx(), alpha = .22f * fade); drawLine(paper, line.first, to, 2.5.dp.toPx(), alpha = fade) }
            drawCircle(Lift, 18.dp.toPx(), to + Offset(0f, 2.dp.toPx()), alpha = fade * .6f); drawCircle(paper, 16.dp.toPx(), to, alpha = fade); drawCircle(acc, 13.dp.toPx(), to, alpha = fade)
        } else if (!small && !s.quiet) {
            val c = s.dot(tour) ?: q.center; val k = if (still) 0f else t % 1700 / 1700f; val p = if (k < .14f) 1 - .22f * k / .14f else if (k < .3f) .78f + .22f * (k - .14f) / .16f else 1f; val rad = 26.dp.toPx()
            drawCircle(Color(0xFFFFFDFB), rad * p, c, alpha = .28f * a); drawCircle(acc, rad * p + 1.dp.toPx(), c, alpha = a, style = Stroke(1.5.dp.toPx())); drawCircle(paper, rad * p - 1.dp.toPx(), c, alpha = a, style = Stroke(2.5.dp.toPx()))
            if (k > .12f && k < .62f) { val g = (k - .12f) / .5f; drawCircle(paper, rad * (.8f + .75f * g), c, alpha = a * (if (g < .16f) g / .16f else 1 - (g - .16f) / .84f) * .95f, style = Stroke(2.dp.toPx())) }
        }
    }
    AnimatedVisibility(tour.on && !tour.away, enter = fadeIn(tween(220)), exit = fadeOut(tween(200))) {
        Box(Modifier.fillMaxSize()) { TourCard(tour, v, tour.step.slim && (!wide || low)) }
    }
    // a step back leaves, except from the look at a design, which closes first
    if (tour.on) key(tour.index, tour.busy) { BackHandler(tour.away || tour.index != 1) { if (!tour.away) tour.stop(true) } }
    if (tour.greeting) Welcome(tour)
    tour.end?.let { Finale(tour, it) }
}

/** Glides to what is lit, with the card below it, above it or beside it: wherever there is room. */
private fun TourView.follow(tour: Tour, room: IntSize, d: Float, top: Int, foot: Int, wide: Boolean, f: Float) {
    val s = tour.step; val r = if (tour.away) null else s.light(tour); val pad = if (s.open) 0f else s.pad.value * d
    val want = r?.inflate(pad) ?: lit ?: return; lit = lit?.let { near(it, want, f) } ?: want
    also = s.also(tour)?.let { b -> near(also ?: Rect(b.center, 0f), b, f) }
    if (size.width == 0) return
    val full = minOf(366 * d, room.width - 24 * d); val w = size.width; val h = size.height; val g = 14 * d; val m = 12 * d; val lo = top + m; val hi = room.height - foot - h - m
    fun x(v: Float) = v.coerceIn(m, maxOf(m, room.width - w - m))
    fun y(v: Float) = v.coerceIn(lo, maxOf(lo, hi))
    // beside something there may be room only for a narrower card; what happens on the canvas stays in view above it
    class Spot(val x: Float, val y: Float, val fits: Boolean, val w: Float = full)
    fun right(b: Rect) = minOf(full, room.width - m - b.right - g).let { Spot(b.right + g, y(if (also != null && b == want) hi else b.center.y - h / 2), it >= 230 * d, it) }
    fun left(b: Rect) = minOf(full, b.left - m - g).let { Spot(b.left - g - it, y(if (also != null && b == want) hi else b.center.y - h / 2), it >= 230 * d, it) }
    val mid = x(want.center.x - w / 2); val last = Spot(x(room.width / 2f - w / 2), maxOf(lo, hi), true)
    val over = if (wide) s.over?.let(tour::at) else null; val by = if (wide) s.by?.let(tour::at) else null
    val to = when {
        over != null -> Spot(x(over.center.x - w / 2), y(over.bottom - h - m), true, minOf(full, over.width - 2 * m))
        by != null -> left(by).takeIf { it.fits } ?: right(by).takeIf { it.fits } ?: last
        s.side == Side.TOP && !wide -> Spot(mid, top + 8 * d, true)
        s.side == Side.BOTTOM -> last
        else -> {
            val under = Spot(mid, want.bottom + g, want.bottom + g <= hi); val above = Spot(mid, want.top - h - g, want.top - h - g >= lo)
            (if (want.height > room.height * .5f) listOf(right(want), left(want), under, above) else listOf(under, above, right(want), left(want))).find { it.fits } ?: last
        }
    }
    width = (to.w / d).dp
    tip = tip?.let { Offset(near(it.x, to.x, f), near(it.y, to.y, f)) } ?: Offset(to.x, to.y)
}

@Composable
private fun TourCard(tour: Tour, v: TourView, slim: Boolean) {
    val cs = MaterialTheme.colorScheme; val s = tour.step; val shape = RoundedCornerShape(26.dp); val lead = s.main && slim
    Column(Modifier.offset { v.tip?.let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) } ?: IntOffset(-9999, 0) }.width(v.width).onSizeChanged { v.size = it }.testTag("tour")
        .shadow(18.dp, shape, ambientColor = Shade, spotColor = Shade).background(cs.surfaceContainer).pointerInput(Unit) { detectTapGestures { } }
        .padding(if (slim) 14.dp else 18.dp, if (slim) 10.dp else 14.dp, if (slim) 14.dp else 18.dp, if (slim) 10.dp else 16.dp)) {
        TourStrip(tour.cuts, Modifier.fillMaxWidth().height(if (slim) 18.dp else 40.dp), if (slim) 5.dp else 9.dp)
        val skip = @Composable { Box(Modifier.offset(x = 10.dp).height(44.dp).clip(Pill).clickable(role = Role.Button) { tour.stop(true) }.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) { Text("Skip", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant) } }
        val body: @Composable (Modifier, Color) -> Unit = { mod, ink -> AnimatedContent(tour.saying, mod.semantics { liveRegion = LiveRegionMode.Polite }, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(60)) }, label = "words") { Text(it, style = MaterialTheme.typography.bodyMedium, color = ink) } }
        Row(Modifier.fillMaxWidth().padding(top = if (slim) 6.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (slim) body(Modifier.weight(1f).padding(end = 8.dp), cs.onSurface) else Text(s.title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            if (lead) Button({ if (!tour.busy) s.press(tour) }) { Text(s.button!!) } else skip()
        }
        if (!slim) body(Modifier.fillMaxWidth(), cs.onSurfaceVariant)
        if (s.button != null && !lead) CompositionLocalProvider(LocalQuiet provides cs.surfaceContainerHighest) {
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.main) Button({ if (!tour.busy) s.press(tour) }) { Text(s.button) } else QuietButton({ if (!tour.busy) s.press(tour) }) { Text(s.button) }
                s.other?.let { o -> QuietButton({ if (!tour.busy) s.pass(tour) }) { Text(o) } }
            }
        }
    }
}

/**
 * One picture in seven pieces. For each finished move a blade falls, and the piece takes its color and comes loose.
 * [live] shows it in color from the start. With [hold], the cuts come one after another once that long has passed.
 */
@Composable
internal fun TourStrip(cuts: Int, modifier: Modifier, round: Dp, live: Boolean = false, pieces: Int = MOVES, hold: Int = 0, gap: Int = 110) {
    val bmp = remember { Samples.small("beach")?.asImageBitmap() }; val cut = MaterialTheme.colorScheme.primary; val first = remember { if (hold > 0) 0 else cuts }
    val free = remember { List(pieces) { Animatable(if (it < first) 1f else 0f) } }; val tint = remember { List(pieces) { Animatable(if (live || it < first) 1f else 0f) } }; val blade = remember { List(pieces) { Animatable(if (it < first) 2f else 0f) } }
    LaunchedEffect(cuts) {
        for (i in 0 until minOf(cuts, pieces)) if (blade[i].value == 0f) launch {
            delay(hold + i.toLong() * if (hold > 0) gap else 0)
            launch { blade[i].animateTo(1f, tween(220, easing = fall)); delay(80); blade[i].animateTo(2f, tween(200)) }
            delay(200); launch { tint[i].animateTo(1f, tween(500)) }; free[i].animateTo(1f, lively())
        }
    }
    Canvas(modifier.clearAndSetSemantics { }) {
        val g = (if (size.height < 24.dp.toPx()) 4.dp else 5.dp).toPx(); val loose = free.take(pieces - 1).sumOf { it.value.toDouble() }.toFloat() * g; val w = (size.width - loose) / pieces; val r = round.toPx(); var x = 0f
        val b = bmp ?: return@Canvas; val band = minOf(b.height.toFloat(), b.width * size.height / size.width); val y = ((b.height - band) * .27f).roundToInt()
        for (i in 0 until pieces) {
            val q = Rect(x, 0f, x + w, size.height); val a = CornerRadius(if (i == 0) r else 0f); val z = CornerRadius(if (i == pieces - 1) r else 0f); val t = tint[i].value
            val box = Path().apply { addRoundRect(RoundRect(q, a, z, z, a)) }
            clipPath(box) {
                val s = b.width * i / pieces; val e = b.width * (i + 1) / pieces; val left = q.left.roundToInt()
                drawImage(b, IntOffset(s, y), IntSize(e - s, band.roundToInt()), IntOffset(left, 0), IntSize((q.right + .5f).roundToInt() - left, size.height.roundToInt()), alpha = (if (i == cuts) .62f else .34f).let { it + (1 - it) * t }, colorFilter = if (t < 1f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(t) }) else null, filterQuality = FilterQuality.Medium)
            }
            if (i < pieces - 1) {
                val f = free[i].value.coerceIn(0f, 1f); val at = q.right + g * f / 2; val k = blade[i].value
                if (k <= 1f && f < .5f) drawLine(Pale, Offset(q.right, 0f), Offset(q.right, size.height), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.5.dp.toPx(), 3.dp.toPx())), alpha = .9f)
                if (k > 0f && k < 2f) { val o = 7.dp.toPx(); drawLine(cut, Offset(at, -o), Offset(at, -o + (size.height + 2 * o) * minOf(1f, k)), 2.dp.toPx(), alpha = if (k > 1) 2 - k else 1f) }
            }
            x += w + g * free[i].value
        }
    }
}
private val fall = CubicBezierEasing(.6f, 0f, .2f, 1f)

@Composable
private fun Welcome(tour: Tour) = BottomSheet({ tour.greeting = false }) { close ->
    TourStrip(1, Modifier.fillMaxWidth().height(112.dp), 16.dp, live = true, hold = 1000)
    Text("Make your first post", Modifier.padding(top = 22.dp), style = MaterialTheme.typography.displaySmall)
    Text("Seven small moves, about two minutes. Each one you finish cuts a slide off this strip.", Modifier.padding(top = 8.dp, bottom = 20.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { QuietButton({ close {} }, big = true) { Text("Not now") }; Button({ close { tour.start() } }, Modifier.weight(1f), big = true) { Text("Show me") } }
}

@Composable
private fun Finale(tour: Tour, e: Tour.End) = BottomSheet({ tour.end = null }) { close ->
    val note: @Composable (String, Modifier) -> Unit = { t, m -> Text(t, m, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }; val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) { delay(520); repeat(MOVES) { haptic.performHapticFeedback(HapticFeedbackType.SegmentTick); delay(110) } }
    TourStrip(MOVES, Modifier.fillMaxWidth().height(112.dp), 16.dp, hold = 320)
    Text(if (e.again) "Done in ${took(e.ms)}" else "That was your first post", Modifier.padding(top = 22.dp), style = MaterialTheme.typography.displaySmall.copy(lineBreak = LineBreak.Heading))
    note("${if (e.again) "Your best is ${took(e.best)}." else "Seven moves in ${took(e.ms)}."} It is saved in Your projects, so you can change it any time.", Modifier.padding(top = 8.dp))
    note("The other tools work the same way: open one, then tap what you like.", Modifier.padding(top = 8.dp, bottom = 20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { QuietButton({ close { tour.vm.home() } }, big = true) { Text("Go home") }; Button({ close {} }, Modifier.weight(1f), big = true) { Text("See my slides") } }
}

/** The way in from the home screen, until it has been done once. */
@Composable
fun TourPill(onOpen: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Row(Modifier.padding(top = 12.dp).pressScale(src).height(52.dp).clip(Pill).background(MaterialTheme.colorScheme.surfaceContainer).clickable(src, null, role = Role.Button, onClick = onOpen).padding(start = 10.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        TourStrip(3, Modifier.size(52.dp, 30.dp), 6.dp, live = true, pieces = 3); Spacer(Modifier.width(12.dp)); Text("New here? Learn it in seven moves", style = MaterialTheme.typography.labelLarge)
    }
}
