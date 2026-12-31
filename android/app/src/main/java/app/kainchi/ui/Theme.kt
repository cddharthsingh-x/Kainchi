package app.kainchi.ui

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.kainchi.render.Fonts

/* The chosen colors, for the few places that draw outside the Material scheme. */
val Ink get() = Look.paper.ink
val OnInk get() = Look.paper.on
val Night get() = Look.paper.night
/** Shadows: ink on light paper, black on dark. */
val Shade get() = if (Look.paper.light) Look.paper.ink else Color.Black
val Lift get() = Shade.copy(alpha = if (Look.paper.light) .24f else .45f)
val Scrim get() = if (Look.paper.light) Look.paper.night.copy(alpha = .46f) else Color(0x99000000)
/** Stays pale in every choice, for things that sit on photos or on the night behind a preview. */
val Pale = Color(0xFFFFF3F1)

private fun scheme(p: Paper): ColorScheme = (if (p.light) lightColorScheme() else darkColorScheme()).copy(
    primary = p.acc, onPrimary = p.on, primaryContainer = p.bg3, onPrimaryContainer = p.ink,
    secondary = p.mute, onSecondary = p.on, secondaryContainer = p.bg3, onSecondaryContainer = p.ink,
    tertiary = p.mute, onTertiary = p.on, tertiaryContainer = p.bg3, onTertiaryContainer = p.ink,
    background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink,
    surfaceVariant = p.bg2, onSurfaceVariant = p.mute, surfaceTint = p.bg,
    outline = lerp(p.mute, p.bg, .36f), outlineVariant = lerp(p.bg3, p.mute, .07f),
    surfaceContainerLowest = p.bg, surfaceContainerLow = p.bg, surfaceContainer = p.bg2, surfaceContainerHigh = p.bg2, surfaceContainerHighest = p.bg3,
    inverseSurface = p.ink, inverseOnSurface = p.on, inversePrimary = p.on, error = p.acc, onError = p.on, scrim = Scrim,
)

/** A font from the text font list, for previews in the editor's pickers. */
fun canvasFont(family: String, bold: Boolean = false, italic: Boolean = false): FontFamily =
    FontFamily(Fonts.face(family, bold, italic))

/** The app's text styles in the lettering [l]. */
@Composable
fun lettering(l: Letters): Typography {
    val a = LocalContext.current.assets
    return remember(a, l) {
        val thin = FontWeight(l.weight)
        val display = FontFamily(Font("fonts/${l.display}_${l.weight}.ttf", a, thin))
        val ui = FontFamily(listOf(400, 500, 600).map { Font(Fonts.file(l.ui, it, false), a, FontWeight(it)) })
        val tight = PlatformTextStyle(includeFontPadding = false)
        fun d(size: Float) = (size * l.size).let { TextStyle(fontFamily = display, fontSize = it.sp, lineHeight = (it * 1.12f).sp, fontWeight = thin, letterSpacing = l.tight.em, platformStyle = tight) }
        fun u(size: Float, line: Float, w: FontWeight = FontWeight.Normal) = TextStyle(fontFamily = ui, fontSize = size.sp, lineHeight = line.sp, fontWeight = w, letterSpacing = 0.sp, platformStyle = tight)
        val semi = FontWeight.SemiBold; val mid = FontWeight.Medium
        Typography(
            displayLarge = d(50f), displayMedium = d(44f), displaySmall = d(36f),
            headlineLarge = d(32f), headlineMedium = d(28f), headlineSmall = d(25f), titleLarge = d(24f),
            titleMedium = u(16.5f, 22f, semi), titleSmall = u(15f, 20f, semi),
            bodyLarge = u(16f, 23f), bodyMedium = u(15f, 21f), bodySmall = u(13.5f, 18f),
            labelLarge = u(15f, 20f, mid), labelMedium = u(13f, 17f, mid), labelSmall = u(12f, 15f, semi),
        )
    }
}

val Pill = RoundedCornerShape(50)
val ControlShape = RoundedCornerShape(16.dp)
val ThumbShape = RoundedCornerShape(14.dp)
val SheetShape = RoundedCornerShape(32.dp)

@Composable
fun KainchiTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current; val p = Look.paper; val base = remember(p) { scheme(p) }
    // wallpaper colors tint the buttons and selections; the paper stays as it is
    val scheme = if (Look.wallpaper && Build.VERSION.SDK_INT >= 31) (if (p.light) dynamicLightColorScheme(ctx) else dynamicDarkColorScheme(ctx)).let { base.copy(primary = it.primary, onPrimary = it.onPrimary) } else base
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        shapes = Shapes(extraSmall = ThumbShape, small = ThumbShape, medium = ControlShape, large = SheetShape, extraLarge = SheetShape),
        typography = lettering(Look.letters),
        content = { CompositionLocalProvider(LocalContentColor provides scheme.onSurface, LocalQuiet provides scheme.surfaceContainerHighest, content = content) },
    )
}
