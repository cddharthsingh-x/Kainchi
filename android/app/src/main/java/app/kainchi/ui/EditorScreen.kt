package app.kainchi.ui

import androidx.compose.foundation.layout.offset

import androidx.compose.ui.graphics.asImageBitmap

import androidx.compose.foundation.Image

import androidx.compose.ui.layout.positionInRoot

import androidx.compose.ui.layout.onGloballyPositioned

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kainchi.editor.Editor
import app.kainchi.editor.Sheet
import kotlinx.coroutines.delay

/** What the dock offers. A tool with several tabs keeps related things one tap apart. */
class Tool(val label: String, val icon: ImageVector, vararg val tabs: Pair<String, String>)
val TOOLS = listOf(
    Tool("Photos", Icons.Outlined.PhotoLibrary, "photo" to "Photos", "frame" to "Frames"),
    Tool("Layout", Icons.Outlined.SpaceDashboard, "tpl" to "Templates", "layout" to "Grids", "canvas" to "Size"),
    Tool("Text", Icons.Outlined.TextFields, "text" to "Text"),
    Tool("Stickers", Icons.Outlined.EmojiEmotions, "sticker" to "Stickers"),
    Tool("Edges", Icons.Outlined.ContentCut, "trans" to "Edges"),
    Tool("Backdrop", Icons.Outlined.Palette, "bg" to "Backdrop"),
)
private fun toolOf(tab: String?) = TOOLS.find { t -> t.tabs.any { it.first == tab } }

class ConfirmReq(val title: String, val body: String, val yes: String, val action: () -> Unit)

@Composable
fun EditorScreen(
    ed: Editor, onHome: () -> Unit, onPick: (String?) -> Unit, onPreview: () -> Unit, onExport: () -> Unit,
    confirm: ConfirmReq?, onConfirmDone: () -> Unit,
) {
    val sel = ed.selEl()
    BackHandler {
        when {
            ed.cropMode -> ed.setCrop(false)
            sel != null -> ed.select(null)
            ed.tab != null -> ed.tab = null
            else -> onHome()
        }
    }
    ed.onCanvasWork = { if (ed.sheet != Sheet.MIN && (ed.tab != null || ed.selEl() != null)) ed.sheet = Sheet.MIN }

    Surface(color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val screenH = maxHeight
        Column(Modifier.fillMaxSize().imePadding()) {
            EditorTopBar(ed, onHome, onPreview, onExport)
            if (wide) {
                Row(Modifier.weight(1f)) {
                    ToolRail(ed)
                    Column(Modifier.weight(1f).fillMaxHeight()) { Stage(ed, onPick, Modifier.weight(1f).fillMaxWidth()); SlideRail(ed, Modifier.navigationBarsPadding()) }
                    AnimatedVisibility(ed.tab != null || sel != null, enter = expandHorizontally(tween(220)) + fadeIn(),
                        exit = shrinkHorizontally(tween(160)) + fadeOut()) {
                        Surface(Modifier.width(380.dp).fillMaxHeight(), color = MaterialTheme.colorScheme.surface) {
                            Column(Modifier.padding(horizontal = 16.dp)) { PanelBody(ed, onPick, Modifier.weight(1f), compact = false) }
                        }
                    }
                }
            } else {
                Stage(ed, onPick, Modifier.weight(1f).fillMaxWidth())
                SlideRail(ed)
                AnimatedVisibility(ed.tab != null || sel != null,
                    enter = expandVertically(tween(220), expandFrom = Alignment.Top) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160), shrinkTowards = Alignment.Top) + fadeOut(tween(120))) {
                    BottomPanel(ed, onPick, screenH)
                }
                Dock(ed)
            }
        }
        DragGhost(ed)
    }
    }
    confirm?.let { c ->
        AlertDialog(onDismissRequest = onConfirmDone, title = { Text(c.title) }, text = { Text(c.body) },
            confirmButton = { Button({ onConfirmDone(); c.action() }) { Text(c.yes) } },
            dismissButton = { TextButton(onConfirmDone) { Text("Cancel") } })
    }
}

@Composable
private fun EditorTopBar(ed: Editor, onHome: () -> Unit, onPreview: () -> Unit, onExport: () -> Unit) {
    ed.tick
    Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onHome) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to projects") }
        var name by remember(ed.p.id) { mutableStateOf(ed.p.name) }
        BasicTextField(name, { name = it.take(40); ed.p.name = name; ed.save() }, singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), modifier = Modifier.weight(1f).semantics { contentDescription = "Project name" })
        val tight = Modifier.size(44.dp)
        val ic = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .32f))
        IconButton(ed::undo, tight, enabled = ed.canUndo, colors = ic) { Icon(Icons.AutoMirrored.Outlined.Undo, "Undo") }
        IconButton(ed::redo, tight, enabled = ed.canRedo, colors = ic) { Icon(Icons.AutoMirrored.Outlined.Redo, "Redo") }
        IconButton(onPreview, tight, colors = ic) { Icon(Icons.Outlined.Visibility, "Preview") }
        Spacer(Modifier.width(4.dp))
        Button(onExport, Modifier.padding(end = 8.dp)) { Text("Export") }
    }
}

@Composable
private fun Stage(ed: Editor, onPick: (String?) -> Unit, modifier: Modifier) {
    Box(modifier.clipToBounds()) {
        CanvasView(ed, Modifier.fillMaxSize())
        ed.tick
        val showStart = !ed.startClosed && ed.p.els.isEmpty() && ed.p.bg.img == null && !ed.dragging && ed.tab == null && ed.selEl() == null
        AnimatedVisibility(showStart, Modifier.align(Alignment.Center), enter = fadeIn(tween(160)), exit = fadeOut(tween(100))) {
            StartCard(onTemplate = { ed.tab = "tpl"; ed.sheet = Sheet.HALF }, onLayout = { ed.tab = "layout"; ed.sheet = Sheet.HALF }, onPhotos = { onPick(null) }, onClose = { ed.startClosed = true })
        }
        var hint by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(6000); hint = false }
        val sel = ed.selEl(); val photo = ed.adjustable(sel)
        AnimatedVisibility(hint && !showStart && ed.tab == null && sel == null, Modifier.align(Alignment.BottomCenter).padding(12.dp), exit = fadeOut()) {
            Surface(shape = ControlShape, color = MaterialTheme.colorScheme.inverseSurface) {
                Text("Drag empty space to scroll. Pinch to zoom.", Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.inverseOnSurface)
            }
        }
        // zooming and moving a photo inside its frame
        AnimatedVisibility(photo && !ed.cropMode && !ed.dragging, Modifier.align(Alignment.BottomCenter).padding(12.dp), enter = fadeIn(tween(160)), exit = fadeOut(tween(100))) {
            Button({ ed.setCrop(true) }) { Icon(Icons.Outlined.Crop, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Zoom and move photo") }
        }
        AnimatedVisibility(photo && ed.cropMode, Modifier.align(Alignment.BottomCenter).padding(12.dp), enter = fadeIn(tween(160)), exit = fadeOut(tween(100))) {
            if (sel != null) AdjustBar(ed, sel)
        }
    }
}

/** Shown on the canvas while a photo is being adjusted. Nothing here changes the frame. */
@Composable
private fun AdjustBar(ed: Editor, e: app.kainchi.model.El) {
    ed.tick
    Surface(Modifier.widthIn(max = 440.dp).fillMaxWidth(), shape = SheetShape, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 6.dp)) {
            Text("Drag to move, pinch to zoom. The frame stays put.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThinSlider(e.cz.coerceIn(1f, 6f), 1f..6f, { z -> ed.edit(true) { ed.zoomPhoto(e, z) } }, ed::commit, Modifier.weight(1f).semantics { contentDescription = "Photo zoom" })
                TextButton({ ed.edit { e.cz = 1f; e.cx = 0f; e.cy = 0f } }, enabled = e.cz != 1f || e.cx != 0f || e.cy != 0f) { Text("Reset") }
                Button({ ed.setCrop(false) }) { Text("Done") }
            }
        }
    }
}

/** On an empty canvas: three ways to begin, photos first. */
@Composable
private fun StartCard(onTemplate: () -> Unit, onLayout: () -> Unit, onPhotos: () -> Unit, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(Modifier.widthIn(max = 360.dp).padding(24.dp), shape = SheetShape, color = cs.surface) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Start with", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClose, Modifier.offset(x = 12.dp)) { Icon(Icons.Outlined.Close, "Close and start from scratch", tint = cs.onSurfaceVariant) }
            }
            StartOption(Icons.Outlined.PhotoLibrary, "Your photos", "Choose them, then place them", onPhotos)
            HorizontalDivider(color = cs.outlineVariant)
            StartOption(Icons.Outlined.Dashboard, "A template", "A finished design to fill", onTemplate)
            HorizontalDivider(color = cs.outlineVariant)
            StartOption(Icons.Outlined.SpaceDashboard, "A photo grid", "On one slide or across them all", onLayout)
        }
    }
}

@Composable
private fun StartOption(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(ThumbShape).clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(16.dp))
        Column { Text(title, style = MaterialTheme.typography.titleMedium); Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** The slides, under the canvas: tap a number to go there, add one at the end, or take the current one away. */
@Composable
private fun SlideRail(ed: Editor, modifier: Modifier = Modifier) {
    ed.tick
    val cs = MaterialTheme.colorScheme; val cur = ed.curSlide(); val n = ed.p.n
    val list = rememberLazyListState()
    LaunchedEffect(cur, n) { list.animateScrollToItem(maxOf(0, cur - 2)) }
    Row(modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ ed.fitView(null, all = true) }) { Icon(Icons.Outlined.FitScreen, "Fit all slides", Modifier.size(20.dp), tint = cs.onSurfaceVariant) }
        LazyRow(Modifier.weight(1f), list, horizontalArrangement = Arrangement.Center) {
            items(n) { i ->
                val on = i == cur
                Box(Modifier.size(38.dp, 44.dp).clip(ThumbShape).selectable(on, role = Role.Tab) { ed.fitView(i) }.semantics { contentDescription = "Slide ${i + 1}" }, contentAlignment = Alignment.Center) {
                    // sits between two cuts, like the slide itself
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = if (on) cs.onSurface else cs.onSurfaceVariant, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                    if (on) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).size(16.dp, 2.dp).background(cs.onSurface))
                }
            }
            item { IconButton(ed::addSlideEnd, Modifier.size(44.dp), enabled = n < 20) { Icon(Icons.Outlined.Add, "Add a slide", Modifier.size(20.dp)) } }
        }
        IconButton({ val s = ed.curSlide(); ed.removeSlide(s); ed.host.toast("Slide ${s + 1} deleted. Its content stayed on the canvas.") }, enabled = n > 1) {
            Icon(Icons.Outlined.Remove, "Delete this slide", Modifier.size(20.dp), tint = if (n > 1) cs.onSurfaceVariant else cs.outlineVariant)
        }
    }
}

/** The panel for the open tool or the selected element. Drag its handle between small, half and tall. */
@Composable
private fun BottomPanel(ed: Editor, onPick: (String?) -> Unit, screenH: Dp) {
    val density = LocalDensity.current
    val minH = 76.dp
    fun target(s: Sheet): Dp = when (s) {
        Sheet.MIN -> minH
        Sheet.HALF -> minOf(screenH * .46f, screenH - 260.dp).coerceAtLeast(minH)
        Sheet.FULL -> minOf(screenH * .80f, screenH - 200.dp).coerceAtLeast(minH)
    }
    var dragPx by remember { mutableFloatStateOf(Float.NaN) }
    val animated by animateDpAsState(target(ed.sheet), label = "sheet")
    val h = if (dragPx.isNaN()) animated else with(density) { dragPx.toDp() }.coerceIn(minH, target(Sheet.FULL))
    val drag = rememberDraggableState { d -> dragPx = (if (dragPx.isNaN()) with(density) { animated.toPx() } else dragPx) - d }
    Surface(
        Modifier.fillMaxWidth().height(h), color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.padding(horizontal = 16.dp)) {
            val dragMod = Modifier.draggable(drag, Orientation.Vertical, onDragStopped = { v ->
                val cur = with(density) { dragPx.toDp() }; dragPx = Float.NaN
                ed.sheet = when {
                    cur < target(Sheet.HALF) * .6f || (v > 600 && cur < target(Sheet.HALF)) -> Sheet.MIN
                    cur > (target(Sheet.HALF) + target(Sheet.FULL)) / 2 -> Sheet.FULL
                    else -> Sheet.HALF
                }
            })
            Box(dragMod) { SheetHandle(Modifier.semantics { contentDescription = if (ed.sheet == Sheet.MIN) "Expand panel" else "Minimize panel" }) }
            PanelBody(ed, onPick, Modifier.weight(1f), headerMod = dragMod, onHeaderTap = { ed.sheet = if (ed.sheet == Sheet.MIN) Sheet.HALF else ed.sheet })
            }
        }
    }
}

@Composable
private fun PanelBody(ed: Editor, onPick: (String?) -> Unit, modifier: Modifier, headerMod: Modifier = Modifier, onHeaderTap: () -> Unit = {}, compact: Boolean = true) {
    ed.tick
    AnimatedContent(ed.sel ?: ("tab:" + ed.tab), modifier, transitionSpec = {
        fadeIn(tween(160, delayMillis = 40)) togetherWith fadeOut(tween(80)) using SizeTransform(clip = false)
    }, label = "panel") { key ->
        val e = ed.p.els.find { it.id == key }; val tab = if (key.startsWith("tab:")) key.removePrefix("tab:").takeIf { it != "null" } else null
        Column {
            Box(headerMod) {
                if (e != null) PanelTitle(elTitle(e)) {
                    if (!compact) ElementActions(ed, e)
                    else if (ed.sheet == Sheet.MIN) TextButton(onHeaderTap) { Text("Edit") }
                }
                else if (tab != null) PanelTabs(toolOf(tab), tab, { ed.tab = it; onHeaderTap() }) {
                    if (tab == "bg") TextButton(ed::shuffle) { Text("Shuffle colors") }
                    if (ed.sheet == Sheet.MIN) TextButton(onHeaderTap) { Text("Open") }
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                if (e != null) ElementPanel(ed, e, onPick) else if (tab != null) ToolPanel(ed, tab, onPick)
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
            Box(Modifier.height(48.dp).selectable(k == tab, remember { MutableInteractionSource() }, null, role = Role.Tab) { onTab(k) }.padding(end = 20.dp), contentAlignment = Alignment.CenterStart) {
                Text(l, style = MaterialTheme.typography.titleLarge, color = if (k == tab) cs.onSurface else cs.onSurfaceVariant.copy(alpha = .8f), fontWeight = if (k == tab) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
        Spacer(Modifier.weight(1f)); actions()
    }
}

/** The phone's bottom dock. With something on the canvas selected, it turns into that item's quick actions. */
@Composable
private fun Dock(ed: Editor) {
    ed.tick
    val sel = ed.selEl(); val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(cs.surface)) {
        HorizontalDivider(color = cs.outlineVariant)
        AnimatedContent(sel != null, Modifier.windowInsetsPadding(WindowInsets.navigationBars), transitionSpec = { fadeIn(tween(160, 40)) togetherWith fadeOut(tween(80)) }, label = "dock") { editing ->
            val e = ed.selEl()
            Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (editing && e != null) {
                    DockItem(Icons.Outlined.ContentCopy, "Copy", false, Modifier.weight(1f), onClick = ed::dup)
                    DockItem(Icons.Outlined.FlipToFront, "Forward", false, Modifier.weight(1f)) { ed.layer(1) }
                    DockItem(Icons.Outlined.FlipToBack, "Back", false, Modifier.weight(1f)) { ed.layer(-1) }
                    DockItem(if (e.lock) Icons.Outlined.Lock else Icons.Outlined.LockOpen, if (e.lock) "Locked" else "Lock", e.lock, Modifier.weight(1f)) { ed.edit { e.lock = !e.lock } }
                    DockItem(Icons.Outlined.DeleteOutline, "Delete", false, Modifier.weight(1f), onClick = ed::del)
                    // while a photo is being moved, the bar on the canvas has the one Done
                    if (ed.cropMode) Spacer(Modifier.weight(1f)) else DockItem(Icons.Outlined.Check, "Done", false, Modifier.weight(1f)) { ed.select(null) }
                } else TOOLS.forEach { t -> DockItem(t.icon, t.label, toolOf(ed.tab) == t && ed.selEl() == null, Modifier.weight(1f)) { toolClick(ed, t) } }
            }
        }
    }
}

@Composable
private fun DockItem(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (on) cs.secondaryContainer else Color.Transparent, tween(120), label = "dock item")
    val ink = if (on) cs.onSecondaryContainer else cs.onSurfaceVariant
    Column(modifier.height(56.dp).clip(ControlShape).background(bg).clickable(onClick = onClick).semantics(mergeDescendants = true) { selected = on },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, softWrap = false, maxLines = 1, color = ink, modifier = Modifier.padding(top = 4.dp))
    }
}

/** The photo being carried from the tray, following the finger. */
@Composable
private fun DragGhost(ed: Editor) {
    var root by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { root = it.positionInRoot() })
    val id = ed.trayDrag
    val shown = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(id) { if (id != null) { shown.snapTo(0f); shown.animateTo(1f, tween(140)) } }
    val over by animateFloatAsState(if (ed.dropHover != null) .82f else if (ed.dropOnCanvas) 1.08f else 1f, tween(140), label = "over")
    val bmp = id?.let { app.kainchi.data.ImageCache.get(it) } ?: return
    val size = 96.dp; val half = with(LocalDensity.current) { size.toPx() / 2 }
    val pos = ed.dragPos - root
    Surface(shape = ThumbShape, shadowElevation = 10.dp, border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFEFEFD)),
        modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset((pos.x - half).toInt(), (pos.y - half * 1.4f).toInt()) }.size(size)
            .graphicsLayer { val k = (.6f + .4f * shown.value) * over; scaleX = k; scaleY = k; alpha = shown.value.coerceIn(0f, 1f) }) {
        Image(bmp.asImageBitmap(), null, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    }
}

/** Tool rail on tablets, foldables and desktop windows. */
@Composable
private fun ToolRail(ed: Editor) {
    Column(Modifier.width(88.dp).fillMaxHeight().navigationBarsPadding().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TOOLS.forEach { t -> DockItem(t.icon, t.label, toolOf(ed.tab) == t && ed.selEl() == null, Modifier.fillMaxWidth().padding(horizontal = 8.dp)) { toolClick(ed, t) } }
    }
}

private fun toolClick(ed: Editor, t: Tool) {
    ed.select(null); if (ed.cropMode) ed.setCrop(false)
    if (toolOf(ed.tab) == t) { if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF else ed.tab = null }
    else { ed.tab = t.tabs[0].first; if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF }
}
