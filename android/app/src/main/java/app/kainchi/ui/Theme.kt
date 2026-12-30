package app.kainchi.ui

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/* Anar: pearl paper and pomegranate ink. One light look, day and night, so photos always sit on the same paper.
   Same colors as the web app's style.css. */
val Pearl = Color(0xFFFCF4F3)
val Blush = Color(0xFFF5E6E5)
val Rose = Color(0xFFECD6D5)
val Ink = Color(0xFF3B0A18)
val Mute = Color(0xFF83505C)
val Anar = Color(0xFF8E1230)
val OnAnar = Color(0xFFFFF3F1)
val Night = Color(0xFF1D060D)
val Lift = Color(0x3D3B0A18)
val Scrim = Color(0x75280610)

private val AnarScheme = lightColorScheme(
    primary = Anar, onPrimary = OnAnar, primaryContainer = Rose, onPrimaryContainer = Ink,
    secondary = Mute, onSecondary = OnAnar, secondaryContainer = Rose, onSecondaryContainer = Ink,
    tertiary = Mute, onTertiary = OnAnar, tertiaryContainer = Rose, onTertiaryContainer = Ink,
    background = Pearl, onBackground = Ink, surface = Pearl, onSurface = Ink,
    surfaceVariant = Blush, onSurfaceVariant = Mute, surfaceTint = Pearl,
    outline = Color(0xFFB08A92), outlineVariant = Color(0xFFE3CFD0),
    surfaceContainerLowest = Pearl, surfaceContainerLow = Pearl, surfaceContainer = Blush, surfaceContainerHigh = Blush, surfaceContainerHighest = Rose,
    inverseSurface = Ink, inverseOnSurface = OnAnar, inversePrimary = OnAnar, error = Anar, onError = OnAnar, scrim = Scrim,
)

/** A font from the text font list, for previews in the editor's pickers. */
fun canvasFont(family: String, bold: Boolean = false, italic: Boolean = false): FontFamily =
    FontFamily(app.kainchi.render.Fonts.face(family, bold, italic))

/** Bodoni Moda for names and headings, Figtree for everything people press or read. */
@Composable
private fun typography(): Typography {
    val a = LocalContext.current.assets
    return remember(a) {
        val bodoni = FontFamily(Font("fonts/bodonimoda_400.ttf", a, FontWeight.Normal), Font("fonts/bodonimoda_400i.ttf", a, FontWeight.Normal, FontStyle.Italic))
        val figtree = FontFamily(
            Font("fonts/figtree_400.ttf", a, FontWeight.Normal), Font("fonts/figtree_500.ttf", a, FontWeight.Medium),
            Font("fonts/figtree_600.ttf", a, FontWeight.SemiBold), Font("fonts/figtree_700.ttf", a, FontWeight.Bold),
        )
        val tight = PlatformTextStyle(includeFontPadding = false)
        fun d(size: Float) = TextStyle(fontFamily = bodoni, fontSize = size.sp, lineHeight = (size * 1.12f).sp, letterSpacing = (-.02f).em, platformStyle = tight)
        fun u(size: Float, line: Float, w: FontWeight = FontWeight.Normal) = TextStyle(fontFamily = figtree, fontSize = size.sp, lineHeight = line.sp, fontWeight = w, letterSpacing = 0.sp, platformStyle = tight)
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
fun KainchiTheme(dynamic: Boolean, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    // wallpaper colors tint the buttons and selections; the paper stays as it is
    val scheme = if (dynamic && Build.VERSION.SDK_INT >= 31) dynamicLightColorScheme(ctx).let { AnarScheme.copy(primary = it.primary, onPrimary = it.onPrimary) } else AnarScheme
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        shapes = Shapes(extraSmall = ThumbShape, small = ThumbShape, medium = ControlShape, large = SheetShape, extraLarge = SheetShape),
        typography = typography(),
        content = { CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = content) },
    )
}
