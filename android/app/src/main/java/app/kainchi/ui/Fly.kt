package app.kainchi.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.kainchi.editor.Editor
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/** A picture on its way from the home screen into the editor: where the whole strip is, and the window it is seen through. */
class Flight(val bmp: Bitmap, val strip: Rect, val window: Rect, val radius: Float)

val LocalFly = staticCompositionLocalOf<(Flight) -> Unit> { {} }

/** Remembers where a picture is on screen, so it can take off from there. */
class Pad { var at: LayoutCoordinates? = null
    fun flight(bmp: Bitmap?, shift: Float, radius: Float): Flight? {
        val c = at?.takeIf { it.isAttached } ?: return null; if (bmp == null) return null
        val a = c.localToRoot(Offset.Zero); val b = c.localToRoot(Offset(c.size.width.toFloat(), c.size.height.toFloat()))
        val w = bmp.width * (b.y - a.y) / bmp.height; val x = a.x - shift * maxOf(0f, w - (b.x - a.x))
        return Flight(bmp, Rect(x, a.y, x + w, b.y), c.boundsInRoot(), radius)
    }
}

/** Draws [b] at full height, slid along by [shift] (0 is the start, 1 the end). Short pictures fill the width instead. */
fun DrawScope.strip(b: Bitmap, shift: Float) {
    val k = maxOf(size.height / b.height, size.width / b.width); val w = b.width * k; val h = b.height * k
    drawImage(b.asImageBitmap(), dstOffset = IntOffset((-(w - size.width) * shift).roundToInt(), ((size.height - h) / 2).roundToInt()), dstSize = IntSize(w.roundToInt(), h.roundToInt()), filterQuality = FilterQuality.Medium)
}

/** Carries the tapped picture onto the canvas, where it becomes the strip being edited. */
@Composable
fun FlightLayer(flight: Flight?, ed: Editor?, onLanded: () -> Unit) {
    if (flight == null) return
    val go = remember(flight) { Animatable(0f) }; val fade = remember(flight) { Animatable(1f) }
    LaunchedEffect(flight, ed) {
        if (ed == null) { delay(2500); onLanded(); return@LaunchedEffect } // the project never opened
        withTimeoutOrNull(1500) { snapshotFlow { ed.tick; ed.stageW > 0 }.first { it } }
        coroutineScope {
            launch { go.animateTo(1f, lively()) }
            launch { delay(300); launch { Animatable(0f).animateTo(1f, tween(180)) { ed.veil = value } }; delay(120); fade.animateTo(0f, tween(220)) }
        }
        ed.veil = 1f; onLanded()
    }
    Canvas(Modifier.fillMaxSize()) {
        val to = if (ed != null && ed.stageW > 0) { ed.tick; val o = ed.stageOrigin + Offset(ed.ox, ed.oy); Rect(o, androidx.compose.ui.geometry.Size(ed.TW * ed.z, ed.H * ed.z)) } else flight.strip
        val p = go.value; val r = lerp(flight.strip, to, p); val q = p.coerceIn(0f, 1f); val w = lerp(flight.window, to, q)
        val clip = Path().apply { addRoundRect(RoundRect(w, CornerRadius(flight.radius * (1 - q)))) }
        clipPath(clip) { drawImage(flight.bmp.asImageBitmap(), dstOffset = IntOffset(r.left.roundToInt(), r.top.roundToInt()), dstSize = IntSize(r.width.roundToInt(), r.height.roundToInt()), alpha = fade.value.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium) }
    }
}
