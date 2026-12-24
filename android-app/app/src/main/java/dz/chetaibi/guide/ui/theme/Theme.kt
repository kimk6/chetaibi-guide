package dz.chetaibi.guide.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.R

val TealDeep = Color(0xFF0C5E6E)
val TealBright = Color(0xFF1B8C9C)
val TealContainer = Color(0xFFD4EEF2)
val EdoughPine = Color(0xFF2D6A4F)
val PineContainer = Color(0xFFD8F3DC)
val HarborTerracotta = Color(0xFFC85A32)
val SandGold = Color(0xFFD9A05B)
val CanvasLight = Color(0xFFF7F4EE)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFEEEBE2)
val InkDark = Color(0xFF10252A)
val InkMuted = Color(0xFF4A6168)
val DangerRed = Color(0xFFB42318)
val CautionAmber = Color(0xFFB54708)

val CanvasDark = Color(0xFF0A191E)
val SurfaceDark = Color(0xFF12282F)
val SurfaceVariantDark = Color(0xFF1C3A42)

val IbmPlexArabic = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

private fun buildTypography(family: FontFamily) = Typography(
    headlineLarge = TextStyle(fontFamily = family, fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontFamily = family, fontSize = 23.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontFamily = family, fontSize = 19.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontFamily = family, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontFamily = family, fontSize = 15.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontFamily = family, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontFamily = family, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

private val LightColors = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = InkDark,
    secondary = EdoughPine,
    onSecondary = Color.White,
    secondaryContainer = PineContainer,
    onSecondaryContainer = Color(0xFF103323),
    tertiary = HarborTerracotta,
    onTertiary = Color.White,
    background = CanvasLight,
    onBackground = InkDark,
    surface = SurfaceLight,
    onSurface = InkDark,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkMuted,
    error = DangerRed,
)

private val DarkColors = darkColorScheme(
    primary = TealBright,
    onPrimary = Color(0xFF062127),
    primaryContainer = Color(0xFF104954),
    onPrimaryContainer = Color(0xFFD4EEF2),
    secondary = Color(0xFF74C69D),
    onSecondary = Color(0xFF0D2D1E),
    tertiary = Color(0xFFE07A5F),
    background = CanvasDark,
    onBackground = Color(0xFFECF4F5),
    surface = SurfaceDark,
    onSurface = Color(0xFFECF4F5),
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = Color(0xFFA8C2C8),
    error = Color(0xFFF04438),
)

@Composable
fun ChetaibiTheme(
    darkTheme: Boolean,
    isArabic: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = buildTypography(if (isArabic) IbmPlexArabic else PlusJakartaSans),
        content = content,
    )
}
