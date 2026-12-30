package app.kainchi.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.kainchi.data.BucketResult
import app.kainchi.data.decodeFile
import app.kainchi.editor.Editor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun photos(n: Int) = if (n == 1) "1 photo" else "$n photos"

@Composable
internal fun FileThumb(f: File, modifier: Modifier = Modifier, shape: Shape = ThumbShape) {
    val bmp by produceState<Bitmap?>(null, f) { value = withContext(Dispatchers.IO) { decodeFile(f, 300) } }
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

/** On the home screen while photos are waiting. */
@Composable
fun BucketPill(bucket: List<File>, onOpen: () -> Unit) {
    val cs = MaterialTheme.colorScheme; val src = remember { MutableInteractionSource() }
    Row(Modifier.padding(top = 12.dp).pressScale(src).height(52.dp).clip(Pill).background(cs.surfaceContainer).clickable(src, null, role = Role.Button, onClick = onOpen).padding(start = 10.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy((-12).dp)) {
            bucket.take(3).forEach { f -> FileThumb(f, Modifier.background(cs.surfaceContainer, CircleShape).padding(2.dp).size(34.dp), CircleShape) }
        }
        Spacer(Modifier.width(12.dp)); Text("${photos(bucket.size)} waiting in your bucket", style = MaterialTheme.typography.labelLarge)
    }
}

/** The bucket. Tap photos to pick some of them; with none picked, the post gets them all. */
@Composable
fun BucketSheet(bucket: List<File>, onDismiss: () -> Unit, onPost: (List<File>) -> Unit, onRemove: (List<File>) -> Unit) {
    var marked by remember { mutableStateOf(emptySet<File>()) }
    var ask by remember { mutableStateOf(false) }
    val picked = bucket.filter { it in marked }; val cs = MaterialTheme.colorScheme
    BottomSheet(onDismiss) { close ->
        Row(Modifier.fillMaxWidth()) {
            Text("Photo bucket", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).alignByBaseline())
            if (bucket.isNotEmpty()) Text(if (picked.isEmpty()) photos(bucket.size) else "${picked.size} of ${bucket.size} picked", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.alignByBaseline())
        }
        if (bucket.isEmpty()) {
            Text("Collect photos as you browse. In Google Photos, tap Share and pick Kainchi. The photos wait here until you make a post.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
            Button({ close {} }, Modifier.align(Alignment.End), big = true) { Text("Got it") }
        } else {
            LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(max = (LocalConfiguration.current.screenHeightDp * .46f).dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(bucket, key = { it.name }) { f ->
                    val on = f in marked; val src = remember { MutableInteractionSource() }
                    val k by animateFloatAsState(if (on) 1f else 0f, lively(), label = "mark")
                    Box(Modifier.animateItem().pressScale(src).aspectRatio(1f).clip(ThumbShape).toggleable(on, src, null) { marked = if (it) marked + f else marked - f }
                        .semantics { contentDescription = "Bucket photo ${bucket.indexOf(f) + 1}" }) {
                        FileThumb(f, Modifier.fillMaxSize())
                        if (k > .02f) Box(Modifier.fillMaxSize().border((4 * k.coerceAtMost(1f)).dp, cs.primary, ThumbShape))
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).graphicsLayer { scaleX = k; scaleY = k }.background(cs.primary, CircleShape), contentAlignment = Alignment.Center) { Icon(Ic.check, null, Modifier.size(14.dp), tint = cs.onPrimary) }
                    }
                }
            }
            Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietButton({ ask = true }, big = true) { Text(if (picked.isEmpty()) "Empty bucket" else "Remove") }
                Button({ val go = picked.ifEmpty { bucket }; close { onPost(go) } }, Modifier.weight(1f), big = true) { Text(if (picked.isEmpty()) "Create post" else "Create post with ${picked.size}") }
            }
        }
    }
    if (ask) {
        val gone = picked.ifEmpty { bucket }
        AskSheet("Remove ${photos(gone.size)} from the bucket?", "The originals stay in your gallery.", "Remove", if (gone.size == 1) "Keep it" else "Keep them", { ask = false }) { onRemove(gone); marked = emptySet() }
    }
}

/** Bucket photos inside the editor. Tap one to move it into this project's tray. */
@Composable
fun BucketRow(ed: Editor) {
    val bucket by ed.host.bucket.collectAsState()
    if (bucket.isEmpty()) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { SectionLabel("${photos(bucket.size)} in your bucket") }
        QuietButton({ ed.host.useBucket(bucket) }) { Text("Add all") }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(bucket, key = { it.name }) { f ->
            Surface(onClick = { ed.host.useBucket(listOf(f)) }, shape = ThumbShape, modifier = Modifier.animateItem().semantics { contentDescription = "Add bucket photo ${bucket.indexOf(f) + 1} to this project" }) { FileThumb(f, Modifier.size(64.dp)) }
        }
    }
}

/** What someone sees over Google Photos after sharing: the photos landed, and they can carry on browsing. */
@Composable
fun SharedCard(total: Int, read: Int, result: BucketResult?, bucket: List<File>, onBrowse: () -> Unit, onOpen: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().padding(12.dp), shape = SheetShape, color = cs.surfaceContainer, contentColor = cs.onSurface) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    AnimatedContent(result == null, label = "done") { busy ->
                        if (busy) Busy(Modifier.size(28.dp))
                        else BrandMark(40.dp)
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
                items(bucket.asReversed(), key = { it.name }) { FileThumb(it, Modifier.animateItem().size(64.dp)) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietButton(onBrowse, Modifier.weight(1f), enabled = result != null, big = true) { Text("Keep browsing") }
                Button(onOpen, Modifier.weight(1f), enabled = result != null, big = true) { Text("Open Kainchi") }
            }
        }
    }
}
