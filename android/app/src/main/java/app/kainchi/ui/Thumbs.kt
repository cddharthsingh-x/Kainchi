package app.kainchi.ui

import android.graphics.Bitmap
import android.util.LruCache
import app.kainchi.model.Template
import app.kainchi.model.buildTemplate
import app.kainchi.model.newProject
import app.kainchi.render.Images
import app.kainchi.render.Ph
import app.kainchi.render.Render
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Designs drawn as the whole strip with sample photos. The most recent ones stay in memory. */
object Thumbs {
    const val SMALL = 220; const val LARGE = 680
    private val cache = object : LruCache<String, Bitmap>(80_000_000) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }
    private val lock = Mutex()
    private fun count(t: Template, n: Int, exact: Boolean) = if (exact) n else maxOf(2, n, t.n)
    private fun key(t: Template, format: String, n: Int, size: Int, exact: Boolean) = if (t.own != null) "${t.k}/${t.own.updated}/$size" else "${t.k}/$format/${count(t, n, exact)}/$size"

    fun cached(t: Template, format: String = "portrait", n: Int = 4, size: Int = LARGE, exact: Boolean = false): Bitmap? = cache.get(key(t, format, n, size, exact))

    suspend fun get(t: Template, format: String = "portrait", n: Int = 4, size: Int = LARGE, exact: Boolean = false): Bitmap = lock.withLock {
        cached(t, format, n, size, exact) ?: (t.draw?.invoke(size) ?: withContext(Dispatchers.Default) {
            val p = newProject(format).apply { this.n = count(t, n, exact) }
            buildTemplate(p, t)
            Render.renderBitmap(p, Images { null }, size / p.H, ph = Ph.SAMPLE)
        }).also { cache.put(key(t, format, n, size, exact), it) }
    }
}
