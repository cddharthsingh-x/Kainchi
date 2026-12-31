package app.kainchi.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import app.kainchi.model.El
import app.kainchi.model.Project
import app.kainchi.model.frameEl
import app.kainchi.model.newProject

/** Trip photos that stand in for the person's own in template previews. Credits are in samples/CREDITS.md. */
object Samples {
    /** Same order as SAMPLES in app.js. */
    val NAMES = listOf("palace", "salt", "canal", "volcano", "sail", "latte", "dunes", "coast", "street")
    const val CREDIT = "Sample photos by Ed Webster, kevincure, Luxorcism, Kathryn Decker, krheesy, Tom Thai, Elliott Brown, Brian Teutsch, Emily Bergquist and Toomore Chiang, CC BY 2.0."
    private var assets: AssetManager? = null
    private val cache = HashMap<String, Bitmap?>()

    fun init(a: AssetManager) { assets = a }

    private fun load(name: String, sample: Int): Bitmap? = try {
        assets?.open("trip/$name.jpg")?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    } catch (e: java.io.IOException) { null }

    /** A small copy, kept for previews. */
    @Synchronized fun small(name: String): Bitmap? = cache.getOrPut(name) { load(name, 2) }

    /** Where the interesting part of each sample is, so crops keep it. */
    private val FOCUS = mapOf("beach" to (.6f to .5f), "palace" to (.5f to .4f), "sail" to (.62f to .5f), "latte" to (.5f to .45f), "volcano" to (.5f to .45f), "salt" to (.65f to .6f))
    fun focus(name: String) = FOCUS[name] ?: (.5f to .5f)

    /** The photo for a frame: long frames get the beach, the rest have one of their own. */
    fun nameFor(e: El) = if (e.w > e.h * 2.2f) "beach" else e.demo ?: NAMES[0]

    /** The welcome strip: one long picture made of photos that run across the cuts. Same numbers as heroStrip() in app.js. */
    fun strip(): Project = newProject("portrait").apply {
        n = 4; bg.c[0] = "#ffffff00" // the page shows between the photos
        fun put(name: String, x: Float, y: Float, w: Float, h: Float) { els += frameEl(x, y, w, h) { src = name } }
        put("beach", 0f, 0f, 2390f, 1350f)
        put("palace", 2420f, 0f, 1160f, 870f)
        put("volcano", 3610f, 0f, 710f, 870f)
        put("latte", 2420f, 900f, 700f, 450f)
        put("salt", 3150f, 900f, 1170f, 450f)
    }

    fun stripBitmap(height: Int): Bitmap {
        val p = strip(); val full = p.els.associate { it.src!! to load(it.src!!, 1) }
        return Render.renderBitmap(p, { full[it] }, height / p.H, 0f, p.TW, Ph.NONE)
    }
}
