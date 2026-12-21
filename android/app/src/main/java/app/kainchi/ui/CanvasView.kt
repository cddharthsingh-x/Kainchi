package app.kainchi.ui

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import kotlin.math.min

/** The editing canvas: the whole strip of slides, seams, guides and the selection. */
@Composable
fun CanvasView(ed: Editor, modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    val cs = MaterialTheme.colorScheme
    val stage = cs.surfaceContainerHighest.toArgb(); val seam = cs.onSurface.toArgb(); val mute = cs.onSurfaceVariant.toArgb()
    val accent = 0xffff5a4e.toInt(); val sun = 0xffffd23f.toInt()
    val uiFont = Render.textPaint(app.kainchi.model.El(font = "Plus Jakarta Sans", bold = true, fs = 14f)).typeface

    // new items spring in, the selection pops, and fits glide instead of jumping
    val popA = remember { Animatable(1f) }
    val selA = remember { Animatable(1f) }
    val viewA = remember { Animatable(1f) }
    LaunchedEffect(ed.popSeq) { if (ed.popSeq > 0) { popA.snapTo(0f); popA.animateTo(1f, spring(dampingRatio = .55f, stiffness = 420f)) } }
    LaunchedEffect(ed.sel) { if (ed.sel != null) { selA.snapTo(0f); selA.animateTo(1f, spring(dampingRatio = .5f, stiffness = Spring.StiffnessMedium)) } }
    LaunchedEffect(ed.viewSeq) { if (ed.viewSeq > 0) { viewA.snapTo(0f); viewA.animateTo(1f, spring(dampingRatio = .9f, stiffness = 260f)) } }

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
            // strip shadow, then the design clipped to the strip
            c.drawRect(0f, 0f, p.TW, p.H, Paint().apply { color = 0xff000000.toInt(); setShadowLayer(18 * px, 0f, 4 * px, withAlpha(0, .45f)) })
            c.save(); c.clipRect(0f, 0f, p.TW, p.H)
            Render.drawBg(c, p, p.TW, p.H, ed.images)
            val popping = pv < .999f && ed.popIds.isNotEmpty()
            for (e in p.els) {
                if (popping && e.id in ed.popIds) {
                    val k = .35f + .65f * pv; val cx = e.x + e.w / 2; val cy = e.y + e.h / 2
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
                val tile = Path().apply { addRoundRect(RectF(r.x, r.y, r.x + r.w, r.y + r.h), 24 * px, 24 * px, Path.Direction.CW) }
                c.drawPath(tile, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(seam, .05f) })
                c.drawPath(tile, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(seam, .4f); style = Paint.Style.STROKE; strokeWidth = 2 * px; pathEffect = DashPathEffect(floatArrayOf(10 * px, 8 * px), 0f) })
                val cx = r.x + r.w / 2; val cy = r.y + r.h / 2 - 14 * px; val k = min(r.w, r.h) * .12f
                c.drawCircle(cx, cy, k, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
                val plus = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xff1a0b08.toInt(); strokeWidth = maxOf(3 * px, k * .16f); strokeCap = Paint.Cap.ROUND }
                c.drawLine(cx - k * .45f, cy, cx + k * .45f, cy, plus); c.drawLine(cx, cy - k * .45f, cx, cy + k * .45f, plus)
                c.drawText("Add slide", cx, cy + k + 24 * px, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mute; textSize = minOf(14 * px, r.w * .13f); textAlign = Paint.Align.CENTER; typeface = uiFont })
            }
            // seams and slide numbers
            val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(seam, .85f); style = Paint.Style.STROKE; strokeWidth = 2 * px; pathEffect = DashPathEffect(floatArrayOf(8 * px, 6 * px), 0f) }
            for (i in 1 until p.n) c.drawLine(i * p.W, -14 * px, i * p.W, p.H + 14 * px, dash)
            val num = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mute; textSize = 12 * px; textAlign = Paint.Align.CENTER; typeface = uiFont }
            for (i in 0 until p.n) c.drawText((i + 1).toString(), (i + .5f) * p.W, -10 * px, num)
            // snapping guides
            val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; strokeWidth = 1.5f * px }
            for (g in ed.guides) if (g.x != null) c.drawLine(g.x, -2e4f, g.x, 2e4f, gp) else if (g.y != null) c.drawLine(-2e4f, g.y, 2e4f, g.y, gp)
            // the frame a dragged photo will land in
            ed.dropHover?.let { id -> p.els.find { it.id == id } }?.let { e ->
                c.save(); c.translate(e.x + e.w / 2, e.y + e.h / 2); c.rotate(e.r)
                c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, Paint().apply { color = withAlpha(accent, .28f) })
                c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 4 * px })
                c.restore()
            }
            // selection box and handles
            ed.selEl()?.let { e ->
                c.save(); c.translate(e.x + e.w / 2, e.y + e.h / 2); c.rotate(e.r)
                val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(if (ed.cropMode) sun else accent, sv.coerceIn(0f, 1f)); style = Paint.Style.STROKE; strokeWidth = 2 * px }
                c.drawRect(-e.w / 2, -e.h / 2, e.w / 2, e.h / 2, box)
                if (!e.lock && !ed.cropMode) for ((k, hx, hy) in ed.handles(e)) {
                    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 2 * px }
                    if (k == "rot") c.drawLine(0f, -e.h / 2, 0f, hy, stroke)
                    val rad = (if (k == "br" || k == "rot") 10 else 8) * px * sv
                    c.drawCircle(hx, hy, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (k == "rot") sun else 0xffffffff.toInt(); setShadowLayer(3 * px, 0f, px, withAlpha(0, .3f)) })
                    c.drawCircle(hx, hy, rad, stroke)
                }
                c.restore()
            }
            c.restore()
        }
    }
}
