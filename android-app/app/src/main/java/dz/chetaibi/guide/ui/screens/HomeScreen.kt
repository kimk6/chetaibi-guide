package dz.chetaibi.guide.ui.screens

import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.ui.graphics.vector.ImageVector
import dz.chetaibi.guide.ui.components.NoticeDetailBottomSheet
import dz.chetaibi.guide.ui.components.noticeStyleFor
import dz.chetaibi.guide.ui.components.resolveNoticeDisplayTitle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.graphicsLayer
import dz.chetaibi.guide.ui.components.HeroNoticeCustomIcon
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private data class HeroNoticeItem(
    val key: String,
    val iconType: String,
    val accentColor: Color,
    val phrase: String,
    val actionLabel: String,
    val onClick: () -> Unit,
)

private fun isGenericShortAnnouncementTitle(raw: String): Boolean {
    val normalized = raw.trim()
        .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
        .replace("ة", "ه").replace("ى", "ي")
        .lowercase()
    if (normalized.isEmpty()) return true
    val words = normalized.split(Regex("\\s+")).filter { it.isNotBlank() }
    val genericSingles = setOf(
        "اعلان", "اعلانات", "استشاره", "مزايده", "مناقصه", "دعوه", "بلاغ", "تنويه", "توضيح",
        "annonce", "avis", "consultation", "appel",
    )
    if (words.size == 1 && words[0] in genericSingles) return true
    if (words.size == 2 && words[0] in genericSingles && words[1] in setOf("هام", "عاجل", "جديد", "بلدي", "رسمي", "مفتوحه", "رقم")) return true
    return false
}

@Composable
fun HomeScreen(
    categories: List<CategoryEntity>,
    places: List<PlaceEntity>,
    events: List<EventEntity>,
    announcements: List<AnnouncementEntity>,
    seenAnnouncementIds: Set<String>,
    seenEventIds: Set<String> = emptySet(),
    heroDismissedAnnIds: Set<String> = emptySet(),
    municipality: MunicipalityProfileEntity?,
    thenAndNow: List<ThenAndNowEntity>,
    weather: WeatherResponseDto?,
    weatherLoading: Boolean,
    heroMoodImages: List<HeroMoodImageDto> = emptyList(),
    heroCustomSubtitle: String = "",
    heroReady: Boolean = true,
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
    onEventSeen: (String) -> Unit = {},
    onEventsSeen: (Collection<String>) -> Unit = {},
    onDismissHeroAnnouncements: (Collection<String>) -> Unit = {},
) {
    val palette = LocalChetaibiPalette.current
    val canvasBg = MaterialTheme.colorScheme.background
    val isDark = canvasBg.luminance() < 0.5f

    LaunchedEffect(Unit) {
        onHeroVisibilityChanged(true)
    }

    val calendar = remember { Calendar.getInstance() }
    val dayOfYear = remember { calendar.get(Calendar.DAY_OF_YEAR) }
    val hourOfDay = remember { calendar.get(Calendar.HOUR_OF_DAY) }

    val categoryNameMap = remember(categories, s.isArabic) {
        categories.associate { cat -> cat.id to (if (s.isArabic) cat.nameAr else cat.nameFr) }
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

    var posterIndex by remember { mutableStateOf<Int?>(null) }
    var posterDialogList by remember { mutableStateOf<List<AnnouncementEntity>>(emptyList()) }
    var selectedNoticeEvent by remember { mutableStateOf<EventEntity?>(null) }
    val unseenWeeklyAnnouncements = remember(weeklyAnnouncements, seenAnnouncementIds) {
        weeklyAnnouncements.filter { !seenAnnouncementIds.contains(it.id) }
    }
    val unseenActiveEvents = remember(activeEvents, seenEventIds) {
        activeEvents.filter { !seenEventIds.contains(it.id) }
    }
    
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

    val selectedHeroVisual = remember(liveMood, heroMoodImages, places, dayOfYear, hourOfDay, s.isArabic) {
        val customPool = heroMoodImages.filter {
            it.isPublished && it.mood.equals(liveMood, ignoreCase = true) && it.imageUrl.isNotBlank()
        }
        val defaultMoodLineAr = when (liveMood) {
            "rainy" -> "أجواء ممطرة وهادئة اليوم"
            "windy" -> "البحر هائج · توخّ الحذر اليوم"
            "cloudy" -> "أجواء غائمة ولطيفة اليوم"
            else -> when (hourOfDay) {
                in 5..11 -> "صباح مشمس وجميل اليوم"
                in 16..19 -> "أمسية هادئة ولطيفة اليوم"
                else -> "الجو جميل ومشمس اليوم"
            }
        }
        val defaultMoodLineFr = when (liveMood) {
            "rainy" -> "Douce ambiance pluvieuse aujourd'hui"
            "windy" -> "Mer agitée · Soyez prudents"
            "cloudy" -> "Temps doux et nuageux aujourd'hui"
            else -> when (hourOfDay) {
                in 5..11 -> "Belle matinée ensoleillée"
                in 16..19 -> "Soirée douce et paisible"
                else -> "Il fait beau aujourd'hui"
            }
        }

        if (customPool.isNotEmpty()) {
            val chosen = customPool[dayOfYear % customPool.size]
            val line = if (s.isArabic) {
                chosen.captionAr.trim().ifBlank { defaultMoodLineAr }
            } else {
                chosen.captionFr.trim().ifBlank { chosen.captionAr.trim().ifBlank { defaultMoodLineFr } }
            }
            Triple(chosen.imageUrl.trim(), "chetaibi_hero_baie", line)
        } else {
            val fallbackPool = when (liveMood) {
                "rainy", "windy" -> places.filter { it.categoryId != "cat-beaches" && it.imageUrl.isNotBlank() }
                    .ifEmpty { places.filter { it.imageUrl.isNotBlank() } }
                else -> places.filter { it.categoryId == "cat-beaches" && it.imageUrl.isNotBlank() }
                    .ifEmpty { places.filter { it.imageUrl.isNotBlank() } }
            }
            val chosenPlace = if (fallbackPool.isNotEmpty()) fallbackPool[dayOfYear % fallbackPool.size] else null
            val line = if (s.isArabic) defaultMoodLineAr else defaultMoodLineFr
            Triple(chosenPlace?.imageUrl.orEmpty(), chosenPlace?.imageKey ?: "chetaibi_hero_baie", line)
        }
    }

    val heroActiveAnnouncements = remember(weeklyAnnouncements, seenAnnouncementIds, heroDismissedAnnIds) {
        weeklyAnnouncements.filter {
            !seenAnnouncementIds.contains(it.id) && !heroDismissedAnnIds.contains(it.id)
        }
    }

    val heroNotices: List<HeroNoticeItem> = remember(
        severeWeatherWarning,
        heroActiveAnnouncements,
        weeklyAnnouncements,
        unseenWeeklyAnnouncements,
        unseenActiveEvents,
        s.isArabic,
    ) {
        val urgentList = unseenActiveEvents.filter { it.eventType.equals("urgent", ignoreCase = true) }
        val alertList = unseenActiveEvents.filter { it.eventType.equals("alert", ignoreCase = true) }
        val noticeList = unseenActiveEvents.filter {
            it.eventType.equals("notice", ignoreCase = true) || it.eventType.equals("info", ignoreCase = true)
        }
        val noteList = unseenActiveEvents.filter {
            it.eventType.equals("note", ignoreCase = true) ||
                it.eventType.equals("heritage", ignoreCase = true) ||
                it.eventType.equals("season", ignoreCase = true)
        }
        val eventList = unseenActiveEvents.filter {
            it.eventType.equals("event", ignoreCase = true) || it.eventType.equals("festival", ignoreCase = true)
        }

        val firstUrgent = urgentList.firstOrNull()
        val firstAnn = heroActiveAnnouncements.firstOrNull()
        val firstAlert = alertList.firstOrNull()
        val firstNotice = noticeList.firstOrNull()
        val firstNote = noteList.firstOrNull()
        val firstEvent = eventList.firstOrNull()

        buildList {
            if (firstUrgent != null) add(HeroNoticeItem(
                key = "urgent_${firstUrgent.id}",
                iconType = "urgent",
                accentColor = Color(0xFFF87171),
                phrase = if (s.isArabic) "تحذير عاجل من البلدية" else "Alerte urgente de la commune",
                actionLabel = "",
                onClick = {
                    onEventsSeen(urgentList.map { it.id })
                    selectedNoticeEvent = firstUrgent
                },
            ))
            if (severeWeatherWarning) add(HeroNoticeItem(
                key = "weather_alert",
                iconType = "urgent",
                accentColor = Color(0xFFFBBF24),
                phrase = if (s.isArabic) "تحذير جوي · البحر هائج اليوم" else "Alerte météo · Mer agitée",
                actionLabel = "",
                onClick = onOpenWeather,
            ))
            if (firstAnn != null) {
                val isConsultation = firstAnn.titleAr.contains("استشار") || firstAnn.titleFr.contains("consultation", ignoreCase = true)
                add(HeroNoticeItem(
                    key = "ann_${firstAnn.id}",
                    iconType = "announcement",
                    accentColor = Color(0xFFFB923C),
                    phrase = if (s.isArabic) {
                        if (isConsultation) "استشارة جديدة من البلدية" else "إعلان جديد من البلدية"
                    } else {
                        "Nouvelle annonce de la commune"
                    },
                    actionLabel = "",
                    onClick = {
                        onDismissHeroAnnouncements(weeklyAnnouncements.map { it.id })
                        posterDialogList = unseenWeeklyAnnouncements.ifEmpty { weeklyAnnouncements }
                        posterIndex = 0
                    },
                ))
            }
            if (firstAlert != null) add(HeroNoticeItem(
                key = "alert_${firstAlert.id}",
                iconType = "alert",
                accentColor = Color(0xFFFBBF24),
                phrase = if (s.isArabic) "تنبيه مهم من البلدية" else "Avis important de la commune",
                actionLabel = "",
                onClick = {
                    onEventsSeen(alertList.map { it.id })
                    selectedNoticeEvent = firstAlert
                },
            ))
            if (firstNotice != null) add(HeroNoticeItem(
                key = "notice_${firstNotice.id}",
                iconType = "notice",
                accentColor = Color(0xFF38BDF8),
                phrase = if (s.isArabic) "تنويه جديد من البلدية" else "Nouvelle note de la commune",
                actionLabel = "",
                onClick = {
                    onEventsSeen(noticeList.map { it.id })
                    selectedNoticeEvent = firstNotice
                },
            ))
            if (firstNote != null) add(HeroNoticeItem(
                key = "note_${firstNote.id}",
                iconType = "note",
                accentColor = Color(0xFF34D399),
                phrase = if (s.isArabic) "ملاحظة جديدة من البلدية" else "Nouvelle remarque de la commune",
                actionLabel = "",
                onClick = {
                    onEventsSeen(noteList.map { it.id })
                    selectedNoticeEvent = firstNote
                },
            ))
            if (firstEvent != null) add(HeroNoticeItem(
                key = "event_${firstEvent.id}",
                iconType = "event",
                accentColor = Color(0xFFC084FC),
                phrase = if (s.isArabic) "فعالية جديدة قادمة" else "Nouvel événement à venir",
                actionLabel = "",
                onClick = {
                    onEventsSeen(eventList.map { it.id })
                    selectedNoticeEvent = firstEvent
                },
            ))
        }
    }

    var noticeIndex by remember(heroNotices.size) { mutableIntStateOf(0) }
    val safeNoticeIdx = if (heroNotices.isNotEmpty()) noticeIndex.coerceIn(0, heroNotices.lastIndex) else 0
    val activeHeroNotice = heroNotices.getOrNull(safeNoticeIdx)

    val heroMainTitle = if (s.isArabic) "اكتشف شطايبي" else "Découvrez Chétaïbi"
    val defaultHeroTagline = if (s.isArabic) "جوهرة الساحل الشرقي الجزائري" else "Perle de la côte est algérienne"
    val bottomSubtitleText = heroCustomSubtitle.trim().ifBlank { defaultHeroTagline }
    var introFinished by remember { mutableStateOf(typewriterDone) }
    var typedTitleChars by remember(heroMainTitle) { mutableIntStateOf(if (typewriterDone) heroMainTitle.length else 0) }
    var typedIntroSubChars by remember(bottomSubtitleText) { mutableIntStateOf(if (typewriterDone) bottomSubtitleText.length else 0) }

    LaunchedEffect(Unit) {
        if (!typewriterDone) {
            typedTitleChars = 0
            typedIntroSubChars = 0
            for (i in 1..heroMainTitle.length) {
                typedTitleChars = i
                delay(45)
            }
            delay(180)
            for (i in 1..bottomSubtitleText.length) {
                typedIntroSubChars = i
                delay(32)
            }
            introFinished = true
            onTypewriterDone()
        }
    }

    var typedNoticeChars by remember { mutableIntStateOf(0) }
    var noticeArrowVisible by remember { mutableStateOf(false) }

    LaunchedEffect(activeHeroNotice?.key, heroNotices.size) {
        val current = activeHeroNotice
        if (current != null) {
            typedNoticeChars = 0
            noticeArrowVisible = false
            for (i in 1..current.phrase.length) {
                typedNoticeChars = i
                delay(40)
            }
            noticeArrowVisible = true
            if (heroNotices.size > 1) {
                delay(4800)
                noticeArrowVisible = false
                delay(220)
                noticeIndex = (safeNoticeIdx + 1) % heroNotices.size
            }
        } else {
            typedNoticeChars = 0
            noticeArrowVisible = false
        }
    }

    val noticeArrowAlpha by animateFloatAsState(
        targetValue = if (noticeArrowVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = LinearEasing),
        label = "heroNoticeArrowFade",
    )

    val inf = rememberInfiniteTransition(label = "gentleWaves")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart),
        label = "coastalWavePhase",
    )

    val heroTextShadow = remember {
        Shadow(
            color = Color(0xFF02131C).copy(alpha = 0.65f),
            offset = Offset(0f, 2f),
            blurRadius = 8f,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
    ) {
        val screenW = maxWidth
        val screenH = maxHeight
        val isCompactFallback = screenH < 640.dp
        val heroHeight: Dp = (screenH * 0.355f).coerceIn(255.dp, 320.dp)
        val waveHeight = 38.dp
        val shortcutTileSize = if (screenH < 720.dp) 48.dp else 54.dp
        val featuredCardWidth: Dp = ((screenW - 40.dp - 12.dp) / 2.12f).coerceIn(148.dp, 212.dp)
        val featuredCardHeight: Dp = (screenH * 0.245f).coerceIn(172.dp, 212.dp)
        
        val mainContent: @Composable ColumnScope.() -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .background(Brush.linearGradient(palette.heroGradient)),
            ) {
                if (heroReady) {
                PlaceMediaImage(
                    imageUrl = selectedHeroVisual.first,
                    fallbackKey = selectedHeroVisual.second,
                    serverApiBase = serverApiBase,
                    contentDescription = if (s.isArabic) "دليل شطايبي" else "Guide Chétaïbi",
                    modifier = Modifier.fillMaxSize(),
                )
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xFF031D2B).copy(alpha = 0.54f),
                                0.30f to Color(0xFF031D2B).copy(alpha = 0.22f),
                                0.52f to Color.Transparent,
                                0.76f to Color(0xFF031722).copy(alpha = 0.58f),
                                1.0f to Color(0xFF02111A).copy(alpha = 0.78f),
                            )
                        ),
                )

                val curWeather = weather?.current
                val marWeather = weather?.marine
                val weatherCode = curWeather?.weatherCode ?: 1
                val weatherShortLabel = when {
                    weatherCode >= 95 -> if (s.isArabic) "جو عاصف" else "Orageux"
                    weatherCode in 51..94 -> if (s.isArabic) "جو ممطر" else "Pluvieux"
                    weatherCode in 45..48 -> if (s.isArabic) "ضباب خفيف" else "Brumeux"
                    weatherCode in 2..44 -> if (s.isArabic) "جو غائم" else "Nuageux"
                    else -> if (s.isArabic) "جو صافي" else "Clair"
                }
                val marineWaveHeight = marWeather?.waveHeight ?: 0.0
                val windSpeed = curWeather?.windSpeed ?: 0.0
                val (seaStatusLabel, seaStatusColor) = when {
                    marineWaveHeight >= 1.8 || windSpeed >= 35.0 -> (if (s.isArabic) "بحر هائج" else "Mer agitée") to Color(0xFFF87171)
                    marineWaveHeight >= 0.9 || windSpeed >= 20.0 -> (if (s.isArabic) "بحر متوسط" else "Mer modérée") to Color(0xFFFBBF24)
                    else -> (if (s.isArabic) "بحر هادئ" else "Mer calme") to Color(0xFF34D399)
                }
                val todaySunsetRaw = weather?.daily?.firstOrNull()?.sunset.orEmpty()
                val nextSunriseRaw = (weather?.daily?.getOrNull(1)?.sunrise ?: weather?.daily?.firstOrNull()?.sunrise).orEmpty()
                val extractHm: (String) -> String = { raw ->
                    val afterT = raw.substringAfter('T', raw).trim()
                    if (afterT.length >= 5 && afterT[2] == ':') afterT.take(5) else ""
                }
                val todaySunsetHm = extractHm(todaySunsetRaw)
                val nextSunriseHm = extractHm(nextSunriseRaw)
                val nowMinutes = hourOfDay * 60 + calendar.get(Calendar.MINUTE)
                val sunsetMinutes = todaySunsetHm.split(":").let { parts ->
                    val h = parts.getOrNull(0)?.toIntOrNull()
                    val m = parts.getOrNull(1)?.toIntOrNull()
                    if (h != null && m != null) h * 60 + m else null
                }
                val isSunriseMode = sunsetMinutes != null && nowMinutes >= sunsetMinutes
                val sunEventLabel = if (isSunriseMode) {
                    if (s.isArabic) "الشروق" else "Lever"
                } else {
                    if (s.isArabic) "الغروب" else "Coucher"
                }
                val sunEventTime = (if (isSunriseMode) nextSunriseHm else todaySunsetHm).ifBlank { "--:--" }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .align(Alignment.TopCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = Color(0xFF031722).copy(alpha = 0.44f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .height(42.dp)
                            .springClickable(scaleDown = 0.96f, pressAlpha = 0.88f, onClick = onOpenWeather),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                AnimatedWeatherGraphic(
                                    code = weatherCode,
                                    isDay = curWeather?.isDay ?: true,
                                    isLightCard = false,
                                    modifier = Modifier.size(18.dp),
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = curWeather?.temperature?.let { "${it.roundToInt()}°" }
                                            ?: if (weatherLoading) "…" else "—°",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Text(
                                    text = weatherShortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(Color.White.copy(alpha = 0.20f)),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                HeroSeaWaveIcon(
                                    tint = seaStatusColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = seaStatusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    color = seaStatusColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(Color.White.copy(alpha = 0.20f)),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                HeroSunHorizonIcon(
                                    isSunrise = isSunriseMode,
                                    tint = Color(0xFFFCD34D),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = sunEventLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = sunEventTime,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = activeHeroNotice?.key,
                        transitionSpec = {
                            fadeIn(tween(420)) togetherWith fadeOut(tween(320))
                        },
                        label = "heroTopNoticeSlot",
                    ) { _ ->
                        val notice = activeHeroNotice
                        if (notice != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springClickable(scaleDown = 0.96f, pressAlpha = 0.86f) {
                                        notice.onClick()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(contentAlignment = Alignment.CenterStart) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.graphicsLayer { alpha = 0f },
                                    ) {
                                        Spacer(modifier = Modifier.size(16.dp))
                                        Text(
                                            text = notice.phrase,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.size(16.dp))
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        LivePulsingDot(color = notice.accentColor)
                                        Text(
                                            text = notice.phrase.take(typedNoticeChars),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                shadow = heroTextShadow,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .graphicsLayer { alpha = noticeArrowAlpha },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }


                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = waveHeight + 10.dp, start = 20.dp, end = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = heroMainTitle.take(typedTitleChars),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = if (screenH < 700.dp) 23.sp else 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Black,
                            shadow = heroTextShadow,
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    Text(
                        text = bottomSubtitleText.take(
                            if (introFinished) bottomSubtitleText.length else typedIntroSubChars
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = heroTextShadow,
                        ),
                        color = Color.White.copy(alpha = 0.94f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }


                GentleCoastalWavesDivider(
                    phase = wavePhase,
                    canvasBg = canvasBg,
                    crestTintA = palette.primary,
                    crestTintB = palette.secondary,
                    isDark = isDark,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(waveHeight),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
                    DuotoneMapIcon(primary = palette.primary, accent = palette.accent, modifier = Modifier.size(30.dp))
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
                    DuotoneDirectoryIcon(primary = palette.primary, accent = palette.secondary, modifier = Modifier.size(29.dp))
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
                    DuotoneAnnouncementsIcon(primary = palette.primary, accent = palette.accent, modifier = Modifier.size(30.dp))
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
                    DuotoneCitizenVoiceIcon(primary = palette.emerald, accent = palette.accent, modifier = Modifier.size(29.dp))
                }
            }

            Surface(
                color = if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = if (isDark) 0.dp else 3.dp,
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp)
                    .height(46.dp)
                    .springClickable(scaleDown = 0.98f, pressAlpha = 0.90f, onClick = onOpenExploreSearch),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (s.isArabic) "ابحث عن شاطئ، معلم أو خدمة..." else "Rechercher une plage, un lieu ou service...",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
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
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().height(featuredCardHeight),
                    ) {
                        itemsIndexed(featured, key = { _, p -> p.id }) { _, place ->
                            val cleanName = (if (s.isArabic) place.nameAr else place.nameFr)
                                .replace("(رحلة مجاورة)", "")
                                .replace("(Excursion)", "", ignoreCase = true)
                                .trim()
                            val catLabel = categoryNameMap[place.categoryId].orEmpty()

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
                                                0.54f to Color.Transparent,
                                                1.0f to Color(0xFF03141E).copy(alpha = 0.88f),
                                            )
                                        ),
                                )

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    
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
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(94.dp),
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

    selectedNoticeEvent?.let { evt ->
        NoticeDetailBottomSheet(
            event = evt,
            isArabic = s.isArabic,
            onDismiss = { selectedNoticeEvent = null },
        )
    }
}

@Composable
private fun HeroSeaWaveIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round)

        val upperWave = Path().apply {
            moveTo(w * 0.08f, h * 0.38f)
            cubicTo(w * 0.24f, h * 0.20f, w * 0.38f, h * 0.20f, w * 0.50f, h * 0.38f)
            cubicTo(w * 0.62f, h * 0.56f, w * 0.76f, h * 0.56f, w * 0.92f, h * 0.38f)
        }
        val lowerWave = Path().apply {
            moveTo(w * 0.08f, h * 0.70f)
            cubicTo(w * 0.24f, h * 0.52f, w * 0.38f, h * 0.52f, w * 0.50f, h * 0.70f)
            cubicTo(w * 0.62f, h * 0.88f, w * 0.76f, h * 0.88f, w * 0.92f, h * 0.70f)
        }

        drawPath(path = upperWave, color = tint, style = stroke)
        drawPath(path = lowerWave, color = tint.copy(alpha = 0.78f), style = stroke)
    }
}

@Composable
private fun HeroSunHorizonIcon(
    isSunrise: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.10f
        val horizonY = h * 0.74f

        drawLine(
            color = tint.copy(alpha = 0.88f),
            start = Offset(w * 0.10f, horizonY),
            end = Offset(w * 0.90f, horizonY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )

        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, horizonY - h * 0.22f),
            size = androidx.compose.ui.geometry.Size(w * 0.44f, h * 0.44f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )

        drawLine(
            color = tint.copy(alpha = 0.90f),
            start = Offset(w * 0.16f, h * 0.52f),
            end = Offset(w * 0.24f, h * 0.57f),
            strokeWidth = strokeW * 0.9f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint.copy(alpha = 0.90f),
            start = Offset(w * 0.84f, h * 0.52f),
            end = Offset(w * 0.76f, h * 0.57f),
            strokeWidth = strokeW * 0.9f,
            cap = StrokeCap.Round,
        )

        val arrowPath = Path().apply {
            if (isSunrise) {
                moveTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.50f, h * 0.39f)
                moveTo(w * 0.39f, h * 0.27f)
                lineTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.61f, h * 0.27f)
            } else {
                moveTo(w * 0.50f, h * 0.39f)
                lineTo(w * 0.50f, h * 0.16f)
                moveTo(w * 0.39f, h * 0.28f)
                lineTo(w * 0.50f, h * 0.39f)
                lineTo(w * 0.61f, h * 0.28f)
            }
        }
        drawPath(
            path = arrowPath,
            color = tint,
            style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun LivePulsingDot(color: Color) {
    val pulse = rememberInfiniteTransition(label = "liveDotPulse")
    val haloScale by pulse.animateFloat(
        initialValue = 0.7f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "liveDotHaloScale",
    )
    val haloAlpha by pulse.animateFloat(
        initialValue = 0.65f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "liveDotHaloAlpha",
    )
    Box(
        modifier = Modifier.size(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension * 0.24f
            drawCircle(
                color = color.copy(alpha = haloAlpha),
                radius = baseRadius * haloScale,
            )
            drawCircle(
                color = color,
                radius = baseRadius,
            )
        }
    }
}

@Composable
private fun GentleCoastalWavesDivider(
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

        val backPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.36f +
                    sin(t * PI * 2.0 + phase * 0.8).toFloat() * (h * 0.16f) +
                    sin(t * PI * 3.5 - phase * 0.4).toFloat() * (h * 0.05f)
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = backPath,
            color = if (isDark) crestTintA.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.36f),
        )

        val midPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.54f +
                    sin(t * PI * 2.0 - phase * 1.0 + 1.1).toFloat() * (h * 0.14f)
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = midPath,
            color = if (isDark) crestTintB.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.60f),
        )

        val crestStrokePath = Path()
        val frontPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.72f +
                    sin(t * PI * 1.85 + phase * 0.65 + 2.2).toFloat() * (h * 0.12f)
                lineTo(x, y)
                if (i == 0) crestStrokePath.moveTo(x, y) else crestStrokePath.lineTo(x, y)
            }
            lineTo(w, h + 2f)
            lineTo(0f, h + 2f)
            close()
        }
        drawPath(path = frontPath, color = canvasBg)

        drawPath(
            path = crestStrokePath,
            brush = Brush.horizontalGradient(
                listOf(
                    crestTintA.copy(alpha = 0.06f),
                    crestTintA.copy(alpha = if (isDark) 0.50f else 0.34f),
                    crestTintB.copy(alpha = if (isDark) 0.46f else 0.40f),
                    crestTintA.copy(alpha = 0.06f),
                )
            ),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round),
        )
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
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(tileSize)
                    .shadow(
                        elevation = if (isDark) 0.dp else 6.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = accent.copy(alpha = 0.28f),
                        spotColor = accent.copy(alpha = 0.32f),
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                    .border(1.5.dp, borderColor, RoundedCornerShape(18.dp)),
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
