package dz.chetaibi.guide.ui.theme

import androidx.compose.material3.MaterialTheme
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
import dz.chetaibi.guide.R

// Backward-compatible named tokens referenced across existing screens
val TealDeep = Color(0xFF007A8C)
val TealBright = Color(0xFF00A8B5)
val TealContainer = Color(0xFFCFF4F8)
val EdoughPine = Color(0xFF10B981)
val PineContainer = Color(0xFFD1FAE5)
val HarborTerracotta = Color(0xFFFF6B4A)
val SandGold = Color(0xFFFFB703)
val CanvasLight = Color(0xFFF6FAFC)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFEAF2F6)
val InkDark = Color(0xFF0B1F2A)
val InkMuted = Color(0xFF516978)
val DangerRed = Color(0xFFDC2626)
val CautionAmber = Color(0xFFD97706)

val CanvasDark = Color(0xFF07161E)
val SurfaceDark = Color(0xFF0E2530)
val SurfaceVariantDark = Color(0xFF183644)

/**
 * Dynamic vibrant palette presets selectable by users inside Settings.
 */
data class ChetaibiPalette(
    val id: String,
    val labelAr: String,
    val labelFr: String,
    val primary: Color,
    val primaryDark: Color,
    val primaryContainer: Color,
    val accent: Color,
    val secondary: Color,
    val emerald: Color,
    val lightBg: Color,
    val lightSurfaceVariant: Color,
    val lightInk: Color,
    val lightMuted: Color,
    val darkBg: Color,
    val darkSurface: Color,
    val darkSurfaceVariant: Color,
    val heroGradient: List<Color>,
    val weatherGradient: List<Color>,
    val mapGradient: List<Color>,
    val storyRing: List<Color>,
    val dockBg: Color,
    val dockActiveBg: Color,
    val dockActiveInk: Color,
)

val AzurePalette = ChetaibiPalette(
    id = "azure",
    labelAr = "أزور المتوسط المشرق",
    labelFr = "Azur Méditerranée",
    primary = Color(0xFF00A8B5),
    primaryDark = Color(0xFF007A8C),
    primaryContainer = Color(0xFFCFF4F8),
    accent = Color(0xFFFF6B4A),
    secondary = Color(0xFFFFB703),
    emerald = Color(0xFF10B981),
    lightBg = Color(0xFFF6FAFC),
    lightSurfaceVariant = Color(0xFFE9F2F7),
    lightInk = Color(0xFF0B1F2A),
    lightMuted = Color(0xFF516978),
    darkBg = Color(0xFF07161E),
    darkSurface = Color(0xFF0E2530),
    darkSurfaceVariant = Color(0xFF183644),
    heroGradient = listOf(Color(0xFF053142), Color(0xFF007E96), Color(0xFF00C4CC)),
    weatherGradient = listOf(Color(0xFF005F80), Color(0xFF009EC9), Color(0xFF48CAE4)),
    mapGradient = listOf(Color(0xFF0C536B), Color(0xFF148AA8), Color(0xFF20B5A6)),
    storyRing = listOf(Color(0xFF00D2D3), Color(0xFFFF6B4A), Color(0xFFFFB703)),
    dockBg = Color(0xFF0B1F2A),
    dockActiveBg = Color(0xFF00D2D3),
    dockActiveInk = Color(0xFF071C26),
)

val CoralPalette = ChetaibiPalette(
    id = "coral",
    labelAr = "غروب المرجان الساحلي",
    labelFr = "Coucher Corail",
    primary = Color(0xFF0096C7),
    primaryDark = Color(0xFF023E8A),
    primaryContainer = Color(0xFFD6F0FC),
    accent = Color(0xFFFF595E),
    secondary = Color(0xFFFFCA3A),
    emerald = Color(0xFF1982C4),
    lightBg = Color(0xFFFFF8F4),
    lightSurfaceVariant = Color(0xFFF7ECE6),
    lightInk = Color(0xFF14213D),
    lightMuted = Color(0xFF5C677D),
    darkBg = Color(0xFF0B132B),
    darkSurface = Color(0xFF14213D),
    darkSurfaceVariant = Color(0xFF1F2F56),
    heroGradient = listOf(Color(0xFF14213D), Color(0xFF0077B6), Color(0xFFFF7F50)),
    weatherGradient = listOf(Color(0xFF023E8A), Color(0xFF0096C7), Color(0xFF48CAE4)),
    mapGradient = listOf(Color(0xFF005F73), Color(0xFF0A9396), Color(0xFFEE9B00)),
    storyRing = listOf(Color(0xFFFF595E), Color(0xFFFFCA3A), Color(0xFF0096C7)),
    dockBg = Color(0xFF14213D),
    dockActiveBg = Color(0xFFFFCA3A),
    dockActiveInk = Color(0xFF14213D),
)

val EdoughPalette = ChetaibiPalette(
    id = "edough",
    labelAr = "زمرد إيدوغ العصري",
    labelFr = "Émeraude Edough",
    primary = Color(0xFF00B4A0),
    primaryDark = Color(0xFF006D5B),
    primaryContainer = Color(0xFFCCF5EF),
    accent = Color(0xFFF4A261),
    secondary = Color(0xFF2EC4B6),
    emerald = Color(0xFF059669),
    lightBg = Color(0xFFF2FAF8),
    lightSurfaceVariant = Color(0xFFE3F2EE),
    lightInk = Color(0xFF0B2522),
    lightMuted = Color(0xFF4A6B66),
    darkBg = Color(0xFF051C19),
    darkSurface = Color(0xFF0B2C28),
    darkSurfaceVariant = Color(0xFF143E38),
    heroGradient = listOf(Color(0xFF042D28), Color(0xFF007F73), Color(0xFF2EC4B6)),
    weatherGradient = listOf(Color(0xFF0C585F), Color(0xFF14919B), Color(0xFF45B69C)),
    mapGradient = listOf(Color(0xFF054A42), Color(0xFF00897B), Color(0xFF52B788)),
    storyRing = listOf(Color(0xFF00B4A0), Color(0xFF2EC4B6), Color(0xFFF4A261)),
    dockBg = Color(0xFF062F2B),
    dockActiveBg = Color(0xFF2EC4B6),
    dockActiveInk = Color(0xFF042622),
)

val ChetaibiPresets: List<ChetaibiPalette> = listOf(AzurePalette, CoralPalette, EdoughPalette)

fun paletteForId(id: String): ChetaibiPalette = when (id) {
    "coral" -> CoralPalette
    "edough" -> EdoughPalette
    else -> AzurePalette
}

val LocalChetaibiPalette = staticCompositionLocalOf { AzurePalette }

// Bold modern display Arabic (Cairo) + crisp readable body Arabic (IBM Plex Sans Arabic)
val CairoDisplay = FontFamily(
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
    Font(R.font.cairo_extrabold, FontWeight.ExtraBold),
    Font(R.font.cairo_black, FontWeight.Black),
)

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
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private fun buildTypography(displayFamily: FontFamily, bodyFamily: FontFamily) = Typography(
    displayLarge = TextStyle(fontFamily = displayFamily, fontSize = 42.sp, lineHeight = 50.sp, fontWeight = FontWeight.Black),
    displayMedium = TextStyle(fontFamily = displayFamily, fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black),
    displaySmall = TextStyle(fontFamily = displayFamily, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Black),
    headlineLarge = TextStyle(fontFamily = displayFamily, fontSize = 27.sp, lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = TextStyle(fontFamily = displayFamily, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black),
    headlineSmall = TextStyle(fontFamily = displayFamily, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Black),
    titleLarge = TextStyle(fontFamily = displayFamily, fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold),
    titleMedium = TextStyle(fontFamily = displayFamily, fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontFamily = displayFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontFamily = bodyFamily, fontSize = 15.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontFamily = bodyFamily, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontFamily = bodyFamily, fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelLarge = TextStyle(fontFamily = displayFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontFamily = displayFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontFamily = bodyFamily, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun ChetaibiTheme(
    darkTheme: Boolean,
    isArabic: Boolean = true,
    paletteId: String = "azure",
    content: @Composable () -> Unit,
) {
    val palette = paletteForId(paletteId)
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.darkBg,
            primaryContainer = palette.primaryDark.copy(alpha = 0.55f),
            onPrimaryContainer = Color(0xFFE6FAFC),
            secondary = palette.secondary,
            onSecondary = palette.darkBg,
            secondaryContainer = palette.primaryDark.copy(alpha = 0.42f),
            onSecondaryContainer = Color(0xFFE6FAFC),
            tertiary = palette.accent,
            onTertiary = Color.White,
            background = palette.darkBg,
            onBackground = Color(0xFFF0F9FC),
            surface = palette.darkSurface,
            onSurface = Color(0xFFF0F9FC),
            surfaceVariant = palette.darkSurfaceVariant,
            onSurfaceVariant = Color(0xFFA8C4CE),
            outlineVariant = Color(0xFF284A5A),
            error = Color(0xFFF87171),
        )
    } else {
        lightColorScheme(
            primary = palette.primaryDark,
            onPrimary = Color.White,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.lightInk,
            secondary = palette.emerald,
            onSecondary = Color.White,
            secondaryContainer = palette.primaryContainer,
            onSecondaryContainer = palette.lightInk,
            tertiary = palette.accent,
            onTertiary = Color.White,
            background = palette.lightBg,
            onBackground = palette.lightInk,
            surface = Color.White,
            onSurface = palette.lightInk,
            surfaceVariant = palette.lightSurfaceVariant,
            onSurfaceVariant = palette.lightMuted,
            outlineVariant = Color(0xFFD5E3EA),
            error = DangerRed,
        )
    }

    val typography = if (isArabic) {
        buildTypography(displayFamily = CairoDisplay, bodyFamily = IbmPlexArabic)
    } else {
        buildTypography(displayFamily = PlusJakartaSans, bodyFamily = PlusJakartaSans)
    }

    CompositionLocalProvider(LocalChetaibiPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
