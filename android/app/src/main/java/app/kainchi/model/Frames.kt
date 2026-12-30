package app.kainchi.model

import kotlin.math.max
import kotlin.math.min

/**
 * Ready-made photo frames. Each is a set of photo properties; the ones with a `frame` kind also draw
 * something around or over the photo. Keep in sync with FRAMES in the web app.
 */
class FrameStyle(val key: String, val label: String, val group: String, val apply: El.() -> Unit)

val FRAMES = listOf(
    FrameStyle("plain", "Plain", "Fine") {},
    FrameStyle("hair", "Hairline", "Fine") { frame = "hair" },
    FrameStyle("mat", "Mat", "Fine") { frame = "mat"; shadow = true },
    FrameStyle("gilt", "Gilt", "Fine") { frame = "gilt"; shadow = true },
    FrameStyle("arch", "Arch", "Fine") { mask = "arch" },
    FrameStyle("line", "Border", "Fine") { bw = 10f },
    FrameStyle("double", "Double line", "Fine") { frame = "double" },
    FrameStyle("round", "Rounded", "Fine") { rad = 70f },
    FrameStyle("polaroid", "Instant", "Paper") { frame = "polaroid"; shadow = true },
    FrameStyle("print", "Deckle", "Paper") { frame = "print"; shadow = true },
    FrameStyle("taped", "Taped", "Paper") { frame = "taped"; shadow = true },
    FrameStyle("stamp", "Stamp", "Paper") { frame = "stamp"; shadow = true },
    FrameStyle("ripmat", "Torn paper", "Paper") { frame = "ripmat"; shadow = true },
    FrameStyle("torn", "Torn", "Paper") { edge = "torn"; ea = 30f; shadow = true },
    FrameStyle("tornlr", "Torn sides", "Paper") { edge = "torn"; ea = 34f; es = "lr" },
    FrameStyle("deckle", "Old print", "Paper") { edge = "deckle"; ea = 20f; shadow = true },
    FrameStyle("corners", "Album", "Paper") { frame = "corners"; shadow = true },
    FrameStyle("notebook", "Notebook", "Paper") { frame = "notebook"; shadow = true },
    FrameStyle("film", "Film strip", "Film") { frame = "film"; shadow = true },
    FrameStyle("contact", "Negative", "Film") { frame = "contact"; shadow = true },
    FrameStyle("mount", "Slide mount", "Film") { frame = "mount"; shadow = true },
    FrameStyle("finder", "Viewfinder", "Film") { frame = "finder" },
    FrameStyle("ink", "Ink", "Drawn") { frame = "ink" },
    FrameStyle("sketch", "Pen line", "Drawn") { frame = "sketch" },
    FrameStyle("check", "Checkers", "Drawn") { frame = "check"; shadow = true },
)
val FGROUPS = listOf("Fine", "Paper", "Film", "Drawn")

val FRAME_COLOR = mapOf(
    "hair" to "#fffcf5", "gilt" to "#d3b277", "print" to "#fdfaf3", "contact" to "#120f0f", "mount" to "#f1ece2",
    "polaroid" to "#fdfcf8", "ripmat" to "#fdfaf3", "taped" to "#ffffff", "stamp" to "#fdfaf3", "mat" to "#fbf8f3",
    "film" to "#120f0f", "corners" to "#efe4d2", "ink" to "#111111", "sketch" to "#111111", "double" to "#ffffff",
    "finder" to "#ffffff", "notebook" to "#fffdf6", "check" to "#ff5a4e",
)

val El.framed get() = frame != "none"

/** The unit frames are measured in. */
val El.frameM get() = min(w, h) * .06f * ft

/** Where the photo sits inside its frame: size, and offset from the middle. */
class FrameBox(val w: Float, val h: Float, val x: Float, val y: Float)

fun El.frameBox(): FrameBox {
    val m = frameM
    fun side(l: Float, t: Float, r: Float, b: Float) = FrameBox(max(8f, w - l - r), max(8f, h - t - b), (l - r) / 2, (t - b) / 2)
    fun all(k: Float) = side(m * k, m * k, m * k, m * k)
    return when (frame) {
        "polaroid" -> side(w * .055f, w * .055f, w * .055f, w * .25f)
        "gilt" -> all(.77f)
        "print" -> all(.92f)
        "contact" -> side(m * .67f, m * .67f, m * .67f, m * 2.5f)
        "mount" -> side(m * 2.2f, m * 2.8f, m * 2.2f, m * 2.8f)
        "ripmat", "check" -> all(1.5f)
        "mat" -> all(1.7f)
        "stamp" -> all(1.3f)
        "corners" -> all(1.2f)
        "taped", "ink", "sketch" -> all(.8f)
        "film" -> if (w >= h) side(m * .5f, m * 2.1f, m * .5f, m * 2.1f) else side(m * 2.1f, m * .5f, m * 2.1f, m * .5f)
        "notebook" -> side(m * 2.7f, m * .9f, m * .9f, m * .9f)
        else -> FrameBox(w, h, 0f, 0f)
    }
}

private fun El.resetFrame() {
    frame = "none"; mask = "rect"; edge = "none"; es = "tblr"; rad = 0f; bw = 0f; bc = "#ffffff"; fc = null; ft = 1f; shadow = false
}

fun El.dress(key: String) {
    val f = FRAMES.firstOrNull { it.key == key } ?: return
    resetFrame(); f.apply(this)
    if (seed <= 1) seed = (2 until 10000).random()
    if (frame == "polaroid" && h < w * 1.1f) { val cy = y + h / 2; h = w * 1.18f; y = cy - h / 2 }
}

/** The gallery entry this photo currently looks like, if any. */
fun El.frameKey(): String? = FRAMES.firstOrNull { f ->
    val q = El().apply { resetFrame(); f.apply(this) }
    q.frame == frame && (framed || (q.mask == mask && q.edge == edge && (q.edge == "none" || q.es == es) && (q.bw > 0) == (bw > 0) && (q.rad > 0) == (rad > 0)))
}?.key
