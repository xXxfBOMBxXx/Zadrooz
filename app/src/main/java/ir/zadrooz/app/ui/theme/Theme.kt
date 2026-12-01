package ir.zadrooz.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ir.zadrooz.app.data.ThemeMode

@Immutable
data class ZadroozPalette(
    val isDark: Boolean,
    val bgDeep: Color,
    val bgCard: Color,
    val bgCardElevated: Color,
    val borderSubtle: Color,
    val gold: Color,
    val goldContainer: Color,
    val turquoise: Color,
    val turquoiseContainer: Color,
    val sapphire: Color,
    val sapphireContainer: Color,
    val rose: Color,
    val roseContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val avatarGradients: List<Pair<Color, Color>>
)

private val DarkPalette = ZadroozPalette(
    isDark = true,
    bgDeep = Color(0xFF080D1A),
    bgCard = Color(0xFF11192E),
    bgCardElevated = Color(0xFF18233F),
    borderSubtle = Color(0xFF263459),
    gold = Color(0xFFE7C45A),
    goldContainer = Color(0xFF2B2413),
    turquoise = Color(0xFF2DD4BF),
    turquoiseContainer = Color(0xFF0F2D2C),
    sapphire = Color(0xFF60A5FA),
    sapphireContainer = Color(0xFF132645),
    rose = Color(0xFFFB7185),
    roseContainer = Color(0xFF351422),
    amber = Color(0xFFFBBF24),
    amberContainer = Color(0xFF31230E),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF8C9BB5),
    avatarGradients = listOf(
        Color(0xFF0D9488) to Color(0xFF115E59),
        Color(0xFFD97706) to Color(0xFF92400E),
        Color(0xFF2563EB) to Color(0xFF1E3A8A),
        Color(0xFFE11D48) to Color(0xFF881337),
        Color(0xFF7C3AED) to Color(0xFF4C1D95),
        Color(0xFF059669) to Color(0xFF064E3B)
    )
)

private val LightPalette = ZadroozPalette(
    isDark = false,
    bgDeep = Color(0xFFF7F3EB),
    bgCard = Color(0xFFFFFFFF),
    bgCardElevated = Color(0xFFF1EAE0),
    borderSubtle = Color(0xFFE2D9C8),
    gold = Color(0xFFA27608),
    goldContainer = Color(0xFFFAF0D4),
    turquoise = Color(0xFF0D9488),
    turquoiseContainer = Color(0xFFD9F5F0),
    sapphire = Color(0xFF1D4ED8),
    sapphireContainer = Color(0xFFDBEAFE),
    rose = Color(0xFFE11D48),
    roseContainer = Color(0xFFFFE4E6),
    amber = Color(0xFFB45309),
    amberContainer = Color(0xFFFEF3C7),
    textPrimary = Color(0xFF141B2D),
    textSecondary = Color(0xFF3B4760),
    textMuted = Color(0xFF6E7A91),
    avatarGradients = listOf(
        Color(0xFF0D9488) to Color(0xFF0F766E),
        Color(0xFFD97706) to Color(0xFFB45309),
        Color(0xFF2563EB) to Color(0xFF1E40AF),
        Color(0xFFE11D48) to Color(0xFFBE123C),
        Color(0xFF7C3AED) to Color(0xFF6D28D9),
        Color(0xFF059669) to Color(0xFF047857)
    )
)

val LocalZadroozPalette = staticCompositionLocalOf { DarkPalette }

private val ZadroozDarkScheme = darkColorScheme(
    primary = DarkPalette.turquoise,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = DarkPalette.turquoiseContainer,
    secondary = DarkPalette.gold,
    secondaryContainer = DarkPalette.goldContainer,
    tertiary = DarkPalette.sapphire,
    background = DarkPalette.bgDeep,
    onBackground = DarkPalette.textPrimary,
    surface = DarkPalette.bgCard,
    onSurface = DarkPalette.textPrimary,
    surfaceVariant = DarkPalette.bgCardElevated,
    onSurfaceVariant = DarkPalette.textSecondary,
    outline = DarkPalette.borderSubtle,
    error = DarkPalette.rose
)

private val ZadroozLightScheme = lightColorScheme(
    primary = LightPalette.turquoise,
    onPrimary = Color.White,
    primaryContainer = LightPalette.turquoiseContainer,
    secondary = LightPalette.gold,
    secondaryContainer = LightPalette.goldContainer,
    tertiary = LightPalette.sapphire,
    background = LightPalette.bgDeep,
    onBackground = LightPalette.textPrimary,
    surface = LightPalette.bgCard,
    onSurface = LightPalette.textPrimary,
    surfaceVariant = LightPalette.bgCardElevated,
    onSurfaceVariant = LightPalette.textSecondary,
    outline = LightPalette.borderSubtle,
    error = LightPalette.rose
)

private val ZadroozTypography = androidx.compose.material3.Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun ZadroozTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) DarkPalette else LightPalette
    val colorScheme = if (useDark) ZadroozDarkScheme else ZadroozLightScheme

    CompositionLocalProvider(LocalZadroozPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ZadroozTypography,
            content = content
        )
    }
}
