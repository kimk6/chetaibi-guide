package dz.chetaibi.guide.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import dz.chetaibi.guide.ui.components.DuotoneAnnouncementsIcon
import dz.chetaibi.guide.ui.components.DuotoneCitizenVoiceIcon
import dz.chetaibi.guide.ui.components.DuotoneDirectoryIcon
import dz.chetaibi.guide.ui.components.DuotoneNotesAlertIcon
import dz.chetaibi.guide.ui.components.EventCustomIcon
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.ThenAndNowSlider
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.components.styleForAnnouncementKind
import dz.chetaibi.guide.ui.components.styleForEventType
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.util.ChetaibiSeason
import dz.chetaibi.guide.ui.util.announcementImageUrls
import dz.chetaibi.guide.ui.util.formatAnnouncementDate
import dz.chetaibi.guide.ui.util.isAnnouncementWithinWeek
import dz.chetaibi.guide.ui.util.resolveAnnouncementHeading
import dz.chetaibi.guide.ui.util.sortedPublishedAnnouncements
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
    onOpenDirectory: () -> Unit = {},
    onOpenReport: () -> Unit = {},
    onOpenAnnouncementsArchive: () -> Unit = {},
    onAnnouncementSeen: (String) -> Unit,
) {
    val palette = LocalChetaibiPalette.current
    val canvasBg = MaterialTheme.colorScheme.background
    val isDark = canvasBg.luminance() < 0.5f
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val sheetStartPx = with(density) { SHEET_START_OFFSET_DP.toPx() }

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
        sortedPublishedAnnouncements(announcements)
    }
    val weeklyAnnouncements = remember(activeAnnouncements) {
        activeAnnouncements.filter { isAnnouncementWithinWeek(it) }
    }
    val activeEvents = remember(events) {
        events.filter { ChetaibiSeason.isEventCurrentlyActive(it.startsAt, it.endsAt) }
    }
    val spotlightCompare = thenAndNow.firstOrNull()

    // Official BMS / Severe Alert lives cleanly inside the Notifications Center (NOT cluttering Hero!)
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
    val unseenAnnCount = remember(weeklyAnnouncements, seenAnnouncementIds) {
        weeklyAnnouncements.count { !seenAnnouncementIds.contains(it.id) }
    }
    val unreadBadgeCount = unseenAnnCount + (if (bmsAlertActive) 1 else 0)

    var posterIndex by remember { mutableStateOf<Int?>(null) }
    var posterDialogList by remember { mutableStateOf<List<AnnouncementEntity>>(emptyList()) }
    var showNotificationsHost by remember { mutableStateOf(false) }
    val notificationsTransition = remember { MutableTransitionState(false) }
    LaunchedEffect(notificationsTransition.currentState, notificationsTransition.targetState) {
        if (!notificationsTransition.currentState && !notificationsTransition.targetState && showNotificationsHost) {
            showNotificationsHost = false
        }
    }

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
        // LAYER 1 (BACK): Fixed Parallax Full-Bleed Random-Beach Hero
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

        // LAYER 2 (MIDDLE): Solid Curtain Content Sheet Scrolling Up Over Hero
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item(key = "hero_spacer") {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SHEET_START_OFFSET_DP),
                )
            }

            // Curved sheet top + drag handle + Prominent Quick Action Buttons directly (Stories removed!)
            item(key = "sheet_top_and_shortcuts") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                        .background(canvasBg)
                        .padding(top = 10.dp, start = 16.dp, end = 16.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ModernPrimaryShortcutTile(
                            label = if (s.isArabic) "الإعلانات" else "Annonces",
                            subtitle = if (unseenAnnCount > 0) {
                                if (s.isArabic) "$unseenAnnCount جديد" else "$unseenAnnCount nouv."
                            } else if (weeklyAnnouncements.isNotEmpty()) {
                                if (s.isArabic) "آخر 7 أيام" else "7 derniers j."
                            } else {
                                if (s.isArabic) "الأرشيف" else "Archives"
                            },
                            accent = palette.accent,
                            badgeCount = unseenAnnCount,
                            isDark = isDark,
                            onClick = {
                                if (weeklyAnnouncements.isNotEmpty()) {
                                    posterDialogList = weeklyAnnouncements
                                    posterIndex = 0
                                } else {
                                    onOpenAnnouncementsArchive()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            DuotoneAnnouncementsIcon(
                                primary = palette.primary,
                                accent = palette.accent,
                                modifier = Modifier.size(30.dp),
                            )
                        }

                        ModernPrimaryShortcutTile(
                            label = if (s.isArabic) "الدليل" else "Annuaire",
                            subtitle = if (s.isArabic) "مرافق وخدمات" else "Services locaux",
                            accent = palette.primary,
                            badgeCount = 0,
                            isDark = isDark,
                            onClick = onOpenDirectory,
                            modifier = Modifier.weight(1f),
                        ) {
                            DuotoneDirectoryIcon(
                                primary = palette.primary,
                                accent = palette.secondary,
                                modifier = Modifier.size(30.dp),
                            )
                        }

                        ModernPrimaryShortcutTile(
                            label = if (s.isArabic) "راسلنا" else "Nous écrire",
                            subtitle = if (s.isArabic) "بلاغ واقتراح" else "Avis & signaler",
                            accent = palette.emerald,
                            badgeCount = 0,
                            isDark = isDark,
                            onClick = onOpenReport,
                            modifier = Modifier.weight(1f),
                        ) {
                            DuotoneCitizenVoiceIcon(
                                primary = palette.emerald,
                                accent = palette.accent,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
            }

            // "لا تفوّت في شطايبي" Carousel directly under the Quick Shortcuts!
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
                                    val extraMediaCount = remember(place.mediaJson, place.imageUrl) {
                                        val urls = mutableSetOf<String>()
                                        if (place.imageUrl.isNotBlank()) urls.add(place.imageUrl.trim())
                                        try {
                                            val type = object : com.google.gson.reflect.TypeToken<List<dz.chetaibi.guide.data.remote.PlaceMediaDto>>() {}.type
                                            val media: List<dz.chetaibi.guide.data.remote.PlaceMediaDto>? = com.google.gson.Gson().fromJson(place.mediaJson, type)
                                            media?.forEach { if (it.url.isNotBlank()) urls.add(it.url.trim()) }
                                        } catch (_: Exception) {}
                                        urls.size
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                                        if (extraMediaCount > 1) {
                                            Surface(
                                                color = Color(0xFF061E29).copy(alpha = 0.62f),
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.28f)),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Icon(Icons.Default.Collections, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                    Text(
                                                        text = "$extraMediaCount",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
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

            item(key = "bottom_clearance") {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(canvasBg),
                )
            }
        }

        // LAYER 3 (FRONT): Clean Status Bar Fade + Minimal Glass Top Controls (Weather-only | Search + Bell)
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
                // Start side: Pure Weather-only capsule (NO BMS icon, NO sea state clutter in Hero!)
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

                // End side: Search + Notifications Bell (shows dot/count for BMS & unseen announcements)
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
                                .clickable(enabled = controlsEnabled) {
                                    notificationsTransition.targetState = true
                                    showNotificationsHost = true
                                },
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
                        if (unreadBadgeCount > 0) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(if (unreadBadgeCount > 9) 20.dp else 18.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.5.dp, Color.White, CircleShape),
                            ) {
                                Text(
                                    text = if (unreadBadgeCount > 9) "9+" else "$unreadBadgeCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 10.sp),
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Pure Image-Only Municipal Announcement Poster Fullscreen Modal (with subtle Archive link)
    posterIndex?.let { startIdx ->
        val listToShow = posterDialogList.ifEmpty { activeAnnouncements }
        AnnouncementPosterDialog(
            announcements = listToShow,
            initialIndex = startIdx,
            serverApiBase = serverApiBase,
            isArabic = s.isArabic,
            onSeen = onAnnouncementSeen,
            onOpenArchive = onOpenAnnouncementsArchive,
            onDismiss = { posterIndex = null },
        )
    }

    // Full-Page Slide-In Side Panel for Notifications (NO tabs; Events/Alerts FIRST before Announcements)
    if (showNotificationsHost) {
        val isRtl = s.isArabic
        val feedEvents = activeEvents.filter { it.id != adminAlertEvent?.id }
        val showAlertsSection = bmsAlertActive
        val showEventsSection = feedEvents.isNotEmpty()
        val showAnnSection = activeAnnouncements.isNotEmpty()

        Dialog(
            onDismissRequest = { notificationsTransition.targetState = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visibleState = notificationsTransition,
                        enter = slideInHorizontally(
                            animationSpec = tween(durationMillis = 280),
                            initialOffsetX = { fullWidth -> if (isRtl) -fullWidth else fullWidth },
                        ),
                        exit = slideOutHorizontally(
                            animationSpec = tween(durationMillis = 240),
                            targetOffsetX = { fullWidth -> if (isRtl) -fullWidth else fullWidth },
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Surface(
                            color = canvasBg,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .navigationBarsPadding(),
                            ) {
                                // Fixed Full-Page Header
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            IconButton(onClick = { notificationsTransition.targetState = false }) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = if (s.isArabic) "رجوع" else "Retour",
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = if (s.isArabic) "الإشعارات" else "Notifications",
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    fontWeight = FontWeight.Black,
                                                )
                                                Text(
                                                    text = if (unreadBadgeCount > 0) {
                                                        if (s.isArabic) {
                                                            when (unreadBadgeCount) {
                                                                1 -> "عنصر جديد يتطلب الاطلاع"
                                                                2 -> "عنصران جديدان يتطلبان الاطلاع"
                                                                in 3..10 -> "$unreadBadgeCount عناصر جديدة تتطلب الاطلاع"
                                                                else -> "$unreadBadgeCount عنصراً جديداً يتطلب الاطلاع"
                                                            }
                                                        } else {
                                                            if (unreadBadgeCount == 1) "1 nouvel élément" else "$unreadBadgeCount nouveaux éléments"
                                                        }
                                                    } else {
                                                        if (s.isArabic) "آخر مستجدات بلدية شطايبي" else "Dernières actualités communales"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        if (unseenAnnCount > 0) {
                                            TextButton(
                                                onClick = { weeklyAnnouncements.forEach { onAnnouncementSeen(it.id) } },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Icon(Icons.Default.DoneAll, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    if (s.isArabic) "قرأت الكل" else "Tout lu",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.primary,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Unified Full-Page Scrollable Feed (NO Tabs!)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    // 1. Official BMS / Severe Marine Warning FIRST
                                    if (showAlertsSection) {
                                        Surface(
                                            color = if (isDark) Color(0xFF3A1A1D) else Color(0xFFFEF2F2),
                                            border = BorderStroke(1.dp, Color(0xFFF8A5A5)),
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFFDC2626)),
                                                    ) {
                                                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                                    }
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Surface(color = Color(0xFFDC2626).copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp)) {
                                                            Text(
                                                                text = if (s.isArabic) "إنذار جوي / بحري BMS" else "Alerte BMS",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color(0xFFDC2626),
                                                                fontWeight = FontWeight.ExtraBold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                        Text(
                                                            text = adminAlertEvent?.let {
                                                                if (s.isArabic) it.titleAr else it.titleFr
                                                            } ?: if (s.isArabic) "اضطراب بحري أو رياح قوية في شطايبي" else "Mer agitée ou fortes rafales à Chétaïbi",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = adminAlertEvent?.let {
                                                        if (s.isArabic) it.bodyAr else it.bodyFr
                                                    } ?: if (s.isArabic) {
                                                        "تُسجَّل حالياً هبّات رياح أو اضطراب بحري قوي قبالة سواحل شطايبي. يُنصح بالاطلاع على تفاصيل الطقس والبحر وتوخي الحذر."
                                                    } else {
                                                        "Fortes rafales ou mer agitée signalées au large de Chétaïbi. Consultez la météo marine."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Button(
                                                    onClick = {
                                                        notificationsTransition.targetState = false
                                                        onOpenWeather()
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth().height(42.dp),
                                                ) {
                                                    Text(
                                                        if (s.isArabic) "عرض تفاصيل الطقس والبحر" else "Voir météo & mer",
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 2. Events & Notes ("ملاحظات وتنبيهات") — FIRST before Municipal Announcements!
                                    if (showEventsSection) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            DuotoneNotesAlertIcon(
                                                primary = palette.primary,
                                                accent = palette.accent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = if (s.isArabic) "ملاحظات وتنبيهات" else "Remarques & alertes",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                        feedEvents.forEach { ev ->
                                            val evStyle = styleForEventType(ev.eventType)
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = if (isDark) evStyle.bgDark else evStyle.bgLight,
                                                border = BorderStroke(1.dp, if (isDark) evStyle.borderDark else evStyle.borderLight),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(if (isDark) evStyle.badgeBgDark else evStyle.badgeBgLight),
                                                    ) {
                                                        EventCustomIcon(type = ev.eventType, tint = evStyle.accent, modifier = Modifier.size(22.dp))
                                                    }
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Surface(
                                                            color = if (isDark) evStyle.badgeBgDark else evStyle.badgeBgLight,
                                                            shape = RoundedCornerShape(999.dp),
                                                        ) {
                                                            Text(
                                                                text = if (s.isArabic) evStyle.labelAr else evStyle.labelFr,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = evStyle.accent,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                        Text(
                                                            text = if (s.isArabic) ev.titleAr else ev.titleFr,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                        )
                                                        Text(
                                                            text = if (s.isArabic) ev.bodyAr else ev.bodyFr,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // 3. Municipal Announcements ("إعلانات البلدية")
                                    if (showAnnSection) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(top = if (showAlertsSection || showEventsSection) 6.dp else 0.dp),
                                        ) {
                                            Icon(Icons.Default.Campaign, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = if (s.isArabic) "إعلانات البلدية" else "Annonces communales",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }

                                        activeAnnouncements.forEachIndexed { idx, ann ->
                                            val st = styleForAnnouncementKind(ann.kind)
                                            val heading = resolveAnnouncementHeading(ann, s.isArabic)
                                            val dateText = formatAnnouncementDate(ann, s.isArabic)
                                            val photoCount = announcementImageUrls(ann).size
                                            val seen = seenAnnouncementIds.contains(ann.id)
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (seen) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                                    else st.badgeColor.copy(alpha = 0.55f),
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .springClickable(scaleDown = 0.98f) {
                                                        notificationsTransition.targetState = false
                                                        if (isAnnouncementWithinWeek(ann)) {
                                                            posterDialogList = weeklyAnnouncements
                                                            posterIndex = weeklyAnnouncements.indexOfFirst { it.id == ann.id }.coerceAtLeast(0)
                                                        } else {
                                                            posterDialogList = activeAnnouncements
                                                            posterIndex = idx
                                                        }
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)),
                                                        modifier = Modifier
                                                            .width(68.dp)
                                                            .height(84.dp),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(Brush.linearGradient(st.gradient)),
                                                        ) {
                                                            PlaceMediaImage(
                                                                imageUrl = ann.imageUrl,
                                                                fallbackKey = "chetaibi_hero_baie",
                                                                serverApiBase = serverApiBase,
                                                                contentDescription = heading.mainTitle,
                                                                modifier = Modifier.fillMaxSize(),
                                                            )
                                                            if (!seen && isAnnouncementWithinWeek(ann)) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .align(Alignment.TopStart)
                                                                        .padding(5.dp)
                                                                        .clip(RoundedCornerShape(999.dp))
                                                                        .background(st.badgeColor)
                                                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                                                ) {
                                                                    Text(
                                                                        if (s.isArabic) "جديد" else "NEW",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                                        color = Color.White,
                                                                        fontWeight = FontWeight.Black,
                                                                    )
                                                                }
                                                            }
                                                            if (photoCount > 1) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                                    modifier = Modifier
                                                                        .align(Alignment.BottomEnd)
                                                                        .padding(4.dp)
                                                                        .clip(RoundedCornerShape(999.dp))
                                                                        .background(Color.Black.copy(alpha = 0.68f))
                                                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                                                ) {
                                                                    Icon(Icons.Default.Collections, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                                                    Text(
                                                                        text = "$photoCount",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                                        color = Color.White,
                                                                        fontWeight = FontWeight.Bold,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        ) {
                                                            AnnouncementKindIcon(
                                                                kind = ann.kind,
                                                                onDark = isDark,
                                                                modifier = Modifier.size(28.dp),
                                                            )
                                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                                if (heading.showKindBadge) {
                                                                    Text(
                                                                        text = heading.kindLabel,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = st.badgeColor,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                    )
                                                                }
                                                                Text(
                                                                    text = heading.mainTitle,
                                                                    style = MaterialTheme.typography.titleMedium,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                            }
                                                        }

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            if (dateText.isNotBlank()) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.CalendarToday,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        modifier = Modifier.size(11.dp),
                                                                    )
                                                                    Text(
                                                                        text = dateText,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    )
                                                                }
                                                            }
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                            ) {
                                                                Text(
                                                                    text = if (photoCount > 1) {
                                                                        if (s.isArabic) "عرض ($photoCount)" else "Voir ($photoCount)"
                                                                    } else {
                                                                        if (s.isArabic) "عرض الملصق" else "Voir l’affiche"
                                                                    },
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = palette.primary,
                                                                    fontWeight = FontWeight.Bold,
                                                                )
                                                                Icon(
                                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                                    contentDescription = null,
                                                                    tint = palette.primary,
                                                                    modifier = Modifier.size(16.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = palette.primary.copy(alpha = if (isDark) 0.16f else 0.08f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .springClickable(scaleDown = 0.98f) {
                                                    notificationsTransition.targetState = false
                                                    onOpenAnnouncementsArchive()
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Default.Inventory2, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (s.isArabic) "عرض أرشيف الإعلانات الكامل" else "Voir toutes les archives",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = palette.primary,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }

                                    // Empty state
                                    if (!showAlertsSection && !showEventsSection && !showAnnSection) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 48.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                            ) {
                                                Icon(
                                                    Icons.Default.NotificationsNone,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(28.dp),
                                                )
                                            }
                                            Text(
                                                text = if (s.isArabic) "لا توجد إشعارات أو تنبيهات حالياً" else "Aucune notification",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = if (s.isArabic) "ستظهر هنا إعلانات البلدية والملاحظات والإنذارات الجوية فور صدورها." else "Les avis communaux et alertes apparaîtront ici.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernPrimaryShortcutTile(
    label: String,
    subtitle: String,
    accent: Color,
    badgeCount: Int,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
) {
    val bgColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val borderColor = if (badgeCount > 0) accent.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.48f else 0.65f)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = bgColor,
        shadowElevation = if (isDark) 0.dp else 3.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .springClickable(scaleDown = 0.94f, onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Soft coastal top accent glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accent.copy(alpha = if (isDark) 0.18f else 0.09f),
                                Color.Transparent,
                            )
                        )
                    ),
            )
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                        .size(if (badgeCount > 9) 22.dp else 20.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444)),
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 10.sp),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                iconContent()
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badgeCount > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (badgeCount > 0) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
