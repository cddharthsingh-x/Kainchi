package app.kainchi.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StyleRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import app.kainchi.R
import kotlin.math.sqrt

/** One set of colors: three papers, two inks, and the accent with what is written on it. [splash] is the screen shown while the app starts. */
class Paper(
    val k: String, val label: String, val note: String, val light: Boolean, val bg: Color, val bg2: Color, val bg3: Color,
    val ink: Color, val mute: Color, val acc: Color, val on: Color, val night: Color, @StyleRes val splash: Int,
)

/** Two fonts, one for names and headings and one for everything people press or read. Files are in assets/fonts. */
class Letters(val k: String, val label: String, val note: String, val display: String, val weight: Int, val tight: Float, val size: Float, val ui: String)

/** The spring for things that travel. */
class Feel(val k: String, val label: String, val note: String, val stiffness: Float, c: Float) { val damping = minOf(1f, c / (2 * sqrt(stiffness))) }

/* Same choices, names and values as LOOKS in app.js and the top of style.css. The first of each is the default, except for motion. */
val PAPERS = listOf(
    Paper("anar", "Anar", "Pearl and pomegranate", true, Color(0xFFFCF4F3), Color(0xFFF5E6E5), Color(0xFFECD6D5), Color(0xFF3B0A18), Color(0xFF83505C), Color(0xFF8E1230), Color(0xFFFFF3F1), Color(0xFF1D060D), R.style.Theme_Kainchi),
    Paper("neel", "Neel", "Moonlight and indigo", true, Color(0xFFF3F3FC), Color(0xFFE5E6F8), Color(0xFFD3D5F2), Color(0xFF14144A), Color(0xFF555785), Color(0xFF2B2BB0), Color(0xFFF6F6FF), Color(0xFF0A0A24), R.style.Splash_Neel),
    Paper("kaajal", "Kaajal", "Kohl black and champagne", false, Color(0xFF0C0A0B), Color(0xFF1A1718), Color(0xFF2A2526), Color(0xFFF8F2EB), Color(0xFFACA29B), Color(0xFFEAD5B1), Color(0xFF1D150A), Color(0xFF050404), R.style.Splash_Kaajal),
    Paper("jamun", "Jamun", "Deep plum and rose gold", false, Color(0xFF231028), Color(0xFF331B3A), Color(0xFF472A4F), Color(0xFFFBEEF0), Color(0xFFC9ACC5), Color(0xFFF6C9B7), Color(0xFF3A1426), Color(0xFF130716), R.style.Splash_Jamun),
    Paper("panna", "Panna", "Emerald and pale gold", false, Color(0xFF07291F), Color(0xFF0E392C), Color(0xFF1A4C3C), Color(0xFFF5F2E2), Color(0xFFA6C1B1), Color(0xFFEAD89C), Color(0xFF14301F), Color(0xFF031610), R.style.Splash_Panna),
    Paper("mor", "Mor", "Peacock teal and coral", false, Color(0xFF04313D), Color(0xFF0B4250), Color(0xFF175666), Color(0xFFEFF8F5), Color(0xFFA3C6C9), Color(0xFFFFC3A8), Color(0xFF47190D), Color(0xFF021A21), R.style.Splash_Mor),
)
val LETTERS = listOf(
    Letters("couture", "Couture", "Like a fashion cover", "bodonimoda", 400, -.02f, 1f, "Figtree"),
    Letters("carved", "Carved", "Calm and stately", "marcellus", 400, -.01f, .94f, "Jost"),
    Letters("fine", "Fine line", "Thin, modern and quiet", "hankengrotesk", 300, -.045f, 1f, "Hanken Grotesk"),
)
val FEELS = listOf(
    Feel("calm", "Calm", "Slow glides, no bounce", 150f, 25f),
    Feel("lively", "Lively", "Quick, with a soft landing", 280f, 24f),
    Feel("expressive", "Expressive", "Springy, with more flourish", 210f, 15f),
)

/** The app's own colors, lettering and motion, as this person chose them on this phone. Designs never change with it. */
object Look {
    private var prefs: SharedPreferences? = null
    var paper by mutableStateOf(PAPERS[0]); private set
    var letters by mutableStateOf(LETTERS[0]); private set
    var feel by mutableStateOf(FEELS[1]); private set
    /** Buttons and selections take their color from the phone's wallpaper. */
    var wallpaper by mutableStateOf(false); private set

    fun init(ctx: Context) {
        val p = ctx.getSharedPreferences("kainchi", Context.MODE_PRIVATE); prefs = p
        paper = p.getString("color", null).let { k -> PAPERS.find { it.k == k } ?: PAPERS[0] }
        letters = p.getString("letters", null).let { k -> LETTERS.find { it.k == k } ?: LETTERS[0] }
        feel = p.getString("motion", null).let { k -> FEELS.find { it.k == k } ?: FEELS[1] }
        wallpaper = p.getBoolean("dynamic", false)
    }
    fun pick(p: Paper) { paper = p; prefs?.edit()?.putString("color", p.k)?.apply() }
    fun pick(l: Letters) { letters = l; prefs?.edit()?.putString("letters", l.k)?.apply() }
    fun pick(f: Feel) { feel = f; prefs?.edit()?.putString("motion", f.k)?.apply() }
    fun matchWallpaper(on: Boolean) { wallpaper = on; prefs?.edit()?.putBoolean("dynamic", on)?.apply() }
}
