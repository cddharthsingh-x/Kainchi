package app.kainchi

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.kainchi.data.Store
import app.kainchi.editor.Editor
import app.kainchi.editor.EditorHost
import app.kainchi.model.TEMPLATES
import app.kainchi.model.buildTemplate
import app.kainchi.model.newProject
import app.kainchi.ui.EditorScreen
import app.kainchi.ui.FEELS
import app.kainchi.ui.HomeScreen
import app.kainchi.ui.KainchiTheme
import app.kainchi.ui.LETTERS
import app.kainchi.ui.Look
import app.kainchi.ui.PAPERS
import app.kainchi.ui.springAt
import java.io.File
import kotlinx.coroutines.MainScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The colors, lettering and motion people can choose. Screens are saved to build/shots as in ScreenshotTest. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class LookTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/shots").apply { mkdirs() }
    private fun save(b: Bitmap, name: String) = File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    private fun shot(name: String) = save(rule.onRoot().captureToImage().asAndroidBitmap(), name)
    private fun settle(ms: Long = 500) { rule.waitForIdle(); Thread.sleep(ms); rule.waitForIdle() }
    private fun sheet(name: String) {
        settle(); val v = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView
        rule.runOnIdle { save(Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }, name) }
    }
    private fun openSheet() {
        rule.setContent { KainchiTheme { HomeScreen(emptyList(), {}, {}, {}, {}) } }; settle(1500)
        rule.onNodeWithContentDescription("Menu").performClick(); settle(); shot("look-menu")
        rule.onNodeWithText("Appearance").performClick(); settle()
    }

    /** Every tap shows at once and is still there the next time the app opens. */
    @Test fun choosing() {
        openSheet(); rule.onNodeWithText("Anar").assertIsSelected(); rule.onNodeWithText("Couture").assertIsSelected(); rule.onNodeWithText("Lively").assertIsSelected(); sheet("look-sheet")
        for (name in listOf("Kaajal", "Fine line", "Expressive")) { rule.onNodeWithText(name).performScrollTo().performClick(); settle(200); rule.onNodeWithText(name).assertIsSelected() }
        rule.onNodeWithText("Kohl black and champagne").assertExists(); sheet("look-sheet-kaajal")
        rule.onNodeWithText("Done").performScrollTo().performClick(); settle(); shot("look-home-kaajal")
        Look.init(rule.activity)
        assertEquals(listOf("kaajal", "fine", "expressive"), listOf(Look.paper.k, Look.letters.k, Look.feel.k))
    }
    @Config(qualifiers = "w360dp-h640dp-xhdpi") @Test fun choosingOnSmallPhone() { openSheet(); sheet("look-sheet-small"); rule.onNodeWithText("Done").performScrollTo().performClick(); settle(); rule.onNodeWithText("Lettering").assertDoesNotExist() }

    private val host = object : EditorHost {
        override fun toast(msg: String) {}
        override fun pickPhotos(target: String?) {}
        override fun confirm(title: String, body: String, yes: String, action: () -> Unit) {}
    }
    @Test fun editor() {
        val p = newProject("portrait").apply { name = "Goa trip" }; buildTemplate(p, TEMPLATES.first { it.k == "scrap" }); val ed = Editor(p, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        for ((i, paper) in PAPERS.drop(1).withIndex()) {
            rule.runOnIdle { Look.pick(paper); Look.pick(LETTERS[(i + 1) % 3]); if (i % 2 == 0) ed.select(p.els.first { it.t == if (i == 0) "img" else "text" }.id) else { ed.select(null); ed.tab = listOf("frame", "trans")[i / 2] } }
            settle(700); shot("look-editor-${paper.k}")
        }
    }

    /** The real app opens in the chosen colors, down to the window behind it and the icons in the status bar. */
    @Test fun appOpensInTheChosenColors() {
        for ((k, dark) in listOf("mor" to true, "neel" to false)) {
            Look.pick(PAPERS.first { it.k == k }); val app = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).create().start().resume(); val w = app.get().window
            assertEquals(Look.paper.bg.toArgb(), (w.decorView.background as android.graphics.drawable.ColorDrawable).color)
            assertEquals(!dark, androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).isAppearanceLightStatusBars)
            app.pause().stop().destroy()
        }
    }

    @Test fun colorsAreReadable() {
        fun ratio(a: Color, b: Color): Float { val (x, y) = listOf(a.luminance(), b.luminance()).sortedDescending(); return (x + .05f) / (y + .05f) }
        for (p in PAPERS) for ((what, r) in listOf("ink" to ratio(p.ink, p.bg3), "quiet text" to ratio(p.mute, p.bg3), "on the accent" to ratio(p.on, p.acc), "on ink" to ratio(p.on, p.ink), "accent" to ratio(p.acc, p.bg2)))
            assertTrue("${p.label}: $what is $r", r >= 4.45f)
    }

    @Test fun springsArrive() {
        for (f in FEELS) { Look.pick(f); assertEquals(0f, springAt(0f), .001f); assertEquals(f.label, 1f, springAt(1100f), .01f); assertEquals(f.k == "calm", (0..1100 step 10).none { springAt(it.toFloat()) > 1.0001f }) }
    }
}
