package dz.chetaibi.guide.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.R
import dz.chetaibi.guide.data.local.AnnouncementEntity
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.data.local.MunicipalityProfileEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.local.ThenAndNowEntity
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.components.AnnouncementKindIcon
import dz.chetaibi.guide.ui.components.AnnouncementPosterDialog
import dz.chetaibi.guide.ui.components.DuotoneBeachIcon
import dz.chetaibi.guide.ui.components.DuotoneCompareIcon
import dz.chetaibi.guide.ui.components.DuotoneEmergencyIcon
import dz.chetaibi.guide.ui.components.DuotoneMunicipalityIcon
import dz.chetaibi.guide.ui.components.DuotoneRouteIcon
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.ThenAndNowSlider
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.components.styleForAnnouncementKind
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.util.ChetaibiSeason
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HomeScreen(
    categories: List<CategoryEntity>,
    places: List<PlaceEntity>,
    events: List<EventEntity>,
    announcements: List<AnnouncementEntity>,
    seenAnnouncementIds: Set<String>,
    municipality: MunicipalityProfileEntity?,
    thenAndNow: List<ThenAndNowEntity>,
    weather: WeatherResponseDto?,
    weatherLoading: Boolean,
    favoriteIds: List<String>,
    serverApiBase: String,
    s: AppStrings,
    onSelectCategory: (String) -> Unit,
    onOpenExploreSearch: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenMap: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenMunicipality: (Int) -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenWeather: () -> Unit,
    onAnnouncementSeen: (String) -> Unit,
) {
    val palette = LocalChetaibiPalette.current
    val featured = remember(places) {
        val list = places.filter { it.isFeatured }
        if (list.isNotEmpty()) list else places.take(6)
    }
    val activeAnnouncements = remember(announcements) {
        announcements.filter {
            it.isPublished && it.imageUrl.isNotBlank() && ChetaibiSeason.isEventCurrentlyActive(it.startsAt, it.endsAt)
        }
    }
    val activeEvent = remember(events) {
        events.firstOrNull { ChetaibiSeason.isEventCurrentlyActive(it.startsAt, it.endsAt) }
            ?: events.firstOrNull { it.eventType == "heritage" }
    }
    val spotlightCompare = thenAndNow.firstOrNull()
    var posterIndex by remember { mutableStateOf<Int?>(null) }

    val inf = rememberInfiniteTransition(label = "homeOcean")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "homeWavePhase",
    )
    val pulseAlpha by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "livePulse",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Panoramic Modern Pop Rounded-Bottom Hero
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(Brush.linearGradient(palette.heroGradient)),
            ) {
                Image(
                    painter = painterResource(R.drawable.chetaibi_hero_baie),
                    contentDescription = s.appTitle,
                    contentScale = ContentScale.Crop,
                    alpha = 0.42f,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.heroGradient.first().copy(alpha = 0.72f),
                                    palette.heroGradient[1].copy(alpha = 0.32f),
                                    palette.heroGradient.last().copy(alpha = 0.65f),
                                )
                            )
                        ),
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .align(Alignment.BottomCenter),
                ) {
                    val w = size.width
                    val h = size.height
                    val wave1 = Path().apply {
                        moveTo(0f, h)
                        var x = 0f
                        while (x <= w + 16f) {
                            val y = h * 0.42f + sin((x / w) * 3.8f * PI + wavePhase).toFloat() * 7f
                            lineTo(x, y)
                            x += 16f
                        }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(wave1, Color.White.copy(alpha = 0.14f))
                    val wave2 = Path().apply {
                        moveTo(0f, h)
                        var x = 0f
                        while (x <= w + 16f) {
                            val y = h * 0.66f + sin((x / w) * 4.5f * PI - wavePhase * 1.15f).toFloat() * 5f
                            lineTo(x, y)
                            x += 16f
                        }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(wave2, Color.White.copy(alpha = 0.18f))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34D399).copy(alpha = pulseAlpha)),
                                )
                                Text(
                                    text = if (s.isArabic) "شطايبي · عنابة" else "Chétaïbi · Annaba",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                            }
                            Text(
                                text = if (s.isArabic) "اكتشف سحر الساحل" else "L’âme de la côte",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                            )
                        }

                        // Frosted mini weather pill shortcut
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                            modifier = Modifier.springClickable(onClick = onOpenWeather),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                WeatherCompositeIcon(
                                    code = weather?.current?.weatherCode ?: 1,
                                    isDay = weather?.current?.isDay ?: true,
                                    modifier = Modifier.size(24.dp),
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    }

                    // Floating White Glass Search Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.18f))
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .springClickable(scaleDown = 0.98f, onClick = onOpenExploreSearch)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (s.isArabic) "ابحث عن شاطئ، معلم، مصلحة بلدية..." else "Plage, lieu, service communal...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF516978),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // 2. Municipal Announcements Stories Strip (TAP -> PURE IMAGE ONLY!)
        if (activeAnnouncements.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = pulseAlpha)),
                            )
                            Text(
                                text = if (s.isArabic) "إعلانات البلدية" else "Avis communaux",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Text(
                            text = if (s.isArabic) "اضغط لعرض الإعلان" else "Voir l’affiche",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(activeAnnouncements, key = { _, a -> a.id }) { idx, ann ->
                            val seen = seenAnnouncementIds.contains(ann.id)
                            val st = styleForAnnouncementKind(ann.kind)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .width(74.dp)
                                    .springClickable(scaleDown = 0.92f) { posterIndex = idx },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (seen) Brush.linearGradient(listOf(Color(0xFFB6C6CF), Color(0xFF9FB2BD)))
                                                else Brush.linearGradient(st.ringGradient)
                                            )
                                            .padding(3.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.background)
                                                .padding(2.5.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(st.gradient)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AnnouncementKindIcon(
                                                kind = ann.kind,
                                                modifier = Modifier.size(28.dp),
                                            )
                                        }
                                    }
                                    if (!seen) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(st.badgeColor)
                                                .border(1.5.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(999.dp))
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = if (s.isArabic) "جديد" else "NEW",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Black,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (s.isArabic) ann.titleAr else ann.titleFr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (seen) FontWeight.Medium else FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    color = if (seen) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Dynamic Bento Grid (Weather Ocean + Live Map + Wide APC Portal)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Sea & Weather Live Tile
                    val marine = weather?.marine
                    val advice = weather?.seaAdvice
                    val isSwim = weather?.season?.isSwimmingSeason ?: ChetaibiSeason.isSwimmingSeasonNow()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(152.dp)
                            .shadow(10.dp, RoundedCornerShape(26.dp), ambientColor = palette.primary.copy(alpha = 0.25f))
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.linearGradient(palette.weatherGradient))
                            .springClickable(onClick = onOpenWeather),
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .align(Alignment.BottomCenter),
                        ) {
                            val w = size.width
                            val h = size.height
                            val p1 = Path().apply {
                                moveTo(0f, h)
                                var x = 0f
                                while (x <= w + 12f) {
                                    lineTo(x, h * 0.48f + sin((x / w) * 3.4f * PI + wavePhase).toFloat() * 8f)
                                    x += 12f
                                }
                                lineTo(w, h)
                                close()
                            }
                            drawPath(p1, Color.White.copy(alpha = 0.16f))
                            val p2 = Path().apply {
                                moveTo(0f, h)
                                var x = 0f
                                while (x <= w + 12f) {
                                    lineTo(x, h * 0.72f + sin((x / w) * 4.2f * PI - wavePhase * 1.2f).toFloat() * 6f)
                                    x += 12f
                                }
                                lineTo(w, h)
                                close()
                            }
                            drawPath(p2, Color.White.copy(alpha = 0.20f))
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = if (s.isArabic) "البحر الآن" else "Mer",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = marine?.waveHeight?.let { String.format(java.util.Locale.US, "%.1fm", it) } ?: "—",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = when {
                                        isSwim -> if (s.isArabic) "موسم الاصطياف" else "Saison balnéaire"
                                        else -> if (s.isArabic) "خارج موسم السباحة" else "Hors saison"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                )
                                Surface(
                                    color = when (advice?.level) {
                                        "dangerous" -> Color(0xFFEF4444)
                                        "caution" -> Color(0xFFF59E0B)
                                        else -> Color(0xFF10B981)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = when {
                                            advice != null -> {
                                                val lbl = if (s.isArabic) advice.labelAr else advice.labelFr
                                                lbl.substringBefore("·").trim()
                                            }
                                            weatherLoading -> if (s.isArabic) "جاري التحديث..." else "Mise à jour..."
                                            else -> if (s.isArabic) "توقعات البحر" else "Météo marine"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Live Interactive Map Tile
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(152.dp)
                            .shadow(10.dp, RoundedCornerShape(26.dp), ambientColor = palette.primary.copy(alpha = 0.25f))
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.linearGradient(palette.mapGradient))
                            .springClickable(onClick = onOpenMap),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val road = Path().apply {
                                moveTo(0f, h * 0.28f)
                                cubicTo(w * 0.35f, h * 0.14f, w * 0.6f, h * 0.42f, w, h * 0.24f)
                            }
                            drawPath(
                                road,
                                Color.White.copy(alpha = 0.32f),
                                style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                            )
                            val coast = Path().apply {
                                moveTo(w * 0.10f, h * 0.78f)
                                cubicTo(w * 0.45f, h * 0.52f, w * 0.72f, h * 0.66f, w * 0.94f, h * 0.54f)
                            }
                            drawPath(coast, Color.White.copy(alpha = 0.42f), style = Stroke(width = 4f, cap = StrokeCap.Round))
                            drawCircle(palette.accent.copy(alpha = 0.30f * pulseAlpha), radius = 26f, center = Offset(w * 0.30f, h * 0.34f))
                            drawCircle(palette.accent, radius = 11f, center = Offset(w * 0.30f, h * 0.34f))
                            drawCircle(palette.secondary, radius = 8f, center = Offset(w * 0.68f, h * 0.56f))
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.22f)),
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(
                                    text = if (s.isArabic) "خريطة حية" else "Carte live",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                )
                                Text(
                                    text = if (s.isArabic) "${places.size} موقع ومعلم" else "${places.size} lieux",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }

                // Wide Municipality & Memory Bento Spotlight
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClickable { onOpenMunicipality(0) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            palette.primary.copy(alpha = 0.16f),
                                            palette.secondary.copy(alpha = 0.22f),
                                        )
                                    )
                                ),
                        ) {
                            DuotoneMunicipalityIcon(
                                primary = palette.primary,
                                primaryDark = palette.primaryDark,
                                accent = palette.accent,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (s.isArabic) "بلدية شطايبي والذاكرة" else "Commune & Mémoire",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = if (s.isArabic) "الخدمات · الرؤساء · الخط الزمني · الأرشيف" else "Services · Présidents · Chronologie · Archives",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.primary),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // 4. Custom Duotone Quick Shortcuts Grid (4 equal squircle tiles)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickDuotoneTile(
                    label = if (s.isArabic) "شواطئ" else "Plages",
                    tintBg = palette.primary.copy(alpha = 0.13f),
                    onClick = { onSelectCategory("cat-beaches") },
                    modifier = Modifier.weight(1f),
                ) { DuotoneBeachIcon(palette.primary, palette.accent, Modifier.size(26.dp)) }

                QuickDuotoneTile(
                    label = if (s.isArabic) "طوارئ" else "Urgences",
                    tintBg = Color(0xFFEF4444).copy(alpha = 0.12f),
                    onClick = onOpenEmergency,
                    modifier = Modifier.weight(1f),
                ) { DuotoneEmergencyIcon(Modifier.size(26.dp)) }

                QuickDuotoneTile(
                    label = if (s.isArabic) "مقارنة" else "Hier/Auj.",
                    tintBg = palette.secondary.copy(alpha = 0.18f),
                    onClick = { onOpenMunicipality(3) },
                    modifier = Modifier.weight(1f),
                ) { DuotoneCompareIcon(palette.primary, palette.secondary, Modifier.size(26.dp)) }

                QuickDuotoneTile(
                    label = if (s.isArabic) "مسارات" else "Circuits",
                    tintBg = palette.emerald.copy(alpha = 0.13f),
                    onClick = onOpenRoutes,
                    modifier = Modifier.weight(1f),
                ) { DuotoneRouteIcon(palette.emerald, palette.accent, Modifier.size(26.dp)) }
            }
        }

        // 5. Full-Bleed Vibrant Discovery Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (s.isArabic) "لا تفوّت في شطايبي" else "Incontournables",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = if (s.isArabic) "عرض الكل" else "Tout voir",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primary,
                        modifier = Modifier.springClickable { onSelectCategory("all") },
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(featured, key = { it.id }) { place ->
                        val fav = favoriteIds.contains(place.id)
                        val rawName = if (s.isArabic) place.nameAr else place.nameFr
                        val isExcursion = place.id == "plc-cap-de-fer" || rawName.contains("رحلة مجاورة") || rawName.contains("Excursion", ignoreCase = true)
                        val cleanName = rawName.replace("(رحلة مجاورة)", "").replace("(Excursion)", "", ignoreCase = true).trim()
                        val cleanSummary = (if (s.isArabic) place.summaryAr else place.summaryFr).replace(" (Muharur)", "").replace("(Muharur)", "")

                        Box(
                            modifier = Modifier
                                .width(248.dp)
                                .height(228.dp)
                                .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.2f))
                                .clip(RoundedCornerShape(28.dp))
                                .springClickable(scaleDown = 0.96f) { onOpenPlace(place.id) },
                        ) {
                            PlaceMediaImage(
                                imageUrl = place.imageUrl,
                                fallbackKey = place.imageKey,
                                serverApiBase = serverApiBase,
                                contentDescription = cleanName,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.16f),
                                                Color.Transparent,
                                                Color(0xFF071A24).copy(alpha = 0.88f),
                                            )
                                        )
                                    ),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                                    .align(Alignment.TopCenter),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = if (isExcursion) palette.secondary else Color.White.copy(alpha = 0.24f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = if (isExcursion) {
                                            if (s.isArabic) "رحلة مجاورة" else "Excursion"
                                        } else {
                                            if (s.isArabic) "مميّز" else "Top"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isExcursion) Color(0xFF14213D) else Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.26f))
                                        .springClickable(scaleDown = 0.86f) { onToggleFavorite(place.id) },
                                ) {
                                    Icon(
                                        imageVector = if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = null,
                                        tint = if (fav) palette.accent else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = cleanName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = cleanSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Active Seasonal Notice Strip (strictly filtered by date)
        if (activeEvent != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.accent.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent),
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (s.isArabic) activeEvent.titleAr else activeEvent.titleFr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = if (s.isArabic) activeEvent.bodyAr else activeEvent.bodyFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // 7. Interactive "بين الأمس واليوم" Teaser
        if (spotlightCompare != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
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
                            Text(
                                text = if (s.isArabic) "بين الأمس واليوم" else "Hier & Aujourd’hui",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                            )
                            Surface(
                                color = palette.secondary.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.springClickable { onOpenMunicipality(3) },
                            ) {
                                Text(
                                    text = if (s.isArabic) "استعرض الكل" else "Voir tout",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        ThenAndNowSlider(
                            oldImageUrl = spotlightCompare.oldImageUrl,
                            newImageUrl = spotlightCompare.newImageUrl,
                            oldLabel = spotlightCompare.oldYearLabel,
                            newLabel = spotlightCompare.newYearLabel,
                            serverApiBase = serverApiBase,
                            isArabic = s.isArabic,
                            height = 178.dp,
                        )
                    }
                }
            }
        }
    }

    // Pure Image-Only Municipal Announcement Poster Fullscreen Modal
    posterIndex?.let { startIdx ->
        AnnouncementPosterDialog(
            announcements = activeAnnouncements,
            initialIndex = startIdx,
            serverApiBase = serverApiBase,
            onSeen = onAnnouncementSeen,
            onDismiss = { posterIndex = null },
        )
    }
}

@Composable
private fun QuickDuotoneTile(
    label: String,
    tintBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.springClickable(scaleDown = 0.93f, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tintBg),
            ) {
                iconContent()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
