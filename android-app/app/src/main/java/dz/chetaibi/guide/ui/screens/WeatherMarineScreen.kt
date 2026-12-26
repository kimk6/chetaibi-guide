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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.data.remote.WeatherDailyDto
import dz.chetaibi.guide.data.remote.WeatherHourlyDto
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.SandGold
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
    else -> if (isArabic) "معتدل" else "Modéré"
}

private fun wmoIcon(code: Int, isDay: Boolean): ImageVector = when {
    code >= 95 -> Icons.Default.Thunderstorm
    code in 51..82 -> Icons.Default.Grain
    code in 3..48 -> Icons.Default.Cloud
    code in 1..2 -> if (isDay) Icons.Default.WbSunny else Icons.Default.NightsStay
    else -> if (isDay) Icons.Default.WbSunny else Icons.Default.NightsStay
}

private fun skyColors(code: Int, isDay: Boolean): List<Color> = when {
    !isDay -> listOf(Color(0xFF061626), Color(0xFF0E2D45), Color(0xFF15495C))
    code >= 95 || code in 61..82 -> listOf(Color(0xFF1E3242), Color(0xFF2B4B5F), Color(0xFF3E6A7D))
    code in 3..48 -> listOf(Color(0xFF274A59), Color(0xFF3B6E80), Color(0xFF5690A1))
    else -> listOf(Color(0xFF0B4F6C), Color(0xFF147D99), Color(0xFF2CA6B8))
}

private fun adviceColor(level: String): Color = when (level) {
    "safe" -> Color(0xFF1B9E6D)
    "caution" -> Color(0xFFE09F3E)
    "rough" -> Color(0xFFE07A38)
    else -> Color(0xFFD64545)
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
        val cal = java.util.Calendar.getInstance().apply { set(y, m - 1, d) }
        val dow = cal.get(java.util.Calendar.DAY_OF_WEEK)
        if (isArabic) {
            when (dow) {
                java.util.Calendar.SUNDAY -> "الأحد"
                java.util.Calendar.MONDAY -> "الاثنين"
                java.util.Calendar.TUESDAY -> "الثلاثاء"
                java.util.Calendar.WEDNESDAY -> "الأربعاء"
                java.util.Calendar.THURSDAY -> "الخميس"
                java.util.Calendar.FRIDAY -> "الجمعة"
                else -> "السبت"
            }
        } else {
            when (dow) {
                java.util.Calendar.SUNDAY -> "Dim."
                java.util.Calendar.MONDAY -> "Lun."
                java.util.Calendar.TUESDAY -> "Mar."
                java.util.Calendar.WEDNESDAY -> "Mer."
                java.util.Calendar.THURSDAY -> "Jeu."
                java.util.Calendar.FRIDAY -> "Ven."
                else -> "Sam."
            }
        }
    } catch (_: Exception) {
        dateIso.takeLast(5)
    }
}

/**
 * Custom crisp composite weather illustration (fixes Sun-only icon for partly cloudy).
 */
@Composable
fun WeatherCompositeIcon(
    code: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier.graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen),
    ) {
        val w = size.width
        val h = size.height
        val sunColor = Color(0xFFFFC857)
        val cloudLight = Color(0xFFF2F7F9)
        val cloudShade = Color(0xFFC8DCE2)
        val rainColor = Color(0xFF64D2FF)

        when {
            code == 0 -> {
                if (isDay) {
                    drawCircle(sunColor.copy(alpha = 0.25f), radius = w * 0.46f, center = Offset(w * 0.5f, h * 0.5f))
                    drawCircle(sunColor, radius = w * 0.28f, center = Offset(w * 0.5f, h * 0.5f))
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0)
                        drawLine(
                            sunColor,
                            Offset(w * 0.5f + cos(a).toFloat() * w * 0.34f, h * 0.5f + sin(a).toFloat() * h * 0.34f),
                            Offset(w * 0.5f + cos(a).toFloat() * w * 0.44f, h * 0.5f + sin(a).toFloat() * h * 0.44f),
                            strokeWidth = w * 0.06f,
                            cap = StrokeCap.Round,
                        )
                    }
                } else {
                    drawCircle(Color(0xFFEBF4F8), radius = w * 0.30f, center = Offset(w * 0.48f, h * 0.5f))
                    drawCircle(Color.Transparent, radius = w * 0.25f, center = Offset(w * 0.62f, h * 0.42f), blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                    drawCircle(sunColor, radius = w * 0.05f, center = Offset(w * 0.78f, h * 0.28f))
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.04f, center = Offset(w * 0.22f, h * 0.30f))
                }
            }
            code in 1..2 -> {
                // Sun/Moon perched clearly above fluffy cloud
                if (isDay) {
                    drawCircle(sunColor.copy(alpha = 0.28f), radius = w * 0.28f, center = Offset(w * 0.66f, h * 0.30f))
                    drawCircle(sunColor, radius = w * 0.18f, center = Offset(w * 0.66f, h * 0.30f))
                } else {
                    drawCircle(Color(0xFFFFDF8E), radius = w * 0.19f, center = Offset(w * 0.68f, h * 0.27f))
                    drawCircle(Color.Transparent, radius = w * 0.155f, center = Offset(w * 0.77f, h * 0.21f), blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                }
                drawCircle(cloudLight, radius = w * 0.20f, center = Offset(w * 0.32f, h * 0.64f))
                drawCircle(cloudLight, radius = w * 0.23f, center = Offset(w * 0.49f, h * 0.56f))
                drawCircle(cloudLight, radius = w * 0.16f, center = Offset(w * 0.66f, h * 0.66f))
                drawRoundRect(
                    cloudLight,
                    topLeft = Offset(w * 0.19f, h * 0.62f),
                    size = androidx.compose.ui.geometry.Size(w * 0.55f, h * 0.21f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.11f, h * 0.11f),
                )
            }
            code >= 95 -> {
                drawCircle(cloudShade, radius = w * 0.21f, center = Offset(w * 0.32f, h * 0.44f))
                drawCircle(cloudShade, radius = w * 0.24f, center = Offset(w * 0.52f, h * 0.36f))
                drawCircle(cloudShade, radius = w * 0.18f, center = Offset(w * 0.70f, h * 0.46f))
                drawRoundRect(
                    cloudShade,
                    topLeft = Offset(w * 0.18f, h * 0.42f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.22f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.11f, h * 0.11f),
                )
                val bolt = Path().apply {
                    moveTo(w * 0.52f, h * 0.60f)
                    lineTo(w * 0.42f, h * 0.78f)
                    lineTo(w * 0.52f, h * 0.78f)
                    lineTo(w * 0.46f, h * 0.96f)
                    lineTo(w * 0.62f, h * 0.73f)
                    lineTo(w * 0.51f, h * 0.73f)
                    close()
                }
                drawPath(bolt, sunColor)
            }
            code in 51..82 -> {
                drawCircle(cloudLight, radius = w * 0.21f, center = Offset(w * 0.32f, h * 0.44f))
                drawCircle(cloudLight, radius = w * 0.24f, center = Offset(w * 0.52f, h * 0.36f))
                drawCircle(cloudLight, radius = w * 0.18f, center = Offset(w * 0.70f, h * 0.46f))
                drawRoundRect(
                    cloudLight,
                    topLeft = Offset(w * 0.18f, h * 0.42f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.22f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.11f, h * 0.11f),
                )
                for (rx in listOf(0.32f, 0.50f, 0.68f)) {
                    drawLine(
                        rainColor,
                        Offset(w * rx, h * 0.70f),
                        Offset(w * (rx - 0.05f), h * 0.88f),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            else -> {
                drawCircle(cloudShade, radius = w * 0.20f, center = Offset(w * 0.62f, h * 0.42f))
                drawCircle(cloudLight, radius = w * 0.22f, center = Offset(w * 0.34f, h * 0.54f))
                drawCircle(cloudLight, radius = w * 0.25f, center = Offset(w * 0.52f, h * 0.46f))
                drawCircle(cloudLight, radius = w * 0.18f, center = Offset(w * 0.70f, h * 0.56f))
                drawRoundRect(
                    cloudLight,
                    topLeft = Offset(w * 0.20f, h * 0.52f),
                    size = androidx.compose.ui.geometry.Size(w * 0.62f, h * 0.24f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.12f, h * 0.12f),
                )
            }
        }
    }
}

/**
 * Compact flagship live Weather & Sea preview card for HomeScreen.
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
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(bgColors))
            .clickable(onClick = onClick),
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

            val path2 = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 16f) {
                    val y = h * 0.72f + sin((x / w) * 5.2f * PI - phase * 1.15f).toFloat() * (waveAmp * 0.7f)
                    lineTo(x, y)
                    x += 12f
                }
                lineTo(w, h)
                close()
            }
            drawPath(path2, Color.White.copy(alpha = 0.18f))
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
                                    text = if (s.isArabic) "توقعات البحر والجو ←" else "Prévisions détaillées →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFC4E7EE),
                                )
                            }
                        }
                    } else if (loading) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Text(
                                if (s.isArabic) "جاري تحميل أحوال الطقس والبحر..." else "Chargement météo & mer...",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        Text(
                            if (s.isArabic) "اتصل لعرض الطقس المباشر وحالة البحر" else "Connectez-vous pour la météo en direct",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    WeatherCompositeIcon(
                        code = cur?.weatherCode ?: 1,
                        isDay = cur?.isDay ?: true,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }

            if (weather != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiniStatPill(
                        icon = Icons.Default.Waves,
                        label = null,
                        value = marine?.waveHeight?.let { String.format(java.util.Locale.US, "%.1f m", it) } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    MiniStatPill(
                        icon = Icons.Default.Air,
                        label = null,
                        value = "${cur?.windSpeed?.roundToInt() ?: 0} km/h",
                        modifier = Modifier.weight(1f),
                    )
                    MiniStatPill(
                        icon = Icons.Default.Thermostat,
                        label = if (s.isArabic) "الماء" else "Eau",
                        value = marine?.seaSurfaceTemp?.let { String.format(java.util.Locale.US, "%.0f°", it) } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (advice != null && (advice.labelAr.isNotBlank() || advice.labelFr.isNotBlank())) {
                    Surface(
                        color = badgeCol.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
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
}

@Composable
private fun MiniStatPill(icon: ImageVector, label: String?, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFFE3F7FA), modifier = Modifier.size(14.dp))
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    color = Color(0xFFE3F7FA),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Full flagship Weather & Marine Screen strictly for Chétaïbi with animated waves,
 * interactive 24h touch-scrubbing charts, wind/swell compass, solar arc & 5-day forecast.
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

    val inf = rememberInfiniteTransition(label = "oceanAnim")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "oceanPhase",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Dynamic Animated Sky + Waves Hero
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(bgColors)),
            ) {
                val amp = ((marine?.waveHeight ?: 0.7).coerceIn(0.2, 2.8) * 9.0).toFloat()
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .align(Alignment.BottomCenter),
                ) {
                    val w = size.width
                    val h = size.height
                    for (layer in 0..2) {
                        val speed = 1f + layer * 0.25f
                        val alpha = 0.10f + layer * 0.08f
                        val base = h * (0.40f + layer * 0.20f)
                        val p = Path().apply {
                            moveTo(0f, h)
                            var x = 0f
                            while (x <= w + 16f) {
                                val y = base + sin((x / w) * (3.2f + layer) * PI + wavePhase * speed).toFloat() * (amp * (1f - layer * 0.2f))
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
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (s.isArabic) "شطايبي · عنابة" else "Chétaïbi · Annaba",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (s.isArabic) "الطقس وأحوال البحر المباشرة" else "Météo & état de la mer en direct",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD6F1F6),
                            )
                        }
                        IconButton(onClick = onRefresh, enabled = !loading) {
                            if (loading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                            }
                        }
                    }

                    if (weather != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            WeatherCompositeIcon(
                                code = cur?.weatherCode ?: 0,
                                isDay = cur?.isDay ?: true,
                                modifier = Modifier.size(68.dp),
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${cur?.temperature?.roundToInt() ?: "--"}°",
                                    fontSize = 68.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                            Text(
                                text = wmoDescription(cur?.weatherCode ?: 0, s.isArabic),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val today = weather.daily.firstOrNull()
                            Text(
                                text = buildString {
                                    if (s.isArabic) append("الإحساس ${cur?.apparentTemperature?.roundToInt() ?: "--"}°")
                                    else append("Ressenti ${cur?.apparentTemperature?.roundToInt() ?: "--"}°")
                                    if (today?.tempMax != null && today.tempMin != null) {
                                        append("  ·  ↑${today.tempMax.roundToInt()}°  ↓${today.tempMin.roundToInt()}°")
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD9F3F7),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 42.dp),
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
            // Smart Seasonal Sea Safety & Boating Advisory Banner (June 2 – Sep 30 aware)
            item {
                val badgeCol = adviceColor(advice?.level ?: "safe")
                val seasonLabel = if (s.isArabic) weather.season.labelAr else weather.season.labelFr
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = badgeCol.copy(alpha = 0.14f)),
                    border = BorderStroke(1.5.dp, badgeCol.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (seasonLabel.isNotBlank()) {
                            Surface(
                                color = if (weather.season.isSwimmingSeason) Color(0xFF1B9E6D).copy(alpha = 0.18f) else Color(0xFF0C5E6E).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = seasonLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (weather.season.isSwimmingSeason) Color(0xFF127A54) else Color(0xFF0C5E6E),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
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
                                    .clip(CircleShape)
                                    .background(badgeCol),
                            ) {
                                Icon(Icons.Default.Waves, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = if (s.isArabic) (advice?.labelAr ?: "") else (advice?.labelFr ?: ""),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (s.isArabic) (advice?.adviceAr ?: "") else (advice?.adviceFr ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        weather.boatingAdvice?.let { boat ->
                            val boatCol = adviceColor(boat.level)
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(boatCol))
                                    Text(
                                        text = if (s.isArabic) "الصيد والقوارب: ${boat.labelAr}" else "Pêche & bateaux : ${boat.labelFr}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        val bestWin = if (s.isArabic) weather.bestWindowAr else weather.bestWindowFr
                        if (bestWin.isNotBlank()) {
                            Text(
                                text = "★ $bestWin",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Interactive 24-hour Scrub Chart
            if (weather.hourly.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (s.isArabic) "توقعات 24 ساعة التفاعلية" else "Prévisions 24h interactives",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    if (s.isArabic) "المس أو اسحب" else "Toucher/glisser",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val modes = if (s.isArabic) listOf("الحرارة", "الأمواج", "الرياح") else listOf("Temp.", "Vagues", "Vent")
                                modes.forEachIndexed { idx, label ->
                                    val selected = chartMode == idx
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.clickable { chartMode = idx },
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                            InteractiveHourlyChart(
                                hourly = weather.hourly,
                                mode = chartMode,
                                isArabic = s.isArabic,
                            )
                        }
                    }
                }
            }

            // Wind & Swell Compass Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                            modifier = Modifier.size(134.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (s.isArabic) "بوصلة الرياح والأمواج" else "Boussole vent & houle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            LegendRow(
                                dotColor = Color(0xFF0C5E6E),
                                label = if (s.isArabic) "الرياح" else "Vent",
                                value = "${cur?.windSpeed?.roundToInt() ?: 0} km/h · ${compassDir(cur?.windDirection ?: 0.0, s.isArabic)}",
                            )
                            LegendRow(
                                dotColor = Color(0xFFE07A38),
                                label = if (s.isArabic) "الهبّات" else "Rafales",
                                value = "${cur?.windGusts?.roundToInt() ?: 0} km/h",
                            )
                            if (marine?.waveDirection != null) {
                                LegendRow(
                                    dotColor = Color(0xFF1B9E6D),
                                    label = if (s.isArabic) "اتجاه الموج" else "Houle",
                                    value = compassDir(marine.waveDirection, s.isArabic),
                                )
                            }
                        }
                    }
                }
            }

            // Marine & Atmospheric Bento Grid
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        if (s.isArabic) "مؤشرات البحر والجو الدقيقة" else "Mesures marines & atmosphériques",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricTile(
                            Icons.Default.Waves,
                            if (s.isArabic) "ارتفاع الأمواج" else "Hauteur vagues",
                            marine?.waveHeight?.let { String.format(java.util.Locale.US, "%.2f m", it) } ?: "—",
                            Color(0xFF0C5E6E),
                            Modifier.weight(1f),
                        )
                        MetricTile(
                            Icons.Default.Thermostat,
                            if (s.isArabic) "حرارة البحر" else "Temp. de l’eau",
                            marine?.seaSurfaceTemp?.let { String.format(java.util.Locale.US, "%.1f °C", it) } ?: "—",
                            Color(0xFF1B8C9C),
                            Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricTile(
                            Icons.Default.Waves,
                            if (s.isArabic) "دورية الموج" else "Période vagues",
                            marine?.wavePeriod?.let { String.format(java.util.Locale.US, "%.1f s", it) } ?: "—",
                            Color(0xFF2D6A4F),
                            Modifier.weight(1f),
                        )
                        MetricTile(
                            Icons.Default.Waves,
                            if (s.isArabic) "موجة العباب (Swell)" else "Houle de fond",
                            marine?.swellWaveHeight?.let { String.format(java.util.Locale.US, "%.2f m", it) } ?: "—",
                            Color(0xFFC85A32),
                            Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricTile(
                            Icons.Default.WaterDrop,
                            if (s.isArabic) "الرطوبة" else "Humidité",
                            "${cur?.humidity ?: "--"}%",
                            Color(0xFF1B8C9C),
                            Modifier.weight(1f),
                        )
                        MetricTile(
                            Icons.Default.Compress,
                            if (s.isArabic) "الضغط الجوي" else "Pression",
                            cur?.pressure?.let { "${it.roundToInt()} hPa" } ?: "—",
                            Color(0xFF4A6168),
                            Modifier.weight(1f),
                        )
                    }
                }
            }

            // Solar Arc (Sunrise -> Sunset)
            val today = weather.daily.firstOrNull()
            if (today?.sunrise != null && today.sunset != null) {
                item {
                    SolarArcCard(
                        sunrise = today.sunrise,
                        sunset = today.sunset,
                        currentTime = cur?.time ?: "",
                        uvMax = today.uvMax,
                        isArabic = s.isArabic,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // 5-Day Forecast Card
            if (weather.daily.isNotEmpty()) {
                item {
                    DailyForecastCard(
                        daily = weather.daily,
                        isArabic = s.isArabic,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // Clean public footer (no API URLs or dev notes)
            item {
                Text(
                    text = if (s.isArabic) "بيانات جوية وبحرية مخصصة لخليج شطايبي — راجع دائماً رايات الحراسة البحرية على الشاطئ." else "Données météo & marines locales pour Chétaïbi — respectez toujours les drapeaux de plage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun InteractiveHourlyChart(
    hourly: List<WeatherHourlyDto>,
    mode: Int,
    isArabic: Boolean,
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
        1 -> Color(0xFF1B8C9C)
        2 -> Color(0xFFC85A32)
        else -> Color(0xFFD99535)
    }
    val unit = when (mode) {
        1 -> "m"
        2 -> "km/h"
        else -> "°"
    }
    val sel = hourly.getOrNull(selectedIdx)
    val selVal = values.getOrNull(selectedIdx) ?: 0.0
    val selHour = sel?.time?.substringAfter("T")?.take(5) ?: "--:--"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Tooltip readout bar
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(12.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(wmoIcon(sel?.weatherCode ?: 0, true), contentDescription = null, tint = lineColor, modifier = Modifier.size(18.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(selHour, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        wmoDescription(sel?.weatherCode ?: 0, isArabic),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = if (mode == 1) String.format(java.util.Locale.US, "%.2f %s", selVal, unit) else "${selVal.roundToInt()} $unit",
                        style = MaterialTheme.typography.titleMedium,
                        color = lineColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        val minV = (values.minOrNull() ?: 0.0)
        val maxV = (values.maxOrNull() ?: 1.0)
        val span = (maxV - minV).takeIf { it > 0.05 } ?: 1.0

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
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
                val padX = 12f
                val padTop = 20f
                val padBot = 20f
                val usableW = size.width - padX * 2
                val usableH = size.height - padTop - padBot

                val pts = values.mapIndexed { idx, v ->
                    val x = padX + (idx.toFloat() / (values.size - 1)) * usableW
                    val y = padTop + usableH - (((v - minV) / span).toFloat() * usableH)
                    Offset(x, y)
                }

                val curve = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.size - 1) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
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
                        listOf(lineColor.copy(alpha = 0.34f), lineColor.copy(alpha = 0.02f)),
                        startY = padTop,
                        endY = size.height - padBot,
                    ),
                )
                drawPath(curve, lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))

                val sp = pts[selectedIdx.coerceIn(0, pts.lastIndex)]
                drawLine(
                    color = lineColor.copy(alpha = 0.55f),
                    start = Offset(sp.x, padTop),
                    end = Offset(sp.x, size.height - padBot),
                    strokeWidth = 2.5f,
                )
                drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 18f, center = sp)
                drawCircle(color = Color.White, radius = 9f, center = sp)
                drawCircle(color = lineColor, radius = 6f, center = sp)
            }

            // Hour tick labels
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(0, 6, 12, 18, hourly.lastIndex).distinct().forEach { idx ->
                    val label = hourly.getOrNull(idx)?.time?.substringAfter("T")?.take(5) ?: ""
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 10f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(ringCol.copy(alpha = 0.45f), radius = r, center = center, style = Stroke(width = 3f))
            for (i in 0 until 24) {
                val a = Math.toRadians(i * 15.0)
                val inner = if (i % 6 == 0) r - 14f else r - 8f
                drawLine(
                    color = if (i % 6 == 0) primaryCol else ringCol,
                    start = Offset(center.x + cos(a).toFloat() * inner, center.y + sin(a).toFloat() * inner),
                    end = Offset(center.x + cos(a).toFloat() * r, center.y + sin(a).toFloat() * r),
                    strokeWidth = if (i % 6 == 0) 3.5f else 1.8f,
                )
            }
            // Secondary swell/wave direction arrow
            if (waveDeg != null) {
                val wr = Math.toRadians(waveDeg - 90.0)
                val tip = Offset(center.x + cos(wr).toFloat() * (r - 12f), center.y + sin(wr).toFloat() * (r - 12f))
                drawLine(Color(0xFF1B9E6D).copy(alpha = 0.7f), center, tip, strokeWidth = 5f, cap = StrokeCap.Round)
                drawCircle(Color(0xFF1B9E6D), radius = 7f, center = tip)
            }
            // Primary wind arrow
            val rad = Math.toRadians(windDeg - 90.0)
            val tip = Offset(center.x + cos(rad).toFloat() * (r - 10f), center.y + sin(rad).toFloat() * (r - 10f))
            val tail = Offset(center.x - cos(rad).toFloat() * (r * 0.48f), center.y - sin(rad).toFloat() * (r * 0.48f))
            drawLine(primaryCol, tail, tip, strokeWidth = 6f, cap = StrokeCap.Round)
            drawCircle(primaryCol, radius = 9f, center = tip)
        }
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text("${windSpeed.roundToInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(if (isArabic) "كم/س" else "km/h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(if (isArabic) "ش" else "N", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp))
        Text(if (isArabic) "ج" else "S", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
        Text(if (isArabic) "ق" else "E", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 3.dp))
        Text(if (isArabic) "غ" else "O", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterStart).padding(start = 3.dp))
    }
}

@Composable
private fun LegendRow(dotColor: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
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
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(30.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SolarArcCard(
    sunrise: String,
    sunset: String,
    currentTime: String,
    uvMax: Double?,
    isArabic: Boolean,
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
    val prog = ((nowMin - srMin).toFloat() / (ssMin - srMin).coerceAtLeast(1)).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.WbTwilight, contentDescription = null, tint = SandGold)
                    Text(if (isArabic) "الشروق والغروب" else "Soleil & UV", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (uvMax != null) {
                    Surface(color = SandGold.copy(alpha = 0.22f), shape = RoundedCornerShape(999.dp)) {
                        Text(
                            if (isArabic) "الأشعة فوق البنفسجية: ${uvMax.roundToInt()}" else "Indice UV : ${uvMax.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Canvas(modifier = Modifier.fillMaxWidth().height(76.dp)) {
                    val left = 24f
                    val right = size.width - 24f
                    val baseY = size.height - 14f
                    val apexY = 12f
                    val spanX = right - left

                    drawLine(Color.Gray.copy(alpha = 0.25f), Offset(left, baseY), Offset(right, baseY), strokeWidth = 3f)
                    val arc = Path().apply {
                        moveTo(left, baseY)
                        quadraticTo(left + spanX / 2f, apexY - 12f, right, baseY)
                    }
                    drawPath(arc, SandGold.copy(alpha = 0.45f), style = Stroke(width = 5f, cap = StrokeCap.Round))

                    // Current sun point on quadratic bezier
                    val t = prog
                    val mt = 1f - t
                    val cx = left + spanX / 2f
                    val cy = apexY - 12f
                    val sx = mt * mt * left + 2 * mt * t * cx + t * t * right
                    val sy = mt * mt * baseY + 2 * mt * t * cy + t * t * baseY
                    drawCircle(SandGold.copy(alpha = 0.3f), radius = 18f, center = Offset(sx, sy))
                    drawCircle(SandGold, radius = 9f, center = Offset(sx, sy))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("↗ ${sunrise.substringAfter("T").take(5)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text("↘ ${sunset.substringAfter("T").take(5)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(
    daily: List<WeatherDailyDto>,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
) {
    val gMin = daily.mapNotNull { it.tempMin }.minOrNull() ?: 0.0
    val gMax = daily.mapNotNull { it.tempMax }.maxOrNull() ?: 30.0
    val gSpan = (gMax - gMin).takeIf { it > 0.5 } ?: 1.0

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (isArabic) "توقعات 5 أيام القادمة" else "Prévisions sur 5 jours",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            daily.forEachIndexed { idx, d ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = shortDayName(d.date, idx, isArabic),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.width(64.dp),
                    )
                    Icon(wmoIcon(d.weatherCode, true), contentDescription = null, tint = SandGold, modifier = Modifier.size(20.dp))
                    if (d.precipProbabilityMax > 0) {
                        Text(
                            "${d.precipProbabilityMax}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF1B8C9C),
                            modifier = Modifier.width(30.dp),
                        )
                    } else {
                        Spacer(Modifier.width(30.dp))
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text("${d.tempMin?.roundToInt() ?: "--"}°", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
                        val fStart = (((d.tempMin ?: gMin) - gMin) / gSpan).toFloat().coerceIn(0f, 0.92f)
                        val fEnd = (((d.tempMax ?: gMax) - gMin) / gSpan).toFloat().coerceIn((fStart + 0.08f).coerceAtMost(1f), 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLine(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF1B8C9C), SandGold, Color(0xFFC85A32))),
                                    start = Offset(size.width * fStart, size.height / 2f),
                                    end = Offset(size.width * fEnd, size.height / 2f),
                                    strokeWidth = size.height,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                        Text("${d.tempMax?.roundToInt() ?: "--"}°", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                    }
                }
            }
        }
    }
}
