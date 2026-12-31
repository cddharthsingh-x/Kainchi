package app.kainchi.ui

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colors, lettering and motion for the app itself. Every choice shows at once, on the whole app. Same as openLooks in app.js. */
@Composable
fun AppearanceSheet(onDismiss: () -> Unit) = BottomSheet(onDismiss) { close ->
    val still = LocalContext.current.let { Settings.Global.getFloat(it.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) } == 0f
    Text("Appearance", style = MaterialTheme.typography.displaySmall)
    Text("Changes the app on this phone. Your designs stay as they are.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    Label("Colors", Look.paper.note)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PAPERS.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { p -> Choice(p.label, p == Look.paper, p.bg, { Look.pick(p) }) { Mark(p) } } }
        }
    }
    if (Build.VERSION.SDK_INT >= 31) Box(Modifier.padding(top = 8.dp)) { SwitchRow("Match buttons to my wallpaper", Look.wallpaper, Look::matchWallpaper) }
    Label("Lettering", Look.letters.note)
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LETTERS.forEach { l ->
            val type = lettering(l)
            Choice(l.label, l == Look.letters, MaterialTheme.colorScheme.surface, { Look.pick(l) }, type.labelLarge.fontFamily) { Text("Aa", style = type.displaySmall.copy(fontSize = type.displaySmall.fontSize * .94f)) }
        }
    }
    Label("Animation", if (still) "Off in your phone's settings" else Look.feel.note)
    Feels()
    Button({ close {} }, Modifier.padding(top = 24.dp).fillMaxWidth(), big = true) { Text("Done") }
}

@Composable
private fun Label(name: String, note: String) = Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 11.dp)) {
    Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).alignByBaseline())
    Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline())
}

@Composable
private fun RowScope.Choice(label: String, on: Boolean, fill: Color, onPick: () -> Unit, font: FontFamily? = null, face: @Composable BoxScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme; val src = remember { MutableInteractionSource() }; val shape = RoundedCornerShape(18.dp)
    val ring by animateFloatAsState(if (on) 1f else 0f, touch(), label = "ring")
    Column(Modifier.weight(1f).pressScale(src).selectable(on, src, null, role = Role.RadioButton, onClick = onPick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(70.dp).drawBehind {
            val out = 4.dp.toPx() * ring; drawRoundRect(cs.primary, Offset(-out, -out), Size(size.width + out * 2, size.height + out * 2), CornerRadius(18.dp.toPx() + out), Stroke(2.dp.toPx()), alpha = ring.coerceIn(0f, 1f))
        }.clip(shape).background(fill).border(1.dp, cs.onSurface.copy(alpha = .13f), shape), contentAlignment = Alignment.Center, content = face)
        val type = MaterialTheme.typography.labelLarge
        Text(label, style = type.copy(fontSize = 13.5.sp, fontFamily = font ?: type.fontFamily), color = if (on) cs.onSurface else cs.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(top = 9.dp))
    }
}

/** The app's mark, one strip cut in two, in the colors of [p]. */
@Composable
private fun Mark(p: Paper) = Canvas(Modifier.size(46.dp, 34.5.dp)) {
    val u = size.width / 16
    fun part(vararg at: Float) = Path().apply { moveTo((at[0] - 4) * u, (at[1] - 6) * u); for (i in 2 until at.size step 2) lineTo((at[i] - 4) * u, (at[i + 1] - 6) * u); close() }
    drawPath(part(4.5f, 6.5f, 13f, 6.5f, 10f, 15.5f, 4.5f, 15.5f), p.acc)
    drawPath(part(14.6f, 8.5f, 19.5f, 8.5f, 19.5f, 17.5f, 11.6f, 17.5f), p.ink)
}

/** The pill glides on the spring that was just picked, so the choice shows itself. */
@Composable
private fun Feels() {
    val cs = MaterialTheme.colorScheme; val at by animateFloatAsState(FEELS.indexOf(Look.feel).toFloat(), lively(), label = "feel")
    Row(Modifier.fillMaxWidth().clip(Pill).background(cs.surface).padding(4.dp).drawBehind { val w = size.width / FEELS.size; drawRoundRect(cs.primary, Offset(w * at, 0f), Size(w, size.height), CornerRadius(size.height / 2)) }.selectableGroup()) {
        FEELS.forEach { f ->
            val on = f == Look.feel
            Box(Modifier.weight(1f).height(42.dp).selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton) { Look.pick(f) }, contentAlignment = Alignment.Center) {
                Text(f.label, style = MaterialTheme.typography.labelLarge, color = if (on) cs.onPrimary else cs.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
