package app.kainchi.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.kainchi.model.FORMATS
import app.kainchi.model.Template
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Opens [t] to be looked at before it is used, and closes it again when [t] goes. */
@Composable
fun TemplateLook(t: Template?, format: String = "portrait", n: Int = t?.n?.takeIf { it > 0 } ?: 4, replaces: Boolean = false, onBack: () -> Unit, onEdit: ((Template) -> Unit)? = null, onDelete: (Template) -> Unit = {}, onUse: (Template) -> Unit) =
    AnimatedContent(t, transitionSpec = {
        if (targetState != null) (slideInVertically(lively()) { it / 10 } + fadeIn(tween(180))) togetherWith fadeOut(tween(100))
        else fadeIn(tween(60)) togetherWith (slideOutVertically(tween(200)) { it / 10 } + fadeOut(tween(180)))
    }, contentKey = { it?.k }, label = "look") { it?.let { t -> LookPage(t, t.own?.format ?: format, t.own?.n ?: n, replaces, onBack, onEdit, onDelete, onUse) } }

/** The whole strip on top, and one slide at a time below, swiped like a post. Same as previewTemplate in app.js. */
@Composable
private fun LookPage(t: Template, format: String, slides: Int, replaces: Boolean, onBack: () -> Unit, onEdit: ((Template) -> Unit)?, onDelete: (Template) -> Unit, onUse: (Template) -> Unit) {
    val cs = MaterialTheme.colorScheme; val scope = rememberCoroutineScope()
    val n = remember { slides }; val warn = remember { replaces } // these stay as they were while the page leaves
    val ar = remember { FORMATS.getValue(format).let { it.w.toFloat() / it.h } }
    val size = remember { minOf(Thumbs.LARGE, (8000 / (ar * n)).toInt()) }
    var bmp by remember { mutableStateOf(Thumbs.cached(t, format, n, size, true)) }
    LaunchedEffect(Unit) { if (bmp == null) bmp = Thumbs.get(t, format, n, size, true) }
    val shown by animateFloatAsState(if (bmp != null) 1f else 0f, tween(260), label = "strip")
    val pager = rememberPagerState { n }; val pad = remember { Pad() }; val fly = LocalFly.current; val round = with(LocalDensity.current) { 10.dp.toPx() }
    val paper = hexColor(t.bg.c[0])
    fun at() = pager.currentPage + pager.currentPageOffsetFraction
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().spot("lookpage").background(cs.surface).pointerInput(Unit) { detectTapGestures { } }.systemBarsPadding().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Ic.back, "Close preview", onClick = onBack)
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(t.name, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t.sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (t.own != null && onEdit != null) {
                RoundButton(Ic.pencil, "Edit template") { pad.flight(bmp, 0f, round)?.let(fly); onEdit(t) }
                RoundButton(Ic.trash, "Delete template") { onDelete(t) }
            }
        }
        if (n > 1) BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val room = maxWidth - 44.dp; val h = (room / (ar * n)).coerceIn(72.dp, 170.dp); val w = h * ar * n; val scroll = rememberScrollState()
            val px = with(LocalDensity.current) { (w / n).toPx() to maxWidth.toPx() }; val edge = with(LocalDensity.current) { 22.dp.toPx() }
            if (w > room + 1.dp) LaunchedEffect(Unit) { snapshotFlow { at() }.collect { scroll.scrollTo(((it + .5f) * px.first + edge - px.second / 2).toInt().coerceAtLeast(0)) } }
            Box((if (w > room + 1.dp) Modifier.fillMaxWidth().horizontalScroll(scroll) else Modifier).padding(horizontal = 22.dp, vertical = 5.dp)) {
                Canvas(Modifier.size(w, h).onGloballyPositioned { pad.at = it }.pointerInput(Unit) { detectTapGestures { o -> scope.launch { pager.animateScrollToPage((o.x / this@pointerInput.size.width * n).toInt().coerceIn(0, n - 1), animationSpec = lively()) } } }
                    .semantics { contentDescription = "The whole template, $n slides" }) {
                    val sw = this.size.width / n; val r = CornerRadius(round)
                    clipPath(Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, this@Canvas.size), r)) }) {
                        drawRect(paper)
                        bmp?.let { drawImage(it.asImageBitmap(), dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()), alpha = shown, filterQuality = FilterQuality.Medium) }
                        for (i in 1 until n) drawLine(Color(0xF2FFFAF8), Offset(sw * i, 0f), Offset(sw * i, this.size.height), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                    }
                    val g = 4.dp.toPx(); val s = 3.dp.toPx()
                    drawRoundRect(cs.primary, Offset(at() * sw - s / 2, -g + s / 2), Size(sw + s, this.size.height + g * 2 - s), CornerRadius(round + g / 2), Stroke(s))
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().spot("look").padding(top = 16.dp, bottom = 14.dp), contentAlignment = Alignment.Center) {
            val w = minOf(maxWidth - 44.dp, maxHeight * ar); val shape = RoundedCornerShape(16.dp)
            Box(Modifier.size(w, w / ar).spot("look slide").shadow(14.dp, shape, ambientColor = Shade, spotColor = Shade).background(paper)) {
                HorizontalPager(pager, Modifier.fillMaxSize().testTag("slides")) { i ->
                    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Slide ${i + 1}" }) {
                        bmp?.let { b ->
                            val a = b.width * i / n; val e = b.width * (i + 1) / n
                            drawImage(b.asImageBitmap(), IntOffset(a, 0), IntSize(e - a, b.height), dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()), alpha = shown, filterQuality = FilterQuality.Medium)
                        }
                    }
                }
                if (n > 1) Text("${pager.currentPage + 1}/$n", Modifier.align(Alignment.TopEnd).padding(12.dp).background(cs.onSurface, Pill).padding(horizontal = 11.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium, color = OnInk)
            }
        }
        if (n > 1) Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            repeat(n) { i ->
                val on = i == pager.currentPage; val w by animateDpAsState(if (on) 24.dp else 7.dp, lively(), label = "dot")
                Box(Modifier.size(w.coerceAtLeast(0.dp), 7.dp).background(if (on) cs.primary else cs.onSurfaceVariant.copy(alpha = .4f), CircleShape))
            }
        }
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 22.dp).padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (warn) Text("This replaces your current design. You can undo it.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietButton(onBack, big = true) { Text("Go back", maxLines = 1, softWrap = false) }
                Button({ pad.flight(bmp, 0f, round)?.let(fly); onUse(t) }, Modifier.weight(1f).spot("use"), big = true) { Text("Use template", maxLines = 1, softWrap = false) }
            }
        }
    }
}
