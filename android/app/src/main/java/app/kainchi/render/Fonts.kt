package app.kainchi.render

import android.content.res.AssetManager
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.abs

/**
 * Bundled Google Fonts (static instances, the same weights the web app loads).
 * Picks the closest file like a browser does, and fakes bold or italic when a family has no such file.
 */
object Fonts {
    private lateinit var assets: AssetManager
    private val cache = HashMap<String, Typeface>()

    /** family -> available faces as (weight, italic) */
    private val faces: Map<String, List<Pair<Int, Boolean>>> = mapOf(
        "Bodoni Moda" to listOf(400 to false, 700 to false, 400 to true, 700 to true),
        "Figtree" to listOf(400 to false, 500 to false, 600 to false, 700 to false),
        "Nothing You Could Do" to listOf(400 to false),
        "Inter" to listOf(400 to false, 700 to false, 400 to true, 700 to true),
        "Anton" to listOf(400 to false),
        "Bebas Neue" to listOf(400 to false),
        "Playfair Display" to listOf(400 to false, 700 to false, 400 to true, 700 to true),
        "DM Serif Display" to listOf(400 to false, 400 to true),
        "Caveat" to listOf(400 to false, 700 to false),
        "Permanent Marker" to listOf(400 to false),
        "Pacifico" to listOf(400 to false),
        "Space Grotesk" to listOf(400 to false, 700 to false),
        "Archivo Black" to listOf(400 to false),
        "Shrikhand" to listOf(400 to false),
        "Courier Prime" to listOf(400 to false, 700 to false, 400 to true),
        "Sora" to listOf(400 to false, 600 to false),
        "Unbounded" to listOf(400 to false, 700 to false, 800 to false),
    )

    fun init(a: AssetManager) { assets = a }

    fun file(family: String, weight: Int, italic: Boolean) =
        "fonts/" + family.lowercase().replace(" ", "") + "_" + weight + (if (italic) "i" else "") + ".ttf"

    @Synchronized fun typeface(family: String, weight: Int, italic: Boolean): Typeface {
        val path = file(family, weight, italic)
        return cache.getOrPut(path) {
            try { Typeface.createFromAsset(assets, path) } catch (e: Exception) { Typeface.DEFAULT }
        }
    }

    private fun best(family: String, bold: Boolean, italic: Boolean): Triple<String, Int, Boolean> {
        val list = faces[family] ?: faces.getValue("Inter")
        val fam = if (faces.containsKey(family)) family else "Inter"
        val want = if (bold) 700 else 400
        val styled = list.filter { it.second == italic }.ifEmpty { list.filter { !it.second } }
        val b = styled.minBy { abs(it.first - want) + (if (it.first < want && bold) 1 else 0) }
        return Triple(fam, b.first, b.second)
    }

    /** The closest real face, without faked styles. */
    fun face(family: String, bold: Boolean, italic: Boolean): Typeface = best(family, bold, italic).let { typeface(it.first, it.second, it.third) }

    /** Sets typeface, fake bold and fake italic on [p] for the requested style. */
    fun apply(p: Paint, family: String, bold: Boolean, italic: Boolean) {
        val (fam, w, i) = best(family, bold, italic)
        val best = w to i
        p.typeface = typeface(fam, w, i)
        p.isFakeBoldText = bold && best.first < 600
        p.textSkewX = if (italic && !best.second) -0.21f else 0f
    }
}
