package app.kainchi.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Panorama
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.kainchi.data.Exporter
import app.kainchi.data.Slide
import app.kainchi.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun Loading(label: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Busy(Modifier.size(32.dp)); Spacer(Modifier.height(12.dp)); Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Instagram-style preview: a swipeable post, or tap-through stories for the 9:16 size. */
@Composable
fun PreviewDialog(p: Project, exporter: Exporter, onClose: () -> Unit, onExport: () -> Unit) {
    var frames by remember { mutableStateOf<List<Bitmap>?>(null) }
    LaunchedEffect(Unit) { frames = exporter.previewFrames(p) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xF20F100F)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().statusBarsPadding().navigationBarsPadding().padding(16.dp).clickable(enabled = false) {},
                horizontalAlignment = Alignment.CenterHorizontally) {
                val f = frames
                if (f == null) Surface(shape = SheetShape) { Loading("Rendering…") }
                else if (p.format == "story") StoryMock(f) else PostMock(p, f)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // the backdrop is dark in both themes
                    val paper = Color(0xFFF1F2EF)
                    Button(onClose, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2F2C), contentColor = paper)) { Text("Back to editing") }
                    Button(onExport, colors = ButtonDefaults.buttonColors(containerColor = paper, contentColor = Color(0xFF181918))) { Text("Export") }
                }
            }
        }
    }
}

@Composable
private fun PostMock(p: Project, f: List<Bitmap>) {
    val pager = rememberPagerState { f.size }
    Surface(shape = RoundedCornerShape(4.dp), color = Color.White, contentColor = Color(0xFF111111)) {
        Column {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFDCDDD9)))
                Spacer(Modifier.width(10.dp)); Text("you", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f)); Text("${pager.currentPage + 1}/${f.size}", color = Color(0xFF666666), style = MaterialTheme.typography.labelMedium)
            }
            HorizontalPager(pager, Modifier.fillMaxWidth().aspectRatio(p.W / p.H)) { i ->
                Image(f[i].asImageBitmap(), "Slide ${i + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(Icons.Outlined.FavoriteBorder, Icons.Outlined.ChatBubbleOutline, Icons.Outlined.Send).forEach { Icon(it, null, Modifier.padding(end = 14.dp)) }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(f.size) { i -> Box(Modifier.size(6.dp).clip(CircleShape).background(if (i == pager.currentPage) Color(0xFF3A86FF) else Color(0xFFCCCCCC))) }
                }
                Spacer(Modifier.weight(1f)); Icon(Icons.Outlined.BookmarkBorder, null)
            }
            Text(buildString { append("you  "); append(p.name) }, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StoryMock(f: List<Bitmap>) {
    var i by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(RoundedCornerShape(4.dp)).background(Color.Black)) {
        Image(f[i].asImageBitmap(), "Story ${i + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(f.size) { k -> Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(if (k <= i) Color.White else Color.White.copy(alpha = .35f))) }
        }
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxSize().clickable { i = (i - 1).coerceAtLeast(0) })
            Box(Modifier.weight(1f).fillMaxSize().clickable { i = (i + 1).coerceAtMost(f.size - 1) })
        }
    }
}

/** Export: thumbnails, JPG or PNG, then share or save. */
@Composable
fun ExportSheet(p: Project, exporter: Exporter, toast: (String) -> Unit, onClose: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var png by remember { mutableStateOf(false) }
    var slides by remember { mutableStateOf<List<Slide>?>(null) }
    var thumbs by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(png) {
        slides = null
        val s = exporter.renderSlides(p, png)
        thumbs = withContext(Dispatchers.Default) { s.map { BitmapFactory.decodeByteArray(it.bytes, 0, it.bytes.size, BitmapFactory.Options().apply { inSampleSize = 4 }) } }
        slides = s
    }
    val many = p.n > 1
    fun run(block: suspend () -> Unit) { if (busy) return; busy = true; scope.launch { try { block() } catch (e: Exception) { toast("That did not work. Try again.") } finally { busy = false } } }

    ModalBottomSheet(onClose, sheetState = state, containerColor = MaterialTheme.colorScheme.surface, dragHandle = { SheetHandle() }) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Export ${p.n} ${if (many) "slides" else "image"}", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            val s = slides
            if (s == null) Loading("Rendering at full size…")
            else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(thumbs) { i, b -> Image(b.asImageBitmap(), "Slide ${i + 1}", Modifier.height(140.dp).aspectRatio(p.W / p.H).clip(RoundedCornerShape(4.dp)), contentScale = ContentScale.Crop) }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Choice(listOf(false to "JPG", true to "PNG"), png, { png = it }, Modifier.width(180.dp))
                Spacer(Modifier.width(12.dp))
                Text("${p.fmt.w} × ${p.fmt.h} px each, in posting order", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
            val ready = s != null && !busy
            Button({ run { exporter.share(s!!, p.name) } }, Modifier.fillMaxWidth().height(56.dp), enabled = ready) {
                Icon(Icons.Outlined.Share, null); Spacer(Modifier.width(10.dp)); Text("Share to Instagram or any app")
            }
            Spacer(Modifier.height(10.dp))
            ExportRow(Icons.Outlined.Download, "Save ${if (many) "all slides" else "image"}", "${p.n} ${if (many) "files" else "file"} in Pictures/Kainchi", ready) {
                run { for (x in s!!) exporter.saveToDevice(x); toast("Saved to Pictures/Kainchi") }
            }
            if (many) {
                ExportRow(Icons.Outlined.FolderZip, "Save as one .zip", "Easy to send, in Download/Kainchi", ready) {
                    run { exporter.saveToDevice(exporter.zip(p, s!!)); toast("Saved to Download/Kainchi") }
                }
                ExportRow(Icons.Outlined.Panorama, "Save the full panorama", "One wide image", ready) {
                    run { exporter.saveToDevice(exporter.renderStrip(p, png)); toast("Saved to Pictures/Kainchi") }
                }
            }
            Spacer(Modifier.height(6.dp))
            Note("Share opens Instagram with every slide already in order.")
        }
    }
}

@Composable
private fun ExportRow(icon: ImageVector, title: String, sub: String, enabled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(ControlShape).clickable(enabled, onClick = onClick).padding(vertical = 10.dp).alpha(if (enabled) 1f else .4f), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = cs.onSurface); Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleSmall); Text(sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
    }
}
