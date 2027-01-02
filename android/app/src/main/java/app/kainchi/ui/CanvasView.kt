package app.kainchi.ui

import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.graphicsLayer
import android.graphics.DashPathEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import app.kainchi.editor.Editor
import app.kainchi.render.Ph
import app.kainchi.render.Render
import app.kainchi.render.withAlpha

/** The editing canvas: the whole strip of slides, seams, guides and the selection. */
@Composable
fun CanvasView(ed: Editor, modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    val cs = MaterialTheme.colorScheme
    val stage = cs.surface.toArgb(); val tileFill = cs.surfaceContainer.toArgb(); val ink = cs.onSurface.toArgb(); val mute = cs.onSurfaceVariant.toArgb()
    val cut = cs.primary.toArgb(); val halo = cs.onPrimary.toArgb(); val shade = Shade.toArgb(); val white = 0xfffff3f1.toInt(); val dark = 0xff3b0a18.toInt()
    val uiFont = app.kainchi.render.Fonts.typeface(Look.letters.ui, 600, false)

    // new items settle in, and fits glide instead of jumping
    val popMs = remember { Animatable(1e4f) }
    val selA = remember { Animatable(1f) }
    val viewA = remember { Animatable(1f) }
    LaunchedEffect(ed.popSeq) { if (ed.popSeq > 0) { popMs.snapTo(0f); popMs.animateTo(1100f, tween(1100, easing = LinearEasing)); popMs.snapTo(1e4f) } }
    LaunchedEffect(ed.sel) { if (ed.sel != null) { selA.snapTo(0f); selA.animateTo(1f, touch()) } }
    LaunchedEffect(ed.viewSeq) { if (ed.viewSeq > 0) { viewA.snapTo(0f); viewA.animateTo(1f, lively()) } }

    Canvas(
        modifier.spot("stage").graphicsLayer { alpha = ed.veil }
            .onSizeChanged { ed.setStage(it.width.toFloat(), it.height.toFloat(), density) }
            .onGloballyPositioned { ed.stageOrigin = it.positionInRoot() }
            .semantics { contentDescription = "canvas" }
            .pointerInput(ed) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    if (first.isConsumed) return@awaitEachGesture // the tutorial keeps fingers off for now
                    ed.pointerDown(first.id.value, first.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        for (c in ev.changes) {
                            if (c.isConsumed && c.pressed && !c.previousPressed) continue
                            when {
                                c.pressed && !c.previousPressed -> ed.pointerDown(c.id.value, c.position)
                                !c.pressed && c.previousPressed -> ed.pointerUp(c.id.value)
                                c.pressed && c.position != c.previousPosition -> ed.pointerMove(c.id.value, c.position)
                            }
                            c.consume()
                        }
                        if (ev.type == PointerEventType.Exit && ev.changes.none { it.pressed }) break
                        if (ev.changes.none { it.pressed }) break
                    }
                }
            }
    ) {
        ed.tick // redraw on every change
        val vt = viewA.value; val pop = popMs.value; val sv = selA.value
        drawIntoCanvas { cc ->
            val c = cc.nativeCanvas; val p = ed.p
            val z = ed.vz0 + (ed.z - ed.vz0) * vt; val ox = ed.vox0 + (ed.ox - ed.vox0) * vt; val oy = ed.voy0 + (ed.oy - ed.voy0) * vt
            val px = density / z
            c.drawColor(stage)
            c.save(); c.translate(ox, oy); c.scale(z, z)
            c.drawRect(0f, 0f, p.TW, p.H, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1; setShadowLayer(10 * px, 0f, 5 * px, withAlpha(shade, if (Look.paper.light) .26f else .5f)) })
            c.save(); c.clipRect(0f, 0f, p.TW, p.H)
            Render.drawBg(c, p, p.TW, p.H, ed.images)
            for (e in p.els) {
                val i = if (pop < 1100f) ed.popIds[e.id] else null
                if (i == null) { Render.drawEl(c, e, Ph.PLACEHOLDER, ed.images); continue }
                val t = pop - minOf(i * ed.popGap, 360f); if (t <= 0) continue
                val k = ed.popFrom + (1 - ed.popFrom) * springAt(t)
                c.save(); c.scale(k, k, e.x + e.w / 2, e.y + e.h / 2); Render.drawEl(c, e, Ph.PLACEHOLDER, ed.images); c.restore()
            }
            c.restore()
            // anything spilling past the edges shows faintly
            c.save(); c.clipOutRect(0f, 0f, p.TW, p.H)
            c.saveLayerAlpha(-p.TW, -p.H * 2, p.TW * 3, p.H * 3, 64)
            for (e in p.els) Render.drawEl(c, e, Ph.PLACEHOLDER, ed.images)
            c.restore(); c.restore()

            // "Add slide" tile after the last slide
            if (p.n < 20) {
                val r = ed.addTile()
                val tile = RectF(r.x, r.y, r.x + r.w, r.y + r.h)
                val round = minOf(r.w * .16f, 24 * px); c.drawRoundRect(tile, round, round, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tileFill })
                val cx = r.x + r.w / 2; val cy = r.y + r.h / 2 - 8 * px; val k = minOf(12 * px, r.w * .12f)
                val plus = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = 1.75f * px; strokeCap = Paint.Cap.ROUND }
                c.drawLine(cx - k, cy, cx + k, cy, plus); c.drawLine(cx, cy - k, cx, cy + k, plus)
                c.drawText("Add slide", cx, cy + k + 20 * px, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mute; textSize = minOf(13 * px, r.w * .19f); textAlign = Paint.Align.CENTER; typeface = uiFont })
            }
            // the cuts: a dashed line that reads on any photo
            val dash = DashPathEffect(floatArrayOf(5 * px, 5 * px), 0f)
            for (i in 1 until p.n) for ((o, col) in listOf(.8f * px to withAlpha(0x140409, .28f), 0f to 0xfffffaf8.toInt()))
                c.drawLine(i * p.W + o, 0f, i * p.W + o, p.H, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.STROKE; strokeWidth = 1.25f * px; pathEffect = dash })
            // snapping guides
            val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cut; strokeWidth = 1.5f * px }
            for (g in ed.guides) if (g.x != null) c.drawLine(g.x, -2e4f, g.x, 2e4f, gp) else if (g.y != null) c.drawLine(-2e4f, g.y, 2e4f, g.y, gp)
            // the frame a dragged photo will land in
            ed.dropHover?.let { id -> p.els.find { it.id == id } }?.let { e ->
                c.save(); c.translate(e.x + e.w / 2, e.y + e.h / 2); c.rotate(e.r)
                c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, Paint().apply { color = withAlpha(white, .35f) })
                c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dark; style = Paint.Style.STROKE; strokeWidth = 3 * px })
                c.restore()
            }
            // selection box and handles
            ed.selEl()?.let { e ->
                c.save(); c.translate(e.x + e.w / 2, e.y + e.h / 2); c.rotate(e.r)
                // one light and one dark line, so it shows on any photo
                fun stroke(col: Int, a: Float, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(col, a * sv.coerceIn(0f, 1f)); style = Paint.Style.STROKE; strokeWidth = w * px }
                c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, stroke(halo, 1f, 4f)); c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, stroke(cut, 1f, 2f))
                // thirds, while a photo is moved inside its frame
                if (ed.cropMode) for (i in 1..2) {
                    val x = e.w * (i / 3f - .5f); val y = e.h * (i / 3f - .5f)
                    c.drawLine(x, -e.h / 2, x, e.h / 2, stroke(dark, .3f, 2f)); c.drawLine(x, -e.h / 2, x, e.h / 2, stroke(white, .8f, 1f))
                    c.drawLine(-e.w / 2, y, e.w / 2, y, stroke(dark, .3f, 2f)); c.drawLine(-e.w / 2, y, e.w / 2, y, stroke(white, .8f, 1f))
                }
                if (!e.lock && !ed.cropMode) for ((k, hx, hy) in ed.handles(e)) {
                    if (k == "rot") { c.drawLine(0f, -e.h / 2, 0f, hy, stroke(halo, 1f, 4f)); c.drawLine(0f, -e.h / 2, 0f, hy, stroke(cut, 1f, 2f)) }
                    val rad = (if (k == "br" || k == "rot") 9f else 6.5f) * px * sv
                    c.drawCircle(hx, hy, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = halo })
                    c.drawCircle(hx, hy, rad, stroke(cut, 1f, 2f))
                    if (k == "rot") c.drawCircle(hx, hy, rad * .32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
                }
                c.restore()
            }
            c.restore()
        }
    }
}
