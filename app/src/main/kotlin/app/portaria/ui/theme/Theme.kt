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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import app.portaria.R

// Direção "Catraca": Saira (interface), Saira Condensed (impacto/odômetro)
// e Spline Sans Mono (códigos PTR1, horários, rótulos). 100% offline.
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
 * Paleta Catraca. Amarelo-sinal é a ÚNICA cor de ação; verde/âmbar/vermelho
 * aparecem só como veredito (válido / já usado / inválido).
 */
data class PortariaColors(
    val asphalt: Color,
    val slate: Color,
    val hairline: Color,
    val bone: Color,
    val secondary: Color,
    val action: Color,
    val onAction: Color,
    val valid: Color,
    val validOnFilled: Color,
    val warning: Color,
    val invalid: Color,
    val invalidText: Color,
    val isDark: Boolean,
)

val DarkPortariaColors = PortariaColors(
    asphalt = Color(0xFF121216),
    slate = Color(0xFF1B1B21),
    hairline = Color(0xFF2E2E38),
    bone = Color(0xFFF5F2EA),
    secondary = Color(0xFFA7A7B3),
    action = Color(0xFFFFC800),
    onAction = Color(0xFF121216),
    valid = Color(0xFF2BD96B),
    validOnFilled = Color(0xFF121216),
    warning = Color(0xFFFFB020),
    invalid = Color(0xFFFF5252),
    invalidText = Color(0xFFFF5252),
    isDark = true,
)

val LightPortariaColors = PortariaColors(
    asphalt = Color(0xFFF5F2EA),
    slate = Color(0xFFFFFFFF),
    hairline = Color(0xFFD8D2C4),
    bone = Color(0xFF121216),
    secondary = Color(0xFF4A4A55),
    action = Color(0xFFE0A800),
    onAction = Color(0xFF121216),
    valid = Color(0xFF117A37),
    validOnFilled = Color(0xFFFFFFFF),
    warning = Color(0xFF8F5B00),
    invalid = Color(0xFFC42020),
    invalidText = Color(0xFFC42020),
    isDark = false,
)

val LocalPortariaColors = staticCompositionLocalOf { DarkPortariaColors }

object PortariaTheme {
    val colors: PortariaColors
        @Composable get() = LocalPortariaColors.current
}

private fun darkScheme(c: PortariaColors) = darkColorScheme(
    primary = c.action,
    onPrimary = c.onAction,
    background = c.asphalt,
    onBackground = c.bone,
    surface = c.slate,
    onSurface = c.bone,
    secondary = c.action,
    onSecondary = c.onAction,
    error = c.invalid,
    onError = c.asphalt,
    outline = c.hairline,
)

private fun lightScheme(c: PortariaColors) = lightColorScheme(
    primary = c.action,
    onPrimary = c.onAction,
    background = c.asphalt,
    onBackground = c.bone,
    surface = c.slate,
    onSurface = c.bone,
    secondary = c.action,
    onSecondary = c.onAction,
    error = c.invalid,
    onError = c.slate,
    outline = c.hairline,
)

// Cantos retos: a catraca não tem pílulas nem sombras suaves.
val PortariaShapes = Shapes(
    extraSmall = CutCornerShape(0),
    small = CutCornerShape(0),
    medium = CutCornerShape(0),
    large = CutCornerShape(0),
    extraLarge = CutCornerShape(0),
)

val PortariaTypography = Typography(
    displayLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 72.sp, lineHeight = 74.sp),
    displayMedium = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 56.sp, lineHeight = 58.sp),
    headlineLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 46.sp),
    headlineMedium = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = Saira, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontFamily = Saira, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = Saira, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = Saira, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = Saira, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontFamily = SplineSansMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = SplineSansMono, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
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
