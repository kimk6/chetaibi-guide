package dz.chetaibi.guide.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.data.remote.WeatherDailyDto
import dz.chetaibi.guide.data.remote.WeatherHourlyDto
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.components.AnimatedWeatherGraphic
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.i18n.AppStrings
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun wmoDescription(code: Int, isArabic: Boolean): String = when (code) {
    0 -> if (isArabic) "سماء صافية" else "Ciel dégagé"
    1 -> if (isArabic) "صافي غالباً" else "Peu nuageux"
    2 -> if (isArabic) "غائم جزئياً" else "Partiellement nuageux"
    3 -> if (isArabic) "غائم كلياً" else "Couvert"
    45, 48 -> if (isArabic) "ضباب ساحلي" else "Brouillard côtier"
    51, 53, 55 -> if (isArabic) "رذاذ خفيف" else "Bruine légère"
    61, 63, 65 -> if (isArabic) "أمطار" else "Pluie"
    80, 81, 82 -> if (isArabic) "زخات مطرية" else "Averses"
    95, 96, 99 -> if (isArabic) "عواصف رعدية" else "Orages"
    else -> if (isArabic) "أجواء معتدلة" else "Modéré"
}

private fun skyColors(code: Int, isDay: Boolean): List<Color> = when {
    !isDay -> listOf(Color(0xFF051321), Color(0xFF0C2A44), Color(0xFF144B63))
    code >= 95 -> listOf(Color(0xFF182633), Color(0xFF283F52), Color(0xFF3A5C70))
    code in 51..82 -> listOf(Color(0xFF1B3A4D), Color(0xFF2A5870), Color(0xFF3E7891))
    code in 3..48 -> listOf(Color(0xFF224658), Color(0xFF35697F), Color(0xFF528FA3))
    else -> listOf(Color(0xFF064A68), Color(0xFF0E7494), Color(0xFF22A0B8))
}

private fun adviceColor(level: String): Color = when (level) {
    "safe" -> Color(0xFF0F9D68)
    "caution" -> Color(0xFFD98A16)
    "rough" -> Color(0xFFD96428)
    else -> Color(0xFFDC2626)
}

private fun compassDir(deg: Double, isArabic: Boolean): String {
    val idx = (((deg % 360.0) + 360.0) % 360.0 / 45.0).roundToInt() % 8
    val ar = listOf("شمال", "شمال شرق", "شرق", "جنوب شرق", "جنوب", "جنوب غرب", "غرب", "شمال غرب")
    val fr = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
    return if (isArabic) ar[idx] else fr[idx]
}

private fun shortDayName(dateIso: String, index: Int, isArabic: Boolean): String {
    if (index == 0) return if (isArabic) "اليوم" else "Auj."
    return try {
        val parts = dateIso.split("-")
        val y = parts[0].toInt()
        val m = parts[1].toInt()
        val d = parts[2].toInt()
        val cal = Calendar.getInstance().apply { set(y, m - 1, d) }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (isArabic) {
            when (dow) {
                Calendar.SUNDAY -> "الأحد"
                Calendar.MONDAY -> "الاثنين"
                Calendar.TUESDAY -> "الثلاثاء"
                Calendar.WEDNESDAY -> "الأربعاء"
                Calendar.THURSDAY -> "الخميس"
                Calendar.FRIDAY -> "الجمعة"
                else -> "السبت"
            }
        } else {
            when (dow) {
                Calendar.SUNDAY -> "Dim."
                Calendar.MONDAY -> "Lun."
                Calendar.TUESDAY -> "Mar."
                Calendar.WEDNESDAY -> "Mer."
                Calendar.THURSDAY -> "Jeu."
                Calendar.FRIDAY -> "Ven."
                else -> "Sam."
            }
        }
    } catch (_: Exception) {
        dateIso.takeLast(5)
    }
}

private fun formatSpeed(kmh: Double, isArabic: Boolean): String =
    if (isArabic) "${kmh.roundToInt()} كم/س" else "${kmh.roundToInt()} km/h"

private fun formatMeters(m: Double, isArabic: Boolean): String =
    if (isArabic) "${String.format(Locale.US, "%.2f", m)} م" else "${String.format(Locale.US, "%.2f", m)} m"

private fun formatSeconds(s: Double, isArabic: Boolean): String =
    if (isArabic) "${String.format(Locale.US, "%.1f", s)} ث" else "${String.format(Locale.US, "%.1f", s)} s"

private fun extractTimeToken(text: String): String? =
    Regex("\\b([01]?\\d|2[0-3]):[0-5]\\d\\b").find(text)?.value

private fun uvLabel(uv: Double, isArabic: Boolean): Pair<String, Color> = when {
    uv >= 8.0 -> (if (isArabic) "شديد" else "Très élevé") to Color(0xFFDC2626)
    uv >= 6.0 -> (if (isArabic) "مرتفع" else "Élevé") to Color(0xFFEA580C)
    uv >= 3.0 -> (if (isArabic) "معتدل" else "Modéré") to Color(0xFFD97706)
    else -> (if (isArabic) "منخفض" else "Faible") to Color(0xFF0F9D68)
}

/**
 * Custom crisp composite weather illustration tuned for BOTH light cards and dark hero surfaces.
 */
@Composable
fun WeatherCompositeIcon(
    code: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    isLightCard: Boolean = false,
) {
    Canvas(
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
    ) {
        val w = size.width
        val h = size.height
        val sunColor = Color(0xFFF59E0B)
        val sunCore = Color(0xFFFFCA3A)
        val moonColor = if (isLightCard) Color(0xFFD9981A) else Color(0xFFFFE18A)
        val cloudLight = if (isLightCard) Color(0xFFEDF4F8) else Color(0xFFF5FAFC)
        val cloudShade = if (isLightCard) Color(0xFFBDD3DE) else Color(0xFFBBD2DC)
        val cloudOutline = if (isLightCard) Color(0xFF8FB4C4) else Color.Transparent
        val rainColor = if (isLightCard) Color(0xFF0284C7) else Color(0xFF56CCF2)

        when {
            code == 0 -> {
                if (isDay) {
                    drawCircle(sunColor.copy(alpha = 0.24f), radius = w * 0.45f, center = Offset(w * 0.5f, h * 0.5f))
                    drawCircle(sunCore, radius = w * 0.26f, center = Offset(w * 0.5f, h * 0.5f))
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0)
                        drawLine(
                            sunColor,
                            Offset(w * 0.5f + cos(a).toFloat() * w * 0.33f, h * 0.5f + sin(a).toFloat() * h * 0.33f),
                            Offset(w * 0.5f + cos(a).toFloat() * w * 0.43f, h * 0.5f + sin(a).toFloat() * h * 0.43f),
                            strokeWidth = w * 0.06f,
                            cap = StrokeCap.Round,
                        )
                    }
                } else {
                    drawCircle(moonColor, radius = w * 0.30f, center = Offset(w * 0.48f, h * 0.52f))
                    drawCircle(
                        Color.Transparent,
                        radius = w * 0.25f,
                        center = Offset(w * 0.62f, h * 0.42f),
                        blendMode = BlendMode.Clear,
                    )
                    drawCircle(sunCore, radius = w * 0.055f, center = Offset(w * 0.78f, h * 0.26f))
                    drawCircle(Color(0xFF60A5FA), radius = w * 0.04f, center = Offset(w * 0.22f, h * 0.30f))
                }
            }
            code in 1..2 -> {
                if (isDay) {
                    drawCircle(sunColor.copy(alpha = 0.25f), radius = w * 0.27f, center = Offset(w * 0.66f, h * 0.30f))
                    drawCircle(sunCore, radius = w * 0.17f, center = Offset(w * 0.66f, h * 0.30f))
                } else {
                    drawCircle(moonColor, radius = w * 0.19f, center = Offset(w * 0.68f, h * 0.27f))
                    drawCircle(
                        Color.Transparent,
                        radius = w * 0.15f,
                        center = Offset(w * 0.77f, h * 0.21f),
                        blendMode = BlendMode.Clear,
                    )
                }
                if (isLightCard) {
                    drawCircle(cloudShade, radius = w * 0.21f, center = Offset(w * 0.32f, h * 0.64f))
                    drawCircle(cloudShade, radius = w * 0.24f, center = Offset(w * 0.49f, h * 0.55f))
                    drawCircle(cloudShade, radius = w * 0.17f, center = Offset(w * 0.66f, h * 0.66f))
                    drawRoundRect(
                        cloudShade,
                        topLeft = Offset(w * 0.18f, h * 0.62f),
                        size = Size(w * 0.57f, h * 0.23f),
                        cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
                    )
                }
                drawCircle(cloudLight, radius = w * 0.19f, center = Offset(w * 0.32f, h * 0.64f))
                drawCircle(cloudLight, radius = w * 0.22f, center = Offset(w * 0.49f, h * 0.55f))
                drawCircle(cloudLight, radius = w * 0.15f, center = Offset(w * 0.66f, h * 0.66f))
                drawRoundRect(
                    cloudLight,
                    topLeft = Offset(w * 0.19f, h * 0.62f),
                    size = Size(w * 0.54f, h * 0.20f),
                    cornerRadius = CornerRadius(h * 0.10f, h * 0.10f),
                )
            }
            code >= 95 -> {
                drawCircle(cloudShade, radius = w * 0.21f, center = Offset(w * 0.32f, h * 0.43f))
                drawCircle(cloudShade, radius = w * 0.24f, center = Offset(w * 0.52f, h * 0.35f))
                drawCircle(cloudShade, radius = w * 0.18f, center = Offset(w * 0.70f, h * 0.45f))
                drawRoundRect(
                    cloudShade,
                    topLeft = Offset(w * 0.18f, h * 0.41f),
                    size = Size(w * 0.64f, h * 0.22f),
                    cornerRadius = CornerRadius(h * 0.11f, h * 0.11f),
                )
                val bolt = Path().apply {
                    moveTo(w * 0.52f, h * 0.58f)
                    lineTo(w * 0.41f, h * 0.76f)
                    lineTo(w * 0.51f, h * 0.76f)
                    lineTo(w * 0.45f, h * 0.95f)
                    lineTo(w * 0.63f, h * 0.71f)
                    lineTo(w * 0.52f, h * 0.71f)
                    close()
                }
                drawPath(bolt, sunCore)
            }
            code in 51..82 -> {
                drawCircle(cloudShade, radius = w * 0.21f, center = Offset(w * 0.32f, h * 0.43f))
                drawCircle(cloudShade, radius = w * 0.24f, center = Offset(w * 0.52f, h * 0.35f))
                drawCircle(cloudShade, radius = w * 0.18f, center = Offset(w * 0.70f, h * 0.45f))
                drawRoundRect(
                    cloudShade,
                    topLeft = Offset(w * 0.18f, h * 0.41f),
                    size = Size(w * 0.64f, h * 0.22f),
                    cornerRadius = CornerRadius(h * 0.11f, h * 0.11f),
                )
                drawCircle(cloudLight, radius = w * 0.18f, center = Offset(w * 0.32f, h * 0.42f))
                drawCircle(cloudLight, radius = w * 0.21f, center = Offset(w * 0.52f, h * 0.34f))
                drawCircle(cloudLight, radius = w * 0.15f, center = Offset(w * 0.70f, h * 0.44f))
                for (rx in listOf(0.32f, 0.50f, 0.68f)) {
                    drawLine(
                        rainColor,
                        Offset(w * rx, h * 0.69f),
                        Offset(w * (rx - 0.06f), h * 0.89f),
                        strokeWidth = w * 0.065f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            else -> {
                drawCircle(cloudShade, radius = w * 0.20f, center = Offset(w * 0.62f, h * 0.40f))
                if (isLightCard) {
                    drawCircle(cloudOutline.copy(alpha = 0.45f), radius = w * 0.22f, center = Offset(w * 0.34f, h * 0.55f), style = Stroke(w * 0.03f))
                }
                drawCircle(cloudShade, radius = w * 0.23f, center = Offset(w * 0.34f, h * 0.55f))
                drawCircle(cloudShade, radius = w * 0.26f, center = Offset(w * 0.52f, h * 0.46f))
                drawCircle(cloudShade, radius = w * 0.19f, center = Offset(w * 0.70f, h * 0.57f))
                drawRoundRect(
                    cloudShade,
                    topLeft = Offset(w * 0.19f, h * 0.53f),
                    size = Size(w * 0.64f, h * 0.24f),
                    cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
                )
                drawCircle(cloudLight, radius = w * 0.19f, center = Offset(w * 0.34f, h * 0.54f))
                drawCircle(cloudLight, radius = w * 0.22f, center = Offset(w * 0.52f, h * 0.45f))
                drawCircle(cloudLight, radius = w * 0.16f, center = Offset(w * 0.70f, h * 0.56f))
            }
        }
    }
}

/**
 * Compact flagship live Weather & Sea preview card (kept for compatibility).
 */
@Composable
fun WeatherSeaCompactCard(
    weather: WeatherResponseDto?,
    loading: Boolean,
    s: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cur = weather?.current
    val marine = weather?.marine
    val advice = weather?.seaAdvice
    val bgColors = skyColors(cur?.weatherCode ?: 1, cur?.isDay ?: true)
    val badgeCol = adviceColor(advice?.level ?: "safe")

    val inf = rememberInfiniteTransition(label = "miniWave")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "miniWavePhase",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .springClickable(scaleDown = 0.975f, pressAlpha = 0.96f, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(bgColors)),
    ) {
        val waveAmp = ((marine?.waveHeight ?: 0.6).coerceIn(0.2, 2.5) * 6.0).toFloat()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .align(Alignment.BottomCenter),
        ) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 16f) {
                    val y = h * 0.56f + sin((x / w) * 4.5f * PI + phase).toFloat() * waveAmp
                    lineTo(x, y)
                    x += 12f
                }
                lineTo(w, h)
                close()
            }
            drawPath(path, Color.White.copy(alpha = 0.14f))
        }

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (s.isArabic) "الطقس وحالة البحر · شطايبي" else "Météo & Mer · Chétaïbi",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD6F1F6),
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (weather != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${cur?.temperature?.roundToInt() ?: "--"}°",
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                            Column {
                                Text(
                                    text = wmoDescription(cur?.weatherCode ?: 0, s.isArabic),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (s.isArabic) "التفاصيل والتوقعات" else "Prévisions détaillées",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFC4E7EE),
                                )
                            }
                        }
                    } else if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    }
                }
                WeatherCompositeIcon(
                    code = cur?.weatherCode ?: 1,
                    isDay = cur?.isDay ?: true,
                    modifier = Modifier.size(44.dp),
                )
            }
            if (advice != null && (advice.labelAr.isNotBlank() || advice.labelFr.isNotBlank())) {
                Surface(color = badgeCol.copy(alpha = 0.92f), shape = RoundedCornerShape(999.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (s.isArabic) advice.labelAr else advice.labelFr,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full flagship Weather & Marine Screen strictly for Chétaïbi.
 * Features pinned atmospheric top bar (fixes status-bar bleed!), animated weather hero,
 * smart seasonal safety banner, smooth 24h scrub charts, directional compass with fixed RTL units,
 * untruncated marine bento metrics, rich high-contrast solar arc, and custom-illustrated 5-day forecast.
 */
@Composable
fun WeatherMarineScreen(
    weather: WeatherResponseDto?,
    loading: Boolean,
    s: AppStrings,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    var chartMode by remember { mutableIntStateOf(0) } // 0 Temp, 1 Waves, 2 Wind
    val cur = weather?.current
    val marine = weather?.marine
    val advice = weather?.seaAdvice
    val bgColors = skyColors(cur?.weatherCode ?: 1, cur?.isDay ?: true)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val fadeDistancePx = with(density) { 210.dp.toPx() }
    val headerScrollAlpha by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / fadeDistancePx).coerceIn(0f, 1f)
        }
    }

    val inf = rememberInfiniteTransition(label = "oceanAnim")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "oceanPhase",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Dynamic Animated Sky + Waves Hero
            item(key = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(bgColors)),
                ) {
                    // Subtle ambient sky glow
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (cur?.isDay == false) 0.08f else 0.16f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.34f),
                                radius = size.width * 0.65f,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.34f),
                            radius = size.width * 0.65f,
                        )
                    }

                    // Layered translucent ocean waves curving into bottom edge
                    val amp = ((marine?.waveHeight ?: 0.7).coerceIn(0.2, 2.6) * 7.5).toFloat()
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .align(Alignment.BottomCenter),
                    ) {
                        val w = size.width
                        val h = size.height
                        for (layer in 0..2) {
                            val speed = 1f + layer * 0.22f
                            val alpha = 0.09f + layer * 0.07f
                            val base = h * (0.34f + layer * 0.22f)
                            val p = Path().apply {
                                moveTo(0f, h)
                                var x = 0f
                                while (x <= w + 16f) {
                                    val y = base + sin((x / w) * (3.0f + layer * 0.7f) * PI + wavePhase * speed).toFloat() * (amp * (1f - layer * 0.22f))
                                    lineTo(x, y)
                                    x += 12f
                                }
                                lineTo(w, h)
                                close()
                            }
                            drawPath(p, Color.White.copy(alpha = alpha))
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 66.dp, bottom = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (weather != null) {
                            AnimatedWeatherGraphic(
                                code = cur?.weatherCode ?: 0,
                                isDay = cur?.isDay ?: true,
                                isLightCard = false,
                                modifier = Modifier.size(84.dp),
                            )

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${cur?.temperature?.roundToInt() ?: "--"}°",
                                    fontSize = 68.sp,
                                    lineHeight = 72.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                )
                            }

                            Text(
                                text = wmoDescription(cur?.weatherCode ?: 0, s.isArabic),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )

                            val today = weather.daily.firstOrNull()
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HeroMetaChip(
                                    label = if (s.isArabic) "الإحساس" else "Ressenti",
                                    value = "${cur?.apparentTemperature?.roundToInt() ?: "--"}°",
                                )
                                if (today?.tempMax != null) {
                                    HeroMetaChip(
                                        label = if (s.isArabic) "العظمى" else "Max",
                                        value = "↑${today.tempMax.roundToInt()}°",
                                    )
                                }
                                if (today?.tempMin != null) {
                                    HeroMetaChip(
                                        label = if (s.isArabic) "الصغرى" else "Min",
                                        value = "↓${today.tempMin.roundToInt()}°",
                                    )
                                }
                            }

                            // Crisp quick-glance glass strip (Wave · Wind · Sea temp)
                            Surface(
                                color = Color.Black.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HeroQuickStat(
                                        icon = Icons.Default.Waves,
                                        label = if (s.isArabic) "الموج" else "Vagues",
                                        value = marine?.waveHeight?.let {
                                            if (s.isArabic) "${String.format(Locale.US, "%.1f", it)} م"
                                            else "${String.format(Locale.US, "%.1f", it)} m"
                                        } ?: "—",
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.18f)))
                                    HeroQuickStat(
                                        icon = Icons.Default.Air,
                                        label = if (s.isArabic) "الرياح" else "Vent",
                                        value = cur?.windSpeed?.let { formatSpeed(it, s.isArabic) } ?: "—",
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.18f)))
                                    HeroQuickStat(
                                        icon = Icons.Default.Thermostat,
                                        label = if (s.isArabic) "الماء" else "Eau",
                                        value = marine?.seaSurfaceTemp?.let { "${it.roundToInt()}°" } ?: "—",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (loading) {
                                    CircularProgressIndicator(color = Color.White)
                                } else {
                                    Text(
                                        if (s.isArabic) "تعذر جلب الطقس حالياً — تحقق من الاتصال واضغط تحديث" else "Météo indisponible — vérifiez la connexion",
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (weather != null) {
                // Smart Seasonal Sea Safety & Boating Advisory Banner
                item(key = "advisory") {
                    val badgeCol = adviceColor(advice?.level ?: "safe")
                    val seasonLabel = if (s.isArabic) weather.season.labelAr else weather.season.labelFr
                    val bestWinRaw = if (s.isArabic) weather.bestWindowAr else weather.bestWindowFr
                    val calmTime = extractTimeToken(bestWinRaw)

                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) badgeCol.copy(alpha = 0.16f) else badgeCol.copy(alpha = 0.08f),
                        ),
                        border = BorderStroke(1.dp, badgeCol.copy(alpha = 0.36f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (seasonLabel.isNotBlank()) {
                                    Surface(
                                        color = if (weather.season.isSwimmingSeason) Color(0xFF0F9D68).copy(alpha = 0.16f) else Color(0xFF0C5E6E).copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = seasonLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (weather.season.isSwimmingSeason) Color(0xFF0F7A52) else MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(badgeCol),
                                ) {
                                    Icon(Icons.Default.Waves, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = if (s.isArabic) (advice?.labelAr ?: "") else (advice?.labelFr ?: ""),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Black,
                                    )
                                    Text(
                                        text = if (s.isArabic) (advice?.adviceAr ?: "") else (advice?.adviceFr ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 19.sp,
                                    )
                                }
                            }

                            weather.boatingAdvice?.let { boat ->
                                val boatCol = adviceColor(boat.level)
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.55f else 0.85f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.DirectionsBoat,
                                            contentDescription = null,
                                            tint = boatCol,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Text(
                                            text = if (s.isArabic) "الصيد والقوارب: ${boat.labelAr}" else "Pêche & bateaux : ${boat.labelFr}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            if (bestWinRaw.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.10f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (calmTime != null) {
                                                    if (s.isArabic) "أهدأ فترة متوقعة" else "Créneau le plus calme"
                                                } else bestWinRaw,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                            )
                                        }
                                        if (calmTime != null) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(999.dp),
                                            ) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Text(
                                                        text = calmTime,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Interactive 24-hour Scrub Chart
                if (weather.hourly.isNotEmpty()) {
                    item(key = "hourly") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        if (s.isArabic) "توقعات 24 ساعة" else "Prévisions 24h",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                    )
                                    Text(
                                        if (s.isArabic) "اسحب للاستعراض" else "Glisser pour lire",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val modes = if (s.isArabic) listOf("الحرارة", "الأمواج", "الرياح") else listOf("Temp.", "Vagues", "Vent")
                                    modes.forEachIndexed { idx, label ->
                                        val selected = chartMode == idx
                                        Surface(
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.springClickable(scaleDown = 0.93f, pressAlpha = 0.88f) {
                                                chartMode = idx
                                            },
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                                InteractiveHourlyChart(
                                    hourly = weather.hourly,
                                    mode = chartMode,
                                    isArabic = s.isArabic,
                                    isLightCard = !isDark,
                                )
                            }
                        }
                    }
                }

                // Wind & Swell Compass Card
                item(key = "compass") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            WindSwellCompass(
                                windDeg = cur?.windDirection ?: 0.0,
                                waveDeg = marine?.waveDirection,
                                windSpeed = cur?.windSpeed ?: 0.0,
                                isArabic = s.isArabic,
                                modifier = Modifier.size(136.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text(
                                    if (s.isArabic) "بوصلة الرياح والأمواج" else "Boussole vent & houle",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                )
                                LegendRow(
                                    dotColor = MaterialTheme.colorScheme.primary,
                                    label = if (s.isArabic) "الرياح" else "Vent",
                                    value = formatSpeed(cur?.windSpeed ?: 0.0, s.isArabic),
                                    extraTag = compassDir(cur?.windDirection ?: 0.0, s.isArabic),
                                )
                                LegendRow(
                                    dotColor = Color(0xFFEA580C),
                                    label = if (s.isArabic) "الهبّات" else "Rafales",
                                    value = formatSpeed(cur?.windGusts ?: 0.0, s.isArabic),
                                )
                                if (marine?.waveDirection != null) {
                                    LegendRow(
                                        dotColor = Color(0xFF0F9D68),
                                        label = if (s.isArabic) "اتجاه الموج" else "Houle",
                                        value = compassDir(marine.waveDirection, s.isArabic),
                                    )
                                }
                            }
                        }
                    }
                }

                // Marine & Atmospheric Bento Grid (Clean Arabic labels, zero truncation!)
                item(key = "metrics") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            if (s.isArabic) "مؤشرات البحر والجو" else "Mesures marines & météo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricTile(
                                icon = Icons.Default.Waves,
                                label = if (s.isArabic) "ارتفاع الأمواج" else "Hauteur vagues",
                                value = marine?.waveHeight?.let { formatMeters(it, s.isArabic) } ?: "—",
                                tint = Color(0xFF0C5E6E),
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                icon = Icons.Default.Thermostat,
                                label = if (s.isArabic) "حرارة البحر" else "Temp. de l’eau",
                                value = marine?.seaSurfaceTemp?.let { "${String.format(Locale.US, "%.1f", it)}°C" } ?: "—",
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricTile(
                                icon = Icons.Default.Schedule,
                                label = if (s.isArabic) "دورية الموج" else "Période vagues",
                                value = marine?.wavePeriod?.let { formatSeconds(it, s.isArabic) } ?: "—",
                                tint = Color(0xFF0F9D68),
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                icon = Icons.Default.Waves,
                                label = if (s.isArabic) "موجة العباب" else "Houle de fond",
                                value = marine?.swellWaveHeight?.let { formatMeters(it, s.isArabic) } ?: "—",
                                tint = Color(0xFFD96428),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricTile(
                                icon = Icons.Default.WaterDrop,
                                label = if (s.isArabic) "الرطوبة" else "Humidité",
                                value = "${cur?.humidity ?: "--"}%",
                                tint = Color(0xFF0EA5E9),
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                icon = Icons.Default.Compress,
                                label = if (s.isArabic) "الضغط الجوي" else "Pression",
                                value = cur?.pressure?.let { "${it.roundToInt()} hPa" } ?: "—",
                                tint = Color(0xFF526670),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Solar Arc (Sunrise -> Sunset)
                val today = weather.daily.firstOrNull()
                if (today?.sunrise != null && today.sunset != null) {
                    item(key = "solar") {
                        SolarArcCard(
                            sunrise = today.sunrise,
                            sunset = today.sunset,
                            currentTime = cur?.time ?: "",
                            isDay = cur?.isDay ?: true,
                            uvMax = today.uvMax,
                            isArabic = s.isArabic,
                            isDark = isDark,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                // 5-Day Forecast Card
                if (weather.daily.isNotEmpty()) {
                    item(key = "daily") {
                        DailyForecastCard(
                            daily = weather.daily,
                            isArabic = s.isArabic,
                            isDark = isDark,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                item(key = "footer") {
                    Text(
                        text = if (s.isArabic) "بيانات جوية وبحرية مخصصة لخليج شطايبي — راجع دائماً رايات الحراسة البحرية على الشاطئ." else "Données météo & marines locales pour Chétaïbi — respectez toujours les drapeaux de plage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }

        // Pinned Atmospheric Top Bar — smoothly becomes opaque when scrolling so ZERO content bleeds under clock/battery!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColors.first().copy(alpha = headerScrollAlpha * 0.96f))
                .statusBarsPadding()
                .height(58.dp)
                .padding(horizontal = 12.dp)
                .align(Alignment.TopCenter),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .springClickable(scaleDown = 0.88f, pressAlpha = 0.80f, onClick = onBack)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.22f * (1f - headerScrollAlpha * 0.45f))),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (s.isArabic) "رجوع" else "Retour",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.Center),
            ) {
                Text(
                    text = if (s.isArabic) "شطايبي · عنابة" else "Chétaïbi · Annaba",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
                Text(
                    text = if (headerScrollAlpha > 0.65f && cur?.temperature != null) {
                        "${cur.temperature.roundToInt()}° · ${wmoDescription(cur.weatherCode, s.isArabic)}"
                    } else {
                        if (s.isArabic) "الطقس وأحوال البحر" else "Météo & état de la mer"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD6F1F6),
                    maxLines = 1,
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(40.dp)
                    .springClickable(enabled = !loading, scaleDown = 0.88f, pressAlpha = 0.80f, onClick = onRefresh)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.22f * (1f - headerScrollAlpha * 0.45f))),
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = if (s.isArabic) "تحديث" else "Actualiser",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetaChip(label: String, value: String) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFD6F1F6))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(value, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun HeroQuickStat(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFCFF2FA), modifier = Modifier.size(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black,
            color = Color.White,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = Color(0xFFC7EBF3),
            maxLines = 1,
        )
    }
}

@Composable
private fun InteractiveHourlyChart(
    hourly: List<WeatherHourlyDto>,
    mode: Int,
    isArabic: Boolean,
    isLightCard: Boolean,
) {
    var selectedIdx by remember(mode, hourly.size) { mutableIntStateOf(0) }
    val values = hourly.map {
        when (mode) {
            1 -> it.waveHeight ?: 0.0
            2 -> it.windSpeed ?: 0.0
            else -> it.temperature ?: 0.0
        }
    }
    val lineColor = when (mode) {
        1 -> Color(0xFF0284C7)
        2 -> Color(0xFFD96428)
        else -> Color(0xFFF59E0B)
    }
    val sel = hourly.getOrNull(selectedIdx)
    val selVal = values.getOrNull(selectedIdx) ?: 0.0
    val selHour = sel?.time?.substringAfter("T")?.take(5) ?: "--:--"
    val selLabel = when (mode) {
        1 -> formatMeters(selVal, isArabic)
        2 -> formatSpeed(selVal, isArabic)
        else -> "${selVal.roundToInt()}°"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = lineColor.copy(alpha = if (isLightCard) 0.10f else 0.18f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WeatherCompositeIcon(
                        code = sel?.weatherCode ?: 0,
                        isDay = (selHour.take(2).toIntOrNull() ?: 12) in 7..18,
                        isLightCard = isLightCard,
                        modifier = Modifier.size(28.dp),
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(selHour, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                    }
                    Text(
                        wmoDescription(sel?.weatherCode ?: 0, isArabic),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = selLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = lineColor,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
            }
        }

        val minV = (values.minOrNull() ?: 0.0)
        val maxV = (values.maxOrNull() ?: 1.0)
        val span = (maxV - minV).takeIf { it > 0.05 } ?: 1.0
        val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(162.dp)
                    .pointerInput(hourly.size) {
                        detectTapGestures { offset ->
                            if (hourly.isEmpty() || size.width <= 0) return@detectTapGestures
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            selectedIdx = (frac * (hourly.size - 1)).roundToInt().coerceIn(0, hourly.size - 1)
                        }
                    }
                    .pointerInput(hourly.size) {
                        detectHorizontalDragGestures { change, _ ->
                            if (hourly.isEmpty() || size.width <= 0) return@detectHorizontalDragGestures
                            val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                            selectedIdx = (frac * (hourly.size - 1)).roundToInt().coerceIn(0, hourly.size - 1)
                        }
                    },
            ) {
                if (values.size < 2) return@Canvas
                val padX = 24f
                val padTop = 22f
                val padBot = 22f
                val usableW = size.width - padX * 2
                val usableH = size.height - padTop - padBot

                // Subtle dashed reference lines (max / mid / min)
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                for (f in listOf(0f, 0.5f, 1f)) {
                    val gy = padTop + usableH * f
                    drawLine(gridColor, Offset(padX, gy), Offset(size.width - padX, gy), strokeWidth = 1.5f, pathEffect = dash)
                }

                val pts = values.mapIndexed { idx, v ->
                    val x = padX + (idx.toFloat() / (values.size - 1)) * usableW
                    val y = padTop + usableH - (((v - minV) / span).toFloat() * usableH)
                    Offset(x, y)
                }

                // Smooth Catmull-Rom-inspired spline clamped within chart bounds
                val curve = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.size - 1) {
                        val p0 = pts[(i - 1).coerceAtLeast(0)]
                        val p1 = pts[i]
                        val p2 = pts[i + 1]
                        val p3 = pts[(i + 2).coerceAtMost(pts.lastIndex)]
                        val cp1x = p1.x + (p2.x - p0.x) / 6f
                        val cp1y = (p1.y + (p2.y - p0.y) / 6f).coerceIn(padTop - 4f, size.height - padBot + 4f)
                        val cp2x = p2.x - (p3.x - p1.x) / 6f
                        val cp2y = (p2.y - (p3.y - p1.y) / 6f).coerceIn(padTop - 4f, size.height - padBot + 4f)
                        cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                    }
                }

                val area = Path().apply {
                    addPath(curve)
                    lineTo(pts.last().x, size.height - padBot)
                    lineTo(pts.first().x, size.height - padBot)
                    close()
                }
                drawPath(
                    area,
                    Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.01f)),
                        startY = padTop,
                        endY = size.height - padBot,
                    ),
                )
                drawPath(
                    curve,
                    lineColor,
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                val sp = pts[selectedIdx.coerceIn(0, pts.lastIndex)]
                drawLine(
                    color = lineColor.copy(alpha = 0.45f),
                    start = Offset(sp.x, padTop),
                    end = Offset(sp.x, size.height - padBot),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                )
                drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 19f, center = sp)
                drawCircle(color = Color.White, radius = 9.5f, center = sp)
                drawCircle(color = lineColor, radius = 6.2f, center = sp)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(0, 6, 12, 18, hourly.lastIndex).distinct().forEach { idx ->
                    val label = hourly.getOrNull(idx)?.time?.substringAfter("T")?.take(5) ?: ""
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (idx == selectedIdx) lineColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (idx == selectedIdx) FontWeight.ExtraBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun WindSwellCompass(
    windDeg: Double,
    waveDeg: Double?,
    windSpeed: Double,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
) {
    val ringCol = MaterialTheme.colorScheme.outlineVariant
    val primaryCol = MaterialTheme.colorScheme.primary
    val swellCol = Color(0xFF0F9D68)
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 14f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(ringCol.copy(alpha = 0.28f), radius = r, center = center, style = Stroke(width = 2.5f))
            drawCircle(primaryCol.copy(alpha = 0.06f), radius = r - 12f, center = center)
            for (i in 0 until 24) {
                val a = Math.toRadians(i * 15.0)
                val inner = if (i % 6 == 0) r - 13f else r - 7f
                drawLine(
                    color = if (i % 6 == 0) primaryCol.copy(alpha = 0.85f) else ringCol.copy(alpha = 0.7f),
                    start = Offset(center.x + cos(a).toFloat() * inner, center.y + sin(a).toFloat() * inner),
                    end = Offset(center.x + cos(a).toFloat() * r, center.y + sin(a).toFloat() * r),
                    strokeWidth = if (i % 6 == 0) 3.5f else 1.5f,
                    cap = StrokeCap.Round,
                )
            }
            if (waveDeg != null) {
                val wr = Math.toRadians(waveDeg - 90.0)
                val tip = Offset(center.x + cos(wr).toFloat() * (r - 12f), center.y + sin(wr).toFloat() * (r - 12f))
                val perp = wr + PI / 2.0
                val base = Offset(center.x + cos(wr).toFloat() * (r - 24f), center.y + sin(wr).toFloat() * (r - 24f))
                val tri = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(base.x + cos(perp).toFloat() * 7f, base.y + sin(perp).toFloat() * 7f)
                    lineTo(base.x - cos(perp).toFloat() * 7f, base.y - sin(perp).toFloat() * 7f)
                    close()
                }
                drawLine(swellCol.copy(alpha = 0.55f), center, base, strokeWidth = 4f, cap = StrokeCap.Round)
                drawPath(tri, swellCol)
            }
            val rad = Math.toRadians(windDeg - 90.0)
            val tip = Offset(center.x + cos(rad).toFloat() * (r - 9f), center.y + sin(rad).toFloat() * (r - 9f))
            val base = Offset(center.x + cos(rad).toFloat() * (r - 23f), center.y + sin(rad).toFloat() * (r - 23f))
            val tail = Offset(center.x - cos(rad).toFloat() * (r * 0.45f), center.y - sin(rad).toFloat() * (r * 0.45f))
            val perp = rad + PI / 2.0
            val arrow = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(base.x + cos(perp).toFloat() * 8.5f, base.y + sin(perp).toFloat() * 8.5f)
                lineTo(base.x - cos(perp).toFloat() * 8.5f, base.y - sin(perp).toFloat() * 8.5f)
                close()
            }
            drawLine(primaryCol, tail, base, strokeWidth = 5f, cap = StrokeCap.Round)
            drawPath(arrow, primaryCol)
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text("${windSpeed.roundToInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
                Text(
                    if (isArabic) "كم/س" else "km/h",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Text(if (isArabic) "ش" else "N", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = primaryCol, modifier = Modifier.align(Alignment.TopCenter).padding(top = 0.dp))
        Text(if (isArabic) "ج" else "S", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 0.dp))
        Text(if (isArabic) "ق" else "E", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 1.dp))
        Text(if (isArabic) "غ" else "O", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterStart).padding(start = 1.dp))
    }
}

@Composable
private fun LegendRow(
    dotColor: Color,
    label: String,
    value: String,
    extraTag: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Black, maxLines = 1)
            if (!extraTag.isNullOrBlank()) {
                Text(
                    extraTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tint.copy(alpha = 0.14f)),
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SolarArcCard(
    sunrise: String,
    sunset: String,
    currentTime: String,
    isDay: Boolean,
    uvMax: Double?,
    isArabic: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    fun minutesOfDay(iso: String): Int {
        val t = iso.substringAfter("T", "00:00")
        val p = t.split(":")
        return (p.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (p.getOrNull(1)?.toIntOrNull() ?: 0)
    }
    val srMin = minutesOfDay(sunrise)
    val ssMin = minutesOfDay(sunset)
    val nowMin = minutesOfDay(currentTime)
    val dayLenMin = (ssMin - srMin).coerceAtLeast(1)
    val prog = ((nowMin - srMin).toFloat() / dayLenMin).coerceIn(0f, 1f)
    val dayHours = dayLenMin / 60
    val dayMins = dayLenMin % 60
    val daylightLabel = if (isArabic) "${dayHours}س ${dayMins}د" else "${dayHours}h ${dayMins}m"

    val amber = Color(0xFFF59E0B)
    val orange = Color(0xFFEA580C)
    val trackCol = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.72f)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(Icons.Default.WbTwilight, contentDescription = null, tint = orange, modifier = Modifier.size(21.dp))
                    Text(
                        if (isArabic) "الشروق والغروب" else "Soleil & UV",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                    )
                }
                if (uvMax != null) {
                    val (uvText, uvCol) = uvLabel(uvMax, isArabic)
                    Surface(color = uvCol.copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = if (isArabic) "UV ${uvMax.roundToInt()} · $uvText" else "UV ${uvMax.roundToInt()} · $uvText",
                            style = MaterialTheme.typography.labelSmall,
                            color = uvCol,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                    val left = 26f
                    val right = size.width - 26f
                    val baseY = size.height - 14f
                    val apexY = 12f
                    val spanX = right - left
                    val cx = left + spanX / 2f
                    val cy = apexY - 12f

                    // Horizon baseline
                    drawLine(trackCol, Offset(left - 8f, baseY), Offset(right + 8f, baseY), strokeWidth = 2.5f, cap = StrokeCap.Round)

                    // Full dashed track arc
                    val fullArc = Path().apply {
                        moveTo(left, baseY)
                        quadraticTo(cx, cy, right, baseY)
                    }
                    drawPath(
                        fullArc,
                        color = trackCol,
                        style = Stroke(width = 5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 9f), 0f)),
                    )

                    if (isDay && nowMin in srMin..ssMin) {
                        // Filled elapsed warm daylight arc sampled smoothly
                        val steps = 32
                        val endStep = (prog * steps).roundToInt().coerceIn(1, steps)
                        val elapsed = Path().apply {
                            moveTo(left, baseY)
                            for (i in 1..endStep) {
                                val t = i.toFloat() / steps
                                val mt = 1f - t
                                val x = mt * mt * left + 2 * mt * t * cx + t * t * right
                                val y = mt * mt * baseY + 2 * mt * t * cy + t * t * baseY
                                lineTo(x, y)
                            }
                        }
                        drawPath(
                            elapsed,
                            brush = Brush.horizontalGradient(listOf(amber, orange)),
                            style = Stroke(width = 6.5f, cap = StrokeCap.Round),
                        )
                        val t = prog
                        val mt = 1f - t
                        val sx = mt * mt * left + 2 * mt * t * cx + t * t * right
                        val sy = mt * mt * baseY + 2 * mt * t * cy + t * t * baseY
                        drawCircle(amber.copy(alpha = 0.28f), radius = 21f, center = Offset(sx, sy))
                        drawCircle(Color.White, radius = 11f, center = Offset(sx, sy))
                        drawCircle(orange, radius = 7.5f, center = Offset(sx, sy))
                    } else {
                        // Calm night state — soft moon badge above horizon midpoint
                        drawCircle(Color(0xFF334155).copy(alpha = 0.25f), radius = 16f, center = Offset(cx, baseY - 12f))
                        drawCircle(Color(0xFF94A3B8), radius = 7.5f, center = Offset(cx, baseY - 12f))
                    }

                    // Horizon endpoints
                    drawCircle(amber, radius = 5.5f, center = Offset(left, baseY))
                    drawCircle(orange, radius = 5.5f, center = Offset(right, baseY))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            if (isArabic) "الشروق" else "Lever",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            sunrise.substringAfter("T").take(5),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = if (isArabic) "طول النهار: $daylightLabel" else "Jour : $daylightLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (isArabic) "الغروب" else "Coucher",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            sunset.substringAfter("T").take(5),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(
    daily: List<WeatherDailyDto>,
    isArabic: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val gMin = daily.mapNotNull { it.tempMin }.minOrNull() ?: 0.0
    val gMax = daily.mapNotNull { it.tempMax }.maxOrNull() ?: 30.0
    val gSpan = (gMax - gMin).takeIf { it > 0.5 } ?: 1.0

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                if (isArabic) "توقعات الأيام القادمة" else "Prévisions prochains jours",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            daily.forEachIndexed { idx, d ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = shortDayName(d.date, idx, isArabic),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (idx == 0) FontWeight.Black else FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.width(62.dp),
                    )
                    WeatherCompositeIcon(
                        code = d.weatherCode,
                        isDay = true,
                        isLightCard = !isDark,
                        modifier = Modifier.size(30.dp),
                    )
                    Box(modifier = Modifier.width(42.dp), contentAlignment = Alignment.Center) {
                        if (d.precipProbabilityMax >= 10) {
                            Surface(
                                color = Color(0xFF0EA5E9).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    "${d.precipProbabilityMax}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFF0284C7),
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            "${d.tempMin?.roundToInt() ?: "--"}°",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(28.dp),
                        )
                        val fStart = (((d.tempMin ?: gMin) - gMin) / gSpan).toFloat().coerceIn(0f, 0.88f)
                        val fEnd = (((d.tempMax ?: gMax) - gMin) / gSpan).toFloat().coerceIn((fStart + 0.12f).coerceAtMost(1f), 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color(0xFF0EA5E9), Color(0xFFF59E0B), Color(0xFFEA580C)),
                                    ),
                                    start = Offset(size.width * fStart, size.height / 2f),
                                    end = Offset(size.width * fEnd, size.height / 2f),
                                    strokeWidth = size.height,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                        Text(
                            "${d.tempMax?.roundToInt() ?: "--"}°",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.width(28.dp),
                        )
                    }
                }
            }
        }
    }
}
