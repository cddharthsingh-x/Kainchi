package app.kainchi

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import app.kainchi.data.ImageCache
import app.kainchi.data.Store
import app.kainchi.editor.Editor
import app.kainchi.editor.EditorHost
import app.kainchi.editor.arrangeSlides
import app.kainchi.model.Dims
import app.kainchi.model.El
import app.kainchi.model.Project
import app.kainchi.model.TEMPLATES
import app.kainchi.model.buildTemplate
import app.kainchi.model.copyDeep
import app.kainchi.model.frameEl
import app.kainchi.model.newProject
import app.kainchi.model.transEl
import app.kainchi.model.uid
import app.kainchi.render.Images
import app.kainchi.render.Render
import app.kainchi.ui.EditorScreen
import app.kainchi.ui.KainchiTheme
import app.kainchi.ui.Look
import app.kainchi.ui.PAPERS
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.MainScope
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Putting slides in a new order. Screens are saved to build/shots as in ScreenshotTest. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ArrangeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @After fun back() = Look.pick(PAPERS.first())

    private val names = listOf("beach", "palace", "salt", "canal", "volcano", "sail")
    private val photos = names.associateWith { BitmapFactory.decodeFile("../../samples/trip/$it.jpg") }
    private val images = Images { photos[it] }

    private fun project(els: List<El>) = newProject("portrait").apply { n = 5; names.forEach { assets[it] = "$it.jpg" }; this.els = els.map { it.copyDeep() }.toMutableList() }
    private fun photo(src: String, x: Float, y: Float, w: Float, h: Float, o: El.() -> Unit = {}) = frameEl(x, y, w, h) { this.src = src; o() }
    private fun text(s: String, x: Float, y: Float, w: Float, size: Float, o: El.() -> Unit = {}) = El(id = uid(), t = "text", text = s, x = x, y = y, w = w, h = 100f).apply { fs = size; font = "Inter"; color = "#111111"; bold = true; o() }
    private fun slides(p: Project) = (0 until p.n).map { Render.renderBitmap(p, images, .2f, it * p.W, p.W) }
    /** How much of the slide looks different, in percent. */
    private fun change(a: Bitmap, b: Bitmap): Float {
        val n = a.width * a.height; val x = IntArray(n); val y = IntArray(n); a.getPixels(x, 0, a.width, 0, 0, a.width, a.height); b.getPixels(y, 0, a.width, 0, 0, a.width, a.height)
        return (0 until n).count { i -> (0..16 step 8).any { abs((x[i] shr it and 255) - (y[i] shr it and 255)) > 40 } } * 100f / n
    }

    /** Whatever is on it, and wherever it runs, a slide looks the same in its new place, and again when it comes back. */
    @Test fun slidesKeepTheirLook() {
        val cases = mapOf(
            "photo across two" to listOf(photo("beach", 700f, 100f, 900f, 700f)),
            "zoomed and flipped" to listOf(photo("palace", 700f, 100f, 900f, 700f) { cz = 1.8f; cx = .4f; cy = -.3f; flip = true }),
            "panorama" to listOf(photo("beach", 0f, 0f, 5400f, 1350f), photo("palace", 200f, 200f, 500f, 500f)),
            "tilted polaroid" to listOf(photo("sail", 800f, 300f, 600f, 720f) { r = -9f; frame = "polaroid"; shadow = true; seed = 5 }),
            "torn photo" to listOf(photo("sail", 1900f, 300f, 600f, 720f) { r = 4f; edge = "torn"; ea = 30f; shadow = true; seed = 9 }),
            "circle" to listOf(photo("canal", 1900f, 300f, 600f, 600f) { mask = "circle" }),
            "text" to listOf(text("We missed the last boat home", 500f, 300f, 1500f, 160f), text("left", 1000f, 700f, 900f, 120f) { al = "left"; bg = "#ffd23f"; bgm = "line" }, text("Block", 2900f, 700f, 900f, 120f) { bg = "#ffd23f"; bgm = "block"; r = 8f }),
            "stickers and shapes" to listOf(El(id = uid(), t = "sticker", emoji = "🌞", x = 980f, y = 100f, w = 260f, h = 260f, r = 12f), El(id = uid(), t = "shape", shape = "heart", x = 2000f, y = 300f, w = 400f, h = 380f, fill = "#ff5a4e", seed = 3)),
            "line" to listOf(El(id = uid(), t = "shape", shape = "rect", x = 100f, y = 1200f, w = 5000f, h = 12f, fill = "#222222")),
            "off both ends" to listOf(photo("canal", -200f, 100f, 700f, 500f) { r = 5f }, photo("volcano", 4900f, 600f, 900f, 500f)),
            "see-through" to listOf(photo("canal", 800f, 100f, 700f, 500f) { r = 5f; op = .5f }),
        )
        for ((name, els) in cases) for (order in listOf(listOf(1, 0, 2, 3, 4), listOf(4, 0, 1, 2, 3), listOf(4, 3, 2, 1, 0))) {
            val p = project(els); val before = slides(p)
            arrangeSlides(p, images, order); slides(p).forEachIndexed { k, b -> val d = change(before[order[k]], b); assertTrue("$name in order $order: slide ${k + 1} changed by $d%", d < .2f) }
            arrangeSlides(p, images, List(5) { order.indexOf(it) }); slides(p).forEachIndexed { k, b -> val d = change(before[k], b); assertTrue("$name back from $order: slide ${k + 1} changed by $d%", d < .2f) }
            if (name != "off both ends" && name != "line") assertEquals("$name back from $order", els.size, p.els.size)
        }
    }

    @Test fun whatGoesWhere() {
        fun after(order: List<Int>, vararg e: El) = project(e.toList()).let { p -> arrangeSlides(p, images, order); p.els }
        fun edge(e: El) = (e.x + e.w / 2) / 1080f
        fun strip(k: String, i: Int) = transEl(k, i, Dims(1080f, 1350f, 5), 7)
        // on one slide: goes with it, in one piece
        after(listOf(1, 0, 2, 3, 4), photo("beach", 100f, 100f, 500f, 500f)).single().let { assertEquals("img", it.t); assertEquals(1180f, it.x, .5f) }
        // across two that stay side by side: still one piece
        after(listOf(2, 3, 4, 0, 1), photo("beach", 700f, 100f, 900f, 700f) { r = 6f }).single().let { assertEquals("img", it.t); assertEquals(700f + 3 * 1080, it.x, .5f) }
        // across two that part: a straight photo becomes two photos, a tilted one becomes two parts
        assertEquals(listOf("img", "img"), after(listOf(1, 0, 2, 3, 4), photo("beach", 700f, 100f, 900f, 700f)).map { it.t })
        assertEquals(listOf("part", "part"), after(listOf(1, 0, 2, 3, 4), photo("beach", 700f, 100f, 900f, 700f) { r = 6f }).map { it.t })
        // strips stay on the edges between slides
        assertEquals(listOf(1f, 2f, 3f, 4f), after(listOf(4, 0, 1, 2, 3), *(1..4).map { strip("torn", it) }.toTypedArray()).map(::edge).sorted())
        assertEquals(2f, edge(after(listOf(1, 2, 3, 4, 0), strip("wave", 3)).single()), .01f)
        // empty frames stay whole
        after(listOf(1, 2, 3, 4, 0), frameEl(700f, 100f, 900f, 700f)).single().let { assertEquals("img", it.t); assertEquals(900f, it.w, .1f) }
    }

    private val host = object : EditorHost {
        override fun toast(msg: String) {}
        override fun pickPhotos(target: String?) {}
        override fun confirm(title: String, body: String, yes: String, action: () -> Unit) {}
    }
    private fun settle(ms: Long = 600) { rule.waitForIdle(); Thread.sleep(ms); rule.waitForIdle() }
    private fun shot(name: String) = save(rule.onRoot().captureToImage().asAndroidBitmap(), name)
    private fun save(b: Bitmap, name: String) = File("build/shots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    private fun sheet(name: String) {
        settle(); val v = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView
        rule.runOnIdle { save(Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }, name) }
    }
    private fun editor(format: String, slides: Int, template: String = "scrap"): Editor {
        photos.forEach { (k, b) -> ImageCache.putPreview(k, b) }
        val p = newProject(format).apply { name = "Goa trip"; buildTemplate(this, TEMPLATES.first { it.k == template }); n = slides; names.forEach { assets[it] = "$it.jpg" } }
        p.els.filter { it.t == "img" }.forEachIndexed { i, e -> e.src = names[i % 6] }
        for (i in 5 until slides) p.els += photo(names[i % 6], i * 1080f + 120, 200f, 840f, 900f)
        p.els += photo("beach", 1080f * 2 - 400, 260f, 800f, 560f) { r = -6f; frame = "polaroid"; shadow = true }
        val ed = Editor(p, Store(rule.activity), MainScope(), host); rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }; settle(); return ed
    }
    private fun slide(k: Int, n: Int) = rule.onNodeWithContentDescription("Slide $k of $n")
    private fun ends(ed: Editor) = ed.p.els.map { Triple(it.t, it.x, it.w) }

    private fun arrange(ed: Editor, name: String) {
        val n = ed.p.n; val start = ends(ed); val marks = listOf(ed.canUndo, ed.canRedo)
        rule.onNodeWithContentDescription("Arrange slides").performClick(); sheet("$name-open"); rule.onNodeWithText("Put back").assertDoesNotExist()
        // drag the second slide to the first place
        val a = slide(2, n).fetchSemanticsNode().positionInRoot; val b = slide(1, n).fetchSemanticsNode().positionInRoot
        slide(2, n).performTouchInput { down(center); repeat(8) { moveBy((b - a) / 8f) } }; settle(200); sheet("$name-drag")
        slide(1, n).performTouchInput { up() }; settle(); sheet("$name-moved")
        assertTrue("the canvas follows", ends(ed) != start); slide(1, n).assertIsSelected()
        rule.onNodeWithContentDescription("Move slide earlier").assertIsNotEnabled()
        // the arrows move it on
        rule.onNodeWithContentDescription("Move slide later").assertIsEnabled().performClick(); settle(); slide(2, n).assertIsSelected(); assertEquals("back in its old place", start, ends(ed))
        rule.onNodeWithContentDescription("Move slide later").performClick(); rule.onNodeWithContentDescription("Move slide later").performClick(); settle(); assertTrue(ends(ed) != start)
        rule.onNodeWithText("Put back").performClick(); settle(); assertEquals(start, ends(ed)); assertEquals(marks, listOf(ed.canUndo, ed.canRedo))
        // all of it is one step to undo
        slide(1, n).performClick(); repeat(2) { rule.onNodeWithContentDescription("Move slide later").performClick(); settle(200) }
        val end = ends(ed); rule.onNodeWithText("Done").performScrollTo().performClick(); settle(900); rule.onNodeWithText("Put back").assertDoesNotExist(); shot("$name-done")
        rule.runOnIdle { ed.undo() }; settle(200); assertEquals(start, ends(ed)); rule.runOnIdle { ed.redo() }; settle(200); assertEquals(end, ends(ed))
    }
    @Test fun sheet() = arrange(editor("portrait", 5), "arrange")
    @Config(qualifiers = "w360dp-h640dp-xhdpi") @Test fun sheetWithManySlidesOnSmallPhone() { Look.pick(PAPERS.first { it.k == "kaajal" }); arrange(editor("story", 20), "arrange-small") }

    /** A cut part can be turned back into the whole, and the way there from the layout tools works. */
    @Test fun cutPart() {
        val ed = editor("portrait", 5); val whole = ed.p.els.last().copyDeep()
        rule.runOnIdle { ed.Arranging().put(listOf(1, 0, 2, 3, 4), 0); ed.select(ed.p.els.last { it.t == "part" }.id) }; settle(); shot("arrange-part")
        rule.onNodeWithText("Make it whole").performScrollTo().performClick(); settle(); shot("arrange-whole")
        ed.p.els.last { it.frame == "polaroid" }.let { assertEquals("img", it.t); assertEquals(whole.w, it.w, .5f); assertEquals(whole.r, it.r, .1f) }
        rule.runOnIdle { ed.select(null); ed.tab = "canvas" }; settle(); shot("arrange-layout")
    }
    @Test fun oneSlideHasNothingToArrange() { editor("portrait", 1); rule.onNodeWithContentDescription("Arrange slides").assertDoesNotExist() }
}
