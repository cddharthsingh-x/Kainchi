package app.kainchi.render

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import app.kainchi.model.El
import app.kainchi.model.FILTERS
import app.kainchi.model.FRAME_COLOR
import app.kainchi.model.Project
import app.kainchi.model.frameBox
import app.kainchi.model.frameM
import app.kainchi.model.framed
import app.kainchi.ui.Look
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** How to draw photo frames that have no photo yet. */
enum class Ph { NONE, PLACEHOLDER, SOFT, SAMPLE }

fun interface Images { fun get(id: String): Bitmap? }

/** The same seeded random generator as the web app (mulberry32), so blobs and auroras match. */
fun rng(seed: Int): () -> Float {
    var a = seed
    return {
        a += 0x6D2B79F5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
        (((t xor (t ushr 14)).toLong() and 0xffffffffL).toDouble() / 4294967296.0).toFloat()
    }
}

/** Parses #rgb, #rrggbb and #rrggbbaa (CSS order) into an Android ARGB int. */
fun parseColor(s: String?, fallback: Int = 0xff000000.toInt()): Int {
    if (s == null) return fallback
    val h = s.removePrefix("#")
    return try {
        when (h.length) {
            3 -> (0xff000000.toInt()) or (h.map { "$it$it" }.joinToString("").toInt(16))
            6 -> (0xff000000.toInt()) or h.toInt(16)
            8 -> { val v = h.toLong(16); ((v and 0xff) shl 24 or (v ushr 8)).toInt() }
            else -> fallback
        }
    } catch (e: Exception) { fallback }
}

fun withAlpha(c: Int, a: Float) = (c and 0x00ffffff) or ((a.coerceIn(0f, 1f) * 255).roundToInt() shl 24)

/** HTML canvas shadowBlur is about twice the Gaussian sigma; Android's shadow radius is about sigma / 0.57. */
private fun blurRadius(b: Float) = max(.01f, b * .87f)

object Render {
    private const val DEG = (PI / 180).toFloat()

    fun filterOf(e: El): Map<String, Float> = (FILTERS[e.fp] ?: emptyMap()) + e.fx

    private var grainBmp: Bitmap? = null
    @Synchronized private fun grainShader(): Shader {
        val b = grainBmp ?: run {
            val r = rng(3); val px = IntArray(200 * 200)
            for (i in px.indices) { val v = (r() * 255).toInt(); px[i] = (0xff shl 24) or (v shl 16) or (v shl 8) or v }
            Bitmap.createBitmap(px, 200, 200, Bitmap.Config.ARGB_8888).also { grainBmp = it }
        }
        return BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    /** Brightness, contrast, saturation, warmth and fade, as one color matrix (same math as the web app). */
    private val matrixCache = HashMap<Map<String, Float>, ColorMatrixColorFilter?>()
    @Synchronized fun colorFilter(f: Map<String, Float>): ColorMatrixColorFilter? = matrixCache.getOrPut(f) {
        if (listOf("br", "co", "sa", "wa", "fa").none { (f[it] ?: 0f) != 0f }) return@getOrPut null
        val br = (f["br"] ?: 0f) * 1.6f; val ct = (f["co"] ?: 0f) * 1.28f; val cf = (259 * (ct + 255)) / (255 * (259 - ct))
        val sa = 1 + (f["sa"] ?: 0f) / 100; val wa = (f["wa"] ?: 0f) * .35f; val fa = (f["fa"] ?: 0f) / 100
        val m = ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, br, 0f, 1f, 0f, 0f, br, 0f, 0f, 1f, 0f, br, 0f, 0f, 0f, 1f, 0f))
        val o = 128 * (1 - cf)
        m.postConcat(ColorMatrix(floatArrayOf(cf, 0f, 0f, 0f, o, 0f, cf, 0f, 0f, o, 0f, 0f, cf, 0f, o, 0f, 0f, 0f, 1f, 0f)))
        val a = (1 - sa); val lr = .299f * a; val lg = .587f * a; val lb = .114f * a
        m.postConcat(ColorMatrix(floatArrayOf(sa + lr, lg, lb, 0f, 0f, lr, sa + lg, lb, 0f, 0f, lr, lg, sa + lb, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
        m.postConcat(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, wa, 0f, 1f, 0f, 0f, wa * .25f, 0f, 0f, 1f, 0f, -wa, 0f, 0f, 0f, 1f, 0f)))
        if (fa != 0f) {
            val k = 1 - fa * .35f
            m.postConcat(ColorMatrix(floatArrayOf(k, 0f, 0f, 0f, 70 * fa * .5f, 0f, k, 0f, 0f, 66 * fa * .5f, 0f, 0f, k, 0f, 74 * fa * .5f, 0f, 0f, 0f, 1f, 0f)))
        }
        ColorMatrixColorFilter(m)
    }

    /* ---------------- Paths ---------------- */
    fun rr(p: Path, x: Float, y: Float, w: Float, h: Float, r: Float) {
        val rad = max(0f, min(r, min(w / 2, h / 2)))
        p.addRoundRect(RectF(x, y, x + w, y + h), rad, rad, Path.Direction.CW)
    }

    fun path(k: String, w: Float, h: Float, r: Float = 0f, seed: Int = 1): Path {
        val x = -w / 2; val y = -h / 2; val p = Path()
        when (k) {
            "circle" -> p.addOval(RectF(x, y, -x, -y), Path.Direction.CW)
            "arch" -> {
                val ry = min(w / 2, h)
                p.moveTo(x, y + h); p.lineTo(x, y + ry)
                p.arcTo(RectF(x, y, x + w, y + 2 * ry), 180f, 180f, false)
                p.lineTo(x + w, y + h); p.close()
            }
            "heart" -> {
                p.moveTo(0f, y + h * .28f)
                p.cubicTo(0f, y, x, y, x, y + h * .32f); p.cubicTo(x, y + h * .62f, -w * .1f, y + h * .78f, 0f, y + h)
                p.cubicTo(w * .1f, y + h * .78f, w / 2, y + h * .62f, w / 2, y + h * .32f); p.cubicTo(w / 2, y, 0f, y, 0f, y + h * .28f); p.close()
            }
            "star" -> {
                for (i in 0 until 10) {
                    val a = -PI / 2 + i * PI / 5; val m = if (i % 2 == 1) .42f else 1f
                    val px = cos(a).toFloat() * w / 2 * m; val py = sin(a).toFloat() * h / 2 * m
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
            }
            "sparkle" -> {
                p.moveTo(0f, y); p.quadTo(0f, 0f, w / 2, 0f); p.quadTo(0f, 0f, 0f, h / 2)
                p.quadTo(0f, 0f, x, 0f); p.quadTo(0f, 0f, 0f, y); p.close()
            }
            "hex" -> {
                for (i in 0 until 6) {
                    val a = i * PI / 3; val px = cos(a).toFloat() * w / 2; val py = sin(a).toFloat() * h / 2
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
            }
            "blob" -> {
                val rnd = rng(seed); val n = 8
                val pts = (0 until n).map { i -> val a = i.toDouble() / n * PI * 2; val m = .78f + rnd() * .22f; floatArrayOf(cos(a).toFloat() * w / 2 * m, sin(a).toFloat() * h / 2 * m) }
                for (i in 0..n) {
                    val p0 = pts[i % n]; val p1 = pts[(i + 1) % n]; val mx = (p0[0] + p1[0]) / 2; val my = (p0[1] + p1[1]) / 2
                    if (i > 0) p.quadTo(p0[0], p0[1], mx, my) else p.moveTo(mx, my)
                }
                p.close()
            }
            "tape" -> {
                val z = min(h / 4, 14f); val s = h / 6
                p.moveTo(x, y); p.lineTo(x + w, y)
                for (i in 1..6) p.lineTo(x + w - (if (i % 2 == 1) z else 0f), y + s * i)
                p.lineTo(x, y + h)
                for (i in 5 downTo 0) p.lineTo(x + (if (i % 2 == 1) z else 0f), y + s * i)
                p.close()
            }
            "arrow" -> {
                val t = h * .32f; val hw = min(w * .35f, h)
                p.moveTo(x, -t / 2); p.lineTo(w / 2 - hw, -t / 2); p.lineTo(w / 2 - hw, y); p.lineTo(w / 2, 0f)
                p.lineTo(w / 2 - hw, h / 2); p.lineTo(w / 2 - hw, t / 2); p.lineTo(x, t / 2); p.close()
            }
            "line" -> rr(p, x, y, w, h, h / 2)
            else -> rr(p, x, y, w, h, r)
        }
        return p
    }

    private fun fillPaint(c1: String, c2: String?, w: Float, h: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        if (c2 == null) color = parseColor(c1)
        else shader = LinearGradient(-w / 2, -h / 2, w / 2, h / 2, parseColor(c1), parseColor(c2), Shader.TileMode.CLAMP)
    }

    /* ---------------- Background ---------------- */
    fun drawBg(c: Canvas, p: Project, tw: Float, hh: Float, images: Images) {
        val b = p.bg
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = parseColor(b.c[0]) }
        c.drawRect(0f, 0f, tw, hh, paint)
        if (b.type == "linear") {
            val a = b.angle * DEG; val cx = tw / 2; val cy = hh / 2
            val r = abs(tw / 2 * cos(a)) + abs(hh / 2 * sin(a))
            val cs = b.c.take(b.stops ?: 3)
            if (cs.size >= 2) {
                val g = LinearGradient(cx - cos(a) * r, cy - sin(a) * r, cx + cos(a) * r, cy + sin(a) * r,
                    cs.map { parseColor(it) }.toIntArray(), FloatArray(cs.size) { it.toFloat() / (cs.size - 1) }, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, tw, hh, Paint().apply { shader = g })
            }
        } else if (b.type == "aurora") {
            val rnd = rng(b.seed); val n = max(3, (tw / hh * 2.2f).roundToInt())
            for (i in 0 until n) {
                val x = (i + .5f) / n * tw + (rnd() - .5f) * tw / n; val y = rnd() * hh; val rad = hh * (.45f + rnd() * .5f)
                val col = parseColor(b.c[1 + i % 3])
                val g = RadialGradient(x, y, rad, col, withAlpha(col, 0f), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, tw, hh, Paint().apply { shader = g })
            }
        }
        b.img?.let { images.get(it) }?.let { im ->
            val s = max(tw / im.width, hh / im.height)
            val dw = im.width * s; val dh = im.height * s
            c.drawBitmap(im, null, RectF((tw - dw) / 2, (hh - dh) / 2, (tw + dw) / 2, (hh + dh) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        if (b.pat != "none") {
            val pc = parseColor(b.pc); val g = 54f
            if (b.pat == "grain") {
                c.drawRect(0f, 0f, tw, hh, Paint().apply { shader = grainShader(); blendMode = BlendMode.OVERLAY; alpha = (min(1f, b.po * 2) * 255).roundToInt() })
            } else {
                val pp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(pc, b.po) }
                when (b.pat) {
                    "dots" -> { var x = g / 2; while (x < tw) { var y = g / 2; while (y < hh) { c.drawCircle(x, y, 5f, pp); y += g }; x += g } }
                    "grid" -> { pp.strokeWidth = 2f; pp.style = Paint.Style.STROKE; val path = Path()
                        var x = 0f; while (x < tw) { path.moveTo(x, 0f); path.lineTo(x, hh); x += g }
                        var y = 0f; while (y < hh) { path.moveTo(0f, y); path.lineTo(tw, y); y += g }
                        c.drawPath(path, pp) }
                    "lines" -> { pp.strokeWidth = 2f; pp.style = Paint.Style.STROKE; val path = Path()
                        var y = g; while (y < hh) { path.moveTo(0f, y); path.lineTo(tw, y); y += g }
                        c.drawPath(path, pp) }
                    "stripes" -> { pp.strokeWidth = 18f; pp.style = Paint.Style.STROKE; val path = Path()
                        var x = -hh; while (x < tw) { path.moveTo(x, hh); path.lineTo(x + hh, 0f); x += g * 1.4f }
                        c.drawPath(path, pp) }
                }
            }
        }
    }

    /* ---------------- Text ---------------- */
    class TextLayout(val lines: List<String>, val lh: Float, val pad: Float, val h: Float)

    fun textPaint(e: El) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textSize = max(1f, e.fs)
        Fonts.apply(this, e.font, e.bold, e.it)
        letterSpacing = if (e.fs > 0) e.ls / e.fs else 0f
    }

    fun layoutText(e: El, paint: Paint = textPaint(e)): TextLayout {
        val pad = if (e.bg != null && e.bgm != "none") e.fs * .35f else 0f
        val maxW = max(10f, e.w - pad * 2)
        val raw = (if (e.up) e.text.uppercase() else e.text).ifEmpty { " " }
        val lines = mutableListOf<String>()
        for (para in raw.split('\n')) {
            var cur = ""
            for (word in para.split(' ')) {
                val t = if (cur.isNotEmpty()) "$cur $word" else word
                if (paint.measureText(t) > maxW && cur.isNotEmpty()) { lines += cur; cur = word } else cur = t
            }
            lines += cur
        }
        val lh = e.fs * (if (e.lh > 0) e.lh else 1.15f)
        return TextLayout(lines, lh, pad, lines.size * lh + pad * 2)
    }

    private class Shadow(val color: Int, val blur: Float, val dx: Float, val dy: Float)

    private fun drawText(c: Canvas, e: El) {
        val paint = textPaint(e); val L = layoutText(e, paint); val w = e.w; val h = L.h
        paint.textAlign = when (e.al) { "left" -> Paint.Align.LEFT; "right" -> Paint.Align.RIGHT; else -> Paint.Align.CENTER }
        val tx = when (e.al) { "left" -> -w / 2 + L.pad; "right" -> w / 2 - L.pad; else -> 0f }
        val fm = paint.fontMetrics; val mid = -(fm.ascent + fm.descent) / 2
        val bgc = e.bg?.let { parseColor(it) }
        if (bgc != null && e.bgm == "block") c.drawPath(path("rect", w, h, e.fs * .3f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgc })
        val color = parseColor(e.color); val sc = parseColor(e.sc)
        val shadow = when (e.sh) {
            "soft" -> Shadow(withAlpha(0, .35f), e.fs * .25f, 0f, e.fs * .06f)
            "hard" -> max(2f, e.fs * .07f).let { Shadow(sc, 0f, it, it) }
            "glow" -> Shadow(color, e.fs * .45f, 0f, 0f)
            else -> null
        }
        L.lines.forEachIndexed { i, ln ->
            val y = -h / 2 + L.pad + L.lh * (i + .5f)
            if (bgc != null && e.bgm == "line" && ln.isNotBlank()) {
                val lw = paint.measureText(ln) + e.fs * .5f
                val bx = when (e.al) { "left" -> tx - e.fs * .25f; "right" -> tx - lw + e.fs * .25f; else -> -lw / 2 }
                val pth = Path(); rr(pth, bx, y - L.lh / 2, lw, L.lh + 1, e.fs * .22f)
                c.drawPath(pth, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = bgc })
            }
            val base = y + mid
            val fill = Paint(paint).apply { style = Paint.Style.FILL; this.color = color }
            if (e.sw > 0) {
                val stroke = Paint(paint).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeWidth = e.sw * 2; this.color = sc }
                strokeText(c, ln, tx, base, stroke, shadow)
                if (!e.hollow) fillText(c, ln, tx, base, fill, if (e.sh == "glow") shadow else null)
            } else if (!e.hollow) fillText(c, ln, tx, base, fill, shadow)
            if (e.sh == "glow" && !e.hollow) fillText(c, ln, tx, base, fill, Shadow(color, e.fs * .15f, 0f, 0f))
        }
    }

    private fun fillText(c: Canvas, s: String, x: Float, y: Float, p: Paint, sh: Shadow?) = shadowed(c, sh, p) { pp, dx, dy -> c.drawText(s, x + dx, y + dy, pp) }
    private fun strokeText(c: Canvas, s: String, x: Float, y: Float, p: Paint, sh: Shadow?) = shadowed(c, sh, p) { pp, dx, dy -> c.drawText(s, x + dx, y + dy, pp) }

    /** Draws with a canvas-style shadow. Blurred shadows use the shadow layer; hard ones draw an offset copy. */
    private fun shadowed(c: Canvas, s: Shadow?, p: Paint, draw: (Paint, Float, Float) -> Unit) {
        when {
            s == null -> draw(p, 0f, 0f)
            s.blur <= 0f -> {
                draw(Paint(p).apply { shader = null; color = s.color }, s.dx, s.dy)
                draw(p, 0f, 0f)
            }
            else -> {
                val q = Paint(p); q.setShadowLayer(blurRadius(s.blur), s.dx, s.dy, s.color); draw(q, 0f, 0f)
            }
        }
    }

    /* ---------------- Torn edges and transitions (same maths as the web app) ---------------- */
    /** Points along an edge of length [len], each with an inward offset in [0, a]. */
    fun edgePts(kind: String, len: Float, a: Float, seed: Int): List<FloatArray> {
        val r = rng(seed); val p = ArrayList<FloatArray>()
        when (kind) {
            "zigzag" -> { val s = max(4f, a * .7f); var t = 0f; var i = 0; while (t < len) { p += floatArrayOf(t, if (i % 2 == 1) a else 0f); t += s; i++ } }
            "wave" -> { val per = max(16f, a * 4); var t = 0f; while (t < len) { p += floatArrayOf(t, a / 2 * (1 + sin(2 * PI.toFloat() * t / per))); t += 4f } }
            "scallop" -> { val per = max(12f, a * 2.2f); var t = 0f; while (t < len) { val u = t % per / per; p += floatArrayOf(t, a * (1 - sin(PI.toFloat() * u))); t += per / 10 } }
            "perf" -> { val per = len / max(1, (len / max(8f, a * 3.2f)).roundToInt()); var t = 0f; while (t < len) { val v = (t % per / per - .5f) / .31f; p += floatArrayOf(t, if (abs(v) < 1) a * sqrt(1 - v * v) else 0f); t += per / 20 } }
            "deckle" -> { var off = a / 2; var t = 0f; while (t < len) { off = (off + (r() - .5f) * a * .5f).coerceIn(a * .2f, a * .8f); p += floatArrayOf(t, off); t += 3 + r() * 5 } }
            "brush" -> { var off = a * .25f; var t = 0f; while (t < len) { off = (off + (r() - .5f) * a * .4f).coerceIn(0f, a * .5f); p += floatArrayOf(t, if (r() < .06f) a else off); t += 3 + r() * 6 } }
            else -> { var off = a / 2; var t = 0f; while (t < len) { off = (off + (r() - .5f) * a * .9f).coerceIn(0f, a); if (r() < .12f) off = (off + (if (r() < .5f) -1 else 1) * a * .8f).coerceIn(0f, a); p += floatArrayOf(t, off); t += 6 + r() * 14 } }
        }
        p += floatArrayOf(len, if (p.isEmpty()) 0f else p.last()[1])
        return p
    }

    /** A vertical strip w × h with both long sides cut. */
    fun stripPath(kind: String, w: Float, h: Float, a: Float, seed: Int): Path {
        val pth = Path(); var first = true
        for (q in edgePts(kind, h, a, seed)) { val x = w / 2 - q[1]; val y = -h / 2 + q[0]; if (first) pth.moveTo(x, y) else pth.lineTo(x, y); first = false }
        val l = edgePts(kind, h, a, seed + 1)
        for (i in l.indices.reversed()) pth.lineTo(-w / 2 + l[i][1], -h / 2 + l[i][0])
        pth.close(); return pth
    }

    /** A w × h rectangle whose sides listed in [sides] (t, r, b, l) are cut. */
    fun edgeRect(kind: String, w: Float, h: Float, a: Float, seed: Int, sides: String): Path {
        val x = -w / 2; val y = -h / 2; val p = Path(); p.moveTo(x, y)
        if ('t' in sides) for (q in edgePts(kind, w, a, seed)) p.lineTo(x + q[0], y + q[1]) else p.lineTo(x + w, y)
        if ('r' in sides) for (q in edgePts(kind, h, a, seed + 1)) p.lineTo(x + w - q[1], y + q[0]) else p.lineTo(x + w, y + h)
        if ('b' in sides) for (q in edgePts(kind, w, a, seed + 2)) p.lineTo(x + w - q[0], y + h - q[1]) else p.lineTo(x, y + h)
        if ('l' in sides) for (q in edgePts(kind, h, a, seed + 3)) p.lineTo(x + q[1], y + h - q[0]) else p.lineTo(x, y)
        p.close(); return p
    }

    fun drawTrans(c: Canvas, e: El) {
        val k = e.shape; val a = e.amp; val s = if (e.seed == 0) 1 else e.seed
        c.save(); if (e.flip) c.scale(-1f, 1f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (e.shadow) p.setShadowLayer(blurRadius(22f), 0f, 6f, withAlpha(0, .3f))
        if (k == "ripped") {
            p.color = parseColor(e.fill2 ?: "#d9c3a5"); c.drawPath(stripPath("torn", e.w, e.h, a, s), p)
            c.drawPath(stripPath("torn", e.w * .6f, e.h, a * .55f, s + 7), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = parseColor(e.fill ?: "#ffffff") })
        } else {
            p.color = parseColor(e.fill ?: "#ffffff"); c.drawPath(stripPath(k, e.w, e.h, a, s), p)
        }
        c.restore()
    }

    /* ---------------- Photos ---------------- */

    private fun drawImg(c: Canvas, e: El, ph: Ph, images: Images) {
        if (e.cut != null) return drawCut(c, e, images)
        var w = e.w; var h = e.h; val fr = e.framed; val fb = e.frameBox()
        val anti = Paint(Paint.ANTI_ALIAS_FLAG)
        val ed = e.edge != "none" && !fr && e.mask == "rect"
        val es = if (e.seed <= 1) 5 else e.seed
        if (fr) {
            drawFrameBack(c, e); w = fb.w; h = fb.h
        } else if (ed && e.edge == "torn") {
            // white paper fibres show past the torn photo
            val m = max(w, h)
            c.drawPath(edgeRect("torn", w, h, e.ea * .5f, es + 11, e.es), Paint(anti).apply { color = parseColor("#f7f4ee"); if (e.shadow) setShadowLayer(blurRadius(m * .04f), 0f, m * .02f, withAlpha(0, .35f)) })
        } else if (e.shadow) {
            val m = max(w, h)
            c.drawPath(if (ed) edgeRect(e.edge, w, h, e.ea, es, e.es) else path(e.mask, w, h, e.rad, 5), Paint(anti).apply { color = if (e.src == null) parseColor("#d4d5d1") else 0xff000000.toInt(); setShadowLayer(blurRadius(m * .04f), 0f, m * .02f, withAlpha(0, .35f)) })
        }
        c.save(); c.translate(fb.x, fb.y)
        val pth = when {
            ed -> edgeRect(e.edge, w, h, e.ea, es, e.es)
            e.frame == "ink" -> edgeRect("deckle", w, h, e.frameM * .3f, es + 3, "tblr")
            else -> path(if (fr) "rect" else e.mask, w, h, if (!fr) e.rad else if (e.frame == "mount") e.frameM * .34f else 0f, 5)
        }
        c.save(); c.clipPath(pth)
        val src = e.src?.let { images.get(it) }
        if (src != null) {
            val sw = src.width.toFloat(); val sh = src.height.toFloat()
            val s = max(w / sw, h / sh) * (if (e.cz > 0) e.cz else 1f); val dw = sw * s; val dh = sh * s
            val dx = -dw / 2 - e.cx * (dw - w) / 2; val dy = -dh / 2 - e.cy * (dh - h) / 2
            val f = filterOf(e)
            c.save(); if (e.flip) c.scale(-1f, 1f)
            c.drawBitmap(src, null, RectF(dx, dy, dx + dw, dy + dh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { colorFilter = colorFilter(f) })
            c.restore()
            val gr = f["gr"] ?: 0f; val vi = f["vi"] ?: 0f
            if (gr > 0) c.drawRect(-w / 2, -h / 2, w / 2, h / 2, Paint().apply { shader = grainShader(); blendMode = BlendMode.OVERLAY; alpha = (gr / 100 * .7f * 255).roundToInt().coerceIn(0, 255) })
            if (vi > 0) {
                val r1 = hypot(w, h) / 2; val r0 = min(w, h) * .3f
                val g = RadialGradient(0f, 0f, r1, intArrayOf(0, 0, withAlpha(0, vi / 100 * .8f)), floatArrayOf(0f, (r0 / r1).coerceIn(0f, .99f), 1f), Shader.TileMode.CLAMP)
                c.drawRect(-w / 2, -h / 2, w / 2, h / 2, Paint().apply { shader = g })
            }
        } else if (ph == Ph.SAMPLE) {
            if (!drawSample(c, e, w, h, 1f)) c.drawColor(parseColor("#b9bbb6"))
        } else if (ph != Ph.NONE) {
            c.drawRect(-w / 2, -h / 2, w / 2, h / 2, Paint().apply { color = if (ph == Ph.PLACEHOLDER) Look.paper.bg3.toArgb() else parseColor("#ecd6d5") })
            val had = e.demo != null && drawSample(c, e, w, h, .5f)
            if (ph == Ph.PLACEHOLDER) {
                val s = min(w, h) * .12f
                if (had) c.drawCircle(0f, 0f, s, Paint(anti).apply { color = withAlpha(Look.paper.bg.toArgb(), .92f) })
                val p = Paint(anti).apply { color = Look.paper.acc.toArgb(); style = Paint.Style.STROKE; strokeWidth = max(3f, s * .07f); strokeCap = Paint.Cap.ROUND }
                c.drawLine(-s / 2, 0f, s / 2, 0f, p); c.drawLine(0f, -s / 2, 0f, s / 2, p)
            }
        } else if (fr) c.drawRect(-w / 2, -h / 2, w / 2, h / 2, Paint().apply { color = parseColor("#ece3e0") })
        c.restore()
        if (e.bw > 0 && !fr) c.drawPath(pth, Paint(anti).apply { style = Paint.Style.STROKE; strokeWidth = e.bw; color = parseColor(e.bc) })
        c.restore()
        if (fr) drawFrameFront(c, e)
    }

    private fun drawSample(c: Canvas, e: El, w: Float, h: Float, a: Float): Boolean {
        val n = Samples.nameFor(e); val b = Samples.small(n) ?: return false; val (fx, fy) = Samples.focus(n)
        val s = max(w / b.width, h / b.height); val dw = b.width * s; val dh = b.height * s; val x = -w / 2 - (dw - w) * fx; val y = -h / 2 - (dh - h) * fy
        c.save(); if (e.flip) c.scale(-1f, 1f)
        c.drawBitmap(b, null, RectF(x, y, x + dw, y + dh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { alpha = (a * 255).roundToInt(); colorFilter = colorFilter(filterOf(e)) })
        c.restore(); return true
    }

    /* ---------------- Photo frames (same maths as the web app) ---------------- */
    private fun line(col: Int, width: Float, join: Paint.Join = Paint.Join.ROUND, cap: Paint.Cap = Paint.Cap.ROUND) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = col; strokeWidth = max(1f, width); strokeJoin = join; strokeCap = cap
    }

    private fun drawFrameBack(c: Canvas, e: El) {
        val w = e.w; val h = e.h; val m = e.frameM; val s = if (e.seed <= 1) 5 else e.seed; val k = e.frame
        if (k == "finder" || k == "double" || k == "sketch" || k == "hair") return
        val col = parseColor(e.fc ?: FRAME_COLOR[k])
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (k == "check") -1 else col
            if (e.shadow) setShadowLayer(blurRadius(w * .04f), 0f, w * .015f, withAlpha(0, .3f))
        }
        c.drawPath(when (k) {
            "ripmat" -> edgeRect("torn", w, h, m * .8f, s, "tblr")
            "print" -> edgeRect("deckle", w, h, m * .32f, s, "tblr")
            "stamp" -> edgeRect("perf", w, h, m * .42f, s, "tblr")
            "ink" -> edgeRect("brush", w, h, m * .7f, s, "tblr")
            else -> path("rect", w, h, if (k == "film") m * .3f else if (k == "mount") m * .85f else if (k == "notebook") m * .4f else w * .01f)
        }, p)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        when (k) {
            "mat" -> { val b = e.frameBox(); val o = m * .4f; c.drawRect(-b.w / 2 - o, -b.h / 2 - o, b.w / 2 + o, b.h / 2 + o, line(withAlpha(0, .28f), m * .07f, Paint.Join.MITER)) }
            // a gilded moulding: a light rim, then a darker channel next to the photo
            "gilt" -> for ((o, l, a) in listOf(Triple(.085f, .17f, withAlpha(0xfff0cd, .72f)), Triple(.37f, .4f, withAlpha(0x6e4a14, .42f))))
                c.drawRect(-w / 2 + m * o, -h / 2 + m * o, w / 2 - m * o, h / 2 - m * o, line(a, m * l, Paint.Join.MITER))
            "mount" -> {
                val b = e.frameBox(); val o = m * .07f; val ring = Path(); rr(ring, -b.w / 2 - o, -b.h / 2 - o, b.w + o * 2, b.h + o * 2, m * .34f)
                c.drawPath(ring, line(withAlpha(0x463214, .28f), m * .14f))
            }
            "contact" -> {
                fill.color = parseColor("#f0a24e"); fill.textSize = m * 1.1f; fill.typeface = Fonts.typeface("Figtree", 500, false)
                val fm = fill.fontMetrics; val y = h / 2 - m * 1.2f - (fm.ascent + fm.descent) / 2
                c.drawText("24A", -w / 2 + m, y, fill); if (w > m * 11) c.drawText("KAINCHI 400", -w / 2 + m * 4.2f, y, fill)
            }
            "film" -> {
                val wide = w >= h; val len = if (wide) w else h; val n = max(2, (len / (m * 1.7f)).toInt()); val st = len / n; val holes = Path()
                for (i in 0 until n) for (sd in intArrayOf(-1, 1)) {
                    val a = -len / 2 + st * (i + .5f); val b = sd * ((if (wide) h else w) / 2 - m * 1.05f)
                    if (wide) rr(holes, a - m * .4f, b - m * .5f, m * .8f, m, m * .2f) else rr(holes, b - m * .5f, a - m * .4f, m, m * .8f, m * .2f)
                }
                c.drawPath(holes, fill.apply { color = parseColor("#f6f1ea") })
            }
            "notebook" -> {
                val blue = line(withAlpha(0x6e96cd, .55f), m * .07f, cap = Paint.Cap.BUTT)
                var y = -h / 2 + m * 1.1f; while (y < h / 2 - m * .3f) { c.drawLine(-w / 2, y, w / 2, y, blue); y += m * 1.1f }
                c.drawLine(-w / 2 + m * 2.1f, -h / 2, -w / 2 + m * 2.1f, h / 2, line(withAlpha(0xe65050, .6f), m * .07f, cap = Paint.Cap.BUTT))
                val n = max(2, (h / (m * 4)).roundToInt()); fill.color = withAlpha(0x282430, .75f)
                for (i in 0 until n) c.drawCircle(-w / 2 + m * .95f, -h / 2 + h / n * (i + .5f), m * .35f, fill)
            }
            "check" -> {
                val nx = max(4, (w / (m * .75f)).roundToInt()); val ny = max(4, (h / (m * .75f)).roundToInt()); val cw = w / nx; val ch = h / ny; val cells = Path()
                for (i in 0 until nx) for (j in 0 until ny) if ((i + j) % 2 == 0 && (i < 3 || j < 3 || i >= nx - 3 || j >= ny - 3))
                    cells.addRect(-w / 2 + i * cw, -h / 2 + j * ch, -w / 2 + (i + 1) * cw, -h / 2 + (j + 1) * ch, Path.Direction.CW)
                c.drawPath(cells, fill.apply { color = col })
            }
        }
    }

    private fun drawFrameFront(c: Canvas, e: El) {
        val w = e.w; val h = e.h; val m = e.frameM; val b = e.frameBox(); val col = parseColor(e.fc ?: FRAME_COLOR[e.frame])
        val fill = Paint(Paint.ANTI_ALIAS_FLAG); val ends = intArrayOf(-1, 1)
        when (e.frame) {
            "hair" -> c.drawRect(-w / 2 + m * .75f, -h / 2 + m * .75f, w / 2 - m * .75f, h / 2 - m * .75f, line(withAlpha(col, .9f), m * .09f, Paint.Join.MITER))
            "double" -> for ((o, l) in listOf(.8f to .24f, 1.3f to .09f)) c.drawRect(-w / 2 + m * o, -h / 2 + m * o, w / 2 - m * o, h / 2 - m * o, line(col, m * l, Paint.Join.MITER))
            "finder" -> {
                val x = w / 2 - m; val y = h / 2 - m; val l = m * 2.4f; val p = Path()
                for (a in ends) for (d in ends) { p.moveTo(a * x, d * (y - l)); p.lineTo(a * x, d * y); p.lineTo(a * (x - l), d * y) }
                p.moveTo(-m * .8f, 0f); p.lineTo(m * .8f, 0f); p.moveTo(0f, -m * .8f); p.lineTo(0f, m * .8f)
                c.drawPath(p, line(col, m * .2f, Paint.Join.MITER, Paint.Cap.BUTT))
                c.drawCircle(-x + m * 1.1f, -y + m * 1.1f, m * .4f, fill.apply { color = parseColor("#ff3b30") })
            }
            "corners" -> {
                val x = b.w / 2 + m * .2f; val y = b.h / 2 + m * .2f; val l = m * 2.4f; val p = Path()
                for (a in ends) for (d in ends) { p.moveTo(a * x, d * y); p.lineTo(a * (x - l), d * y); p.lineTo(a * x, d * (y - l)); p.close() }
                c.drawPath(p, fill.apply { color = parseColor("#2b2724") })
            }
            "taped" -> for (a in ends) {
                c.save(); c.translate(a * (w / 2 - m * .9f), -h / 2 + m * .9f); c.rotate(a * 42f)
                c.drawPath(path("tape", m * 4.6f, m * 1.5f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(0xf0e0b0, .88f); setShadowLayer(blurRadius(m * .3f), 0f, 0f, withAlpha(0, .18f)) })
                c.restore()
            }
            "sketch" -> {
                val r = rng(if (e.seed <= 1) 5 else e.seed); val st = m * 1.6f; val pen = line(col, m * .16f)
                fun j() = (r() - .5f) * m * .3f
                for (t in 0 until 2) {
                    val x = w / 2 - m * (.35f + t * .3f); val y = h / 2 - m * (.35f + t * .3f); val p = Path(); p.moveTo(-x + j(), -y + j())
                    for (q in listOf(floatArrayOf(-x, -y, x, -y), floatArrayOf(x, -y, x, y), floatArrayOf(x, y, -x, y), floatArrayOf(-x, y, -x, -y))) {
                        val n = max(2, (hypot(q[2] - q[0], q[3] - q[1]) / st).roundToInt())
                        for (i in 1..n) p.lineTo(q[0] + (q[2] - q[0]) * i / n + j(), q[1] + (q[3] - q[1]) * i / n + j())
                    }
                    c.drawPath(p, pen)
                }
            }
        }
    }

    /* ---------------- People cut out of a photo ---------------- */
    private class Silhouette(val src: Bitmap, val bmp: Bitmap, val pad: Float, val scale: Float)
    private val outlines = object : android.util.LruCache<String, Silhouette>(16) {}

    /** The cutout's shape as an alpha mask, grown by [grow] source pixels on every side. Used for the sticker outline and the shadow. */
    @Synchronized private fun silhouette(id: String, src: Bitmap, grow: Float): Silhouette {
        val s = min(1f, 700f / max(src.width, src.height)); val r = grow * s; val key = "$id/${(r * 10).roundToInt()}"
        outlines.get(key)?.takeIf { it.src === src }?.let { return it }
        val w = src.width * s; val h = src.height * s; val pad = r + 1
        val b = Bitmap.createBitmap((w + pad * 2).toInt() + 1, (h + pad * 2).toInt() + 1, Bitmap.Config.ALPHA_8); val c = Canvas(b)
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        fun at(x: Float, y: Float) = c.drawBitmap(src, null, RectF(x, y, x + w, y + h), p)
        if (r > 0) for (i in 0 until 32) at(pad + cos(i * PI / 16).toFloat() * r, pad + sin(i * PI / 16).toFloat() * r)
        at(pad, pad)
        return Silhouette(src, b, pad, s).also { outlines.put(key, it) }
    }

    private fun drawCut(c: Canvas, e: El, images: Images) {
        val id = e.src ?: return; val src = images.get(id) ?: return; val w = e.w; val h = e.h; val k = e.w / src.width
        c.save(); if (e.flip) c.scale(-1f, 1f)
        fun shape(s: Silhouette, p: Paint, dy: Float = 0f) {
            val u = k / s.scale; val x = -w / 2 - s.pad * u; val y = -h / 2 - s.pad * u + dy
            c.drawBitmap(s.bmp, null, RectF(x, y, x + s.bmp.width * u, y + s.bmp.height * u), p)
        }
        if (e.shadow) shape(shadowOf(id, src, e.bw / k), Paint(Paint.FILTER_BITMAP_FLAG).apply { color = withAlpha(0, .4f) }, max(w, h) * .015f)
        if (e.bw > 0) shape(silhouette(id, src, e.bw / k), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { color = parseColor(e.bc) })
        c.drawBitmap(src, null, RectF(-w / 2, -h / 2, w / 2, h / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { colorFilter = colorFilter(filterOf(e)) })
        c.restore()
    }

    /** A soft copy of the silhouette. Blurred ahead of time, because blur masks don't apply to scaled bitmaps on every canvas. */
    @Synchronized private fun shadowOf(id: String, src: Bitmap, grow: Float): Silhouette {
        val key = "$id/shadow/${grow.roundToInt()}"
        outlines.get(key)?.takeIf { it.src === src }?.let { return it }
        val s = silhouette(id, src, grow); val off = IntArray(2)
        val blur = Paint().apply { maskFilter = android.graphics.BlurMaskFilter(max(1f, max(s.bmp.width, s.bmp.height) * .035f), android.graphics.BlurMaskFilter.Blur.NORMAL) }
        val b = s.bmp.extractAlpha(blur, off)
        return Silhouette(src, b, s.pad - off[0], s.scale).also { outlines.put(key, it) }
    }

    /* ---------------- Elements ---------------- */
    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT; textAlign = Paint.Align.CENTER }

    fun drawEl(c: Canvas, e: El, ph: Ph, images: Images) {
        if (e.t == "text") e.h = layoutText(e).h
        c.save()
        c.translate(e.x + e.w / 2, e.y + e.h / 2); c.rotate(e.r)
        val op = e.op.coerceIn(0f, 1f)
        if (op < 1f) {
            val m = max(e.w, e.h) * 1.5f + 200
            c.saveLayerAlpha(-m, -m, m, m, (op * 255).roundToInt())
        }
        when (e.t) {
            "img" -> drawImg(c, e, ph, images)
            "text" -> drawText(c, e)
            "trans" -> drawTrans(c, e)
            // the whole thing, hidden past the sides where it was cut
            "part" -> e.part?.let { q ->
                if (e.flip) c.scale(-1f, 1f)
                c.clipRect(if (q.l) -e.w / 2 else -1e5f, -1e5f, if (q.r) e.w / 2 else 1e5f, 1e5f); c.scale(e.w / q.w, e.h / q.h); c.translate(-q.w / 2, -q.h / 2)
                drawEl(c, q.el, ph, images)
            }
            "sticker" -> {
                if (e.flip) c.scale(-1f, 1f)
                val p = Paint(emojiPaint).apply { textSize = max(1f, e.h * .86f) }
                if (e.shadow) p.setShadowLayer(blurRadius(e.h * .08f), 0f, e.h * .03f, withAlpha(0, .3f))
                val fm = p.fontMetrics
                c.drawText(e.emoji, 0f, e.h * .04f - (fm.ascent + fm.descent) / 2, p)
            }
            "shape" -> {
                if (e.flip) c.scale(-1f, 1f)
                val pth = path(e.shape, e.w, e.h, e.rad, e.seed)
                e.fill?.let { f ->
                    val p = fillPaint(f, e.fill2, e.w, e.h)
                    if (e.shadow) { val m = max(e.w, e.h); p.setShadowLayer(blurRadius(m * .05f), 0f, m * .02f, withAlpha(0, .3f)) }
                    c.drawPath(pth, p)
                }
                if (e.sw > 0) c.drawPath(pth, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = e.sw; color = parseColor(e.sc); strokeJoin = Paint.Join.ROUND })
            }
        }
        if (op < 1f) c.restore()
        c.restore()
    }

    fun drawScene(c: Canvas, p: Project, images: Images, ph: Ph = Ph.PLACEHOLDER) {
        drawBg(c, p, p.TW, p.H, images)
        for (e in p.els) drawEl(c, e, ph, images)
    }

    /** Renders [p] at [scale] (relative to full size), cropped to [maxWidthSlides] slides, into a new bitmap. */
    fun renderBitmap(p: Project, images: Images, scale: Float, fromX: Float = 0f, width: Float = p.TW, ph: Ph = Ph.NONE): Bitmap {
        val bw = max(1, (width * scale).roundToInt()); val bh = max(1, (p.H * scale).roundToInt())
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.scale(scale, scale); c.translate(-fromX, 0f)
        drawScene(c, p, images, ph)
        return bmp
    }
}
