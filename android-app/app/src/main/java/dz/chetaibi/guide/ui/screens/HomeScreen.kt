package dz.chetaibi.guide.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.data.local.AnnouncementEntity
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.data.local.MunicipalityProfileEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.local.ThenAndNowEntity
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.components.AnimatedWeatherGraphic
import dz.chetaibi.guide.ui.components.AnnouncementKindIcon
import dz.chetaibi.guide.ui.components.AnnouncementPosterDialog
import dz.chetaibi.guide.ui.components.DuotoneBeachIcon
import dz.chetaibi.guide.ui.components.DuotoneCompareIcon
import dz.chetaibi.guide.ui.components.DuotoneEmergencyIcon
import dz.chetaibi.guide.ui.components.DuotoneRouteIcon
import dz.chetaibi.guide.ui.components.EventCustomIcon
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.ThenAndNowSlider
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.components.styleForAnnouncementKind
import dz.chetaibi.guide.ui.components.styleForEventType
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.util.ChetaibiSeason
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val BEACH_ONLY_DRAWABLE_KEYS = setOf("chetaibi_hero_baie", "chetaibi_sables_dor")
private val HERO_HEIGHT_DP = 356.dp
private val SHEET_START_OFFSET_DP = 312.dp

@OptIn(ExperimentalMaterial3Api::class)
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
    onHeroVisibilityChanged: (Boolean) -> Unit = {},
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
    val canvasBg = MaterialTheme.colorScheme.background
    val isDark = canvasBg.luminance() < 0.5f
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val sheetStartPx = with(density) { SHEET_START_OFFSET_DP.toPx() }

    // Scroll progress 0f (Hero fully visible) -> 1f (curtain sheet completely covers Hero)
    val scrollPx by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat()
            else sheetStartPx * 2f
        }
    }
    val coverProgress by remember {
        derivedStateOf { (scrollPx / sheetStartPx).coerceIn(0f, 1f) }
    }
    val heroVisible by remember {
        derivedStateOf { coverProgress < 0.72f }
    }
    LaunchedEffect(heroVisible) {
        onHeroVisibilityChanged(heroVisible)
    }

    val featured = remember(places) {
        val list = places.filter { it.isFeatured }
        if (list.isNotEmpty()) list else places.take(6)
    }

    // Strictly beaches ONLY for random Hero background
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
    val activeEvents = remember(events) {
        events.filter { ChetaibiSeason.isEventCurrentlyActive(it.startsAt, it.endsAt) }
    }
    val activeEvent = remember(activeEvents, events) {
        activeEvents.firstOrNull { it.eventType != "alert" }
            ?: activeEvents.firstOrNull()
            ?: events.firstOrNull { it.eventType == "heritage" }
    }
    val spotlightCompare = thenAndNow.firstOrNull()

    // Official BMS / Severe Meteorological Alert detection (strictly real synced data — zero fabricated alerts!)
    val adminAlertEvent = remember(activeEvents) {
        activeEvents.firstOrNull {
            it.eventType == "alert" ||
                it.titleAr.contains("BMS", ignoreCase = true) ||
                it.titleAr.contains("نشرية خاصة") ||
                it.titleAr.contains("إنذار")
        }
    }
    val severeWeatherWarning = remember(weather) {
        val cur = weather?.current
        val mar = weather?.marine
        if (cur == null) false
        else cur.weatherCode >= 95 || cur.windGusts >= 55.0 || (mar?.waveHeight ?: 0.0) >= 2.5
    }
    val bmsAlertActive = adminAlertEvent != null || severeWeatherWarning
    val hasUnreadNotifications = remember(activeAnnouncements, seenAnnouncementIds, bmsAlertActive) {
        bmsAlertActive || activeAnnouncements.any { !seenAnnouncementIds.contains(it.id) }
    }

    var posterIndex by remember { mutableStateOf<Int?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    // Centered Hero typewriter strings — balanced 2-line subtitle prevents orphan words
    val heroTitle = if (s.isArabic) "اكتشف شطايبي" else "Découvrez Chétaïbi"
    val heroSubtitle = if (s.isArabic) {
        "جوهرة الساحل الشرقي الجزائري،\nحيث تمتزج الطبيعة بالتاريخ"
    } else {
        "La perle du littoral est algérien,\noù nature et histoire se rencontrent"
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
            delay(190)
            for (j in 1..heroSubtitle.length) {
                typedSubLen = j
                delay(24)
            }
            delay(300)
            onTypewriterDone()
        }
    }

    val inf = rememberInfiniteTransition(label = "homePulse")
    val alertPulse by inf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "bmsPulse",
    )
    val cursorAlpha by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse),
        label = "typeCursor",
    )
    val heroTextShadow = remember {
        Shadow(
            color = Color(0xFF021620).copy(alpha = 0.48f),
            offset = Offset(0f, 3f),
            blurRadius = 10f,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
    ) {
        // ============================================================
        // LAYER 1 (BACK): Fixed Parallax Full-Bleed Random-Beach Hero
        // The white content curtain smoothly glides UP to cover it!
        // ============================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HERO_HEIGHT_DP)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    translationY = -scrollPx * 0.25f
                    alpha = (1f - coverProgress * 0.45f).coerceIn(0.45f, 1f)
                }
                .background(Brush.linearGradient(palette.heroGradient)),
        ) {
            PlaceMediaImage(
                imageUrl = chosenHeroBeach.first,
                fallbackKey = chosenHeroBeach.second,
                serverApiBase = serverApiBase,
                contentDescription = heroTitle,
                modifier = Modifier.fillMaxSize(),
            )
            // Balanced light coastal scrim preserving authentic beach colors + crisp text readability
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xFF041C27).copy(alpha = 0.42f),
                            0.36f to Color(0xFF041C27).copy(alpha = 0.20f),
                            0.74f to Color(0xFF041C27).copy(alpha = 0.42f),
                            1.0f to Color(0xFF041C27).copy(alpha = 0.58f),
                        )
                    ),
            )

            // Centered typewriter title & balanced 2-line subtitle
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(start = 22.dp, end = 22.dp, top = 56.dp, bottom = 52.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val typingTitle = !typewriterDone && typedTitleLen < heroTitle.length
                val typingSub = !typewriterDone && typedTitleLen >= heroTitle.length && typedSubLen < heroSubtitle.length

                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = heroTitle,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 35.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.Black,
                            shadow = heroTextShadow,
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
                            fontSize = 35.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.Black,
                            shadow = heroTextShadow,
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
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = heroTextShadow,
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
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = heroTextShadow,
                        ),
                        color = Color.White.copy(alpha = 0.96f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }

        // ============================================================
        // LAYER 2 (MIDDLE): Solid Content Curtain Scrolling Up Over Hero
        // ============================================================
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // Transparent window letting the fixed beach Hero shine through
            item(key = "hero_spacer") {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SHEET_START_OFFSET_DP),
                )
            }

            // Curved sheet top + drag handle + Story Circles directly (NO title header, NO count!)
            item(key = "sheet_top_and_stories") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                        .background(canvasBg)
                        .padding(top = 10.dp, bottom = if (activeAnnouncements.isNotEmpty()) 18.dp else 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Subtle swipe-up pill indicator
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    )

                    if (activeAnnouncements.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(activeAnnouncements, key = { _, a -> a.id }) { idx, ann ->
                                val seen = seenAnnouncementIds.contains(ann.id)
                                val st = styleForAnnouncementKind(ann.kind)
                                val displayTitle = (if (s.isArabic) ann.titleAr else ann.titleFr)
                                    .let { if (it.trim() == "اعلان") "إعلان" else it }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .width(74.dp)
                                        .springClickable(scaleDown = 0.92f) { posterIndex = idx },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Box(
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (seen) Brush.linearGradient(listOf(Color(0xFFCFDCE3), Color(0xFFB8C7D0)))
                                                    else Brush.linearGradient(st.ringGradient)
                                                )
                                                .padding(2.5.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                                    .background(canvasBg)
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
                                                    .border(2.dp, canvasBg, RoundedCornerShape(999.dp))
                                                    .padding(horizontal = 7.dp, vertical = 1.dp),
                                            ) {
                                                Text(
                                                    text = if (s.isArabic) "جديد" else "NEW",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = displayTitle,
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

            // "لا تفوّت في شطايبي" Carousel directly under Stories!
            item(key = "featured_carousel") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(canvasBg)
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                            fontWeight = FontWeight.Bold,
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
                                    .height(232.dp)
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(26.dp),
                                        ambientColor = Color(0xFF0A2A38).copy(alpha = 0.14f),
                                        spotColor = Color(0xFF0A2A38).copy(alpha = 0.16f),
                                    )
                                    .clip(RoundedCornerShape(26.dp))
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
                                                    Color.Black.copy(alpha = 0.12f),
                                                    Color.Transparent,
                                                    Color(0xFF071A24).copy(alpha = 0.86f),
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
                                        color = if (isExcursion) palette.secondary else Color(0xFF061E29).copy(alpha = 0.62f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = if (!isExcursion) BorderStroke(0.5.dp, Color.White.copy(alpha = 0.28f)) else null,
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
                                            .background(Color(0xFF061E29).copy(alpha = 0.44f))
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
                                        color = Color.White.copy(alpha = 0.90f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Prominent Elevated Tinted Quick Action Buttons (شواطئ | طوارئ | مقارنة | مسارات)
            item(key = "quick_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(canvasBg)
                        .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VibrantShortcutTile(
                        label = if (s.isArabic) "شواطئ" else "Plages",
                        accent = palette.primary,
                        isDark = isDark,
                        onClick = { onSelectCategory("cat-beaches") },
                        modifier = Modifier.weight(1f),
                    ) { DuotoneBeachIcon(palette.primary, palette.accent, Modifier.size(27.dp)) }

                    VibrantShortcutTile(
                        label = if (s.isArabic) "طوارئ" else "Urgences",
                        accent = Color(0xFFDC2626),
                        isDark = isDark,
                        onClick = onOpenEmergency,
                        modifier = Modifier.weight(1f),
                    ) { DuotoneEmergencyIcon(Modifier.size(27.dp)) }

                    VibrantShortcutTile(
                        label = if (s.isArabic) "مقارنة" else "Hier/Auj.",
                        accent = Color(0xFFD97706),
                        isDark = isDark,
                        onClick = { onOpenMunicipality(3) },
                        modifier = Modifier.weight(1f),
                    ) { DuotoneCompareIcon(palette.primary, palette.secondary, Modifier.size(27.dp)) }

                    VibrantShortcutTile(
                        label = if (s.isArabic) "مسارات" else "Circuits",
                        accent = palette.emerald,
                        isDark = isDark,
                        onClick = onOpenRoutes,
                        modifier = Modifier.weight(1f),
                    ) { DuotoneRouteIcon(palette.emerald, palette.accent, Modifier.size(27.dp)) }
                }
            }

            // Calm Styled Event Card
            if (activeEvent != null) {
                item(key = "event_card") {
                    val evStyle = styleForEventType(activeEvent.eventType)
                    val bgCol = if (isDark) evStyle.bgDark else evStyle.bgLight
                    val borderCol = if (isDark) evStyle.borderDark else evStyle.borderLight
                    val badgeBg = if (isDark) evStyle.badgeBgDark else evStyle.badgeBgLight

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(canvasBg)
                            .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = bgCol,
                            border = BorderStroke(1.dp, borderCol),
                            modifier = Modifier.fillMaxWidth(),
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
                                    Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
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
            }

            // Interactive "بين الأمس واليوم" Teaser
            if (spotlightCompare != null) {
                item(key = "then_and_now") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(canvasBg)
                            .padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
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
                                    Text(
                                        text = if (s.isArabic) "عرض الكل" else "Voir tout",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.springClickable { onOpenMunicipality(3) },
                                    )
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

            // Generous solid clearance above the Floating Dark Pill Dock
            item(key = "bottom_clearance") {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(canvasBg),
                )
            }
        }

        // ============================================================
        // LAYER 3 (FRONT): Smooth Status Bar Tint + Floating Glass Hero Controls
        // Placed on top so taps always fire instantly, fading smoothly on scroll!
        // ============================================================
        val statusBarFade = ((coverProgress - 0.65f) / 0.30f).coerceIn(0f, 1f)
        if (statusBarFade > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(canvasBg.copy(alpha = statusBarFade))
                    .statusBarsPadding()
                    .height(6.dp)
                    .align(Alignment.TopCenter),
            )
        }

        val topControlsAlpha = (1f - coverProgress * 1.45f).coerceIn(0f, 1f)
        if (topControlsAlpha > 0.03f) {
            val controlsEnabled = topControlsAlpha > 0.25f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .graphicsLayer { alpha = topControlsAlpha }
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Start side (Right in RTL): Weather-ONLY Glass Capsule + Conditional BMS Alert Icon ONLY
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = Color(0xFF041C27).copy(alpha = 0.44f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable(enabled = controlsEnabled, onClick = onOpenWeather),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            AnimatedWeatherGraphic(
                                code = weather?.current?.weatherCode ?: 1,
                                isDay = weather?.current?.isDay ?: true,
                                isLightCard = false,
                                modifier = Modifier.size(26.dp),
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = weather?.current?.temperature?.let { "${it.roundToInt()}°" }
                                        ?: if (weatherLoading) "…" else "—°",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    // Show ONLY a sleek pulsing warning icon when an official BMS / severe alert is active!
                    if (bmsAlertActive) {
                        Surface(
                            color = Color(0xFFDC2626).copy(alpha = 0.90f * alertPulse),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .size(38.dp)
                                .clickable(enabled = controlsEnabled) { showNotificationsSheet = true },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = if (s.isArabic) "إنذار جوي BMS" else "Alerte BMS",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // End side (Left in RTL): Sleek Search Icon + Notifications Bell Icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = Color(0xFF041C27).copy(alpha = 0.44f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(enabled = controlsEnabled, onClick = onOpenExploreSearch),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = if (s.isArabic) "بحث" else "Rechercher",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Box {
                        Surface(
                            color = Color(0xFF041C27).copy(alpha = 0.44f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .size(40.dp)
                                .clickable(enabled = controlsEnabled) { showNotificationsSheet = true },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = if (s.isArabic) "الإشعارات" else "Notifications",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (hasUnreadNotifications) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF595E))
                                    .border(1.5.dp, Color.White, CircleShape),
                            )
                        }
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

    // Elegant In-App Notifications & Official BMS Alerts Sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (s.isArabic) "الإشعارات والتنبيهات" else "Notifications & Alertes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                )

                if (bmsAlertActive) {
                    Surface(
                        color = if (isDark) Color(0xFF3A1A1D) else Color(0xFFFEF2F2),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFDC2626))
                                Text(
                                    text = adminAlertEvent?.let {
                                        if (s.isArabic) it.titleAr else it.titleFr
                                    } ?: if (s.isArabic) "تنبيه جوي / بحري خاص (شطايبي)" else "Alerte météo / marine",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFDC2626),
                                )
                            }
                            Text(
                                text = adminAlertEvent?.let {
                                    if (s.isArabic) it.bodyAr else it.bodyFr
                                } ?: if (s.isArabic) {
                                    "تُسجَّل حالياً هبّات رياح أو اضطراب بحري قوي قبالة سواحل شطايبي. يُنصح بالاطلاع على تفاصيل الطقس والبحر وتوخي الحذر."
                                } else {
                                    "Fortes rafales ou mer agitée signalées au large de Chétaïbi. Consultez les détails météo & mer."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Button(
                                onClick = {
                                    showNotificationsSheet = false
                                    onOpenWeather()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    if (s.isArabic) "عرض تفاصيل الطقس والبحر" else "Voir météo & mer",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                if (activeAnnouncements.isNotEmpty()) {
                    Text(
                        text = if (s.isArabic) "إعلانات البلدية" else "Avis communaux",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    activeAnnouncements.forEachIndexed { idx, ann ->
                        val st = styleForAnnouncementKind(ann.kind)
                        val seen = seenAnnouncementIds.contains(ann.id)
                        val title = (if (s.isArabic) ann.titleAr else ann.titleFr)
                            .let { if (it.trim() == "اعلان") "إعلان" else it }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showNotificationsSheet = false
                                    posterIndex = idx
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(st.gradient)),
                                ) {
                                    AnnouncementKindIcon(kind = ann.kind, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (s.isArabic) "${st.labelAr} · اضغط لعرض الملصق" else st.labelFr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!seen) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(st.badgeColor),
                                    )
                                }
                            }
                        }
                    }
                }

                if (!bmsAlertActive && activeAnnouncements.isEmpty()) {
                    Text(
                        text = if (s.isArabic) "لا توجد إشعارات أو تنبيهات حالياً." else "Aucune notification pour le moment.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            }
        }
    }
}

/**
 * Prominent, softly tinted quick action tile giving clear visual emphasis below the Discovery Carousel.
 */
@Composable
private fun VibrantShortcutTile(
    label: String,
    accent: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
) {
    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.12f)))
    } else {
        Brush.verticalGradient(listOf(accent.copy(alpha = 0.12f), accent.copy(alpha = 0.05f)))
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.34f else 0.22f)),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bgBrush)
            .springClickable(scaleDown = 0.93f, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 13.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(
                        elevation = if (isDark) 0.dp else 4.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = accent.copy(alpha = 0.18f),
                        spotColor = accent.copy(alpha = 0.20f),
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isDark) Color(0xFF0E2530) else Color.White),
            ) {
                iconContent()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
