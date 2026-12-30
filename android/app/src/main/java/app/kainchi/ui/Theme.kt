package app.kainchi.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * The app is a neutral table for people's photos, so the photos bring the color.
 * Buttons are ink. Red means one thing only: a cut between two slides.
 */
val Cut = Color(0xFFE5432C)

private val LightTable = lightColorScheme(
    primary = Color(0xFF181918), onPrimary = Color(0xFFFAFAF9), primaryContainer = Color(0xFFE0E1DE), onPrimaryContainer = Color(0xFF181918),
    secondary = Color(0xFF5B5E59), onSecondary = Color(0xFFFAFAF9), secondaryContainer = Color(0xFFE4E5E2), onSecondaryContainer = Color(0xFF181918),
    tertiary = Color(0xFF5B5E59), onTertiary = Color(0xFFFAFAF9), tertiaryContainer = Color(0xFFE4E5E2), onTertiaryContainer = Color(0xFF181918),
    background = Color(0xFFF9F9F8), onBackground = Color(0xFF181918), surface = Color(0xFFF9F9F8), onSurface = Color(0xFF181918),
    surfaceVariant = Color(0xFFE4E5E2), onSurfaceVariant = Color(0xFF5B5E59), surfaceTint = Color(0xFFF9F9F8),
    outline = Color(0xFF878A84), outlineVariant = Color(0xFFDCDDD9),
    surfaceContainerLowest = Color(0xFFFEFEFD), surfaceContainerLow = Color(0xFFF9F9F8), surfaceContainer = Color(0xFFF1F1EF),
    surfaceContainerHigh = Color(0xFFECEDEA), surfaceContainerHighest = Color(0xFFE4E5E2),
    inverseSurface = Color(0xFF242624), inverseOnSurface = Color(0xFFF1F2EF), inversePrimary = Color(0xFFF1F2EF),
    error = Color(0xFFB3261E), onError = Color(0xFFFEFEFD),
)

private val DarkTable = darkColorScheme(
    primary = Color(0xFFF1F2EF), onPrimary = Color(0xFF181918), primaryContainer = Color(0xFF343734), onPrimaryContainer = Color(0xFFF1F2EF),
    secondary = Color(0xFFA9ACA6), onSecondary = Color(0xFF181918), secondaryContainer = Color(0xFF2C2F2C), onSecondaryContainer = Color(0xFFF1F2EF),
    tertiary = Color(0xFFA9ACA6), onTertiary = Color(0xFF181918), tertiaryContainer = Color(0xFF2C2F2C), onTertiaryContainer = Color(0xFFF1F2EF),
    background = Color(0xFF141514), onBackground = Color(0xFFF1F2EF), surface = Color(0xFF141514), onSurface = Color(0xFFF1F2EF),
    surfaceVariant = Color(0xFF2C2F2C), onSurfaceVariant = Color(0xFFA9ACA6), surfaceTint = Color(0xFF141514),
    outline = Color(0xFF7A7E78), outlineVariant = Color(0xFF2F322F),
    surfaceContainerLowest = Color(0xFF0F100F), surfaceContainerLow = Color(0xFF181918), surfaceContainer = Color(0xFF1D1E1D),
    surfaceContainerHigh = Color(0xFF242624), surfaceContainerHighest = Color(0xFF2C2F2C),
    inverseSurface = Color(0xFFF1F2EF), inverseOnSurface = Color(0xFF181918), inversePrimary = Color(0xFF181918),
    error = Color(0xFFF2978C), onError = Color(0xFF3A0905),
)

/** Anek Latin, by the Indian foundry Ek Type. */
@Composable
private fun anek(): FontFamily {
    val a = LocalContext.current.assets
    return remember(a) {
        FontFamily(
            Font("fonts/aneklatin_400.ttf", a, FontWeight.Normal),
            Font("fonts/aneklatin_500.ttf", a, FontWeight.Medium),
            Font("fonts/aneklatin_600.ttf", a, FontWeight.SemiBold),
        )
    }
}

/** A font from the text font list, for previews in the editor's pickers. */
fun canvasFont(family: String, bold: Boolean = false, italic: Boolean = false): FontFamily =
    FontFamily(app.kainchi.render.Fonts.face(family, bold, italic))

private fun typography(f: FontFamily): Typography {
    fun st(size: Float, line: Float, w: FontWeight = FontWeight.Normal, track: Float = 0f) =
        TextStyle(fontFamily = f, fontSize = size.sp, lineHeight = line.sp, fontWeight = w, letterSpacing = track.sp)
    val semi = FontWeight.SemiBold; val mid = FontWeight.Medium
    return Typography(
        displayLarge = st(38f, 42f, semi, -.6f), displayMedium = st(34f, 37f, semi, -.5f), displaySmall = st(31f, 34f, semi, -.4f),
        headlineLarge = st(28f, 32f, semi, -.3f), headlineMedium = st(25f, 29f, semi, -.25f), headlineSmall = st(22f, 27f, semi, -.2f),
        titleLarge = st(20f, 25f, semi, -.1f), titleMedium = st(17f, 22f, semi), titleSmall = st(15f, 20f, semi),
        bodyLarge = st(17f, 24f), bodyMedium = st(15f, 21f), bodySmall = st(13.5f, 18f),
        labelLarge = st(15f, 20f, mid), labelMedium = st(13f, 17f, mid), labelSmall = st(12f, 15f, mid),
    )
}

/** One radius per level: controls, cards, sheets. */
val ControlShape = RoundedCornerShape(12.dp)
val ThumbShape = RoundedCornerShape(8.dp)
val SheetShape = RoundedCornerShape(20.dp)

@Composable
fun KainchiTheme(dynamic: Boolean, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val table = if (dark) DarkTable else LightTable
    // wallpaper colors tint the buttons and selections; the table under the photos stays neutral
    val scheme = if (dynamic && Build.VERSION.SDK_INT >= 31) {
        val d = if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        table.copy(primary = d.primary, onPrimary = d.onPrimary, primaryContainer = d.primaryContainer, onPrimaryContainer = d.onPrimaryContainer,
            secondaryContainer = d.secondaryContainer, onSecondaryContainer = d.onSecondaryContainer)
    } else table
    val font = anek()
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.standard(),
        shapes = Shapes(extraSmall = ThumbShape, small = ThumbShape, medium = ControlShape, large = SheetShape, extraLarge = SheetShape),
        typography = remember(font) { typography(font) },
        content = content,
    )
}
