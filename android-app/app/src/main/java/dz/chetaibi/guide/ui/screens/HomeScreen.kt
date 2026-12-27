package dz.chetaibi.guide.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.data.local.AnnouncementEntity
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.data.local.MunicipalityProfileEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.local.ThenAndNowEntity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dz.chetaibi.guide.data.remote.PlaceMediaDto
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.components.AnimatedWeatherGraphic
import dz.chetaibi.guide.ui.components.AnnouncementPosterDialog
import dz.chetaibi.guide.ui.components.DuotoneAnnouncementsIcon
import dz.chetaibi.guide.ui.components.DuotoneCitizenVoiceIcon
import dz.chetaibi.guide.ui.components.DuotoneDirectoryIcon
import dz.chetaibi.guide.ui.components.DuotoneMapIcon
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.util.ChetaibiSeason
import dz.chetaibi.guide.ui.util.isAnnouncementWithinWeek
import dz.chetaibi.guide.ui.util.sortedPublishedAnnouncements
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.absoluteValue
import kotlin.math.sin

private val homeMediaGson = Gson()
private val homeMediaListType = object : TypeToken<List<PlaceMediaDto>>() {}.type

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
    onOpenNotifications: () -> Unit = {},
    onOpenDirectory: () -> Unit = {},
    onOpenReport: () -> Unit = {},
    onOpenAnnouncementsArchive: () -> Unit = {},
    onAnnouncementSeen: (String) -> Unit,
) {
    val palette = LocalChetaibiPalette.current
    val canvasBg = MaterialTheme.colorScheme.background
    val isDark = canvasBg.luminance() < 0.5f
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val topGlassBg = Color(0xFF031722).copy(alpha = 0.56f)
    val topGlassBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))

    // Hero is always visible at the top of the fixed Home screen -> keep status bar icons white
    LaunchedEffect(Unit) {
        onHeroVisibilityChanged(true)
    }

    val featured = remember(places) {
        val list = places.filter { it.isFeatured }
        if (list.isNotEmpty()) list else places.take(6)
    }

    // Strictly real uploaded beaches ONLY for random Hero background
    val heroBeachCandidates = remember(places) {
        places
            .filter { it.categoryId == "cat-beaches" && it.imageUrl.isNotBlank() }
            .map { it.imageUrl.trim() to "" }
            .distinct()
    }
    val chosenHeroBeach = remember(heroBeachCandidates, heroBeachSeed) {
        if (heroBeachCandidates.isEmpty()) "" to ""
        else {
            val idx = ((heroBeachSeed % heroBeachCandidates.size) + heroBeachCandidates.size) % heroBeachCandidates.size
            heroBeachCandidates[idx]
        }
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

    val inf = rememberInfiniteTransition(label = "homeAmbient")
    val cursorAlpha by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse),
        label = "typeCursor",
    )
    // Gentle Mediterranean coastal wave breathing phase for the Hero/Content divider
    val dividerPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "coastalWavePhase",
    )
    val heroTextShadow = remember {
        Shadow(
            color = Color(0xFF021620).copy(alpha = 0.50f),
            offset = Offset(0f, 3f),
            blurRadius = 11f,
        )
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { featured.size.coerceAtLeast(1) },
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
    ) {
        // Flexible proportions fit EVERY phone height cleanly with ZERO scrolling!
        // Only exceptionally tiny split-screen windows (< 580dp) allow fallback scrolling.
        val screenH = maxHeight
        val isCompactFallback = screenH < 580.dp
        val heroHeight: Dp = (screenH * 0.40f).coerceIn(250.dp, 360.dp)
        val waveHeight = 46.dp
        val cardSpacing = if (screenH < 720.dp) 10.dp else 14.dp
        val shortcutTileSize = if (screenH < 720.dp) 50.dp else 56.dp

        val mainContent: @Composable ColumnScope.() -> Unit = {
            // 1. HERO with Top Glass Controls & Creative Mediterranean Wave Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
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
                                0.0f to Color(0xFF031722).copy(alpha = 0.52f),
                                0.32f to Color(0xFF031722).copy(alpha = 0.36f),
                                0.56f to Color(0xFF031722).copy(alpha = 0.50f),
                                0.78f to Color(0xFF031722).copy(alpha = 0.58f),
                                1.0f to Color(0xFF031722).copy(alpha = 0.68f),
                            )
                        ),
                )

                // Top Glass Controls (Weather | Search + Bell) — zero square ripple box!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = topGlassBg,
                        shape = RoundedCornerShape(999.dp),
                        border = topGlassBorder,
                        modifier = Modifier
                            .height(40.dp)
                            .springClickable(scaleDown = 0.92f, pressAlpha = 0.84f, onClick = onOpenWeather),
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = topGlassBg,
                            shape = CircleShape,
                            border = topGlassBorder,
                            modifier = Modifier
                                .size(40.dp)
                                .springClickable(scaleDown = 0.88f, pressAlpha = 0.82f, onClick = onOpenExploreSearch),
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
                                color = topGlassBg,
                                shape = CircleShape,
                                border = topGlassBorder,
                                modifier = Modifier
                                    .size(40.dp)
                                    .springClickable(scaleDown = 0.88f, pressAlpha = 0.82f, onClick = onOpenNotifications),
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

                // Centered Hero Typewriter Copy
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(start = 22.dp, end = 22.dp, top = 54.dp, bottom = waveHeight + 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val typingTitle = !typewriterDone && typedTitleLen < heroTitle.length
                    val typingSub = !typewriterDone && typedTitleLen >= heroTitle.length && typedSubLen < heroSubtitle.length

                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = heroTitle,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = if (screenH < 700.dp) 30.sp else 35.sp,
                                lineHeight = if (screenH < 700.dp) 36.sp else 42.sp,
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
                                fontSize = if (screenH < 700.dp) 30.sp else 35.sp,
                                lineHeight = if (screenH < 700.dp) 36.sp else 42.sp,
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
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Text(
                            text = heroSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (screenH < 700.dp) 13.5.sp else 15.sp,
                                lineHeight = if (screenH < 700.dp) 20.sp else 23.sp,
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
                                fontSize = if (screenH < 700.dp) 13.5.sp else 15.sp,
                                lineHeight = if (screenH < 700.dp) 20.sp else 23.sp,
                                fontWeight = FontWeight.Medium,
                                shadow = heroTextShadow,
                            ),
                            color = Color.White.copy(alpha = 0.96f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }

                // Creative Layered Mediterranean Coastal Wave Divider (zero grey drag handle!)
                CoastalWaveHeroDivider(
                    phase = dividerPhase,
                    canvasBg = canvasBg,
                    crestTintA = palette.primary,
                    crestTintB = palette.secondary,
                    isDark = isDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(waveHeight)
                        .align(Alignment.BottomCenter),
                )
            }

            // 2. 4 Squircle Quick Actions strictly ordered RTL: الخريطة · الدليل · الإعلانات · راسلنا
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(canvasBg)
                    .padding(horizontal = 16.dp, vertical = if (screenH < 720.dp) 8.dp else 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                SquircleShortcutItem(
                    label = if (s.isArabic) "الخريطة" else "Carte",
                    accent = palette.primary,
                    tileSize = shortcutTileSize,
                    badgeCount = 0,
                    isDark = isDark,
                    onClick = onOpenMap,
                    modifier = Modifier.weight(1f),
                ) {
                    DuotoneMapIcon(
                        primary = palette.primary,
                        accent = palette.accent,
                        modifier = Modifier.size(28.dp),
                    )
                }

                SquircleShortcutItem(
                    label = if (s.isArabic) "الدليل" else "Annuaire",
                    accent = palette.secondary,
                    tileSize = shortcutTileSize,
                    badgeCount = 0,
                    isDark = isDark,
                    onClick = onOpenDirectory,
                    modifier = Modifier.weight(1f),
                ) {
                    DuotoneDirectoryIcon(
                        primary = palette.primary,
                        accent = palette.secondary,
                        modifier = Modifier.size(27.dp),
                    )
                }

                SquircleShortcutItem(
                    label = if (s.isArabic) "الإعلانات" else "Annonces",
                    accent = palette.accent,
                    tileSize = shortcutTileSize,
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
                        modifier = Modifier.size(28.dp),
                    )
                }

                SquircleShortcutItem(
                    label = if (s.isArabic) "راسلنا" else "Écrire",
                    accent = palette.emerald,
                    tileSize = shortcutTileSize,
                    badgeCount = 0,
                    isDark = isDark,
                    onClick = onOpenReport,
                    modifier = Modifier.weight(1f),
                ) {
                    DuotoneCitizenVoiceIcon(
                        primary = palette.emerald,
                        accent = palette.accent,
                        modifier = Modifier.size(27.dp),
                    )
                }
            }

            // 3. "أبرز الوجهات" Pager Section + Expanding Pagination Dots
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .let { mod ->
                        if (isCompactFallback) mod.height(290.dp)
                        else mod.weight(1f)
                    }
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(cardSpacing),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (s.isArabic) "أبرز الوجهات" else "Lieux phares",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (s.isArabic) "عرض الكل" else "Tout voir",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.springClickable(scaleDown = 0.92f, pressAlpha = 0.78f) {
                            onSelectCategory("all")
                        },
                    )
                }

                if (featured.isNotEmpty()) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .heightIn(min = 175.dp),
                    ) { pageIdx ->
                        val place = featured[pageIdx]
                        val fav = favoriteIds.contains(place.id)
                        val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                        val cardScale = 1f - (0.055f * pageOffset)
                        val cardAlpha = 1f - (0.16f * pageOffset)
                        val favScale by animateFloatAsState(targetValue = if (fav) 1.16f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "homeFavPulse")
                        val rawName = if (s.isArabic) place.nameAr else place.nameFr
                        val isExcursion = place.id == "plc-cap-de-fer" ||
                            rawName.contains("رحلة مجاورة") ||
                            rawName.contains("Excursion", ignoreCase = true)
                        val cleanName = rawName
                            .replace("(رحلة مجاورة)", "")
                            .replace("(Excursion)", "", ignoreCase = true)
                            .trim()
                        val cleanSummary = (if (s.isArabic) place.summaryAr else place.summaryFr)
                            .replace(" (Muharur)", "")
                            .replace("(Muharur)", "")

                        val extraMediaCount = remember(place.mediaJson, place.imageUrl) {
                            val urls = mutableSetOf<String>()
                            if (place.imageUrl.isNotBlank()) urls.add(place.imageUrl.trim())
                            try {
                                // Shared homeMediaGson & homeMediaListType defined at file level for smooth paging
                                val media: List<PlaceMediaDto>? = homeMediaGson.fromJson(place.mediaJson, homeMediaListType)
                                media?.forEach { if (it.url.isNotBlank()) urls.add(it.url.trim()) }
                            } catch (_: Exception) {}
                            urls.size
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { scaleX = cardScale; scaleY = cardScale; alpha = cardAlpha }
                                .springClickable(scaleDown = 0.97f, pressAlpha = 1f) { onOpenPlace(place.id) }
                                .shadow(
                                    elevation = if (isDark) 0.dp else 7.dp,
                                    shape = RoundedCornerShape(26.dp),
                                    ambientColor = Color(0xFF0A2A38).copy(alpha = 0.14f),
                                    spotColor = Color(0xFF0A2A38).copy(alpha = 0.18f),
                                )
                                .clip(RoundedCornerShape(26.dp)),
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
                                            0.0f to Color(0xFF03141E).copy(alpha = 0.24f),
                                            0.36f to Color.Transparent,
                                            0.68f to Color(0xFF03141E).copy(alpha = 0.56f),
                                            1.0f to Color(0xFF03141E).copy(alpha = 0.94f),
                                        )
                                    ),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                                    .align(Alignment.TopCenter),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                                if (s.isArabic) "مميّز" else "Phare"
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
                                                Icon(
                                                    Icons.Default.Collections,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp),
                                                )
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
                                        .size(36.dp)
                                        .springClickable(scaleDown = 0.84f, pressAlpha = 0.86f) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleFavorite(place.id) }
                                        .clip(CircleShape)
                                        .background(Color(0xFF061E29).copy(alpha = 0.44f)),
                                ) {
                                    Icon(
                                        imageVector = if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = null,
                                        tint = if (fav) palette.accent else Color.White,
                                        modifier = Modifier.size(19.dp).graphicsLayer { scaleX = favScale; scaleY = favScale },
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = cleanName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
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

                    // Smooth Animated Capsule Pagination Dots
                    if (featured.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val maxVisibleDots = 5
                            val totalPages = featured.size
                            val windowStart = if (totalPages <= maxVisibleDots) 0 else (pagerState.currentPage - maxVisibleDots / 2).coerceIn(0, totalPages - maxVisibleDots)
                            val windowEnd = (windowStart + maxVisibleDots).coerceAtMost(totalPages)
                            for (idx in windowStart until windowEnd) {
                                val active = pagerState.currentPage == idx
                                val dotW by animateDpAsState(
                                    targetValue = if (active) 24.dp else 7.dp,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                                    label = "homeDotW",
                                )
                                val dotColor by animateColorAsState(
                                    targetValue = if (active) palette.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f),
                                    animationSpec = tween(180),
                                    label = "homeDotCol",
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.5.dp)
                                        .width(dotW)
                                        .height(7.dp)
                                        .springClickable(scaleDown = 0.85f, pressAlpha = 0.80f) {
                                            scope.launch { pagerState.animateScrollToPage(idx) }
                                        }
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                            }
                        }
                    }
                }
            }

            // Crisp clearance so Pagination Dots sit comfortably ABOVE the FloatingPillDock
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(92.dp),
            )
        }

        if (isCompactFallback) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                mainContent()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                mainContent()
            }
        }
    }

    // Pure Image-Only Municipal Announcement Poster Fullscreen Modal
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
}

/**
 * Creative, softly breathing 3-layer Mediterranean coastal wave divider
 * seamlessly joining the full-bleed beach Hero photo into the content canvas.
 * Includes a razor-thin luminous coastal foam shimmer along the primary wave crest.
 */
@Composable
private fun CoastalWaveHeroDivider(
    phase: Float,
    canvasBg: Color,
    crestTintA: Color,
    crestTintB: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val steps = 48

        // Layer 1: Soft misty rear tide wave
        val backPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.34f +
                    sin(t * PI * 2.0 + phase * 0.9).toFloat() * (h * 0.16f) +
                    sin(t * PI * 4.0 - phase * 0.5).toFloat() * (h * 0.05f)
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = backPath,
            color = if (isDark) crestTintA.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.34f),
        )

        // Layer 2: Luminous translucent mid coastal swell
        val midPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.50f +
                    sin(t * PI * 2.0 - phase * 1.1 + 1.2).toFloat() * (h * 0.15f)
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = midPath,
            color = if (isDark) crestTintB.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.58f),
        )

        // Layer 3: Organic solid front wave smoothly merging into canvasBg
        val crestStrokePath = Path()
        val frontPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.68f +
                    sin(t * PI * 1.85 + phase * 0.7 + 2.4).toFloat() * (h * 0.13f) +
                    sin(t * PI * 3.7 + phase * 0.4).toFloat() * (h * 0.03f)
                lineTo(x, y)
                if (i == 0) crestStrokePath.moveTo(x, y)
                else crestStrokePath.lineTo(x, y)
            }
            lineTo(w, h + 2f)
            lineTo(0f, h + 2f)
            close()
        }
        drawPath(path = frontPath, color = canvasBg)

        // Delicate luminous sea-foam specular line hugging the front crest
        drawPath(
            path = crestStrokePath,
            brush = Brush.horizontalGradient(
                listOf(
                    crestTintA.copy(alpha = 0.08f),
                    crestTintA.copy(alpha = if (isDark) 0.55f else 0.34f),
                    crestTintB.copy(alpha = if (isDark) 0.52f else 0.42f),
                    crestTintA.copy(alpha = 0.08f),
                )
            ),
            style = Stroke(width = 2.6f, cap = StrokeCap.Round),
        )
    }
}

/**
 * Sleek squircle icon shortcut tile designed specifically so 4 actions
 * (الخريطة · الدليل · الإعلانات · راسلنا) breathe beautifully on every phone width.
 */
@Composable
private fun SquircleShortcutItem(
    label: String,
    accent: Color,
    tileSize: Dp,
    badgeCount: Int,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
) {
    val bgTop = if (isDark) accent.copy(alpha = 0.24f) else accent.copy(alpha = 0.13f)
    val bgBottom = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val borderColor = if (badgeCount > 0) accent.copy(alpha = 0.55f)
        else if (isDark) Color.White.copy(alpha = 0.10f)
        else accent.copy(alpha = 0.20f)

    Column(
        modifier = modifier
            .springClickable(scaleDown = 0.91f, pressAlpha = 0.88f, onClick = onClick)
            .padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(tileSize)
                    .shadow(
                        elevation = if (isDark) 0.dp else 4.dp,
                        shape = RoundedCornerShape(19.dp),
                        ambientColor = accent.copy(alpha = 0.18f),
                        spotColor = accent.copy(alpha = 0.20f),
                    )
                    .clip(RoundedCornerShape(19.dp))
                    .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                    .border(1.dp, borderColor, RoundedCornerShape(19.dp)),
            ) {
                iconContent()
            }
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(if (badgeCount > 9) 21.dp else 19.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 10.sp),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
