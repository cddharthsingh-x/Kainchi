package app.kainchi.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kainchi.data.Count
import app.kainchi.data.Exporter
import app.kainchi.data.Slide
import app.kainchi.model.Project
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Instagram-style preview: a swipeable post, or tap-through stories for the 9:16 size. */
@Composable
fun PreviewScreen(p: Project, exporter: Exporter, onClose: () -> Unit, onExport: () -> Unit) {
    var frames by remember { mutableStateOf<List<Bitmap>?>(null) }
    LaunchedEffect(Unit) { frames = exporter.previewFrames(p) }
    BackHandler(onBack = onClose); PaleBars()
    BoxWithConstraints(Modifier.fillMaxSize().background(Night).clickable(remember { MutableInteractionSource() }, null, onClick = onClose).systemBarsPadding().padding(16.dp), contentAlignment = Alignment.Center) {
        val side = maxHeight < 440.dp && maxWidth > maxHeight
        // the whole post stays in view, however tall the slides are
        val chrome = when { p.format == "story" -> 0.dp; side -> 56.dp; else -> 146.dp }; val buttons = if (side) 0.dp else 74.dp
        val w = minOf(if (side) maxWidth * .6f else maxWidth, 420.dp, (maxHeight - chrome - buttons) * (p.W / p.H))
        val f = frames
        if (f == null) { Text("Rendering", style = MaterialTheme.typography.bodyLarge, color = Pale); return@BoxWithConstraints }
        val post = @Composable { if (p.format == "story") StoryMock(f) else PostMock(p, f, brief = side) }
        val touch = Modifier.arrive(0).clickable(remember { MutableInteractionSource() }, null) {}
        if (side) Row(touch, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(w)) { post() }
            Column(Modifier.padding(start = 24.dp).width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onExport, Modifier.fillMaxWidth()) { Text(if (p.own) "Save template" else "Export") }
                QuietButton(onClose, Modifier.fillMaxWidth()) { Text("Back to editing") }
            }
        } else Column(touch.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
            post()
            Row(Modifier.padding(top = 18.dp).wrapContentWidth(unbounded = true), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietButton(onClose) { Text("Back to editing") }
                Button(onExport) { Text(if (p.own) "Save template" else "Export") }
            }
        }
    }
}

@Composable
private fun PostMock(p: Project, f: List<Bitmap>, brief: Boolean) {
    val pager = rememberPagerState { f.size }
    Surface(shape = RoundedCornerShape(10.dp), color = Color.White, contentColor = Color(0xFF111111)) {
        Column {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest))
                Spacer(Modifier.width(10.dp)); Text("you", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f)); Text("${pager.currentPage + 1}/${f.size}", color = Color(0xFF666666), style = MaterialTheme.typography.labelMedium)
            }
            HorizontalPager(pager, Modifier.fillMaxWidth().aspectRatio(p.W / p.H).spot("post")) { i ->
                Image(f[i].asImageBitmap(), "Slide ${i + 1}", Modifier.fillMaxSize().spot("slide$i"), contentScale = ContentScale.Crop)
            }
            if (!brief) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(Icons.Outlined.FavoriteBorder, Icons.Outlined.ChatBubbleOutline, Icons.Outlined.Send).forEach { Icon(it, null, Modifier.padding(end = 14.dp)) }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(f.size) { i -> Box(Modifier.size(6.dp).clip(CircleShape).background(if (i == pager.currentPage) Color(0xFF3A86FF) else Color(0xFFD9CCCD))) }
                }
                Spacer(Modifier.weight(1f)); Icon(Icons.Outlined.BookmarkBorder, null)
            }
            if (!brief) Text(buildString { append("you  "); append(p.name) }, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StoryMock(f: List<Bitmap>) {
    var i by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(RoundedCornerShape(10.dp)).background(Color.Black)) {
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

/** The strip appears whole, a blade drops at every seam, and the slides part. */
@Composable
private fun CutUp(p: Project, f: List<Bitmap>, done: Boolean, onDone: () -> Unit, modifier: Modifier) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val n = f.size; val gap = 8.dp; val step = minOf(150f, 700f / n); val part = 420f + n * step
    val h = minOf(maxHeight - 32.dp, (maxWidth - 44.dp - gap * (n - 1)) / (n * p.W / p.H)).coerceAtLeast(minOf(130.dp, maxHeight - 32.dp)); val w = h * (p.W / p.H)
    val wide = (w + gap) * n > maxWidth; val end = part + 900f
    val clock = remember { Animatable(if (done) end else 0f) }; val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        if (done) return@LaunchedEffect
        launch { clock.animateTo(end, tween(end.toInt(), easing = LinearEasing)) }
        snapshotFlow { clock.value >= part }.first { it }; haptic.performHapticFeedback(HapticFeedbackType.Confirm); onDone()
    }
    val cut = MaterialTheme.colorScheme.primary; val bmps = remember(f) { f.map { it.asImageBitmap() } }
    Row(if (wide) Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp) else Modifier) {
        Canvas(Modifier.size(w * n + gap * (n - 1), h).semantics { contentDescription = "Your ${if (n > 1) "$n slides" else "image"}" }) {
            val t = clock.value; val open = if (t < part) 0f else springAt(t - part); val g = gap.toPx() * open; val sw = w.toPx()
            val left = if (wide) 0f else (size.width - n * sw - (n - 1) * g) / 2
            bmps.forEachIndexed { i, b ->
                val x = left + i * (sw + g)
                drawIntoCanvas { c -> c.nativeCanvas.drawRect(x, 0f, x + sw, size.height, android.graphics.Paint().apply { color = android.graphics.Color.WHITE; setShadowLayer(16.dp.toPx(), 0f, 7.dp.toPx(), Lift.toArgb()) }) }
            }
            bmps.forEachIndexed { i, b ->
                val x = left + i * (sw + g)
                // whole pixels, so no hairline shows before the cut
                val a = x.roundToInt(); drawImage(b, dstOffset = IntOffset(a, 0), dstSize = IntSize((x + sw).roundToInt() - a, size.height.roundToInt()), filterQuality = FilterQuality.Medium)
            }
            val fade = 1 - ((t - part - 40) / 200).coerceIn(0f, 1f)
            if (fade > 0) for (i in 1 until n) {
                val k = blade.transform(((t - 260 - i * step) / 240).coerceIn(0f, 1f)); if (k <= 0f) continue
                val x = left + i * (sw + g) - g / 2; val over = 14.dp.toPx()
                drawLine(cut, Offset(x, -over), Offset(x, -over + (size.height + 2 * over) * k), 2.dp.toPx(), alpha = fade)
            }
        }
    }
}
private val blade = CubicBezierEasing(.6f, 0f, .2f, 1f)

/** Export: the strip is cut into slides, then shared or saved. */
@Composable
fun ExportScreen(p: Project, exporter: Exporter, toast: (String) -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope(); val cs = MaterialTheme.colorScheme; val n = p.n
    var png by remember { mutableStateOf(false) }
    var slides by remember { mutableStateOf<List<Slide>?>(null) }
    var frames by remember { mutableStateOf<List<Bitmap>?>(null) }
    var cut by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { frames = exporter.previewFrames(p) }
    LaunchedEffect(png, frames != null) { if (frames != null) { slides = null; slides = exporter.renderSlides(p, png) } }
    val ctx = LocalContext.current; var told by remember { mutableStateOf(false) } // one post, however many ways it is saved
    fun run(block: suspend (List<Slide>) -> Unit) { val s = slides; if (busy || s == null) return; busy = true; scope.launch { try { block(s); if (!told) { told = true; Count.saved(ctx) } } catch (e: CancellationException) { throw e } catch (e: Exception) { toast("That did not work. Try again.") } finally { busy = false } } }
    BackHandler(onBack = onClose)
    val heading = if (LocalConfiguration.current.screenWidthDp < 380) MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 34.sp) else MaterialTheme.typography.displaySmall
    var opened by remember { mutableStateOf(false) }; if (cut && slides != null) opened = true

    val strip = @Composable { frames?.let { CutUp(p, it, cut, { cut = true }, Modifier.fillMaxSize()) } }
    val ways = @Composable {
        if (!opened) Text("Cutting your slides", style = heading, textAlign = TextAlign.Center)
        else {
            val ready = slides != null && !busy; val many = n > 1
            Text(if (many) "$n slides, ready to post" else "Ready to post", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = heading, textAlign = TextAlign.Center)
            val blank = p.els.count { it.t == "img" && it.src == null }
            if (blank > 0) Note(if (blank == 1) "One frame is still empty and will be saved that way." else "$blank frames are still empty and will be saved that way.")
            Spacer(Modifier.height(16.dp))
            Button({ run { exporter.share(it, p.name) } }, Modifier.arrive(0).fillMaxWidth().spot("share"), ready, big = true) { Text("Share to Instagram") }
            Spacer(Modifier.height(10.dp))
            QuietButton({ run { for (x in it) exporter.saveToDevice(x); toast("Saved to Pictures/Kainchi") } }, Modifier.arrive(1).fillMaxWidth(), ready, big = true) { Text(if (many) "Save $n slides" else "Save image") }
            if (many) Row(Modifier.arrive(2).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietButton({ run { exporter.saveToDevice(exporter.zip(p, it)); toast("Saved to Download/Kainchi") } }, Modifier.weight(1f), ready, big = true) { Text("One .zip file", maxLines = 1, softWrap = false) }
                QuietButton({ run { exporter.saveToDevice(exporter.renderStrip(p, png)); toast("Saved to Pictures/Kainchi") } }, Modifier.weight(1f), ready, big = true) { Text("Full panorama", maxLines = 1, softWrap = false) }
            }
            Row(Modifier.arrive(3).padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalQuiet provides cs.surfaceContainer) { Choice(listOf(false to "JPG", true to "PNG"), png, { png = it }, Modifier.width(150.dp)) }
                Spacer(Modifier.width(14.dp))
                Text("${p.fmt.w} × ${p.fmt.h} px each,\nin posting order", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(cs.surface).pointerInput(Unit) { detectTapGestures { } }.systemBarsPadding()) {
        if (maxHeight < 480.dp && maxWidth >= 600.dp) Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) { strip() }
            Column(Modifier.width(420.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 10.dp, end = 64.dp, top = 10.dp, bottom = 10.dp), Arrangement.Center, Alignment.CenterHorizontally) { ways() }
        } else Column(Modifier.fillMaxSize().padding(top = 54.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth()) { strip() }
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().heightIn(min = 330.dp).verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) { ways() }
        }
        RoundButton(Ic.x, "Close", Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 6.dp), onClick = onClose)
    }
}
