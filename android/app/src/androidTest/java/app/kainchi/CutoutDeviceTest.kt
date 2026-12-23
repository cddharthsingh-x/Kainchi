package app.kainchi

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.kainchi.data.Cutout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Runs the real model on a device. The picture is NASA's portrait of Eileen Collins, which is in the public domain. */
@RunWith(AndroidJUnit4::class)
class CutoutDeviceTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val test = InstrumentationRegistry.getInstrumentation().context

    @Test fun cutsOutThePerson() {
        val img = test.assets.open("astronaut.jpg").use { BitmapFactory.decodeStream(it) }
        val t = System.currentTimeMillis()
        val r = Cutout.cut(app, img)
        android.util.Log.i("Kainchi", "cutout took ${System.currentTimeMillis() - t} ms")
        assertNotNull(r); r!!
        File(app.filesDir, "cut.png").outputStream().use { r.bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        fun alphaAt(x: Int, y: Int) = if (x in r.x until r.x + r.bitmap.width && y in r.y until r.y + r.bitmap.height) Color.alpha(r.bitmap.getPixel(x - r.x, y - r.y)) else 0
        assertTrue("face", alphaAt(230, 120) > 240)
        assertTrue("suit", alphaAt(130, 300) > 240)
        assertEquals("wall", 0, alphaAt(330, 60))
        assertEquals("flag", 0, alphaAt(20, 100))
    }

    @Test fun findsNobodyInAnEmptyPicture() {
        val b = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(0xff88aacc.toInt()) }
        assertNull(Cutout.cut(app, b))
    }
}
