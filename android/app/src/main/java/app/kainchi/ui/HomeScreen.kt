package app.kainchi.ui

import androidx.compose.ui.graphics.graphicsLayer

import android.graphics.BitmapFactory
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kainchi.data.ProjectMeta
import app.kainchi.model.FORMATS
import app.kainchi.model.Format
import app.kainchi.model.TCATS
import app.kainchi.model.TEMPLATES
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BrandMark(size: androidx.compose.ui.unit.Dp = 36.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * .28f)).background(Coral), contentAlignment = Alignment.Center) {
        Row(Modifier.rotate(-8f), horizontalArrangement = Arrangement.spacedBy(size * .05f), verticalAlignment = Alignment.CenterVertically) {
            listOf(Ink to 0f, Sun to .06f, Color.White to -.06f).forEach { (c, dy) ->
                Box(Modifier.padding(top = if (dy > 0) size * dy else 0.dp, bottom = if (dy < 0) size * -dy else 0.dp).size(size * .19f, size * .42f).clip(RoundedCornerShape(size * .04f)).background(c))
            }
        }
    }
}

@Composable
fun HomeScreen(
    projects: List<ProjectMeta>, dynamic: Boolean, onDynamic: (Boolean) -> Unit,
    onNew: (String) -> Unit, onTemplate: (String) -> Unit, onOpen: (String) -> Unit, onDelete: (String) -> Unit,
    snack: SnackbarHostState,
    bucket: List<java.io.File> = emptyList(), onBucketPost: (List<java.io.File>) -> Unit = {}, onBucketRemove: (List<java.io.File>) -> Unit = {},
) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val expanded by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
    var askDelete by remember { mutableStateOf<String?>(null) }
    var tcat by remember { mutableStateOf("all") }
    val seen = remember { mutableSetOf<Int>() }

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(text = { Text("New carousel") }, icon = { Icon(Icons.Rounded.Add, null) }, onClick = { onNew("portrait") }, expanded = expanded)
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { pad ->
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = pad.calculateBottomPadding() + 96.dp), modifier = Modifier.fillMaxSize().testTag("home")) {
            item { Box(Modifier.enterUp(0, seen)) {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(); Spacer(Modifier.width(12.dp))
                    Text("Kainchi", style = MaterialTheme.typography.headlineSmall, fontFamily = brandDisplay(), modifier = Modifier.weight(1f))
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "More options") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(text = { Text("Match my wallpaper colors") }, onClick = { onDynamic(!dynamic); menu = false },
                                trailingIcon = { Checkbox(dynamic, null) })
                        }
                    }
                }
            } }
            // waiting photos come first; with none, a hint sits below the welcome card
            if (bucket.isNotEmpty()) item(key = "bucket") { Box(Modifier.animateItem()) { BucketCard(bucket, onBucketPost, onBucketRemove) } }
            item { Box(Modifier.enterUp(1, seen)) { Hero(onStart = { onNew("portrait") }, onBrowse = { scope.launch { list.animateScrollToItem(if (projects.isEmpty()) 5 else 7) } }) } }

            if (bucket.isEmpty()) item(key = "bucketHint") { Box(Modifier.animateItem()) { BucketHint() } }
            item { Box(Modifier.enterUp(2, seen)) { SectionHead("Start with a size", "Change it any time") } }
            item { Box(Modifier.enterUp(3, seen)) {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(FORMATS.entries.toList()) { (k, f) -> SizeCard(f) { onNew(k) } }
                }
            } }
            if (projects.isNotEmpty()) {
                item { Box(Modifier.enterUp(4, seen)) { SectionHead("Your projects", "Saved on this device") } }
                item { Box(Modifier.enterUp(5, seen)) {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        projects.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { p -> ProjectCard(p, Modifier.weight(1f), { onOpen(p.id) }, { askDelete = p.id }) }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } }
            }
            item { Box(Modifier.enterUp(6, seen)) { SectionHead("Templates", "Tap one to start") } }
            item { Box(Modifier.enterUp(7, seen)) {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TCATS) { (k, l) -> Chip(l, tcat == k) { tcat = k } }
                }
            } }
            item { Box(Modifier.enterUp(8, seen)) {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(TEMPLATES.filter { tcat == "all" || it.cat == tcat }, key = { it.k }) { t ->
                        val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Surface(onClick = { onTemplate(t.k) }, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, interactionSource = src,
                            modifier = Modifier.animateItem().width(232.dp).pressScale(src)) {
                            Column(Modifier.padding(10.dp)) {
                                TemplateThumb(t, "portrait", 2, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)))
                                Text(t.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                                Text(t.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                            }
                        }
                    }
                }
            } }
            item { Box(Modifier.enterUp(9, seen)) { SectionHead("Everything you need", null) } }
            item { Box(Modifier.enterUp(10, seen)) { Bento() } }
            item { Box(Modifier.enterUp(11, seen)) {
                Text("Made with Kainchi. Your photos never leave your phone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            } }
        }
    }
    askDelete?.let { id ->
        AlertDialog(onDismissRequest = { askDelete = null }, title = { Text("Delete this project?") },
            text = { Text("It will be removed from this device. This can't be undone.") },
            confirmButton = { Button({ onDelete(id); askDelete = null }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Delete") } },
            dismissButton = { TextButton({ askDelete = null }) { Text("Keep it") } })
    }
}

@Composable
private fun SectionHead(title: String, sub: String?) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        sub?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun Hero(onStart: () -> Unit, onBrowse: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(36.dp), color = cs.primaryContainer) {
        Box(Modifier.background(Brush.linearGradient(listOf(cs.primaryContainer, cs.tertiaryContainer)))) {
            // decorative expressive shapes
            Box(Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 18.dp).size(86.dp).rotate(12f).clip(MaterialShapes.Cookie9Sided.toShape()).background(Coral.copy(alpha = .9f)))
            Box(Modifier.align(Alignment.TopEnd).padding(top = 92.dp, end = 76.dp).size(44.dp).clip(MaterialShapes.Sunny.toShape()).background(Sun))
            Column(Modifier.padding(22.dp)) {
                Surface(shape = CircleShape, color = cs.surface.copy(alpha = .7f)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("NEW", style = MaterialTheme.typography.labelSmall, color = cs.onPrimary, modifier = Modifier.clip(CircleShape).background(cs.primary).padding(horizontal = 6.dp, vertical = 2.dp))
                        Spacer(Modifier.width(6.dp)); Text("Seamless carousels and stories", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("Cut once.", style = MaterialTheme.typography.displaySmall, color = cs.onPrimaryContainer)
                Text("Swipe forever.", style = MaterialTheme.typography.displaySmall, color = cs.primary)
                Spacer(Modifier.height(10.dp))
                Text("Design on one long canvas. Kainchi slices it into slides that flow into each other when your friends swipe.",
                    style = MaterialTheme.typography.bodyLarge, color = cs.onPrimaryContainer, modifier = Modifier.widthIn(max = 420.dp))
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onStart, Modifier.height(52.dp)) { Text("Start creating") }
                    FilledTonalButton(onBrowse, Modifier.height(52.dp)) { Text("Templates") }
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    listOf("20" to "slides per post", "24" to "templates", "18" to "collage layouts").forEach { (n, l) ->
                        Column { Text(n, style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer); Text(l, style = MaterialTheme.typography.labelSmall, color = cs.onPrimaryContainer.copy(alpha = .75f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SizeCard(f: Format, onClick: () -> Unit) {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, interactionSource = src, modifier = Modifier.width(132.dp).pressScale(src)) {
        Column(Modifier.padding(14.dp)) {
            Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
                val n = minOf(f.n, 3); val mw = if (n == 1) 46f else 30f; val w = minOf(mw, 56f * f.w / f.h); val h = minOf(64f, w * f.h / f.w)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(n) { i -> Box(Modifier.size(w.dp, h.dp).clip(RoundedCornerShape(5.dp)).background(if (i == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = .45f))) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(f.label, style = MaterialTheme.typography.titleSmall)
            Text(f.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProjectCard(p: ProjectMeta, modifier: Modifier, onOpen: () -> Unit, onDelete: () -> Unit) {
    var thumb by remember(p.thumb?.path, p.updated) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(p.thumb?.path, p.updated) { thumb = p.thumb?.let { f -> withContext(Dispatchers.IO) { BitmapFactory.decodeFile(f.path) } } }
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(onClick = onOpen, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, interactionSource = src, modifier = modifier.pressScale(src)) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1.4f).padding(8.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                thumb?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.CenterStart) }
            }
            Row(Modifier.padding(start = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text("${p.n} ${if (p.n > 1) "slides" else "slide"} · ${DateUtils.getRelativeTimeSpanString(p.updated, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                IconButton(onDelete) { Icon(Icons.Rounded.DeleteOutline, "Delete project", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

private class BentoItem(val icon: ImageVector, val title: String, val text: String, val wide: Boolean = false)
private val BENTO = listOf(
    BentoItem(Icons.Rounded.SpaceDashboard, "Seamless carousels", "Photos, text and stickers can cross slide edges, so the swipe looks like one long picture.", true),
    BentoItem(Icons.Rounded.PhotoLibrary, "Collage layouts", "Grids for one slide, or layouts that span every slide."),
    BentoItem(Icons.Rounded.Palette, "Film filters", "Warm, film, noir, golden and more, with sliders to fine-tune."),
    BentoItem(Icons.Rounded.TextFields, "Text that pops", "14 fonts with glow, outline, highlight and retro styles."),
    BentoItem(Icons.Rounded.EmojiEmotions, "Stickers and tape", "Emoji, sparkles, arrows, blobs and washi tape."),
    BentoItem(Icons.Rounded.ContentCut, "Torn paper and more", "Join slides with torn, ripped, deckle, pinking, wave, scallop or brush edges, and tear the edges of your photos.", true),
    BentoItem(Icons.Rounded.PersonOutline, "Cut out people", "Remove the background, or lift someone in front of the photo so they stand over slide edges.", true),
    BentoItem(Icons.Rounded.FilterFrames, "20 photo frames", "Torn paper, stamp, film, album corners, notebook, viewfinder and more."),
    BentoItem(Icons.Rounded.AspectRatio, "Posts, stories, carousels", "Square, 4:5, 9:16 stories and landscape, up to 20 slides.", true),
)
private val BENTO_SHAPES = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Pill, MaterialShapes.Flower, MaterialShapes.Cookie6Sided, MaterialShapes.SoftBurst)

@Composable
private fun Bento() {
    val rows = mutableListOf<List<Int>>(); var i = 0
    while (i < BENTO.size) { if (BENTO[i].wide || i + 1 >= BENTO.size || BENTO[i + 1].wide) { rows += listOf(i); i++ } else { rows += listOf(i, i + 1); i += 2 } }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                r.forEach { k ->
                    val b = BENTO[k]
                    Surface(shape = RoundedCornerShape(28.dp), color = if (b.wide) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(18.dp)) {
                            Box(Modifier.size(48.dp).clip(BENTO_SHAPES[k % BENTO_SHAPES.size].toShape()).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                                Icon(b.icon, null, tint = MaterialTheme.colorScheme.onPrimary)
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(b.title, style = MaterialTheme.typography.titleMedium)
                            Text(b.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 19.sp)
                        }
                    }
                }
            }
        }
    }
}

/** Rises and fades in once, a little after the item before it. */
@Composable
private fun Modifier.enterUp(index: Int, seen: MutableSet<Int>): Modifier {
    val first = remember { index !in seen }
    val a = remember { androidx.compose.animation.core.Animatable(if (first) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (first) { seen += index; kotlinx.coroutines.delay(40L + index * 55L); a.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .8f, stiffness = 200f)) }
    }
    return this.graphicsLayer { alpha = a.value.coerceIn(0f, 1f); translationY = (1 - a.value) * 36.dp.toPx() }
}

@Suppress("unused") private val bold = FontWeight.Bold
