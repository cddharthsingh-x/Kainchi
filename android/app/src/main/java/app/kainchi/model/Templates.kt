package app.kainchi.model

import kotlin.math.min

/** Size of the canvas a template is being built for. */
class Dims(val w: Float, val h: Float, val n: Int) { val tw get() = w * n }

/**
 * A template builds one slide at a time ([slide]), plus optional pieces that cross a seam ([seam]),
 * so adding a slide later continues the design. [once] adds pieces that stretch across the whole strip.
 */
class Template(
    val k: String, val cat: String, val name: String, val sub: String,
    val bg: Bg,
    val once: ((Dims) -> List<El>)? = null,
    val seam: ((Dims, Int) -> List<El>)? = null,
    /** Transition style put on every slide edge, kept going as slides are added. */
    val trans: String? = null,
    /** How many slides the design was made for, or 0 when any number works. */
    val n: Int = 0,
    /** Set for templates the person made, with a way to draw them. */
    val own: Project? = null, val draw: (suspend (Int) -> android.graphics.Bitmap)? = null,
    val slide: (Dims, Int) -> List<El>,
)

fun ownTemplate(p: Project, draw: suspend (Int) -> android.graphics.Bitmap) = Template("my:" + p.id, "yours", p.name, "Your template", p.bg, n = p.n, own = p, draw = draw) { _, _ -> emptyList() }

fun frameEl(x: Float, y: Float, w: Float, h: Float, o: El.() -> Unit = {}) =
    El(id = uid(), t = "img", x = x, y = y, w = w, h = h).apply(o)

private fun F(x: Float, y: Float, w: Float, h: Float, o: El.() -> Unit = {}) = frameEl(x, y, w, h, o)

private fun T(text: String, o: El.() -> Unit): El {
    val e = El(id = uid(), t = "text", text = text, font = "Inter", fs = 80f, color = "#111", al = "center", bold = true,
        lh = 1.15f, sc = "#000", w = 800f, h = 100f).apply(o)
    if (e.bg != null && e.bgm == "none") e.bgm = "line"
    return e
}

private fun S(emoji: String, x: Float, y: Float, s: Float) = El(id = uid(), t = "sticker", emoji = emoji, x = x, y = y, w = s, h = s)

private fun sh(shape: String, x: Float, y: Float, w: Float, h: Float, fill: String, o: El.() -> Unit = {}) =
    El(id = uid(), t = "shape", shape = shape, x = x, y = y, w = w, h = h, fill = fill, fill2 = null, sc = "#111", seed = 3).apply(o)

private fun bg(type: String, vararg c: String, o: Bg.() -> Unit = {}) = Bg(type = type, c = c.toMutableList(), pat = "none").apply(o)

/* The new designs are written in slide units (one slide is 1 wide and 1 tall) over four slides, and start again every fourth slide.
   Keep in sync with app.js. */
private class Unit4(val photo: String?, val words: String, val x: Float, val y: Float, val w: Float, val h: Float, val frame: String?, val color: String, val face: Char, val tilt: Float, val o: More? = null)
private fun ph(n: String, x: Float, y: Float, w: Float, h: Float, frame: String? = null, tilt: Float = 0f) = Unit4(n, "", x, y, w, h, frame, "", ' ', tilt)
/** [face]: d display, i italic, u plain, h handwriting. */
private fun tx(s: String, x: Float, y: Float, size: Float, color: String, face: Char = 'd', tilt: Float = 0f) = Unit4(null, s, x, y, 0f, size, null, color, face, tilt)
/** Extras for the posts below. */
private class More(val rad: Float = 0f, val mask: String = "rect", val col: Float = 0f, val al: String = "left", val lh: Float = 1.15f, val up: Boolean = false, val bg: String? = null, val bgk: String? = null,
    val sw: Float = 0f, val sc: String = "#000000", val box: String? = null)
/** A photo with rounded corners or a mask. [h] 0 makes it square. */
private fun pr(n: String, x: Float, y: Float, w: Float, h: Float, rad: Float = 0f, mask: String = "rect") = Unit4(n, "", x, y, w, h, null, "", ' ', 0f, More(rad, mask))
/** Words that wrap inside a column [w] wide. [bg] colors each line, [bgk] the whole block. Faces also have b (bold) and a (tall capitals). */
private fun tb(s: String, x: Float, y: Float, w: Float, size: Float, color: String, face: Char = 'u', al: String = "left", lh: Float = 1.15f, up: Boolean = false, bg: String? = null, bgk: String? = null, sw: Float = 0f, sc: String = "#000000") =
    Unit4(null, s, x, y, w, size, null, color, face, 0f, More(al = al, lh = lh, up = up, bg = bg, bgk = bgk, sw = sw, sc = sc))
private fun bx(x: Float, y: Float, w: Float, h: Float, fill: String, rad: Float = 0f, shape: String = "rect") = Unit4(null, "", x, y, w, h, null, fill, ' ', 0f, More(rad, box = shape))
private fun film(y: Float, d: Float, vararg o: String) = o.mapIndexed { i, n -> ph(n, d + i * .69f, y, .69f, .3f, "film") }.toTypedArray()

private fun build(q: Unit4, place: Int, off: Int, d: Dims): El {
    val x0 = (q.x + off) * d.w; val y0 = q.y * d.h
    q.o?.let { o ->
        val hh = if (q.h > 0f) q.h * d.h else q.w * d.w; val round = kotlin.math.round(o.rad * d.w)
        val e = when {
            q.photo != null -> F(x0, y0, q.w * d.w, hh) { demo = q.photo; rad = round; mask = o.mask }
            o.box != null -> sh(o.box, x0, y0, q.w * d.w, hh, q.color) { rad = round }
            else -> T(q.words) {
                fs = kotlin.math.round(q.h * minOf(d.h, d.w * 1.25f))
                font = when (q.face) { 'u', 'b' -> "Figtree"; 'a' -> "Anton"; 'h' -> "Nothing You Could Do"; else -> "Bodoni Moda" }
                it = q.face == 'i'; bold = q.face == 'b'; lh = o.lh; ls = if (q.face == 'd' || q.face == 'i') kotlin.math.round(-.02f * fs) else 0f
                color = q.color; al = o.al; up = o.up; bg = o.bg ?: o.bgk; bgm = if (o.bg != null) "line" else if (o.bgk != null) "block" else "none"
                sw = kotlin.math.round(o.sw * d.h); sc = o.sc; x = x0; y = y0; w = q.w * d.w
            }
        }
        e.z = place; return e
    }
    val e = if (q.photo != null) F(x0, y0, q.w * d.w, q.h * d.h) {
        seed = 11 + place * 7
        q.frame?.let { k -> val ww = w; val hh = h; dress(k); w = ww; h = hh; y = y0; if (k == "ripmat") ft = .35f }
        demo = q.photo; r = q.tilt
    } else {
        val size = q.h * d.h
        T(q.words) {
            font = when (q.face) { 'u' -> "Figtree"; 'h' -> "Nothing You Could Do"; else -> "Bodoni Moda" }
            it = q.face == 'i'; bold = false; fs = size; lh = 1f; ls = if (q.face == 'd' || q.face == 'i') kotlin.math.round(-.02f * size) else 0f
            color = q.color; al = "left"; x = x0; y = y0; r = q.tilt; h = size
            w = kotlin.math.ceil(app.kainchi.render.Render.textPaint(this).measureText(q.words) * 1.03f + size * .12f)
        }
    }
    e.z = place; return e
}

private fun unitTemplate(k: String, cat: String, name: String, sub: String, color: String, vararg items: Unit4) = unitTemplate(k, cat, name, sub, color, intArrayOf(0, 1, 2, 3), items)

/** [loop]: the slides that repeat after the fourth, so a cover is never shown twice. */
private fun unitTemplate(k: String, cat: String, name: String, sub: String, color: String, loop: IntArray, items: Array<out Unit4>) =
    Template(k, cat, name, sub, bg("solid", color), n = 4) { d, i ->
        val at = if (i < 4) i else loop[(i - 4) % loop.size]
        items.mapIndexedNotNull { place, q -> if (maxOf(0, kotlin.math.floor(q.x).toInt()) == at) build(q, place, i - at, d) else null }
    }

val TEMPLATES: List<Template> = listOf(
    unitTemplate("postbag", "keepsake", "Postbag", "Instants, tape and a note", "#2a3f73",
        ph("coast", -0.1f, 0.3f, 0.62f, 0.5f, "print", -4f), ph("palace", 0.3f, 0.07f, 0.66f, 0.58f, "polaroid", -3f), ph("canal", 0.78f, 0.36f, 0.64f, 0.56f, "polaroid", 5f),
        ph("sail", 1.5f, 0.09f, 0.84f, 0.44f, "taped", 2f), ph("latte", 2.02f, 0.44f, 0.6f, 0.5f, "polaroid", -5f), ph("beach", 2.6f, 0.1f, 0.96f, 0.46f, "print", 3f),
        ph("volcano", 3.24f, 0.42f, 0.64f, 0.54f, "stamp", -3f), tx("we stayed", 1.52f, 0.64f, 0.062f, "#ffeebc", 'h', -4f), tx("an extra day", 1.5f, 0.74f, 0.062f, "#ffeebc", 'h', -4f),
        tx("next year?", 2.76f, 0.72f, 0.06f, "#ffeebc", 'h', 3f)),
    unitTemplate("weekend", "editorial", "Long weekend", "A big title and one wide view", "#0f3f49",
        ph("beach", 0.7f, 0f, 1.95f, 1f), tx("Long", 0.09f, 0.1f, 0.3f, "#fff6ea"), tx("weekend", 0.09f, 0.37f, 0.3f, "#fff6ea", 'i'),
        ph("sail", 2.8f, 0.09f, 1.05f, 0.5f), ph("salt", 2.8f, 0.64f, 0.46f, 0.27f), tx("Out early, back late", 3.33f, 0.66f, 0.042f, "#fff6ea", 'u'),
        tx("Four days by the sea", 0.1f, 0.88f, 0.042f, "#fff6ea", 'u')),
    unitTemplate("nocturne", "gallery", "Nocturne", "Thin frames on black", "#110d10",
        ph("dunes", 0.2f, 0.2f, 1.62f, 0.56f, "hair"), ph("volcano", 2.08f, 0.13f, 0.72f, 0.5f, "mat"), ph("latte", 3.02f, 0.34f, 0.78f, 0.42f, "hair"),
        tx("Nocturne", 2.06f, 0.72f, 0.15f, "#ead5b1", 'i'), tx("One night in the desert", 0.2f, 0.82f, 0.04f, "#ead5b1", 'u')),
    unitTemplate("coverstory", "editorial", "Cover story", "One word across the cuts", "#6a1f1c",
        ph("palace", 0f, 0f, 1.04f, 1f), tx("Jaipur", 1.0f, 0.34f, 0.46f, "#ffe9cf"), ph("latte", 1.5f, 0.09f, 1.02f, 0.26f),
        ph("coast", 2.72f, 0f, 1.28f, 1f), tx("Pink city, first light", 2.02f, 0.86f, 0.05f, "#ffe9cf", 'i')),
    unitTemplate("contact", "keepsake", "Contact sheet", "Three strips of film", "#e9643f",
        *film(0.04f, -0.2f, "beach", "sail", "salt", "coast", "beach", "canal"), *film(0.35f, -0.46f, "palace", "canal", "palace", "latte", "palace", "coast", "volcano"), *film(0.66f, -0.08f, "dunes", "volcano", "dunes", "salt", "volcano", "dunes")),
    unitTemplate("columns", "editorial", "Columns", "Seven tall photos in step", "#f6dfd9",
        *listOf("dunes", "canal", "sail", "palace", "salt", "volcano", "coast")
            .mapIndexed { i, n -> ph(n, .1f + i * .55f, if (i % 2 == 1) .17f else .06f, .47f, .65f) }.toTypedArray(), tx("North to south, in seven stops", 0.1f, 0.87f, 0.066f, "#4a1220", 'i')),
    unitTemplate("horizon", "gallery", "Horizon", "Four places on one line", "#cfe0e6",
        ph("beach", 0f, 0.32f, 1.56f, 0.42f), ph("salt", 1.56f, 0.32f, 0.9f, 0.42f), ph("sail", 2.46f, 0.32f, 0.74f, 0.42f),
        ph("dunes", 3.2f, 0.32f, 0.8f, 0.42f), tx("Same line,", 0.12f, 0.09f, 0.125f, "#14323c"), tx("four mornings", 1.12f, 0.09f, 0.125f, "#14323c", 'i'),
        tx("Bay", 0.12f, 0.79f, 0.04f, "#14323c", 'u'), tx("Flats", 1.62f, 0.79f, 0.04f, "#14323c", 'u'), tx("Strait", 2.52f, 0.79f, 0.04f, "#14323c", 'u'),
        tx("Dunes", 3.26f, 0.79f, 0.04f, "#14323c", 'u')),
    unitTemplate("tornpages", "keepsake", "Torn pages", "Four photos, ripped and joined", "#e7b18f",
        ph("coast", -0.06f, -0.03f, 1.2f, 1.06f, "ripmat"), ph("dunes", 2.0f, -0.03f, 1.3f, 1.06f, "ripmat"), ph("beach", 1.02f, -0.03f, 1.14f, 1.06f, "ripmat"),
        ph("palace", 3.14f, -0.03f, 0.95f, 1.06f, "ripmat"), tx("Southbound", 0.5f, 0.42f, 0.27f, "#fffaf0", 'i')),
    unitTemplate("salon", "gallery", "Salon", "Space, and small captions", "#f8f6f3",
        ph("salt", 0.2f, 0.18f, 1.5f, 0.6f), ph("palace", 2.0f, 0.1f, 0.62f, 0.5f), ph("canal", 2.0f, 0.66f, 0.36f, 0.22f),
        ph("sail", 2.86f, 0.18f, 0.94f, 0.6f), tx("Salt flats, before anyone woke", 0.2f, 0.83f, 0.038f, "#4d4644", 'u'), tx("The crossing", 2.86f, 0.83f, 0.038f, "#4d4644", 'u')),
  // <posts>
    unitTemplate("headline", "news", "Headline", "Photo, headline, facts, sources", "#f5f0e8", loop = intArrayOf(1, 2), items = arrayOf(
        ph("street", 0f, 0f, 1f, 0.58f),
        tb("City news", 0.08f, 0.553f, 0.5f, 0.034f, "#ffffff", 'b', bg = "#c02a1c"),
        tb("Buses go free on Sundays from March", 0.08f, 0.64f, 0.84f, 0.092f, "#17130f", 'd', lh = 1f),
        tb("What changes, and when", 0.08f, 0.93f, 0.84f, 0.032f, "#17130f", 'u'),
        tb("What is changing", 1.08f, 0.08f, 0.84f, 0.092f, "#17130f", 'd', lh = 1f),
        bx(1.08f, 0.31f, 0.84f, 0.0022f, "#17130f"),
        tb("Every route, all day", 1.08f, 0.332f, 0.84f, 0.044f, "#17130f", 'b'),
        tb("Buses and trams are free from 5 am to midnight.", 1.08f, 0.393f, 0.8f, 0.036f, "#17130f", 'u', lh = 1.35f),
        bx(1.08f, 0.52f, 0.84f, 0.0022f, "#17130f"),
        tb("No ticket needed", 1.08f, 0.542f, 0.84f, 0.044f, "#17130f", 'b'),
        tb("Get on through any door. Nothing to tap or show.", 1.08f, 0.603f, 0.8f, 0.036f, "#17130f", 'u', lh = 1.35f),
        bx(1.08f, 0.73f, 0.84f, 0.0022f, "#17130f"),
        tb("Night buses stay paid", 1.08f, 0.752f, 0.84f, 0.044f, "#17130f", 'b'),
        tb("The usual fare starts again after midnight.", 1.08f, 0.813f, 0.8f, 0.036f, "#17130f", 'u', lh = 1.35f),
        ph("canal", 2f, 0f, 1f, 0.46f),
        tb("“People will come back to the center.”", 2.08f, 0.51f, 0.84f, 0.082f, "#17130f", 'i', lh = 1.05f),
        tb("Name, and why they matter here", 2.08f, 0.9f, 0.84f, 0.034f, "#17130f", 'u'),
        tb("What happens next", 3.08f, 0.08f, 0.84f, 0.092f, "#17130f", 'd', lh = 1f),
        tb("1 March", 3.08f, 0.33f, 0.36f, 0.04f, "#c02a1c", 'b'),
        tb("First free Sunday", 3.42f, 0.33f, 0.5f, 0.04f, "#17130f", 'u', lh = 1.3f),
        tb("30 June", 3.08f, 0.48f, 0.36f, 0.04f, "#c02a1c", 'b'),
        tb("The city counts the riders", 3.42f, 0.48f, 0.5f, 0.04f, "#17130f", 'u', lh = 1.3f),
        tb("September", 3.08f, 0.63f, 0.36f, 0.04f, "#c02a1c", 'b'),
        tb("A vote on keeping it", 3.42f, 0.63f, 0.5f, 0.04f, "#17130f", 'u', lh = 1.3f),
        bx(3.08f, 0.84f, 0.84f, 0.0022f, "#17130f"),
        tb("Sources: add names or links here", 3.08f, 0.865f, 0.84f, 0.034f, "#17130f", 'u'))),
    unitTemplate("frontpage", "news", "Front page", "A newspaper across the slides", "#ebe4d4", loop = intArrayOf(2, 3), items = arrayOf(
        tb("The Daily Post", 0.08f, 0.05f, 1.86f, 0.23f, "#1d1a17", 'd', lh = 1f),
        bx(0.08f, 0.3f, 1f, 0.0035f, "#1d1a17"),
        bx(1f, 0.3f, 0.92f, 0.0035f, "#1d1a17"),
        pr("palace", 0.08f, 0.335f, 0.84f, 0.37f),
        tb("Old market reopens after nine years", 0.08f, 0.735f, 0.84f, 0.074f, "#1d1a17", 'd', lh = 1f),
        tb("Page one, Saturday", 0.08f, 0.915f, 0.84f, 0.03f, "#1d1a17", 'u'),
        tb("The gates opened at six and the queue already reached the river. Traders who had sold from carts since the fire carried their old signs back inside.", 1.08f, 0.335f, 0.4f, 0.0335f, "#1d1a17", 'u', lh = 1.4f),
        tb("The roof is new, the tiles are not. Most were cleaned by hand and put back in the order they came down.", 1.52f, 0.335f, 0.4f, 0.0335f, "#1d1a17", 'u', lh = 1.4f),
        bx(1.5f, 0.34f, 0.0025f, 0.4f, "#1d1a17"),
        pr("street", 1.08f, 0.775f, 0.84f, 0.17f),
        pr("coast", 2.08f, 0.06f, 0.84f, 0.44f),
        tb("The town, seen from the ridge", 2.08f, 0.515f, 0.84f, 0.028f, "#1d1a17", 'u'),
        tb("“We kept every sign.”", 2.08f, 0.585f, 0.84f, 0.1f, "#1d1a17", 'i', lh = 1f),
        tb("Add a quote here, and who said it.", 2.08f, 0.83f, 0.7f, 0.036f, "#1d1a17", 'u', lh = 1.35f),
        tb("Also today", 3.08f, 0.06f, 0.84f, 0.1f, "#1d1a17", 'd'),
        bx(3.08f, 0.22f, 0.84f, 0.0025f, "#1d1a17"),
        tb("Ferry adds a late crossing", 3.08f, 0.245f, 0.8f, 0.055f, "#1d1a17", 'd', lh = 1.05f),
        bx(3.08f, 0.385f, 0.84f, 0.0025f, "#1d1a17"),
        tb("School garden wins again", 3.08f, 0.41f, 0.8f, 0.055f, "#1d1a17", 'd', lh = 1.05f),
        bx(3.08f, 0.55f, 0.84f, 0.0025f, "#1d1a17"),
        tb("Rain expected by Monday", 3.08f, 0.575f, 0.8f, 0.055f, "#1d1a17", 'd', lh = 1.05f),
        bx(3.08f, 0.715f, 0.84f, 0.0025f, "#1d1a17"),
        tb("Library opens on Sundays", 3.08f, 0.74f, 0.8f, 0.055f, "#1d1a17", 'd', lh = 1.05f),
        bx(3.08f, 0.88f, 0.84f, 0.0025f, "#1d1a17"),
        tb("Read more: add your link", 3.08f, 0.905f, 0.84f, 0.032f, "#1d1a17", 'u'))),
    unitTemplate("numbers", "news", "By the numbers", "Big figures over a rising chart", "#17382d", loop = intArrayOf(1, 2, 3), items = arrayOf(
        bx(0.06f, 0.91f, 0.2f, 0.05f, "#2f5c4c"),
        bx(0.31f, 0.8795f, 0.2f, 0.0805f, "#2f5c4c"),
        bx(0.56f, 0.885f, 0.2f, 0.075f, "#2f5c4c"),
        bx(0.81f, 0.8725f, 0.2f, 0.0875f, "#2f5c4c"),
        bx(1.06f, 0.842f, 0.2f, 0.118f, "#2f5c4c"),
        bx(1.31f, 0.8475f, 0.2f, 0.1125f, "#2f5c4c"),
        bx(1.56f, 0.835f, 0.2f, 0.125f, "#2f5c4c"),
        bx(1.81f, 0.8045f, 0.2f, 0.1555f, "#2f5c4c"),
        bx(2.06f, 0.81f, 0.2f, 0.15f, "#2f5c4c"),
        bx(2.31f, 0.7975f, 0.2f, 0.1625f, "#2f5c4c"),
        bx(2.56f, 0.767f, 0.2f, 0.193f, "#2f5c4c"),
        bx(2.81f, 0.7725f, 0.2f, 0.1875f, "#2f5c4c"),
        bx(3.06f, 0.76f, 0.2f, 0.2f, "#2f5c4c"),
        bx(3.31f, 0.7295f, 0.2f, 0.2305f, "#2f5c4c"),
        bx(3.56f, 0.735f, 0.2f, 0.225f, "#2f5c4c"),
        bx(3.81f, 0.7225f, 0.2f, 0.2375f, "#f6d873"),
        tb("How the city moved this year", 0.08f, 0.1f, 0.84f, 0.13f, "#fdf6e0", 'd', lh = 0.98f),
        tb("Three numbers worth knowing", 0.08f, 0.62f, 0.84f, 0.038f, "#f6d873", 'u'),
        tb("62%", 1.08f, 0.12f, 0.9f, 0.27f, "#f6d873", 'd', lh = 1f),
        tb("of trips were made on foot, by bike or by bus", 1.08f, 0.45f, 0.74f, 0.054f, "#fdf6e0", 'u', lh = 1.25f),
        tb("4.1k", 2.08f, 0.12f, 0.9f, 0.27f, "#f6d873", 'd', lh = 1f),
        tb("new trees along the roads into town", 2.08f, 0.45f, 0.74f, 0.054f, "#fdf6e0", 'u', lh = 1.25f),
        tb("9 in 10", 3.08f, 0.12f, 0.9f, 0.19f, "#f6d873", 'd', lh = 1f),
        tb("riders said they would do it again", 3.08f, 0.45f, 0.74f, 0.054f, "#fdf6e0", 'u', lh = 1.25f))),
    unitTemplate("brief", "news", "Morning brief", "A few stories, one per slide", "#bcd9ee", loop = intArrayOf(2, 3), items = arrayOf(
        tb("Three things to know today", 0.08f, 0.08f, 0.84f, 0.12f, "#112b45", 'd', lh = 0.98f),
        tb("Wednesday", 0.08f, 0.55f, 0.8f, 0.04f, "#112b45", 'b'),
        pr("beach", 0.08f, 0.62f, 1.5f, 0.3f, rad = 0.04f),
        tb("1", 1.08f, 0.07f, 0.22f, 0.17f, "#112b45", 'i', lh = 1f),
        tb("The coast road is open again", 1.08f, 0.28f, 0.84f, 0.084f, "#112b45", 'd', lh = 1f),
        tb("Repairs finished a week early. Expect slow traffic at the bridge.", 1.08f, 0.47f, 0.8f, 0.037f, "#112b45", 'u', lh = 1.35f),
        tb("2", 2.08f, 0.07f, 0.22f, 0.17f, "#112b45", 'i', lh = 1f),
        tb("Rail strike called off", 2.08f, 0.62f, 0.84f, 0.084f, "#112b45", 'd', lh = 1f),
        tb("Trains run as normal from tomorrow morning.", 2.08f, 0.81f, 0.8f, 0.037f, "#112b45", 'u', lh = 1.35f),
        tb("3", 3.08f, 0.07f, 0.22f, 0.17f, "#112b45", 'i', lh = 1f),
        tb("A record summer for sailing", 3.08f, 0.62f, 0.84f, 0.084f, "#112b45", 'd', lh = 1f),
        tb("The harbor counted more boats than in any year before.", 3.08f, 0.81f, 0.8f, 0.037f, "#112b45", 'u', lh = 1.35f),
        pr("volcano", 2.36f, 0.08f, 0.56f, 0.48f, rad = 0.04f),
        pr("sail", 3.36f, 0.08f, 0.56f, 0.48f, rad = 0.04f))),
    unitTemplate("captiontop", "memes", "Caption on top", "Plain words over a photo", "#ffffff", items = arrayOf(
        tb("“Just one coffee.”\nThree hours later:", 0.06f, 0.055f, 0.88f, 0.062f, "#111111", 'b', lh = 1.2f),
        ph("latte", 0f, 0.27f, 1f, 0.73f),
        tb("My bank account after the trip:", 1.06f, 0.055f, 0.88f, 0.062f, "#111111", 'b', lh = 1.2f),
        ph("salt", 1f, 0.27f, 1f, 0.73f),
        tb("Nobody:\nMe on holiday at 5 am:", 2.06f, 0.055f, 0.88f, 0.062f, "#111111", 'b', lh = 1.2f),
        ph("dunes", 2f, 0.27f, 1f, 0.73f),
        tb("The group chat choosing where to eat:", 3.06f, 0.055f, 0.88f, 0.062f, "#111111", 'b', lh = 1.2f),
        ph("volcano", 3f, 0.27f, 1f, 0.73f))),
    unitTemplate("loud", "memes", "Loud caption", "White capitals, top and bottom", "#111111", items = arrayOf(
        ph("street", 0f, 0f, 1f, 1f),
        tb("We leave at 8", 0.04f, 0.035f, 0.92f, 0.112f, "#ffffff", 'a', al = "center", up = true, lh = 1.05f, sw = 0.006f, sc = "#000000"),
        tb("It is 11", 0.04f, 0.845f, 0.92f, 0.112f, "#ffffff", 'a', al = "center", up = true, lh = 1.05f, sw = 0.006f, sc = "#000000"),
        ph("canal", 1f, 0f, 1f, 1f),
        tb("Short cut", 1.04f, 0.035f, 0.92f, 0.112f, "#ffffff", 'a', al = "center", up = true, lh = 1.05f, sw = 0.006f, sc = "#000000"),
        tb("They said", 1.04f, 0.845f, 0.92f, 0.112f, "#ffffff", 'a', al = "center", up = true, lh = 1.05f, sw = 0.006f, sc = "#000000"),
        ph("sail", 2f, 0f, 1f, 1f),
        tb("I get seasick", 2.04f, 0.035f, 0.92f, 0.112f, "#ffffff", 'a', al = "center", up = true, lh = 1.05f, sw = 0.006f, sc = "#000000"),
        tb("Said too late", 2.04f, 0.845f, 0.92f, 0.112f, "#ffffff", 'a', al = "center", up = true, lh = 1.05f, sw = 0.006f, sc = "#000000"),
        ph("palace", 3f, 0f, 1f, 1f),
        tb("Just one photo", 3.04f, 0.035f, 0.92f, 0.112f, "#ffffff", 'a', al = "center", up = true, lh = 1.05f, sw = 0.006f, sc = "#000000"),
        tb("Photo 214", 3.04f, 0.845f, 0.92f, 0.112f, "#ffffff", 'a', al = "center", up = true, lh = 1.05f, sw = 0.006f, sc = "#000000"))),
    unitTemplate("expect", "memes", "Plan, reality", "Two photos that disagree", "#f2542d", items = arrayOf(
        ph("beach", 0.06f, 0.05f, 0.88f, 0.44f),
        ph("street", 0.06f, 0.51f, 0.88f, 0.44f),
        tb("The plan", 0.1f, 0.415f, 0.8f, 0.046f, "#17130f", 'b', bg = "#fff4e6"),
        tb("The day", 0.1f, 0.875f, 0.8f, 0.046f, "#17130f", 'b', bg = "#fff4e6"),
        ph("latte", 1.06f, 0.05f, 0.88f, 0.44f),
        ph("salt", 1.06f, 0.51f, 0.88f, 0.44f),
        tb("Breakfast in the photo", 1.1f, 0.415f, 0.8f, 0.046f, "#17130f", 'b', bg = "#fff4e6"),
        tb("Breakfast", 1.1f, 0.875f, 0.8f, 0.046f, "#17130f", 'b', bg = "#fff4e6"),
        ph("sail", 2.06f, 0.05f, 0.88f, 0.44f),
        ph("volcano", 2.06f, 0.51f, 0.88f, 0.44f),
        tb("Me, before the meeting", 2.1f, 0.415f, 0.8f, 0.046f, "#17130f", 'b', bg = "#fff4e6"),
        tb("Me, after", 2.1f, 0.875f, 0.8f, 0.046f, "#17130f", 'b', bg = "#fff4e6"),
        ph("coast", 3.06f, 0.05f, 0.88f, 0.44f),
        ph("canal", 3.06f, 0.51f, 0.88f, 0.44f),
        tb("The view we paid for", 3.1f, 0.415f, 0.8f, 0.046f, "#17130f", 'b', bg = "#fff4e6"),
        tb("Our window", 3.1f, 0.875f, 0.8f, 0.046f, "#17130f", 'b', bg = "#fff4e6"))),
    unitTemplate("hottake", "memes", "Hot take", "A post card for one opinion", "#c9b6f2", items = arrayOf(
        bx(0.07f, 0.2f, 0.86f, 0.6f, "#ffffff", rad = 0.06f),
        pr("sail", 0.13f, 0.25f, 0.13f, 0f, mask = "circle"),
        tb("Your name", 0.29f, 0.258f, 0.55f, 0.036f, "#17121f", 'b'),
        tb("@yourhandle", 0.29f, 0.303f, 0.55f, 0.032f, "#6a6275", 'u'),
        tb("Window seats are for people who actually look out of the window.", 0.13f, 0.39f, 0.74f, 0.062f, "#17121f", 'u', lh = 1.25f),
        bx(1.07f, 0.2f, 0.86f, 0.6f, "#ffffff", rad = 0.06f),
        pr("latte", 1.13f, 0.25f, 0.13f, 0f, mask = "circle"),
        tb("Your name", 1.29f, 0.258f, 0.55f, 0.036f, "#17121f", 'b'),
        tb("@yourhandle", 1.29f, 0.303f, 0.55f, 0.032f, "#6a6275", 'u'),
        tb("Airport coffee tastes better because you have nowhere else to be.", 1.13f, 0.39f, 0.74f, 0.062f, "#17121f", 'u', lh = 1.25f),
        bx(2.07f, 0.2f, 0.86f, 0.6f, "#ffffff", rad = 0.06f),
        pr("street", 2.13f, 0.25f, 0.13f, 0f, mask = "circle"),
        tb("Your name", 2.29f, 0.258f, 0.55f, 0.036f, "#17121f", 'b'),
        tb("@yourhandle", 2.29f, 0.303f, 0.55f, 0.032f, "#6a6275", 'u'),
        tb("The best meal of any trip is the one you did not plan.", 2.13f, 0.39f, 0.74f, 0.062f, "#17121f", 'u', lh = 1.25f),
        bx(3.07f, 0.2f, 0.86f, 0.6f, "#ffffff", rad = 0.06f),
        pr("dunes", 3.13f, 0.25f, 0.13f, 0f, mask = "circle"),
        tb("Your name", 3.29f, 0.258f, 0.55f, 0.036f, "#17121f", 'b'),
        tb("@yourhandle", 3.29f, 0.303f, 0.55f, 0.032f, "#6a6275", 'u'),
        tb("Nobody has ever regretted packing fewer shoes.", 3.13f, 0.39f, 0.74f, 0.062f, "#17121f", 'u', lh = 1.25f))),
    unitTemplate("storytime", "stories", "Storytime", "One story, told in four slides", "#2a1220", loop = intArrayOf(1, 2), items = arrayOf(
        ph("canal", 0f, 0f, 1f, 0.55f),
        tb("We missed the last boat home", 0.08f, 0.595f, 0.84f, 0.115f, "#f8ead6", 'd', lh = 0.98f),
        tb("It was ten past nine. The ticket window was shut and the only light came from a bakery across the water.", 1.08f, 0.09f, 0.82f, 0.056f, "#f8ead6", 'u', lh = 1.4f),
        tb("We had two coins and half a map.", 1.08f, 0.66f, 0.82f, 0.09f, "#f2a65a", 'i', lh = 1.02f),
        ph("dunes", 2f, 0f, 1f, 0.62f),
        tb("So we walked. Someone started singing, badly, and nobody asked them to stop.", 2.08f, 0.67f, 0.84f, 0.05f, "#f8ead6", 'u', lh = 1.35f),
        tb("We got in at sunrise. The bakery was open again.", 3.08f, 0.09f, 0.84f, 0.115f, "#f8ead6", 'd', lh = 1f),
        pr("latte", 3.08f, 0.6f, 0.4f, 0.32f),
        tb("Your turn. What did you miss?", 3.54f, 0.6f, 0.38f, 0.044f, "#f2a65a", 'u', lh = 1.3f))),
    unitTemplate("chat", "stories", "Group chat", "A story in messages", "#dfe9df", loop = intArrayOf(1, 2), items = arrayOf(
        tb("The night the car broke down", 0.08f, 0.08f, 0.84f, 0.115f, "#1a241f", 'd', lh = 0.98f),
        tb("Where are you all?", 0.06f, 0.5f, 0.4665f, 0.04f, "#1a241f", 'u', bgk = "#ffffff", lh = 1.28f),
        tb("Do not panic", 0.5975f, 0.61f, 0.3425f, 0.04f, "#ffffff", 'u', bgk = "#17604a", lh = 1.28f),
        tb("I was not panicking until you said that", 0.06f, 0.72f, 0.74f, 0.04f, "#1a241f", 'u', bgk = "#ffffff", lh = 1.28f),
        tb("The car is making a noise", 1.3283f, 0.08f, 0.6117f, 0.04f, "#ffffff", 'u', bgk = "#17604a", lh = 1.28f),
        tb("What kind of noise?", 1.06f, 0.19f, 0.4991f, 0.04f, "#1a241f", 'u', bgk = "#ffffff", lh = 1.28f),
        tb("A goodbye noise", 1.5071f, 0.3f, 0.4329f, 0.04f, "#ffffff", 'u', bgk = "#17604a", lh = 1.28f),
        pr("dunes", 1.32f, 0.42f, 0.62f, 0.3f, rad = 0.04f),
        tb("We are here. Wherever that is.", 1.2156f, 0.75f, 0.7244f, 0.04f, "#ffffff", 'u', bgk = "#17604a", lh = 1.28f),
        tb("Is that a volcano", 2.06f, 0.08f, 0.4225f, 0.04f, "#1a241f", 'u', bgk = "#ffffff", lh = 1.28f),
        tb("It is a hill", 2.6916f, 0.19f, 0.2484f, 0.04f, "#ffffff", 'u', bgk = "#17604a", lh = 1.28f),
        pr("volcano", 2.32f, 0.31f, 0.62f, 0.34f, rad = 0.04f),
        tb("THAT IS A VOLCANO", 2.06f, 0.69f, 0.5448f, 0.04f, "#1a241f", 'u', bgk = "#ffffff", lh = 1.28f),
        tb("It is a tall hill", 2.613f, 0.8f, 0.327f, 0.04f, "#ffffff", 'u', bgk = "#17604a", lh = 1.28f),
        tb("Update?", 3.06f, 0.08f, 0.2479f, 0.04f, "#1a241f", 'u', bgk = "#ffffff", lh = 1.28f),
        tb("A farmer fixed it with a spoon", 3.2251f, 0.19f, 0.7149f, 0.04f, "#ffffff", 'u', bgk = "#17604a", lh = 1.28f),
        pr("street", 3.32f, 0.31f, 0.62f, 0.34f, rad = 0.04f),
        tb("Home by ten. Keep dinner warm.", 3.2f, 0.69f, 0.74f, 0.04f, "#ffffff", 'u', bgk = "#17604a", lh = 1.28f),
        tb("Dinner is gone", 3.06f, 0.83f, 0.3761f, 0.04f, "#1a241f", 'u', bgk = "#ffffff", lh = 1.28f))),
    unitTemplate("timeline", "stories", "Timeline", "One line through every slide", "#f1ddbd", loop = intArrayOf(1, 2), items = arrayOf(
        bx(0f, 0.5f, 1f, 0.004f, "#3b2314"),
        bx(1f, 0.5f, 1f, 0.004f, "#3b2314"),
        bx(2f, 0.5f, 1f, 0.004f, "#3b2314"),
        bx(3f, 0.5f, 1f, 0.004f, "#3b2314"),
        tb("How we got here", 0.08f, 0.08f, 0.84f, 0.15f, "#3b2314", 'd', lh = 0.96f),
        tb("Four years, one kitchen table", 0.08f, 0.56f, 0.7f, 0.042f, "#3b2314", 'u', lh = 1.3f),
        bx(1.08f, 0.4865f, 0.034f, 0f, "#b4481e", shape = "circle"),
        pr("latte", 1.08f, 0.08f, 0.84f, 0.36f),
        tb("2023", 1.08f, 0.55f, 0.84f, 0.14f, "#b4481e", 'd', lh = 1f),
        tb("We sold cakes from the back window.", 1.08f, 0.72f, 0.8f, 0.046f, "#3b2314", 'u', lh = 1.3f),
        bx(2.08f, 0.4865f, 0.034f, 0f, "#b4481e", shape = "circle"),
        tb("2025", 2.08f, 0.08f, 0.84f, 0.14f, "#b4481e", 'd', lh = 1f),
        tb("The first real shop, with one table.", 2.08f, 0.25f, 0.8f, 0.046f, "#3b2314", 'u', lh = 1.3f),
        pr("street", 2.08f, 0.56f, 0.84f, 0.36f),
        bx(3.08f, 0.4865f, 0.034f, 0f, "#b4481e", shape = "circle"),
        pr("coast", 3.08f, 0.08f, 0.84f, 0.36f),
        tb("2027", 3.08f, 0.55f, 0.84f, 0.14f, "#b4481e", 'd', lh = 1f),
        tb("A second one, by the sea.", 3.08f, 0.72f, 0.8f, 0.046f, "#3b2314", 'u', lh = 1.3f))),
    unitTemplate("howto", "guides", "How to", "Steps, one per slide", "#d5e4bd", loop = intArrayOf(1, 2, 3), items = arrayOf(
        tb("How to pack a week into one bag", 0.08f, 0.08f, 0.84f, 0.105f, "#1f2d16", 'd', lh = 0.98f),
        pr("coast", 0.08f, 0.54f, 0.84f, 0.38f, rad = 0.04f),
        tb("1", 1.08f, 0.03f, 0.4f, 0.3f, "#1f2d16", 'i', lh = 1f),
        pr("salt", 1.46f, 0.08f, 0.46f, 0.36f, rad = 0.04f),
        tb("Lay it all out", 1.08f, 0.53f, 0.84f, 0.1f, "#1f2d16", 'd', lh = 1f),
        tb("Then put a third of it back.", 1.08f, 0.76f, 0.76f, 0.046f, "#1f2d16", 'u', lh = 1.3f),
        tb("2", 2.08f, 0.03f, 0.4f, 0.3f, "#1f2d16", 'i', lh = 1f),
        pr("dunes", 2.46f, 0.08f, 0.46f, 0.36f, rad = 0.04f),
        tb("Roll, do not fold", 2.08f, 0.53f, 0.84f, 0.1f, "#1f2d16", 'd', lh = 1f),
        tb("Shoes go in first, along the bottom.", 2.08f, 0.76f, 0.76f, 0.046f, "#1f2d16", 'u', lh = 1.3f),
        tb("3", 3.08f, 0.03f, 0.4f, 0.3f, "#1f2d16", 'i', lh = 1f),
        pr("street", 3.46f, 0.08f, 0.46f, 0.36f, rad = 0.04f),
        tb("Leave a gap", 3.08f, 0.53f, 0.84f, 0.1f, "#1f2d16", 'd', lh = 1f),
        tb("You will bring something home.", 3.08f, 0.76f, 0.76f, 0.046f, "#1f2d16", 'u', lh = 1.3f))),
    unitTemplate("places", "guides", "Save this list", "Places, picks and favorites", "#fbeae2", loop = intArrayOf(1, 2, 3), items = arrayOf(
        ph("palace", 0f, 0f, 1f, 0.56f),
        tb("Nine places to eat in one weekend", 0.08f, 0.61f, 0.84f, 0.1f, "#5a1a2b", 'd', lh = 1f),
        pr("street", 1.08f, 0.08f, 0.3f, 0.255f, rad = 0.03f),
        tb("Corner stall", 1.43f, 0.095f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("Go early. Order whatever is on the board.", 1.43f, 0.17f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f),
        pr("latte", 1.08f, 0.375f, 0.3f, 0.255f, rad = 0.03f),
        tb("Cafe Aurora", 1.43f, 0.39f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("For the window seats and the second coffee.", 1.43f, 0.465f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f),
        pr("canal", 1.08f, 0.67f, 0.3f, 0.255f, rad = 0.03f),
        tb("Upstairs", 1.43f, 0.685f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("Ring the bell. Yes, that door.", 1.43f, 0.76f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f),
        pr("sail", 2.08f, 0.08f, 0.3f, 0.255f, rad = 0.03f),
        tb("The boat house", 2.43f, 0.095f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("Grilled fish, paper plates, no menu.", 2.43f, 0.17f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f),
        pr("salt", 2.08f, 0.375f, 0.3f, 0.255f, rad = 0.03f),
        tb("Sal", 2.43f, 0.39f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("Breakfast until four.", 2.43f, 0.465f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f),
        pr("coast", 2.08f, 0.67f, 0.3f, 0.255f, rad = 0.03f),
        tb("Hill Street", 2.43f, 0.685f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("A long walk up, a longer lunch.", 2.43f, 0.76f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f),
        pr("dunes", 3.08f, 0.08f, 0.3f, 0.255f, rad = 0.03f),
        tb("Last Light", 3.43f, 0.095f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("Dinner outside, if you book it.", 3.43f, 0.17f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f),
        pr("volcano", 3.08f, 0.375f, 0.3f, 0.255f, rad = 0.03f),
        tb("The Red Door", 3.43f, 0.39f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("One dish a day, and it runs out.", 3.43f, 0.465f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f),
        pr("beach", 3.08f, 0.67f, 0.3f, 0.255f, rad = 0.03f),
        tb("Number nine", 3.43f, 0.685f, 0.5f, 0.06f, "#5a1a2b", 'd', lh = 1f),
        tb("Your pick. Tell us in the comments.", 3.43f, 0.76f, 0.49f, 0.034f, "#5a1a2b", 'u', lh = 1.35f))),
    unitTemplate("recipe", "guides", "Recipe", "Ingredients, steps and the result", "#f6cf9b", loop = intArrayOf(2), items = arrayOf(
        pr("latte", 0.46f, 0.3f, 0.98f, 0f, mask = "circle"),
        tb("Cardamom latte", 0.08f, 0.07f, 0.86f, 0.14f, "#7b2712", 'd', lh = 0.96f),
        tb("Ten minutes,\ntwo cups", 0.08f, 0.88f, 0.5f, 0.04f, "#7b2712", 'b', lh = 1.25f),
        tb("You need", 1.08f, 0.05f, 0.8f, 0.085f, "#7b2712", 'i', lh = 1f),
        tb("2 shots of coffee, 300 ml milk, 4 cardamom pods, honey", 1.08f, 0.155f, 0.84f, 0.038f, "#7b2712", 'u', lh = 1.35f),
        tb("Then", 2.08f, 0.07f, 0.84f, 0.13f, "#7b2712", 'd', lh = 1f),
        tb("1", 2.08f, 0.275f, 0.16f, 0.12f, "#7b2712", 'i', lh = 1f),
        tb("Crush the pods and warm them in the milk.", 2.27f, 0.295f, 0.64f, 0.048f, "#7b2712", 'u', lh = 1.3f),
        tb("2", 2.08f, 0.485f, 0.16f, 0.12f, "#7b2712", 'i', lh = 1f),
        tb("Strain. Whisk until it doubles.", 2.27f, 0.505f, 0.64f, 0.048f, "#7b2712", 'u', lh = 1.3f),
        tb("3", 2.08f, 0.695f, 0.16f, 0.12f, "#7b2712", 'i', lh = 1f),
        tb("Pour over the coffee. Honey last.", 2.27f, 0.715f, 0.64f, 0.048f, "#7b2712", 'u', lh = 1.3f),
        ph("street", 3f, 0f, 1f, 0.7f),
        tb("Best on a cold step.", 3.08f, 0.75f, 0.84f, 0.1f, "#7b2712", 'd', lh = 1f))),
    unitTemplate("bigquote", "guides", "Big words", "A quote that runs across the cuts", "#1b3aa6", loop = intArrayOf(3), items = arrayOf(
        tb("Take the slow road", 0.09f, 0.1f, 3.86f, 0.36f, "#fff1d8", 'd', lh = 1f),
        tb("and look out of the window", 0.09f, 0.5f, 3.86f, 0.27f, "#fff1d8", 'i', lh = 1f),
        tb("Add who said it", 0.1f, 0.9f, 0.8f, 0.036f, "#fff1d8", 'u'),
        pr("beach", 2.2f, 0.83f, 1.7f, 0.12f))),
  // </posts>
    // ---------- Simple ----------
    Template("clean", "classic", "Clean white", "One photo per slide, white border", bg("solid", "#ffffff")) { d, k ->
        val x = k * d.w
        listOfNotNull(
            F(x + 60, 60f, d.w - 120, d.h - 190) { rad = 6f },
            if (k == 0) T("add a caption") { font = "Inter"; fs = 40f; bold = false; color = "#555555"; this.x = x + 60; y = d.h - 110; w = d.w - 120; al = "left" } else null,
        )
    },
    Template("bleed", "classic", "Full bleed", "Edge-to-edge photos, nothing else", bg("solid", "#111111")) { d, k ->
        listOf(F(k * d.w, 0f, d.w, d.h))
    },
    Template("black", "classic", "Gallery black", "Framed photos on black", bg("solid", "#0e0e0e")) { d, k ->
        val x = k * d.w
        listOf(
            F(x + 100, d.h * .12f, d.w - 200, d.h * .64f),
            T(if (k > 0) (k + 1).toString().padStart(2, '0') else "Untitled series") {
                font = "Playfair Display"; it = true; bold = false; fs = if (k > 0) 44f else 64f; color = "#e8e2d8"; this.x = x + 100; y = d.h * .8f; w = d.w - 200; al = "left"
            },
        )
    },
    Template("split", "classic", "Side by side", "Two photos on every slide", bg("solid", "#ffffff")) { d, k ->
        val x = k * d.w; val g = 14f
        listOf(F(x + g, g, d.w / 2 - g * 1.5f, d.h - g * 2), F(x + d.w / 2 + g / 2, g, d.w / 2 - g * 1.5f, d.h - g * 2))
    },
    Template("grid4", "classic", "Four up", "A tidy 2×2 grid per slide", bg("solid", "#f6f1ea")) { d, k ->
        val x = k * d.w; val g = 16f; val cw = (d.w - g * 3) / 2; val ch = (d.h - g * 3) / 2
        (0..3).map { i -> F(x + g + (i % 2) * (cw + g), g + (i / 2) * (ch + g), cw, ch) { rad = 10f } }
    },
    Template("border", "classic", "Color border", "Thick matte frame in one color", bg("solid", "#e9d8c4") { pat = "grain"; po = .08f }) { d, k ->
        listOf(F(k * d.w + 90, 90f, d.w - 180, d.h - 180))
    },
    Template("quote", "classic", "Quote card", "A calm serif quote", bg("solid", "#2b2d42") { pat = "grain"; po = .12f }) { d, k ->
        val x = k * d.w
        listOf(
            T("“") { font = "DM Serif Display"; fs = 300f; bold = false; color = "#ffd23f"; this.x = x + 60; y = d.h * .08f; w = 300f; al = "left" },
            T(if (k > 0) "Keep going. The next slide is the best part." else "Collect moments, not things.") {
                font = "DM Serif Display"; fs = 96f; bold = false; color = "#f6f1ea"; this.x = x + 90; y = d.h * .35f; w = d.w - 180; al = "left"; lh = 1.1f
            },
        )
    },

    // ---------- Seamless ----------
    Template("dump", "classic", "Photo dump", "Tilted photos spilling across slides",
        bg("aurora", "#fff4ea", "#ffd6e0", "#c1f0e8", "#d4c1ff") { seed = 11; pat = "grain"; po = .08f },
        seam = { d, i -> listOf(F(i * d.w - d.w * .17f, d.h * .3f, d.w * .34f, d.h * .28f) { rad = 22f; shadow = true; r = if (i % 2 == 1) 5f else -5f }) },
    ) { d, k ->
        val x = k * d.w
        val o = mutableListOf(
            F(x + d.w * .08f, d.h * .07f, d.w * .5f, d.h * .4f) { rad = 26f; shadow = true; r = -3f },
            F(x + d.w * .44f, d.h * .52f, d.w * .48f, d.h * .4f) { rad = 26f; shadow = true; r = 3f },
        )
        if (k == 0) {
            o += T("weekend dump") { font = "Caveat"; fs = 130f; color = "#2b2d42"; this.x = x + 40; y = d.h * .5f; w = d.w * .5f; r = -5f; lh = .95f }
            o += S("✨", x + d.w * .66f, d.h * .1f, 150f)
        }
        o
    },
    Template("travel", "classic", "Travel diary", "One panorama, polaroids on top", bg("solid", "#f4e9d8"),
        once = { d -> listOf(F(0f, d.h * .12f, d.tw, d.h * .5f) { sp = 1; spm = 0f }) },
    ) { d, k ->
        val x = k * d.w
        val o = mutableListOf(
            F(x + d.w * .18f, d.h * .5f, d.w * .48f, d.w * .58f) { frame = "polaroid"; r = if (k % 2 == 1) 5f else -6f },
            sh("tape", x + d.w * .32f, d.h * .48f, 220f, 60f, "#ffd23f") { op = .8f; r = -10f },
        )
        if (k == 0) o += T("Somewhere new") { font = "Playfair Display"; it = true; fs = 110f; bold = false; color = "#3d2c1e"; this.x = x + 60; y = d.h * .015f; w = d.w * 1.2f; al = "left" }
        o
    },
    Template("wave", "classic", "Ribbon", "A photo band runs through every slide",
        bg("solid", "#111111") { pat = "dots"; pc = "#ffffff"; po = .08f },
        once = { d -> listOf(F(0f, d.h * .3f, d.tw, d.h * .4f) { sp = 1; spm = 0f }) },
    ) { d, k ->
        val x = k * d.w
        listOf(F(x + d.w * .1f, d.h * .04f, d.w * .38f, d.h * .22f) { rad = 14f }, F(x + d.w * .52f, d.h * .74f, d.w * .38f, d.h * .22f) { rad = 14f })
    },
    Template("circles", "classic", "Bubbles", "Round photos floating over the seams",
        bg("aurora", "#fdf6ff", "#ffd6e0", "#bde0fe", "#c1f0e8") { seed = 5 },
        seam = { d, i ->
            val s = min(d.w, d.h) * .32f
            listOf(F(i * d.w - s / 2, d.h * .56f, s, s) { mask = "circle"; bw = 10f; bc = "#ffffff"; shadow = true })
        },
    ) { d, k ->
        val x = k * d.w; val s = min(d.w, d.h) * .56f; val m = min(d.w, d.h)
        listOf(
            F(x + d.w * .5f - s / 2, d.h * .1f, s, s) { mask = "circle"; shadow = true },
            F(x + d.w * .14f, d.h - m * .38f, m * .26f, m * .26f) { mask = "circle"; bw = 10f; bc = "#ffffff" },
        )
    },
    Template("scrap", "classic", "Scrapbook", "Tape, notes and doodles",
        bg("solid", "#efe6d8") { pat = "grid"; pc = "#8a6f55"; po = .12f },
        seam = { d, i -> listOf(sh("heart", i * d.w - 70, d.h * .44f, 140f, 130f, "#ff5a4e") { r = -12f }) },
    ) { d, k ->
        val x = k * d.w; val notes = listOf("best day ever", "core memory", "again soon", "no notes", "iconic", "the crew")
        listOf(
            F(x + d.w * .1f, d.h * .08f, d.w * .52f, d.h * .44f) { r = -4f; shadow = true; bw = 18f },
            sh("tape", x + d.w * .26f, d.h * .055f, 230f, 64f, "#f7c59f") { op = .85f; r = -8f },
            F(x + d.w * .4f, d.h * .5f, d.w * .5f, d.h * .38f) { r = 5f; shadow = true; bw = 18f },
            sh("tape", x + d.w * .62f, d.h * .48f, 220f, 62f, "#bde0fe") { op = .85f; r = 10f },
            T(notes[k % notes.size]) { font = "Caveat"; fs = 90f; color = "#3d2c1e"; this.x = x + d.w * .05f; y = d.h * .78f; w = d.w * .4f; r = -6f },
        )
    },
    Template("news", "classic", "Big news", "Bold words cut across the swipe",
        bg("linear", "#ff5a4e", "#ffd23f", "#ff8fc7", "#d4c1ff") { angle = 0f; stops = 3; pat = "dots"; pc = "#ffffff"; po = .18f },
        seam = { d, i ->
            if (i == 1) listOf(T("BIG NEWS") { font = "Anton"; fs = min(520f, d.h * .42f); bold = false; color = "#1a0f0e"; x = d.w * .25f; y = d.h * .2f; w = d.w * 1.5f; lh = .95f })
            else emptyList()
        },
    ) { d, k ->
        val x = k * d.w
        when (k) {
            0 -> listOf(T("swipe to see →") { font = "Inter"; fs = 48f; color = "#1a0f0e"; bg = "#ffffff"; bgm = "line"; this.x = x + d.w * .1f; y = d.h * .8f; w = d.w * .8f })
            1 -> emptyList()
            else -> listOf(F(x + 80, 80f, d.w - 160, d.h - 160) { rad = 40f })
        }
    },

    Template("torn", "classic", "Torn pages", "Full photos joined by torn paper", bg("solid", "#f6f1ea"), trans = "torn") { d, k ->
        val x = k * d.w
        listOfNotNull(
            F(x, 0f, d.w, d.h),
            if (k == 0) T("the good days") { font = "Caveat"; fs = 130f; bold = true; color = "#ffffff"; sh = "soft"; this.x = x + 70; y = d.h * .8f; w = d.w - 140; al = "left"; r = -3f } else null,
        )
    },

    // ---------- Fun ----------
    Template("zine", "classic", "Zine cutout", "Torn photos, tape and brush strokes", bg("solid", "#e8dcc8") { pat = "grain"; po = .1f }, trans = "brush") { d, k ->
        val x = k * d.w; val words = listOf("cut", "paste", "repeat", "keep", "this")
        listOf(
            F(x + d.w * .1f, d.h * .1f, d.w * .8f, d.h * .56f) { edge = "torn"; r = if (k % 2 == 1) 3f else -3f; shadow = true; seed = k * 7 + 3 },
            sh("tape", x + d.w * .38f, d.h * .065f, 240f, 64f, "#f7c59f") { op = .85f; r = -6f },
            T(words[k % words.size]) { font = "Courier Prime"; fs = 64f; bold = true; color = "#ffffff"; bg = "#111111"; bgm = "line"; this.x = x + d.w * .1f; y = d.h * .76f; w = d.w * .6f; al = "left"; up = true; ls = 4f },
        )
    },
    Template("film", "classic", "Film roll", "Sprocket holes and frames", bg("solid", "#161616") { pat = "grain"; po = .1f }) { d, k ->
        val x = k * d.w; val n = 6; val hw = d.w / n; val o = mutableListOf<El>()
        for (i in 0 until n) {
            o += sh("rect", x + i * hw + hw * .25f, d.h * .035f, hw * .5f, d.h * .05f, "#f6f1ea") { rad = 8f }
            o += sh("rect", x + i * hw + hw * .25f, d.h * .915f, hw * .5f, d.h * .05f, "#f6f1ea") { rad = 8f }
        }
        o += F(x + 30, d.h * .13f, d.w - 60, d.h * .74f) { fp = "film" }
        o += T("${k + 1}A") { font = "Courier Prime"; fs = 34f; bold = true; color = "#ff9f1c"; this.x = x + 40; y = d.h * .09f - 26; w = 120f; al = "left" }
        o
    },
    Template("bday", "classic", "Birthday", "Confetti, hearts and a big name",
        bg("aurora", "#ffe5ec", "#ffb3c6", "#ffd23f", "#bde0fe") { seed = 42 }) { d, k ->
        val x = k * d.w; val em = listOf("🎉", "🎈", "🎂", "🥳", "💖", "🎁")
        val o = if (k > 0) mutableListOf(F(x + 70, 70f, d.w - 140, d.h - 140) { rad = 60f; bw = 16f })
        else mutableListOf(
            F(x + d.w * .14f, d.h * .22f, d.w * .72f, d.w * .72f) { mask = "heart"; shadow = true },
            T("Happy birthday") { font = "Pacifico"; fs = 110f; bold = false; color = "#ff5a4e"; this.x = x + d.w * .05f; y = d.h * .04f; w = d.w * .9f },
        )
        o += S(em[k % em.size], x + d.w * (if (k % 2 == 1) .72f else .08f), d.h * .8f, 150f)
        o
    },
    Template("tot", "classic", "This or that", "Poll-style pairs",
        bg("linear", "#3a86ff", "#8e6cff", "#ff8fc7", "#d4c1ff") { angle = 90f; stops = 2 }) { d, k ->
        val x = k * d.w
        listOf(
            T("this or that?") { font = "Archivo Black"; fs = min(90f, d.h * .07f); bold = false; color = "#ffffff"; this.x = x + 60; y = d.h * .05f; w = d.w - 120; up = true },
            F(x + 60, d.h * .18f, d.w - 120, d.h * .35f) { rad = 36f },
            T("OR") { font = "Anton"; fs = min(100f, d.h * .07f); bold = false; color = "#ffd23f"; this.x = x + d.w / 2 - 100; y = d.h * .535f; w = 200f },
            F(x + 60, d.h * .62f, d.w - 120, d.h * .35f) { rad = 36f },
        )
    },
    Template("arches", "classic", "Soft arches", "Arch-shaped photos in pastel",
        bg("aurora", "#fff8f0", "#ffd6c2", "#f4e1ff", "#d8f3ec") { seed = 21; pat = "grain"; po = .06f }) { d, k ->
        val x = k * d.w; val lab = listOf("morning", "noon", "golden hour", "night", "after")
        listOf(
            F(x + d.w * .16f, d.h * .1f, d.w * .68f, d.h * .66f) { mask = "arch" },
            T(lab[k % lab.size]) { font = "Playfair Display"; it = true; bold = false; fs = 80f; color = "#6b4f3a"; this.x = x + d.w * .1f; y = d.h * .8f; w = d.w * .8f },
        )
    },

    // ---------- Text-led ----------
    Template("tips", "classic", "Tips carousel", "Big numbers, short tips", bg("solid", "#ffd23f")) { d, k ->
        val x = k * d.w
        if (k == 0) listOf(
            T("5 tips you need to know") { font = "Archivo Black"; bold = false; fs = 120f; color = "#111111"; this.x = x + 70; y = d.h * .25f; w = d.w - 140; al = "left"; lh = 1f },
            T("swipe →") { font = "Inter"; fs = 44f; color = "#111111"; this.x = x + 70; y = d.h * .82f; w = 300f; al = "left" },
        ) else listOf(
            T(k.toString()) { font = "Anton"; bold = false; fs = 300f; color = "#111111"; this.x = x + 60; y = d.h * .06f; w = 300f; al = "left"; lh = 1f },
            T("Write a short headline") { font = "Archivo Black"; bold = false; fs = 76f; color = "#111111"; this.x = x + 70; y = d.h * .45f; w = d.w - 140; al = "left"; lh = 1.05f },
            T("One or two lines that explain the tip in plain words.") { font = "Inter"; bold = false; fs = 42f; color = "#3b3b3b"; this.x = x + 70; y = d.h * .66f; w = d.w - 140; al = "left"; lh = 1.35f },
        )
    },
    Template("menu", "classic", "Favorites list", "Numbered picks with photos",
        bg("solid", "#fefae0") { pat = "lines"; pc = "#bc6c25"; po = .15f }) { d, k ->
        val x = k * d.w
        if (k == 0) listOf(
            T("things I loved this month") { font = "Shrikhand"; fs = 100f; bold = false; color = "#bc6c25"; this.x = x + 60; y = d.h * .08f; w = d.w - 120; al = "left"; lh = 1.05f },
            F(x + d.w * .1f, d.h * .46f, d.w * .8f, d.h * .46f) { mask = "arch" },
        ) else listOf(
            T(k.toString()) { font = "Anton"; fs = 240f; bold = false; color = "#dda15e"; this.x = x + 50; y = 30f; w = 260f; al = "left"; lh = 1f },
            F(x + 80, d.h * .3f, d.w - 160, d.h * .44f) { rad = 30f },
            T("Write a line about it") { font = "Courier Prime"; fs = 48f; bold = true; color = "#283618"; this.x = x + 80; y = d.h * .8f; w = d.w - 160; al = "left" },
        )
    },
    Template("mag", "classic", "Magazine", "Editorial cover and spreads", bg("solid", "#ffffff")) { d, k ->
        val x = k * d.w
        if (k == 0) listOf(
            F(x, 0f, d.w, d.h * .7f),
            T("The Weekend Issue") { font = "DM Serif Display"; bold = false; fs = 120f; color = "#111111"; this.x = x + 50; y = d.h * .73f; w = d.w - 100; al = "left"; lh = 1f },
            T("Vol. 01") { font = "Inter"; fs = 32f; color = "#111111"; this.x = x + 50; y = d.h * .93f; w = 300f; al = "left"; up = true; ls = 6f },
        ) else listOf(
            F(x + 50, 50f, d.w * .58f, d.h - 100),
            T("Chapter $k") { font = "Inter"; fs = 30f; color = "#ff5a4e"; this.x = x + d.w * .64f; y = d.h * .12f; w = d.w * .32f; al = "left"; up = true; ls = 4f },
            T("A short story about this photo goes here.") { font = "DM Serif Display"; bold = false; fs = 56f; color = "#111111"; this.x = x + d.w * .64f; y = d.h * .2f; w = d.w * .32f; al = "left"; lh = 1.1f },
        )
    },
    Template("day", "classic", "Day in my life", "Times and moments, great for stories", bg("solid", "#f6f1ea")) { d, k ->
        val x = k * d.w; val t = listOf("7:00 am", "9:30 am", "1:00 pm", "4:45 pm", "7:30 pm", "11:00 pm")
        listOf(
            T(t[k % t.size]) { font = "Space Grotesk"; fs = 52f; color = "#ffffff"; bg = "#111111"; bgm = "line"; this.x = x + 60; y = d.h * .06f; w = 360f; al = "left" },
            F(x + 60, d.h * .15f, d.w - 120, d.h * .66f) { rad = 28f },
            T("what happened here") { font = "Caveat"; fs = 84f; color = "#111111"; this.x = x + 60; y = d.h * .84f; w = d.w - 120; al = "left" },
        )
    },
    Template("ba", "classic", "Before / after", "Labeled steps, side by side", bg("solid", "#111111")) { d, k ->
        val x = k * d.w; val l = when (k) { 0 -> "Before"; 1 -> "After"; else -> "Step ${k + 1}" }
        listOf(
            F(x + 30, 30f, d.w - 60, d.h - 60) { rad = 24f },
            T(l) { font = "Space Grotesk"; fs = 60f; color = "#111111"; bg = "#ffffff"; bgm = "line"; this.x = x + 60; y = 60f; w = 360f; al = "left" },
        )
    },
)

/** Applies a template to [p], replacing its background and elements. */
fun buildTemplate(p: Project, t: Template) {
    val b = t.bg.copy(c = t.bg.c.toMutableList())
    while (b.c.size < 4) b.c.add(listOf("#ffd6e0", "#c1f0e8", "#d4c1ff")[b.c.size - 1])
    p.bg = b
    val d = Dims(p.W, p.H, p.n)
    p.els = (t.once?.invoke(d) ?: emptyList()).toMutableList()
    for (k in 0 until p.n) p.els += t.slide(d, k)
    t.seam?.let { s -> for (i in 1 until p.n) p.els += s(d, i) }
    t.trans?.let { k -> for (i in 1 until p.n) p.els += transEl(k, i, d, 100 + i * 31) }
    // pieces that cross into the next slide keep their place in the pile
    if (p.els.any { it.z >= 0 }) { p.els.sortBy { it.z }; p.els.forEach { it.z = -1 } }
    p.els.filter { it.t == "img" && it.demo == null }.forEachIndexed { i, e -> e.demo = app.kainchi.render.Samples.NAMES[(i + maxOf(0, TEMPLATES.indexOf(t)) * 3) % app.kainchi.render.Samples.NAMES.size] } // each design opens with its own photo; neighbours never match
    p.tpl = t.k
}

/* ---------------- Transitions on slide edges ---------------- */
class TStyle(val w: Float, val amp: Float, val fill: String, val fill2: String? = null, val shadow: Boolean = true)

val TRANS = listOf("torn" to "Torn paper", "ripped" to "Ripped", "deckle" to "Deckle", "zigzag" to "Pinking", "wave" to "Wave", "scallop" to "Scallop", "brush" to "Brush")
val TSTYLE = mapOf(
    "torn" to TStyle(120f, 34f, "#ffffff"), "ripped" to TStyle(150f, 36f, "#ffffff", "#d9c3a5"),
    "deckle" to TStyle(90f, 16f, "#f4ecdf"), "zigzag" to TStyle(80f, 22f, "#ffffff"),
    "wave" to TStyle(90f, 26f, "#ffffff"), "scallop" to TStyle(90f, 24f, "#ffffff"), "brush" to TStyle(90f, 26f, "#111111", shadow = false),
)
val EDGES = listOf("none" to "Straight", "torn" to "Torn", "deckle" to "Deckle", "zigzag" to "Pinking", "wave" to "Wave", "scallop" to "Scallop")

fun transEl(k: String, i: Int, d: Dims, seed: Int = (0 until 10000).random()): El {
    val st = TSTYLE[k] ?: TSTYLE.getValue("torn")
    return El(id = uid(), t = "trans", shape = k, x = i * d.w - st.w / 2, y = -20f, w = st.w, h = d.h + 40, amp = st.amp, fill = st.fill, fill2 = st.fill2, shadow = st.shadow, seed = seed)
}

/** Whether [e] is a strip that joins slides, not a single tear placed by hand. */
val El.onSeam get() = t == "trans" && !free

/** Which slide edge [e] sits on, or -1 when it is not near one. */
fun nearSeam(e: El, w: Float): Int { if (e.free) return -1; val c = (e.x + e.w / 2) / w; val i = kotlin.math.round(c).toInt(); return if (kotlin.math.abs(c - i) < .25f) i else -1 }

/** Keeps one strip on every slide edge after slides are added or removed. */
fun fillSeams(p: Project) {
    val w = p.W
    val tr = p.els.filter { it.t == "trans" && nearSeam(it, w) >= 0 }
    val t = TEMPLATES.find { it.k == p.tpl }
    val seen = HashSet<Int>()
    p.els = p.els.filter { e ->
        if (e.t != "trans") return@filter true
        val i = nearSeam(e, w); if (i < 0) return@filter true
        if (i < 1 || i > p.n - 1 || i in seen) false else { seen += i; true }
    }.toMutableList()
    val base = tr.lastOrNull()
    if (base == null && t?.trans == null) return
    val d = Dims(p.W, p.H, p.n)
    for (i in 1 until p.n) if (i !in seen) p.els += base?.copyDeep()?.apply { id = uid(); x = i * w - base.w / 2; seed = (0 until 10000).random() } ?: transEl(t!!.trans!!, i, d)
}

/** Continues the project's template onto a newly added slide at index [at]. */
fun extendTemplate(p: Project, at: Int): Boolean {
    for (e in p.els) if (e.sp != 0) e.w = p.TW - e.x - e.spm
    val t = TEMPLATES.find { it.k == p.tpl }
    if (t != null) {
        val d = Dims(p.W, p.H, p.n)
        val names = app.kainchi.render.Samples.NAMES
        p.els += t.slide(d, at).onEachIndexed { i, e -> e.z = -1; if (e.t == "img" && e.demo == null) e.demo = names[(at + i * 4) % names.size] }
        t.seam?.let { s ->
            if (at > 0) p.els += s(d, at)
            if (at < p.n - 1) p.els += s(d, at + 1)
        }
    }
    fillSeams(p)
    return t != null
}
