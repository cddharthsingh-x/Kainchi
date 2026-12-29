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
    val slide: (Dims, Int) -> List<El>,
)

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

val TEMPLATES: List<Template> = listOf(
    // ---------- Simple ----------
    Template("clean", "simple", "Clean white", "One photo per slide, white border", bg("solid", "#ffffff")) { d, k ->
        val x = k * d.w
        listOfNotNull(
            F(x + 60, 60f, d.w - 120, d.h - 190) { rad = 6f },
            if (k == 0) T("add a caption") { font = "Inter"; fs = 40f; bold = false; color = "#555555"; this.x = x + 60; y = d.h - 110; w = d.w - 120; al = "left" } else null,
        )
    },
    Template("bleed", "simple", "Full bleed", "Edge-to-edge photos, nothing else", bg("solid", "#111111")) { d, k ->
        listOf(F(k * d.w, 0f, d.w, d.h))
    },
    Template("black", "simple", "Gallery black", "Framed photos on black", bg("solid", "#0e0e0e")) { d, k ->
        val x = k * d.w
        listOf(
            F(x + 100, d.h * .12f, d.w - 200, d.h * .64f),
            T(if (k > 0) (k + 1).toString().padStart(2, '0') else "Untitled series") {
                font = "Playfair Display"; it = true; bold = false; fs = if (k > 0) 44f else 64f; color = "#e8e2d8"; this.x = x + 100; y = d.h * .8f; w = d.w - 200; al = "left"
            },
        )
    },
    Template("split", "simple", "Side by side", "Two photos on every slide", bg("solid", "#ffffff")) { d, k ->
        val x = k * d.w; val g = 14f
        listOf(F(x + g, g, d.w / 2 - g * 1.5f, d.h - g * 2), F(x + d.w / 2 + g / 2, g, d.w / 2 - g * 1.5f, d.h - g * 2))
    },
    Template("grid4", "simple", "Four up", "A tidy 2×2 grid per slide", bg("solid", "#f6f1ea")) { d, k ->
        val x = k * d.w; val g = 16f; val cw = (d.w - g * 3) / 2; val ch = (d.h - g * 3) / 2
        (0..3).map { i -> F(x + g + (i % 2) * (cw + g), g + (i / 2) * (ch + g), cw, ch) { rad = 10f } }
    },
    Template("border", "simple", "Color border", "Thick matte frame in one color", bg("solid", "#e9d8c4") { pat = "grain"; po = .08f }) { d, k ->
        listOf(F(k * d.w + 90, 90f, d.w - 180, d.h - 180))
    },
    Template("quote", "simple", "Quote card", "A calm serif quote", bg("solid", "#2b2d42") { pat = "grain"; po = .12f }) { d, k ->
        val x = k * d.w
        listOf(
            T("“") { font = "DM Serif Display"; fs = 300f; bold = false; color = "#ffd23f"; this.x = x + 60; y = d.h * .08f; w = 300f; al = "left" },
            T(if (k > 0) "Keep going. The next slide is the best part." else "Collect moments, not things.") {
                font = "DM Serif Display"; fs = 96f; bold = false; color = "#f6f1ea"; this.x = x + 90; y = d.h * .35f; w = d.w - 180; al = "left"; lh = 1.1f
            },
        )
    },

    // ---------- Seamless ----------
    Template("dump", "seamless", "Photo dump", "Tilted photos spilling across slides",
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
    Template("travel", "seamless", "Travel diary", "One panorama, polaroids on top", bg("solid", "#f4e9d8"),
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
    Template("wave", "seamless", "Ribbon", "A photo band runs through every slide",
        bg("solid", "#111111") { pat = "dots"; pc = "#ffffff"; po = .08f },
        once = { d -> listOf(F(0f, d.h * .3f, d.tw, d.h * .4f) { sp = 1; spm = 0f }) },
    ) { d, k ->
        val x = k * d.w
        listOf(F(x + d.w * .1f, d.h * .04f, d.w * .38f, d.h * .22f) { rad = 14f }, F(x + d.w * .52f, d.h * .74f, d.w * .38f, d.h * .22f) { rad = 14f })
    },
    Template("circles", "seamless", "Bubbles", "Round photos floating over the seams",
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
    Template("scrap", "seamless", "Scrapbook", "Tape, notes and doodles",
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
    Template("news", "seamless", "Big news", "Bold words cut across the swipe",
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

    Template("torn", "seamless", "Torn pages", "Full photos joined by torn paper", bg("solid", "#f6f1ea"), trans = "torn") { d, k ->
        val x = k * d.w
        listOfNotNull(
            F(x, 0f, d.w, d.h),
            if (k == 0) T("the good days") { font = "Caveat"; fs = 130f; bold = true; color = "#ffffff"; sh = "soft"; this.x = x + 70; y = d.h * .8f; w = d.w - 140; al = "left"; r = -3f } else null,
        )
    },

    // ---------- Fun ----------
    Template("zine", "fun", "Zine cutout", "Torn photos, tape and brush strokes", bg("solid", "#e8dcc8") { pat = "grain"; po = .1f }, trans = "brush") { d, k ->
        val x = k * d.w; val words = listOf("cut", "paste", "repeat", "keep", "this")
        listOf(
            F(x + d.w * .1f, d.h * .1f, d.w * .8f, d.h * .56f) { edge = "torn"; r = if (k % 2 == 1) 3f else -3f; shadow = true; seed = k * 7 + 3 },
            sh("tape", x + d.w * .38f, d.h * .065f, 240f, 64f, "#f7c59f") { op = .85f; r = -6f },
            T(words[k % words.size]) { font = "Courier Prime"; fs = 64f; bold = true; color = "#ffffff"; bg = "#111111"; bgm = "line"; this.x = x + d.w * .1f; y = d.h * .76f; w = d.w * .6f; al = "left"; up = true; ls = 4f },
        )
    },
    Template("film", "fun", "Film roll", "Sprocket holes and frames", bg("solid", "#161616") { pat = "grain"; po = .1f }) { d, k ->
        val x = k * d.w; val n = 6; val hw = d.w / n; val o = mutableListOf<El>()
        for (i in 0 until n) {
            o += sh("rect", x + i * hw + hw * .25f, d.h * .035f, hw * .5f, d.h * .05f, "#f6f1ea") { rad = 8f }
            o += sh("rect", x + i * hw + hw * .25f, d.h * .915f, hw * .5f, d.h * .05f, "#f6f1ea") { rad = 8f }
        }
        o += F(x + 30, d.h * .13f, d.w - 60, d.h * .74f) { fp = "film" }
        o += T("${k + 1}A") { font = "Courier Prime"; fs = 34f; bold = true; color = "#ff9f1c"; this.x = x + 40; y = d.h * .09f - 26; w = 120f; al = "left" }
        o
    },
    Template("bday", "fun", "Birthday", "Confetti, hearts and a big name",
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
    Template("tot", "fun", "This or that", "Poll-style pairs",
        bg("linear", "#3a86ff", "#8e6cff", "#ff8fc7", "#d4c1ff") { angle = 90f; stops = 2 }) { d, k ->
        val x = k * d.w
        listOf(
            T("this or that?") { font = "Archivo Black"; fs = min(90f, d.h * .07f); bold = false; color = "#ffffff"; this.x = x + 60; y = d.h * .05f; w = d.w - 120; up = true },
            F(x + 60, d.h * .18f, d.w - 120, d.h * .35f) { rad = 36f },
            T("OR") { font = "Anton"; fs = min(100f, d.h * .07f); bold = false; color = "#ffd23f"; this.x = x + d.w / 2 - 100; y = d.h * .535f; w = 200f },
            F(x + 60, d.h * .62f, d.w - 120, d.h * .35f) { rad = 36f },
        )
    },
    Template("arches", "fun", "Soft arches", "Arch-shaped photos in pastel",
        bg("aurora", "#fff8f0", "#ffd6c2", "#f4e1ff", "#d8f3ec") { seed = 21; pat = "grain"; po = .06f }) { d, k ->
        val x = k * d.w; val lab = listOf("morning", "noon", "golden hour", "night", "after")
        listOf(
            F(x + d.w * .16f, d.h * .1f, d.w * .68f, d.h * .66f) { mask = "arch" },
            T(lab[k % lab.size]) { font = "Playfair Display"; it = true; bold = false; fs = 80f; color = "#6b4f3a"; this.x = x + d.w * .1f; y = d.h * .8f; w = d.w * .8f },
        )
    },

    // ---------- Text-led ----------
    Template("tips", "text", "Tips carousel", "Big numbers, short tips", bg("solid", "#ffd23f")) { d, k ->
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
    Template("menu", "text", "Favorites list", "Numbered picks with photos",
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
    Template("mag", "text", "Magazine", "Editorial cover and spreads", bg("solid", "#ffffff")) { d, k ->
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
    Template("day", "text", "Day in my life", "Times and moments, great for stories", bg("solid", "#f6f1ea")) { d, k ->
        val x = k * d.w; val t = listOf("7:00 am", "9:30 am", "1:00 pm", "4:45 pm", "7:30 pm", "11:00 pm")
        listOf(
            T(t[k % t.size]) { font = "Space Grotesk"; fs = 52f; color = "#ffffff"; bg = "#111111"; bgm = "line"; this.x = x + 60; y = d.h * .06f; w = 360f; al = "left" },
            F(x + 60, d.h * .15f, d.w - 120, d.h * .66f) { rad = 28f },
            T("what happened here") { font = "Caveat"; fs = 84f; color = "#111111"; this.x = x + 60; y = d.h * .84f; w = d.w - 120; al = "left" },
        )
    },
    Template("ba", "text", "Before / after", "Labeled steps, side by side", bg("solid", "#111111")) { d, k ->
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
        p.els += t.slide(d, at)
        t.seam?.let { s ->
            if (at > 0) p.els += s(d, at)
            if (at < p.n - 1) p.els += s(d, at + 1)
        }
    }
    fillSeams(p)
    return t != null
}
