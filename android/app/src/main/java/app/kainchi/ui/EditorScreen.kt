package app.kainchi.ui

import androidx.compose.foundation.layout.offset

import androidx.compose.ui.graphics.asImageBitmap

import androidx.compose.foundation.Image

import androidx.compose.ui.layout.positionInRoot

import androidx.compose.ui.layout.onGloballyPositioned

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.AddToPhotos
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Panorama
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Slider
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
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

/** Design tools in the phone's bottom dock. Adding things lives behind the + button. */
val TOOLS = listOf(
    Triple("tpl", "Templates", Icons.Rounded.Dashboard), Triple("layout", "Layouts", Icons.Rounded.SpaceDashboard),
    Triple("trans", "Edges", Icons.Rounded.ContentCut), Triple("bg", "Colors", Icons.Rounded.Palette), Triple("canvas", "Size", Icons.Rounded.AspectRatio),
)
val ADD_TOOLS = listOf(
    Triple("photo", "Photos", Icons.Rounded.PhotoLibrary), Triple("frame", "Frames", Icons.Rounded.FilterFrames), Triple("text", "Text", Icons.Rounded.TextFields), Triple("sticker", "Stickers", Icons.Rounded.EmojiEmotions),
)
/** Everything, for the side rail on big screens. */
val RAIL_TOOLS = ADD_TOOLS + TOOLS

class ConfirmReq(val title: String, val body: String, val yes: String, val action: () -> Unit)

@Composable
fun EditorScreen(
    ed: Editor, onHome: () -> Unit, onPick: (String?) -> Unit, onPreview: () -> Unit, onExport: () -> Unit,
    confirm: ConfirmReq?, onConfirmDone: () -> Unit,
) {
    val sel = ed.selEl()
    var addOpen by remember { mutableStateOf(false) }
    BackHandler {
        when {
            ed.cropMode -> ed.setCrop(false)
            sel != null -> ed.select(null)
            ed.tab != null -> ed.tab = null
            else -> onHome()
        }
    }
    ed.onCanvasWork = { if (ed.sheet != Sheet.MIN && (ed.tab != null || ed.selEl() != null)) ed.sheet = Sheet.MIN }

    Surface(color = MaterialTheme.colorScheme.surfaceContainer, contentColor = MaterialTheme.colorScheme.onSurface) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val screenH = maxHeight
        Column(Modifier.fillMaxSize().imePadding()) {
            EditorTopBar(ed, onHome, onPreview, onExport)
            if (wide) {
                Row(Modifier.weight(1f)) {
                    ToolRail(ed)
                    Stage(ed, onPick, Modifier.weight(1f).fillMaxHeight())
                    AnimatedVisibility(ed.tab != null || sel != null, enter = expandHorizontally(spring(dampingRatio = .85f, stiffness = 380f)) + fadeIn(),
                        exit = shrinkHorizontally(spring(stiffness = 500f)) + fadeOut()) {
                        Surface(Modifier.width(380.dp).fillMaxHeight(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Column(Modifier.padding(horizontal = 16.dp)) { PanelBody(ed, onPick, Modifier.weight(1f), compact = false) }
                        }
                    }
                }
            } else {
                Stage(ed, onPick, Modifier.weight(1f).fillMaxWidth())
                AnimatedVisibility(ed.tab != null || sel != null,
                    enter = expandVertically(spring(dampingRatio = .82f, stiffness = 420f), expandFrom = Alignment.Top) + fadeIn(tween(180)),
                    exit = shrinkVertically(spring(stiffness = 600f), shrinkTowards = Alignment.Top) + fadeOut(tween(120))) {
                    BottomPanel(ed, onPick, screenH)
                }
                Dock(ed, addOpen) { addOpen = it }
            }
        }
        if (!wide) AddMenu(ed, onPick, addOpen) { addOpen = false }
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
    Row(Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onHome) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to projects") }
        Column(Modifier.weight(1f)) {
            var name by remember(ed.p.id) { mutableStateOf(ed.p.name) }
            BasicTextField(name, { name = it.take(40); ed.p.name = name; ed.save() }, singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), modifier = Modifier.semantics { contentDescription = "Project name" })
            val p = ed.p
            Text("${p.fmt.label} · ${p.n} ${if (p.n > 1) "slides" else "slide"} · ${p.fmt.w}×${p.fmt.h}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        val tight = Modifier.size(40.dp)
        val ic = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .32f))
        IconButton(ed::undo, tight, enabled = ed.canUndo, colors = ic) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
        IconButton(ed::redo, tight, enabled = ed.canRedo, colors = ic) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
        IconButton(onPreview, tight, colors = ic) { Icon(Icons.Rounded.Visibility, "Preview") }
        Spacer(Modifier.width(6.dp))
        Button(onExport, Modifier.padding(end = 8.dp)) { Text("Export") }
    }
}

@Composable
private fun Stage(ed: Editor, onPick: (String?) -> Unit, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(28.dp))) {
        CanvasView(ed, Modifier.fillMaxSize())
        ed.tick
        // slide navigation, as an expressive floating toolbar
        HorizontalFloatingToolbar(expanded = true, modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors()) {
            IconButton({ ed.fitView(maxOf(0, ed.curSlide() - 1)) }) { Icon(Icons.Rounded.ChevronLeft, "Previous slide") }
            Text("${ed.curSlide() + 1} / ${ed.p.n}", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.width(52.dp).align(Alignment.CenterVertically))
            IconButton({ ed.fitView(minOf(ed.p.n - 1, ed.curSlide() + 1)) }) { Icon(Icons.Rounded.ChevronRight, "Next slide") }
            IconButton(ed::addSlideEnd) { Icon(Icons.Rounded.Add, "Add a slide", tint = MaterialTheme.colorScheme.primary) }
            IconButton({ val s = ed.curSlide(); ed.removeSlide(s); ed.host.toast("Slide ${s + 1} deleted. Its content stayed on the canvas.") }, enabled = ed.p.n > 1) {
                Icon(Icons.Rounded.Remove, "Delete this slide")
            }
            IconButton({ ed.fitView(null, all = true) }) { Icon(Icons.Rounded.FitScreen, "Fit all slides") }
        }
        val showStart = !ed.startClosed && ed.p.els.isEmpty() && ed.p.bg.img == null && !ed.dragging && ed.tab == null && ed.selEl() == null
        AnimatedVisibility(showStart, Modifier.align(Alignment.Center), enter = fadeIn() + scaleIn(initialScale = .92f), exit = fadeOut() + scaleOut(targetScale = .92f)) {
            StartCard(onTemplate = { ed.tab = "tpl"; ed.sheet = Sheet.HALF }, onLayout = { ed.tab = "layout"; ed.sheet = Sheet.HALF }, onPhotos = { onPick(null) }, onClose = { ed.startClosed = true })
        }
        var hint by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(6000); hint = false }
        val sel = ed.selEl(); val photo = ed.adjustable(sel)
        AnimatedVisibility(hint && !showStart && !photo, Modifier.align(Alignment.BottomCenter).padding(12.dp), exit = fadeOut()) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = .85f)) {
                Text("Drag empty space to scroll. Pinch to zoom.", Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.inverseOnSurface)
            }
        }
        // zooming and moving a photo inside its frame
        AnimatedVisibility(photo && !ed.cropMode && !ed.dragging, Modifier.align(Alignment.BottomCenter).padding(12.dp), enter = fadeIn() + scaleIn(initialScale = .9f), exit = fadeOut()) {
            FilledTonalButton({ ed.setCrop(true) }) { Icon(Icons.Rounded.Crop, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Zoom and move photo") }
        }
        AnimatedVisibility(photo && ed.cropMode, Modifier.align(Alignment.BottomCenter).padding(12.dp), enter = fadeIn() + scaleIn(initialScale = .9f), exit = fadeOut()) {
            if (sel != null) AdjustBar(ed, sel)
        }
    }
}

/** Shown on the canvas while a photo is being adjusted. Nothing here changes the frame. */
@Composable
private fun AdjustBar(ed: Editor, e: app.kainchi.model.El) {
    ed.tick
    Surface(Modifier.widthIn(max = 440.dp).fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 8.dp) {
        Column(Modifier.padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 6.dp)) {
            Text("Drag to move, pinch to zoom. The frame stays put.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Slider(e.cz.coerceIn(1f, 6f), { z -> ed.edit(true) { ed.zoomPhoto(e, z) } }, Modifier.weight(1f).semantics { contentDescription = "Photo zoom" },
                    onValueChangeFinished = ed::commit, valueRange = 1f..6f)
                TextButton({ ed.edit { e.cz = 1f; e.cx = 0f; e.cy = 0f } }, enabled = e.cz != 1f || e.cx != 0f || e.cy != 0f) { Text("Reset") }
                Button({ ed.setCrop(false) }) { Text("Done") }
            }
        }
    }
}

@Composable
private fun StartCard(onTemplate: () -> Unit, onLayout: () -> Unit, onPhotos: () -> Unit, onClose: () -> Unit) {
    Surface(Modifier.widthIn(max = 360.dp).padding(24.dp), shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp, shadowElevation = 8.dp) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("What are we making?", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClose, Modifier.offset(x = 10.dp)) { Icon(Icons.Rounded.Close, "Close and start from scratch") }
            }
            Text("Pick a starting point. You can change everything later.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            StartOption(Icons.Rounded.AutoAwesome, MaterialShapes.Cookie9Sided, "Use a template", "Ready-made designs, just add photos", onTemplate)
            StartOption(Icons.Rounded.SpaceDashboard, MaterialShapes.Clover4Leaf, "Pick a collage layout", "Frames across one or all slides", onLayout)
            StartOption(Icons.Rounded.PhotoLibrary, MaterialShapes.Sunny, "Add photos", "Drop them in and arrange freely", onPhotos)
        }
    }
}

@Composable
private fun StartOption(icon: ImageVector, shape: androidx.graphics.shapes.RoundedPolygon, title: String, sub: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(shape.toShape()).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column { Text(title, style = MaterialTheme.typography.titleSmall); Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
        Modifier.fillMaxWidth().height(h), shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow, shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            val dragMod = Modifier.draggable(drag, Orientation.Vertical, onDragStopped = { v ->
                val cur = with(density) { dragPx.toDp() }; dragPx = Float.NaN
                ed.sheet = when {
                    cur < target(Sheet.HALF) * .6f || (v > 600 && cur < target(Sheet.HALF)) -> Sheet.MIN
                    cur > (target(Sheet.HALF) + target(Sheet.FULL)) / 2 -> Sheet.FULL
                    else -> Sheet.HALF
                }
            })
            Box(Modifier.fillMaxWidth().height(20.dp).then(dragMod), contentAlignment = Alignment.Center) {
                Box(Modifier.size(36.dp, 4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .4f))
                    .semantics { contentDescription = if (ed.sheet == Sheet.MIN) "Expand panel" else "Minimize panel" })
            }
            PanelBody(ed, onPick, Modifier.weight(1f), headerMod = dragMod, onHeaderTap = { ed.sheet = if (ed.sheet == Sheet.MIN) Sheet.HALF else ed.sheet })
        }
    }
}

@Composable
private fun PanelBody(ed: Editor, onPick: (String?) -> Unit, modifier: Modifier, headerMod: Modifier = Modifier, onHeaderTap: () -> Unit = {}, compact: Boolean = true) {
    ed.tick
    // switching tools or items slides the new panel in
    AnimatedContent(ed.sel ?: ("tab:" + ed.tab), modifier, transitionSpec = {
        (fadeIn(tween(220, delayMillis = 60)) + slideInHorizontally(spring(dampingRatio = .85f, stiffness = 500f)) { it / 8 }) togetherWith
            fadeOut(tween(90)) using SizeTransform(clip = false)
    }, label = "panel") { key ->
        val e = ed.p.els.find { it.id == key }; val tab = if (key.startsWith("tab:")) key.removePrefix("tab:").takeIf { it != "null" } else null
        Column {
            Box(headerMod) {
                if (e != null) PanelTitle(elTitle(e)) {
                    if (!compact) ElementActions(ed, e)
                    else if (ed.sheet == Sheet.MIN) TextButton(onHeaderTap) { Text("Edit") }
                }
                else if (tab != null) PanelTitle(toolTitle(tab)) {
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

/**
 * The phone's bottom dock: a floating pill of design tools. When something on the canvas is selected
 * it turns into that item's quick actions. The + button beside it adds photos, text, stickers and slides.
 */
@Composable
private fun Dock(ed: Editor, addOpen: Boolean, onAdd: (Boolean) -> Unit) {
    ed.tick
    val sel = ed.selEl()
    Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).height(84.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
        AnimatedContent(sel != null, transitionSpec = {
            (slideInVertically(spring(dampingRatio = .7f, stiffness = 520f)) { it } + fadeIn(tween(160))) togetherWith
                (slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(120))) using SizeTransform(clip = false)
        }, label = "dock") { editing ->
            val e = ed.selEl()
            if (editing && e != null) DockPill(Modifier.fillMaxWidth()) {
                DockItem(Icons.Rounded.ContentCopy, "Copy", false, Modifier.weight(1f), onClick = ed::dup)
                DockItem(Icons.Rounded.FlipToFront, "Forward", false, Modifier.weight(1f)) { ed.layer(1) }
                DockItem(Icons.Rounded.FlipToBack, "Back", false, Modifier.weight(1f)) { ed.layer(-1) }
                DockItem(if (e.lock) Icons.Rounded.Lock else Icons.Rounded.LockOpen, if (e.lock) "Locked" else "Lock", e.lock, Modifier.weight(1f)) { ed.edit { e.lock = !e.lock } }
                DockItem(Icons.Rounded.DeleteOutline, "Delete", false, Modifier.weight(1f), tint = MaterialTheme.colorScheme.error, onClick = ed::del)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    FilledIconButton({ ed.select(null) }, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.Check, "Done") }
                }
            } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                DockPill(Modifier.weight(1f)) {
                    TOOLS.forEach { (k, l, icon) -> DockItem(icon, l, ed.tab == k && ed.selEl() == null, Modifier.weight(1f)) { toolClick(ed, k) } }
                }
                Spacer(Modifier.width(10.dp))
                // the + lives in the dock row, so it leaves together with the tools when an item is selected
                ToggleFloatingActionButton(checked = addOpen, onCheckedChange = onAdd, modifier = Modifier.semantics { contentDescription = if (addOpen) "Close add menu" else "Add" }) {
                    val icon = if (checkedProgress > .5f) Icons.Rounded.Close else Icons.Rounded.Add
                    Icon(icon, null, Modifier.animateIcon({ checkedProgress }))
                }
            }
        }
    }
}

@Composable
private fun DockPill(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Surface(modifier.height(68.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest, shadowElevation = 8.dp, tonalElevation = 2.dp) {
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
private fun DockItem(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, tint: Color? = null, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pillW by animateDpAsState(if (on) 52.dp else 36.dp, spring(dampingRatio = .55f, stiffness = 600f), label = "pill")
    val pillC by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else Color.Transparent, label = "pillc")
    val iconC by animateColorAsState(tint ?: if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, label = "iconc")
    val bounce by animateFloatAsState(if (on) 1.08f else 1f, spring(dampingRatio = .35f, stiffness = 500f), label = "bounce")
    Column(modifier.height(60.dp).clip(RoundedCornerShape(20.dp)).clickable(src, indication = null, onClick = onClick).pressScale(src, .88f)
        .semantics(mergeDescendants = true) { selected = on },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(pillW, 32.dp).graphicsLayer { scaleX = bounce; scaleY = bounce }.clip(CircleShape).background(pillC), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = iconC, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium),
            softWrap = false, maxLines = 1, color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The + button: opens a small menu to add photos, text, stickers or a slide. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.AddMenu(ed: Editor, onPick: (String?) -> Unit, open: Boolean, onClose: () -> Unit) {
    if (open && ed.selEl() != null) onClose()
    BackHandler(open) { onClose() }
    AnimatedVisibility(open, Modifier.matchParentSize(), enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .4f)).clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose))
    }
    val items = listOf(
        Triple(Icons.Rounded.PhotoLibrary, "Photos") { openPhotos(ed, onPick) },
        Triple(Icons.Rounded.Panorama, "Panorama photo") { onPick("pano") },
        Triple(Icons.Rounded.FilterFrames, "Frame") { openTool(ed, "frame") },
        Triple(Icons.Rounded.TextFields, "Text") { openTool(ed, "text") },
        Triple(Icons.Rounded.EmojiEmotions, "Stickers") { openTool(ed, "sticker") },
        Triple(Icons.Rounded.AddToPhotos, "Slide") { ed.addSlideEnd() },
    )
    Column(Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.navigationBars).padding(end = 12.dp, bottom = 90.dp),
        horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEachIndexed { i, (icon, label, act) ->
            val order = items.size - 1 - i // nearest the button comes first
            AnimatedVisibility(open,
                enter = fadeIn(tween(160, delayMillis = order * 35)) + slideInVertically(spring(dampingRatio = .7f, stiffness = 520f)) { it / 2 } +
                    scaleIn(initialScale = .8f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
                exit = fadeOut(tween(100)) + scaleOut(targetScale = .9f)) {
                val src = remember { MutableInteractionSource() }
                Surface(onClick = { onClose(); act() }, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shadowElevation = 6.dp, interactionSource = src, modifier = Modifier.pressScale(src)) {
                    Row(Modifier.height(56.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null); Spacer(Modifier.width(12.dp)); Text(label, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

/** Photos opens your tray and bucket; with nothing in either it goes straight to the picker. */
private fun openPhotos(ed: Editor, onPick: (String?) -> Unit) { if (ed.trayPhotos().isEmpty() && ed.host.bucket.value.isEmpty()) onPick(null) else openTool(ed, "photo") }

private fun openTool(ed: Editor, k: String) { ed.select(null); if (ed.cropMode) ed.setCrop(false); ed.tab = k; if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF }

/** The photo being carried from the tray, following the finger. It tilts and grows once it is over the canvas. */
@Composable
private fun DragGhost(ed: Editor) {
    var root by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { root = it.positionInRoot() })
    val id = ed.trayDrag
    val shown = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(id) { if (id != null) { shown.snapTo(0f); shown.animateTo(1f, spring(dampingRatio = .5f, stiffness = 500f)) } }
    val over by animateFloatAsState(if (ed.dropHover != null) .82f else if (ed.dropOnCanvas) 1.08f else 1f, spring(dampingRatio = .55f, stiffness = 600f), label = "over")
    val bmp = id?.let { app.kainchi.data.ImageCache.get(it) } ?: return
    val size = 96.dp; val half = with(LocalDensity.current) { size.toPx() / 2 }
    val pos = ed.dragPos - root
    Surface(shape = RoundedCornerShape(18.dp), shadowElevation = 14.dp, border = androidx.compose.foundation.BorderStroke(3.dp, Color.White),
        modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset((pos.x - half).toInt(), (pos.y - half * 1.4f).toInt()) }.size(size)
            .graphicsLayer { val k = (.6f + .4f * shown.value) * over; scaleX = k; scaleY = k; rotationZ = -6f * shown.value; alpha = shown.value.coerceIn(0f, 1f) }) {
        Image(bmp.asImageBitmap(), null, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    }
}

/** Tool rail on tablets, foldables and desktop windows. */
@Composable
private fun ToolRail(ed: Editor) {
    Column(Modifier.width(88.dp).fillMaxHeight().navigationBarsPadding().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RAIL_TOOLS.forEach { (k, l, icon) -> DockItem(icon, l, ed.tab == k && ed.selEl() == null, Modifier.fillMaxWidth().height(64.dp)) { toolClick(ed, k) } }
    }
}

private fun toolClick(ed: Editor, k: String) {
    ed.select(null); if (ed.cropMode) ed.setCrop(false)
    if (ed.tab == k) { if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF else ed.tab = null }
    else { ed.tab = k; if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF }
}
