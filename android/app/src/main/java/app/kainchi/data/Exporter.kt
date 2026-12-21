package app.kainchi.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import androidx.core.content.FileProvider
import app.kainchi.model.Project
import app.kainchi.render.Images
import app.kainchi.render.Ph
import app.kainchi.render.Render
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.min
import kotlin.math.sqrt

class Slide(val bytes: ByteArray, val name: String)

/** Renders slides at full size and saves or shares them. */
class Exporter(private val ctx: Context, private val store: Store) {

    /** Full-size photos, loaded from disk as needed and dropped when memory runs short. */
    private fun fullImages(p: Project): Images {
        val cache = object : LruCache<String, Bitmap>(96 * 1024 * 1024) { override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount }
        return Images { id -> cache.get(id) ?: store.assetFile(p, id)?.let { store.decode(it, 4096) }?.also { cache.put(id, it) } }
    }

    fun slug(p: Project) = p.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "kainchi" }

    suspend fun renderSlides(p: Project, png: Boolean, quality: Int = 93): List<Slide> = withContext(Dispatchers.Default) {
        val imgs = fullImages(p); val ext = if (png) "png" else "jpg"
        (0 until p.n).map { i ->
            val b = Render.renderBitmap(p, imgs, 1f, i * p.W, p.W, Ph.NONE)
            val out = ByteArrayOutputStream()
            b.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, quality, out); b.recycle()
            Slide(out.toByteArray(), "${slug(p)}-${(i + 1).toString().padStart(2, '0')}.$ext")
        }
    }

    suspend fun renderStrip(p: Project, png: Boolean): Slide = withContext(Dispatchers.Default) {
        val s = minOf(1f, 16000f / p.TW, sqrt(16e6f / (p.TW * p.H)))
        val b = Render.renderBitmap(p, fullImages(p), s, 0f, p.TW, Ph.NONE)
        val out = ByteArrayOutputStream()
        b.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 92, out); b.recycle()
        Slide(out.toByteArray(), "${slug(p)}-panorama.${if (png) "png" else "jpg"}")
    }

    private fun mime(name: String) = when {
        name.endsWith(".png") -> "image/png"; name.endsWith(".zip") -> "application/zip"; else -> "image/jpeg"
    }

    /** Saves into Pictures/Kainchi (photos) or Download/Kainchi (zip), where the gallery and Files app find them. */
    suspend fun saveToDevice(s: Slide): Uri? = withContext(Dispatchers.IO) {
        val zip = s.name.endsWith(".zip")
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, s.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime(s.name))
            put(MediaStore.MediaColumns.RELATIVE_PATH, (if (zip) Environment.DIRECTORY_DOWNLOADS else Environment.DIRECTORY_PICTURES) + "/Kainchi")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val coll = if (zip) MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val r = ctx.contentResolver
        val uri = r.insert(coll, values) ?: return@withContext null
        r.openOutputStream(uri)?.use { it.write(s.bytes) }
        r.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        uri
    }

    fun zip(p: Project, slides: List<Slide>): Slide {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> for (s in slides) { z.putNextEntry(ZipEntry(s.name)); z.write(s.bytes); z.closeEntry() } }
        return Slide(out.toByteArray(), slug(p) + ".zip")
    }

    /** Opens the share sheet with every slide in posting order. Instagram takes them as one carousel. */
    suspend fun share(slides: List<Slide>, title: String) {
        val dir = File(ctx.cacheDir, "share").apply { deleteRecursively(); mkdirs() }
        val uris = withContext(Dispatchers.IO) {
            slides.map { s -> val f = File(dir, s.name); f.writeBytes(s.bytes); FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f) }
        }
        val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).apply { putExtra(Intent.EXTRA_STREAM, uris[0]) }
        else Intent(Intent.ACTION_SEND_MULTIPLE).apply { putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris)) }
        send.type = mime(slides[0].name)
        send.putExtra(Intent.EXTRA_TITLE, title)
        send.clipData = android.content.ClipData.newRawUri(title, uris[0]).apply { uris.drop(1).forEach { addItem(android.content.ClipData.Item(it)) } }
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, "Share slides").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Preview frames, smaller than full size so they load fast. */
    suspend fun previewFrames(p: Project): List<Bitmap> = withContext(Dispatchers.Default) {
        val imgs = fullImages(p); val s = min(1f, 900f / p.W)
        (0 until p.n).map { i -> Render.renderBitmap(p, imgs, s, i * p.W, p.W, Ph.NONE) }
    }
}
