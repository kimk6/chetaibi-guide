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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import dz.chetaibi.guide.ui.components.DuotoneRouteIcon
import dz.chetaibi.guide.ui.components.EventCustomIcon
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.ThenAndNowSlider
import dz.chetaibi.guide.ui.components.WeatherSeaHomeCard
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.components.styleForAnnouncementKind
import dz.chetaibi.guide.ui.components.styleForEventType
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.util.ChetaibiSeason
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private val BEACH_ONLY_DRAWABLE_KEYS = setOf("chetaibi_hero_baie", "chetaibi_sables_dor")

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
    heroBeachSeed: Int,
    typewriterDone: Boolean,
    onTypewriterDone: () -> Unit,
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val featured = remember(places) {
        val list = places.filter { it.isFeatured }
        if (list.isNotEmpty()) list else places.take(6)
    }

    // Strictly beaches ONLY for the random Hero background (never harbor/heritage/lighthouse)
    val heroBeachCandidates = remember(places) {
        val list = mutableListOf<Pair<String, String>>()
        places
            .filter { it.categoryId == "cat-beaches" && it.imageUrl.isNotBlank() }
            .forEach { p ->
                val safeFallback = if (p.imageKey in BEACH_ONLY_DRAWABLE_KEYS) p.imageKey else "chetaibi_hero_baie"
                list.add(p.imageUrl.trim() to safeFallback)
            }
        list.add("" to "chetaibi_hero_baie")
        list.add("" to "chetaibi_sables_dor")
        list.distinct()
    }
    val chosenHeroBeach = remember(heroBeachCandidates, heroBeachSeed) {
        val idx = ((heroBeachSeed % heroBeachCandidates.size) + heroBeachCandidates.size) % heroBeachCandidates.size
        heroBeachCandidates[idx]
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

    // Centered Hero typewriter strings
    val heroTitle = if (s.isArabic) "اكتشف شطايبي" else "Découvrez Chétaïbi"
    val heroSubtitle = if (s.isArabic) {
        "جوهرة الساحل الشرقي الجزائري. حيث تمتزج الطبيعة بالتاريخ"
    } else {
        "La perle du littoral est algérien, où nature et histoire se rencontrent"
    }

    var typedTitleLen by remember(heroTitle, typewriterDone) {
        mutableIntStateOf(if (typewriterDone) heroTitle.length else 0)
    }
    var typedSubLen by remember(heroSubtitle, typewriterDone) {
        mutableIntStateOf(if (typewriterDone) heroSubtitle.length else 0)
    }

    LaunchedEffect(heroTitle, heroSubtitle, typewriterDone) {
        if (!typewriterDone) {
            typedTitleLen = 0
            typedSubLen = 0
            delay(180)
            for (i in 1..heroTitle.length) {
                typedTitleLen = i
                delay(48)
            }
            delay(200)
            for (j in 1..heroSubtitle.length) {
                typedSubLen = j
                delay(24)
            }
            delay(320)
            onTypewriterDone()
        }
    }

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
    val cursorAlpha by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse),
        label = "typeCursor",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Clean Centered Random-Beach Hero (zero badges, zero weather inside)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(292.dp)
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(Brush.linearGradient(palette.heroGradient)),
            ) {
                PlaceMediaImage(
                    imageUrl = chosenHeroBeach.first,
                    fallbackKey = chosenHeroBeach.second,
                    serverApiBase = serverApiBase,
                    contentDescription = heroTitle,
                    modifier = Modifier.fillMaxSize(),
                )
                // Clean translucent scrim so centered text stays sharp on any beach photo
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF041D28).copy(alpha = 0.56f),
                                    Color(0xFF041D28).copy(alpha = 0.40f),
                                    Color(0xFF041D28).copy(alpha = 0.68f),
                                )
                            )
                        ),
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .align(Alignment.BottomCenter),
                ) {
                    val w = size.width
                    val h = size.height
                    val wave1 = Path().apply {
                        moveTo(0f, h)
                        var x = 0f
                        while (x <= w + 16f) {
                            val y = h * 0.48f + sin((x / w) * 3.8f * PI + wavePhase).toFloat() * 5.5f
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
                            val y = h * 0.72f + sin((x / w) * 4.5f * PI - wavePhase * 1.15f).toFloat() * 4.0f
                            lineTo(x, y)
                            x += 16f
                        }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(wave2, Color.White.copy(alpha = 0.22f))
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Centered minimalist typewriter title + light subtitle
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val typingTitle = !typewriterDone && typedTitleLen < heroTitle.length
                        val typingSub = !typewriterDone && typedTitleLen >= heroTitle.length && typedSubLen < heroSubtitle.length

                        // Measure full title invisibly to prevent layout jump while typing
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = heroTitle,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 31.sp,
                                    lineHeight = 38.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.alpha(0f),
                            )
                            Text(
                                text = buildString {
                                    append(heroTitle.take(typedTitleLen))
                                    if (typingTitle && cursorAlpha > 0.45f) append("|")
                                },
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 31.sp,
                                    lineHeight = 38.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }

                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            Text(
                                text = heroSubtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Light,
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier.alpha(0f),
                            )
                            Text(
                                text = buildString {
                                    append(heroSubtitle.take(typedSubLen))
                                    if (typingSub && cursorAlpha > 0.45f) append("|")
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Light,
                                ),
                                color = Color.White.copy(alpha = 0.94f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }

                    // Clean floating white search pill along bottom edge of Hero
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.2f))
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .springClickable(scaleDown = 0.98f, onClick = onOpenExploreSearch)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                text = if (s.isArabic) "ابحث عن شاطئ أو معلم أو خدمة" else "Plage, lieu, service...",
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
                                    maxLines = 2,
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

        // 3. Rectangular Live Weather & Sea Card (calm animated graphic & waves, tap -> full WeatherMarineScreen)
        item {
            WeatherSeaHomeCard(
                weather = weather,
                loading = weatherLoading,
                s = s,
                onClick = onOpenWeather,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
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
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Calm Styled Event Card (5 admin-selectable types with custom elegant icons)
        if (activeEvent != null) {
            item {
                val evStyle = styleForEventType(activeEvent.eventType)
                val bgCol = if (isDark) evStyle.bgDark else evStyle.bgLight
                val borderCol = if (isDark) evStyle.borderDark else evStyle.borderLight
                val badgeBg = if (isDark) evStyle.badgeBgDark else evStyle.badgeBgLight

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = bgCol,
                    border = BorderStroke(1.dp, borderCol),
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(badgeBg),
                        ) {
                            EventCustomIcon(
                                type = activeEvent.eventType,
                                tint = evStyle.accent,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            Surface(
                                color = badgeBg,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (s.isArabic) evStyle.labelAr else evStyle.labelFr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = evStyle.accent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = if (s.isArabic) activeEvent.titleAr else activeEvent.titleFr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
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
