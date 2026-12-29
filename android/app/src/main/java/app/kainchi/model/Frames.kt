package app.kainchi.model

import kotlin.math.max
import kotlin.math.min

/**
 * Ready-made photo frames. Each is a set of photo properties; the ones with a `frame` kind also draw
 * something around or over the photo. Keep in sync with FRAMES in the web app.
 */
class FrameStyle(val key: String, val label: String, val apply: El.() -> Unit)

val FRAMES = listOf(
    FrameStyle("plain", "Plain") {},
    FrameStyle("line", "Thin line") { bw = 10f },
    FrameStyle("polaroid", "Instant") { frame = "polaroid"; shadow = true },
    FrameStyle("torn", "Torn") { edge = "torn"; ea = 30f; shadow = true },
    FrameStyle("ripmat", "Torn paper") { frame = "ripmat"; shadow = true },
    FrameStyle("tornlr", "Torn sides") { edge = "torn"; ea = 34f; es = "lr" },
    FrameStyle("deckle", "Old print") { edge = "deckle"; ea = 20f; shadow = true },
    FrameStyle("taped", "Taped") { frame = "taped"; shadow = true },
    FrameStyle("stamp", "Stamp") { frame = "stamp"; shadow = true },
    FrameStyle("mat", "Gallery") { frame = "mat"; shadow = true },
    FrameStyle("film", "Film") { frame = "film"; shadow = true },
    FrameStyle("corners", "Album") { frame = "corners"; shadow = true },
    FrameStyle("ink", "Ink") { frame = "ink" },
    FrameStyle("sketch", "Pen line") { frame = "sketch" },
    FrameStyle("double", "Double line") { frame = "double" },
    FrameStyle("finder", "Viewfinder") { frame = "finder" },
    FrameStyle("notebook", "Notebook") { frame = "notebook"; shadow = true },
    FrameStyle("check", "Checkers") { frame = "check"; shadow = true },
    FrameStyle("round", "Rounded") { rad = 70f },
    FrameStyle("arch", "Arch") { mask = "arch"; bw = 14f },
)

val FRAME_COLOR = mapOf(
    "polaroid" to "#ffffff", "ripmat" to "#ffffff", "taped" to "#ffffff", "stamp" to "#ffffff", "mat" to "#f4ecdf",
    "film" to "#161616", "corners" to "#efe4d2", "ink" to "#111111", "sketch" to "#111111", "double" to "#ffffff",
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
