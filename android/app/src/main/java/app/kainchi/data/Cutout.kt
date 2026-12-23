package app.kainchi.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** People cut out of a photo: a trimmed picture with a see-through background, and where it was in the photo, in pixels. */
class CutPeople(val bitmap: Bitmap, val x: Int, val y: Int, val photoW: Int, val photoH: Int)

/** Gives, for a 256 × 256 picture in ARGB, how likely each pixel is to be a person. */
fun interface PersonModel { fun run(px: IntArray): FloatArray }

/** The segmentation model that ships inside the app. It runs on the phone, and photos never leave it. */
class LiteRtPersonModel(ctx: Context) : PersonModel {
    private val interpreter = ctx.assets.openFd("person.tflite").use { fd ->
        val map = FileInputStream(fd.fileDescriptor).channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        Interpreter(map, Interpreter.Options().setNumThreads(4))
    }
    private val classes = interpreter.getOutputTensor(0).shape()[3]

    override fun run(px: IntArray): FloatArray {
        val n = Cutout.N
        val inp = ByteBuffer.allocateDirect(n * n * 3 * 4).order(ByteOrder.nativeOrder())
        for (p in px) { inp.putFloat((p shr 16 and 255) / 255f); inp.putFloat((p shr 8 and 255) / 255f); inp.putFloat((p and 255) / 255f) }
        inp.rewind()
        val out = ByteBuffer.allocateDirect(n * n * classes * 4).order(ByteOrder.nativeOrder())
        interpreter.run(inp, out)
        out.rewind()
        val f = out.asFloatBuffer()
        return FloatArray(n * n) { i -> // raw scores per class, where class 0 is the background
            val bg = f.get(i * classes); var s = 0f
            for (c in 1 until classes) s += exp(f.get(i * classes + c) - bg)
            s / (1 + s)
        }
    }
}

/** Cuts people out of a photo. Keep the maths in sync with cutout.js in the web app. */
object Cutout {
    const val N = 256
    /** Loaded on first use. Tests swap in their own. */
    internal var model: PersonModel? = null

    @Synchronized fun cut(ctx: Context, img: Bitmap): CutPeople? {
        val m = model ?: LiteRtPersonModel(ctx.applicationContext).also { model = it }
        return cut(m, img)
    }

    fun cut(model: PersonModel, img: Bitmap): CutPeople? {
        val iw = img.width; val ih = img.height
        val b = box(personMask(model, img, 0, 0, iw, ih)) ?: return null
        // look again, closer
        val px = (b[2] - b[0]) * .12f + 4; val py = (b[3] - b[1]) * .12f + 4
        val x = (max(0f, b[0] - px) / N * iw).toInt(); val y = (max(0f, b[1] - py) / N * ih).toInt()
        val w = (min(N.toFloat(), b[2] + px) / N * iw).toInt() - x; val h = (min(N.toFloat(), b[3] + py) / N * ih).toInt() - y
        if (w < 8 || h < 8) return null
        val mask = personMask(model, img, x, y, w, h)
        val p = IntArray(w * h); img.getPixels(p, 0, w, x, y, w, h)
        val lum = FloatArray(p.size) { i -> val c = p[i]; (.299f * (c shr 16 and 255) + .587f * (c shr 8 and 255) + .114f * (c and 255)) / 255 }
        val al = refine(mask, lum, w, h)
        var x0 = w; var y0 = h; var x1 = 0; var y1 = 0
        for (i in p.indices) {
            val a = ((p[i] ushr 24) * al[i]).roundToInt(); p[i] = (p[i] and 0xffffff) or (a shl 24)
            if (a > 8) { val cx = i % w; val cy = i / w; if (cx < x0) x0 = cx; if (cx >= x1) x1 = cx + 1; if (cy < y0) y0 = cy; if (cy >= y1) y1 = cy + 1 }
        }
        if (x1 - x0 < 8 || y1 - y0 < 8) return null
        return CutPeople(Bitmap.createBitmap(p, y0 * w + x0, w, x1 - x0, y1 - y0, Bitmap.Config.ARGB_8888), x + x0, y + y0, iw, ih)
    }

    private fun personMask(model: PersonModel, img: Bitmap, x: Int, y: Int, w: Int, h: Int): FloatArray {
        // halve first, so shrinking a big photo to 256 px keeps its detail smooth
        var part = Bitmap.createBitmap(img, x, y, w, h)
        while (part.width > N * 2 && part.height > N * 2) part = Bitmap.createScaledBitmap(part, part.width / 2, part.height / 2, true)
        val s = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888)
        Canvas(s).drawBitmap(part, null, Rect(0, 0, N, N), Paint(Paint.FILTER_BITMAP_FLAG))
        val px = IntArray(N * N); s.getPixels(px, 0, N, 0, 0, N, N)
        return keepPeople(model.run(px))
    }

    /** Drops specks far smaller than the biggest shape, which are nearly always mistakes. */
    private fun keepPeople(m: FloatArray): FloatArray {
        val lab = IntArray(m.size); val size = arrayListOf(0); val st = IntArray(m.size); var top: Int
        for (s in m.indices) {
            if (lab[s] != 0 || m[s] <= .3f) continue
            val id = size.size; size += 0; st[0] = s; top = 1; lab[s] = id
            fun visit(q: Int) { if (lab[q] == 0 && m[q] > .3f) { lab[q] = id; st[top++] = q } }
            while (top > 0) {
                val p = st[--top]; val x = p % N; size[id]++
                if (x > 0) visit(p - 1); if (x < N - 1) visit(p + 1); if (p >= N) visit(p - N); if (p < m.size - N) visit(p + N)
            }
        }
        val min = size.max() * .05f; val near = BooleanArray(m.size)
        for (p in m.indices) if (lab[p] != 0 && size[lab[p]] >= min) {
            val x = p % N; val y = p / N
            for (b in max(0, y - 2)..min(N - 1, y + 2)) for (a in max(0, x - 2)..min(N - 1, x + 2)) near[b * N + a] = true
        }
        return FloatArray(m.size) { if (near[it]) m[it] else 0f }
    }

    private fun box(m: FloatArray): IntArray? {
        var x0 = N; var y0 = N; var x1 = 0; var y1 = 0; var n = 0
        for (i in m.indices) if (m[i] > .5f) { val x = i % N; val y = i / N; n++; if (x < x0) x0 = x; if (x >= x1) x1 = x + 1; if (y < y0) y0 = y; if (y >= y1) y1 = y + 1 }
        return if (n < N * N * .003f) null else intArrayOf(x0, y0, x1, y1)
    }

    /** Bilinear resize of a grid of numbers. */
    private fun resize(a: FloatArray, w: Int, h: Int, tw: Int, th: Int): FloatArray {
        val o = FloatArray(tw * th)
        for (y in 0 until th) {
            val fy = ((y + .5f) * h / th - .5f).coerceIn(0f, h - 1f); val y0 = fy.toInt(); val y1 = min(h - 1, y0 + 1); val ty = fy - y0
            for (x in 0 until tw) {
                val fx = ((x + .5f) * w / tw - .5f).coerceIn(0f, w - 1f); val x0 = fx.toInt(); val x1 = min(w - 1, x0 + 1); val tx = fx - x0
                o[y * tw + x] = (a[y0 * w + x0] * (1 - tx) + a[y0 * w + x1] * tx) * (1 - ty) + (a[y1 * w + x0] * (1 - tx) + a[y1 * w + x1] * tx) * ty
            }
        }
        return o
    }

    /** Mean over a (2r + 1) square, edges repeated. */
    private fun blur(a: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        val t = FloatArray(a.size); val o = FloatArray(a.size); val k = 2 * r + 1
        for (y in 0 until h) {
            var s = 0f; for (i in -r..r) s += a[y * w + i.coerceIn(0, w - 1)]
            for (x in 0 until w) { t[y * w + x] = s / k; s += a[y * w + min(x + r + 1, w - 1)] - a[y * w + max(x - r, 0)] }
        }
        for (x in 0 until w) {
            var s = 0f; for (i in -r..r) s += t[i.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) { o[y * w + x] = s / k; s += t[min(y + r + 1, h - 1) * w + x] - t[max(y - r, 0) * w + x] }
        }
        return o
    }

    /** Guided filter: pulls the soft 256 px mask onto the real edges in the photo. */
    private fun refine(m: FloatArray, g: FloatArray, w: Int, h: Int): FloatArray {
        val k = min(1f, 512f / max(w, h)); val lw = max(1, (w * k).roundToInt()); val lh = max(1, (h * k).roundToInt()); val r = 4
        val i = resize(g, w, h, lw, lh); val p = resize(m, N, N, lw, lh)
        val mi = blur(i, lw, lh, r); val mp = blur(p, lw, lh, r)
        val ip = blur(FloatArray(i.size) { i[it] * p[it] }, lw, lh, r); val ii = blur(FloatArray(i.size) { i[it] * i[it] }, lw, lh, r)
        val a = FloatArray(i.size) { (ip[it] - mi[it] * mp[it]) / (ii[it] - mi[it] * mi[it] + 1e-3f) }
        val b = FloatArray(i.size) { mp[it] - a[it] * mi[it] }
        val fa = resize(blur(a, lw, lh, r), lw, lh, w, h); val fb = resize(blur(b, lw, lh, r), lw, lh, w, h)
        return FloatArray(w * h) { val q = ((fa[it] * g[it] + fb[it] - .3f) / .5f).coerceIn(0f, 1f); q * q * (3 - 2 * q) }
    }
}
