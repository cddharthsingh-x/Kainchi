package app.kainchi.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The app's own line icons, one weight throughout. Same shapes as ICONS in the web app. */
object Ic {
    private fun ic(d: String) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()

    val photo by lazy { ic("M4 5h16v14H4zM4 16l5 -5l4 4l2 -2l5 4M15.5 9.5h0.01") }
    val frame by lazy { ic("M3 3h18v18H3zM7.5 7.5h9v9h-9z") }
    val layout by lazy { ic("M4 4h9v16H4zM13 4h7v7h-7zM13 11h7v9h-7z") }
    val text by lazy { ic("M5 7V5h14v2M12 5v14M9 19h6") }
    val sticker by lazy { ic("M12 3l2.6 5.9l6.4 0.6l-4.8 4.3l1.4 6.3L12 16.8l-5.6 3.3l1.4 -6.3L3 9.5l6.4 -0.6z") }
    val trans by lazy { ic("M4 4h6l-1.5 3l2 3l-2 3l2 3l-1.5 4H4zM20 4h-5.5l1.5 3l-2 3l2 3l-2 3l1.5 4H20z") }
    val bg by lazy { ic("M12 3a9 9 0 1 0 0 18c1.5 0 1.8 -1 1.3 -2c-0.7 -1.5 0.2 -3 1.7 -3h2.5A3.5 3.5 0 0 0 21 12.5C21 7 17 3 12 3zM7.5 12h0.01M9.5 7.8h0.01M14.5 7.8h0.01") }
    val home by lazy { ic("M4 11l8 -7l8 7v8a1 1 0 0 1 -1 1h-4v-6h-6v6H5a1 1 0 0 1 -1 -1z") }
    val tpl by lazy { ic("M4 5h7v14H4zM13 5h7v6h-7zM13 13h7v6h-7z") }
    val proj by lazy { ic("M3 7h18v10H3zM9 7v10M15 7v10") }
    val plus by lazy { ic("M12 5v14M5 12h14") }
    val menu by lazy { ic("M4 9h16M9 15h11") }
    val x by lazy { ic("M6 6l12 12M18 6L6 18") }
    val check by lazy { ic("M5 12.5l4.5 4.5L19 7.5") }
    val up by lazy { ic("M12 19V5M5 12l7 -7l7 7") }
    val down by lazy { ic("M12 5v14M5 12l7 7l7 -7") }
    val copy by lazy { ic("M10 8h8a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2zM16 8V5a1 1 0 0 0 -1 -1H5a1 1 0 0 0 -1 1v10a1 1 0 0 0 1 1h3") }
    val lock by lazy { ic("M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2zM8 11V7a4 4 0 0 1 8 0v4") }
    val trash by lazy { ic("M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1 -13M9 7V4h6v3") }
    val flip by lazy { ic("M12 3v18M8 7L3 12l5 5M16 7l5 5l-5 5") }
    val crop by lazy { ic("M6 2v14a2 2 0 0 0 2 2h14M18 22V8a2 2 0 0 0 -2 -2H2") }
    val person by lazy { ic("M8 8a4 4 0 1 0 8 0a4 4 0 1 0 -8 0zM4 21c0 -4.5 3.5 -7 8 -7s8 2.5 8 7") }
    val pencil by lazy { ic("M4 20l1 -4L16.5 4.5a1.8 1.8 0 0 1 2.6 0l0.4 0.4a1.8 1.8 0 0 1 0 2.6L8 19z") }
    val tplplus by lazy { ic("M4 5h7v14H4zM13 5h7v6h-7zM16.5 14v6M13.5 17h6") }
    val back by lazy { ic("M20 12H4M11 5l-7 7l7 7") }
    val undo by lazy { ic("M9 14L4 9l5 -5M4 9h11a5 5 0 0 1 0 10h-3") }
    val redo by lazy { ic("M15 14l5 -5l-5 -5M20 9H9a5 5 0 0 0 0 10h3") }
    val eye by lazy { ic("M2 12s4 -7 10 -7s10 7 10 7s-4 7 -10 7S2 12 2 12zM9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z") }
    val fit by lazy { ic("M4 8V5h3M20 8V5h-3M4 16v3h3M20 16v3h-3M8 9.5h8v5h-8z") }
    val arrange by lazy { ic("M3.5 11h7v9h-7zM13.5 11h7v9h-7zM7 7.5c1.5 -4 8.5 -4 10 0M17.5 3.8L17 7.6l-3.7 -0.9") }
    val go by lazy { ic("M5 12h14M13 6l6 6l-6 6") }
    val minus by lazy { ic("M5 12h14") }
    val tearh by lazy { ic("M3 12l3 -2l3 3l3 -2l3 2l3 -3l3 2") }
    val tearv by lazy { ic("M12 3l-2 3l3 3l-2 3l2 3l-3 3l2 3") }
    val teard by lazy { ic("M19 4l-3 1l-1 4l-4 1l-1 4l-4 1l-1 4") }
}
