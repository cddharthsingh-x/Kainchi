package app.kainchi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kainchi.editor.Editor
import app.kainchi.model.ADJ
import app.kainchi.model.CATS
import app.kainchi.model.DOODLES
import app.kainchi.model.DOODLE_ICON_FILL
import app.kainchi.model.EDGES
import app.kainchi.model.EMOJI
import app.kainchi.model.El
import app.kainchi.model.FGROUPS
import app.kainchi.model.FILTERS
import app.kainchi.model.FONTS
import app.kainchi.model.FORMATS
import app.kainchi.model.FRAMES
import app.kainchi.model.FRAME_COLOR
import app.kainchi.model.L1
import app.kainchi.model.L1N
import app.kainchi.model.LS
import app.kainchi.model.LSN
import app.kainchi.model.MASKS
import app.kainchi.model.PALETTES
import app.kainchi.model.Rects
import app.kainchi.model.TEMPLATES
import app.kainchi.model.TEXT_PRESETS
import app.kainchi.model.TRANS
import app.kainchi.model.TSTYLE
import app.kainchi.model.Template
import app.kainchi.model.dress
import app.kainchi.model.frameEl
import app.kainchi.model.frameKey
import app.kainchi.model.framed
import app.kainchi.render.Images
import app.kainchi.render.Ph
import app.kainchi.render.Render
import app.kainchi.render.Samples
import app.kainchi.render.parseColor
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/* ---------------- Shared bits ---------------- */

@Composable
fun PanelTitle(title: String, actions: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

/** Lays out [count] items in as many columns of at least [min] width as fit. */
@Composable
fun Grid(count: Int, min: Dp, gap: Dp = 8.dp, item: @Composable (Int, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = maxOf(1, ((maxWidth + gap) / (min + gap)).toInt())
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (r in 0 until (count + cols - 1) / cols) Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (c in 0 until cols) { val i = r * cols + c; if (i < count) item(i, Modifier.weight(1f)) else Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun PickCard(modifier: Modifier = Modifier, on: Boolean = false, onClick: () -> Unit, content: @Composable () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val bg by androidx.compose.animation.animateColorAsState(if (on) MaterialTheme.colorScheme.primary else LocalQuiet.current, label = "card")
    Surface(
        onClick = onClick, modifier = modifier.pressScale(src), shape = ControlShape,
        color = bg, contentColor = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, interactionSource = src,
    ) { content() }
}

@Composable
private fun LayoutDiagram(rects: Rects, n: Int, modifier: Modifier = Modifier) {
    val acc = MaterialTheme.colorScheme.onSurfaceVariant; val base = MaterialTheme.colorScheme.surfaceContainer; val line = MaterialTheme.colorScheme.primary
    Canvas(modifier.aspectRatio(n.toFloat()).clip(RoundedCornerShape(6.dp)).background(base)) {
        val s = size.height
        val gap = 1.25.dp.toPx()
        for (r in rects) drawRect(acc, androidx.compose.ui.geometry.Offset(r[0] * s + gap, r[1] * s + gap), androidx.compose.ui.geometry.Size(r[2] * s - 2 * gap, r[3] * s - 2 * gap))
        for (i in 1 until n) drawLine(line, androidx.compose.ui.geometry.Offset(i * s, 0f), androidx.compose.ui.geometry.Offset(i * s, s), 1.25.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
    }
}

@Composable
fun DoodleIcon(k: String, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawIntoCanvas { c ->
            val n = c.nativeCanvas; val s = min(size.width, size.height) / 60f
            n.save(); n.translate(size.width / 2, size.height / 2); n.scale(s, s)
            val (w, h) = when (k) { "tape" -> 56f to 18f; "line" -> 52f to 6f; "arrow" -> 52f to 32f; else -> 50f to 50f }
            n.drawPath(Render.path(k, w, h, 8f, 3), android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = parseColor(DOODLE_ICON_FILL[k]); if (k == "sparkle" || k == "arrow" || k == "line") setShadowLayer(2f, 0f, 0f, 0x66000000)
            })
            n.restore()
        }
    }
}

/* ---------------- Tool panels ---------------- */

@Composable
fun ToolPanel(ed: Editor, tab: String, onPick: (String?) -> Unit) {
    ed.tick
    when (tab) {
        "photo" -> PhotoPanel(ed, onPick)
        "text" -> TextAddPanel(ed)
        "sticker" -> StickerPanel(ed)
        "layout" -> LayoutPanel(ed)
        "bg" -> BgPanel(ed, onPick)
        "tpl" -> TemplatePanel(ed)
        "canvas" -> CanvasPanel(ed)
        "trans" -> TransPanel(ed)
        "frame" -> FramePanel(ed)
    }
}

@Composable
private fun PhotoPanel(ed: Editor, onPick: (String?) -> Unit) {
    ed.tick
    val photos = ed.trayPhotos()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // while the fill button is over the canvas, it is the one thing to do next
        if (ed.toFill().first > 0) QuietButton({ onPick(null) }) { Text("Add photos") } else Button({ onPick(null) }) { Text("Add photos") }
        QuietButton({ onPick("pano") }) { Text("Panorama") }
    }
    BucketRow(ed)
    if (photos.isEmpty()) {
        Note("Add all the photos you want to post. They wait here until you place them.")
    } else {
        SectionLabel(if (photos.size == 1) "1 photo in this project" else "${photos.size} photos in this project")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
            items(photos.size, key = { photos[it] }) { i -> TrayThumb(ed, photos[i], Modifier.animateItem()) }
        }
        Note("Tap a photo to place it, or drag it exactly where you want it.")
        val fill = ed.toFill().first
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (fill > 0) QuietButton(ed::fillEmptyFrames) { Text("Fill $fill empty ${if (fill == 1) "frame" else "frames"}") }
            if (photos.any { ed.uses(it) == 0 }) QuietButton({ photos.filter { ed.uses(it) == 0 }.forEach(ed::removeFromTray) }) { Text("Clear unused") }
        }
    }
}

/** One photo in the tray. Drag it up (or hold it) to carry it onto the canvas; tap to drop it in the next empty frame. */
@Composable
private fun TrayThumb(ed: Editor, id: String, modifier: Modifier = Modifier) {
    ed.tick
    val bmp = app.kainchi.data.ImageCache.get(id)
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val used = ed.uses(id)
    val lifted by animateFloatAsState(if (ed.trayDrag == id) .35f else 1f, label = "lift")
    Box(modifier.size(78.dp)
        .onGloballyPositioned { origin = it.positionInRoot() }
        .graphicsLayer { alpha = lifted }
        .pointerInput(id) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var total = androidx.compose.ui.geometry.Offset.Zero; var start = false; var tap = false; var last = down.uptimeMillis
                val hold = viewConfiguration.longPressTimeoutMillis; val slop = viewConfiguration.touchSlop
                while (true) {
                    val left = hold - (last - down.uptimeMillis)
                    val ev = if (left > 0) withTimeoutOrNull(left) { awaitPointerEvent() } else null
                    if (ev == null) { start = true; break } // held still long enough
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    last = c.uptimeMillis
                    if (!c.pressed) { tap = total.getDistance() < slop; break }
                    if (c.isConsumed) break
                    total += c.positionChange()
                    if (total.getDistance() > slop) { if (-total.y > kotlin.math.abs(total.x)) { start = true; c.consume() }; break }
                }
                if (tap) { ed.placeFromTray(id); return@awaitEachGesture }
                if (!start) return@awaitEachGesture
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                ed.trayDragStart(id, origin + down.position + total)
                try {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        c.consume()
                        if (!c.pressed) { ed.trayDragEnd(); break }
                        ed.trayDragMove(origin + c.position)
                    }
                } finally { if (ed.trayDrag == id) ed.trayDragEnd(cancel = true) }
            }
        }
        .semantics { contentDescription = if (used > 0) "Photo, used $used times. Drag onto the canvas" else "Photo, not used yet. Drag onto the canvas" },
    ) {
        Box(Modifier.matchParentSize().clip(ThumbShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            bmp?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        }
        if (used > 0) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            if (used == 1) Icon(Ic.check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
            else Text("$used", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

/** Two sample photos joined by the transition [k]. */
@Composable
fun TransPreview(k: String, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawIntoCanvas { c ->
            val n = c.nativeCanvas; val s = size.height / 700f; val st = TSTYLE.getValue(k)
            listOf("volcano", "salt").forEachIndexed { i, name ->
                val b = Samples.small(name) ?: return@forEachIndexed
                val w = (b.height * (size.width / 2) / size.height).toInt().coerceAtMost(b.width); val x = (b.width - w) / 2
                n.drawBitmap(b, android.graphics.Rect(x, 0, x + w, b.height), android.graphics.RectF(i * size.width / 2, 0f, (i + 1) * size.width / 2, size.height), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            }
            n.save(); n.translate(size.width / 2, size.height / 2); n.scale(s, s)
            Render.drawTrans(n, El(t = "trans", shape = k, w = st.w * 1.4f, h = 700f / 1f + 40, amp = st.amp * 1.3f, fill = st.fill, fill2 = st.fill2, shadow = st.shadow, seed = 7))
            n.restore()
        }
    }
}

@Composable
private fun TransPanel(ed: Editor) {
    ed.tick
    val cur = ed.transStyle()
    Note("Tap a style to join your slides with it. Tap a strip on the canvas to change it.")
    Spacer(Modifier.height(8.dp))
    Grid(TRANS.size, 96.dp) { i, m ->
        val (k, l) = TRANS[i]
        PickCard(m, on = cur == k, onClick = { ed.applyTrans(k) }) {
            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                TransPreview(k, Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(6.dp)))
                Text(l, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
            }
        }
    }
    if (cur != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
        QuietButton(ed::retearAll) { Text("Tear again") }
        QuietButton(ed::removeTrans) { Text("Remove") }
    }
    SectionLabel("One tear, anywhere")
    Note("Adds one strip to slide ${ed.curSlide() + 1}. Drag, turn or stretch it.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        listOf("h" to "Across", "v" to "Down", "d" to "Diagonal").forEach { (k, l) ->
            QuietButton({ ed.addTear(k) }) { TearIcon(k, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(l) }
        }
    }
    SectionLabel("Photo edges")
    Note("Cuts the edges of every photo. To do just one, select it first.")
    Chips { EDGES.forEach { (k, l) -> Chip(l, false) { ed.edgesForAll(k) } } }
}

/** A little torn strip, turned the way it will land on the slide. */
@Composable
private fun TearIcon(dir: String, modifier: Modifier) {
    val color = androidx.compose.material3.LocalContentColor.current
    Canvas(modifier) {
        val p = androidx.compose.ui.graphics.Path(); val s = size.minDimension
        listOf(.04f to .5f, .18f to .36f, .34f to .62f, .5f to .4f, .66f to .6f, .82f to .38f, .96f to .5f).forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(x * s, y * s) else p.lineTo(x * s, y * s) }
        rotate(when (dir) { "h" -> 0f; "v" -> 90f; else -> -45f }) {
            drawPath(p, color, style = androidx.compose.ui.graphics.drawscope.Stroke(s * .1f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

/** The photo frames are tried on: the selected one, else any photo in the project, else a sample. */
private fun Editor.tryOn(): El = El().apply {
    val own = selEl()?.takeIf { isPhoto(it) && it.src != null } ?: p.els.firstOrNull { isPhoto(it) && it.src != null }
    if (own != null) { src = own.src; fp = own.fp; fx = own.fx } else demo = selEl()?.demo ?: "palace"
}

/** Frame [key] around the person's own photo. */
@Composable
private fun FramePreview(key: String, on: El, images: Images, modifier: Modifier) {
    val e = remember(key, on.src, on.demo, on.fp, on.fx) {
        frameEl(30f, 30f, 360f, 440f).apply { seed = 9; dress(key); seed = 9; y = (504 - h) / 2; if (key == "line") { bw = 14f; x += 7; w -= 14 }; src = on.src; demo = on.demo; fp = on.fp; fx = on.fx }
    }
    Canvas(modifier) { drawIntoCanvas { c -> val n = c.nativeCanvas; n.save(); val s = size.width / 420f; n.scale(s, s); Render.drawEl(n, e, Ph.SAMPLE, images); n.restore() } }
}

@Composable
private fun FramePanel(ed: Editor) {
    ed.tick
    val cs = MaterialTheme.colorScheme; val e = ed.selEl(); val now = e?.frameKey(); val on = ed.tryOn(); val row = rememberLazyListState(); val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    LaunchedEffect(e?.id) { val i = FRAMES.indexOfFirst { it.key == now }; if (i > 1) row.scrollToItem(i, with(density) { -110.dp.roundToPx() }) }
    Row(Modifier.fillMaxWidth().spot("frame groups").horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { FGROUPS.forEach { g -> Chip(g, false) { scope.launch { row.animateScrollToItem(FRAMES.indexOfFirst { it.group == g }) } } } }
    LazyRow(Modifier.fillMaxWidth().spot("frames").testTag("frames"), row, contentPadding = PaddingValues(top = 12.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(FRAMES, key = { it.key }) { f ->
            val picked = f.key == now; val src = remember { MutableInteractionSource() }
            val k by animateFloatAsState(if (picked) 1.07f else 1f, lively(), label = "worn"); val bg by animateColorAsState(if (picked) cs.primary else cs.primary.copy(alpha = 0f), label = "worn label")
            Column(Modifier.width(92.dp).spot("frame:${f.key}").pressScale(src).selectable(picked, src, null, role = Role.Button) { ed.applyFrame(f.key) }, horizontalAlignment = Alignment.CenterHorizontally) {
                FramePreview(f.key, on, ed.images, Modifier.fillMaxWidth().aspectRatio(210f / 252).graphicsLayer { scaleX = k; scaleY = k })
                Text(f.label, style = MaterialTheme.typography.labelMedium, color = if (picked) cs.onPrimary else cs.onSurfaceVariant, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 5.dp).background(bg, Pill).padding(horizontal = 9.dp, vertical = 4.dp))
            }
        }
    }
    if (e == null) Note("Tap a photo on the canvas first, then try frames on it.") else FrameOptions(ed, e)
}

@Composable
private fun FrameOptions(ed: Editor, e: El) {
    if (!e.framed) return
    if (e.frame != "polaroid") LabeledSlider("Frame width", e.ft, .4f..2.2f, .01f, { ed.edit(true) { e.ft = it } }, ed::commit)
    SectionLabel("Frame color")
    Swatches(e.fc ?: FRAME_COLOR[e.frame]) { c -> ed.edit { e.fc = c } }
}

@Composable
private fun CutPanel(ed: Editor, e: El) {
    ed.tick
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (e.cut?.pop == false) ActionButton("Bring background back", null, primary = true) { ed.bringBackground() }
        ActionButton("Flip", Ic.flip) { ed.edit { e.flip = !e.flip } }
    }
    LabeledSlider("Outline", e.bw, 0f..60f, 1f, { ed.edit(true) { e.bw = it } }, ed::commit)
    if (e.bw > 0) Swatches(e.bc) { c -> ed.edit { e.bc = c ?: "#ffffff" } }
    SwitchRow("Drop shadow", e.shadow) { ed.edit { e.shadow = it } }
    SectionLabel("Filters")
    Chips { FILTERS.keys.forEach { k -> Chip(k.replaceFirstChar { it.uppercase() }, e.fp == k) { ed.edit { e.fp = k; e.fx = mutableMapOf() } } } }
}

@Composable
private fun PartPanel(ed: Editor, e: El) {
    Note("This was cut where two slides were moved apart. Make it whole to change what is in it.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton("Make it whole", null, primary = true) { ed.makeWhole() }
        ActionButton("Flip", Ic.flip) { ed.edit { e.flip = !e.flip } }
    }
}

@Composable
private fun TransElPanel(ed: Editor, e: El) {
    ed.tick
    SectionLabel("Style")
    Chips { TRANS.forEach { (k, l) -> Chip(l, e.shape == k) { ed.setTransStyle(e, k) } } }
    SectionLabel(if (e.shape == "brush") "Paint color" else "Paper color")
    Swatches(e.fill) { c -> ed.edit { e.fill = c ?: "#ffffff" } }
    if (e.shape == "ripped") { SectionLabel("Under layer"); Swatches(e.fill2 ?: "#d9c3a5") { c -> ed.edit { e.fill2 = c ?: "#d9c3a5" } } }
    LabeledSlider("Roughness", e.amp, 4f..90f, 1f, { ed.edit(true) { e.amp = it } }, ed::commit)
    SwitchRow("Shadow", e.shadow) { ed.edit { e.shadow = it } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton("Tear again", null) { ed.edit { e.seed = Random.nextInt(10000) } }
        if (!e.free) ActionButton("Use on every edge", null) { ed.transEverywhere() }
    }
}

@Composable
private fun TextAddPanel(ed: Editor) {
    ed.tick
    val list = TEXT_PRESETS.entries.toList()
    Box(Modifier.spot("styles")) { Grid(list.size, 140.dp) { i, m ->
        val (k, t) = list[i]; val e = El().apply(t.apply)
        PickCard(m.height(68.dp).then(if (i == 0) Modifier.spot("style") else Modifier), onClick = { ed.addText(k) }) {
            Box(contentAlignment = Alignment.Center) {
                Text(t.label, fontFamily = canvasFont(e.font, e.bold, e.it), fontSize = (e.fs / 4.5f).coerceIn(14f, 26f).sp,
                    fontStyle = if (e.it) FontStyle.Italic else FontStyle.Normal, fontWeight = if (e.bold) FontWeight.Bold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp).then(if (e.bg != null) Modifier.background(hexColor(e.bg), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp) else Modifier))
            }
        }
    } }
}

@Composable
private fun StickerPanel(ed: Editor) {
    ed.tick
    SectionLabel("Doodles")
    Grid(DOODLES.size, 54.dp) { i, m ->
        PickCard(m.height(54.dp), onClick = { ed.addShape(DOODLES[i].first) }) { DoodleIcon(DOODLES[i].first, Modifier.padding(10.dp)) }
    }
    EMOJI.forEach { (cat, list) ->
        SectionLabel(cat)
        val items = list.split(' ')
        Grid(items.size, 44.dp, 4.dp) { i, m ->
            Box(m.height(48.dp).clip(ControlShape).clickable { ed.addSticker(items[i]) }, contentAlignment = Alignment.Center) { Text(items[i], fontSize = 28.sp) }
        }
    }
}

@Composable
private fun LayoutPanel(ed: Editor) {
    ed.tick
    val p = ed.p
    if (p.n > 1) {
        SectionLabel("Across all ${p.n} slides")
        val keys = LS.keys.toList()
        Grid(keys.size, 130.dp) { i, m ->
            PickCard(m, onClick = { ed.applyLayout("all", keys[i]) }) {
                Column(Modifier.padding(8.dp)) { LayoutDiagram(LS.getValue(keys[i])(p.n), p.n, Modifier.fillMaxWidth()); Text(LSN.getValue(keys[i]), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
    }
    SectionLabel("On slide ${ed.curSlide() + 1} only")
    val keys = L1.keys.toList()
    Grid(keys.size, 76.dp) { i, m ->
        PickCard(m, onClick = { ed.applyLayout("one", keys[i]) }) {
            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { LayoutDiagram(L1.getValue(keys[i]), 1, Modifier.fillMaxWidth()); Text(L1N.getValue(keys[i]), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp), maxLines = 1) }
        }
    }
    SectionLabel("Spacing")
    var tick by remember { mutableStateOf(0) }; tick
    LabeledSlider("Gap", ed.lay.gap, 0f..80f, 2f, { ed.lay.gap = it; tick++ }, {})
    LabeledSlider("Margin", ed.lay.margin, 0f..140f, 2f, { ed.lay.margin = it; tick++ }, {})
    LabeledSlider("Corners", ed.lay.rad, 0f..120f, 2f, { ed.lay.rad = it; tick++ }, {})
    SwitchRow("Replace existing photo frames", ed.lay.clear) { ed.lay.clear = it; tick++ }
}

@Composable
private fun BgPanel(ed: Editor, onPick: (String?) -> Unit) {
    ed.tick
    val b = ed.p.bg
    Chips {
        listOf("solid" to "Solid", "linear" to "Gradient", "aurora" to "Aurora").forEach { (k, l) -> Chip(l, b.type == k) { ed.edit { b.type = k } } }
        Chip(if (b.img != null) "Change photo" else "Photo", b.img != null) { onPick("bg") }
        if (b.img != null) Chip("Remove photo", false) { ed.edit { b.img = null } }
    }
    SectionLabel(if (b.type == "solid") "Color" else "Base color")
    Swatches(b.c[0]) { c -> ed.edit { b.c[0] = c ?: "#ffffff" } }
    if (b.type != "solid") {
        SectionLabel("Blend colors")
        var pick by remember { mutableStateOf(-1) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (i in 1..3) Box(Modifier.size(44.dp).clip(ControlShape).background(hexColor(b.c[i]))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, ControlShape).clickable { pick = i })
        }
        if (pick > 0) ColorPickerDialog(b.c[pick], { pick = -1 }) { c -> ed.edit { b.c[pick] = c }; pick = -1 }
    }
    if (b.type == "linear") {
        LabeledSlider("Angle", b.angle, 0f..360f, 5f, { ed.edit(true) { b.angle = it } }, ed::commit)
        Choice(listOf(2 to "2 colors", 3 to "3 colors", 4 to "4 colors"), b.stops ?: 3, { v -> ed.edit { b.stops = v } }, Modifier.fillMaxWidth())
    }
    if (b.type == "aurora") QuietButton({ ed.edit { b.seed = Random.nextInt(10000) } }, Modifier.padding(top = 8.dp)) { Text("New blend") }
    SectionLabel("Palettes")
    Grid(PALETTES.size, 64.dp) { i, m ->
        Box(m.height(44.dp).clip(ControlShape).background(Brush.horizontalGradient(PALETTES[i].map { hexColor(it) }))
            .clickable { ed.edit { b.c = PALETTES[i].toMutableList(); if (b.type == "solid") b.type = "aurora" } })
    }
    SectionLabel("Texture")
    Chips { listOf("none" to "None", "grain" to "Film grain", "dots" to "Dots", "grid" to "Grid", "lines" to "Lines", "stripes" to "Stripes").forEach { (k, l) -> Chip(l, b.pat == k) { ed.edit { b.pat = k } } } }
    if (b.pat != "none") {
        LabeledSlider("Strength", b.po, .02f..0.6f, .01f, { ed.edit(true) { b.po = it } }, ed::commit)
        if (b.pat != "grain") Swatches(b.pc) { c -> ed.edit { b.pc = c ?: "#000000" } }
    }
}

@Composable
private fun TemplatePanel(ed: Editor) {
    ed.tick
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { CATS.forEach { (k, l) -> Chip(l, ed.tcat == k) { ed.tcat = k } } }
    Spacer(Modifier.height(10.dp))
    if (!ed.p.own) QuietButton({ ed.host.saveTemplate(ed.p) }, Modifier.fillMaxWidth().padding(bottom = 12.dp)) { Icon(Ic.tplplus, null, Modifier.size(20.dp)); Spacer(Modifier.width(9.dp)); Text("Save this design as a template") }
    if (ed.tcat == "yours" && ed.host.mine.isEmpty()) Note(NO_TEMPLATES)
    val list = (ed.host.mine + TEMPLATES).filter { ed.tcat == "all" || it.cat == ed.tcat }
    Grid(list.size, 140.dp, 12.dp) { i, m ->
        val t = list[i]; val src = remember { MutableInteractionSource() }
        Column(m.pressScale(src).clickable(src, null, role = Role.Button) { ed.applyTemplate(t.k) }.padding(bottom = 6.dp)) {
            TemplateThumb(t, ed.p.format, ed.p.n, Modifier.fillMaxWidth().aspectRatio(1.6f).clip(ThumbShape))
            Text(t.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 9.dp), maxLines = 1)
            Text(t.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    Note("Templates use your current size and slide count. Add a slide later and the design continues onto it.")
}

@Composable
fun TemplateThumb(t: app.kainchi.model.Template, format: String, n: Int, modifier: Modifier) {
    var img by remember(t.k, format, n) { mutableStateOf(Thumbs.cached(t, format, n, Thumbs.SMALL)) }
    LaunchedEffect(t.k, format, n) { if (img == null) img = Thumbs.get(t, format, n, Thumbs.SMALL) }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        androidx.compose.animation.AnimatedVisibility(img != null, Modifier.matchParentSize(), enter = androidx.compose.animation.fadeIn(tween(260))) {
            img?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, alignment = Alignment.CenterStart, modifier = Modifier.fillMaxSize()) }
        }
    }
}

@Composable
private fun CanvasPanel(ed: Editor) {
    ed.tick
    val p = ed.p
    SectionLabel("Shape")
    Chips { FORMATS.filter { it.key != "post" }.forEach { (k, f) -> Chip("${shapeName(k)} ${f.sub.split(' ')[0]}", p.format == k) { ed.changeFormat(k) } } }
    SectionLabel("Slides")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = LocalQuiet.current) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Ic.minus, "Fewer slides", enabled = p.n > 1) { ed.setN(p.n - 1) }
                Text("${p.n}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
                RoundButton(Ic.plus, "More slides", enabled = p.n < 20) { ed.setN(p.n + 1) }
            }
        }
        QuietButton({ ed.insertSlide(ed.curSlide() + 1) }) { Text("Insert after ${ed.curSlide() + 1}") }
        if (p.n > 1) QuietButton({ ed.removeSlide(ed.curSlide()) }) { Text("Delete slide ${ed.curSlide() + 1}") }
        if (p.n > 1) QuietButton({ ed.arranging = true }) { Icon(Ic.arrange, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Rearrange") }
    }
    Note("Instagram allows up to 20 slides in one carousel. Each slide exports at ${p.fmt.w} × ${p.fmt.h} px.")
}

/* ---------------- Element panels ---------------- */

fun elTitle(e: El) = when (e.t) { "img" -> if (e.cut != null) "Cutout" else if (e.src != null) "Photo" else "Frame"; "text" -> "Text"; "sticker" -> "Sticker"; "trans" -> if (e.free) "Tear" else "Edge"; "part" -> "Cut part"; else -> "Shape" }

@Composable
fun ElementActions(ed: Editor, e: El) {
    ed.tick
    val d = if (LocalConfiguration.current.screenWidthDp < 380) 37.dp else 40.dp
    RoundButton(Ic.up, "Bring forward", size = d) { ed.layer(1) }
    RoundButton(Ic.down, "Send backward", size = d) { ed.layer(-1) }
    RoundButton(Ic.copy, "Duplicate", size = d, onClick = ed::dup)
    RoundButton(Ic.lock, if (e.lock) "Unlock" else "Lock", on = e.lock, size = d) { ed.edit { e.lock = !e.lock } }
    RoundButton(Ic.trash, if (e.inFrame) "Take photo out" else "Delete", size = d, onClick = ed::del)
    RoundButton(Ic.check, "Done", size = d) { ed.select(null) }
}

@Composable
fun ElementPanel(ed: Editor, e: El, onPick: (String?) -> Unit) {
    ed.tick
    when (e.t) {
        "img" -> if (e.cut != null) CutPanel(ed, e) else ImgPanel(ed, e, onPick)
        "text" -> TextPanel(ed, e)
        "sticker" -> StickerElPanel(ed, e)
        "trans" -> TransElPanel(ed, e)
        "part" -> PartPanel(ed, e)
        else -> ShapePanel(ed, e)
    }
    SectionLabel("Arrange")
    LabeledSlider("Opacity", e.op, .05f..1f, .01f, { ed.edit(true) { e.op = it } }, ed::commit)
    LabeledSlider("Rotate", e.r.roundToInt().toFloat(), -180f..180f, 1f, { ed.edit(true) { e.r = it } }, ed::commit)
}

@Composable
private fun ActionButton(label: String, icon: ImageVector?, on: Boolean = false, primary: Boolean = false, onClick: () -> Unit) {
    when {
        primary -> Button(onClick) { icon?.let { Icon(it, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }; Text(label) }
        else -> ToggleButton(on, { onClick() }) { icon?.let { Icon(it, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }; Text(label) }
    }
}

@Composable
private fun ImgPanel(ed: Editor, e: El, onPick: (String?) -> Unit) {
    ed.tick
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton(if (e.src != null) "Replace photo" else "Choose photo", null, primary = true) { onPick(if (e.src != null) "replace:" + e.id else e.id) }
        if (e.src != null) {
            ActionButton("Zoom and move", Ic.crop, on = ed.cropMode) { ed.setCrop(!ed.cropMode) }
            ActionButton("Flip", Ic.flip) { ed.edit { e.flip = !e.flip } }
        }
        ActionButton("Frames", Ic.frame) { ed.openFrames() }
        ActionButton("Fill slide", null) {
            ed.edit { val s = ((e.x + e.w / 2) / ed.W).toInt().coerceIn(0, ed.p.n - 1); e.x = s * ed.W; e.y = 0f; e.w = ed.W; e.h = ed.H; e.r = 0f }
        }
    }
    if (ed.adjustable(e)) LabeledSlider("Photo zoom", e.cz, 1f..6f, .01f, { ed.edit(true) { ed.zoomPhoto(e, it) } }, ed::commit)
    if (e.src != null) {
        SectionLabel("Cut out the person")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuietButton({ ed.cutOut(false) }, enabled = !ed.cutting) {
                if (ed.cutting) Busy(Modifier.size(18.dp)) else Icon(Ic.person, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp)); Text(if (ed.cutting) "Cutting out…" else "Remove background")
            }
            QuietButton({ ed.cutOut(true) }, enabled = !ed.cutting) { Text("Lift to the front") }
        }
        Note("Lift to the front keeps the photo and puts the person on top, over tears and cuts.")
    }
    val tray = ed.trayPhotos()
    if (tray.isNotEmpty()) {
        SectionLabel("Your photos")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
            items(tray.size, key = { tray[it] }) { i -> TrayThumb(ed, tray[i], Modifier.animateItem()) }
        }
        Note("Tap one to put it in this frame, or drag it onto any frame.")
    }
    if (e.src != null) {
        SectionLabel("Filters")
        Chips { FILTERS.keys.forEach { k -> Chip(k.replaceFirstChar { it.uppercase() }, e.fp == k) { ed.edit { e.fp = k; e.fx = mutableMapOf() } } } }
        var open by remember { mutableStateOf(false) }
        QuietButton({ open = !open }) { Text("Fine-tune"); Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null) }
        if (open) {
            ADJ.forEach { (k, l) ->
                val lo = if (k == "vi" || k == "gr" || k == "fa") 0f else -100f
                LabeledSlider(l, e.fx[k] ?: 0f, lo..100f, 1f, { v -> ed.edit(true) { e.fx = e.fx.toMutableMap().also { it[k] = v } } }, ed::commit)
            }
            QuietButton({ ed.edit { e.fx = mutableMapOf() } }) { Text("Reset") }
        }
    }
    FrameOptions(ed, e)
    SectionLabel("Shape")
    Chips { MASKS.forEach { (k, l) -> Chip(l, e.mask == k && !e.framed) { ed.edit { e.mask = k; e.frame = "none" } } } }
    if (e.mask == "rect" && !e.framed) {
        SectionLabel("Edges")
        Chips { EDGES.forEach { (k, l) -> Chip(l, e.edge == k) { ed.edit { e.edge = k; if (e.seed <= 1) e.seed = Random.nextInt(2, 10000) } } } }
        if (e.edge != "none") {
            Choice(listOf("tblr" to "All sides", "lr" to "Left, right", "tb" to "Top, bottom"), e.es, { v -> ed.edit { e.es = v } }, Modifier.fillMaxWidth().padding(top = 8.dp))
            LabeledSlider("Depth", e.ea, 4f..80f, 1f, { ed.edit(true) { e.ea = it } }, ed::commit)
            ActionButton("Cut again", null) { ed.edit { e.seed = Random.nextInt(2, 10000) } }
        } else LabeledSlider("Corners", e.rad, 0f..maxOf(1f, (min(e.w, e.h) / 2).roundToInt().toFloat()), 1f, { ed.edit(true) { e.rad = it } }, ed::commit)
    }
    if (!e.framed) LabeledSlider("Border", e.bw, 0f..60f, 1f, { ed.edit(true) { e.bw = it } }, ed::commit)
    if (e.bw > 0 && !e.framed) Swatches(e.bc) { c -> ed.edit { e.bc = c ?: "#ffffff" } }
    SwitchRow("Drop shadow", e.shadow) { ed.edit { e.shadow = it } }
}

@Composable
private fun TextPanel(ed: Editor, e: El) {
    ed.tick
    var text by remember(e.id) { mutableStateOf(e.text) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(ed.focusText) { if (ed.focusText > 0) runCatching { focus.requestFocus() } }
    LaunchedEffect(text) { delay(600); ed.commit() }
    OutlinedTextField(text, { t -> text = t; e.text = t; ed.dirty() }, label = { Text("Text") }, minLines = 2, maxLines = 5, shape = ControlShape,
        modifier = Modifier.fillMaxWidth().focusRequester(focus).spot("text"))
    SectionLabel("Font")
    Chips {
        FONTS.forEach { (f, _) ->
            val on = e.font == f; val src = remember { MutableInteractionSource() }; val bg by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else LocalQuiet.current, label = "font")
            Box(Modifier.pressScale(src).height(46.dp).background(bg, Pill).selectable(on, src, null, role = Role.Button) { ed.edit { e.font = f } }.semantics { contentDescription = f }.padding(horizontal = 17.dp), contentAlignment = Alignment.Center) {
                Text(f.split(' ')[0], fontFamily = canvasFont(f), fontSize = 18.sp, maxLines = 1, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Choice(listOf("left" to "Left", "center" to "Center", "right" to "Right"), e.al, { v -> ed.edit { e.al = v } }, Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToggleButton(e.bold, { ed.edit { e.bold = it } }) { Text("B", fontWeight = FontWeight.ExtraBold) }
        ToggleButton(e.it, { ed.edit { e.it = it } }) { Text("I", fontStyle = FontStyle.Italic) }
        ToggleButton(e.up, { ed.edit { e.up = it } }) { Text("AA") }
    }
    LabeledSlider("Size", e.fs.roundToInt().toFloat(), 12f..600f, 1f, { v -> ed.edit(true) { ed.setTextSize(e, v) } }, ed::commit)
    SectionLabel("Color")
    Swatches(e.color) { c -> ed.edit { e.color = c ?: "#111111" } }
    SectionLabel("Highlight")
    Choice(listOf("none" to "None", "line" to "Per line", "block" to "Box"), e.bgm, { v -> ed.edit { e.bgm = v; if (v != "none" && e.bg == null) e.bg = "#ffd23f" } }, Modifier.fillMaxWidth())
    if (e.bgm != "none") { Spacer(Modifier.height(8.dp)); Swatches(e.bg ?: "#ffd23f") { c -> ed.edit { e.bg = c ?: "#ffd23f" } } }
    SectionLabel("Effect")
    Choice(listOf("none" to "None", "soft" to "Shadow", "hard" to "Offset", "glow" to "Glow"), e.sh, { v -> ed.edit { e.sh = v } }, Modifier.fillMaxWidth())
    LabeledSlider("Outline", e.sw, 0f..20f, .5f, { ed.edit(true) { e.sw = it } }, ed::commit)
    if (e.sw > 0 || e.sh == "hard") { SectionLabel("Outline / offset color"); Swatches(e.sc) { c -> ed.edit { e.sc = c ?: "#000000" } } }
    if (e.sw > 0) SwitchRow("Outline only", e.hollow) { ed.edit { e.hollow = it } }
    LabeledSlider("Spacing", e.ls, -10f..60f, 1f, { ed.edit(true) { e.ls = it } }, ed::commit)
    LabeledSlider("Line height", e.lh, .7f..2.2f, .01f, { ed.edit(true) { e.lh = it } }, ed::commit)
}

@Composable
private fun StickerElPanel(ed: Editor, e: El) {
    ed.tick
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ActionButton("Flip", Ic.flip) { ed.edit { e.flip = !e.flip } } }
    SwitchRow("Drop shadow", e.shadow) { ed.edit { e.shadow = it } }
    SectionLabel("Swap emoji")
    val items = EMOJI.getValue("Fun").split(' ') + EMOJI.getValue("Love").split(' ').take(8)
    Grid(items.size, 44.dp, 4.dp) { i, m ->
        Box(m.height(48.dp).clip(ControlShape).clickable { ed.edit { e.emoji = items[i] } }, contentAlignment = Alignment.Center) { Text(items[i], fontSize = 28.sp) }
    }
}

@Composable
private fun ShapePanel(ed: Editor, e: El) {
    ed.tick
    SectionLabel("Shape")
    Chips { DOODLES.forEach { (k, l) -> Chip(l, e.shape == k) { ed.edit { e.shape = k } } } }
    SectionLabel("Fill")
    Swatches(e.fill, allowNone = true) { c -> ed.edit { e.fill = c } }
    SectionLabel("Gradient to")
    Swatches(e.fill2, allowNone = true) { c -> ed.edit { e.fill2 = c } }
    if (e.shape == "rect") LabeledSlider("Corners", e.rad, 0f..maxOf(1f, (min(e.w, e.h) / 2).roundToInt().toFloat()), 1f, { ed.edit(true) { e.rad = it } }, ed::commit)
    LabeledSlider("Outline", e.sw, 0f..40f, 1f, { ed.edit(true) { e.sw = it } }, ed::commit)
    if (e.sw > 0) Swatches(e.sc) { c -> ed.edit { e.sc = c ?: "#111111" } }
    SwitchRow("Drop shadow", e.shadow) { ed.edit { e.shadow = it } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton("Flip", Ic.flip) { ed.edit { e.flip = !e.flip } }
        if (e.shape == "blob") ActionButton("New shape", null) { ed.edit { e.seed = Random.nextInt(10000) } }
    }
}
