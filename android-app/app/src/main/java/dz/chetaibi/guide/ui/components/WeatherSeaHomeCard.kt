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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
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

private fun cardSkyGradient(code: Int, isDay: Boolean): List<Color> = when {
    !isDay -> listOf(Color(0xFF0A1D33), Color(0xFF123652), Color(0xFF1A526B))
    code >= 95 || code in 61..82 -> listOf(Color(0xFF233A4C), Color(0xFF33556B), Color(0xFF47728A))
    code in 3..48 -> listOf(Color(0xFF2B5364), Color(0xFF417588), Color(0xFF5A94A7))
    else -> listOf(Color(0xFF0B6282), Color(0xFF0F8CA6), Color(0xFF24B3C4))
}

private fun seaLevelColor(level: String): Color = when (level) {
    "dangerous" -> Color(0xFFEF4444)
    "rough" -> Color(0xFFF97316)
    "caution" -> Color(0xFFF59E0B)
    else -> Color(0xFF10B981)
}

/**
 * Calmly animated expressive weather graphic (rotating sun rays, drifting clouds,
 * gently falling raindrops, soft lightning flash, twinkling moon & stars).
 */
@Composable
fun AnimatedWeatherGraphic(
    code: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "wxAnim")
    val sunAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "sunRot",
    )
    val drift by inf.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Reverse),
        label = "cloudDrift",
    )
    val pulse by inf.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowPulse",
    )
    val rainFall by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "rainFall",
    )

    val sunGold = Color(0xFFFFD166)
    val sunCore = Color(0xFFFFC23D)
    val cloudLight = Color(0xFFF6FBFC)
    val cloudShade = Color(0xFFCDE2E9)
    val rainBlue = Color(0xFF7CE8FF)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cloudShift = drift * (w * 0.045f)

        when {
            // Clear sky
            code == 0 -> {
                if (isDay) {
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    drawCircle(sunGold.copy(alpha = 0.22f), radius = w * 0.44f * pulse, center = Offset(cx, cy))
                    rotate(degrees = sunAngle, pivot = Offset(cx, cy)) {
                        for (i in 0 until 8) {
                            val a = Math.toRadians(i * 45.0)
                            drawLine(
                                color = sunGold,
                                start = Offset(cx + cos(a).toFloat() * w * 0.31f, cy + sin(a).toFloat() * h * 0.31f),
                                end = Offset(cx + cos(a).toFloat() * w * 0.42f, cy + sin(a).toFloat() * h * 0.42f),
                                strokeWidth = w * 0.06f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                    drawCircle(sunCore, radius = w * 0.24f, center = Offset(cx, cy))
                } else {
                    val moonColor = Color(0xFFEFF6FA)
                    drawCircle(moonColor.copy(alpha = 0.16f), radius = w * 0.38f * pulse, center = Offset(w * 0.48f, h * 0.50f))
                    drawCircle(moonColor, radius = w * 0.27f, center = Offset(w * 0.48f, h * 0.50f))
                    drawCircle(Color(0xFF123652), radius = w * 0.23f, center = Offset(w * 0.60f, h * 0.42f))
                    // Twinkling stars
                    val starAlpha1 = 0.45f + 0.55f * ((drift + 1f) / 2f)
                    val starAlpha2 = 0.45f + 0.55f * (1f - (drift + 1f) / 2f)
                    drawCircle(sunGold.copy(alpha = starAlpha1), radius = w * 0.048f, center = Offset(w * 0.78f, h * 0.27f))
                    drawCircle(Color.White.copy(alpha = starAlpha2), radius = w * 0.036f, center = Offset(w * 0.22f, h * 0.30f))
                    drawCircle(Color.White.copy(alpha = starAlpha1), radius = w * 0.028f, center = Offset(w * 0.76f, h * 0.68f))
                }
            }

            // Partly cloudy: rotating sun or glowing moon behind gently drifting fluffy cloud
            code in 1..2 -> {
                if (isDay) {
                    val sx = w * 0.64f
                    val sy = h * 0.34f
                    drawCircle(sunGold.copy(alpha = 0.24f), radius = w * 0.27f * pulse, center = Offset(sx, sy))
                    rotate(degrees = sunAngle, pivot = Offset(sx, sy)) {
                        for (i in 0 until 8) {
                            val a = Math.toRadians(i * 45.0)
                            drawLine(
                                color = sunGold.copy(alpha = 0.9f),
                                start = Offset(sx + cos(a).toFloat() * w * 0.21f, sy + sin(a).toFloat() * h * 0.21f),
                                end = Offset(sx + cos(a).toFloat() * w * 0.28f, sy + sin(a).toFloat() * h * 0.28f),
                                strokeWidth = w * 0.042f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                    drawCircle(sunCore, radius = w * 0.17f, center = Offset(sx, sy))
                } else {
                    val moonColor = Color(0xFFEFF6FA)
                    drawCircle(moonColor.copy(alpha = 0.16f), radius = w * 0.24f * pulse, center = Offset(w * 0.65f, h * 0.31f))
                    drawCircle(moonColor, radius = w * 0.17f, center = Offset(w * 0.65f, h * 0.31f))
                    drawCircle(Color(0xFF123652), radius = w * 0.14f, center = Offset(w * 0.73f, h * 0.26f))
                    val starAlpha = 0.4f + 0.6f * ((drift + 1f) / 2f)
                    drawCircle(sunGold.copy(alpha = starAlpha), radius = w * 0.032f, center = Offset(w * 0.22f, h * 0.24f))
                }
                // Drifting front cloud
                drawCircle(cloudLight, radius = w * 0.19f, center = Offset(w * 0.32f + cloudShift, h * 0.59f))
                drawCircle(cloudLight, radius = w * 0.23f, center = Offset(w * 0.50f + cloudShift, h * 0.51f))
                drawCircle(cloudLight, radius = w * 0.16f, center = Offset(w * 0.67f + cloudShift, h * 0.61f))
                drawRoundRect(
                    cloudLight,
                    topLeft = Offset(w * 0.18f + cloudShift, h * 0.56f),
                    size = Size(w * 0.58f, h * 0.23f),
                    cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
                )
            }

            // Thunderstorm
            code >= 95 -> {
                drawCircle(cloudShade, radius = w * 0.19f, center = Offset(w * 0.31f + cloudShift, h * 0.42f))
                drawCircle(cloudShade, radius = w * 0.23f, center = Offset(w * 0.50f + cloudShift, h * 0.34f))
                drawCircle(cloudShade, radius = w * 0.17f, center = Offset(w * 0.69f + cloudShift, h * 0.43f))
                drawRoundRect(
                    cloudShade,
                    topLeft = Offset(w * 0.17f + cloudShift, h * 0.39f),
                    size = Size(w * 0.64f, h * 0.21f),
                    cornerRadius = CornerRadius(h * 0.11f, h * 0.11f),
                )
                val boltAlpha = if (rainFall < 0.22f || (rainFall in 0.55f..0.68f)) 1f else 0.35f
                val bolt = Path().apply {
                    moveTo(w * 0.53f, h * 0.56f)
                    lineTo(w * 0.41f, h * 0.74f)
                    lineTo(w * 0.51f, h * 0.74f)
                    lineTo(w * 0.45f, h * 0.93f)
                    lineTo(w * 0.62f, h * 0.69f)
                    lineTo(w * 0.51f, h * 0.69f)
                    close()
                }
                drawPath(bolt, sunGold.copy(alpha = boltAlpha))
            }

            // Rain & Drizzle
            code in 51..82 -> {
                val bob = cloudShift * 0.5f
                drawCircle(cloudLight, radius = w * 0.19f, center = Offset(w * 0.32f + bob, h * 0.41f))
                drawCircle(cloudLight, radius = w * 0.23f, center = Offset(w * 0.50f + bob, h * 0.33f))
                drawCircle(cloudLight, radius = w * 0.17f, center = Offset(w * 0.68f + bob, h * 0.43f))
                drawRoundRect(
                    cloudLight,
                    topLeft = Offset(w * 0.18f + bob, h * 0.39f),
                    size = Size(w * 0.63f, h * 0.20f),
                    cornerRadius = CornerRadius(h * 0.10f, h * 0.10f),
                )
                val drops = listOf(0.29f to 0f, 0.44f to 0.35f, 0.59f to 0.15f, 0.72f to 0.55f)
                for ((rx, offset) in drops) {
                    val t = (rainFall + offset) % 1f
                    val sy = h * (0.62f + t * 0.24f)
                    val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f)
                    drawLine(
                        color = rainBlue.copy(alpha = alpha),
                        start = Offset(w * (rx - t * 0.04f), sy),
                        end = Offset(w * (rx - t * 0.04f - 0.045f), sy + h * 0.11f),
                        strokeWidth = w * 0.052f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Cloudy / Overcast / Fog
            else -> {
                val backShift = -cloudShift * 0.85f
                drawCircle(cloudShade, radius = w * 0.18f, center = Offset(w * 0.62f + backShift, h * 0.41f))
                drawCircle(cloudShade, radius = w * 0.14f, center = Offset(w * 0.45f + backShift, h * 0.44f))
                drawCircle(cloudLight, radius = w * 0.19f, center = Offset(w * 0.31f + cloudShift, h * 0.56f))
                drawCircle(cloudLight, radius = w * 0.23f, center = Offset(w * 0.50f + cloudShift, h * 0.48f))
                drawCircle(cloudLight, radius = w * 0.17f, center = Offset(w * 0.69f + cloudShift, h * 0.58f))
                drawRoundRect(
                    cloudLight,
                    topLeft = Offset(w * 0.17f + cloudShift, h * 0.53f),
                    size = Size(w * 0.64f, h * 0.23f),
                    cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
                )
            }
        }
    }
}

/**
 * Clean, uncluttered rectangular Weather & Sea card for HomeScreen.
 * Shows Chétaïbi weather + sea basics with calm animated weather & moving ocean waves;
 * tapping opens full WeatherMarineScreen.
 */
@Composable
fun WeatherSeaHomeCard(
    weather: WeatherResponseDto?,
    loading: Boolean,
    s: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cur = weather?.current
    val marine = weather?.marine
    val advice = weather?.seaAdvice
    val bgColors = cardSkyGradient(cur?.weatherCode ?: 1, cur?.isDay ?: true)
    val statusDotColor = seaLevelColor(advice?.level ?: "safe")
    val statusShort = advice?.let {
        (if (s.isArabic) it.labelAr else it.labelFr).substringBefore("·").trim()
    } ?: if (s.isArabic) "تحديث مباشر" else "En direct"

    val inf = rememberInfiniteTransition(label = "cardWaves")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "cardWavePhase",
    )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .springClickable(scaleDown = 0.97f, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(bgColors)),
        ) {
            // Calm animated dual ocean waves along the bottom of the card
            val waveAmp = ((marine?.waveHeight ?: 0.5).coerceIn(0.2, 2.4) * 5.2).toFloat()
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
                        val y = h * 0.42f + sin((x / w) * 3.6f * PI + wavePhase).toFloat() * waveAmp
                        lineTo(x, y)
                        x += 14f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(p1, Color.White.copy(alpha = 0.13f))

                val p2 = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w + 14f) {
                        val y = h * 0.65f + sin((x / w) * 4.4f * PI - wavePhase * 1.15f).toFloat() * (waveAmp * 0.72f)
                        lineTo(x, y)
                        x += 14f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(p2, Color.White.copy(alpha = 0.20f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Top Row: Essential Temp & Condition + Animated Expressive Graphic
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (s.isArabic) "طقس وبحر شطايبي" else "Météo & mer · Chétaïbi",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFE0F6FA),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (weather != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${cur?.temperature?.roundToInt() ?: "—"}°",
                                        fontSize = 36.sp,
                                        lineHeight = 40.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = cardWmoText(cur?.weatherCode ?: 0, s.isArabic),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(statusDotColor),
                                        )
                                        Text(
                                            text = statusShort,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.92f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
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
                                    color = Color.White,
                                )
                                Text(
                                    text = if (s.isArabic) "جاري تحميل الطقس والبحر..." else "Chargement...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                )
                            }
                        } else {
                            Text(
                                text = if (s.isArabic) "اضغط لعرض حالة الطقس والبحر" else "Voir la météo et la mer",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                    ) {
                        AnimatedWeatherGraphic(
                            code = cur?.weatherCode ?: 1,
                            isDay = cur?.isDay ?: true,
                            modifier = Modifier.size(54.dp),
                        )
                    }
                }

                // Bottom Clean Rectangular Metrics Bar (Zero overlap, evenly spaced)
                Surface(
                    color = Color(0xFF041C26).copy(alpha = 0.28f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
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
                            label = if (s.isArabic) "الموج" else "Vagues",
                            value = marine?.waveHeight?.let { String.format(Locale.US, "%.1f m", it) } ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.20f)))
                        CompactSeaMetric(
                            icon = Icons.Default.Air,
                            label = if (s.isArabic) "الرياح" else "Vent",
                            value = cur?.windSpeed?.let { "${it.roundToInt()} km/h" } ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.20f)))
                        CompactSeaMetric(
                            icon = Icons.Default.Thermostat,
                            label = if (s.isArabic) "الماء" else "Eau",
                            value = marine?.seaSurfaceTemp?.let { String.format(Locale.US, "%.0f°", it) } ?: "—",
                            modifier = Modifier.weight(0.85f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSeaMetric(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF8CEEF7),
            modifier = Modifier.size(16.dp),
        )
        Column(
            modifier = Modifier.padding(start = 5.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                softWrap = false,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
