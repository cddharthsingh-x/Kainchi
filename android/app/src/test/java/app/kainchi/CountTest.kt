package app.kainchi

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.kainchi.data.Count
import app.kainchi.ui.HomeScreen
import app.kainchi.ui.KainchiTheme
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.util.Collections
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What is counted, and that nothing else is sent. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class CountTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val got: MutableList<String> = Collections.synchronizedList(ArrayList())
    private val agents: MutableList<String> = Collections.synchronizedList(ArrayList())
    private lateinit var server: HttpServer
    private val ctx get() = rule.activity
    private val kept = Count.root
    private fun names() = got.map { q -> q.split("&").first { it.startsWith("p=") }.drop(2) }
    private fun settle(ms: Long = 500) { rule.waitForIdle(); Thread.sleep(ms); rule.waitForIdle() }

    @Before fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/count") { x ->
            got.add(java.net.URLDecoder.decode(x.requestURI.rawQuery, "UTF-8")); agents.add(x.requestHeaders.getFirst("User-Agent")); x.sendResponseHeaders(200, -1); x.close()
        }
        server.start(); Count.root = "http://127.0.0.1:${server.address.port}"; Count.debug = true
    }
    @After fun stop() { server.stop(0); Count.root = kept; Count.debug = false }

    @Test fun countsAPersonOnceAndADayOnce() = runBlocking {
        Count.opened(ctx)!!.join(); assertEquals(listOf("android: new person", "android: used today"), names())
        Count.opened(ctx)!!.join(); assertEquals("a second open on the same day", 2, got.size)
        ctx.getSharedPreferences("kainchi", 0).edit().putString("counted-day", "2027-01-01").commit()
        Count.opened(ctx)!!.join(); assertEquals("the next day", listOf("android: new person", "android: used today", "android: used today"), names())
        Count.saved(ctx)!!.join(); Count.saved(ctx)!!.join(); assertEquals(2, names().count { it == "android: post saved" })
    }

    @Test fun sendsOnlyTheName() = runBlocking {
        Count.opened(ctx)!!.join()
        got.forEach { q -> assertEquals(listOf("p", "e", "ns", "rnd"), q.split("&").map { it.substringBefore("=") }) }
        assertEquals("a new number every time", got.size, got.map { it.substringAfter("rnd=") }.toSet().size)
        agents.forEach { assertTrue(it, Regex("Mozilla/5\\.0 \\(Linux; Android [\\d.]+\\) Kainchi/[\\d.]+").matches(it)) }
    }

    @Test fun triesAgainAfterBeingOffline() = runBlocking {
        val root = Count.root; Count.root = "http://127.0.0.1:1"; Count.opened(ctx)!!.join(); assertEquals(0, got.size)
        Count.root = root; Count.opened(ctx)!!.join(); assertEquals(2, got.size)
    }

    @Test fun staysQuietWithoutAnAccountAndInDebugBuilds() {
        Count.debug = false; assertNull(Count.opened(ctx))
        Count.debug = true; Count.root = ""; assertFalse(Count.on); assertNull(Count.opened(ctx)); assertNull(Count.saved(ctx)); assertEquals(0, got.size)
    }

    @Test fun saysSoInTheMenu() {
        rule.setContent { KainchiTheme { HomeScreen(emptyList(), {}, {}, {}, {}) } }; settle(1500)
        rule.onNodeWithContentDescription("Menu").performClick(); settle()
        rule.onNodeWithText("Privacy").performScrollTo().performClick(); settle(900)
        assertEquals(1, rule.onAllNodesWithText("GoatCounter", substring = true).fetchSemanticsNodes().size)
        val v = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView
        rule.runOnIdle { val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File("build/shots").apply { mkdirs() }.resolve("privacy.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
}
