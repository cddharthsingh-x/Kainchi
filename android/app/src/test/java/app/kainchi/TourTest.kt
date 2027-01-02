package app.kainchi

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import app.kainchi.model.FEATURED
import app.kainchi.ui.Look
import app.kainchi.ui.PAPERS
import app.kainchi.ui.Touring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

/** The tutorial, walked through with a finger by someone who opens Kainchi for the first time. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class TourTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val out = File("build/shots").apply { mkdirs() }
    private val prefs get() = app.getSharedPreferences("kainchi", Context.MODE_PRIVATE)
    private lateinit var vm: AppVM
    private var name = "tour"; private var count = 0

    /** A phone that has never seen Kainchi. The library that makes view models would hand out the app of the first test, with all it had saved. */
    @Before fun fresh() {
        ViewModelProvider.AndroidViewModelFactory::class.java.let { f -> f.declaredFields.first { it.type == f }.apply { isAccessible = true }.set(null, null) }
        Robolectric.setupContentProvider(FakeGallery::class.java, "fake.gallery"); Look.pick(PAPERS[0]); rule.mainClock.autoAdvance = false
    }

    private fun save(b: Bitmap, label: String) = File(out, "$name-${"%02d".format(count++)}-$label.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    private fun shot(label: String) = save(rule.onAllNodes(isRoot()).onFirst().captureToImage().asAndroidBitmap(), label)
    private fun dialogShot(label: String) { val v = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView
        rule.runOnUiThread { val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); b.eraseColor(0xffffffff.toInt()); v.draw(android.graphics.Canvas(b)); save(b, label) } }
    private fun run(ms: Int) { repeat(ms / 16) { rule.mainClock.advanceTimeByFrame(); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16)) } }
    private fun until(what: String, ok: () -> Boolean) { repeat(400) { run(32); if (ok()) return; Thread.sleep(8) }; runCatching { shot("STUCK") }; throw AssertionError("timed out: $what, at step ${vm.tour.index}") }
    private fun has(text: String) = runCatching { rule.onNodeWithText(text).assertExists() }.isSuccess
    private fun finger(o: Offset, by: Offset = Offset.Zero) {
        val root = rule.onAllNodes(isRoot()).onFirst(); root.performTouchInput { down(o) }; run(32)
        if (by != Offset.Zero) repeat(12) { root.performTouchInput { moveBy(by / 12f) }; run(16) }
        root.performTouchInput { up() }; run(48)
    }
    private fun tap(spot: String) = finger(Touring.at(spot)!!.center)
    private fun step(i: Int, label: String) { until("step $i") { vm.tour.index == i && !vm.tour.busy }; run(900); shot(label) }

    private fun open(block: (ActivityScenario<MainActivity>) -> Unit) = ActivityScenario.launch(MainActivity::class.java).use { sc ->
        sc.onActivity { vm = ViewModelProvider(it)[AppVM::class.java] }
        until("loaded") { vm.loaded }; block(sc)
    }
    private fun welcome() { until("welcome") { vm.tour.greeting && has("Show me") }; run(1700); dialogShot("welcome"); rule.onNodeWithText("Show me").performClick(); until("started") { vm.tour.on }; step(0, "pick") }

    /** All seven moves. [photos] are picked from the gallery, or the samples are used. */
    private fun walk(photos: Int = 0) = open {
        welcome()
        // a tap anywhere else does nothing
        val at = rule.onNodeWithContentDescription("Menu").fetchSemanticsNode().boundsInRoot.center; finger(at); run(600); assertFalse(has("Appearance")); assertTrue(vm.tour.on)
        finger(Touring.at("flow")!!.center); until("the look") { Touring.at("use") != null }; step(1, "look"); tap("use"); step(2, "photo")
        val ed = vm.editor!!; assertEquals(0, ed.sel?.length ?: 0)
        if (photos == 0) rule.onNodeWithText("Use sample photos").performClick()
        else {
            val e = vm.tour.empty()!!; finger(vm.tour.middle(e)); run(100)
            assertEquals(1, shadowOf(app as android.app.Application).nextStartedActivityForResult?.let { 1 } ?: 0)
            val uris = (0 until photos).map { i -> File("../../samples/trip/${listOf("latte", "dunes", "sail")[i]}.jpg").copyTo(File(app.cacheDir, "own$i.jpg"), true); Uri.parse("content://fake.gallery/own$i.jpg") }
            rule.runOnUiThread { vm.onPicked(uris, e.id) }; until("placed") { vm.tour.index > 2 }; run(900); shot("own")
            if (photos > 1) { assertEquals(3, vm.tour.index); assertEquals(1, vm.tour.cuts); tap("fill"); until("filled") { vm.tour.index == 4 }; run(900); shot("room") }
            assertEquals(4, vm.tour.index); rule.onNodeWithText("Use sample photos").performClick()
        }
        step(5, "line"); assertEquals(0, vm.tour.gaps())
        // not far enough, then over the line
        assertEquals(2, vm.tour.cuts); val (from, to) = vm.tour.way(); val way = to - from
        finger(from, Offset(-60f, 6f)); run(300); assertEquals(5, vm.tour.index); assertTrue(has("A little further, until it lies on both sides of the dashed line.")); shot("line-short")
        finger(vm.tour.way().first, way + Offset(60f, 0f)); step(6, "frame")
        tap("tool:Frames"); step(7, "frames"); val before = vm.tour.looks(); finger(vm.tour.nextFrame()!!); run(700); shot("frames-done"); assertTrue(before != vm.tour.looks()); step(8, "text")
        tap("tool:Text"); step(9, "styles"); tap("style"); step(10, "type")
        rule.onNodeWithText("Next").performClick(); step(11, "eye")
        tap("eye"); step(12, "swipe"); val post = Touring.at("post")!!; finger(Offset(post.right - 60, post.center.y), Offset(-post.width * .8f, 0f)); run(600); shot("swiped"); step(13, "export")
        tap("export"); run(900); shot("cutting"); until("the end") { vm.tour.end != null }; run(1800); dialogShot("end"); shot("slides")
        assertFalse(vm.tour.on); assertTrue(prefs.getLong("tour-best", 0) > 0)
        rule.onNodeWithText("Go home").performClick(); until("home") { vm.editor == null && vm.projects.size == 1 }; run(1200); shot("home"); assertFalse(has("New here? Learn it in seven moves"))
        rule.onNodeWithContentDescription("Menu").performClick(); run(900); shot("menu"); assertTrue(has("Learn Kainchi"))
    }

    private fun back(sc: ActivityScenario<MainActivity>) { sc.onActivity { it.onBackPressedDispatcher.onBackPressed() }; run(700) }

    /** Saying no is remembered, and the way in stays on the first page until it is used. */
    @Test fun notNow() { name = "tour-later"; open {
        until("welcome") { vm.tour.greeting && has("Not now") }; run(600); rule.onNodeWithText("Not now").performClick(); run(900); assertFalse(vm.tour.greeting); assertFalse(vm.tour.on); shot("pill")
        rule.onNodeWithText("New here? Learn it in seven moves").performClick(); until("started") { vm.tour.on }; run(600); rule.onNodeWithText("Skip").performClick(); run(900); assertFalse(vm.tour.on); shot("skipped") }
        open { run(2500); assertFalse(vm.tour.greeting) } }
    /** Someone who starts on their own is left alone. */
    @Test fun noWelcomeOnceTheyHaveBegun() = open { finger(Offset(5f, 5f)); run(2500); assertFalse(vm.tour.greeting); assertFalse(vm.tour.seen) }
    /** Back closes the look at a design first; anywhere else it leaves the tutorial and nothing more. */
    @Test fun goingBack() = open { sc ->
        welcome(); tap("flow"); until("the look") { vm.tour.index == 1 && !vm.tour.busy }; run(600); back(sc); until("first step") { vm.tour.index == 0 }; assertTrue(vm.tour.on)
        run(600); tap("flow"); until("the look again") { vm.tour.index == 1 && !vm.tour.busy }; run(600); tap("use"); until("photo") { vm.tour.index == 2 && !vm.tour.busy }; run(600)
        back(sc); assertFalse(vm.tour.on); assertTrue(vm.editor != null)
        // the editor is all theirs again
        tap("tool:Text"); run(600); assertEquals("text", vm.editor!!.tab); sc.onActivity { vm.home() }; until("home") { vm.editor == null }
    }
    /** Closed in the middle of it, then opened again: it does not carry on by itself. */
    @Test fun closedHalfway() { open { welcome() }; open { run(2000); assertFalse(vm.tour.on); assertFalse(vm.tour.greeting); assertTrue(has("New here? Learn it in seven moves")) } }
    /** Turning the phone in the middle of it changes nothing but the places. */
    @Test fun turnedHalfway() = open { sc ->
        welcome(); tap("flow"); until("the look") { vm.tour.index == 1 && !vm.tour.busy }; run(600); tap("use"); until("photo") { vm.tour.index == 2 && !vm.tour.busy }
        sc.recreate(); run(900); assertTrue(vm.tour.on); assertEquals(2, vm.tour.index); rule.onNodeWithText("Use sample photos").performClick(); until("line") { vm.tour.index == 5 }
    }
    /** The line can be crossed with every design on the first page. */
    private fun cross(from: Int, to: Int) { prefs.edit().putBoolean("tour-seen", true).commit(); for (k in FEATURED.subList(from, to)) { open { name = "tour-$k"; count = 0
        sc(it) { vm.newFromTemplate(k); vm.tour.start() }; sc(it) { vm.tour.jump(2) }; run(900); assertTrue(k, vm.tour.empty() != null); shot("photo"); sc(it) { vm.tour.samples() }; until("$k line") { vm.tour.index == 5 && !vm.tour.busy }; run(900); shot("line")
        val (a, b) = vm.tour.way(); finger(a, b - a); until("$k crossed") { vm.tour.index == 6 } } } }
    private fun sc(s: ActivityScenario<MainActivity>, block: () -> Unit) { s.onActivity { block() } }
    @Test fun everyDesignOne() = cross(0, 6)
    @Test fun everyDesignTwo() = cross(6, 12)

    @Test fun sevenMoves() { name = "tour"; walk() }
    @Test fun withTheirOwnPhotos() { name = "tour-own"; walk(3) }
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun onASmallPhone() { name = "tour-small"; Look.pick(PAPERS[2]); walk(1) }
    @Test @Config(qualifiers = "w914dp-h411dp-land-xhdpi") fun sideways() { name = "tour-sideways"; walk() }
    @Test @Config(qualifiers = "w1000dp-h700dp-land-xhdpi") fun onATablet() { name = "tour-tablet"; Look.pick(PAPERS[1]); walk() }
}
