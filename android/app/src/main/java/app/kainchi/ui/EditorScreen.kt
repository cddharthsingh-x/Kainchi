package app.kainchi.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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

val TOOLS = listOf(
    Triple("photo", "Photos", Icons.Rounded.PhotoLibrary), Triple("text", "Text", Icons.Rounded.TextFields),
    Triple("sticker", "Stickers", Icons.Rounded.EmojiEmotions), Triple("layout", "Layouts", Icons.Rounded.SpaceDashboard),
    Triple("bg", "Colors", Icons.Rounded.Palette), Triple("tpl", "Templates", Icons.Rounded.Dashboard), Triple("canvas", "Size", Icons.Rounded.AspectRatio),
)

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

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
        val wide = maxWidth >= 840.dp
        val screenH = maxHeight
        Column(Modifier.fillMaxSize().imePadding()) {
            EditorTopBar(ed, onHome, onPreview, onExport)
            if (wide) {
                Row(Modifier.weight(1f)) {
                    ToolRail(ed)
                    Stage(ed, onPick, Modifier.weight(1f).fillMaxHeight())
                    if (ed.tab != null || sel != null) Surface(Modifier.width(380.dp).fillMaxHeight(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(horizontal = 16.dp)) { PanelBody(ed, onPick, Modifier.weight(1f)) }
                    }
                }
            } else {
                Stage(ed, onPick, Modifier.weight(1f).fillMaxWidth())
                if (ed.tab != null || sel != null) BottomPanel(ed, onPick, screenH)
                ToolBar(ed)
            }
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
        IconButton(ed::undo, enabled = ed.canUndo) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
        IconButton(ed::redo, enabled = ed.canRedo) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
        IconButton(onPreview) { Icon(Icons.Rounded.Visibility, "Preview") }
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
            IconButton({ ed.fitView(null, all = true) }) { Icon(Icons.Rounded.FitScreen, "Fit all slides") }
        }
        val showStart = ed.p.els.isEmpty() && ed.p.bg.img == null && !ed.dragging && ed.tab == null && ed.selEl() == null
        AnimatedVisibility(showStart, Modifier.align(Alignment.Center), enter = fadeIn() + scaleIn(initialScale = .92f), exit = fadeOut() + scaleOut(targetScale = .92f)) {
            StartCard(onTemplate = { ed.tab = "tpl"; ed.sheet = Sheet.HALF }, onLayout = { ed.tab = "layout"; ed.sheet = Sheet.HALF }, onPhotos = { onPick(null) })
        }
        var hint by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(6000); hint = false }
        AnimatedVisibility(hint && !showStart, Modifier.align(Alignment.BottomCenter).padding(12.dp), exit = fadeOut()) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = .85f)) {
                Text("Drag empty space to scroll. Pinch to zoom.", Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.inverseOnSurface)
            }
        }
    }
}

@Composable
private fun StartCard(onTemplate: () -> Unit, onLayout: () -> Unit, onPhotos: () -> Unit) {
    Surface(Modifier.widthIn(max = 360.dp).padding(24.dp), shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp, shadowElevation = 8.dp) {
        Column(Modifier.padding(20.dp)) {
            Text("What are we making?", style = MaterialTheme.typography.titleLarge)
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
private fun PanelBody(ed: Editor, onPick: (String?) -> Unit, modifier: Modifier, headerMod: Modifier = Modifier, onHeaderTap: () -> Unit = {}) {
    ed.tick
    val e = ed.selEl(); val tab = ed.tab
    Box(headerMod) {
        if (e != null) PanelTitle(elTitle(e)) { ElementActions(ed, e) }
        else if (tab != null) PanelTitle(toolTitle(tab)) {
            if (tab == "bg") TextButton(ed::shuffle) { Text("Shuffle colors") }
            if (ed.sheet == Sheet.MIN) TextButton(onHeaderTap) { Text("Open") }
        }
    }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        if (e != null) ElementPanel(ed, e, onPick) else if (tab != null) ToolPanel(ed, tab, onPick)
    }
}

/** Bottom tool bar on phones. */
@Composable
private fun ToolBar(ed: Editor) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).height(76.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TOOLS.forEach { (k, l, icon) -> ToolItem(icon, l, ed.tab == k && ed.selEl() == null, Modifier.weight(1f)) { toolClick(ed, k) } }
        }
    }
}

/** Tool rail on tablets, foldables and desktop windows. */
@Composable
private fun ToolRail(ed: Editor) {
    Column(Modifier.width(88.dp).fillMaxHeight().navigationBarsPadding().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TOOLS.forEach { (k, l, icon) -> ToolItem(icon, l, ed.tab == k && ed.selEl() == null, Modifier.fillMaxWidth().height(68.dp)) { toolClick(ed, k) } }
    }
}

private fun toolClick(ed: Editor, k: String) {
    ed.select(null); if (ed.cropMode) ed.setCrop(false)
    if (ed.tab == k) { if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF else ed.tab = null }
    else { ed.tab = k; if (ed.sheet == Sheet.MIN) ed.sheet = Sheet.HALF }
}

@Composable
private fun ToolItem(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pill by animateDpAsState(if (on) 56.dp else 32.dp, label = "pill")
    Column(modifier.clip(RoundedCornerShape(16.dp)).then(Modifier.semantics { }).padding(vertical = 4.dp).clickableNoRipple(onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(pill, 32.dp).clip(CircleShape).background(if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (on) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp, fontSize = 10.5.sp), softWrap = false, color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
            modifier = Modifier.alpha(1f))
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit) = this.clickable(onClick = onClick)
