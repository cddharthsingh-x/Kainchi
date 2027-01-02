package app.kainchi.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

val json = Json { ignoreUnknownKeys = true; encodeDefaults = false; coerceInputValues = true }

fun uid(): String {
    val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
    return (1..8).map { chars[Random.nextInt(chars.length)] }.joinToString("")
}

/** A size preset. Every slide is [w] x [h] pixels. */
data class Format(val w: Int, val h: Int, val label: String, val sub: String, val n: Int)

val FORMATS = linkedMapOf(
    "square" to Format(1080, 1080, "Square", "1:1 carousel", 3),
    "portrait" to Format(1080, 1350, "Portrait", "4:5 carousel", 3),
    "story" to Format(1080, 1920, "Story", "9:16 stories", 3),
    "post" to Format(1080, 1350, "Single post", "one 4:5 image", 1),
    "wide" to Format(1080, 566, "Landscape", "1.91:1 carousel", 3),
)

@Serializable
data class Bg(
    var type: String = "solid",          // solid | linear | aurora
    var c: MutableList<String> = mutableListOf("#f6f1ea", "#ffd6e0", "#c1f0e8", "#d4c1ff"),
    var angle: Float = 30f,
    var seed: Int = 7,
    var pat: String = "none",            // none | grain | dots | grid | lines | stripes
    var pc: String = "#000000",
    var po: Float = .12f,
    var img: String? = null,
    var stops: Int? = null,
)

/**
 * One thing on the canvas. Like the web app, a single class holds the fields of every kind:
 * t = img (photo or empty frame), text, sticker (emoji) or shape (doodle).
 */
@Serializable
data class El(
    var id: String = "",
    var t: String = "img",
    var x: Float = 0f, var y: Float = 0f, var w: Float = 100f, var h: Float = 100f,
    var r: Float = 0f,
    var op: Float = 1f,
    var lock: Boolean = false,
    var flip: Boolean = false,
    var shadow: Boolean = false,
    /** Stretches across the whole strip when slides are added or removed. */
    var sp: Int = 0,
    var spm: Float = 0f,
    // photo
    var src: String? = null,
    var mask: String = "rect",
    var rad: Float = 0f,
    var bw: Float = 0f,
    var bc: String = "#ffffff",
    var cz: Float = 1f, var cx: Float = 0f, var cy: Float = 0f,
    var fp: String = "none",
    var fx: MutableMap<String, Float> = mutableMapOf(),
    var frame: String = "none",
    var fc: String? = null,
    // text
    var text: String = "",
    var font: String = "Inter",
    var fs: Float = 80f,
    var color: String = "#111111",
    var al: String = "center",
    var bold: Boolean = true,
    var it: Boolean = false,
    var lh: Float = 1.15f,
    var ls: Float = 0f,
    var up: Boolean = false,
    var bg: String? = null,
    var bgm: String = "none",
    var sw: Float = 0f,
    var sc: String = "#000000",
    var sh: String = "none",
    var hollow: Boolean = false,
    /** In a template of your own: this picture comes along, like a logo. Others become empty frames. */
    var keep: Boolean? = null,
    // sticker
    var emoji: String = "",
    // shape
    var shape: String = "rect",
    var fill: String? = "#ffd23f",
    var fill2: String? = null,
    var seed: Int = 1,
    // photo edges: none, torn, deckle, zigzag, wave, scallop; depth; which sides (t, r, b, l)
    var edge: String = "none",
    var ea: Float = 24f,
    var es: String = "tblr",
    // transition strip (t = "trans"): style in [shape], jag depth
    var amp: Float = 30f,
    /** A single strip placed by hand. It isn't tied to a slide edge. */
    var free: Boolean = false,
    /** Frame width, as a multiple of the usual one. */
    var ft: Float = 1f,
    /** Set when [src] is a person cut out of a photo. */
    var cut: Cut? = null,
    /** For t = part: what a slide kept of something that was cut when slides were moved apart. */
    var part: Part? = null,
    /** The sample photo an empty frame shows until it gets a real one. */
    var demo: String? = null,
    /** The photo that was last taken out of this frame. Filling puts it back here. */
    var was: String? = null,
    /** A photo put straight on the canvas. It has no frame to leave behind when it is deleted. */
    var loose: Boolean = false,
) {
    /** A photo in a frame: deleting takes out the photo first and leaves the frame. */
    val inFrame get() = t == "img" && src != null && !loose && cut?.pop != true

    /** Place in the pile while a template is being built; -1 otherwise. */
    @kotlinx.serialization.Transient var z: Int = -1
}

/** What a cutout remembers about its photo, so the background can come back. [lx], [ly] is the person's place from the middle of the frame; [cw] their width then. */
@Serializable
data class Cut(
    var src: String = "",
    var lx: Float = 0f, var ly: Float = 0f, var cw: Float = 1f,
    /** The photo is still on the canvas underneath; this is an extra layer. */
    var pop: Boolean = false,
    var w: Float = 0f, var h: Float = 0f,
    var cz: Float = 1f, var cx: Float = 0f, var cy: Float = 0f,
    var mask: String = "rect", var rad: Float = 0f, var frame: String = "none", var edge: String = "none",
    var bw: Float = 0f, var bc: String = "#ffffff", var shadow: Boolean = false, var flip: Boolean = false,
)

/** The whole of something that was cut, placed from the top left corner of its part, which was [w] by [h] then. Parts of one thing share [g]. [l] and [r] tell where it was cut. */
@Serializable
data class Part(var g: String = "", var w: Float = 1f, var h: Float = 1f, var l: Boolean = false, var r: Boolean = false, var el: El = El())

/** The picture in this element, also when only a part of it shows. */
val El.pic: El? get() = part?.el?.pic ?: takeIf { t == "img" && src != null }
/** The photo behind this element, also when it is a cutout or a part. */
val El.photo: String? get() = part?.el?.photo ?: cut?.src ?: src
/** Every stored picture this element needs. */
val El.assets: List<String> get() = part?.el?.assets ?: listOfNotNull(src, cut?.src)

@Serializable
data class Project(
    var id: String = uid(),
    var name: String = "Untitled",
    var format: String = "portrait",
    var n: Int = 3,
    var created: Long = System.currentTimeMillis(),
    var updated: Long = System.currentTimeMillis(),
    var bg: Bg = Bg(),
    var els: MutableList<El> = mutableListOf(),
    /** asset id -> file name inside the project's asset folder */
    var assets: MutableMap<String, String> = mutableMapOf(),
    var tpl: String? = null,
    /** Photos brought into the project, in the order they were added, whether placed yet or not. */
    var tray: MutableList<String> = mutableListOf(),
    /** A template the person made, not a post. */
    var own: Boolean = false,
) {
    val usedAssets get() = (els.flatMap { it.assets } + listOfNotNull(bg.img)).toSet()
    val fmt get() = FORMATS[format] ?: FORMATS.getValue("portrait")
    val W get() = fmt.w.toFloat()
    val H get() = fmt.h.toFloat()
    val TW get() = W * n
}

/** The part of a project that undo and redo track. */
@Serializable
data class Snap(val format: String, val n: Int, val bg: Bg, val els: List<El>, val tpl: String? = null)

fun newProject(format: String): Project {
    val f = FORMATS.getValue(format)
    return Project(name = "Untitled", format = format, n = f.n)
}

fun El.copyDeep(): El = json.decodeFromString(El.serializer(), json.encodeToString(El.serializer(), this))
