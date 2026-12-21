package app.kainchi.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Coral = Color(0xFFFF5A4E)
val Sun = Color(0xFFFFD23F)
val Ink = Color(0xFF1A0F0E)

private val LightBrand = lightColorScheme(
    primary = Color(0xFFB02F25), onPrimary = Color.White, primaryContainer = Color(0xFFFFDAD5), onPrimaryContainer = Color(0xFF410001),
    secondary = Color(0xFF775651), onSecondary = Color.White, secondaryContainer = Color(0xFFFFDAD5), onSecondaryContainer = Color(0xFF2C1512),
    tertiary = Color(0xFF725C00), onTertiary = Color.White, tertiaryContainer = Color(0xFFFFE07F), onTertiaryContainer = Color(0xFF231B00),
    background = Color(0xFFFFF8F6), onBackground = Color(0xFF231918), surface = Color(0xFFFFF8F6), onSurface = Color(0xFF231918),
    surfaceVariant = Color(0xFFF5DDDA), onSurfaceVariant = Color(0xFF534341), outline = Color(0xFF857370), outlineVariant = Color(0xFFD8C2BE),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFF0EE), surfaceContainer = Color(0xFFFCEAE7),
    surfaceContainerHigh = Color(0xFFF6E4E1), surfaceContainerHighest = Color(0xFFF1DEDB), inverseSurface = Color(0xFF392E2C),
)

private val DarkBrand = darkColorScheme(
    primary = Color(0xFFFFB4A9), onPrimary = Color(0xFF690002), primaryContainer = Color(0xFF8E1A12), onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = Color(0xFFE7BDB6), onSecondary = Color(0xFF442925), secondaryContainer = Color(0xFF5D3F3B), onSecondaryContainer = Color(0xFFFFDAD5),
    tertiary = Color(0xFFE9C349), onTertiary = Color(0xFF3C2F00), tertiaryContainer = Color(0xFF574500), onTertiaryContainer = Color(0xFFFFE07F),
    background = Color(0xFF1A1110), onBackground = Color(0xFFF1DEDB), surface = Color(0xFF1A1110), onSurface = Color(0xFFF1DEDB),
    surfaceVariant = Color(0xFF534341), onSurfaceVariant = Color(0xFFD8C2BE), outline = Color(0xFFA08C89), outlineVariant = Color(0xFF534341),
    surfaceContainerLowest = Color(0xFF140C0B), surfaceContainerLow = Color(0xFF231918), surfaceContainer = Color(0xFF271D1C),
    surfaceContainerHigh = Color(0xFF322826), surfaceContainerHighest = Color(0xFF3D3230), inverseSurface = Color(0xFFF1DEDB),
)

@Composable
fun jakarta(): FontFamily {
    val a = LocalContext.current.assets
    return FontFamily(
        Font("fonts/plusjakartasans_400.ttf", a, FontWeight.Normal),
        Font("fonts/plusjakartasans_500.ttf", a, FontWeight.Medium),
        Font("fonts/plusjakartasans_600.ttf", a, FontWeight.SemiBold),
        Font("fonts/plusjakartasans_700.ttf", a, FontWeight.Bold),
        Font("fonts/plusjakartasans_800.ttf", a, FontWeight.ExtraBold),
    )
}

@Composable
fun brandDisplay(): FontFamily {
    val a = LocalContext.current.assets
    return FontFamily(Font("fonts/unbounded_700.ttf", a, FontWeight.Bold), Font("fonts/unbounded_800.ttf", a, FontWeight.ExtraBold))
}

/** A font from the text font list, for previews in the editor's pickers. */
fun canvasFont(family: String, bold: Boolean = false, italic: Boolean = false): FontFamily =
    FontFamily(app.kainchi.render.Fonts.face(family, bold, italic))

private fun typography(f: FontFamily, d: FontFamily): Typography {
    val t = Typography()
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = d, fontWeight = FontWeight.ExtraBold),
        displayMedium = t.displayMedium.copy(fontFamily = d, fontWeight = FontWeight.ExtraBold),
        displaySmall = t.displaySmall.copy(fontFamily = d, fontWeight = FontWeight.Bold),
        headlineLarge = t.headlineLarge.copy(fontFamily = f, fontWeight = FontWeight.ExtraBold),
        headlineMedium = t.headlineMedium.copy(fontFamily = f, fontWeight = FontWeight.ExtraBold),
        headlineSmall = t.headlineSmall.copy(fontFamily = f, fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontFamily = f, fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontFamily = f, fontWeight = FontWeight.Bold),
        titleSmall = t.titleSmall.copy(fontFamily = f, fontWeight = FontWeight.Bold),
        bodyLarge = t.bodyLarge.copy(fontFamily = f),
        bodyMedium = t.bodyMedium.copy(fontFamily = f),
        bodySmall = t.bodySmall.copy(fontFamily = f),
        labelLarge = t.labelLarge.copy(fontFamily = f, fontWeight = FontWeight.Bold),
        labelMedium = t.labelMedium.copy(fontFamily = f, fontWeight = FontWeight.SemiBold),
        labelSmall = t.labelSmall.copy(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
    )
}

@Composable
fun KainchiTheme(dynamic: Boolean, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        dynamic && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> DarkBrand
        else -> LightBrand
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        typography = typography(jakarta(), brandDisplay()),
        content = content,
    )
}

