package app.kainchi.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kainchi.editor.Editor
import app.kainchi.editor.Sheet
import app.kainchi.model.El
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the dock offers. A tool with several tabs keeps related things one tap apart. Same groups as TOOLS in app.js. */
class Tool(val label: String, val icon: ImageVector, vararg val tabs: Pair<String, String>)
val TOOLS = listOf(
    Tool("Photos", Ic.photo, "photo" to "Photos"),
    Tool("Frames", Ic.frame, "frame" to "Frames"),
    Tool("Layout", Ic.layout, "tpl" to "Templates", "layout" to "Grids", "canvas" to "Size"),
    Tool("Text", Ic.text, "text" to "Text"),
    Tool("Stickers", Ic.sticker, "sticker" to "Stickers"),
    Tool("Edges", Ic.trans, "trans" to "Edges"),
    Tool("Backdrop", Ic.bg, "bg" to "Backdrop"),
)
private fun toolOf(tab: String?) = TOOLS.find { t -> t.tabs.any { it.first == tab } }

class ConfirmReq(val title: String, val body: String, val yes: String, val action: () -> Unit)

/** Slides in from [from] as the editor opens. */
@Composable
private fun Modifier.slideIn(from: Dp): Modifier {
    val a = remember { Animatable(0f) }; LaunchedEffect(Unit) { delay(90); a.animateTo(1f, lively()) }
    return graphicsLayer { translationY = (1 - a.value) * from.toPx(); alpha = (a.value * 1.5f).coerceIn(0f, 1f) }
}

@Composable
fun EditorScreen(
    ed: Editor, onHome: () -> Unit, onPick: (String?) -> Unit, onPreview: () -> Unit, onExport: () -> Unit,
    confirm: ConfirmReq?, onConfirmDone: () -> Unit,
) {
    val sel = ed.selEl(); val cs = MaterialTheme.colorScheme
    BackHandler {
        when {
            ed.naming != null -> ed.nameDone(false)
            ed.cropMode -> ed.setCrop(false)
            sel != null -> { val f = ed.framing; ed.select(null); if (f) ed.tab = null }
            ed.tab != null -> ed.tab = null
            else -> onHome()
        }
    }
    ed.onCanvasWork = { if (ed.sheet != Sheet.MIN && (ed.tab != null || ed.selEl() != null)) ed.sheet = Sheet.MIN }

    Surface(color = cs.surface, contentColor = cs.onSurface) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val typing = WindowInsets.isImeVisible; val room = maxHeight - with(LocalDensity.current) { WindowInsets.imeAnimationTarget.getBottom(this).toDp() }
        val tight = typing && ed.naming == null && room < 300.dp
        LaunchedEffect(typing) { ed.selEl()?.let { if (typing && it.t == "text") ed.fitView(ed.slideOf(it)) } }
        Column(Modifier.fillMaxSize().imePadding()) {
            if (tight) Spacer(Modifier.statusBarsPadding()) else EditorTopBar(ed, onHome, onPreview, onExport)
            // while the name is being changed, a tap anywhere else keeps it
            Column(Modifier.weight(1f).pointerInput(ed) { awaitEachGesture { awaitFirstDown(false, PointerEventPass.Initial); ed.nameDone(true) } }) {
            if (wide) {
                Row(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxHeight().navigationBarsPadding().padding(start = 14.dp), contentAlignment = Alignment.Center) { if (!tight) ToolBar(ed, vertical = true) }
                    Column(Modifier.weight(1f).fillMaxHeight()) { Stage(ed, onPick, Modifier.weight(1f).fillMaxWidth()); if (!tight) SlideRail(ed, Modifier.navigationBarsPadding()) }
                    CompositionLocalProvider(LocalQuiet provides cs.surface) {
                        Column(Modifier.width(396.dp).fillMaxHeight().navigationBarsPadding().padding(top = 6.dp, end = 20.dp, bottom = 20.dp).spot("panel").clip(RoundedCornerShape(30.dp)).background(cs.surfaceContainer).padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
                            if (ed.tab == null && sel == null) Text("Pick a tool on the left, or tap anything on the canvas to change it.", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 14.dp))
                            else PanelBody(ed, onPick, Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Stage(ed, onPick, Modifier.weight(1f).fillMaxWidth())
                SlideRail(ed, Modifier.slideIn(30.dp))
                Dock(ed, onPick, room, typing)
            }
            }
        }
        DragGhost(ed)
        TemplateLook(ed.looking, ed.p.format, ed.looking?.let(ed::slidesWith) ?: 1, replaces = ed.p.els.isNotEmpty(), onBack = { ed.looking = null }) { ed.looking = null; ed.applyTemplate2(it) }
    }
    }
    if (ed.arranging) ArrangeSheet(ed) { ed.arranging = false }
    confirm?.let { c -> AskSheet(c.title, c.body, c.yes, "Cancel", onConfirmDone, c.action) }
}

@Composable
private fun EditorTopBar(ed: Editor, onHome: () -> Unit, onPreview: () -> Unit, onExport: () -> Unit) {
    ed.tick
    AnimatedContent(ed.naming != null, Modifier.fillMaxWidth().slideIn((-30).dp).statusBarsPadding().padding(top = 6.dp).height(54.dp), label = "name",
        transitionSpec = { (scaleIn(lively(), .97f) + fadeIn(tween(160))) togetherWith fadeOut(tween(100)) }) { naming ->
        if (naming) NameField(ed) else Row(Modifier.fillMaxSize().padding(start = 6.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Ic.back, "Back to projects", onClick = onHome)
            Row(Modifier.weight(1f).height(44.dp).clip(Pill).clickable(onClickLabel = "Rename", role = Role.Button) { ed.naming = ed.p.name }.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(ed.p.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.headlineSmall, fontSize = 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Ic.pencil, "Rename project", Modifier.padding(start = 8.dp).size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RoundButton(Ic.undo, "Undo", enabled = ed.canUndo, onClick = ed::undo)
            AnimatedVisibility(ed.canRedo, enter = expandHorizontally(lively()) + fadeIn(), exit = shrinkHorizontally() + fadeOut()) { RoundButton(Ic.redo, "Redo", onClick = ed::redo) }
            RoundButton(Ic.eye, "Preview", Modifier.spot("eye"), onClick = onPreview)
            Button(onExport, Modifier.padding(start = 4.dp).height(44.dp).spot("export")) { Text(if (ed.p.own) "Save" else "Export") }
        }
    }
}

/** The project name being changed, with Save beside it. */
@Composable
private fun NameField(ed: Editor) {
    val cs = MaterialTheme.colorScheme; val focus = remember { FocusRequester() }
    var v by remember { mutableStateOf(TextFieldValue(ed.p.name, TextRange(0, ed.p.name.length))) }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicTextField(v, { if (it.text.length <= 40) { v = it; ed.naming = it.text } }, singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall.copy(color = cs.onSurface, fontSize = 20.sp), cursorBrush = SolidColor(cs.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { ed.nameDone(true) }),
            modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = "Project name" },
            decorationBox = { field -> Box(Modifier.height(44.dp).background(cs.surfaceContainer, Pill).border(1.5.dp, cs.primary, Pill).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) { field() } })
        QuietButton({ ed.nameDone(false) }, Modifier.height(44.dp)) { Text("Cancel") }
        Button({ ed.nameDone(true) }, Modifier.height(44.dp)) { Text("Save") }
    }
}

@Composable
private fun Stage(ed: Editor, onPick: (String?) -> Unit, modifier: Modifier) {
    val rise = slideInVertically(lively()) { it / 2 } + fadeIn(tween(160)); val fall = slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(100))
    Box(modifier.clipToBounds()) {
        CanvasView(ed, Modifier.fillMaxSize())
        ed.tick
        val showStart = !ed.startClosed && ed.p.els.isEmpty() && ed.p.bg.img == null && !ed.dragging && ed.tab == null && ed.selEl() == null
        AnimatedVisibility(showStart, Modifier.align(Alignment.Center), enter = scaleIn(lively(), .86f) + fadeIn(tween(160)), exit = scaleOut(tween(120), .94f) + fadeOut(tween(100))) {
            StartCard(onTemplate = { ed.tab = "tpl"; ed.sheet = Sheet.HALF }, onLayout = { ed.tab = "layout"; ed.sheet = Sheet.HALF }, onPhotos = { onPick(null) }, onClose = { ed.startClosed = true })
        }
        var hint by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(6000); hint = false }
        val sel = ed.selEl(); val photo = ed.adjustable(sel)
        val fill = ed.fillLabel(); var fillText by remember { mutableStateOf("") }; if (fill != null) fillText = fill // stays while the button leaves
        AnimatedVisibility(hint && !Touring.on && !showStart && ed.tab == null && sel == null && fill == null, Modifier.align(Alignment.BottomCenter).padding(6.dp), enter = rise, exit = fadeOut()) {
            Text("Drag empty space to scroll. Pinch to zoom.", Modifier.background(MaterialTheme.colorScheme.onSurface, Pill).padding(horizontal = 18.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelMedium, color = OnInk)
        }
        // every waiting photo into the empty frames at once, in sight as soon as photos are picked
        AnimatedVisibility(fill != null, Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp), enter = rise, exit = fall) {
            Button({ if (ed.fillLabel() != null) ed.fillEmptyFrames() }, Modifier.spot("fill").shadow(6.dp, Pill, ambientColor = Shade, spotColor = Shade), big = true) { Icon(Ic.photo, null, Modifier.size(22.dp)); Spacer(Modifier.width(10.dp)); Text(fillText) }
        }
        // zooming and moving a photo inside its frame
        AnimatedVisibility(photo && !Touring.on && !ed.cropMode && !ed.dragging && ed.tab != "frame", Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp), enter = rise, exit = fall) {
            Button({ ed.setCrop(true) }, Modifier.shadow(6.dp, Pill, ambientColor = Shade, spotColor = Shade)) { Icon(Ic.crop, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Zoom and move photo") }
        }
        AnimatedVisibility(photo && ed.cropMode, Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp), enter = rise, exit = fall) {
            if (sel != null) AdjustBar(ed, sel)
        }
    }
}

/** Shown on the canvas while a photo is being adjusted. Nothing here changes the frame. */
@Composable
private fun AdjustBar(ed: Editor, e: app.kainchi.model.El) {
    ed.tick
    Column(Modifier.padding(horizontal = 6.dp).widthIn(max = 440.dp).fillMaxWidth().shadow(12.dp, RoundedCornerShape(28.dp), ambientColor = Shade, spotColor = Shade).background(MaterialTheme.colorScheme.surfaceContainer).padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)) {
        Text("Drag to move, pinch to zoom. The frame stays put.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThinSlider(e.cz.coerceIn(1f, 6f), 1f..6f, { z -> ed.edit(true) { ed.zoomPhoto(e, z) } }, ed::commit, Modifier.weight(1f).semantics { contentDescription = "Photo zoom" })
            QuietButton({ ed.edit { e.cz = 1f; e.cx = 0f; e.cy = 0f } }, enabled = e.cz != 1f || e.cx != 0f || e.cy != 0f) { Text("Reset") }
            Button({ ed.setCrop(false) }) { Text("Done") }
        }
    }
}

/** On an empty canvas: three ways to begin, photos first. */
@Composable
private fun StartCard(onTemplate: () -> Unit, onLayout: () -> Unit, onPhotos: () -> Unit, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme; val shape = RoundedCornerShape(30.dp)
    Column(Modifier.padding(24.dp).widthIn(max = 330.dp).shadow(16.dp, shape, ambientColor = Shade, spotColor = Shade).background(cs.surfaceContainer).padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Start with", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            RoundButton(Ic.x, "Close and start from scratch", Modifier.offset(x = 12.dp), onClick = onClose)
        }
        StartOption(Ic.photo, "Your photos", "Choose them, then place them", onPhotos)
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(cs.outlineVariant))
        StartOption(Ic.tpl, "A template", "A finished design to fill", onTemplate)
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(cs.outlineVariant))
        StartOption(Ic.layout, "A photo grid", "On one slide or across them all", onLayout)
    }
}

@Composable
private fun StartOption(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth().pressScale(src).clickable(src, null, onClick = onClick).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column { Text(title, style = MaterialTheme.typography.titleMedium); Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** The slides, as dots under the canvas: tap one to go there, add one at the end, or take the current one away. */
@Composable
private fun SlideRail(ed: Editor, modifier: Modifier = Modifier) {
    ed.tick
    val cs = MaterialTheme.colorScheme; val cur = ed.curSlide(); val n = ed.p.n
    val list = rememberLazyListState()
    LaunchedEffect(cur, n) { list.animateScrollToItem(maxOf(0, cur - 3)) }
    Row(modifier.fillMaxWidth().height(44.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Ic.fit, "Fit all slides", tint = cs.onSurfaceVariant) { ed.fitView(null, all = true) }
        LazyRow(Modifier.weight(1f), list, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            items(n) { i ->
                val on = i == cur
                val w by animateDpAsState(if (on) 24.dp else 7.dp, lively(), label = "dot"); val c by animateColorAsState(if (on) cs.primary else cs.onSurfaceVariant.copy(alpha = .5f), label = "dot color")
                Box(Modifier.size(34.dp, 44.dp).selectable(on, remember { MutableInteractionSource() }, null, role = Role.Tab) { ed.fitView(i) }.semantics { contentDescription = "Slide ${i + 1}" }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(w.coerceAtLeast(0.dp), 7.dp).background(c, Pill))
                }
            }
            item { RoundButton(Ic.plus, "Add a slide", enabled = n < 20, tint = cs.onSurfaceVariant, onClick = ed::addSlideEnd) }
        }
        if (n > 1) RoundButton(Ic.arrange, "Arrange slides", tint = cs.onSurfaceVariant) { ed.arranging = true }
        RoundButton(Ic.minus, "Delete this slide", enabled = n > 1, tint = cs.onSurfaceVariant) { val s = ed.curSlide(); ed.removeSlide(s); ed.host.toast("Slide ${s + 1} deleted. Its content stayed on the canvas.") }
    }
}

/** The dock: one floating bar with every tool. A tool opens upward inside it. Drag the handle between small, half and tall. */
@Composable
private fun Dock(ed: Editor, onPick: (String?) -> Unit, room: Dp, typing: Boolean) {
    ed.tick
    val density = LocalDensity.current; val cs = MaterialTheme.colorScheme
    val open = ed.tab != null || ed.selEl() != null; val minH = 66.dp
    var natural by remember { mutableStateOf(0.dp) } // the height the panel would like
    fun limit(s: Sheet): Dp = when {
        s == Sheet.MIN -> minH
        typing -> (room * .36f).coerceAtLeast(minH)
        s == Sheet.HALF -> minOf(room * .42f, room - 250.dp).coerceAtLeast(minH)
        else -> minOf(room * .78f, room - 190.dp).coerceAtLeast(minH)
    }
    fun target(s: Sheet) = if (natural > minH) minOf(limit(s), natural) else limit(s)
    var dragPx by remember { mutableFloatStateOf(Float.NaN) }
    val animated by animateDpAsState(if (open) target(ed.sheet) else 0.dp, lively(), label = "panel")
    val h = if (dragPx.isNaN()) animated.coerceAtLeast(0.dp) else with(density) { dragPx.toDp() }.coerceIn(minH, target(Sheet.FULL))
    val drag = rememberDraggableState { d -> dragPx = (if (dragPx.isNaN()) with(density) { animated.toPx() } else dragPx) - d }
    val dragMod = Modifier.draggable(drag, Orientation.Vertical, onDragStopped = { v ->
        val cur = with(density) { dragPx.toDp() }; dragPx = Float.NaN; val half = target(Sheet.HALF)
        ed.sheet = when { cur < half * .6f || (v > 600 && cur < half) -> Sheet.MIN; cur > (half + target(Sheet.FULL)) / 2 && target(Sheet.FULL) > half -> Sheet.FULL; else -> Sheet.HALF }
    })
    Box(Modifier.fillMaxWidth().slideIn(60.dp).navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(SheetShape).background(cs.surfaceContainer)) {
            if (h > 0.dp) Box(Modifier.fillMaxWidth().height(h).spot("panel").clipToBounds()) {
                // laid out at its full size while the dock grows, so nothing inside it squeezes
                CompositionLocalProvider(LocalQuiet provides cs.surface) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                        Box(dragMod.semantics { contentDescription = if (ed.sheet == Sheet.MIN) "Expand panel" else "Minimize panel" }) { SheetHandle() }
                        PanelBody(ed, onPick, Modifier.weight(1f), dragMod, { natural = it + 18.dp }) { if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF }
                    }
                }
            }
            if (!typing) ToolBar(ed, vertical = false)
        }
    }
}

@Composable
private fun PanelBody(ed: Editor, onPick: (String?) -> Unit, modifier: Modifier, headerMod: Modifier = Modifier, onHeight: (Dp) -> Unit = {}, onHeaderTap: () -> Unit = {}) {
    ed.tick
    val density = LocalDensity.current
    val now = if (ed.sel != null && !ed.framing) ed.sel else ed.tab?.let { "tab:$it" }
    var last by remember { mutableStateOf(now) }; if (now != null) last = now // stays while the dock closes
    AnimatedContent(now ?: last, modifier, transitionSpec = { (fadeIn(tween(200, delayMillis = 40)) togetherWith fadeOut(tween(80))).using(null) }, label = "panel") { key ->
        val e = ed.p.els.find { it.id == key }; val tab = key?.takeIf { it.startsWith("tab:") }?.removePrefix("tab:")
        var head by remember { mutableIntStateOf(0) }; var body by remember { mutableIntStateOf(0) }
        LaunchedEffect(head, body, key == now) { if (key == now && body > 0) onHeight(with(density) { (head + body).toDp() }) }
        Column(Modifier.arrive(0)) {
            Box(headerMod.onSizeChanged { head = it.height }.clickable(remember { MutableInteractionSource() }, null, onClick = onHeaderTap)) {
                if (e != null) PanelTitle(elTitle(e)) { ElementActions(ed, e) }
                else if (tab != null) PanelTabs(toolOf(tab), tab, { ed.tab = it; onHeaderTap() }) {
                    if (tab == "bg") QuietButton(ed::shuffle) { Text("Shuffle colors") }
                    if (tab == "frame") QuietButton(ed::addEmptyFrame) { Text("Empty frame") }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                Column(Modifier.fillMaxWidth().onSizeChanged { body = it.height }.padding(bottom = 12.dp)) { if (e != null) ElementPanel(ed, e, onPick) else if (tab != null) ToolPanel(ed, tab, onPick) }
            }
        }
    }
}

/** The panel's heading. Tools with several tabs show them here. */
@Composable
private fun PanelTabs(tool: Tool?, tab: String, onTab: (String) -> Unit, actions: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        val tabs = tool?.tabs.orEmpty()
        if (tabs.size < 2) Text(tool?.label.orEmpty(), style = MaterialTheme.typography.titleLarge)
        else tabs.forEach { (k, l) ->
            val ink by animateColorAsState(if (k == tab) cs.onSurface else cs.onSurfaceVariant.copy(alpha = .75f), label = "tab")
            Box(Modifier.height(48.dp).selectable(k == tab, remember { MutableInteractionSource() }, null, role = Role.Tab) { onTab(k) }.padding(end = 18.dp), contentAlignment = Alignment.CenterStart) {
                Text(l, style = MaterialTheme.typography.titleLarge, color = ink)
            }
        }
        Spacer(Modifier.weight(1f)); actions()
    }
}

/** The tools. A pomegranate circle glides to the open one. */
@Composable
private fun ToolBar(ed: Editor, vertical: Boolean) {
    ed.tick
    val cs = MaterialTheme.colorScheme
    val on = if (ed.selEl() == null || ed.framing) TOOLS.indexOf(toolOf(ed.tab)) else -1
    var spot by remember { mutableIntStateOf(0) }; val at = remember { Animatable(0f) }; val shown = remember { Animatable(0f) }
    LaunchedEffect(on) {
        if (on < 0) { shown.animateTo(0f, tween(140)); return@LaunchedEffect }
        if (shown.value < .05f) at.snapTo(on.toFloat())
        spot = on; launch { shown.animateTo(1f, lively()) }; at.animateTo(on.toFloat(), lively())
    }
    val glide = Modifier.drawBehind {
        val n = TOOLS.size; val w = if (vertical) size.width else size.width / n; val h = if (vertical) size.height / n else size.height; val k = shown.value
        if (k > .01f) {
            val c = if (vertical) Offset(w / 2, h * (at.value + .5f)) else Offset(w * (at.value + .5f), h / 2); val s = Size(w * k, h * k)
            drawRoundRect(cs.primary, Offset(c.x - s.width / 2, c.y - s.height / 2), s, CornerRadius(26.dp.toPx()), alpha = k.coerceIn(0f, 1f))
        }
    }
    if (vertical) BoxWithConstraints {
        val h = ((maxHeight - 12.dp) / TOOLS.size).coerceIn(40.dp, 52.dp)
        Column(Modifier.clip(SheetShape).background(cs.surfaceContainer).verticalScroll(rememberScrollState()).padding(6.dp).then(glide)) { TOOLS.forEachIndexed { i, t -> ToolButton(t, i == on, Modifier.size(52.dp, h)) { toolClick(ed, t, true) } } }
    }
    else Row(Modifier.fillMaxWidth().padding(6.dp).then(glide)) { TOOLS.forEachIndexed { i, t -> ToolButton(t, i == on, Modifier.weight(1f).height(52.dp)) { toolClick(ed, t, false) } } }
}

@Composable
private fun ToolButton(t: Tool, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme; val src = remember { MutableInteractionSource() }
    val ink by animateColorAsState(if (on) cs.onPrimary else cs.onSurfaceVariant, label = "tool")
    Box(modifier.spot("tool:${t.label}").pressScale(src, .88f).selectable(on, src, null, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) { Icon(t.icon, t.label, Modifier.size(23.dp), tint = ink) }
}

/** The photo being carried from the tray, following the finger. */
@Composable
private fun DragGhost(ed: Editor) {
    var root by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { root = it.positionInRoot() })
    val id = ed.trayDrag
    val shown = remember { Animatable(0f) }
    LaunchedEffect(id) { if (id != null) { shown.snapTo(0f); shown.animateTo(1f, lively()) } }
    val over by animateFloatAsState(if (ed.dropHover != null) .82f else if (ed.dropOnCanvas) 1.08f else 1f, lively(), label = "over")
    val bmp = id?.let { app.kainchi.data.ImageCache.get(it) } ?: return
    val size = 96.dp; val half = with(LocalDensity.current) { size.toPx() / 2 }
    val pos = ed.dragPos - root
    Surface(shape = ControlShape, shadowElevation = 14.dp, border = BorderStroke(3.dp, Pale),
        modifier = Modifier.offset { IntOffset((pos.x - half).toInt(), (pos.y - half * 1.4f).toInt()) }.size(size)
            .graphicsLayer { val k = (.6f + .4f * shown.value) * over; scaleX = k; scaleY = k; alpha = shown.value.coerceIn(0f, 1f) }) {
        Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop)
    }
}

private fun toolClick(ed: Editor, t: Tool, wide: Boolean) {
    val shown = toolOf(ed.tab) == t && (ed.selEl() == null || ed.framing)
    if (ed.cropMode) ed.setCrop(false)
    if (shown && !wide) { if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF else { ed.select(null); ed.tab = null }; return }
    if (t.label == "Frames") { ed.openFrames(); return }
    ed.select(null); ed.tab = t.tabs[0].first; ed.sheet = Sheet.HALF
}
