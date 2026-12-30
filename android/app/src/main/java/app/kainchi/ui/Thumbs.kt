package app.kainchi.ui

import android.graphics.Bitmap
import app.kainchi.model.Template
import app.kainchi.model.buildTemplate
import app.kainchi.model.newProject
import app.kainchi.render.Images
import app.kainchi.render.Ph
import app.kainchi.render.Render
import app.kainchi.render.Samples
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.min

/** Template previews with sample photos, drawn once per size and slide count. */
object Thumbs {
    private val cache = HashMap<String, Bitmap>()
    private val lock = Mutex()
    private fun key(t: Template, format: String, n: Int) = t.k + format + maxOf(2, n)

    fun cached(t: Template, format: String, n: Int): Bitmap? = synchronized(cache) { cache[key(t, format, n)] }

    suspend fun get(t: Template, format: String, n: Int): Bitmap = lock.withLock {
        cached(t, format, n) ?: withContext(Dispatchers.Default) {
            val p = newProject(format).apply { this.n = maxOf(2, n) }
            buildTemplate(p, t)
            // sample photos take turns, so neighbours never match
            var i = 0
            for (e in p.els) if (e.t == "img") e.src = if (e.w > e.h * 2.2f) "beach" else Samples.NAMES[i++ % Samples.NAMES.size]
            val s = 240f / p.H
            Render.renderBitmap(p, Images { Samples.small(it) }, s, 0f, min(p.TW, p.W * 2), Ph.SAMPLE)
        }.also { b -> synchronized(cache) { cache[key(t, format, n)] = b } }
    }
}
