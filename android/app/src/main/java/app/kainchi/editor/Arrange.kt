package app.kainchi.editor

import app.kainchi.model.El
import app.kainchi.model.Part
import app.kainchi.model.Project
import app.kainchi.model.copyDeep
import app.kainchi.model.framed
import app.kainchi.model.nearSeam
import app.kainchi.model.onSeam
import app.kainchi.model.uid
import app.kainchi.render.Images
import app.kainchi.render.Render
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/*
 * Rearranging slides. The strip is cut where slides part, and put together again in the new order. What lies on one slide goes
 * with it. What runs across slides that stay side by side goes with them. What runs across slides that part is cut at the edge,
 * so every slide keeps its look. Strips stay on slide edges, and the backdrop stays where it is. Same rules as arrange() in app.js.
 */

private class Box(val x0: Float, val x1: Float, val y0: Float, val y1: Float)

/** Where an element shows on the canvas. Text counts from its letters, not from its box. */
private fun El.inkBox(): Box {
    var l = -w / 2; var r = w / 2; var hh = h / 2
    if (t == "text") {
        val paint = Render.textPaint(this); val lay = Render.layoutText(this, paint); val m = lay.lines.maxOf { paint.measureText(it) }
        val o = if (bg != null && bgm == "line") fs * .25f else 0f
        val a = when (al) { "left" -> l + lay.pad; "right" -> r - lay.pad - m; else -> -m / 2 }
        hh = lay.h / 2; if (bg == null || bgm != "block") { l = a - o; r = a + m + o }
    }
    val q = listOf(rot(l, -hh, this.r), rot(r, -hh, this.r), rot(l, hh, this.r), rot(r, hh, this.r)); val cx = x + w / 2; val cy = y + hh
    return Box(cx + q.minOf { it.x }, cx + q.maxOf { it.x }, cy + q.minOf { it.y }, cy + q.maxOf { it.y })
}

/** A straight photo or box can be cut into two ordinary ones. Everything else becomes a part of the whole. */
private fun El.plain(images: Images) = abs(r) < .01f && !shadow && rad == 0f && when (t) {
    "shape" -> shape == "rect" && sw == 0f && fill2 == null
    "img" -> cut == null && !framed && mask == "rect" && edge == "none" && bw == 0f && (Render.filterOf(this)["vi"] ?: 0f) == 0f && src?.let { images.get(it) } != null
    else -> false
}

/** A part just as it was cut. */
private fun El.level() = part.let { it != null && r == 0f && !flip && abs(w - it.w) < .5f && abs(h - it.h) < .5f }

/** The whole photo behind a straight frame: its left edge, width and scale on the canvas. */
private class Whole(val x: Float, val w: Float, val k: Float)
private fun El.photoAt(images: Images): Whole {
    val im = images.get(src!!)!!; val k = max(w / im.width, h / im.height) * cz; val pw = im.width * k; val off = -pw / 2 - cx * (pw - w) / 2
    return Whole(x + w / 2 + if (flip) -off - pw else off, pw, k)
}

/** Gives the frame a new left edge and width, while the photo at [p] stays exactly where it is. */
private fun El.reframe(nx: Float, nw: Float, p: Whole, images: Images) {
    val im = images.get(src!!)!!; val c = nx + nw / 2; val off = if (flip) c - p.x - p.w else p.x - c; val ex = p.w - nw
    x = nx; w = nw; cz = max(1f, p.k / max(nw / im.width, h / im.height)); cx = if (ex > .5f) ((-p.w / 2 - off) * 2 / ex).coerceIn(-1f, 1f) else 0f
}

/** What is left of [e] between [a] and [b]; null where it is not cut. */
private fun cutPart(e: El, a: Float?, b: Float?, ink: Box, g: String, images: Images): El {
    val c = e.copyDeep(); c.sp = 0; c.spm = 0f
    val l = if (a == null) e.x else max(a, e.x); val r = if (b == null) e.x + e.w else min(b, e.x + e.w)
    if (e.plain(images)) { if (e.t == "img") c.reframe(l, r - l, e.photoAt(images), images) else { c.x = l; c.w = r - l }; return c }
    val q = c.part
    if (q != null && e.level()) { q.el.x -= l - e.x; c.x = l; c.w = r - l; q.w = r - l; q.l = q.l || a != null; q.r = q.r || b != null; return c }
    val x = a ?: ink.x0; val y = ink.y0; val w = (b ?: ink.x1) - x; val h = ink.y1 - y
    if (e.t == "text") c.h = Render.layoutText(e).h
    c.x -= x; c.y -= y; c.op = 1f; c.lock = false
    return El(id = e.id, t = "part", x = x, y = y, w = w, h = h, op = e.op, lock = e.lock, keep = e.keep, part = Part(g, w, h, a != null, b != null, c))
}

/** The whole thing again, at the size and place its part has now. */
internal fun wholeOf(e: El): El {
    val q = e.part ?: return e; val k = e.w / q.w; val m = if (e.flip) -1 else 1; val o = q.el; val c = o.copyDeep()
    val d = rot((o.x + o.w / 2 - q.w / 2) * k * m, (o.y + o.h / 2 - q.h / 2) * k, e.r)
    c.w *= k; c.h *= k; c.bw *= k; if (c.t == "text") { c.fs *= k; c.sw *= k }
    c.x = e.x + e.w / 2 + d.x - c.w / 2; c.y = e.y + e.h / 2 + d.y - c.h / 2; c.r = o.r * m + e.r; if (e.flip) c.flip = !o.flip
    c.id = e.id; c.op = e.op; c.lock = e.lock
    return c
}

/** Puts the slides of [p] in a new order: order[k] is the slide that comes to place k. Gives back what had to be cut. */
internal fun arrangeSlides(p: Project, images: Images, order: List<Int>): List<El> {
    val n = p.n; val w = p.W; val cuts = mutableListOf<El>(); val out = mutableListOf<El>()
    val pos = IntArray(n); order.forEachIndexed { k, s -> pos[s] = k }
    fun at(s: Int) = if (s < 0 || s >= n) s else pos[s] // whatever hangs off the strip stays outside
    // strips follow the two slides they join; the rest go to an edge of one of them, or to any that is free
    fun seam(e: El) = if (e.onSeam) nearSeam(e, w) else -1
    val old = p.els.map(::seam).filter { it in 1 until n }.distinct().sorted(); val to = HashMap<Int, Int>()
    fun put(i: Int, k: Int) { if (k in 1 until n && i !in to && k !in to.values) to[i] = k }
    old.forEach { if (at(it) == at(it - 1) + 1) put(it, at(it)) }
    old.forEach { i -> (listOf(at(i - 1) + 1, at(i), at(i - 1), at(i) + 1) + order.indices).forEach { put(i, it) } }
    for (e in p.els) {
        val sm = seam(e); val moved = to[sm]
        if (moved != null) { e.x += (moved - sm) * w; out += e; continue }
        val b = e.inkBox(); val tol = w * .02f
        var i = floor((b.x0 + tol) / w).toInt(); var j = ceil((b.x1 - tol) / w).toInt() - 1
        if (j < i) { i = floor((b.x0 + b.x1) / 2 / w).toInt(); j = i }
        i = i.coerceIn(-1, n); j = j.coerceIn(-1, n)
        val runs = mutableListOf<IntArray>()
        for (s in i..j) { val q = runs.lastOrNull(); if (q != null && at(s) == at(s - 1) + 1) q[1] = s else runs += intArrayOf(s, s) }
        if (runs.size == 1) { e.x += (at(i) - i) * w; out += e; continue }
        if (e.t == "trans" || (e.t == "img" && e.src == null)) { // empty frames and loose tears stay whole and go with the slide they are mostly on
            if (i > 0 || j < n - 1) {
                fun on(s: Int) = min(b.x1, (s + 1) * w) - max(b.x0, s * w)
                val s = order.indices.reduce { x, y -> if (on(y) > on(x) + 1) y else x }; e.x += (at(s) - s) * w
            }
            out += e; continue
        }
        val g = uid(); val kept = runs.filter { it[1] >= 0 && it[0] < n }; if (kept.size > 1) cuts += e
        kept.forEachIndexed { k, r ->
            val c = cutPart(e, if (r[0] == i) null else r[0] * w, if (r[1] == j) null else (r[1] + 1) * w, b, g, images)
            if (k > 0) c.id = uid(); c.x += (at(r[0]) - r[0]) * w; out += c
        }
    }
    p.els = out; rejoin(p, images); return cuts
}

/** Parts that lie side by side again, just as they were cut, become one. */
private fun rejoin(p: Project, images: Images) {
    val w = p.W
    fun near(a: Float, b: Float, d: Float = 1f) = abs(a - b) < d
    fun fits(a: El, b: El): Boolean {
        if (a.t != b.t || !near(a.y, b.y) || !near(a.h, b.h) || !near(a.op, b.op, .01f) || a.lock != b.lock) return false
        val pa = a.part; val pb = b.part
        if (pa != null && pb != null) return pa.g == pb.g && a.level() && b.level() && near(a.x + pa.el.x, b.x + pb.el.x)
        if (a.t != "img" || a.src != b.src || !a.plain(images) || !b.plain(images) || a.flip != b.flip || a.fp != b.fp || a.fx != b.fx || !near(a.cy, b.cy, .01f)) return false
        val x = a.photoAt(images); val y = b.photoAt(images); return near(x.x, y.x, 1.5f) && near(x.w, y.w, 1.5f)
    }
    for (s in 1 until p.n) for (a in p.els.toList()) {
        if (!near(a.x + a.w, s * w) || a !in p.els) continue
        val b = p.els.find { it !== a && near(it.x, s * w) && fits(a, it) } ?: continue
        val i = p.els.indexOfFirst { it === a }; val j = p.els.indexOfFirst { it === b }; val x1 = b.x + b.w
        if (p.els.subList(min(i, j) + 1, max(i, j)).any { val k = it.inkBox(); k.x1 > a.x && k.x0 < x1 && k.y1 > a.y && k.y0 < a.y + a.h }) continue
        val q = a.part
        if (q == null) a.reframe(a.x, a.w + b.w, a.photoAt(images), images)
        else {
            a.w += b.w; q.w += b.part!!.w; q.r = b.part!!.r
            if ((!q.l || a.x < 1) && (!q.r || a.x + a.w > p.TW - 1)) p.els[i] = wholeOf(a)
        }
        p.els.removeAt(j)
    }
}
