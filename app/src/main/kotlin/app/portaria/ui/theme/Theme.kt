package app.portaria.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.portaria.R

// Barix: Saira (interface), Saira Condensed (vereditos e títulos) e
// Spline Sans Mono (códigos PTR1, horários, contadores). 100% offline.
val Saira = FontFamily(
    Font(R.font.saira_regular, FontWeight.Normal),
    Font(R.font.saira_semibold, FontWeight.SemiBold),
    Font(R.font.saira_bold, FontWeight.Bold),
)
val SairaCondensed = FontFamily(
    Font(R.font.saira_condensed_bold, FontWeight.Bold),
)
val SplineSansMono = FontFamily(
    Font(R.font.spline_sans_mono_regular, FontWeight.Normal),
    Font(R.font.spline_sans_mono_semibold, FontWeight.SemiBold),
)

/**
 * Industrial graphite with a single action color (sky signal at night, deep
 * cerulean by day). Green, amber and red are reserved for verdicts and always
 * come with a word and an icon.
 */
data class PortariaColors(
    val bg: Color,
    val surface: Color,
    val recess: Color,
    val line: Color,
    val ink: Color,
    val ink2: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val valid: Color,
    val validOnFilled: Color,
    val warning: Color,
    val invalid: Color,
    val invalidText: Color,
    val isDark: Boolean,
)

val DarkPortariaColors = PortariaColors(
    bg = Color(0xFF0B0E13),
    surface = Color(0xFF141922),
    recess = Color(0xFF1C2330),
    line = Color(0xFF283244),
    ink = Color(0xFFF3F6FA),
    ink2 = Color(0xFF9AA6B8),
    accent = Color(0xFF0EA5E9),
    accentDeep = Color(0xFF38BDF8),
    accentSoft = Color(0xFF0E293B),
    onAccent = Color(0xFF0B0E13),
    valid = Color(0xFF22C55E),
    validOnFilled = Color(0xFF0B0E13),
    warning = Color(0xFFF59E0B),
    invalid = Color(0xFFEF4444),
    invalidText = Color(0xFFEF4444),
    isDark = true,
)

val LightPortariaColors = PortariaColors(
    bg = Color(0xFFF6F8FA),
    surface = Color(0xFFFFFFFF),
    recess = Color(0xFFECF0F5),
    line = Color(0xFFD3DCE6),
    ink = Color(0xFF0F172A),
    ink2 = Color(0xFF475569),
    accent = Color(0xFF0369A1),
    accentDeep = Color(0xFF075985),
    accentSoft = Color(0xFFE0F2FE),
    onAccent = Color(0xFFFFFFFF),
    valid = Color(0xFF15803D),
    validOnFilled = Color(0xFFFFFFFF),
    warning = Color(0xFFB45309),
    invalid = Color(0xFFB91C1C),
    invalidText = Color(0xFFB91C1C),
    isDark = false,
)

val LocalPortariaColors = staticCompositionLocalOf { DarkPortariaColors }

object PortariaTheme {
    val colors: PortariaColors
        @Composable get() = LocalPortariaColors.current
}

private fun darkScheme(c: PortariaColors) = darkColorScheme(
    primary = c.accent,
    onPrimary = c.onAccent,
    background = c.bg,
    onBackground = c.ink,
    surface = c.surface,
    onSurface = c.ink,
    secondary = c.accent,
    onSecondary = c.onAccent,
    error = c.invalid,
    onError = c.bg,
    outline = c.line,
)

private fun lightScheme(c: PortariaColors) = lightColorScheme(
    primary = c.accent,
    onPrimary = c.onAccent,
    background = c.bg,
    onBackground = c.ink,
    surface = c.surface,
    onSurface = c.ink,
    secondary = c.accent,
    onSecondary = c.onAccent,
    error = c.invalid,
    onError = c.surface,
    outline = c.line,
)

// Régua de raios: 3dp em selos, 4dp em botões, campos, cards e painéis.
val PortariaShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp),
)

private const val TABULAR = "tnum"

val PortariaTypography = Typography(
    displayLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 72.sp, lineHeight = 74.sp),
    displayMedium = TextStyle(fontFamily = SplineSansMono, fontWeight = FontWeight.SemiBold, fontSize = 44.sp, lineHeight = 50.sp, fontFeatureSettings = TABULAR),
    headlineLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 46.sp),
    headlineMedium = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Saira, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = Saira, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = Saira, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = Saira, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontFamily = SplineSansMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = TABULAR),
    labelSmall = TextStyle(fontFamily = SplineSansMono, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, fontFeatureSettings = TABULAR),
)

@Composable
fun PortariaThemeContent(
    darkTheme: Boolean = true,
    largeFont: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkPortariaColors else LightPortariaColors
    val density = LocalDensity.current
    val scaled = if (largeFont) {
        Density(density = density.density, fontScale = density.fontScale * 1.3f)
    } else {
        density
    }
    CompositionLocalProvider(
        LocalPortariaColors provides colors,
        LocalDensity provides scaled,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkScheme(colors) else lightScheme(colors),
            typography = PortariaTypography,
            shapes = PortariaShapes,
            content = content,
        )
    }
}
