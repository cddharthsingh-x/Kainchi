package app.kainchi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import app.kainchi.model.Dims
import app.kainchi.model.EDGES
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
        val bmp = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRect(0f, 0f, 800f, 600f, Paint().apply { shader = LinearGradient(0f, 0f, 800f, 600f, a, b, Shader.TileMode.CLAMP) })
        c.drawCircle(560f, 200f, 90f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xfffff3c4.toInt() })
        ImageCache.putPreview(id, bmp)
    }

    @Test fun home() {
        rule.setContent {
            KainchiTheme(false) {
                HomeScreen(listOf(ProjectMeta("a", "Goa trip", 5, "portrait", System.currentTimeMillis() - 3600_000, null)), false, {}, {}, {}, {}, {}, SnackbarHostState())
            }
        }
        rule.waitForIdle(); Thread.sleep(1500); rule.waitForIdle()
        shot("home")
    }

    @Test fun editorTemplates() {
        val store = Store(rule.activity)
        for (k in listOf("dump", "scrap", "news")) {
            val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == k })
            var i = 0
            for (e in p.els) if (e.t == "img") { val id = "ph$k$i"; fakePhoto(id, listOf(0xffff7d5a, 0xff3fa58b, 0xff4e7cf6, 0xffffb547)[i % 4].toInt(), 0xff2b2d42.toInt()); p.assets[id] = "$id.jpg"; e.src = id; i++ }
            p.els.firstOrNull { it.t == "img" }?.fp = "golden"
            // full-size slides
            for (s in 0 until p.n) save(Render.renderBitmap(p, { ImageCache.get(it) }, .5f, s * p.W, p.W, Ph.NONE), "slide-$k-${s + 1}")
            save(Render.renderBitmap(p, { ImageCache.get(it) }, .3f, 0f, p.TW, Ph.NONE), "strip-$k")
        }
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "scrap" })
        val ed = Editor(p, store, MainScope(), host)
        rule.setContent { KainchiTheme(false) { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle(); Thread.sleep(500); rule.waitForIdle()
        shot("editor")
        rule.runOnIdle { ed.tab = "tpl" }
        rule.waitForIdle(); Thread.sleep(2500); rule.waitForIdle()
        shot("editor-templates")
        rule.runOnIdle { ed.tab = null; ed.select(p.els.first { it.t == "text" }.id) }
        rule.waitForIdle(); shot("editor-text")
    }

    @Test fun emptyEditor() {
        val ed = Editor(newProject("story"), Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme(false) { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
        rule.waitForIdle(); shot("editor-empty")
        rule.runOnIdle { ed.addText("retro"); ed.addShape("star"); ed.addSticker("🔥") }
        rule.waitForIdle(); shot("editor-added")
        rule.runOnIdle { ed.select(null); ed.tab = "bg" }
        rule.waitForIdle(); shot("editor-bg")
    }

    private fun fillPhotos(p: app.kainchi.model.Project, tag: String) {
        var i = 0
        for (e in p.els) if (e.t == "img") { val id = "ph$tag$i"; fakePhoto(id, listOf(0xffff7d5a, 0xff3fa58b, 0xff4e7cf6, 0xffffb547)[i % 4].toInt(), 0xff2b2d42.toInt()); p.assets[id] = "$id.jpg"; e.src = id; i++ }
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
        rule.setContent { KainchiTheme(false) { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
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
        rule.onNodeWithContentDescription("Add").performClick()
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle(); shot("editor-addmenu")
    }

    @Test fun darkEditor() {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "black" })
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        rule.setContent { KainchiTheme(false) { androidx.compose.material3.MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) { EditorScreen(ed, {}, {}, {}, {}, null, {}) } } }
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
        rule.onNodeWithContentDescription("Add").performClick()
        rule.waitForIdle(); shot("editor-dark-add")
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

    @Test fun trayDragAndDrop() {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "split" })
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        for (k in 0 until 6) { val id = "tray$k"; fakePhoto(id, listOf(0xffff7d5a, 0xff3fa58b, 0xff4e7cf6, 0xffffb547)[k % 4].toInt(), 0xff2b2d42.toInt()); p.assets[id] = "$id.jpg" }
        rule.setContent { KainchiTheme(false) { EditorScreen(ed, {}, {}, {}, {}, null, {}) } }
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
        val tgt = rule.runOnIdle { androidx.compose.ui.geometry.Offset(ed.stageOrigin.x + ed.ox + (target.x + target.w / 2) * ed.z, ed.stageOrigin.y + ed.oy + (target.y + target.h / 2) * ed.z) }
        val node = rule.onAllNodesWithContentDescription("Photo, not used yet. Drag onto the canvas")[1]
        val b = node.fetchSemanticsNode().positionInRoot
        node.performTouchInput { down(center); moveBy(androidx.compose.ui.geometry.Offset(0f, -40f)); moveBy(androidx.compose.ui.geometry.Offset(0f, -40f)) }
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

    @Test fun selectPhotoHidesAdd() {
        val p = newProject("portrait"); buildTemplate(p, TEMPLATES.first { it.k == "clean" })
        val ed = Editor(p, Store(rule.activity), MainScope(), host)
        for (k in 0 until 4) { val id = "sel$k"; fakePhoto(id, 0xffff7d5a.toInt(), 0xff2b2d42.toInt()); p.assets[id] = "$id.jpg" }
        rule.setContent { KainchiTheme(false) { androidx.compose.material3.MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) { EditorScreen(ed, {}, {}, {}, {}, null, {}) } } }
        rule.waitForIdle()
        val f = p.els.first { it.t == "img" }
        rule.runOnIdle { ed.onPhotos((0 until 4).map { app.kainchi.data.Imported("sel$it", 800, 600) }, f.id) }
        rule.waitForIdle()
        val c = rule.runOnIdle { androidx.compose.ui.geometry.Offset(ed.ox + (f.x + f.w / 2) * ed.z, ed.oy + (f.y + f.h / 2) * ed.z) }
        rule.onNodeWithContentDescription("canvas").performTouchInput { down(c); up() }
        rule.waitForIdle(); Thread.sleep(400); rule.waitForIdle()
        shot("select-photo")
    }
}
