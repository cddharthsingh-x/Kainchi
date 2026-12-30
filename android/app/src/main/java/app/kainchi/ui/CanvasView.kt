package app.kainchi.ui

import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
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
    val stage = cs.surfaceContainer.toArgb(); val ink = cs.onSurface.toArgb(); val mute = cs.onSurfaceVariant.toArgb()
    val cut = Cut.toArgb(); val white = 0xfffefefd.toInt(); val dark = 0xff181918.toInt()
    val uiFont = app.kainchi.render.Fonts.typeface("Anek Latin", 500, false)

    // new items settle in, and fits glide instead of jumping
    val popA = remember { Animatable(1f) }
    val selA = remember { Animatable(1f) }
    val viewA = remember { Animatable(1f) }
    LaunchedEffect(ed.popSeq) { if (ed.popSeq > 0) { popA.snapTo(0f); popA.animateTo(1f, tween(200)) } }
    LaunchedEffect(ed.sel) { if (ed.sel != null) { selA.snapTo(0f); selA.animateTo(1f, tween(120)) } }
    LaunchedEffect(ed.viewSeq) { if (ed.viewSeq > 0) { viewA.snapTo(0f); viewA.animateTo(1f, spring(dampingRatio = 1f, stiffness = 320f)) } }

    Canvas(
        modifier
            .onSizeChanged { ed.setStage(it.width.toFloat(), it.height.toFloat(), density) }
            .onGloballyPositioned { ed.stageOrigin = it.positionInRoot() }
            .semantics { contentDescription = "canvas" }
            .pointerInput(ed) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    ed.pointerDown(first.id.value, first.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        for (c in ev.changes) {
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
        val vt = viewA.value; val pv = popA.value; val sv = selA.value
        drawIntoCanvas { cc ->
            val c = cc.nativeCanvas; val p = ed.p
            val z = ed.vz0 + (ed.z - ed.vz0) * vt; val ox = ed.vox0 + (ed.ox - ed.vox0) * vt; val oy = ed.voy0 + (ed.oy - ed.voy0) * vt
            val px = density / z
            c.drawColor(stage)
            c.save(); c.translate(ox, oy); c.scale(z, z)
            c.save(); c.clipRect(0f, 0f, p.TW, p.H)
            Render.drawBg(c, p, p.TW, p.H, ed.images)
            val popping = pv < .999f && ed.popIds.isNotEmpty()
            for (e in p.els) {
                if (popping && e.id in ed.popIds) {
                    val k = .92f + .08f * pv; val cx = e.x + e.w / 2; val cy = e.y + e.h / 2
                    c.save(); c.scale(k, k, cx, cy)
                    val m = maxOf(e.w, e.h) * 2
                    c.saveLayerAlpha(cx - m, cy - m, cx + m, cy + m, (pv.coerceIn(0f, 1f) * 255).toInt())
                    Render.drawEl(c, e, Ph.PLACEHOLDER, ed.images)
                    c.restore(); c.restore()
                } else Render.drawEl(c, e, Ph.PLACEHOLDER, ed.images)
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
                c.drawRect(tile, Paint().apply { color = withAlpha(ink, .05f) })
                val cx = r.x + r.w / 2; val cy = r.y + r.h / 2 - 8 * px; val k = minOf(12 * px, r.w * .12f)
                val plus = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = 1.75f * px; strokeCap = Paint.Cap.ROUND }
                c.drawLine(cx - k, cy, cx + k, cy, plus); c.drawLine(cx, cy - k, cx, cy + k, plus)
                c.drawText("Add slide", cx, cy + k + 20 * px, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mute; textSize = minOf(14 * px, r.w * .2f); textAlign = Paint.Align.CENTER; typeface = uiFont })
            }
            // the cuts: a fine line that reads on any photo, with red ticks above and below
            val under = Paint().apply { color = withAlpha(dark, .3f); strokeWidth = px }
            val fine = Paint().apply { color = withAlpha(white, .95f); strokeWidth = px }
            val tick = Paint().apply { color = cut; strokeWidth = 2 * px }
            for (i in 1 until p.n) {
                val x = i * p.W
                c.drawLine(x + px / 2, 0f, x + px / 2, p.H, under); c.drawLine(x - px / 2, 0f, x - px / 2, p.H, fine)
                c.drawLine(x, -12 * px, x, -2 * px, tick); c.drawLine(x, p.H + 2 * px, x, p.H + 12 * px, tick)
            }
            val num = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mute; textSize = 13 * px; textAlign = Paint.Align.CENTER; typeface = uiFont }
            for (i in 0 until p.n) c.drawText((i + 1).toString(), (i + .5f) * p.W, -8 * px, num)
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
                // white with a dark edge, so it shows on light and dark photos alike
                fun stroke(col: Int, a: Float, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(col, a * sv.coerceIn(0f, 1f)); style = Paint.Style.STROKE; strokeWidth = w * px }
                c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, stroke(dark, .55f, 4f)); c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, stroke(white, 1f, 2f))
                // thirds, while a photo is moved inside its frame
                if (ed.cropMode) for (i in 1..2) {
                    val x = e.w * (i / 3f - .5f); val y = e.h * (i / 3f - .5f)
                    c.drawLine(x, -e.h / 2, x, e.h / 2, stroke(dark, .3f, 2f)); c.drawLine(x, -e.h / 2, x, e.h / 2, stroke(white, .8f, 1f))
                    c.drawLine(-e.w / 2, y, e.w / 2, y, stroke(dark, .3f, 2f)); c.drawLine(-e.w / 2, y, e.w / 2, y, stroke(white, .8f, 1f))
                }
                if (!e.lock && !ed.cropMode) for ((k, hx, hy) in ed.handles(e)) {
                    if (k == "rot") { c.drawLine(0f, -e.h / 2, 0f, hy, stroke(dark, .55f, 4f)); c.drawLine(0f, -e.h / 2, 0f, hy, stroke(white, 1f, 2f)) }
                    val rad = (if (k == "br" || k == "rot") 10 else 7) * px * sv
                    c.drawCircle(hx, hy, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = white })
                    c.drawCircle(hx, hy, rad, stroke(dark, .8f, 1.5f))
                    if (k == "rot") c.drawCircle(hx, hy, rad * .32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dark })
                }
                c.restore()
            }
            c.restore()
        }
    }
}
