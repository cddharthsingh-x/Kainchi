package app.kainchi

import app.kainchi.model.TEMPLATES
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import app.kainchi.data.Bucket
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

/** Stands in for Google Photos: serves pictures by content address. */
class FakeGallery : ContentProvider() {
    override fun onCreate() = true
    override fun getType(uri: Uri) = "image/jpeg"
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        ParcelFileDescriptor.open(File(context!!.cacheDir, uri.lastPathSegment!!), ParcelFileDescriptor.MODE_READ_ONLY)
    override fun query(uri: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
    override fun insert(uri: Uri, v: ContentValues?) = null
    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class BucketTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val bucket get() = Bucket.get(app)
    private val out = File("build/shots").apply { mkdirs() }
    private fun shot(name: String) = File(out, "$name.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }

    private fun dialogShot(name: String) {
        val v = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView
        rule.runOnIdle { val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b)); File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Before fun gallery() {
        Robolectric.setupContentProvider(FakeGallery::class.java, "fake.gallery")
        runBlocking { bucket.remove(bucket.photos.value) }
    }
    @After fun clean() = runBlocking { bucket.remove(bucket.photos.value) }

    private fun photo(name: String, color: Long, w: Int = 900, h: Int = 700): Uri {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toInt()) }
        File(app.cacheDir, name).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return Uri.parse("content://fake.gallery/$name")
    }
    private val four get() = listOf(photo("a.jpg", 0xffff7d5a), photo("b.jpg", 0xff3fa58b, 700, 900), photo("c.jpg", 0xff4e7cf6), photo("d.jpg", 0xffffb547))

    private fun until(what: String, ok: () -> Boolean) {
        repeat(200) { shadowOf(android.os.Looper.getMainLooper()).idle(); rule.mainClock.advanceTimeBy(50); if (ok()) return; Thread.sleep(25) }
        throw AssertionError("timed out: $what")
    }

    @Test fun sharingFillsTheBucketAndSkipsRepeats() {
        fun send(uris: List<Uri>) = Intent(app, ShareActivity::class.java).setAction(Intent.ACTION_SEND_MULTIPLE).setType("image/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        ActivityScenario.launch<ShareActivity>(send(four.take(3))).use {
            until("three photos") { bucket.photos.value.size == 3 }
            rule.mainClock.advanceTimeBy(900)
            rule.onNodeWithText("Added 3 photos").assertExists()
            Thread.sleep(300); rule.waitForIdle(); shot("bucket-shared")
        }
        // the second share repeats one photo; a single photo comes in as a plain SEND
        ActivityScenario.launch<ShareActivity>(send(four.takeLast(2))).use { until("one more") { bucket.photos.value.size == 4 } }
        ActivityScenario.launch<ShareActivity>(Intent(app, ShareActivity::class.java).setAction(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, four[0])).use {
            until("repeat") { runCatching { rule.onNodeWithText("Already in your bucket").assertExists() }.isSuccess }
        }
        assertEquals(4, bucket.photos.value.size)
    }

    @Test fun unreadablePhotosAreCounted() = runBlocking {
        File(app.cacheDir, "bad.jpg").writeText("not a photo")
        val r = bucket.add(listOf(Uri.parse("content://fake.gallery/bad.jpg"), Uri.parse("content://fake.gallery/missing.jpg"), four[0]))
        assertEquals(listOf(1, 0, 2), listOf(r.added, r.already, r.failed))
        assertEquals(1, bucket.photos.value.size)
    }

    @Test fun bucketBecomesAPost() {
        runBlocking { bucket.add(four) }
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            until("home") { runCatching { rule.onNodeWithText("4 photos waiting in your bucket").assertExists() }.isSuccess }
            rule.mainClock.advanceTimeBy(3000); Thread.sleep(800); rule.waitForIdle(); shot("bucket-home")
            rule.onNodeWithText("4 photos waiting in your bucket").performScrollTo().performClick(); rule.waitForIdle()
            rule.onNodeWithContentDescription("Bucket photo 1").performClick()
            rule.onNodeWithContentDescription("Bucket photo 3").performClick()
            rule.waitForIdle(); dialogShot("bucket-picked")
            rule.onNodeWithText("Create post with 2").performClick()
            lateinit var vm: AppVM
            sc.onActivity { vm = androidx.lifecycle.ViewModelProvider(it)[AppVM::class.java] }
            until("editor with two photos") { vm.editor?.trayPhotos()?.size == 2 && bucket.photos.value.size == 2 }
            assertEquals(2, vm.editor!!.p.n)
            rule.mainClock.advanceTimeBy(1500); Thread.sleep(500); rule.waitForIdle(); shot("bucket-editor")
            // add the rest from inside the editor
            rule.onNodeWithText("Add all").performScrollTo().performClick()
            until("all four") { vm.editor?.trayPhotos()?.size == 4 && bucket.photos.value.isEmpty() }
            // saved to disk, files and all
            val saved = runBlocking { vm.store.load(vm.editor!!.p.id)!! }
            assertEquals(4, saved.tray.size)
            assertTrue(saved.tray.all { vm.store.assetFile(saved, it)!!.length() > 0 })
        }
    }

    /** Tap a design at home: it opens in the editor with the canvas showing, then export and back. */
    @Test fun designOpensFromHome() {
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            lateinit var vm: AppVM
            sc.onActivity { vm = androidx.lifecycle.ViewModelProvider(it)[AppVM::class.java] }
            rule.mainClock.advanceTimeBy(2000); Thread.sleep(2500); rule.waitForIdle()
            rule.mainClock.autoAdvance = false
            rule.onNodeWithContentDescription("Start with Postbag").performClick()
            repeat(14) { rule.mainClock.advanceTimeByFrame(); shadowOf(android.os.Looper.getMainLooper()).idle() }
            assertTrue(vm.flight != null); shot("flight")
            rule.mainClock.autoAdvance = true
            until("landed") { vm.flight == null }
            val ed = vm.editor!!
            assertEquals(1f, ed.veil); assertEquals("Postbag", ed.p.name); assertEquals(TEMPLATES.first { it.name == "Postbag" }.n, ed.p.n)
            rule.waitForIdle(); shot("landed")
            sc.onActivity { vm.toast("Slide 2 deleted") }; rule.mainClock.advanceTimeBy(700); rule.waitForIdle(); shot("toast")
            rule.onNodeWithText("Export").performClick()
            until("export") { runCatching { rule.onNodeWithText("Share to Instagram").assertExists() }.isSuccess }
            rule.onNodeWithContentDescription("Close").performClick(); rule.waitForIdle()
            rule.onNodeWithContentDescription("Back to projects").performClick()
            until("home") { vm.editor == null && vm.projects.size == 1 }
            rule.waitForIdle(); rule.onNodeWithText("Your trips").assertExists()
        }
    }

    /** Share, start a post, go back, delete it, then scroll the whole home screen. */
    @Test fun homeScrollsToTheEndAfterDeletingAProject() {
        runBlocking { bucket.add(four.take(1)) }
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            lateinit var vm: AppVM
            sc.onActivity { vm = androidx.lifecycle.ViewModelProvider(it)[AppVM::class.java] }
            until("bucket") { runCatching { rule.onNodeWithText("1 photo waiting in your bucket").assertExists() }.isSuccess }
            rule.onNodeWithText("1 photo waiting in your bucket").performScrollTo().performClick(); rule.waitForIdle()
            rule.onNodeWithText("Create post").performClick()
            until("editor") { vm.editor?.trayPhotos()?.size == 1 && bucket.photos.value.isEmpty() }
            sc.onActivity { vm.home() }
            until("home") { vm.editor == null && vm.projects.isNotEmpty() }
            rule.mainClock.advanceTimeBy(3000); rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
            while (vm.projects.isNotEmpty()) {
                val n = vm.projects.size
                rule.onNodeWithText("See all").performScrollTo().performClick(); rule.waitForIdle()
                rule.onAllNodesWithContentDescription("Delete ", substring = true)[0].performClick(); rule.waitForIdle()
                rule.onNodeWithText("Delete").performClick()
                until("deleted") { vm.projects.size < n }
                rule.waitForIdle()
                rule.onNodeWithContentDescription("Home").performClick(); rule.waitForIdle()
            }
            rule.onNodeWithTag("home").performTouchInput { swipeUp() }
            rule.onNodeWithText("One long picture, cut into slides").performScrollTo().assertExists()
            rule.mainClock.advanceTimeBy(3000); Thread.sleep(300); rule.waitForIdle(); shot("home-end")
        }
    }

    @Test fun shareOnlyTakesContentAddresses() {
        val i = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, Uri.parse("file:///data/data/app.kainchi/files/x.jpg"))
        assertTrue(sharedPhotos(i).isEmpty())
        assertNull(sharedPhotos(Intent(Intent.ACTION_VIEW)).firstOrNull())
    }
}
