package app.kainchi.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kainchi.data.ProjectMeta
import app.kainchi.model.FORMATS
import app.kainchi.model.TCATS
import app.kainchi.model.TEMPLATES
import app.kainchi.render.Samples
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The mark: one strip, cut in two. */
@Composable
fun BrandMark(size: Dp = 28.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        fun poly(vararg p: Float) = Path().apply { moveTo(p[0] * u, p[1] * u); for (i in 2 until p.size step 2) lineTo(p[i] * u, p[i + 1] * u); close() }
        drawRoundRect(Cut, cornerRadius = androidx.compose.ui.geometry.CornerRadius(6 * u))
        drawPath(poly(4.5f, 6.5f, 13f, 6.5f, 10f, 15.5f, 4.5f, 15.5f), Color(0xFFFEFEFD))
        drawPath(poly(14.6f, 8.5f, 19.5f, 8.5f, 19.5f, 17.5f, 11.6f, 17.5f), Color(0xFFFEFEFD))
    }
}

/** Marks where the picture is cut: a fine line through it, and a red tick above and below. [at] gives each cut in pixels from the left. */
fun Modifier.cutMarks(at: (width: Float, height: Float) -> List<Float>) = this.drawBehind {
    val t = 7.dp.toPx()
    for (x in at(size.width, size.height)) {
        drawLine(Cut, Offset(x, -t), Offset(x, 0f), 2.dp.toPx())
        drawLine(Cut, Offset(x, size.height), Offset(x, size.height + t), 2.dp.toPx())
    }
}

@Composable
private fun CutLine(modifier: Modifier) { Box(modifier.width(1.dp).background(Color(0xCCFEFEFD))) }

@Composable
fun HomeScreen(
    projects: List<ProjectMeta>, dynamic: Boolean, onDynamic: (Boolean) -> Unit,
    onNew: (String) -> Unit, onTemplate: (String) -> Unit, onOpen: (String) -> Unit, onDelete: (String) -> Unit,
    snack: SnackbarHostState,
    bucket: List<java.io.File> = emptyList(), onBucketPost: (List<java.io.File>) -> Unit = {}, onBucketRemove: (List<java.io.File>) -> Unit = {},
    onPhotos: (String) -> Unit = {},
) {
    val list = rememberLazyListState()
    val atTop by remember { derivedStateOf { list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < 60 } }
    var askDelete by remember { mutableStateOf<String?>(null) }
    var tcat by remember { mutableStateOf("all") }
    var format by rememberSaveable { mutableStateOf("portrait") }
    val cs = MaterialTheme.colorScheme
    // phones lead with the latest project; wide screens lay them out in an even grid
    val cols = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 700) 4 else 2

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = { Composer(format, { format = it }, expanded = atTop, onPhotos = { onPhotos(format) }, onBlank = { onNew(format) }) },
        containerColor = cs.surface,
    ) { pad ->
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = pad.calculateBottomPadding() + 24.dp), modifier = Modifier.fillMaxSize().testTag("home")) {
            item(key = "top") {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(); Spacer(Modifier.width(10.dp))
                    Text("Kainchi", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        IconButton({ menu = true }) { Icon(Icons.Outlined.MoreVert, "More options") }
                        DropdownMenu(menu, { menu = false }, shape = ControlShape) {
                            DropdownMenuItem(text = { Text("Match my wallpaper colors") }, onClick = { onDynamic(!dynamic); menu = false },
                                trailingIcon = { Checkbox(dynamic, null) })
                        }
                    }
                }
            }
            // waiting photos come first, then unfinished work; someone new sees how it works instead
            if (bucket.isNotEmpty()) item(key = "bucket") { Box(Modifier.animateItem()) { BucketCard(bucket, onBucketPost, onBucketRemove) } }
            if (projects.isEmpty()) item(key = "welcome") { Welcome() }
            else {
                item(key = "projectsHead") { SectionHead("Your projects") }
                if (cols == 2) item(key = "latest") { ProjectStrip(projects[0], Modifier.padding(horizontal = 20.dp), { onOpen(projects[0].id) }) { askDelete = projects[0].id } }
                items(projects.drop(if (cols == 2) 1 else 0).chunked(cols), key = { it[0].id }) { row ->
                    Row(Modifier.animateItem().padding(start = 20.dp, end = 20.dp, top = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { p -> ProjectStrip(p, Modifier.weight(1f), { onOpen(p.id) }) { askDelete = p.id } }
                        repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            item(key = "tplHead") { SectionHead("Templates", "Tap one to start") }
            item(key = "tplCats") {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TCATS) { (k, l) -> Chip(l, tcat == k) { tcat = k } }
                }
            }
            item(key = "tpls") {
                LazyRow(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(TEMPLATES.filter { tcat == "all" || it.cat == tcat }, key = { it.k }) { t ->
                        val src = remember { MutableInteractionSource() }
                        Column(Modifier.animateItem().width(256.dp).pressScale(src).clickable(src, null) { onTemplate(t.k) }.semantics(mergeDescendants = true) {}) {
                            Box(Modifier.height(160.dp).cutMarks { w, _ -> listOf(w / 2) }) {
                                TemplateThumb(t, "portrait", 2, Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).border(1.dp, cs.outlineVariant, RoundedCornerShape(4.dp)))
                                CutLine(Modifier.align(Alignment.Center).height(160.dp))
                            }
                            Text(t.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 14.dp))
                            Text(t.sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
            if (bucket.isEmpty()) item(key = "bucketHint") { Box(Modifier.animateItem()) { BucketHint() } }
            item(key = "foot") {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp)) {
                    Text("Your photos never leave your phone.", style = MaterialTheme.typography.bodyMedium)
                    Text(Samples.CREDIT, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp).widthIn(max = 560.dp))
                }
            }
        }
    }
    askDelete?.let { id ->
        AlertDialog(onDismissRequest = { askDelete = null }, title = { Text("Delete this project?") },
            text = { Text("It will be removed from this device. This can't be undone.") },
            confirmButton = { Button({ onDelete(id); askDelete = null }, colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError)) { Text("Delete") } },
            dismissButton = { TextButton({ askDelete = null }) { Text("Keep it") } })
    }
}

@Composable
private fun SectionHead(title: String, sub: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 16.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** The whole idea in one picture: a long strip of trip photos, with the cuts marked and the slides numbered. */
@Composable
private fun Welcome() {
    val strip by produceState<Bitmap?>(null) { value = withContext(Dispatchers.Default) { Samples.stripBitmap(900) } }
    val cs = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        val h = if (maxWidth > 700.dp) 360.dp else 300.dp; val w = h * .8f
        Column {
            Column(Modifier.horizontalScroll(scroll).padding(start = 20.dp, end = 20.dp).semantics { contentDescription = "A strip of trip photos cut into four slides. Swipe to see it all." }) {
                Box(Modifier.padding(vertical = 8.dp).size(w * 4, h).cutMarks { ww, _ -> (1..3).map { it * ww / 4 } }.background(cs.surfaceContainerHigh)) {
                    strip?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                    for (i in 1..3) CutLine(Modifier.padding(start = w * i).height(h))
                }
                Row { for (i in 1..4) Text("Slide $i", Modifier.width(w).padding(top = 2.dp), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant) }
            }
            Text("One long picture,\ncut into slides", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp))
            Text("Choose your trip photos and arrange them on one strip. Kainchi cuts it where Instagram swipes.", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp).widthIn(max = 460.dp))
        }
    }
}

/** Always at hand: pick a shape, then photos. */
@Composable
private fun Composer(format: String, onFormat: (String) -> Unit, expanded: Boolean, onPhotos: () -> Unit, onBlank: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(color = cs.surface) {
        Column {
            HorizontalDivider(color = cs.outlineVariant)
            Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 12.dp).align(Alignment.CenterHorizontally).widthIn(max = 560.dp)) {
                AnimatedVisibility(expanded, enter = expandVertically(tween(220)) + fadeIn(tween(220)), exit = shrinkVertically(tween(160)) + fadeOut(tween(100))) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        FORMATS.forEach { (k, f) -> ShapeOption(f.w.toFloat() / f.h, f.n, shapeName(k), k == format, Modifier.weight(1f)) { onFormat(k) } }
                    }
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onBlank, Modifier.height(52.dp)) { Text("Start blank") }
                    Button(onPhotos, Modifier.weight(1f).height(52.dp)) { Text("Choose photos", style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
}

/** Short names, so all five fit on a small phone. */
fun shapeName(k: String) = when (k) { "post" -> "Single"; "wide" -> "Wide"; else -> FORMATS.getValue(k).label }

@Composable
private fun ShapeOption(ratio: Float, n: Int, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ink by animateColorAsState(if (on) cs.onSurface else cs.onSurfaceVariant, tween(120), label = "ink")
    val bg by animateColorAsState(if (on) cs.surfaceContainerHighest else Color.Transparent, tween(120), label = "shape")
    Column(modifier.clip(ControlShape).background(bg).selectable(on, role = Role.RadioButton, onClick = onClick).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(40.dp, 28.dp)) {
            val s = 1.5.dp.toPx(); val h = minOf(size.height - s, (size.width * (if (n > 1) .8f else 1f)) / ratio); val w = h * ratio
            val x = (size.width - w - (if (n > 1) 5.dp.toPx() else 0f)) / 2; val y = (size.height - h) / 2
            // the next slide peeks out on carousels
            if (n > 1) { val e = x + w + 5.dp.toPx(); drawLine(ink, Offset(x + w, y), Offset(e, y), s); drawLine(ink, Offset(x + w, y + h), Offset(e, y + h), s) }
            drawRect(ink, Offset(x, y), androidx.compose.ui.geometry.Size(w, h), style = androidx.compose.ui.graphics.drawscope.Stroke(s))
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 5.dp))
    }
}

/** A project, shown as the strip it is. */
@Composable
private fun ProjectStrip(p: ProjectMeta, modifier: Modifier, onOpen: () -> Unit, onDelete: () -> Unit) {
    var thumb by remember(p.thumb?.path, p.updated) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(p.thumb?.path, p.updated) { thumb = p.thumb?.let { f -> withContext(Dispatchers.IO) { BitmapFactory.decodeFile(f.path) } } }
    val src = remember { MutableInteractionSource() }
    val cs = MaterialTheme.colorScheme
    val f = FORMATS[p.format] ?: FORMATS.getValue("portrait"); val slide = f.w.toFloat() / f.h
    Column(modifier.pressScale(src).clickable(src, null, onClick = onOpen)) {
        // the picture is fitted by height from the left, so a cut sits one slide in; taller sizes fill the width instead
        Box(Modifier.fillMaxWidth().aspectRatio(1.6f).cutMarks { w, h ->
            val x = if (p.n < 2) 0f else if (slide * 2 < w / h) w / 2 else slide * h
            if (x > 0f && x < w - 1) listOf(x) else emptyList()
        }.clip(RoundedCornerShape(4.dp)).background(cs.surfaceContainerHigh)) {
            thumb?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.CenterStart) }
        }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text("${p.n} ${if (p.n > 1) "slides" else "slide"}, ${DateUtils.getRelativeTimeSpanString(p.updated, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)}",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            IconButton(onDelete) { Icon(Icons.Outlined.DeleteOutline, "Delete project", tint = cs.onSurfaceVariant) }
        }
    }
}
