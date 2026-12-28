package dz.chetaibi.guide.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
import dz.chetaibi.guide.data.remote.HeroMoodImageDto
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.data.repository.GeoUtils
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
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private const val CHETAIBI_CENTER_LAT = 37.0672
private const val CHETAIBI_CENTER_LON = 7.3819

private data class DailyMoodCover(
    val moodKey: String,
    val imageUrl: String,
    val fallbackKey: String,
    val badgeAr: String,
    val badgeFr: String,
    val headlineAr: String,
    val headlineFr: String,
    val subtitleAr: String,
    val subtitleFr: String,
    val placeId: String?,
)

private sealed class PriorityHeroCard {
    data class AlertCard(
        val title: String,
        val subtitle: String,
        val actionLabel: String,
        val onClick: () -> Unit,
        val isSevereWeather: Boolean,
    ) : PriorityHeroCard()

    data class DailyPhotoCard(
        val cover: DailyMoodCover,
    ) : PriorityHeroCard()
}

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
    heroMoodImages: List<HeroMoodImageDto> = emptyList(),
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

    LaunchedEffect(Unit) {
        onHeroVisibilityChanged(false)
        if (!typewriterDone) onTypewriterDone()
    }

    val calendar = remember { Calendar.getInstance() }
    val dayOfYear = remember { calendar.get(Calendar.DAY_OF_YEAR) }
    val hourOfDay = remember { calendar.get(Calendar.HOUR_OF_DAY) }

    val greetingLine = remember(s.isArabic, hourOfDay, dayOfYear) {
        val dayNameAr = arrayOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
        val monthNameAr = arrayOf("جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان", "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
        val dayNameFr = arrayOf("Dim.", "Lun.", "Mar.", "Mer.", "Jeu.", "Ven.", "Sam.")
        val monthNameFr = arrayOf("janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc.")
        val dow = (calendar.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        val dayNum = calendar.get(Calendar.DAY_OF_MONTH)
        val mon = calendar.get(Calendar.MONTH).coerceIn(0, 11)
        if (s.isArabic) {
            val greet = when (hourOfDay) {
                in 5..11 -> "صباح الخير"
                in 12..17 -> "مساء الخير"
                else -> "طاب مساؤك"
            }
            "$greet · ${dayNameAr[dow]} $dayNum ${monthNameAr[mon]}"
        } else {
            val greet = when (hourOfDay) {
                in 5..11 -> "Bonjour"
                in 12..17 -> "Bon après-midi"
                else -> "Bonsoir"
            }
            "$greet · ${dayNameFr[dow]} $dayNum ${monthNameFr[mon]}"
        }
    }

    val featured = remember(places) {
        val list = places.filter { it.isFeatured }.take(5)
        if (list.isNotEmpty()) list else places.take(5)
    }

    val activeAnnouncements = remember(announcements) { sortedPublishedAnnouncements(announcements) }
    val weeklyAnnouncements = remember(activeAnnouncements) { activeAnnouncements.filter { isAnnouncementWithinWeek(it) } }
    val activeEvents = remember(events) { events.filter { ChetaibiSeason.isEventCurrentlyActive(it.startsAt, it.endsAt) } }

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

    val liveMood = remember(weather) {
        val cur = weather?.current
        val mar = weather?.marine
        val code = cur?.weatherCode ?: 1
        val gust = cur?.windGusts ?: 0.0
        val wind = cur?.windSpeed ?: 0.0
        val wave = mar?.waveHeight ?: 0.0
        when {
            code in 51..99 -> "rainy"
            gust >= 35.0 || wind >= 24.0 || wave >= 1.5 -> "windy"
            code in 2..48 -> "cloudy"
            else -> "sunny"
        }
    }

    val weatherPillText = remember(weather, weatherLoading, s.isArabic, liveMood) {
        val temp = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: if (weatherLoading) "…" else "—°"
        val seaOrSky = when (liveMood) {
            "rainy" -> if (s.isArabic) "أجواء ممطرة" else "Pluie"
            "windy" -> if (s.isArabic) "بحر هائج" else "Mer agitée"
            "cloudy" -> if (s.isArabic) "غائم جزئياً" else "Nuageux"
            else -> if (s.isArabic) "بحر هادئ" else "Mer calme"
        }
        "$temp · $seaOrSky"
    }

    val dailyCover = remember(liveMood, heroMoodImages, places, dayOfYear, hourOfDay, s.isArabic) {
        val customPool = heroMoodImages.filter {
            it.isPublished && it.mood.equals(liveMood, ignoreCase = true) && it.imageUrl.isNotBlank()
        }
        val (headlineAr, headlineFr) = when (liveMood) {
            "rainy" -> "أجواء شتوية هادئة في شطايبي" to "Douce ambiance pluvieuse à Chétaïbi"
            "windy" -> "مشهد ساحلي عاصف · انتبه عند البحر" to "Mer agitée · Soyez prudents sur la côte"
            "cloudy" -> "أجواء لطيفة لاستكشاف شطايبي" to "Temps doux pour découvrir Chétaïbi"
            else -> when (hourOfDay) {
                in 5..11 -> "صباح مثالي لجولة ساحلية" to "Matinée idéale pour la côte"
                in 16..19 -> "أجمل لحظة لمشاهدة الغروب" to "Le plus beau moment pour le coucher du soleil"
                else -> "أجواء صافية على شواطئ شطايبي" to "Belle journée sur la côte de Chétaïbi"
            }
        }

        if (customPool.isNotEmpty()) {
            val chosen = customPool[dayOfYear % customPool.size]
            DailyMoodCover(
                moodKey = liveMood,
                imageUrl = chosen.imageUrl.trim(),
                fallbackKey = "chetaibi_hero_baie",
                badgeAr = "نبض اليوم",
                badgeFr = "Aujourd'hui",
                headlineAr = headlineAr,
                headlineFr = headlineFr,
                subtitleAr = chosen.captionAr.ifBlank { "استكشف حالة الطقس والبحر الآن" },
                subtitleFr = chosen.captionFr.ifBlank { "Voir la météo et l'état de la mer" },
                placeId = null,
            )
        } else {
            val fallbackPool = when (liveMood) {
                "rainy", "windy" -> places.filter { it.categoryId != "cat-beaches" && it.imageUrl.isNotBlank() }
                    .ifEmpty { places.filter { it.imageUrl.isNotBlank() } }
                else -> places.filter { it.categoryId == "cat-beaches" && it.imageUrl.isNotBlank() }
                    .ifEmpty { places.filter { it.imageUrl.isNotBlank() } }
            }
            val chosenPlace = if (fallbackPool.isNotEmpty()) fallbackPool[dayOfYear % fallbackPool.size] else null
            val cleanPlaceNameAr = chosenPlace?.nameAr?.replace("(رحلة مجاورة)", "")?.trim().orEmpty()
            val cleanPlaceNameFr = chosenPlace?.nameFr?.replace("(Excursion)", "", ignoreCase = true)?.trim().orEmpty()
            val distText = chosenPlace?.let { formatDistFromCenter(it, s.isArabic) }.orEmpty()
            val subAr = listOf(cleanPlaceNameAr, distText).filter { it.isNotBlank() }.joinToString(" · ")
                .ifBlank { "شواطئ ومعالم شطايبي" }
            val subFr = listOf(cleanPlaceNameFr, distText).filter { it.isNotBlank() }.joinToString(" · ")
                .ifBlank { "Plages et sites de Chétaïbi" }

            DailyMoodCover(
                moodKey = liveMood,
                imageUrl = chosenPlace?.imageUrl.orEmpty(),
                fallbackKey = chosenPlace?.imageKey ?: "chetaibi_hero_baie",
                badgeAr = "نبض اليوم",
                badgeFr = "Aujourd'hui",
                headlineAr = headlineAr,
                headlineFr = headlineFr,
                subtitleAr = subAr,
                subtitleFr = subFr,
                placeId = chosenPlace?.id,
            )
        }
    }

    val priorityCards = remember(bmsAlertActive, adminAlertEvent, weeklyAnnouncements, dailyCover, s.isArabic) {
        val list = mutableListOf<PriorityHeroCard>()
        val latestAnn = weeklyAnnouncements.firstOrNull()
        if (bmsAlertActive) {
            list.add(
                PriorityHeroCard.AlertCard(
                    title = if (adminAlertEvent != null) {
                        if (s.isArabic) adminAlertEvent.titleAr else adminAlertEvent.titleFr.ifBlank { adminAlertEvent.titleAr }
                    } else {
                        if (s.isArabic) "تنبيه جوي: رياح أو أمواج عالية على الساحل" else "Alerte météo : vents ou vagues élevés"
                    },
                    subtitle = if (s.isArabic) "اضغط لمتابعة النشرة الجوية وحالة البحر الآن" else "Appuyez pour voir la météo marine en direct",
                    actionLabel = if (s.isArabic) "تفاصيل الطقس" else "Voir la météo",
                    onClick = onOpenWeather,
                    isSevereWeather = true,
                )
            )
        } else if (latestAnn != null) {
            val annTitle = if (s.isArabic) latestAnn.titleAr else latestAnn.titleFr.ifBlank { latestAnn.titleAr }
            val annSubtitle = if (s.isArabic) "بلدية شطايبي · إعلان رسمي حديث" else "APC Chétaïbi · Nouvelle annonce officielle"
            list.add(
                PriorityHeroCard.AlertCard(
                    title = annTitle.ifBlank { if (s.isArabic) "إعلان رسمي جديد من البلدية" else "Nouvelle annonce municipale" },
                    subtitle = annSubtitle,
                    actionLabel = if (s.isArabic) "قراءة التفاصيل" else "Voir l'annonce",
                    onClick = {
                        posterDialogList = weeklyAnnouncements
                        posterIndex = 0
                    },
                    isSevereWeather = false,
                )
            )
        }
        list.add(PriorityHeroCard.DailyPhotoCard(dailyCover))
        list
    }

    val heroPagerState = rememberPagerState(initialPage = 0, pageCount = { priorityCards.size })
    val featuredListState = rememberLazyListState()
    val activeFeaturedDot by remember(featured.size) {
        derivedStateOf {
            if (featured.isEmpty()) 0
            else featuredListState.firstVisibleItemIndex.coerceIn(0, (featured.size - 1).coerceAtLeast(0))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
    ) {
        val screenW = maxWidth
        val screenH = maxHeight
        val isCompactFallback = screenH < 580.dp
        val heroCardHeight: Dp = (screenH * 0.255f).coerceIn(185.dp, 232.dp)
        val shortcutTileSize = if (screenH < 720.dp) 50.dp else 56.dp
        val featuredCardWidth: Dp = ((screenW - 40.dp - 12.dp) / 2.12f).coerceIn(145.dp, 210.dp)
        val headerBtnBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)

        val mainContent: @Composable ColumnScope.() -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = if (screenH < 720.dp) 8.dp else 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (s.isArabic) "شطايبي" else "Chétaïbi",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = if (screenH < 700.dp) 24.sp else 27.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                    Text(
                        text = greetingLine,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = headerBtnBg,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(42.dp)
                            .springClickable(scaleDown = 0.90f, pressAlpha = 0.80f, onClick = onOpenExploreSearch),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = if (s.isArabic) "بحث" else "Rechercher",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    Box {
                        Surface(
                            color = headerBtnBg,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(42.dp)
                                .springClickable(scaleDown = 0.90f, pressAlpha = 0.80f, onClick = onOpenNotifications),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = if (s.isArabic) "الإشعارات" else "Notifications",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                        if (unreadBadgeCount > 0) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(if (unreadBadgeCount > 9) 20.dp else 18.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.5.dp, canvasBg, CircleShape),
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

            HorizontalPager(
                state = heroPagerState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroCardHeight),
            ) { idx ->
                when (val card = priorityCards[idx]) {
                    is PriorityHeroCard.AlertCard -> {
                        val gradColors = if (card.isSevereWeather) {
                            listOf(Color(0xFF7F1D1D), Color(0xFFB45309))
                        } else {
                            listOf(Color(0xFF0A4D56), Color(0xFF0E6F7A))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(
                                    elevation = if (isDark) 0.dp else 8.dp,
                                    shape = RoundedCornerShape(24.dp),
                                    ambientColor = gradColors.first().copy(alpha = 0.25f),
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(gradColors))
                                .springClickable(scaleDown = 0.98f, pressAlpha = 0.95f, onClick = card.onClick)
                                .padding(18.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        color = if (card.isSevereWeather) Color(0xFFFEF08A) else Color(0xFFF97316),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (card.isSevereWeather) Icons.Default.Warning else Icons.Default.Campaign,
                                                contentDescription = null,
                                                tint = if (card.isSevereWeather) Color(0xFF78350F) else Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = if (card.isSevereWeather) {
                                                    if (s.isArabic) "تنبيه جوي" else "Alerte météo"
                                                } else {
                                                    if (s.isArabic) "جديد من البلدية" else "Nouveau · APC"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (card.isSevereWeather) Color(0xFF78350F) else Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }

                                    Surface(
                                        color = Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                        modifier = Modifier.springClickable(scaleDown = 0.94f, onClick = onOpenWeather),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            AnimatedWeatherGraphic(
                                                code = weather?.current?.weatherCode ?: 1,
                                                isDay = weather?.current?.isDay ?: true,
                                                isLightCard = false,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = card.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 18.sp,
                                            lineHeight = 24.sp,
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = card.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.82f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = card.actionLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = gradColors.first(),
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        )
                                    }
                                    if (priorityCards.size > 1) {
                                        PriorityPagerDots(count = priorityCards.size, activeIndex = heroPagerState.currentPage)
                                    }
                                }
                            }
                        }
                    }

                    is PriorityHeroCard.DailyPhotoCard -> {
                        val cover = card.cover
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(
                                    elevation = if (isDark) 0.dp else 8.dp,
                                    shape = RoundedCornerShape(24.dp),
                                    ambientColor = Color(0xFF0A2A38).copy(alpha = 0.16f),
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(palette.heroGradient))
                                .springClickable(scaleDown = 0.98f, pressAlpha = 0.96f) {
                                    if (cover.placeId != null) onOpenPlace(cover.placeId) else onOpenWeather()
                                },
                        ) {
                            PlaceMediaImage(
                                imageUrl = cover.imageUrl,
                                fallbackKey = cover.fallbackKey,
                                serverApiBase = serverApiBase,
                                contentDescription = if (s.isArabic) cover.headlineAr else cover.headlineFr,
                                modifier = Modifier.fillMaxSize(),
                            )

                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.46f to Color.Transparent,
                                            0.76f to Color(0xFF031722).copy(alpha = 0.45f),
                                            1.0f to Color(0xFF031722).copy(alpha = 0.86f),
                                        )
                                    ),
                            )

                            Surface(
                                color = Color(0xFF031722).copy(alpha = 0.46f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                                    .springClickable(scaleDown = 0.94f, onClick = onOpenWeather),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    AnimatedWeatherGraphic(
                                        code = weather?.current?.weatherCode ?: 1,
                                        isDay = weather?.current?.isDay ?: true,
                                        isLightCard = false,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = weatherPillText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        color = palette.primary.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = if (s.isArabic) cover.badgeAr else cover.badgeFr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                    Text(
                                        text = if (s.isArabic) cover.headlineAr else cover.headlineFr,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (s.isArabic) cover.subtitleAr else cover.subtitleFr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.92f),
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            imageVector = if (s.isArabic) Icons.AutoMirrored.Filled.KeyboardArrowLeft
                                            else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.90f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }

                                if (priorityCards.size > 1) {
                                    PriorityPagerDots(count = priorityCards.size, activeIndex = heroPagerState.currentPage)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (screenH < 720.dp) 14.dp else 18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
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
                    DuotoneMapIcon(primary = palette.primary, accent = palette.accent, modifier = Modifier.size(32.dp))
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
                    DuotoneDirectoryIcon(primary = palette.primary, accent = palette.secondary, modifier = Modifier.size(31.dp))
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
                    DuotoneAnnouncementsIcon(primary = palette.primary, accent = palette.accent, modifier = Modifier.size(32.dp))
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
                    DuotoneCitizenVoiceIcon(primary = palette.emerald, accent = palette.accent, modifier = Modifier.size(31.dp))
                }
            }

            Spacer(modifier = Modifier.height(if (screenH < 720.dp) 14.dp else 18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .let { mod -> if (isCompactFallback) mod.height(250.dp) else mod.weight(1f) },
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    LazyRow(
                        state = featuredListState,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .heightIn(min = 165.dp),
                    ) {
                        itemsIndexed(featured, key = { _, p -> p.id }) { _, place ->
                            val cleanName = (if (s.isArabic) place.nameAr else place.nameFr)
                                .replace("(رحلة مجاورة)", "")
                                .replace("(Excursion)", "", ignoreCase = true)
                                .trim()
                            val distLabel = remember(place.latitude, place.longitude, s.isArabic) {
                                formatDistFromCenter(place, s.isArabic)
                            }

                            Box(
                                modifier = Modifier
                                    .width(featuredCardWidth)
                                    .fillMaxSize()
                                    .springClickable(scaleDown = 0.97f, pressAlpha = 0.96f) { onOpenPlace(place.id) }
                                    .shadow(
                                        elevation = if (isDark) 0.dp else 6.dp,
                                        shape = RoundedCornerShape(20.dp),
                                        ambientColor = Color(0xFF0A2A38).copy(alpha = 0.14f),
                                    )
                                    .clip(RoundedCornerShape(20.dp)),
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
                                                0.0f to Color.Transparent,
                                                0.52f to Color.Transparent,
                                                1.0f to Color(0xFF03141E).copy(alpha = 0.88f),
                                            )
                                        ),
                                )

                                if (distLabel.isNotBlank()) {
                                    Surface(
                                        color = Color(0xFF031722).copy(alpha = 0.44f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp),
                                            )
                                            Text(
                                                text = distLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = cleanName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.5.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }

                    if (featured.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            featured.forEachIndexed { idx, _ ->
                                val active = activeFeaturedDot == idx
                                val dotW by animateDpAsState(
                                    targetValue = if (active) 22.dp else 7.dp,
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
                                            scope.launch { featuredListState.animateScrollToItem(idx) }
                                        }
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(92.dp),
            )
        }

        if (isCompactFallback) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { mainContent() }
        } else {
            Column(modifier = Modifier.fillMaxSize()) { mainContent() }
        }
    }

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

private fun formatDistFromCenter(place: PlaceEntity, isArabic: Boolean): String {
    val lat = place.latitude ?: return ""
    val lon = place.longitude ?: return ""
    val km = GeoUtils.haversineKm(CHETAIBI_CENTER_LAT, CHETAIBI_CENTER_LON, lat, lon)
    if (km < 0.05) return if (isArabic) "وسط المدينة" else "Centre"
    val formatted = String.format(Locale.US, "%.1f", km)
    return if (isArabic) "$formatted كم" else "$formatted km"
}

@Composable
private fun PriorityPagerDots(count: Int, activeIndex: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until count) {
            val active = i == activeIndex
            Box(
                modifier = Modifier
                    .size(width = if (active) 14.dp else 6.dp, height = 6.dp)
                    .clip(CircleShape)
                    .background(if (active) Color.White else Color.White.copy(alpha = 0.42f)),
            )
        }
    }
}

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
    val bgTop = if (isDark) accent.copy(alpha = 0.34f) else accent.copy(alpha = 0.22f)
    val bgBottom = if (isDark) accent.copy(alpha = 0.16f) else accent.copy(alpha = 0.08f)
    val borderColor = if (badgeCount > 0) accent.copy(alpha = 0.72f)
    else if (isDark) accent.copy(alpha = 0.34f)
    else accent.copy(alpha = 0.38f)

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
                        elevation = if (isDark) 0.dp else 6.dp,
                        shape = RoundedCornerShape(19.dp),
                        ambientColor = accent.copy(alpha = 0.28f),
                        spotColor = accent.copy(alpha = 0.32f),
                    )
                    .clip(RoundedCornerShape(19.dp))
                    .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                    .border(1.5.dp, borderColor, RoundedCornerShape(19.dp)),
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
