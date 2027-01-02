package app.kainchi.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import app.kainchi.data.ImageCache
import app.kainchi.data.Imported
import app.kainchi.data.Store
import app.kainchi.model.Dims
import app.kainchi.model.Cut
import app.kainchi.model.El
import app.kainchi.model.assets
import app.kainchi.model.dress
import app.kainchi.model.frameBox
import app.kainchi.model.framed
import app.kainchi.model.onSeam
import app.kainchi.model.photo
import app.kainchi.model.TSTYLE
import app.kainchi.model.fillSeams
import app.kainchi.model.transEl
import app.kainchi.model.FORMATS
import app.kainchi.model.L1
import app.kainchi.model.LS
import app.kainchi.model.Project
import app.kainchi.model.Snap
import app.kainchi.model.TEMPLATES
import app.kainchi.model.TEXT_PRESETS
import app.kainchi.model.Template
import app.kainchi.model.buildTemplate
import app.kainchi.model.copyDeep
import app.kainchi.model.extendTemplate
import app.kainchi.model.frameEl
import app.kainchi.model.json
import app.kainchi.model.uid
import app.kainchi.render.Images
import app.kainchi.render.Ph
import app.kainchi.render.Render
import app.kainchi.render.Samples
import app.kainchi.render.parseColor
import app.kainchi.ui.Touring
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Things the editor needs from the screen around it. */
interface EditorHost {
    fun toast(msg: String)
    fun pickPhotos(target: String?)
    /** Photos shared to Kainchi that are not in a project yet. */
    val bucket: kotlinx.coroutines.flow.StateFlow<List<java.io.File>> get() = NO_BUCKET
    /** Moves photos from the bucket into the open project's tray. */
    fun useBucket(files: List<java.io.File>) {}
    /** The person's own templates. */
    val mine: List<Template> get() = emptyList()
    /** Asks for a name, then saves [p] as a template. */
    fun saveTemplate(p: Project) {}
    fun confirm(title: String, body: String, yes: String, action: () -> Unit)
}

private val NO_BUCKET = kotlinx.coroutines.flow.MutableStateFlow(emptyList<java.io.File>())

class Guide(val x: Float? = null, val y: Float? = null)

class Lay(var gap: Float = 16f, var rad: Float = 0f, var margin: Float = 0f, var clear: Boolean = true)

enum class Sheet { MIN, HALF, FULL }

/**
 * The editor: the project being edited, selection, undo history, the view transform and all canvas gestures.
 * This mirrors the web app's logic closely so both behave the same. Compose reads [tick] to know when to redraw.
 */
class Editor(val p: Project, private val store: Store, private val scope: CoroutineScope, val host: EditorHost) {
    var tick by mutableIntStateOf(0); private set
    var sel by mutableStateOf<String?>(null); private set
    /** The "What are we making?" card was closed to start from a blank canvas. */
    var startClosed by mutableStateOf(false)
    var cropMode by mutableStateOf(false); private set
    var tab by mutableStateOf<String?>(null)
    var sheet by mutableStateOf(Sheet.HALF)
    var focusText by mutableIntStateOf(0)
    /** The template being looked at, before it is used. */
    var looking by mutableStateOf<Template?>(null)
    /** The project name while it is being changed. */
    var naming by mutableStateOf<String?>(null)
    fun nameDone(keep: Boolean) {
        val s = naming?.trim() ?: return; naming = null
        if (keep && s.isNotEmpty() && s != p.name) { p.name = s; save(); host.toast("Saved as $s") }
    }
    var tcat by mutableStateOf("all")
    val lay = Lay()

    /** Elements that just appeared; the canvas grows them in with a spring when [popSeq] changes. */
    var popIds: Map<String, Int> = emptyMap(); private set
    var popFrom = .6f; private set
    var popGap = 0f; private set
    var popSeq by mutableIntStateOf(0); private set
    fun pop(els: List<El>, from: Float = .6f, gap: Float = 0f) { popIds = els.withIndex().associate { (i, e) -> e.id to i }; popFrom = from; popGap = gap; popSeq++ }
    /** How visible the canvas is. It stays hidden while a picture from the home screen flies in to become it. */
    var veil by androidx.compose.runtime.mutableFloatStateOf(1f)
    /** Bumped whenever the view should glide to a new place instead of jumping. */
    var viewSeq by mutableIntStateOf(0); private set

    private val hist = ArrayDeque<String>(); private val fut = ArrayDeque<String>()
    private var lastSnap = snap()
    val canUndo get() = tick.let { hist.isNotEmpty() }
    val canRedo get() = tick.let { fut.isNotEmpty() }

    // view: scene units -> screen pixels
    var z = .3f; var ox = 0f; var oy = 0f
    var stageW = 0f; var stageH = 0f; var density = 1f
    var guides = listOf<Guide>()
    private var autoFit = true; private var fitArg: Int? = null; private var fitAll = false
    private var lastFit = ""
    /** The cut the tutorial keeps in view, if it does. */
    private var held: Float? = null

    val images = Images { id -> ImageCache.get(id) }

    val W get() = p.W
    val H get() = p.H
    val TW get() = p.TW
    fun selEl(): El? = p.els.find { it.id == sel }

    fun dirty() { tick++ }

    init {
        lastFit = p.format + p.n
        loadImages()
    }

    fun loadImages() {
        val missing = p.assets.keys.filter { ImageCache.get(it) == null }
        if (missing.isEmpty()) return
        scope.launch {
            for (id in missing) {
                val f = store.assetFile(p, id) ?: continue
                val b = withContext(Dispatchers.IO) { store.decode(f, ImageCache.PREVIEW) } ?: continue
                ImageCache.putPreview(id, b); dirty()
            }
        }
    }

    /* ---------------- Undo / save ---------------- */
    private fun snap() = json.encodeToString(Snap.serializer(), Snap(p.format, p.n, p.bg, p.els, p.tpl))

    fun commit() {
        val s = snap(); if (s == lastSnap) return
        hist.addLast(lastSnap); if (hist.size > 60) hist.removeFirst(); fut.clear(); lastSnap = s; save(); dirty()
    }

    private fun restore(s: String) {
        val o = json.decodeFromString(Snap.serializer(), s)
        p.format = o.format; p.n = o.n; p.bg = o.bg; p.els = o.els.toMutableList(); p.tpl = o.tpl
        lastSnap = s; if (sel != null && selEl() == null) sel = null
        fitIfNeeded(); save(); dirty()
    }
    fun undo() { if (hist.isEmpty()) return; fut.addLast(lastSnap); restore(hist.removeLast()) }
    fun redo() { if (fut.isEmpty()) return; hist.addLast(lastSnap); restore(fut.removeLast()) }

    private var saveJob: Job? = null
    // cleared first, because saveNow cancels saveJob and would stop itself
    fun save() { saveJob?.cancel(); saveJob = scope.launch { delay(700); saveJob = null; saveNow() } }

    suspend fun saveNow() {
        saveJob?.cancel()
        p.updated = System.currentTimeMillis()
        pruneAssets()
        val text = json.encodeToString(Project.serializer(), p)
        val thumb = try { thumb() } catch (e: Exception) { null }
        store.save(p.id, text, thumb, p.assets.values.toSet())
    }

    private fun pruneAssets() {
        val used = HashSet<String>()
        p.els.forEach { used += it.assets }; p.bg.img?.let { used += it }
        for (h in hist + fut) {
            val s = json.decodeFromString(Snap.serializer(), h)
            s.els.forEach { used += it.assets }; s.bg.img?.let { used += it }
        }
        used += p.tray; used += pending
        p.assets.keys.retainAll(used)
    }

    fun thumb() = Render.renderBitmap(p, images, min(480f / H, 8000f / TW), ph = if (p.own) Ph.SAMPLE else Ph.SOFT)

    /* ---------------- View ---------------- */
    fun setStage(w: Float, h: Float, d: Float) {
        val changed = w != stageW || h != stageH
        stageW = w; stageH = h; density = d
        if (changed && w > 0 && h > 0) { if (held != null) layHeld() else if (autoFit) fitView(fitArg, fitAll, keep = true) else clampView(); dirty() }
    }

    /** Glides to the cut at [seam], with the slides on both sides of it in view. It stays so while the stage changes size. */
    fun hold(seam: Float) { if (stageW <= 0) return; settleView(); viewSeq++; held = seam; layHeld(); dirty() }
    private fun layHeld() { val s = held ?: return; z = max(.02f, min((stageH - 44 * density) / H, (stageW - 32 * density) / (W * 1.5f))); ox = stageW * .6f - s * z; oy = (stageH - H * z) * .42f; clampView() }
    /** Back to seeing it all, unless it already is. */
    fun unhold() { if (held != null || !autoFit) fitView() }

    /** Where the view was before the last animated fit; the canvas glides from here to [z], [ox], [oy]. */
    var vz0 = z; var vox0 = 0f; var voy0 = 0f
    fun settleView() { vz0 = z; vox0 = ox; voy0 = oy }

    fun fitView(slide: Int? = null, all: Boolean = false, keep: Boolean = false) {
        if (stageW <= 0) return
        if (!keep) { held = null; autoFit = true; fitArg = slide; fitAll = all; vz0 = z; vox0 = ox; voy0 = oy; viewSeq++ }
        val sw = stageW; val sh = stageH; val padT = 22 * density; val padB = 22 * density
        val zH = max(.02f, (sh - padT - padB) / H); val zW = max(.02f, (sw - 32 * density) / W)
        z = min(zH, zW)
        oy = padT + (sh - padT - padB - H * z) / 2
        if (slide == null) {
            val ext = TW + (if (p.n < 20) W * .75f else 0f); val fitAllZ = (sw - 32 * density) / ext
            if (p.n > 1 && (all || fitAllZ * H >= (sh - padT - padB) * .55f)) z = min(z, fitAllZ)
            else if (p.n > 1) z = min(zH, sw * .8f / W)
            z = max(.02f, z); oy = padT + (sh - padT - padB - H * z) / 2
            ox = if (ext * z > sw) 16 * density else (sw - ext * z) / 2
        } else ox = sw / 2 - (slide + .5f) * W * z
        clampView(); dirty()
    }

    fun slideOf(e: El) = floor((e.x + e.w / 2) / W).toInt().coerceIn(0, p.n - 1)

    fun clampView() {
        val sw = stageW; val sh = stageH
        val tw = (TW + (if (p.n < 20) W * .5f + 60 * density / z else 0f)) * z; val th = H * z; val m = 80 * density
        ox = if (tw < sw - 2 * m) ox.coerceIn(min(m, sw - m - tw), max(m, sw - m - tw)) else ox.coerceIn(sw - m - tw, m)
        val lo = min(40 * density, sh - th - 20 * density) - (if (th > sh) th - sh + 60 * density else 0f)
        val hi = max(40 * density, sh - th - 20 * density) + 40 * density
        oy = oy.coerceIn(min(lo, hi), max(lo, hi))
    }

    fun fitIfNeeded() { val k = p.format + p.n; if (k != lastFit) { lastFit = k; fitView() } }

    fun curSlide(): Int = floor((stageW / 2 - ox) / z / W).toInt().coerceIn(0, p.n - 1)

    fun toScene(o: Offset) = Offset((o.x - ox) / z, (o.y - oy) / z)

    class Tile(val x: Float, val y: Float, val w: Float, val h: Float)
    fun addTile(): Tile { val w = min(W * .5f, 220 * density / z); return Tile(TW + 30 * density / z, 0f, w, H) }

    fun handles(e: El): List<Triple<String, Float, Float>> {
        val px = density / z
        val hs = mutableListOf(Triple("br", e.w / 2, e.h / 2), Triple("rot", 0f, -e.h / 2 - 34 * px))
        if (e.cut != null || e.t == "part") return hs // cutouts and cut parts keep their proportions
        if (e.t != "sticker") hs += Triple("mr", e.w / 2, 0f)
        if (e.t == "img" || e.t == "shape" || e.t == "trans") hs += Triple("mb", 0f, e.h / 2)
        return hs
    }

    private fun toLocal(e: El, s: Offset): Offset {
        val cx = e.x + e.w / 2; val cy = e.y + e.h / 2; val a = -e.r * DEG; val dx = s.x - cx; val dy = s.y - cy
        return Offset(dx * cos(a) - dy * sin(a), dx * sin(a) + dy * cos(a))
    }
    private fun hitEl(e: El, s: Offset, pad: Float = 0f): Boolean { val l = toLocal(e, s); return abs(l.x) <= e.w / 2 + pad && abs(l.y) <= e.h / 2 + pad }
    private fun hitHandle(e: El, s: Offset): String? {
        if (e.lock) return null
        val l = toLocal(e, s); val r = 22 * density / z
        return handles(e).firstOrNull { (_, hx, hy) -> hypot(l.x - hx, l.y - hy) < r }?.first
    }
    private fun hitTest(s: Offset): El? = p.els.lastOrNull { hitEl(it, s, 4 * density / z) }

    /* ---------------- Gestures ---------------- */
    private class Drag(
        val kind: String, val s0: Offset = Offset.Zero, val p0: Offset = Offset.Zero, val el0: El? = null,
        val h: String? = null, val ox0: Float = 0f, val oy0: Float = 0f, val z0: Float = 0f,
        val target: String = "", val d0: Float = 0f, val a0: Float = 0f, val m0: Offset = Offset.Zero,
        var moved: Boolean = false, var changed: Boolean = false, val tapEmpty: Boolean = false,
    )
    private val ptrs = LinkedHashMap<Long, Offset>()
    private var drag: Drag? = null
    private var lastTapT = 0L; private var lastTapId: String? = null
    val dragging get() = drag != null

    /** Shrinks the panel when the person starts working on the canvas. */
    var onCanvasWork: () -> Unit = {}

    fun pointerDown(id: Long, pt: Offset) {
        ptrs[id] = pt; settleView()
        if (ptrs.size == 2) {
            val (a, b) = ptrs.values.toList(); val e = selEl(); val d = drag
            // Two fingers on a photo zoom the photo and leave its frame alone. Anything else scales as a whole.
            val target = when {
                e == null || d == null -> "view"
                d.kind == "crop" -> "crop"
                d.kind != "move" || e.lock -> "view"
                adjustable(e) -> { d.el0?.let { e.x = it.x; e.y = it.y }; guides = emptyList(); cropMode = true; "crop" }
                else -> "el"
            }
            drag = Drag("pinch", target = target,
                d0 = hypot(a.x - b.x, a.y - b.y), a0 = atan2(b.y - a.y, b.x - a.x), m0 = Offset((a.x + b.x) / 2, (a.y + b.y) / 2),
                z0 = z, ox0 = ox, oy0 = oy, el0 = e?.copyDeep())
            return
        }
        if (ptrs.size > 2) return
        val s = toScene(pt); val e = selEl()
        if (e != null && !cropMode) { hitHandle(e, s)?.let { drag = Drag("handle", h = it, s0 = s, el0 = e.copyDeep()); return } }
        // While adjusting, every drag belongs to the photo. A tap outside it finishes.
        if (cropMode && adjustable(e)) { drag = Drag("crop", p0 = pt, s0 = s, el0 = e!!.copyDeep(), tapEmpty = !hitEl(e, s)); return }
        if (cropMode) setCrop(false)
        val hit = hitTest(s)
        if (hit != null) {
            if (sel != hit.id) select(hit.id)
            drag = Drag("move", s0 = s, p0 = pt, el0 = hit.copyDeep())
        } else {
            drag = Drag("pan", p0 = pt, ox0 = ox, oy0 = oy, tapEmpty = true)
        }
        dirty()
    }

    fun pointerMove(id: Long, pt: Offset) {
        if (!ptrs.containsKey(id)) return
        val d = drag ?: return
        ptrs[id] = pt
        val s = toScene(pt); val e = selEl()
        if (d.kind == "pinch") {
            if (ptrs.size < 2) return
            val (a, b) = ptrs.values.toList()
            val k = hypot(a.x - b.x, a.y - b.y) / max(1f, d.d0); val ang = atan2(b.y - a.y, b.x - a.x) - d.a0
            when {
                d.target == "view" -> {
                    val m = Offset((a.x + b.x) / 2, (a.y + b.y) / 2); val nz = (d.z0 * k).coerceIn(.05f, 3f)
                    autoFit = false; held = null; onCanvasWork()
                    ox = m.x - (d.m0.x - d.ox0) * nz / d.z0; oy = m.y - (d.m0.y - d.oy0) * nz / d.z0; z = nz; clampView()
                }
                d.target == "crop" && e != null && d.el0 != null ->
                    movePhoto(e, d.el0, toScene(d.m0), toScene(Offset((a.x + b.x) / 2, (a.y + b.y) / 2)), k)
                e != null && d.el0 != null -> { scaleAbout(e, d.el0, k); e.r = snapAngle(d.el0.r + ang / DEG) }
            }
            d.changed = true; dirty(); return
        }
        if (d.kind == "pan") {
            val dx = pt.x - d.p0.x; val dy = pt.y - d.p0.y
            if (abs(dx) + abs(dy) > 6 * density) d.moved = true
            ox = d.ox0 + dx; oy = d.oy0 + dy
            if (d.moved) { autoFit = false; held = null; onCanvasWork() }
            clampView(); dirty(); return
        }
        if (e == null) return
        val o = d.el0 ?: return
        val dx = s.x - d.s0.x; val dy = s.y - d.s0.y
        when (d.kind) {
            "move" -> {
                if (!d.moved && hypot(pt.x - d.p0.x, pt.y - d.p0.y) < 6 * density) return
                d.moved = true; if (e.lock) return
                val r = snapMove(e, o.x + dx, o.y + dy); e.x = r.x; e.y = r.y
            }
            "crop" -> {
                if (!d.moved && hypot(pt.x - d.p0.x, pt.y - d.p0.y) < 6 * density) return
                d.moved = true; movePhoto(e, o, d.s0, s, 1f)
            }
            "handle" -> {
                val cx = o.x + o.w / 2; val cy = o.y + o.h / 2
                when (d.h) {
                    "br" -> scaleAbout(e, o, hypot(s.x - cx, s.y - cy) / max(1f, hypot(d.s0.x - cx, d.s0.y - cy)))
                    "rot" -> e.r = snapAngle(atan2(s.y - cy, s.x - cx) / DEG + 90)
                    else -> {
                        val l = toLocal(o, s)
                        if (d.h == "mr") { e.w = max(30f, 2 * abs(l.x)); e.x = cx - e.w / 2 }
                        if (d.h == "mb") { e.h = max(30f, 2 * abs(l.y)); e.y = cy - e.h / 2 }
                    }
                }
            }
        }
        d.changed = true; dirty()
    }

    fun pointerUp(id: Long) {
        if (!ptrs.containsKey(id)) return
        ptrs.remove(id)
        if (ptrs.isNotEmpty()) {
            val d = drag; val e = selEl()
            if (d?.kind == "pinch") drag = if (d.target == "crop" && e != null && ptrs.size == 1) {
                // one finger left on the photo: keep moving it from here
                val pt = ptrs.values.first(); Drag("crop", p0 = pt, s0 = toScene(pt), el0 = e.copyDeep(), changed = d.changed)
            } else Drag("none", changed = d.changed)
            return
        }
        val d = drag; drag = null; guides = emptyList()
        if (d == null) return
        if (d.kind == "pan" && !d.moved && d.tapEmpty) {
            val s = toScene(d.p0); val r = addTile()
            if (p.n < 20 && s.x >= r.x && s.x <= r.x + r.w && s.y >= r.y && s.y <= r.y + r.h) addSlideEnd() else select(null)
        }
        if (d.kind == "crop" && !d.moved && d.tapEmpty) { setCrop(false); hitTest(d.s0)?.let { select(it.id) } }
        if (d.kind == "move" && !d.moved) {
            val e = selEl(); val now = System.currentTimeMillis()
            if (e != null && e.t == "img" && e.src == null) { if (!framing) host.pickPhotos(e.id) }
            else if (e != null && now - lastTapT < 350 && lastTapId == e.id) {
                if (e.t == "text") { tab = null; if (sheet == Sheet.MIN) sheet = Sheet.HALF; focusText++ }
                if (e.t == "img" && e.src != null && e.cut == null) setCrop(true)
            }
            lastTapT = now; lastTapId = e?.id
        }
        if ((d.kind == "move" && d.moved) || d.changed) commit()
        dirty()
    }

    fun pointerCancel() { ptrs.clear(); val d = drag; drag = null; guides = emptyList(); if (d != null && (d.moved || d.changed)) commit(); dirty() }


    private fun snapAngle(a0: Float): Float {
        val a = ((a0 % 360) + 540) % 360 - 180
        for (t in listOf(-180f, -90f, -45f, 0f, 45f, 90f, 180f)) if (abs(a - t) < 4) return t
        return (a * 10).roundToInt() / 10f
    }

    private fun scaleAbout(e: El, o: El, k0: Float) {
        val cx = o.x + o.w / 2; val cy = o.y + o.h / 2
        val k = max(k0, 24 / min(o.w, if (o.h > 0) o.h else o.w))
        e.w = o.w * k; e.h = o.h * k
        if (e.t == "text") { e.fs = max(6f, o.fs * k); if (e.sw > 0) e.sw = o.sw * k }
        if (e.t == "img" && e.bw > 0) e.bw = o.bw * k
        e.x = cx - e.w / 2; e.y = cy - e.h / 2
    }

    private fun snapMove(e: El, x0: Float, y0: Float): Offset {
        var x = x0; var y = y0
        val gs = mutableListOf<Guide>(); val t = 9 * density / z
        val xs = mutableListOf<Float>(); val ys = mutableListOf(0f, H / 2, H)
        for (i in 0..p.n) { xs += i * W; if (i < p.n) xs += (i + .5f) * W }
        for (o in p.els) if (o.id != e.id) { xs += listOf(o.x, o.x + o.w / 2, o.x + o.w); ys += listOf(o.y, o.y + o.h / 2, o.y + o.h) }
        var bx: Pair<Float, Float>? = null; var by: Pair<Float, Float>? = null
        // strips line up by their middle
        val offX = if (e.t == "trans") listOf(e.w / 2) else listOf(0f, e.w / 2, e.w); val offY = if (e.t == "trans") listOf(e.h / 2) else listOf(0f, e.h / 2, e.h)
        for (off in offX) for (g in xs) { val dd = x + off - g; if (abs(dd) < t && (bx == null || abs(dd) < abs(bx.first))) bx = dd to g }
        for (off in offY) for (g in ys) { val dd = y + off - g; if (abs(dd) < t && (by == null || abs(dd) < abs(by.first))) by = dd to g }
        bx?.let { x -= it.first; gs += Guide(x = it.second) }
        by?.let { y -= it.first; gs += Guide(y = it.second) }
        guides = gs
        return Offset(x, y)
    }

    /* ---------------- Element ops ---------------- */
    fun add(e: El, noSel: Boolean = false): El { e.id = uid(); p.els += e; pop(listOf(e)); if (!noSel) select(e.id); commit(); return e }
    private fun centerOfView(): Offset { val s = curSlide(); return Offset((s + .5f) * W, H / 2) }

    fun select(id: String?) {
        if (id != sel) cropMode = false; sel = id
        if (id != null && sheet == Sheet.MIN) sheet = Sheet.HALF
        dirty()
    }
    /** Adjust mode: the frame stays as it is while the photo inside it is zoomed and moved. */
    fun setCrop(on: Boolean) { cropMode = on; if (on) onCanvasWork(); dirty() }
    /** The frames stay open while a photo is selected, so they can be tried on it. */
    val framing get() = tab == "frame" && (sel == null || selEl()?.let(::isPhoto) == true)
    fun isPhoto(e: El) = e.t == "img" && e.cut == null
    /** Opens the frames on the photo in view, unless another is selected. */
    fun openFrames() {
        if (selEl()?.let(::isPhoto) != true) {
            val c = toScene(Offset(stageW / 2, stageH / 2))
            select(p.els.filter { isPhoto(it) && !it.lock }.minByOrNull { hypot(it.x + it.w / 2 - c.x, it.y + it.h / 2 - c.y) + (if (it.src != null) 0f else 1e6f) }?.id)
        }
        cropMode = false; tab = "frame"; if (sheet == Sheet.MIN) sheet = Sheet.HALF; dirty()
    }
    fun addEmptyFrame() { select(null); applyFrame("polaroid") }
    fun adjustable(e: El?) = e != null && e.t == "img" && e.src != null && e.cut == null

    /** Zooms the photo in [e] by [k] from its state in [o], moving the point under [from] to [to]. The frame never changes. */
    private fun movePhoto(e: El, o: El, from: Offset, to: Offset, k: Float) {
        val src = e.src?.let { images.get(it) } ?: return
        val b = e.frameBox(); val sc = max(b.w / src.width, b.h / src.height); val z0 = max(1f, o.cz); val m = if (e.flip) -1 else 1
        e.cz = (z0 * k).coerceIn(1f, 6f); val q = e.cz / z0
        val p0 = toLocal(o, from); val p1 = toLocal(o, to)
        fun axis(size: Float, box: Float, c0: Float, a: Float, z: Float): Float {
            val off = z - (a + c0 * (size * z0 - box) / 2) * q; val ex = size * e.cz - box
            return if (ex > 1) (-2 * off / ex).coerceIn(-1f, 1f) else 0f
        }
        e.cx = axis(src.width * sc, b.w, o.cx, (p0.x - b.x) * m, (p1.x - b.x) * m)
        e.cy = axis(src.height * sc, b.h, o.cy, p0.y - b.y, p1.y - b.y)
    }
    /** Zooms the photo around the middle of its frame. */
    fun zoomPhoto(e: El, z: Float) {
        val b = e.frameBox(); val r = rot(b.x, b.y, e.r); val c = Offset(e.x + e.w / 2 + r.x, e.y + e.h / 2 + r.y)
        movePhoto(e, e.copyDeep(), c, c, z / max(1f, e.cz))
    }
    /** A photo in a frame comes out first and leaves the frame, ready to fill again. Everything else goes at once. */
    fun del() {
        val e = selEl() ?: return
        if (e.inFrame) { takeOut(e); return }
        p.els.remove(e); sel = null; cropMode = false; commit()
    }
    private fun takeOut(e: El) {
        val id = e.photo ?: return; restorePhoto(e)
        e.src = null; e.was = id; e.cz = 1f; e.cx = 0f; e.cy = 0f; e.keep = null
        if (id !in p.tray) p.tray += id
        cropMode = false; pop(listOf(e)); commit(); host.toast("Photo taken out. Delete again to remove the frame too.")
    }
    fun dup() { val e = selEl() ?: return; val c = e.copyDeep(); c.x += 40; c.y += 40; add(c) }
    fun layer(dir: Int?, top: Boolean = false, bottom: Boolean = false) {
        val e = selEl() ?: return; val i = p.els.indexOf(e)
        val j = if (top) p.els.size - 1 else if (bottom) 0 else (i + (dir ?: 0)).coerceIn(0, p.els.size - 1)
        p.els.removeAt(i); p.els.add(j, e); commit()
    }

    fun isDark(): Boolean {
        val c = parseColor(p.bg.c[0])
        val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
        return (r * .299 + g * .587 + b * .114) < 120 || p.bg.img != null
    }

    fun addText(preset: String) {
        val c = centerOfView()
        val e = El(t = "text", text = "Your text", font = "Inter", fs = 90f, color = "#111111", al = "center", bold = true, lh = 1.15f, sc = "#000000", w = W * .8f, h = 100f)
        TEXT_PRESETS[preset]?.apply?.invoke(e)
        if (isDark() && e.color == "#111111") e.color = "#ffffff"
        e.x = c.x - e.w / 2; e.y = c.y - 50; add(e)
    }

    fun addSticker(emoji: String) { val c = centerOfView(); val s = 260f; add(El(t = "sticker", emoji = emoji, x = c.x - s / 2, y = c.y - s / 2, w = s, h = s)) }

    fun addShape(k: String) {
        val c = centerOfView(); var w = 300f; var h = 300f
        val e = El(t = "shape", shape = k, fill = "#ffd23f", fill2 = null, sw = 0f, sc = "#111111", seed = Random.nextInt(1000))
        when (k) {
            "tape" -> { w = 360f; h = 90f; e.fill = "#f4e9d8"; e.op = .85f; e.r = -8f }
            "line" -> { w = 500f; h = 14f; e.fill = "#111111" }
            "arrow" -> { w = 360f; h = 140f; e.fill = "#111111" }
            "sparkle" -> e.fill = "#ffffff"
            "heart" -> e.fill = "#ff5a4e"
            "rect" -> e.rad = 30f
        }
        e.x = c.x - w / 2; e.y = c.y - h / 2; e.w = w; e.h = h; add(e)
    }

    /* ---------------- Photos ---------------- */
    fun emptyFrames() = p.els.count { it.t == "img" && it.src == null }

    /** Called with the photos the person picked. [target] is what they were picked for. */
    fun onPhotos(done: List<Imported>, target: String?) {
        if (done.isEmpty()) return
        when {
            target == "bg" -> { p.bg.img = done[0].id; commit(); return }
            target == "pano" -> { addPanorama(done[0]); return }
        }
        for (a in done) if (a.id !in p.tray) p.tray += a.id
        when {
            target != null && target.startsWith("replace:") ->
                p.els.find { it.id == target.removePrefix("replace:") }?.let { e -> setPhoto(e, done[0].id) }
            target != null -> p.els.find { it.id == target }?.let { e -> setPhoto(e, done[0].id) }
        }
        // show the tray, so the photos are right there to drag
        select(null); tab = "photo"; if (sheet == Sheet.MIN) sheet = Sheet.HALF
        if (Touring.on) host.toast("") // the lesson says what comes next, in the same place
        else if (target == null || done.size > 1) {
            val n = if (target == null) done.size else done.size - 1
            val it = if (n == 1) "it" else "them"
            host.toast(if (target == null) "${if (n == 1) "Photo" else "$n photos"} added. ${if (toFill().first > 0) "Fill the frames in one tap, or drag $it in." else "Drag $it onto the canvas."}"
                else "The other ${if (n == 1) "photo is" else "$n photos are"} waiting in your tray.")
        }
        commit()
    }

    /* ---------------- Photo tray and drag and drop ---------------- */
    /** Every photo in the project: the tray first, then any placed photo the tray doesn't list. */
    fun trayPhotos(): List<String> = (p.tray + p.els.mapNotNull { it.photo }).distinct().filter { it in p.assets }
    fun uses(id: String) = p.els.count { it.photo == id }
    fun removeFromTray(id: String) { p.tray.remove(id); dirty(); save() }

    private fun setPhoto(e: El, id: String) { restorePhoto(e); e.src = id; e.cx = 0f; e.cy = 0f; e.cz = 1f; pop(listOf(e)) }

    /** Tap on a tray photo: fill the next empty frame, starting from the slide in view, or place it on that slide. */
    fun placeFromTray(id: String) {
        selEl()?.takeIf { it.t == "img" }?.let { setPhoto(it, id); commit(); return }
        val s = curSlide()
        val e = p.els.filter { it.t == "img" && it.src == null }.sortedWith(compareBy<El>({ if (it.x >= s * W - 1) 0 else 1 }, { it.x }, { it.y })).firstOrNull()
        if (e != null) { setPhoto(e, id); commit(); return }
        addPhotoAt(id, centerOfView()); commit()
    }

    /** How many empty frames the unused photos can fill, and whether that is every one of them. */
    fun toFill(): Pair<Int, Boolean> {
        val empty = emptyFrames(); val unused = if (empty == 0) 0 else trayPhotos().count { uses(it) == 0 }
        return min(empty, unused) to (unused >= empty)
    }

    /** What the fill button over the canvas says, or null while there is nothing to fill or something else is going on. */
    fun fillLabel(): String? {
        val (n, all) = toFill()
        if (n == 0 || trayDrag != null) return null
        val e = selEl()
        if (if (e != null) e.t != "img" || e.src != null || dragging || tab == "frame" else tab !in listOf(null, "photo", "tpl", "layout")) return null
        return when { !all -> "Fill $n ${if (n == 1) "frame" else "frames"}"; n == 1 -> "Fill the empty frame"; n == 2 -> "Fill both frames"; else -> "Fill all $n frames" }
    }

    /** Puts unplaced tray photos into the empty frames, in order. */
    fun fillEmptyFrames() {
        val free = ArrayDeque(trayPhotos().filter { uses(it) == 0 })
        val empties = p.els.filter { it.t == "img" && it.src == null }.sortedWith(compareBy<El>({ it.x }, { it.y }))
        var n = 0
        for (e in empties) e.was?.let { if (free.remove(it)) { e.src = it; n++ } } // a photo that was taken out goes back where it was
        for (e in empties) if (e.src == null) { e.src = free.removeFirstOrNull() ?: break; n++ }
        pop(empties.filter { it.src != null }); commit()
        host.toast(if (n == 0) "No unused photos in the tray" else "Filled $n ${if (n == 1) "frame" else "frames"}")
    }

    /** Puts into every empty frame the sample photo it is showing. */
    suspend fun fillWithSamples(read: suspend (String, String) -> Imported?) {
        val got = HashMap<String, String>(); val empties = p.els.filter { it.t == "img" && it.src == null }
        try {
            for (n in empties.map(Samples::nameFor).distinct()) { val id = uid(); pending += id; got[n] = id; if (read(n, id) == null) { got -= n; pending -= id } }
            val filled = empties.filter { it.src == null && it in p.els && Samples.nameFor(it) in got }; for (e in filled) e.src = got[Samples.nameFor(e)]
            pop(filled, .92f, 60f); commit()
        } finally { pending -= got.values.toSet() }
    }

    private fun addPhotoAt(id: String, c: Offset) {
        val b = ImageCache.get(id); val aw = (b?.width ?: 4).toFloat(); val ah = (b?.height ?: 3).toFloat()
        val m = min(W, H) * .6f; val k = min(m / aw, m / ah)
        val n = frameEl(c.x - aw * k / 2, c.y - ah * k / 2, aw * k, ah * k) { src = id; loose = true }
        n.id = uid(); p.els += n; pop(listOf(n))
    }

    /** Where the canvas sits on screen, so a photo dragged from the tray can find what is under the finger. */
    var stageOrigin = Offset.Zero
    var trayDrag by mutableStateOf<String?>(null); private set
    var dragPos by mutableStateOf(Offset.Zero); private set
    var dropHover by mutableStateOf<String?>(null); private set
    var dropOnCanvas by mutableStateOf(false); private set

    private fun overStage(root: Offset): Offset? {
        val l = root - stageOrigin
        return if (l.x in 0f..stageW && l.y in 0f..stageH) toScene(l) else null
    }
    private fun frameAt(s: Offset): El? = p.els.lastOrNull { it.t == "img" && it.cut == null && !it.lock && hitEl(it, s) }

    fun trayDragStart(id: String, root: Offset) { trayDrag = id; trayDragMove(root) }
    fun trayDragMove(root: Offset) {
        dragPos = root
        val s = overStage(root)
        dropOnCanvas = s != null
        val f = s?.let { frameAt(it) }?.id
        if (f != dropHover) { dropHover = f; dirty() }
    }
    fun trayDragEnd(cancel: Boolean = false) {
        val id = trayDrag ?: return
        val s = if (cancel) null else overStage(dragPos)
        trayDrag = null; dropHover = null; dropOnCanvas = false
        if (s == null) { dirty(); return }
        val f = frameAt(s)
        if (f != null) setPhoto(f, id) else addPhotoAt(id, s)
        commit()
    }

    /* ---------------- Cutouts ---------------- */
    /** True while a person is being cut out of a photo. */
    var cutting by mutableStateOf(false); private set
    /** Pictures being written that nothing on the canvas uses yet. */
    private val pending = HashSet<String>()

    /** Brings photos in one by one. Autosave keeps them while the rest are still being read. */
    suspend fun <T> bringIn(from: List<T>, target: String?, read: suspend (T, String) -> Imported?): List<T> {
        val done = mutableListOf<Imported>(); val ok = mutableListOf<T>(); val ids = mutableListOf<String>()
        try {
            for (f in from) {
                val id = uid(); ids += id; pending += id
                val r = read(f, id)
                if (r != null) { done += r; ok += f } else host.toast("One photo could not be read")
            }
            onPhotos(done, target)
        } finally { pending -= ids.toSet() }
        return ok
    }

    /**
     * Removes the background behind the people in the selected photo. With [lift], the photo stays and the
     * person becomes a new layer on top, in exactly the same place.
     */
    fun cutOut(lift: Boolean) {
        val id0 = selEl()?.takeIf { it.src != null && it.cut == null }?.id ?: return
        if (cutting) return
        val photo = selEl()!!.src!!; val into = uid()
        cutting = true; cropMode = false; pending += into
        p.assets[into] = "$into." + (if (android.os.Build.VERSION.SDK_INT >= 30) "webp" else "png")
        scope.launch {
            try {
                val r = store.cutPeople(p, photo, into)
                val o = p.els.find { it.id == id0 }
                if (o == null || o.src != photo || o.cut != null) return@launch
                if (r == null) { host.toast("No person found in this photo"); return@launch }
                placeCut(o, into, r, lift)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (e: Throwable) { android.util.Log.w("Kainchi", "cutout failed", e); host.toast("The cutout did not work on this photo")
            } finally { cutting = false; pending -= into; dirty() }
        }
    }

    private fun placeCut(o: El, into: String, r: app.kainchi.data.CutPeople, lift: Boolean) {
        val b = o.frameBox(); val iw = r.photoW; val ih = r.photoH; val pw = r.bitmap.width; val ph = r.bitmap.height
        val s = max(b.w / iw, b.h / ih) * o.cz; val dw = iw * s; val dh = ih * s
        var lx = -dw / 2 - o.cx * (dw - b.w) / 2 + (r.x + pw / 2f) * s
        val ly = -dh / 2 - o.cy * (dh - b.h) / 2 + (r.y + ph / 2f) * s + b.y
        if (o.flip) lx = -lx
        lx += b.x
        val d = rot(lx, ly, o.r); val cx = o.x + o.w / 2 + d.x; val cy = o.y + o.h / 2 + d.y; val nw = pw * s; val nh = ph * s
        val c = Cut(o.src!!, lx, ly, nw, lift, o.w, o.h, o.cz, o.cx, o.cy, o.mask, o.rad, o.frame, o.edge, o.bw, o.bc, o.shadow, o.flip)
        val e = if (lift) o.copyDeep().apply { id = uid(); lock = false } else o
        e.src = into; e.cut = c; e.w = nw; e.h = nh; e.x = cx - nw / 2; e.y = cy - nh / 2
        e.cz = 1f; e.cx = 0f; e.cy = 0f; e.mask = "rect"; e.rad = 0f; e.frame = "none"; e.edge = "none"; e.bw = 0f; e.bc = "#ffffff"; e.shadow = false
        if (lift) { p.els += e; if (sel == o.id) sel = e.id; host.toast("The person is now their own layer on top. Drag them anywhere.") }
        pop(listOf(e)); commit()
    }

    /** Back to the whole photo, keeping the size and place the person has now. */
    fun bringBackground() { val e = selEl() ?: return; restorePhoto(e); commit() }

    /* ---------------- Frames ---------------- */
    /** Frames the selected photo, or adds an empty frame to fill. */
    fun applyFrame(key: String) {
        selEl()?.takeIf { it.t == "img" && it.cut == null }?.let { it.dress(key); pop(listOf(it), .93f); commit(); return }
        val c = centerOfView(); val w = min(W, H) * .62f; val h = if (key == "film") w * .8f else w * 1.2f
        add(frameEl(c.x - w / 2, c.y - h / 2, w, h).apply { dress(key) })
    }

    private fun addPanorama(a: Imported) {
        add(frameEl(0f, 0f, TW, H) { src = a.id; loose = true }); layer(null, bottom = true); host.toast("Photo spread across all slides")
    }

    /* ---------------- Layouts ---------------- */
    fun applyLayout(kind: String, key: String) {
        val g = lay.gap; val m = lay.margin; val one = kind == "one"; val sl = curSlide()
        if (lay.clear) {
            if (one) p.els.removeAll { it.t == "img" && it.cut == null && it.x >= sl * W - 2 && it.x + it.w <= (sl + 1) * W + 2 }
            else p.els.removeAll { it.t == "img" && it.cut == null }
        }
        val n = if (one) 1 else p.n
        val ax = if (one) sl * W + m else m; val aw = (if (one) W else TW) - 2 * m; val ay = m; val ah = H - 2 * m; val ux = aw / n
        val rects = if (one) L1.getValue(key) else LS.getValue(key)(p.n)
        val tilt = key == "tilt2"; val eps = 1e-4f; val added = ArrayList<El>()
        rects.forEachIndexed { i, r ->
            val l = if (r[0] < eps) g else g / 2; val t = if (r[1] < eps) g else g / 2
            val rt = if (r[0] + r[2] > n - eps) g else g / 2; val b = if (r[1] + r[3] > 1 - eps) g else g / 2
            val e = frameEl(ax + r[0] * ux + l, ay + r[1] * ah + t, max(40f, r[2] * ux - l - rt), max(40f, r[3] * ah - t - b)) { rad = lay.rad }
            if (tilt) { e.r = if (i > 0) 4f else -4f; e.shadow = true; e.bw = 14f }
            added += e
            val lastImg = p.els.lastOrNull { it.t == "img" && it.cut == null }
            p.els.add(if (lastImg != null) p.els.indexOf(lastImg) + 1 else 0, e)
        }
        if (!one) p.tpl = null
        pop(added, .8f, 35f); sel = null; commit()
        host.toast("Tap a frame to add a photo, or add several at once")
    }

    /* ---------------- Templates ---------------- */
    /** Shows the template first. Nothing changes until it is used. */
    fun applyTemplate(k: String) {
        val t = (host.mine + TEMPLATES).find { it.k == k } ?: return
        looking = t
    }
    /** How many slides the project has once [t] is used. */
    fun slidesWith(t: Template) = t.own?.n ?: if (t.k == "ba" && p.n < 2) 2 else if (p.n < t.n && p.format != "post") t.n else p.n
    fun applyTemplate2(t: Template, quiet: Boolean = false) {
        t.own?.let { o ->
            scope.launch {
                try { store.fill(p, o) } catch (e: java.io.IOException) { host.toast("There is no room to use this template"); return@launch }
                loadImages(); pop(p.els.toList(), .8f, 30f); sel = null; commit(); fitIfNeeded(); dirty(); host.toast("${t.name} added")
            }
            return
        }
        p.n = slidesWith(t)
        buildTemplate(p, t); if (!quiet) pop(p.els.toList(), .8f, 30f); sel = null; commit(); fitIfNeeded(); dirty()
        if (!Touring.on) host.toast("${t.name} added. Tap frames to add photos.")
    }

    /* ---------------- Transitions and edges ---------------- */
    fun transStyle(): String? = p.els.firstOrNull { it.onSeam }?.shape
    fun applyTrans(k: String) {
        if (p.n < 2) { p.n = 2; extendTemplate(p, 1); host.toast("Added a second slide so there is an edge to join") }
        p.els.removeAll { it.onSeam }
        val d = Dims(W, H, p.n)
        val added = (1 until p.n).map { transEl(k, it, d) }
        p.els += added; pop(added)
        sel = null; commit(); fitIfNeeded()
    }
    /** Where two photos on slide [s] meet, closest to the middle; or the middle itself. */
    private fun photoJoin(s: Int, across: Boolean): Float {
        val a0 = s * W; val mid = if (across) H / 2 else a0 + W / 2; var best = mid; var bd = Float.MAX_VALUE
        val ims = p.els.filter { it.t == "img" && it.cut == null && abs(it.r) < 1 && it.x < a0 + W - 1 && it.x + it.w > a0 + 1 }
        for (a in ims) for (b in ims) if (a !== b) {
            val gap = if (across) b.y - a.y - a.h else b.x - a.x - a.w
            val overlap = if (across) min(a.x + a.w, b.x + b.w) - max(a.x, b.x) else min(a.y + a.h, b.y + b.h) - max(a.y, b.y)
            val at = (if (across) b.y else b.x) - gap / 2; val d = abs(at - mid)
            if (abs(gap) < 90 && overlap > 40 && d < bd && (across || (at > a0 + W * .05f && at < a0 + W * .95f))) { best = at; bd = d }
        }
        return best
    }
    /** Adds one loose strip to the slide in view: across ("h"), down ("v") or corner to corner ("d"). */
    fun addTear(dir: String) {
        val last = p.els.lastOrNull { it.t == "trans" }; val s = curSlide()
        val e = transEl(last?.shape ?: "torn", 0, Dims(W, H, p.n)); e.free = true
        if (last != null) { e.fill = last.fill; e.fill2 = last.fill2; e.amp = last.amp; e.shadow = last.shadow }
        var cx = (s + .5f) * W; var cy = H / 2
        when (dir) {
            "h" -> { e.h = W + 40; e.r = 90f; cy = photoJoin(s, true) }
            "d" -> { e.h = hypot(W, H) + 80; e.r = (atan2(W, H) / DEG * 10).roundToInt() / 10f }
            else -> cx = photoJoin(s, false)
        }
        e.x = cx - e.w / 2; e.y = cy - e.h / 2; add(e)
    }
    fun retearAll() { for (e in p.els) if (e.t == "trans") e.seed = Random.nextInt(10000); commit() }
    fun removeTrans() { p.els.removeAll { it.onSeam }; sel = null; commit() }
    fun transEverywhere() {
        val b = selEl() ?: return
        p.els.removeAll { it.onSeam && it !== b }
        for (i in 1 until p.n) if (abs(b.x + b.w / 2 - i * W) > W * .25f) p.els += b.copyDeep().apply { id = uid(); x = i * W - b.w / 2; seed = Random.nextInt(10000) }
        commit(); host.toast("Every slide edge now uses this style")
    }
    fun setTransStyle(e: El, k: String) { val st = TSTYLE[k] ?: return; e.shape = k; e.fill = st.fill; e.fill2 = st.fill2; e.amp = st.amp; e.shadow = st.shadow; commit() }
    fun edgesForAll(k: String) {
        val ims = p.els.filter { it.t == "img" && !it.framed && it.cut == null }
        if (ims.isEmpty()) return host.toast("Add some photos first")
        ims.forEachIndexed { i, o -> o.edge = k; o.mask = "rect"; if (o.seed <= 1) o.seed = 5 + i * 13 }
        commit(); host.toast(if (k == "none") "Photo edges are straight again" else "Edges added to every photo")
    }

    /* ---------------- Slides and size ---------------- */
    fun addSlideEnd() {
        if (p.n >= 20) return host.toast("20 slides is the most Instagram allows")
        p.n++; extendTemplate(p, p.n - 1); commit(); lastFit = p.format + p.n; fitView(p.n - 1); host.toast("Slide ${p.n} added")
    }
    fun setN(n0: Int) {
        val n = n0.coerceIn(1, 20); if (n == p.n) return
        if (n < p.n) return removeSlide(p.n - 1)
        p.n = n; extendTemplate(p, n - 1); commit(); fitIfNeeded()
    }
    fun insertSlide(at: Int) {
        if (p.n >= 20) return host.toast("20 slides is the most Instagram allows")
        for (e in p.els) if (e.x >= at * W - 1 && e.sp == 0) e.x += W
        p.n++; extendTemplate(p, at); commit(); fitIfNeeded(); fitView(at)
    }
    fun removeSlide(s: Int) {
        if (p.n <= 1) return
        // the slide goes, its content stays: it moves onto the next slide (or the one before, for the last slide).
        // Only empty photo frames, which are just placeholders, are dropped.
        val a = s * W; val b = a + W; val last = s == p.n - 1
        fun inside(e: El) = e.sp == 0 && e.x >= a - 1 && e.x + e.w <= b + 1
        p.els.removeAll { inside(it) && it.t == "img" && it.src == null }
        for (e in p.els) if (e.sp == 0 && (if (inside(e)) last else e.x >= b - 1)) e.x -= W
        p.n--; for (e in p.els) if (e.sp != 0) e.w = TW - e.x - e.spm
        fillSeams(p); sel = null; commit(); fitIfNeeded()
    }
    /** The sheet for putting slides in order is open. */
    var arranging by mutableStateOf(false)
    /** Slides being put in order. Every move shows on the canvas at once, and all of them together are one step to undo. */
    inner class Arranging {
        private val base: String; private val redo: List<String>; private var pushed = false
        init { commit(); select(null); base = lastSnap; redo = fut.toList() }
        /** order[k] is the slide that comes to place k, counted from how it was at the start. Gives back what had to be cut. */
        fun put(order: List<Int>, look: Int): List<El> {
            if (pushed) hist.removeLast()
            lastSnap = base; p.els = json.decodeFromString(Snap.serializer(), base).els.toMutableList()
            val same = order.indices.all { order[it] == it }
            val cuts = if (same) emptyList() else arrangeSlides(p, images, order)
            commit(); pushed = lastSnap != base
            if (same) { fut.clear(); fut.addAll(redo) }
            save(); fitView(look); return cuts
        }
    }
    /** Turns the selected part back into the whole thing it was cut from. */
    fun makeWhole() { val e = selEl() ?: return; val o = wholeOf(e); p.els[p.els.indexOf(e)] = o; pop(listOf(o), .92f); commit() }
    fun changeFormat(k: String) {
        val oh = H; val ow = W; p.format = k; val s = H / oh
        if (s != 1f) for (e in p.els) {
            val sl = floor((e.x + e.w / 2) / ow); val cx = e.x + e.w / 2 - sl * ow; val k2 = min(1f, s)
            e.y = e.y * s
            if (e.t == "img" && e.w >= ow - 2 && abs(e.h - oh) < 2) { e.h = H; e.y = 0f }
            else if (k2 < 1) { val cy = e.y + e.h / 2; e.w *= k2; e.h *= k2; if (e.t == "text") e.fs *= k2; e.x = sl * ow + cx - e.w / 2; e.y = cy - e.h / 2 }
        }
        commit(); fitIfNeeded()
    }

    /* ---------------- Background ---------------- */
    fun shuffle() {
        val pal = app.kainchi.model.PALETTES.random().shuffled()
        p.bg.c = pal.toMutableList(); p.bg.seed = Random.nextInt(10000)
        if (p.bg.type == "solid") p.bg.type = if (Random.nextBoolean()) "aurora" else "linear"
        p.bg.angle = (Random.nextInt(12) * 30).toFloat(); commit()
    }

    /** Edits through the panel: [live] edits redraw now and are committed to undo when the gesture ends. */
    fun edit(live: Boolean = false, block: () -> Unit) { block(); if (live) dirty() else commit() }

    fun setTextSize(e: El, v: Float) { val cy = e.y + e.h / 2; e.fs = v; e.h = Render.layoutText(e).h; e.y = cy - e.h / 2 }

    fun keyNudge(dx: Float, dy: Float) { val e = selEl() ?: return; e.x += dx; e.y += dy; commit() }

}

val FORMAT_KEYS = FORMATS.keys.toList()

/** Back to the whole photo, keeping the size and place a cutout has now. */
internal fun restorePhoto(e: El) {
    val c = e.cut ?: return; val k = e.w / c.cw; val cx = e.x + e.w / 2; val cy = e.y + e.h / 2
    val d = rot((if (e.flip == c.flip) c.lx else -c.lx) * k, c.ly * k, e.r)
    e.src = c.src; e.w = c.w * k; e.h = c.h * k; e.x = cx - d.x - e.w / 2; e.y = cy - d.y - e.h / 2
    e.cz = c.cz; e.cx = c.cx; e.cy = c.cy; e.mask = c.mask; e.rad = c.rad; e.frame = c.frame; e.edge = c.edge; e.bw = c.bw * k; e.bc = c.bc; e.shadow = c.shadow
    e.cut = null
}

internal fun rot(x: Float, y: Float, a0: Float): Offset { val a = a0 * DEG; return Offset(x * cos(a) - y * sin(a), x * sin(a) + y * cos(a)) }
private const val DEG = (PI / 180).toFloat()
