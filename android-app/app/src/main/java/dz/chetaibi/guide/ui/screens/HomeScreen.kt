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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import dz.chetaibi.guide.ui.components.AnnouncementPosterDialog
import dz.chetaibi.guide.ui.components.DuotoneAnnouncementsIcon
import dz.chetaibi.guide.ui.components.DuotoneCitizenVoiceIcon
import dz.chetaibi.guide.ui.components.DuotoneDirectoryIcon
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.ThenAndNowSlider
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.util.ChetaibiSeason
import dz.chetaibi.guide.ui.util.isAnnouncementWithinWeek
import dz.chetaibi.guide.ui.util.sortedPublishedAnnouncements
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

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
    onOpenNotifications: () -> Unit = {},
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
                                    .springClickable(scaleDown = 0.96f, pressAlpha = 1f) { onOpenPlace(place.id) }
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(26.dp),
                                        ambientColor = Color(0xFF0A2A38).copy(alpha = 0.14f),
                                        spotColor = Color(0xFF0A2A38).copy(alpha = 0.16f),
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
                                            .springClickable(scaleDown = 0.84f, pressAlpha = 0.86f) { onToggleFavorite(place.id) }
                                            .clip(CircleShape)
                                            .background(Color(0xFF061E29).copy(alpha = 0.44f)),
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
                // Start side: Pure Weather-only capsule (zero square ripple box!)
                Surface(
                    color = Color(0xFF041C27).copy(alpha = 0.44f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .height(40.dp)
                        .springClickable(enabled = controlsEnabled, scaleDown = 0.92f, pressAlpha = 0.84f, onClick = onOpenWeather),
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

                // End side: Search + Notifications Bell (zero square ripple box!)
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
                            .springClickable(enabled = controlsEnabled, scaleDown = 0.88f, pressAlpha = 0.82f, onClick = onOpenExploreSearch),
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
                                .springClickable(enabled = controlsEnabled, scaleDown = 0.88f, pressAlpha = 0.82f, onClick = onOpenNotifications),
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
