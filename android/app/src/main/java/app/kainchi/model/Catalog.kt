package app.kainchi.model

/** Fonts for text: family name and the short label shown in the picker. */
val FONTS = listOf(
    "Bodoni Moda" to "Couture", "Figtree" to "Plain", "Nothing You Could Do" to "Note",
    "Inter" to "Clean", "Anton" to "Bold", "Bebas Neue" to "Poster", "Playfair Display" to "Elegant",
    "DM Serif Display" to "Serif", "Caveat" to "Hand", "Permanent Marker" to "Marker", "Pacifico" to "Script",
    "Space Grotesk" to "Tech", "Archivo Black" to "Heavy", "Shrikhand" to "Retro", "Courier Prime" to "Type",
    "Sora" to "Round", "Unbounded" to "Wide",
)

val SWATCH = listOf(
    "#ffffff", "#111111", "#ff5a4e", "#ffd23f", "#4cd6a1", "#3a86ff",
    "#8e6cff", "#ff8fc7", "#f4e9d8", "#2b2d42", "#0b6e4f", "#ff9f1c",
)

val PALETTES = listOf(
    listOf("#ffd6e0", "#ffefcf", "#c1f0e8", "#d4c1ff"), listOf("#ff5a4e", "#ffd23f", "#ffffff", "#1a0f0e"),
    listOf("#0f1b2d", "#1f4e79", "#7fb3d5", "#f6f1ea"), listOf("#f6f1ea", "#e8d5b7", "#b08968", "#3d2c1e"),
    listOf("#141414", "#2a2a2a", "#ff3d7f", "#ffe66d"), listOf("#e3f2e1", "#a8d5ba", "#4a9b7f", "#1d3b2f"),
    listOf("#fde2e4", "#fad2e1", "#bee1e6", "#cddafd"), listOf("#ff6b35", "#f7c59f", "#efefd0", "#004e89"),
    listOf("#2d00f7", "#8900f2", "#e500a4", "#ffb3ef"), listOf("#fefae0", "#dda15e", "#bc6c25", "#283618"),
    listOf("#001219", "#0a9396", "#94d2bd", "#ee9b00"), listOf("#ffcad4", "#f4acb7", "#9d8189", "#ffe5d9"),
)

val EMOJI = linkedMapOf(
    "Faces" to "😀 😂 🥹 😍 🤩 😎 🥳 😭 🤯 🫠 😴 🤭 🙈 💀 👻 🤡",
    "Love" to "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 💖 💘 💕 💌 💋 🌹 🫶 💐",
    "Fun" to "✨ ⭐ 🌟 💫 🔥 🎉 🎊 🎈 🎁 🏆 🎵 🎧 📸 🎬 💥 💯",
    "Travel" to "✈️ 🌍 🗺️ 🏝️ 🏔️ 🌅 🌊 🚗 🏕️ 🗼 🚂 🧳 🌴 ⛱️ 🌙 ☀️",
    "Food" to "☕ 🍕 🍔 🍜 🍣 🍩 🍦 🧁 🍰 🍓 🍉 🥑 🍹 🍷 🥂 🍿",
    "Nature" to "🌸 🌼 🌻 🌷 🍀 🌿 🍂 🦋 🐝 🐶 🐱 🐻 🦄 🌈 ☁️ ❄️",
    "Hands" to "👍 ✌️ 🤞 👌 🤙 👏 🙌 💪 👀 🫡 ✍️ 👑 💎 🕶️ 💅 🎀",
)

val DOODLES = listOf(
    "sparkle" to "Sparkle", "star" to "Star", "heart" to "Heart", "tape" to "Tape", "arrow" to "Arrow",
    "blob" to "Blob", "circle" to "Circle", "rect" to "Box", "line" to "Line", "hex" to "Hex",
)
/** Fill colors for doodle icons in the sticker picker. */
val DOODLE_ICON_FILL = mapOf(
    "sparkle" to "#ffffff", "star" to "#ffd23f", "heart" to "#ff5a4e", "tape" to "#f4e9d8", "arrow" to "#ffffff",
    "blob" to "#8e6cff", "circle" to "#4cd6a1", "rect" to "#3a86ff", "line" to "#ffffff", "hex" to "#ff8fc7",
)

val MASKS = listOf(
    "rect" to "Square", "circle" to "Circle", "arch" to "Arch", "heart" to "Heart",
    "star" to "Star", "blob" to "Blob", "hex" to "Hex",
)

val FILTERS: Map<String, Map<String, Float>> = linkedMapOf(
    "none" to mapOf(),
    "warm" to mapOf("wa" to 30f, "sa" to 10f, "br" to 4f),
    "cool" to mapOf("wa" to -28f, "co" to 6f),
    "vivid" to mapOf("sa" to 40f, "co" to 18f),
    "fade" to mapOf("fa" to 45f, "co" to -12f, "sa" to -12f),
    "film" to mapOf("fa" to 22f, "wa" to 16f, "co" to 8f, "gr" to 30f, "vi" to 30f),
    "mono" to mapOf("sa" to -100f, "co" to 12f),
    "noir" to mapOf("sa" to -100f, "co" to 45f, "br" to -6f, "vi" to 45f),
    "vintage" to mapOf("wa" to 28f, "fa" to 30f, "sa" to -25f, "gr" to 35f, "vi" to 35f),
    "dream" to mapOf("br" to 12f, "fa" to 28f, "sa" to 14f, "wa" to -6f),
    "golden" to mapOf("wa" to 42f, "sa" to 22f, "br" to 6f, "vi" to 20f),
    "punch" to mapOf("co" to 35f, "sa" to 28f, "vi" to 25f),
)

val ADJ = listOf(
    "br" to "Brightness", "co" to "Contrast", "sa" to "Saturation", "wa" to "Warmth",
    "fa" to "Fade", "vi" to "Vignette", "gr" to "Grain",
)

class TextPreset(val label: String, val apply: El.() -> Unit)

val TEXT_PRESETS = linkedMapOf(
    "title" to TextPreset("Title") { text = "Sunday"; font = "Bodoni Moda"; fs = 300f; bold = false; lh = 1f; ls = -5f },
    "slant" to TextPreset("by the sea") { text = "by the sea"; font = "Bodoni Moda"; fs = 200f; bold = false; it = true; lh = 1f; ls = -3f },
    "cap" to TextPreset("Caption") { text = "Day one"; font = "Figtree"; fs = 54f; bold = false; al = "left"; w = 600f },
    "note" to TextPreset("we stayed") { text = "we stayed"; font = "Nothing You Could Do"; fs = 96f; bold = false; r = -4f },
    "head" to TextPreset("Big heading") { text = "Big heading"; font = "Anton"; fs = 150f; bold = false; up = true; lh = 1f },
    "sub" to TextPreset("Subheading") { text = "A little subheading"; font = "Space Grotesk"; fs = 64f; bold = true },
    "body" to TextPreset("Body text") { text = "Tell the story here. Tap to edit."; font = "Inter"; fs = 44f; bold = false; lh = 1.35f; w = 760f },
    "hand" to TextPreset("Handwritten") { text = "what a day"; font = "Caveat"; fs = 120f; bold = true; color = "#ff5a4e" },
    "serif" to TextPreset("Elegant serif") { text = "Moments"; font = "Playfair Display"; fs = 130f; bold = false; it = true },
    "pill" to TextPreset("Highlight") { text = "swipe for more"; font = "Inter"; fs = 52f; bold = true; bg = "#ffd23f"; bgm = "line"; color = "#111111"; w = 700f },
    "outline" to TextPreset("Outline") { text = "LOUD"; font = "Archivo Black"; fs = 180f; bold = false; hollow = true; sw = 4f; sc = "#111111"; ls = 6f },
    "glow" to TextPreset("Neon glow") { text = "tonight"; font = "Pacifico"; fs = 120f; bold = false; color = "#ff8fc7"; sh = "glow" },
    "retro" to TextPreset("Retro") { text = "Summer"; font = "Shrikhand"; fs = 140f; bold = false; color = "#ff5a4e"; sh = "hard"; sc = "#ffd23f" },
    "type" to TextPreset("Typewriter") { text = "dear diary,"; font = "Courier Prime"; fs = 56f; bold = false; al = "left" },
)

/* ---------------- Collage layouts ----------------
   Each rect is [x, y, w, h]. x and w are in slides, y and h are fractions of the height. */
typealias Rects = List<FloatArray>

private fun r(x: Float, y: Float, w: Float, h: Float) = floatArrayOf(x, y, w, h)
private const val T3 = 1f / 3f

val L1: Map<String, Rects> = linkedMapOf(
    "full" to listOf(r(0f, 0f, 1f, 1f)),
    "halves" to listOf(r(0f, 0f, .5f, 1f), r(.5f, 0f, .5f, 1f)),
    "stack" to listOf(r(0f, 0f, 1f, .5f), r(0f, .5f, 1f, .5f)),
    "hero3" to listOf(r(0f, 0f, .62f, 1f), r(.62f, 0f, .38f, .5f), r(.62f, .5f, .38f, .5f)),
    "top3" to listOf(r(0f, 0f, 1f, .58f), r(0f, .58f, T3, .42f), r(T3, .58f, T3, .42f), r(2 * T3, .58f, T3, .42f)),
    "grid4" to listOf(r(0f, 0f, .5f, .5f), r(.5f, 0f, .5f, .5f), r(0f, .5f, .5f, .5f), r(.5f, .5f, .5f, .5f)),
    "mosaic5" to listOf(r(0f, 0f, .5f, .55f), r(.5f, 0f, .5f, .55f), r(0f, .55f, T3, .45f), r(T3, .55f, T3, .45f), r(2 * T3, .55f, T3, .45f)),
    "grid6" to listOf(r(0f, 0f, T3, .5f), r(T3, 0f, T3, .5f), r(2 * T3, 0f, T3, .5f), r(0f, .5f, T3, .5f), r(T3, .5f, T3, .5f), r(2 * T3, .5f, T3, .5f)),
    "grid9" to (0..2).flatMap { row -> (0..2).map { c -> r(c * T3, row * T3, T3, T3) } },
    "center" to listOf(r(.1f, .1f, .8f, .8f)),
    "strip3" to listOf(r(.08f, 0f, .84f, T3), r(.08f, T3, .84f, T3), r(.08f, 2 * T3, .84f, T3)),
    "tilt2" to listOf(r(.06f, .08f, .56f, .5f), r(.38f, .42f, .56f, .5f)),
)

val LS: Map<String, (Int) -> Rects> = linkedMapOf(
    "pano" to { n -> listOf(r(0f, 0f, n.toFloat(), 1f)) },
    "bridge" to { n ->
        val o = mutableListOf<FloatArray>()
        for (k in 0 until n) o += r(k + .07f, .07f, .86f, .56f)
        for (i in 1 until n) o += r(i - .28f, .6f, .56f, .33f)
        o
    },
    "stagger" to { n ->
        val m = maxOf(2, Math.round(n * 1.4f)); val w = .62f
        (0 until m).map { j -> r(.06f + j * (n - .12f - w) / (m - 1), if (j % 2 == 1) .46f else .08f, w, .46f) }
    },
    "herogrid" to { n ->
        val o = mutableListOf(r(0f, 0f, 1.45f, 1f), r(1.45f, 0f, .55f, .5f), r(1.45f, .5f, .55f, .5f))
        for (k in 2 until n) o += listOf(r(k.toFloat(), 0f, .5f, .5f), r(k + .5f, 0f, .5f, .5f), r(k.toFloat(), .5f, .5f, .5f), r(k + .5f, .5f, .5f, .5f))
        o
    },
    "ribbon" to { n ->
        val o = mutableListOf(r(0f, .3f, n.toFloat(), .4f))
        for (k in 0 until n) o += listOf(r(k + .1f, .04f, .38f, .23f), r(k + .52f, .73f, .38f, .23f))
        o
    },
    "steps" to { n ->
        val m = n * 2
        (0 until m).map { j -> r(.05f + j * (n - .1f - .55f) / (m - 1), .05f + (if (j % 4 < 2) j % 4 else 4 - j % 4) * .2f, .55f, .5f) }
    },
)

val L1N = mapOf(
    "full" to "Full", "halves" to "Split", "stack" to "Stack", "hero3" to "Hero", "top3" to "Top + 3", "grid4" to "Grid 4",
    "mosaic5" to "Mosaic", "grid6" to "Grid 6", "grid9" to "Grid 9", "center" to "Framed", "strip3" to "Film", "tilt2" to "Overlap",
)
val LSN = mapOf(
    "pano" to "Panorama", "bridge" to "Bridge", "stagger" to "Stagger",
    "herogrid" to "Hero spill", "ribbon" to "Ribbon", "steps" to "Steps",
)

val TCATS = listOf("all" to "All", "news" to "News", "memes" to "Memes", "stories" to "Stories", "guides" to "Guides", "editorial" to "Editorial", "gallery" to "Gallery", "keepsake" to "Keepsake", "classic" to "Classic")

/** The same, with the person's own templates near the front. */
val CATS = listOf(TCATS[0], "yours" to "Yours") + TCATS.drop(1)

/** Shown first: a few of each kind. Same as FEATURED in app.js. */
val FEATURED = listOf("postbag", "headline", "captiontop", "weekend", "storytime", "places", "contact", "hottake", "coverstory", "timeline", "nocturne", "recipe")
