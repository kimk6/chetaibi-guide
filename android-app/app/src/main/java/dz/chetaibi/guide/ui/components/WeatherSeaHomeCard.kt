package dz.chetaibi.guide.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.i18n.AppStrings
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun cardWmoText(code: Int, isArabic: Boolean): String = when (code) {
    0 -> if (isArabic) "سماء صافية" else "Ciel dégagé"
    1 -> if (isArabic) "صافي غالباً" else "Peu nuageux"
    2 -> if (isArabic) "غائم جزئياً" else "Partiellement nuageux"
    3 -> if (isArabic) "غائم كلياً" else "Couvert"
    45, 48 -> if (isArabic) "ضباب ساحلي" else "Brouillard côtier"
    51, 53, 55 -> if (isArabic) "رذاذ خفيف" else "Bruine légère"
    61, 63, 65 -> if (isArabic) "أمطار" else "Pluie"
    80, 81, 82 -> if (isArabic) "زخات مطرية" else "Averses"
    95, 96, 99 -> if (isArabic) "عاصفة رعدية" else "Orage"
    else -> if (isArabic) "أجواء معتدلة" else "Modéré"
}

private fun seaLevelColor(level: String): Color = when (level) {
    "dangerous" -> Color(0xFFDC2626)
    "rough" -> Color(0xFFEA580C)
    "caution" -> Color(0xFFD97706)
    else -> Color(0xFF059669)
}

/**
 * Calmly animated expressive weather illustration designed cleanly for BOTH airy light cards
 * and dark mode. Uses a warm golden-amber crescent moon cleanly separated from the soft shaded
 * white cloud so night partly-cloudy icons are unmistakable!
 */
@Composable
fun AnimatedWeatherGraphic(
    code: Int,
    isDay: Boolean,
    isLightCard: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "wxAnim")
    val sunAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "sunRot",
    )
    val drift by inf.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Reverse),
        label = "cloudDrift",
    )
    val pulse by inf.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(2900, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowPulse",
    )
    val rainFall by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "rainFall",
    )

    val sunGold = Color(0xFFF59E0B)
    val sunCore = Color(0xFFFFB703)
    val moonGold = if (isLightCard) Color(0xFFE0A422) else Color(0xFFFFDF8E)
    val cloudFill = if (isLightCard) Color(0xFFFFFFFF) else Color(0xFFF1F7FA)
    val cloudStroke = if (isLightCard) Color(0xFF9AC0D0) else Color(0xFFBDD8E4)
    val cloudBack = if (isLightCard) Color(0xFFD6E7F0) else Color(0xFFABC4D1)
    val rainBlue = Color(0xFF0EA5E9)

    Canvas(
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
    ) {
        val w = size.width
        val h = size.height
        val cloudShift = drift * (w * 0.04f)

        when {
            // Clear sky
            code == 0 -> {
                if (isDay) {
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    drawCircle(sunGold.copy(alpha = 0.20f), radius = w * 0.43f * pulse, center = Offset(cx, cy))
                    rotate(degrees = sunAngle, pivot = Offset(cx, cy)) {
                        for (i in 0 until 8) {
                            val a = Math.toRadians(i * 45.0)
                            drawLine(
                                color = sunGold,
                                start = Offset(cx + cos(a).toFloat() * w * 0.30f, cy + sin(a).toFloat() * h * 0.30f),
                                end = Offset(cx + cos(a).toFloat() * w * 0.41f, cy + sin(a).toFloat() * h * 0.41f),
                                strokeWidth = w * 0.06f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                    drawCircle(sunCore, radius = w * 0.23f, center = Offset(cx, cy))
                } else {
                    val starAlpha1 = 0.45f + 0.55f * ((drift + 1f) / 2f)
                    val starAlpha2 = 0.45f + 0.55f * (1f - (drift + 1f) / 2f)
                    drawCircle(moonGold.copy(alpha = starAlpha1), radius = w * 0.05f, center = Offset(w * 0.78f, h * 0.26f))
                    drawCircle(Color(0xFF60A5FA).copy(alpha = starAlpha2), radius = w * 0.036f, center = Offset(w * 0.22f, h * 0.32f))
                    drawCircle(moonGold.copy(alpha = starAlpha1), radius = w * 0.03f, center = Offset(w * 0.75f, h * 0.68f))
                    drawCircle(moonGold, radius = w * 0.27f, center = Offset(w * 0.47f, h * 0.52f))
                    drawCircle(
                        color = Color.Transparent,
                        radius = w * 0.23f,
                        center = Offset(w * 0.59f, h * 0.42f),
                        blendMode = BlendMode.Clear,
                    )
                }
            }

            // Partly cloudy: golden sun OR warm golden crescent moon clearly elevated above fluffy shaded cloud
            code in 1..2 -> {
                if (isDay) {
                    val sx = w * 0.66f
                    val sy = h * 0.30f
                    drawCircle(sunGold.copy(alpha = 0.20f), radius = w * 0.26f * pulse, center = Offset(sx, sy))
                    rotate(degrees = sunAngle, pivot = Offset(sx, sy)) {
                        for (i in 0 until 8) {
                            val a = Math.toRadians(i * 45.0)
                            drawLine(
                                color = sunGold.copy(alpha = 0.90f),
                                start = Offset(sx + cos(a).toFloat() * w * 0.20f, sy + sin(a).toFloat() * h * 0.20f),
                                end = Offset(sx + cos(a).toFloat() * w * 0.27f, sy + sin(a).toFloat() * h * 0.27f),
                                strokeWidth = w * 0.042f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                    drawCircle(sunCore, radius = w * 0.16f, center = Offset(sx, sy))
                } else {
                    // Distinct warm crescent moon perched clearly ABOVE the cloud (zero blob merging!)
                    val mx = w * 0.68f
                    val my = h * 0.27f
                    val starAlpha = 0.45f + 0.55f * ((drift + 1f) / 2f)
                    drawCircle(moonGold.copy(alpha = starAlpha), radius = w * 0.04f, center = Offset(w * 0.23f, h * 0.23f))
                    drawCircle(Color(0xFF60A5FA).copy(alpha = 0.85f), radius = w * 0.025f, center = Offset(w * 0.38f, h * 0.16f))
                    drawCircle(moonGold, radius = w * 0.19f, center = Offset(mx, my))
                    drawCircle(
                        color = Color.Transparent,
                        radius = w * 0.155f,
                        center = Offset(mx + w * 0.09f, my - h * 0.06f),
                        blendMode = BlendMode.Clear,
                    )
                }
                // Soft sky-outlined white cloud sitting calmly in lower foreground
                val cy = h * 0.64f
                val cx = cloudShift
                drawCircle(cloudBack, radius = w * 0.18f, center = Offset(w * 0.31f + cx, cy))
                drawCircle(cloudBack, radius = w * 0.22f, center = Offset(w * 0.48f + cx, cy - h * 0.07f))
                drawCircle(cloudBack, radius = w * 0.15f, center = Offset(w * 0.65f + cx, cy + h * 0.02f))
                drawRoundRect(
                    cloudBack,
                    topLeft = Offset(w * 0.17f + cx, cy - h * 0.02f),
                    size = Size(w * 0.57f, h * 0.21f),
                    cornerRadius = CornerRadius(h * 0.11f, h * 0.11f),
                )
                drawCircle(cloudFill, radius = w * 0.16f, center = Offset(w * 0.31f + cx, cy))
                drawCircle(cloudFill, radius = w * 0.20f, center = Offset(w * 0.48f + cx, cy - h * 0.07f))
                drawCircle(cloudFill, radius = w * 0.135f, center = Offset(w * 0.65f + cx, cy + h * 0.02f))
                drawRoundRect(
                    cloudFill,
                    topLeft = Offset(w * 0.19f + cx, cy - h * 0.02f),
                    size = Size(w * 0.53f, h * 0.18f),
                    cornerRadius = CornerRadius(h * 0.09f, h * 0.09f),
                )
            }

            // Thunderstorm
            code >= 95 -> {
                val cx = cloudShift
                drawCircle(cloudBack, radius = w * 0.19f, center = Offset(w * 0.31f + cx, h * 0.42f))
                drawCircle(cloudBack, radius = w * 0.23f, center = Offset(w * 0.50f + cx, h * 0.34f))
                drawCircle(cloudBack, radius = w * 0.17f, center = Offset(w * 0.69f + cx, h * 0.43f))
                drawRoundRect(
                    cloudBack,
                    topLeft = Offset(w * 0.17f + cx, h * 0.39f),
                    size = Size(w * 0.64f, h * 0.21f),
                    cornerRadius = CornerRadius(h * 0.11f, h * 0.11f),
                )
                val boltAlpha = if (rainFall < 0.24f || (rainFall in 0.55f..0.68f)) 1f else 0.42f
                val bolt = Path().apply {
                    moveTo(w * 0.53f, h * 0.56f)
                    lineTo(w * 0.41f, h * 0.74f)
                    lineTo(w * 0.51f, h * 0.74f)
                    lineTo(w * 0.45f, h * 0.92f)
                    lineTo(w * 0.62f, h * 0.69f)
                    lineTo(w * 0.51f, h * 0.69f)
                    close()
                }
                drawPath(bolt, sunGold.copy(alpha = boltAlpha))
            }

            // Rain & Drizzle
            code in 51..82 -> {
                val bob = cloudShift * 0.5f
                drawCircle(cloudBack, radius = w * 0.19f, center = Offset(w * 0.32f + bob, h * 0.41f))
                drawCircle(cloudBack, radius = w * 0.23f, center = Offset(w * 0.50f + bob, h * 0.33f))
                drawCircle(cloudBack, radius = w * 0.17f, center = Offset(w * 0.68f + bob, h * 0.43f))
                drawRoundRect(
                    cloudBack,
                    topLeft = Offset(w * 0.18f + bob, h * 0.39f),
                    size = Size(w * 0.63f, h * 0.20f),
                    cornerRadius = CornerRadius(h * 0.10f, h * 0.10f),
                )
                drawCircle(cloudFill, radius = w * 0.17f, center = Offset(w * 0.32f + bob, h * 0.41f))
                drawCircle(cloudFill, radius = w * 0.21f, center = Offset(w * 0.50f + bob, h * 0.33f))
                drawCircle(cloudFill, radius = w * 0.15f, center = Offset(w * 0.68f + bob, h * 0.43f))
                val drops = listOf(0.29f to 0f, 0.44f to 0.35f, 0.59f to 0.15f, 0.72f to 0.55f)
                for ((rx, offset) in drops) {
                    val t = (rainFall + offset) % 1f
                    val sy = h * (0.62f + t * 0.24f)
                    val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f)
                    drawLine(
                        color = rainBlue.copy(alpha = alpha),
                        start = Offset(w * (rx - t * 0.04f), sy),
                        end = Offset(w * (rx - t * 0.04f - 0.045f), sy + h * 0.11f),
                        strokeWidth = w * 0.055f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Cloudy / Overcast / Fog
            else -> {
                val backShift = -cloudShift * 0.8f
                drawCircle(cloudBack, radius = w * 0.18f, center = Offset(w * 0.62f + backShift, h * 0.41f))
                drawCircle(cloudBack, radius = w * 0.14f, center = Offset(w * 0.45f + backShift, h * 0.44f))
                drawCircle(cloudStroke.copy(alpha = 0.5f), radius = w * 0.20f, center = Offset(w * 0.31f + cloudShift, h * 0.56f), style = Stroke(width = w * 0.03f))
                drawCircle(cloudFill, radius = w * 0.19f, center = Offset(w * 0.31f + cloudShift, h * 0.56f))
                drawCircle(cloudFill, radius = w * 0.23f, center = Offset(w * 0.50f + cloudShift, h * 0.48f))
                drawCircle(cloudFill, radius = w * 0.17f, center = Offset(w * 0.69f + cloudShift, h * 0.58f))
                drawRoundRect(
                    cloudFill,
                    topLeft = Offset(w * 0.17f + cloudShift, h * 0.53f),
                    size = Size(w * 0.64f, h * 0.23f),
                    cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
                )
            }
        }
    }
}

/**
 * Luminous Airy Weather & Sea Home Card (NOT a dark heavy slab!).
 * Harmonizes smoothly with the bright coastal canvas while showing calm animated weather art,
 * gentle translucent ocean waves, clear hazard status pill, and untruncated metrics.
 */
@Composable
fun WeatherSeaHomeCard(
    weather: WeatherResponseDto?,
    loading: Boolean,
    s: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cur = weather?.current
    val marine = weather?.marine
    val advice = weather?.seaAdvice

    val waveH = marine?.waveHeight ?: 0.0
    val windKmh = cur?.windSpeed ?: 0.0
    val effectiveLevel = when {
        advice?.level == "dangerous" || waveH >= 1.8 || windKmh >= 40.0 -> "dangerous"
        advice?.level == "rough" || waveH >= 1.3 || windKmh >= 28.0 -> "rough"
        advice?.level == "caution" || waveH >= 0.9 || windKmh >= 20.0 -> "caution"
        else -> "safe"
    }
    val statusColor = seaLevelColor(effectiveLevel)
    val isHazard = effectiveLevel == "dangerous" || effectiveLevel == "rough"
    val isOffSeason = weather?.season?.isSwimmingSeason == false
    val statusShort = advice?.let {
        (if (s.isArabic) it.labelAr else it.labelFr).substringBefore("·").trim()
    } ?: if (s.isArabic) "تحديث مباشر" else "En direct"

    // Airy, luminous coastal tints in light mode (zero heavy dark blocks!)
    val cardGradient = if (isDark) {
        listOf(Color(0xFF102A38), Color(0xFF143546), Color(0xFF194256))
    } else when {
        isHazard -> listOf(Color(0xFFFFFFFF), Color(0xFFF6FBFE), Color(0xFFFEF3F1))
        cur?.isDay == false -> listOf(Color(0xFFFFFFFF), Color(0xFFF2F7FC), Color(0xFFE4EFF8))
        (cur?.weatherCode ?: 0) >= 51 -> listOf(Color(0xFFFFFFFF), Color(0xFFF2F7FA), Color(0xFFE3EEF4))
        else -> listOf(Color(0xFFFFFFFF), Color(0xFFEEFBFE), Color(0xFFDDF4F9))
    }
    val borderCol = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else if (isHazard) {
        Color(0xFFF2C8C2)
    } else {
        Color(0xFFCDE7F0)
    }
    val titleInk = if (isDark) Color.White else Color(0xFF0A2433)
    val mutedInk = if (isDark) Color(0xFFB3CFD9) else Color(0xFF536F7E)
    val metricBarBg = if (isDark) Color(0xFF091B26).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.78f)
    val metricBarBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFD4E8F0)
    val iconGlowBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0088A3).copy(alpha = 0.08f)
    val waveColorBack = if (isHazard) Color(0xFFEA580C).copy(alpha = if (isDark) 0.14f else 0.08f) else Color(0xFF00A8B5).copy(alpha = if (isDark) 0.18f else 0.10f)
    val waveColorFront = if (isHazard) Color(0xFF008CA3).copy(alpha = if (isDark) 0.22f else 0.12f) else Color(0xFF0091A8).copy(alpha = if (isDark) 0.24f else 0.14f)

    val waveIconTint = when {
        waveH >= 1.5 -> Color(0xFFDC2626)
        waveH >= 1.0 -> Color(0xFFD97706)
        else -> Color(0xFF0284C7)
    }
    val windIconTint = when {
        windKmh >= 32.0 -> Color(0xFFEA580C)
        windKmh >= 22.0 -> Color(0xFFD97706)
        else -> Color(0xFF0091A8)
    }

    val inf = rememberInfiniteTransition(label = "cardWaves")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "cardWavePhase",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .springClickable(scaleDown = 0.975f, pressAlpha = 0.98f, onClick = onClick)
            .shadow(
                elevation = if (isDark) 8.dp else 5.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color(0xFF0A4961).copy(alpha = 0.08f),
                spotColor = Color(0xFF0A4961).copy(alpha = 0.10f),
            )
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(cardGradient))
            .border(1.dp, borderCol, RoundedCornerShape(24.dp)),
    ) {
        // Gentle translucent ocean waves along the bottom edge
        val waveAmp = ((marine?.waveHeight ?: 0.5).coerceIn(0.2, 2.4) * 4.8).toFloat()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter),
        ) {
            val w = size.width
            val h = size.height
            val p1 = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 14f) {
                    val y = h * 0.44f + sin((x / w) * 3.6f * PI + wavePhase).toFloat() * waveAmp
                    lineTo(x, y)
                    x += 14f
                }
                lineTo(w, h)
                close()
            }
            drawPath(p1, waveColorBack)

            val p2 = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 14f) {
                    val y = h * 0.68f + sin((x / w) * 4.5f * PI - wavePhase * 1.15f).toFloat() * (waveAmp * 0.7f)
                    lineTo(x, y)
                    x += 14f
                }
                lineTo(w, h)
                close()
            }
            drawPath(p2, waveColorFront)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Row: Title + Off-season tag / Temperature + Condition + Status / Animated Graphic
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (s.isArabic) "طقس وبحر شطايبي" else "Météo & mer",
                            style = MaterialTheme.typography.labelLarge,
                            color = mutedInk,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (isOffSeason) {
                            Surface(
                                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE7F0F5),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (s.isArabic) "خارج موسم السباحة" else "Hors saison",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = mutedInk,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    if (weather != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${cur?.temperature?.roundToInt() ?: "—"}°",
                                    fontSize = 38.sp,
                                    lineHeight = 42.sp,
                                    fontWeight = FontWeight.Black,
                                    color = titleInk,
                                    maxLines = 1,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = cardWmoText(cur?.weatherCode ?: 0, s.isArabic),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = titleInk,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    color = statusColor.copy(alpha = if (isHazard) 0.14f else 0.12f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.35f)),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(statusColor),
                                        )
                                        Text(
                                            text = statusShort,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    } else if (loading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 6.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF00A8B5),
                            )
                            Text(
                                text = if (s.isArabic) "جاري تحميل الطقس والبحر..." else "Chargement...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = titleInk,
                            )
                        }
                    } else {
                        Text(
                            text = if (s.isArabic) "اضغط لعرض حالة الطقس والبحر" else "Voir la météo et la mer",
                            style = MaterialTheme.typography.bodyMedium,
                            color = titleInk,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(iconGlowBg),
                ) {
                    AnimatedWeatherGraphic(
                        code = cur?.weatherCode ?: 1,
                        isDay = cur?.isDay ?: true,
                        isLightCard = !isDark,
                        modifier = Modifier.size(54.dp),
                    )
                }
            }

            // Bottom Clean Frosted Metrics Strip (ZERO truncation — short crisp labels!)
            Surface(
                color = metricBarBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, metricBarBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CompactSeaMetric(
                        icon = Icons.Default.Waves,
                        iconTint = waveIconTint,
                        label = if (s.isArabic) "الموج" else "Vagues",
                        value = marine?.waveHeight?.let { String.format(Locale.US, "%.1f m", it) } ?: "—",
                        titleInk = titleInk,
                        mutedInk = mutedInk,
                        modifier = Modifier.weight(1f),
                    )
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(metricBarBorder))
                    CompactSeaMetric(
                        icon = Icons.Default.Air,
                        iconTint = windIconTint,
                        label = if (s.isArabic) "الرياح" else "Vent",
                        value = cur?.windSpeed?.let { "${it.roundToInt()} km/h" } ?: "—",
                        titleInk = titleInk,
                        mutedInk = mutedInk,
                        modifier = Modifier.weight(1.05f),
                    )
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(metricBarBorder))
                    CompactSeaMetric(
                        icon = Icons.Default.Thermostat,
                        iconTint = Color(0xFF0091A8),
                        label = if (s.isArabic) "الماء" else "Eau",
                        value = marine?.seaSurfaceTemp?.let { String.format(Locale.US, "%.0f°", it) } ?: "—",
                        titleInk = titleInk,
                        mutedInk = mutedInk,
                        modifier = Modifier.weight(0.85f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = mutedInk,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSeaMetric(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    titleInk: Color,
    mutedInk: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
        Column(
            modifier = Modifier.padding(start = 5.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = mutedInk,
                maxLines = 1,
                softWrap = false,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = titleInk,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
