package app.kainchi.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kainchi.data.BucketResult
import app.kainchi.data.decodeFile
import app.kainchi.editor.Editor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private fun photos(n: Int) = if (n == 1) "1 photo" else "$n photos"

@Composable
private fun FileThumb(f: File, size: Dp, modifier: Modifier = Modifier) {
    val bmp by produceState<Bitmap?>(null, f) { value = withContext(Dispatchers.IO) { decodeFile(f, 300) } }
    Box(modifier.size(size).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

/** The bucket on the home screen. Tap photos to pick some of them; with none picked, the post gets them all. */
@Composable
fun BucketCard(bucket: List<File>, onPost: (List<File>) -> Unit, onRemove: (List<File>) -> Unit) {
    var marked by remember { mutableStateOf(emptySet<File>()) }
    var ask by remember { mutableStateOf(false) }
    val picked = bucket.filter { it in marked }
    val cs = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp), shape = RoundedCornerShape(32.dp), color = cs.secondaryContainer) {
        Column(Modifier.padding(vertical = 18.dp)) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Your bucket", style = MaterialTheme.typography.titleLarge, color = cs.onSecondaryContainer, modifier = Modifier.weight(1f))
                Text(if (picked.isEmpty()) photos(bucket.size) else "${picked.size} of ${bucket.size} picked", style = MaterialTheme.typography.labelLarge, color = cs.onSecondaryContainer)
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(bucket, key = { it.name }) { f ->
                    val on = f in marked
                    val s by animateFloatAsState(if (on) .9f else 1f, label = "pick")
                    Box(Modifier.animateItem().graphicsLayer { scaleX = s; scaleY = s }.clip(RoundedCornerShape(18.dp))
                        .toggleable(on) { marked = if (it) marked + f else marked - f }
                        .semantics { contentDescription = "Bucket photo ${bucket.indexOf(f) + 1}" }) {
                        FileThumb(f, 92.dp)
                        if (on) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = cs.onPrimary)
                        }
                    }
                }
            }
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button({ onPost(picked.ifEmpty { bucket }) }, Modifier.height(48.dp)) { Text(if (picked.isEmpty()) "Create post" else "Create post with ${picked.size}") }
                TextButton({ ask = true }) { Text(if (picked.isEmpty()) "Empty bucket" else "Remove") }
            }
        }
    }
    if (ask) {
        val gone = picked.ifEmpty { bucket }
        AlertDialog({ ask = false }, title = { Text("Remove ${photos(gone.size)} from the bucket?") },
            text = { Text("The originals stay in your gallery.") },
            confirmButton = { Button({ onRemove(gone); marked = emptySet(); ask = false }) { Text("Remove") } },
            dismissButton = { TextButton({ ask = false }) { Text(if (gone.size == 1) "Keep it" else "Keep them") } })
    }
}

/** Says how the bucket works while it is empty. */
@Composable
fun BucketHint() {
    val cs = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerHigh) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PhotoLibrary, null, tint = cs.onPrimary) }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Collect photos as you browse", style = MaterialTheme.typography.titleMedium)
                Text("In Google Photos, tap Share and pick Kainchi. The photos wait here until you make a post.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
        }
    }
}

/** Bucket photos inside the editor. Tap one to move it into this project's tray. */
@Composable
fun BucketRow(ed: Editor) {
    val bucket by ed.host.bucket.collectAsState()
    if (bucket.isEmpty()) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { SectionLabel("From your bucket · ${bucket.size}") }
        TextButton({ ed.host.useBucket(bucket) }) { Text("Add all") }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(bucket, key = { it.name }) { f ->
            Surface(onClick = { ed.host.useBucket(listOf(f)) }, shape = RoundedCornerShape(18.dp), modifier = Modifier.animateItem().semantics { contentDescription = "Add bucket photo ${bucket.indexOf(f) + 1} to this project" }) { FileThumb(f, 64.dp) }
        }
    }
}

/** What someone sees over Google Photos after sharing: the photos landed, and they can carry on browsing. */
@Composable
fun SharedCard(total: Int, read: Int, result: BucketResult?, bucket: List<File>, onBrowse: () -> Unit, onOpen: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().padding(12.dp), shape = RoundedCornerShape(32.dp), color = cs.surfaceContainerHigh, contentColor = cs.onSurface, shadowElevation = 8.dp) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    AnimatedContent(result == null, label = "done") { busy ->
                        if (busy) LoadingIndicator(Modifier.size(48.dp))
                        else BrandMark(44.dp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(when {
                        result == null -> if (total > 1) "Adding ${minOf(read + 1, total)} of $total…" else "Adding photo…"
                        result.added > 0 -> "Added ${photos(result.added)}"
                        result.already > 0 -> "Already in your bucket"
                        else -> "Couldn't read ${if (total == 1) "that photo" else "those photos"}"
                    }, style = MaterialTheme.typography.titleLarge)
                    Text(when {
                        result != null && result.failed > 0 && result.added + result.already > 0 -> "${photos(result.failed)} could not be read"
                        bucket.isEmpty() -> "Your bucket is empty"
                        else -> "${photos(bucket.size)} in your bucket"
                    }, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
            }
            if (bucket.isNotEmpty()) LazyRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bucket.asReversed(), key = { it.name }) { FileThumb(it, 64.dp, Modifier.animateItem()) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onBrowse, Modifier.weight(1f).height(48.dp), enabled = result != null) { Text("Keep browsing") }
                Button(onOpen, Modifier.weight(1f).height(48.dp), enabled = result != null) { Text("Open Kainchi") }
            }
        }
    }
}
