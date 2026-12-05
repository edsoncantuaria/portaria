package app.portaria.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.portaria.R

val BarlowCondensed = FontFamily(Font(R.font.barlow_condensed_bold, FontWeight.Bold))
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
)

data class PortariaColors(
    val asphalt: Color,
    val slate: Color,
    val hairline: Color,
    val bone: Color,
    val secondary: Color,
    val valid: Color,
    val validOnFilled: Color,
    val warning: Color,
    val invalid: Color,
    val invalidText: Color,
    val isDark: Boolean,
)

val DarkPortariaColors = PortariaColors(
    asphalt = Color(0xFF0D0E11),
    slate = Color(0xFF17191E),
    hairline = Color(0xFF2A2D35),
    bone = Color(0xFFF4F1EA),
    secondary = Color(0xFF9CA3AF),
    valid = Color(0xFF22C55E),
    validOnFilled = Color(0xFF0D0E11),
    warning = Color(0xFFF59E0B),
    invalid = Color(0xFFEF4444),
    invalidText = Color(0xFFFF6B63),
    isDark = true,
)

val LightPortariaColors = PortariaColors(
    asphalt = Color(0xFFF4F1EA),
    slate = Color(0xFFFFFFFF),
    hairline = Color(0xFFCFC9BC),
    bone = Color(0xFF0D0E11),
    secondary = Color(0xFF5A5F6A),
    valid = Color(0xFF147A3A),
    validOnFilled = Color(0xFFF4F1EA),
    warning = Color(0xFF8A5A00),
    invalid = Color(0xFFB42318),
    invalidText = Color(0xFFB42318),
    isDark = false,
)

val LocalPortariaColors = staticCompositionLocalOf { DarkPortariaColors }

object PortariaTheme {
    val colors: PortariaColors
        @Composable get() = LocalPortariaColors.current
}

private fun darkScheme(c: PortariaColors) = darkColorScheme(
    primary = c.valid,
    onPrimary = c.validOnFilled,
    background = c.asphalt,
    onBackground = c.bone,
    surface = c.slate,
    onSurface = c.bone,
    secondary = c.warning,
    onSecondary = c.asphalt,
    error = c.invalid,
    onError = c.bone,
    outline = c.hairline,
)

private fun lightScheme(c: PortariaColors) = lightColorScheme(
    primary = c.valid,
    onPrimary = c.validOnFilled,
    background = c.asphalt,
    onBackground = c.bone,
    surface = c.slate,
    onSurface = c.bone,
    secondary = c.warning,
    onSecondary = c.asphalt,
    error = c.invalid,
    onError = c.asphalt,
    outline = c.hairline,
)

val PortariaShapes = Shapes(
    extraSmall = CutCornerShape(0),
    small = CutCornerShape(0),
    medium = CutCornerShape(0),
    large = CutCornerShape(0),
    extraLarge = CutCornerShape(0),
)

val PortariaTypography = Typography(
    displayLarge = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 72.sp, lineHeight = 76.sp),
    displayMedium = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 56.sp, lineHeight = 60.sp),
    headlineLarge = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp),
    headlineMedium = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
)

@Composable
fun PortariaThemeContent(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkPortariaColors else LightPortariaColors
    CompositionLocalProvider(LocalPortariaColors provides colors) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkScheme(colors) else lightScheme(colors),
            typography = PortariaTypography,
            shapes = PortariaShapes,
            content = content,
        )
    }
}
