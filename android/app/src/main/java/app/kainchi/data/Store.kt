package app.kainchi.data

import app.kainchi.render.Samples
import app.kainchi.render.Render
import app.kainchi.render.Ph
import app.kainchi.render.Images
import app.kainchi.model.frameEl
import app.kainchi.model.photo
import app.kainchi.model.pic
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import app.kainchi.model.Project
import app.kainchi.model.json
import app.kainchi.model.uid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ProjectMeta(val id: String, val name: String, val n: Int, val format: String, val updated: Long, val thumb: File?, val own: Boolean = false)

class Imported(val id: String, val w: Int, val h: Int)

/** Projects live in the app's private storage: one folder each, with project.json, thumb.jpg and the photos. */
class Store(private val ctx: Context) {
    private val root = File(ctx.filesDir, "projects").apply { mkdirs() }

    private val saving = Mutex()

    fun dir(id: String) = File(root, id)
    fun assetFile(p: Project, assetId: String): File? = p.assets[assetId]?.let { File(File(dir(p.id), "assets"), it) }

    suspend fun list(): List<ProjectMeta> = withContext(Dispatchers.IO) {
        (root.listFiles() ?: emptyArray()).mapNotNull { d ->
            val f = File(d, "project.json"); if (!f.exists()) return@mapNotNull null
            try {
                val p = json.decodeFromString(Project.serializer(), f.readText())
                ProjectMeta(p.id, p.name, p.n, p.format, p.updated, File(d, "thumb.jpg").takeIf { it.exists() }, p.own)
            } catch (e: Exception) { null }
        }.sortedByDescending { it.updated }
    }

    suspend fun load(id: String): Project? = withContext(Dispatchers.IO) {
        try { json.decodeFromString(Project.serializer(), File(dir(id), "project.json").readText()) } catch (e: Exception) { null }
    }

    /** [text] is the already-encoded project, taken on the main thread so it can't change mid-write. */
    suspend fun save(id: String, text: String, thumb: Bitmap?, keepAssets: Set<String>) = withContext(Dispatchers.IO) {
        // one at a time: two saves writing the same temporary file would mix
        saving.withLock {
            val d = dir(id).apply { mkdirs() }
            val tmp = File(d, "project.json.tmp"); tmp.writeText(text); tmp.renameTo(File(d, "project.json"))
            thumb?.let { b -> File(d, "thumb.jpg").outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 75, it) } }
            // a new file may belong to a photo that is still being added, so leave those for a later save
            val old = System.currentTimeMillis() - 10 * 60_000
            File(d, "assets").listFiles()?.forEach { if (it.name !in keepAssets && it.lastModified() < old) it.delete() }
        }
    }

    /** Draws a project that may not be open, with sample photos in its empty frames. */
    suspend fun draw(p: Project, size: Int): Bitmap = withContext(Dispatchers.Default) {
        val pics = p.usedAssets.mapNotNull { id -> assetFile(p, id)?.let { decode(it, ImageCache.PREVIEW) }?.let { id to it } }.toMap()
        Render.renderBitmap(p, Images { pics[it] }, minOf(size / p.H, 8000f / p.TW), ph = Ph.SAMPLE)
    }

    private fun copyAssets(from: Project, to: Project, ids: Set<String>) {
        val d = File(dir(to.id), "assets").apply { mkdirs() }
        for (id in ids) assetFile(from, id)?.takeIf { it.exists() }?.let { val f = File(d, it.name); if (it != f) it.copyTo(f, overwrite = true) }
    }

    /** Saves [p] as a template named [name]. A post is copied and stays as it was. [keep] holds the photos every new post should have. */
    suspend fun saveTemplate(p: Project, name: String, keep: Set<String>) {
        val q = if (p.own) p else json.decodeFromString(Project.serializer(), json.encodeToString(Project.serializer(), p)).apply { id = uid(); own = true; created = System.currentTimeMillis() }
        q.name = name; q.updated = System.currentTimeMillis(); q.tray.clear()
        q.els.forEach { it.keep = if (it.pic != null) it.photo in keep else null }
        val used = q.usedAssets; q.assets.keys.retainAll(used)
        withContext(Dispatchers.IO) { if (q !== p) copyAssets(p, q, used) }
        save(q.id, json.encodeToString(Project.serializer(), q), draw(q, 480), q.assets.values.toSet())
    }

    /** Puts template [t] into [p]: the design and the pictures that stay. Other photos become empty frames. */
    suspend fun fill(p: Project, t: Project) {
        val q = json.decodeFromString(Project.serializer(), json.encodeToString(Project.serializer(), t)); var i = 0
        // a part of a photo leaves an ordinary frame
        q.els = q.els.map { e -> if (e.t == "part" && e.pic != null && e.keep != true) frameEl(e.x, e.y, e.w, e.h) { id = e.id; r = e.r; src = e.photo } else e }.toMutableList()
        for (e in q.els) {
            if (e.t == "img" && e.src != null && e.keep != true) {
                app.kainchi.editor.restorePhoto(e); e.src = null; e.cz = 1f; e.cx = 0f; e.cy = 0f; e.loose = false; e.was = null
                if (e.demo == null) e.demo = Samples.NAMES[i++ % Samples.NAMES.size]
            }
            e.keep = null
        }
        val used = q.usedAssets
        withContext(Dispatchers.IO) { copyAssets(t, p, used) }
        p.assets += q.assets.filterKeys { it in used }
        p.format = q.format; p.n = q.n; p.bg = q.bg; p.els = q.els; p.tpl = q.tpl
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) { dir(id).deleteRecursively() }

    /** Copies a picked photo into the project as asset [id], shrunk to at most 2048 px on its long side. */
    suspend fun importImage(p: Project, uri: Uri, id: String = uid()): Imported? = withContext(Dispatchers.IO) {
        try {
            val (bmp, png) = decodeUri(ctx, uri)
            val name = id + if (png) ".png" else ".jpg"
            val d = File(dir(p.id), "assets").apply { mkdirs() }
            File(d, name).outputStream().use { bmp.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 90, it) }
            val w = bmp.width; val h = bmp.height
            ImageCache.putPreview(id, scaleDown(bmp, ImageCache.PREVIEW)); name to Imported(id, w, h)
        } catch (e: Exception) { null }
    }?.let { (name, photo) -> p.assets[id] = name; photo } // back on the caller's thread, where saving reads the list

    /** One of the sample trip photos, as a file. */
    suspend fun sample(name: String): File = withContext(Dispatchers.IO) { File(ctx.cacheDir, "sample-$name.jpg").also { f -> ctx.assets.open("trip/$name.jpg").use { from -> f.outputStream().use(from::copyTo) } } }

    /** Copies a photo from the bucket into the project as asset [id]. It is already the right size. */
    suspend fun importFile(p: Project, file: File, id: String): Imported? = withContext(Dispatchers.IO) {
        try {
            val bmp = decode(file, ImageCache.PREVIEW) ?: return@withContext null
            val name = "$id.${file.extension}"
            file.copyTo(File(File(dir(p.id), "assets").apply { mkdirs() }, name), overwrite = true)
            ImageCache.putPreview(id, bmp); name to Imported(id, bmp.width, bmp.height)
        } catch (e: Exception) { null }
    }?.let { (name, photo) -> p.assets[id] = name; photo } // back on the caller's thread, where saving reads the list

    /** Cuts the people out of photo [id] and saves them as the picture [into]. Null when nobody is found. */
    suspend fun cutPeople(p: Project, id: String, into: String): CutPeople? {
        val from = assetFile(p, id); val to = File(File(dir(p.id), "assets"), p.assets.getValue(into))
        return withContext(Dispatchers.Default) {
            val img = from?.let { decode(it, 2048) } ?: ImageCache.get(id) ?: throw java.io.IOException("photo is missing")
            val r = Cutout.cut(ctx, img) ?: return@withContext null
            to.parentFile?.mkdirs()
            to.outputStream().use { r.bitmap.compress(if (android.os.Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.PNG, 92, it) }
            ImageCache.putPreview(into, scaleDown(r.bitmap, ImageCache.PREVIEW))
            r
        }
    }

    fun decode(file: File, maxDim: Int): Bitmap? = decodeFile(file, maxDim)
}

fun decodeFile(file: File, maxDim: Int): Bitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, o)
    var s = 1; while (max(o.outWidth, o.outHeight) / (s * 2) >= maxDim) s *= 2
    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = s })?.let { scaleDown(it, maxDim) }
} catch (e: Exception) { null }

/** Reads a photo from another app, shrunk to at most 2048 px on its long side, and whether it may have see-through parts. */
internal fun decodeUri(ctx: Context, uri: Uri): Pair<Bitmap, Boolean> {
    val mime = ctx.contentResolver.getType(uri) ?: ""
    val bmp = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { dec, info, _ ->
        val s = min(1f, 2048f / max(info.size.width, info.size.height))
        dec.setTargetSize(max(1, (info.size.width * s).roundToInt()), max(1, (info.size.height * s).roundToInt()))
        dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    return bmp to Regex("png|webp|gif").containsMatchIn(mime)
}

fun scaleDown(b: Bitmap, maxDim: Int): Bitmap {
    val s = maxDim.toFloat() / max(b.width, b.height)
    if (s >= 1f) return b
    return Bitmap.createScaledBitmap(b, max(1, (b.width * s).roundToInt()), max(1, (b.height * s).roundToInt()), true)
}

/** Photos at editing size, shared by the editor canvas and thumbnails. */
object ImageCache {
    const val PREVIEW = 1400
    private val cache = object : LruCache<String, Bitmap>(160 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    fun get(id: String): Bitmap? = cache.get(id)
    fun putPreview(id: String, b: Bitmap) { cache.put(id, b) }
    fun clear() = cache.evictAll()
}
