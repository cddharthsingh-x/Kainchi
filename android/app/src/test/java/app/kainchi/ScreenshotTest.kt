package app.kainchi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performClick
import androidx.compose.ui.geometry.Offset
import app.kainchi.model.Dims
import app.kainchi.model.El
import app.kainchi.model.EDGES
import app.kainchi.model.dress
import app.kainchi.model.frameKey
import app.kainchi.model.onSeam
import app.kainchi.model.TRANS
import app.kainchi.model.transEl
import app.kainchi.data.ImageCache
import app.kainchi.data.ProjectMeta
import app.kainchi.data.Store
import app.kainchi.editor.Editor
import app.kainchi.editor.EditorHost
import app.kainchi.model.TEMPLATES
import app.kainchi.model.buildTemplate
import app.kainchi.model.newProject
import app.kainchi.render.Ph
import app.kainchi.render.Render
import app.kainchi.ui.EditorScreen
import app.kainchi.ui.HomeScreen
import app.kainchi.ui.KainchiTheme
import kotlinx.coroutines.MainScope
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders screens and slides to PNGs in build/shots so they can be looked at without a device. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/shots").apply { mkdirs() }
    private fun save(b: Bitmap, name: String) = File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    private fun shot(name: String) = save(rule.onRoot().captureToImage().asAndroidBitmap(), name)

    private val host = object : EditorHost {
        override fun toast(msg: String) {}
        override fun pickPhotos(target: String?) {}
        override fun confirm(title: String, body: String, yes: String, action: () -> Unit) {}
    }

    private fun fakePhoto(id: String, a: Int, b: Int) {
        val real = File("../../samples/trip").listFiles { x -> x.extension == "jpg" }!!.sorted()
        if (a == 0) { ImageCache.putPreview(id, android.graphics.BitmapFactory.decodeFile(real[b % real.size].path)); return }
        val bmp = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRect(0f, 0f, 800f, 600f, Paint().apply { shader = LinearGradient(0f, 0f, 800f, 600f, a, b, Shader.TileMode.CLAMP) })
        c.drawCircle(560f, 200f, 90f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xfffff3c4.toInt() })
        ImageCache.putPreview(id, bmp)
    }

    /** What is on top: the newest dialog, such as a sheet. */
    private fun dialogShot(name: String) {
        settle(); rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        val v = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView
        rule.runOnIdle { save(Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }, name) }
    }
    private fun settle(ms: Long = 500) { rule.waitForIdle(); Thread.sleep(ms); rule.waitForIdle() }
    private fun until(text: String) { repeat(60) { if (runCatching { rule.onNodeWithText(text).assertExists() }.isSuccess) return; Thread.sleep(100); rule.waitForIdle() }; rule.onNodeWithText(text).assertExists() }
    private fun trip(format: String = "portrait") = newProject(format).apply { name = "Goa trip"; buildTemplate(this, TEMPLATES.first { it.k == "clean" }); fillPhotos(this, "trip") }
    private fun exporter(p: app.kainchi.model.Project) = Store(rule.activity).let { store ->
        val d = File(store.dir(p.id), "assets").apply { mkdirs() }
        for ((id, n) in p.assets) ImageCache.get(id)?.let { b -> File(d, n).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) } }
        app.kainchi.data.Exporter(rule.activity, store)
    }
    @Test fun preview() {
        val p = trip(); val x = exporter(p)
        rule.setContent { KainchiTheme { app.kainchi.ui.PreviewScreen(p, x, {}, {}) } }
        until("Back to editing"); settle(); shot("preview")
    }
    @Test fun previewStory() {
        val p = trip("story"); val x = exporter(p)
        rule.setContent { KainchiTheme { app.kainchi.ui.PreviewScreen(p, x, {}, {}) } }
        until("Back to editing"); settle(); shot("preview-story")
    }
    /** The strip is whole at first, then cut, then the ways to post appear. */
    @Test fun export() {
        val p = trip(); val x = exporter(p); rule.mainClock.autoAdvance = false
        rule.setContent { KainchiTheme { app.kainchi.ui.ExportScreen(p, x, {}, {}) } }
        fun drawn() = runCatching { rule.onNodeWithContentDescription("Your ${p.n} slides").assertExists() }.isSuccess
        var n = 0; while (!drawn() && n++ < 100) { Thread.sleep(80); rule.mainClock.advanceTimeByFrame() }
        rule.onNodeWithText("Cutting your slides").assertExists()
        rule.mainClock.advanceTimeBy(700); shot("export-cutting")
        rule.mainClock.autoAdvance = true; until("Share to Instagram"); settle(); shot("export")
        rule.onNodeWithText("Save ${p.n} slides").assertExists()
    }
    @Config(qualifiers = "w360dp-h640dp-xhdpi") @Test fun exportSmallPhone() {
        val p = trip(); p.els.first { it.t == "img" }.src = null; val x = exporter(p)
        rule.setContent { KainchiTheme { app.kainchi.ui.ExportScreen(p, x, {}, {}) } }
        until("Share to Instagram"); settle(); shot("export-small"); rule.onNodeWithText("PNG").assertIsDisplayed()
    }

    @Config(qualifiers = "w914dp-h411dp-land-xxhdpi") @Test fun exportSideways() {
        val p = trip(); val x = exporter(p)
        rule.setContent { KainchiTheme { app.kainchi.ui.ExportScreen(p, x, {}, {}) } }
        until("Share to Instagram"); settle(); shot("export-sideways")
        rule.onNodeWithContentDescription("Your ${p.n} slides").assertIsDisplayed(); rule.onNodeWithText("PNG").assertIsDisplayed()
    }
    @Config(qualifiers = "w914dp-h411dp-land-xxhdpi") @Test fun previewSideways() {
        val p = trip(); val x = exporter(p)
        rule.setContent { KainchiTheme { app.kainchi.ui.PreviewScreen(p, x, {}, {}) } }
        until("Back to editing"); settle(); shot("preview-sideways")
        org.junit.Assert.assertTrue(rule.onNodeWithContentDescription("Slide 1").fetchSemanticsNode().size.width > 200 * rule.density.density)
    }
    @Config(qualifiers = "w914dp-h411dp-land-xxhdpi") @Test fun everyToolFitsSideways() {
        val ed = Editor(trip(), Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        settle(); shot("editor-sideways")
        app.kainchi.ui.TOOLS.forEach { rule.onNodeWithContentDescription(it.label).assertIsDisplayed() }
        rule.onNodeWithContentDescription("Backdrop").performClick(); rule.runOnIdle { org.junit.Assert.assertEquals("bg", ed.tab) }
    }

    private var picked: String? = null; private var started: String? = null; private var deleted: String? = null
    private fun home(projects: List<ProjectMeta>, name: String) {
        rule.setContent { KainchiTheme { HomeScreen(projects, {}, { started = it }, {}, { deleted = it }, onPhotos = { picked = it }) } }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(3000); Thread.sleep(1500); rule.waitForIdle()
        shot(name)
    }
    private fun someProjects(): List<ProjectMeta> = listOf("scrap" to "Goa trip", "clean" to "Jaipur", "torn" to "Long weekend").mapIndexed { i, (k, name) ->
        val f = File.createTempFile("thumb", ".jpg")
        val b = kotlinx.coroutines.runBlocking { app.kainchi.ui.Thumbs.get(TEMPLATES.first { it.k == k }, "portrait", 5 - i) }
        f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        ProjectMeta("p$i", name, 5 - i, "portrait", System.currentTimeMillis() - 3600_000L * (1 + 20 * i), f)
    }

    /** Someone new sees how it works, picks a shape and goes straight to their photos. */
    @Test fun homeFirstTime() {
        home(emptyList(), "home-first")
        rule.onNodeWithText("Choose photos").performClick(); dialogShot("new-post")
        rule.onNodeWithText("Square").performClick(); rule.waitForIdle()
        rule.onAllNodesWithText("Choose photos").onLast().performClick(); rule.waitForIdle()
        org.junit.Assert.assertEquals("square", picked)
    }
    @Config(qualifiers = "+night") @Test fun homeFirstTimeDark() = home(emptyList(), "home-first-dark")
    @Test fun homeWithProjects() = home(someProjects(), "home")
    /** The wall, the projects and the menu, each reached the way a person would. */
    @Test fun pages() {
        home(someProjects(), "home-again")
        rule.onNodeWithContentDescription("Templates").performClick(); settle(3000); shot("wall")
        rule.onNodeWithTag("templates").performTouchInput { swipeUp() }; settle(2000); shot("wall-scrolled")
        val name = rule.onAllNodesWithText("Color border").onFirst(); name.performClick(); settle(1500)
        org.junit.Assert.assertNull(started); rule.onNodeWithText("Go back").performClick(); settle(); rule.onNodeWithText("Use template").assertDoesNotExist(); org.junit.Assert.assertNull(started)
        name.performClick(); settle(1500); rule.onNodeWithText("Use template").performClick(); settle(); org.junit.Assert.assertEquals("border", started)
        rule.onNodeWithContentDescription("Projects").performClick(); settle(800); shot("projects")
        rule.onNodeWithContentDescription("Delete Goa trip").performClick(); dialogShot("ask-delete")
        rule.onNodeWithText("Delete").performClick(); rule.waitForIdle(); org.junit.Assert.assertEquals("p0", deleted)
        rule.onNodeWithContentDescription("Menu").performClick(); settle(); shot("menu")
    }
    @Config(qualifiers = "+night") @Test fun homeWithProjectsDark() = home(someProjects(), "home-dark")
    @Config(qualifiers = "w360dp-h640dp-xhdpi") @Test fun homeSmallPhone() = home(emptyList(), "home-small")
    @Config(qualifiers = "w1000dp-h700dp-land-xhdpi") @Test fun homeTablet() = home(someProjects(), "home-tablet")
    @Config(qualifiers = "w360dp-h640dp-xhdpi") @Test fun editorSmallPhone() = editorWith("editor-small")
    @Config(qualifiers = "w1000dp-h700dp-land-xhdpi") @Test fun editorTablet() = editorWith("editor-tablet")
    private fun editorWith(name: String) {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "scrap" }); fillPhotos(p, name)
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle(); shot(name)
        rule.runOnIdle { ed.tab = "frame" }; rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle(); shot("$name-panel")
    }

    @Test fun editorTemplates() {
        val store = Store(rule.activity)
        for (k in listOf("dump", "scrap", "news")) {
            val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == k })
            var i = 0
            for (e in p.els) if (e.t == "img") { val id = "ph$k$i"; fakePhoto(id, 0, i); p.assets[id] = "$id.jpg"; e.src = id; i++ }
            p.els.firstOrNull { it.t == "img" }?.fp = "golden"
            // full-size slides
            for (s in 0 until p.n) save(Render.renderBitmap(p, { ImageCache.get(it) }, .5f, s * p.W, p.W, Ph.NONE), "slide-$k-${s + 1}")
            save(Render.renderBitmap(p, { ImageCache.get(it) }, .3f, 0f, p.TW, Ph.NONE), "strip-$k")
        }
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "scrap" })
        val ed = Editor(p, store, MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle(); Thread.sleep(500); rule.waitForIdle()
        shot("editor")
        rule.runOnIdle { ed.tab = "tpl" }
        rule.waitForIdle(); Thread.sleep(2500); rule.waitForIdle()
        shot("editor-templates")
        rule.runOnIdle { ed.tab = null; ed.select(p.els.first { it.t == "text" }.id) }
        rule.waitForIdle(); shot("editor-text")
    }

    /** Tapping a template only shows it: every slide can be swiped, and nothing changes until it is used. */
    private fun look(name: String) {
        val p = newProject("portrait"); p.n = 5; buildTemplate(p, TEMPLATES.first { it.k == "scrap" }); val ed = Editor(p, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.runOnIdle { ed.applyTemplate("headline") }; settle(1500); shot(name)
        rule.onNodeWithTag("slides").performTouchInput { swipeLeft() }; settle(); rule.onNodeWithText("2/5").assertExists()
        rule.onNodeWithContentDescription("The whole template, 5 slides").performTouchInput { click(centerRight - androidx.compose.ui.geometry.Offset(20f, 0f)) }; settle(); rule.onNodeWithText("5/5").assertExists(); shot("$name-last")
        rule.onNodeWithText("Go back").performClick(); settle(); org.junit.Assert.assertEquals("scrap", p.tpl)
        rule.runOnIdle { ed.applyTemplate("headline") }; settle(); rule.onNodeWithText("Use template").performClick(); settle(); org.junit.Assert.assertEquals("headline", p.tpl); org.junit.Assert.assertEquals(5, p.n)
    }
    @Test fun templateLook() = look("look")
    @Config(qualifiers = "w360dp-h640dp-xhdpi") @Test fun templateLookSmall() = look("look-small")
    @Config(qualifiers = "w1000dp-h700dp-land-xhdpi") @Test fun templateLookTablet() = look("look-tablet")

    /** Save and a tap elsewhere keep the new name, Cancel brings the old one back. */
    @Test fun renaming() {
        val p = newProject("portrait").apply { name = "Headline"; buildTemplate(this, TEMPLATES.first { it.k == "headline" }) }; val ed = Editor(p, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        fun type(s: String) { rule.onNodeWithText(p.name).performClick(); settle(200); rule.onNodeWithContentDescription("Project name").performTextReplacement(s); settle(200) }
        settle(); shot("name"); type("Metro story"); shot("naming"); org.junit.Assert.assertEquals("Headline", p.name)
        rule.onNodeWithText("Save").performClick(); settle(200); org.junit.Assert.assertEquals("Metro story", p.name); rule.onNodeWithText("Metro story").assertExists()
        type("Nope"); rule.onNodeWithText("Cancel").performClick(); settle(200); org.junit.Assert.assertEquals("Metro story", p.name)
        type("  "); rule.onNodeWithText("Save").performClick(); settle(200); org.junit.Assert.assertEquals("Metro story", p.name)
        type("Tapped away"); rule.onRoot().performTouchInput { click(center) }; settle(200); org.junit.Assert.assertEquals("Tapped away", p.name)
    }

    @Test fun newTemplates() {
        for (t in TEMPLATES.filter { it.cat in setOf("news", "memes", "stories", "guides") }) for (f in listOf("square", "story")) {
            val p = newProject(f); p.n = 6; buildTemplate(p, t); save(Render.renderBitmap(p, { null }, .15f, 0f, p.TW, Ph.SAMPLE), "posts-$f-${t.k}")
        }
        for (t in TEMPLATES.filter { it.cat != "classic" }) {
            val p = newProject("portrait"); p.n = t.n; buildTemplate(p, t); fillPhotos(p, t.k)
            save(Render.renderBitmap(p, { ImageCache.get(it) }, .3f, 0f, p.TW, Ph.NONE), "new-${t.k}")
        }
    }

    @Test fun emptyEditor() {
        val ed = Editor(newProject("story"), Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle(); shot("editor-empty")
        rule.runOnIdle { ed.addText("retro"); ed.addShape("star"); ed.addSticker("🔥") }
        rule.waitForIdle(); shot("editor-added")
        rule.runOnIdle { ed.select(null); ed.tab = "bg" }
        rule.waitForIdle(); shot("editor-bg")
    }

    private fun fillPhotos(p: app.kainchi.model.Project, tag: String) {
        var i = 0
        for (e in p.els) if (e.t == "img") { val id = "ph$tag$i"; fakePhoto(id, 0, i); p.assets[id] = "$id.jpg"; e.src = id; i++ }
    }

    @Test fun transitions() {
        for (k in listOf("torn", "zine")) {
            val p = newProject("portrait"); p.n = 3; buildTemplate(p, TEMPLATES.first { it.k == k }); fillPhotos(p, k)
            save(Render.renderBitmap(p, { ImageCache.get(it) }, .3f, 0f, p.TW, Ph.NONE), "strip-$k")
        }
        // every transition style, one per seam
        val p = newProject("portrait"); p.n = TRANS.size + 1; buildTemplate(p, TEMPLATES.first { it.k == "bleed" }); fillPhotos(p, "all")
        TRANS.forEachIndexed { i, (k, _) -> p.els += transEl(k, i + 1, Dims(p.W, p.H, p.n), 40 + i) }
        save(Render.renderBitmap(p, { ImageCache.get(it) }, .2f, 0f, p.TW, Ph.NONE), "strip-trans")
        // photo edges
        val q = newProject("square"); q.n = 2; buildTemplate(q, TEMPLATES.first { it.k == "grid4" }); fillPhotos(q, "edge"); q.bg.c[0] = "#2b2d42"
        q.els.filter { it.t == "img" }.forEachIndexed { i, e -> e.edge = EDGES[1 + i % 5].first; e.shadow = true; e.seed = 9 + i }
        save(Render.renderBitmap(q, { ImageCache.get(it) }, .3f, 0f, q.TW, Ph.NONE), "strip-edges")

        val ep = newProject("portrait"); buildTemplate(ep, TEMPLATES.first { it.k == "torn" }); fillPhotos(ep, "ed")
        val ed = Editor(ep, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        shot("editor-torn")
        rule.runOnIdle { ed.tab = "trans" }
        rule.waitForIdle(); shot("editor-trans")
        rule.runOnIdle { ed.applyTrans("scallop") }
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle(); shot("editor-trans2")
        rule.runOnIdle { ed.select(ep.els.first { it.t == "trans" }.id) }
        rule.waitForIdle(); shot("editor-trans-selected")
        rule.runOnIdle { ed.select(null); ed.tab = null }
        rule.waitForIdle()
        // the slide rail goes to a slide, adds one and takes it away again
        rule.onNodeWithContentDescription("Slide 2").performClick(); rule.waitForIdle()
        org.junit.Assert.assertEquals(1, ed.curSlide())
        val n = ep.n
        rule.onNodeWithContentDescription("Add a slide").performClick(); rule.waitForIdle()
        org.junit.Assert.assertEquals(n + 1, ep.n)
        rule.onNodeWithContentDescription("Delete this slide").performClick(); rule.waitForIdle()
        org.junit.Assert.assertEquals(n, ep.n)
        // a tool with tabs opens its first one, and the others are a tap away
        rule.onNodeWithContentDescription("Layout").performClick(); rule.waitForIdle(); org.junit.Assert.assertEquals("tpl", ed.tab)
        rule.onNodeWithText("Grids").performClick(); rule.waitForIdle(); org.junit.Assert.assertEquals("layout", ed.tab); shot("editor-grids")
        rule.onNodeWithText("Size").performClick(); rule.waitForIdle(); org.junit.Assert.assertEquals("canvas", ed.tab); shot("editor-size")
        rule.onNodeWithContentDescription("Layout").performClick(); rule.waitForIdle(); org.junit.Assert.assertNull(ed.tab)
    }

    @Config(qualifiers = "+night") @Test fun darkEditor() {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "black" })
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle()
        val e = p.els.first { it.t == "img" }
        rule.runOnIdle { ed.select(e.id) }
        rule.waitForIdle()
        // a live slider edit must show straight away
        rule.runOnIdle { ed.edit(true) { e.bw = 37f } }
        rule.waitForIdle()
        rule.onNodeWithText("37").assertExists()
        shot("editor-dark")
        rule.runOnIdle { ed.select(null) }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Photos").performClick()
        rule.waitForIdle(); org.junit.Assert.assertEquals("photo", ed.tab); shot("editor-dark-photos")
    }

    @Test fun deleteSlideKeepsContent() {
        val p = newProject("portrait"); p.n = 5; buildTemplate(p, TEMPLATES.first { it.k == "black" })
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        val texts = p.els.count { it.t == "text" }
        p.els.filter { it.t == "img" }[2].src = "x"
        val last = p.els.first { it.t == "text" && it.x >= 4 * p.W }
        ed.removeSlide(2); ed.removeSlide(3)
        org.junit.Assert.assertEquals(3, p.n)
        org.junit.Assert.assertEquals(texts, p.els.count { it.t == "text" })
        org.junit.Assert.assertTrue(p.els.any { it.src == "x" })
        org.junit.Assert.assertTrue(p.els.all { it.x + it.w <= p.TW + 1 })
        org.junit.Assert.assertTrue(last.x < p.TW)
    }

    /** Opens the template [k], brings in [photos] photos and hands over the editor. */
    private fun picked(k: String, photos: Int): Editor {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == k })
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        for (i in 0 until photos) { val id = "fill$i"; fakePhoto(id, 0, i); p.assets[id] = "$id.jpg" }
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        settle(200); rule.runOnIdle { org.junit.Assert.assertNull(ed.fillLabel()); ed.onPhotos((0 until photos).map { app.kainchi.data.Imported("fill$it", 800, 600) }, null) }
        settle(300); return ed
    }

    @Test fun fillFramesInOneTap() {
        val ed = picked("clean", 6)
        rule.onNodeWithText("Fill all 3 frames").assertIsDisplayed(); shot("fill")
        // out of the way for other tools and while something else is selected, there when the panel is small
        rule.runOnIdle { ed.tab = "text" }; settle(300); rule.onNodeWithText("Fill all 3 frames").assertDoesNotExist()
        rule.runOnIdle { ed.tab = "photo"; ed.select(ed.p.els.first { it.t != "img" }.id) }; settle(300); rule.onNodeWithText("Fill all 3 frames").assertDoesNotExist()
        // an empty frame is exactly what it fills, so it stays for that one
        rule.runOnIdle { ed.select(ed.p.els.first { it.t == "img" }.id) }; settle(300); rule.onNodeWithText("Fill all 3 frames").assertIsDisplayed()
        rule.runOnIdle { ed.select(null); ed.tab = "photo"; ed.sheet = app.kainchi.editor.Sheet.MIN }; settle(300); rule.onNodeWithText("Fill all 3 frames").assertIsDisplayed()
        rule.onNodeWithText("Fill all 3 frames").performClick(); settle(300); shot("fill-done")
        org.junit.Assert.assertEquals(listOf("fill0", "fill1", "fill2"), ed.p.els.filter { it.t == "img" }.sortedBy { it.x }.map { it.src })
        rule.onNodeWithText("Fill all 3 frames").assertDoesNotExist()
        rule.runOnIdle { ed.undo() }; settle(300); rule.onNodeWithText("Fill all 3 frames").assertIsDisplayed()
        // placing one by hand leaves the rest to the button
        rule.runOnIdle { ed.placeFromTray("fill4") }; settle(300); rule.onNodeWithText("Fill both frames").assertIsDisplayed()
    }
    @Test fun fillAgainAfterTakingPhotosOut() {
        val ed = picked("clean", 6)
        fun frames() = ed.p.els.filter { it.t == "img" }.sortedBy { it.x }
        fun photos() = frames().map { it.src }
        val all = listOf("fill0", "fill1", "fill2"); rule.onNodeWithText("Fill 3 empty frames").performClick(); settle(300); org.junit.Assert.assertEquals(all, photos())
        fun takeOut(i: Int) { rule.runOnIdle { ed.select(frames()[i].id) }; settle(200); rule.onNodeWithContentDescription("Take photo out").performClick(); settle(300) }
        // the photo comes out, the frame stays, and both buttons offer to fill it
        takeOut(1); org.junit.Assert.assertEquals(listOf("fill0", null, "fill2"), photos()); rule.onNodeWithText("Fill the empty frame").assertIsDisplayed(); shot("refill-out")
        rule.runOnIdle { ed.select(null); ed.tab = "photo" }; settle(300); rule.onNodeWithText("Fill the empty frame").assertIsDisplayed(); shot("refill-panel")
        rule.onNodeWithText("Fill 1 empty frame").performClick(); settle(300); org.junit.Assert.assertEquals(all, photos())
        // whatever the order, each photo goes back to its own frame
        takeOut(2); takeOut(0); rule.onNodeWithText("Fill both frames").performClick(); settle(300); org.junit.Assert.assertEquals(all, photos())
        // a second delete removes the frame, and undo brings back the frame and then its photo
        takeOut(0); rule.onNodeWithContentDescription("Delete").performClick(); settle(200); org.junit.Assert.assertEquals(listOf("fill1", "fill2"), photos())
        rule.runOnIdle { ed.undo(); ed.undo() }; settle(200); org.junit.Assert.assertEquals(all, photos())
        // a photo put straight on the canvas goes at once
        rule.runOnIdle { ed.select(null); ed.placeFromTray("fill4") }; settle(200); org.junit.Assert.assertEquals(4, frames().size)
        rule.runOnIdle { ed.select(ed.p.els.last().id) }; settle(200); rule.onNodeWithContentDescription("Delete").performClick(); settle(200); org.junit.Assert.assertEquals(all, photos())
    }
    @Test fun fillWithFewerPhotosThanFrames() {
        val ed = picked("dump", 2); val before = ed.emptyFrames()
        rule.onNodeWithText("Fill 2 frames").performClick(); settle(300)
        org.junit.Assert.assertEquals(before - 2, ed.emptyFrames()); rule.onNodeWithText("Fill 2 frames").assertDoesNotExist()
    }
    @Config(qualifiers = "w360dp-h640dp-xhdpi") @Test fun fillSmallPhone() { picked("clean", 6); rule.onNodeWithText("Fill all 3 frames").assertIsDisplayed(); shot("fill-small") }
    @Config(qualifiers = "w914dp-h411dp-land-xxhdpi") @Test fun fillSideways() { picked("clean", 6); rule.onNodeWithText("Fill all 3 frames").assertIsDisplayed(); shot("fill-sideways") }
    @Config(qualifiers = "+night") @Test fun fillDark() { picked("dump", 4); rule.onNodeWithText("Fill 4 frames").assertIsDisplayed(); shot("fill-dark") }

    @Test fun trayDragAndDrop() {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "split" })
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        for (k in 0 until 6) { val id = "tray$k"; fakePhoto(id, 0, k); p.assets[id] = "$id.jpg" }
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle()
        rule.runOnIdle { ed.onPhotos((0 until 6).map { app.kainchi.data.Imported("tray$it", 800, 600) }, null) }
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        shot("tray")
        // tap fills the next empty frame
        rule.onAllNodesWithContentDescription("Photo, not used yet. Drag onto the canvas")[0].performClick()
        rule.waitForIdle()
        org.junit.Assert.assertEquals(1, ed.uses("tray0"))
        // drag a photo up onto a frame on the canvas
        val target = rule.runOnIdle { ed.p.els.filter { it.t == "img" && it.src == null }.first { it.x < ed.p.W } }
        val tgt = rule.runOnIdle { Offset(ed.stageOrigin.x + ed.ox + (target.x + target.w / 2) * ed.z, ed.stageOrigin.y + ed.oy + (target.y + target.h / 2) * ed.z) }
        val node = rule.onAllNodesWithContentDescription("Photo, not used yet. Drag onto the canvas")[1]
        val b = node.fetchSemanticsNode().positionInRoot
        node.performTouchInput { down(center); moveBy(Offset(0f, -40f)); moveBy(Offset(0f, -40f)) }
        rule.waitForIdle()
        node.performTouchInput { moveTo(tgt - b) }
        rule.waitForIdle(); Thread.sleep(200); rule.waitForIdle()
        shot("tray-dragging")
        val hover = ed.dropHover
        org.junit.Assert.assertNotNull(hover)
        node.performTouchInput { up() }
        rule.waitForIdle()
        org.junit.Assert.assertEquals("tray2", ed.p.els.first { it.id == hover }.src)
        org.junit.Assert.assertNull(ed.trayDrag)
        shot("tray-dropped")
    }

    @Config(qualifiers = "+night") @Test fun selectPhoto() {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "clean" })
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        for (k in 0 until 4) { val id = "sel$k"; fakePhoto(id, 0xffff7d5a.toInt(), 0xff2b2d42.toInt()); p.assets[id] = "$id.jpg" }
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle()
        val f = p.els.first { it.t == "img" }
        rule.runOnIdle { ed.onPhotos((0 until 4).map { app.kainchi.data.Imported("sel$it", 800, 600) }, f.id) }
        rule.waitForIdle()
        val c = rule.runOnIdle { Offset(ed.ox + (f.x + f.w / 2) * ed.z, ed.oy + (f.y + f.h / 2) * ed.z) }
        rule.onNodeWithContentDescription("canvas").performTouchInput { down(c); up() }
        rule.waitForIdle(); Thread.sleep(400); rule.waitForIdle()
        shot("select-photo")
    }

    @Test fun framesGallery() {
        val p = newProject("square"); p.n = 4
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        app.kainchi.model.FRAMES.forEachIndexed { i, f ->
            p.els += app.kainchi.model.frameEl(40f + (i % 10) * 430f, 40f + (i / 10) * 520f, 370f, 450f).apply { seed = 9; dress(f.key) }
            org.junit.Assert.assertEquals(f.key, p.els.last().frameKey())
        }
        fillPhotos(p, "fr")
        save(Render.renderBitmap(p, { ImageCache.get(it) }, .4f, 0f, p.TW, Ph.NONE), "strip-frames")
        val q = newProject("portrait"); val eq = Editor(q, Store(rule.activity), MainScope(), host)
        val shown = androidx.compose.runtime.mutableStateOf(eq)
        rule.setContent { KainchiTheme { androidx.compose.runtime.key(shown.value) { EditorScreen(shown.value, {}, {}, {}, {}, null, {}) } } }
        rule.waitForIdle()
        rule.runOnIdle { eq.tab = "frame" }
        rule.waitForIdle(); Thread.sleep(600); rule.waitForIdle(); shot("frames")
        rule.onNodeWithText("Empty frame").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("frames").performScrollToNode(hasText("Torn paper")); rule.onNodeWithText("Torn paper").performClick()
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        org.junit.Assert.assertEquals("ripmat", eq.selEl()!!.frame)
        shot("frame-added")
        // on a photo, the same row dresses that photo
        val r = trip(); val er = Editor(r, Store(rule.activity), MainScope(), host); shown.value = er; rule.waitForIdle()
        rule.runOnIdle { er.fitView(0) }; rule.onNodeWithContentDescription("Frames").performClick(); rule.waitForIdle()
        val e = r.els.first { it.t == "img" }; val n = r.els.size
        rule.runOnIdle { er.select(e.id); er.openFrames() }; settle()
        val f = app.kainchi.model.FRAMES.first { it.key == "gilt" }
        rule.onNodeWithTag("frames").performScrollToNode(hasText(f.label)); rule.onNodeWithText(f.label).performClick(); settle(700)
        org.junit.Assert.assertEquals("gilt", e.frame); org.junit.Assert.assertEquals(n, r.els.size); shot("frame-tried")
    }

    @Test fun singleTears() {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "torn" }); fillPhotos(p, "tear")
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle()
        val seams = p.els.count { it.onSeam }
        rule.runOnIdle { ed.fitView(1); ed.tab = "trans" }
        rule.waitForIdle(); shot("tears-panel")
        rule.runOnIdle {
            p.els.removeAll { it.t == "img" && it.x + it.w / 2 in p.W..2 * p.W }
            p.els.add(0, app.kainchi.model.frameEl(p.W, 0f, p.W, 500f)); p.els.add(0, app.kainchi.model.frameEl(p.W, 500f, p.W, p.H - 500f))
            fillPhotos(p, "tear"); ed.addTear("h")
        }
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        val t = ed.selEl()!!
        org.junit.Assert.assertEquals(500f, t.y + t.h / 2, 1f) // lands where the photos meet
        shot("tear-across")
        // changing every slide edge leaves the single tear alone
        rule.runOnIdle { ed.applyTrans("wave"); ed.setN(4) }
        org.junit.Assert.assertTrue(t in p.els)
        org.junit.Assert.assertEquals(seams + 1, p.els.count { it.onSeam })
        rule.runOnIdle { ed.removeTrans() }
        org.junit.Assert.assertEquals(1, p.els.count { it.t == "trans" })
    }

    @Test fun cutOutPerson() {
        // a stand-in for the model that knows this "person" by their color
        app.kainchi.data.Cutout.model = app.kainchi.data.PersonModel { px -> FloatArray(px.size) { val c = px[it]; if ((c shr 16 and 255) > 200 && (c and 255) < 90) 1f else 0f } }
        val bmp = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888); val c = Canvas(bmp)
        c.drawColor(0xff3a6ea5.toInt())
        val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xfff06040.toInt() }
        c.drawCircle(500f, 300f, 110f, red); c.drawRoundRect(360f, 400f, 640f, 800f, 80f, 80f, red)
        c.drawCircle(1100f, 80f, 12f, red) // a speck that must go
        val p = newProject("portrait"); val store = Store(rule.activity)
        p.assets["me"] = "me.png"; ImageCache.putPreview("me", bmp)
        java.io.File(store.dir(p.id), "assets").apply { mkdirs() }.let { d -> java.io.File(d, "me.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        val ed = Editor(p, store, MainScope(), host)
        val e = app.kainchi.model.frameEl(100f, 200f, 800f, 700f) { src = "me"; r = 12f; cz = 1.3f; cx = -.4f; frame = "mat"; shadow = true }; p.els += e
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle()
        fun waitCut() {
            var n = 0; while (ed.cutting && n++ < 200) { Thread.sleep(100); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle() }
            org.junit.Assert.assertFalse(ed.cutting); rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        }
        rule.runOnIdle { ed.select(e.id) }
        rule.waitForIdle(); shot("cut-before")
        rule.onNodeWithText("Lift to the front").performClick(); waitCut()
        org.junit.Assert.assertEquals(2, p.els.size)
        val top = p.els.last(); org.junit.Assert.assertNotNull(top.cut); org.junit.Assert.assertEquals(top.id, ed.sel)
        org.junit.Assert.assertEquals(280f / 610f, top.w / top.h, .03f)
        rule.runOnIdle { ed.edit { top.bw = 14f; top.shadow = true } }
        rule.waitForIdle(); shot("cut-lifted")
        org.junit.Assert.assertEquals(listOf("me"), ed.trayPhotos())
        // replace the background, then bring it back: the frame returns to where it was
        val x = e.x; val w = e.w; val h = e.h
        rule.runOnIdle { ed.del(); ed.select(e.id); ed.cutOut(false) }; waitCut()
        org.junit.Assert.assertNotNull(e.cut); shot("cut-replaced")
        rule.runOnIdle { ed.bringBackground() }
        org.junit.Assert.assertEquals(x, e.x, .5f); org.junit.Assert.assertEquals(w, e.w, .5f); org.junit.Assert.assertEquals(h, e.h, .5f)
        org.junit.Assert.assertEquals("mat", e.frame); org.junit.Assert.assertEquals("me", e.src)
        app.kainchi.data.Cutout.model = null
    }

    /** Two fingers and one finger on a photo change what the frame shows, never the frame. */
    @Test fun photoZoomsInsideItsFrame() {
        val p = newProject("portrait"); fakePhoto("zoom", 0xffff7d5a.toInt(), 0xff2b2d42.toInt()); p.assets["zoom"] = "zoom.jpg"
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle()
        val e = El(t = "img").apply { id = "z"; src = "zoom"; x = 200f; y = 300f; w = 640f; h = 640f; r = 20f; flip = true }
        rule.runOnIdle { p.els.add(e); ed.commit(); ed.select("z") }
        rule.waitForIdle(); shot("photo-selected")
        val c = Offset(ed.ox + 520f * ed.z, ed.oy + 620f * ed.z)
        fun frame() = listOf(e.x, e.y, e.w, e.h, e.r)
        val was = frame()
        rule.runOnIdle {
            ed.pointerDown(1, c + Offset(-40f, 0f)); ed.pointerMove(1, c + Offset(-41f, 0f))
            ed.pointerDown(2, c + Offset(39f, 0f)); ed.pointerMove(2, c + Offset(119f, 0f))
            ed.pointerUp(2); ed.pointerUp(1)
        }
        assert(e.cz > 1.9f && e.cz < 2.1f) { "zoom ${e.cz}" }; assert(frame() == was) { "frame ${frame()} was $was" }; assert(ed.cropMode)
        rule.waitForIdle(); shot("photo-adjusting")
        // a drag moves the photo with the finger, also when it is turned and mirrored
        rule.runOnIdle { ed.edit { e.cx = 0f; e.cy = 0f } }
        rule.runOnIdle { ed.pointerDown(3, c); ed.pointerMove(3, c + Offset(30f, 0f)); ed.pointerUp(3) }
        assert(e.cx > 0f) { "mirrored photo moved the wrong way: ${e.cx}" }; assert(frame() == was)
        rule.onNodeWithText("Reset").performClick(); rule.waitForIdle()
        assert(e.cz == 1f && e.cx == 0f && e.cy == 0f)
        rule.runOnIdle { ed.undo() }; rule.waitForIdle()
        assert(p.els.isNotEmpty())
        rule.onNodeWithText("Done").performClick(); rule.waitForIdle()
        assert(!ed.cropMode)
        rule.onNodeWithText("Zoom and move photo").performClick(); rule.waitForIdle()
        assert(ed.cropMode)
        // a tap outside the photo finishes
        rule.runOnIdle { ed.pointerDown(4, Offset(ed.ox + 40f * ed.z, ed.oy + 40f * ed.z)); ed.pointerUp(4) }
        assert(!ed.cropMode)
    }

    @Test fun startCardCanBeClosed() {
        val ed = Editor(newProject("portrait"), Store(rule.activity), MainScope(), host)
        app.kainchi.ui.Look.matchWallpaper(true); rule.setContent { KainchiTheme { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle(); shot("start-card")
        rule.onNodeWithContentDescription("Close and start from scratch").performClick()
        rule.waitForIdle(); rule.onNodeWithText("Start with").assertDoesNotExist(); shot("start-closed")
    }
}
