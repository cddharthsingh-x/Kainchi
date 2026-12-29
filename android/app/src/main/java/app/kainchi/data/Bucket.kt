package app.kainchi.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** How sharing into the bucket went: photos added, ones that were there already, and ones that could not be read. */
class BucketResult(val added: Int, val already: Int, val failed: Int)

/**
 * Photos shared to Kainchi from other apps, waiting to be used in a post. They are copies, so they stay
 * readable after the other app is closed. File names are "time-hash.ext", so they sort in the order they came in.
 */
class Bucket private constructor(private val dir: File, private val ctx: Context) {
    private val lock = Mutex()
    private val state = MutableStateFlow<List<File>>(emptyList())
    val photos: StateFlow<List<File>> = state.asStateFlow()

    init { dir.mkdirs(); refresh() }

    private fun refresh() { state.value = (dir.listFiles() ?: emptyArray()).filter { it.extension != "tmp" }.sortedBy { it.name } }

    suspend fun add(uris: List<Uri>, onEach: (Int) -> Unit = {}): BucketResult = withContext(Dispatchers.IO) {
        var added = 0; var already = 0; var failed = 0
        uris.forEachIndexed { i, u ->
            try {
                val (bmp, png) = decodeUri(ctx, u)
                val tmp = File.createTempFile("share", ".tmp", dir)
                try {
                    val sha = MessageDigest.getInstance("SHA-256")
                    java.security.DigestOutputStream(tmp.outputStream().buffered(), sha).use { bmp.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 90, it) }
                    val hash = sha.digest().take(8).joinToString("") { "%02x".format(it) }
                    lock.withLock {
                        if (state.value.any { it.nameWithoutExtension.endsWith("-$hash") }) already++
                        else {
                            // never reuse a time, so photos shared together keep their order
                            val last = state.value.lastOrNull()?.name?.substringBefore('-')?.toLongOrNull() ?: 0
                            val at = maxOf(System.currentTimeMillis(), last + 1)
                            if (tmp.renameTo(File(dir, "$at-$hash.${if (png) "png" else "jpg"}"))) added++ else failed++
                            refresh()
                        }
                    }
                } finally { tmp.delete() }
            } catch (e: Exception) { android.util.Log.w("Kainchi", "could not read a shared photo", e); failed++ }
            onEach(i + 1)
        }
        BucketResult(added, already, failed)
    }

    suspend fun remove(files: Collection<File>) = withContext(Dispatchers.IO) { lock.withLock { files.forEach { it.delete() }; refresh() } }

    companion object {
        @Volatile private var one: Bucket? = null
        /** One bucket for the whole app, so photos shared while Kainchi is open show up right away. */
        fun get(ctx: Context): Bucket = one ?: synchronized(this) { one ?: open(ctx, File(ctx.filesDir, "bucket")).also { one = it } }
        internal fun open(ctx: Context, dir: File) = Bucket(dir, ctx.applicationContext)
    }
}
