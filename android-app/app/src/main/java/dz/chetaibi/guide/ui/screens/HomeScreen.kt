package dz.chetaibi.guide.ui.screens

import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.ui.graphics.vector.ImageVector
import dz.chetaibi.guide.ui.components.NoticeDetailBottomSheet
import dz.chetaibi.guide.ui.components.noticeStyleFor
import dz.chetaibi.guide.ui.components.resolveNoticeDisplayTitle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.graphicsLayer
import dz.chetaibi.guide.ui.components.HeroNoticeCustomIcon
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.drawscope.Stroke; import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import dz.chetaibi.guide.R
import androidx.compose.ui.text.PlatformTextStyle; import androidx.compose.ui.text.font.FontWeight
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
    
    onOpenDirectory: () -> Unit = {},
    onOpenReport: () -> Unit = {},
    onOpenAnnouncementsArchive: () -> Unit = {},
    onAnnouncementSeen: (String) -> Unit,
    onEventSeen: (String) -> Unit = {},
    onEventsSeen: (Collection<String>) -> Unit = {},
    onDismissHeroAnnouncements: (Collection<String>) -> Unit = {},
) {
    val palette = LocalChetaibiPalette.current
    val baseBg = MaterialTheme.colorScheme.background
    val isDark = baseBg.luminance() < 0.5f
    val canvasBg = if (isDark) baseBg else Color(0xFFEDF2F7)

    LaunchedEffect(Unit) {
        onHeroVisibilityChanged(true)
    }

    val calendar = remember { Calendar.getInstance() }
    val dayOfYear = remember { calendar.get(Calendar.DAY_OF_YEAR) }
    val hourOfDay = remember { calendar.get(Calendar.HOUR_OF_DAY) }
    val minuteOfHour = remember { calendar.get(Calendar.MINUTE) }
    val currentMonth = remember { calendar.get(Calendar.MONTH) }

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
    var showAlertsSheet by remember { mutableStateOf(false) }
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

        LaunchedEffect(Unit) {
        if (!typewriterDone) {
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
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "coastalWavePhase",
    )

    val heroTextShadow = remember {
        Shadow(
            color = Color(0xFF02131C).copy(alpha = 0.72f),
            offset = Offset(0f, 2f),
            blurRadius = 12f,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
    ) {
        val screenW = maxWidth
        val screenH = maxHeight
        val heroHeight: Dp = (screenH * 0.415f).coerceIn(294.dp, 364.dp)
        val sheetOverlap: Dp = 18.dp
        val shortcutTileSize = if (screenH < 720.dp) 48.dp else 54.dp
        val featuredCardWidth: Dp = ((screenW - 40.dp - 12.dp) / 2.12f).coerceIn(148.dp, 212.dp)
        val featuredCardHeight: Dp = (screenH * 0.292f).coerceIn(210.dp, 256.dp)
                val heroSlides = remember(heroMoodImages, places, s.isArabic) {
            val adminSlides = heroMoodImages.filter { it.isPublished && it.imageUrl.isNotBlank() }.sortedBy { it.sortOrder }.map { item ->
                val t = if (s.isArabic) item.captionAr.trim() else item.captionFr.trim().ifBlank { item.captionAr.trim() }
                val sub = if (s.isArabic) item.subtitleAr.trim() else item.subtitleFr.trim().ifBlank { item.subtitleAr.trim() }
                val ctaL = if (s.isArabic) item.ctaLabelAr.trim() else item.ctaLabelFr.trim().ifBlank { item.ctaLabelAr.trim() }
                val ctaT = item.ctaTarget.trim()
                HeroSlideItem(id = item.id, imageUrl = item.imageUrl.trim(), fallbackKey = "chetaibi_hero_baie", title = t, subtitle = sub, ctaLabel = ctaL, ctaTarget = ctaT)
            }
            if (adminSlides.isNotEmpty()) adminSlides
            else places.filter { it.imageUrl.isNotBlank() }.take(4).map { p -> HeroSlideItem(id = "place_${p.id}", imageUrl = p.imageUrl.trim(), fallbackKey = p.imageKey, title = "", subtitle = "") }.ifEmpty { listOf(HeroSlideItem(id = "default_bay", imageUrl = "", fallbackKey = "chetaibi_hero_baie", title = "", subtitle = "")) }
        }
        var heroSlideIndex by remember(heroSlides.size) { mutableIntStateOf(0) }
        var heroSwipeTick by remember { mutableIntStateOf(0) }
        val safeSlideIdx = heroSlideIndex.coerceIn(0, heroSlides.lastIndex.coerceAtLeast(0))
        val activeHeroSlide = heroSlides[safeSlideIdx]
        val uriHandler = LocalUriHandler.current
        val triggerHeroCta: (String) -> Unit = { raw -> when { raw == "map" -> onOpenMap(); raw == "directory" -> onOpenDirectory(); raw == "announcements" -> onOpenAnnouncementsArchive(); raw == "municipality" -> onOpenMunicipality(0); raw == "weather" -> onOpenWeather(); raw.startsWith("place:") -> onOpenPlace(raw.removePrefix("place:")); raw.startsWith("url:") -> runCatching { uriHandler.openUri(raw.removePrefix("url:")) } } }
        LaunchedEffect(heroSlides.size, heroSwipeTick) {
            if (false && heroSlides.size > 1) {
                while (true) {
                    delay(6500)
                    heroSlideIndex = (heroSlideIndex + 1) % heroSlides.size
                }
            }
        }

        val mainContent: @Composable ColumnScope.() -> Unit = {
            val curWeather = weather?.current
            val marWeather = weather?.marine
            val todayDaily = weather?.daily?.firstOrNull()
            val weatherCode = curWeather?.weatherCode ?: 1
            val weatherShortLabel = when {
                weatherCode == 0 -> if (s.isArabic) "صافي" else "Clair"
                weatherCode in 1..2 -> if (s.isArabic) "غائم جزئياً" else "Peu nuageux"
                weatherCode == 3 -> if (s.isArabic) "غائم" else "Nuageux"
                weatherCode in 45..48 -> if (s.isArabic) "ضباب خفيف" else "Brumeux"
                weatherCode >= 95 -> if (s.isArabic) "عاصف" else "Orageux"
                weatherCode in 51..94 -> if (s.isArabic) "ممطر" else "Pluvieux"
                else -> if (s.isArabic) "غائم جزئياً" else "Nuageux"
            }
            val marineWaveHeight = marWeather?.waveHeight ?: 0.0
            val displayWaveHeight = (marineWaveHeight * 10.0).roundToInt() / 10.0
            val windSpeed = curWeather?.windSpeed ?: 0.0
            val adviceLevel = weather?.seaAdvice?.level?.lowercase().orEmpty()
            val seaLevel = when {
                adviceLevel == "danger" || displayWaveHeight >= 1.8 || windSpeed >= 35.0 -> 2
                adviceLevel == "caution" || displayWaveHeight >= 0.9 || windSpeed >= 20.0 -> 1
                else -> 0
            }
            val seaStatusLabel = when (seaLevel) {
                2 -> if (s.isArabic) "البحر هائج" else "Mer agitée"
                1 -> if (s.isArabic) "البحر مضطرب" else "Mer peu agitée"
                else -> if (s.isArabic) "البحر هادئ" else "Mer calme"
            }
            val seaWaveTint = when (seaLevel) {
                2 -> Color(0xFF3B82F6)
                1 -> Color(0xFF0EA5E9)
                else -> Color(0xFF06B6D4)
            }
            val seaIndicatorColor = when (seaLevel) {
                2 -> Color(0xFFEF4444)
                1 -> Color(0xFFF59E0B)
                else -> Color(0xFF10B981)
            }
            val isSummerSeason = weather?.season?.isSwimmingSeason
                ?: (currentMonth in Calendar.JUNE..Calendar.SEPTEMBER)

            val sunriseHHmm = todayDaily?.sunrise?.substringAfter("T")?.take(5).orEmpty()
            val sunsetHHmm = todayDaily?.sunset?.substringAfter("T")?.take(5).orEmpty()
            fun parseHHmmToMinutes(hhmm: String): Int? {
                val parts = hhmm.split(":")
                if (parts.size < 2) return null
                val h = parts[0].toIntOrNull() ?: return null
                val m = parts[1].toIntOrNull() ?: return null
                return h * 60 + m
            }
            val nowMinutes = hourOfDay * 60 + minuteOfHour
            val sunriseMin = parseHHmmToMinutes(sunriseHHmm) ?: (6 * 60 + 45)
            val sunsetMin = parseHHmmToMinutes(sunsetHHmm) ?: (18 * 60 + 15)
            val showSunset = nowMinutes in sunriseMin until sunsetMin
            val sunEventLabel = if (showSunset) {
                if (s.isArabic) "الغروب" else "Coucher"
            } else {
                if (s.isArabic) "الشروق" else "Lever"
            }
            val sunEventTime = (if (showSunset) sunsetHHmm else sunriseHHmm).ifBlank { "—:—" }

            val totalUnreadAlerts = unseenActiveEvents.size + unseenAnnCount

            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .background(Brush.linearGradient(palette.heroGradient))
                        .pointerInput(heroSlides.size) {
                            if (false && heroSlides.size > 1) {
                                var dragTotal = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { dragTotal = 0f },
                                    onHorizontalDrag = { _, dragAmount -> dragTotal += dragAmount },
                                    onDragEnd = {
                                        if (kotlin.math.abs(dragTotal) > 48f) {
                                            heroSlideIndex = if (dragTotal > 0f) (heroSlideIndex + 1) % heroSlides.size else (heroSlideIndex - 1 + heroSlides.size) % heroSlides.size
                                            heroSwipeTick++
                                        }
                                    },
                                )
                            }
                        },
                ) {
                    if (heroReady) {
                        AnimatedContent(
                            targetState = activeHeroSlide.id,
                            transitionSpec = { fadeIn(tween(750, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(650, easing = FastOutSlowInEasing)) },
                            modifier = Modifier.fillMaxSize(),
                            label = "heroSlidePhoto",
                        ) { _ ->
                            PlaceMediaImage(
                                imageUrl = activeHeroSlide.imageUrl,
                                fallbackKey = activeHeroSlide.fallbackKey,
                                serverApiBase = serverApiBase,
                                contentDescription = activeHeroSlide.title.ifBlank { if (s.isArabic) "دليل شطايبي" else "Guide Chétaïbi" },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0xFF031D2B).copy(alpha = 0.36f),
                                    0.24f to Color.Transparent,
                                    0.46f to Color.Transparent,
                                    0.72f to Color(0xFF02141F).copy(alpha = 0.54f),
                                    1.0f to Color(0xFF02141F).copy(alpha = 0.88f),
                                )
                            ),
                    )

                    val brandTitleShadow = Shadow(color = Color(0xFF02141F).copy(alpha = 0.45f), offset = Offset(0f, 1.5f), blurRadius = 8f)
                    val capsuleEntrance = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { capsuleEntrance.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                            .align(Alignment.TopCenter)
                            .graphicsLayer {
                                val p = capsuleEntrance.value
                                alpha = p
                                translationY = (1f - p) * (-8.dp.toPx())
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Text(
                            text = if (s.isArabic) "شطايبي" else "Chétaïbi",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                shadow = brandTitleShadow, platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                        )

                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .springClickable(scaleDown = 0.98f, pressAlpha = 0.90f, onClick = onOpenExploreSearch),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = if (s.isArabic) "بحث" else "Rechercher",
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(18.dp),
                                )
                                val searchHints = if (s.isArabic) listOf("ابحث عن شاطئ...", "ابحث عن معلم...", "ابحث عن خدمة...") else listOf("Rechercher une plage...", "Rechercher un site...", "Rechercher un service..."); var searchHintIdx by remember { mutableIntStateOf(0) }; LaunchedEffect(Unit) { while (true) { delay(3400); searchHintIdx = (searchHintIdx + 1) % searchHints.size } }; AnimatedContent(targetState = searchHints[searchHintIdx], transitionSpec = { (fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 2 }) togetherWith (fadeOut(tween(260)) + slideOutVertically(tween(260)) { -it / 2 }) }, label = "searchHintCycle") { hint -> Text(text = hint, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium, platformStyle = PlatformTextStyle(includeFontPadding = false)), color = Color.White.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                        }

                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
                                modifier = Modifier
                                    .size(38.dp)
                                    .springClickable(scaleDown = 0.92f, pressAlpha = 0.86f) { showAlertsSheet = true },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Outlined.Notifications,
                                        contentDescription = if (s.isArabic) "التنبيهات" else "Alertes",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                            if (totalUnreadAlerts > 0) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset(x = (-2).dp, y = (-2).dp)
                                        .size(if (totalUnreadAlerts > 9) 19.dp else 17.dp)
                                        .shadow(elevation = 3.dp, shape = CircleShape, ambientColor = Color(0xFF7F1D1D), spotColor = Color(0xFF7F1D1D))
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444)),
                                ) {
                                    Text(
                                        text = if (totalUnreadAlerts > 9) "9+" else "$totalUnreadAlerts",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = sheetOverlap + 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        SquircleShortcutItem(
                            label = if (s.isArabic) "الخريطة" else "Carte",
                            accent = palette.primary,
                            tileSize = shortcutTileSize,
                            badgeCount = 0,
                            isDark = isDark,
                            onHero = true,
                            onClick = onOpenMap,
                            modifier = Modifier.weight(1f),
                        ) {
                            DuotoneMapIcon(primary = palette.primary, accent = palette.accent, modifier = Modifier.size(30.dp))
                        }

                        SquircleShortcutItem(
                            label = if (s.isArabic) "السياحة" else "Tourisme",
                            accent = palette.accent,
                            tileSize = shortcutTileSize,
                            badgeCount = 0,
                            isDark = isDark,
                            onHero = true,
                            onClick = onOpenRoutes,
                            modifier = Modifier.weight(1f),
                        ) {
                            DuotoneTourismIcon(primary = palette.primary, accent = palette.accent, modifier = Modifier.size(34.dp))
                        }

                        SquircleShortcutItem(
                            label = if (s.isArabic) "الدليل" else "Annuaire",
                            accent = palette.secondary,
                            tileSize = shortcutTileSize,
                            badgeCount = 0,
                            isDark = isDark,
                            onHero = true,
                            onClick = onOpenDirectory,
                            modifier = Modifier.weight(1f),
                        ) {
                            DuotoneDirectoryIcon(primary = palette.primary, accent = palette.secondary, modifier = Modifier.size(29.dp))
                        }

                        SquircleShortcutItem(
                            label = if (s.isArabic) "الذاكرة" else "Mémoire",
                            accent = Color(0xFFF59E0B),
                            tileSize = shortcutTileSize,
                            badgeCount = 0,
                            isDark = isDark,
                            onHero = true,
                            onClick = { onOpenMunicipality(3) },
                            modifier = Modifier.weight(1f),
                        ) {
                            DuotoneMemoryIcon(primary = Color(0xFFF59E0B), accent = Color(0xFFD97706), modifier = Modifier.size(30.dp))
                        }
                    }
                }

                val stripShape = RoundedCornerShape(20.dp)
                val stripBg = if (isDark) Color(0xFF102433) else Color.White
                val stripDivider = if (isDark) Color.White.copy(alpha = 0.13f) else Color(0xFFDCE4EE)
                val stripBottomBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFD5DFE9)
                val metricTextColor = if (isDark) Color.White.copy(alpha = 0.90f) else Color(0xFF334155)
                val waveValText = if (marWeather != null) {
                    val f = String.format(java.util.Locale.US, "%.1f", displayWaveHeight)
                    if (s.isArabic) "موج $f م" else "${f}m"
                } else if (s.isArabic) "موج —" else "—"
                val windValText = if (curWeather != null) {
                    val w = windSpeed.roundToInt()
                    if (s.isArabic) "$w كم/س" else "$w km/h"
                } else "—"
                val humidityValText = curWeather?.humidity?.let {
                    if (s.isArabic) "رطوبة\u00A0\u2009$it%" else "$it%"
                } ?: if (s.isArabic) "رطوبة —" else "—"

                Surface(
                    color = stripBg,
                    shape = stripShape, border = if (isDark) BorderStroke(0.75.dp, Color.White.copy(alpha = 0.09f)) else BorderStroke(0.85.dp, Color(0xFFCBD8E6)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = heroHeight - sheetOverlap)
                        .shadow(
                            elevation = if (isDark) 0.dp else 14.dp,
                            shape = stripShape,
                            ambientColor = Color(0xFF0A2A38).copy(alpha = 0.34f),
                            spotColor = Color(0xFF0A2A38).copy(alpha = 0.42f),
                        )
                        .springClickable(scaleDown = 0.99f, pressAlpha = 0.95f, onClick = onOpenWeather),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (false) Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            val steps = 48
                            val waveColorA = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.075f) else Color(0xFF0EA5E9).copy(alpha = 0.055f)
                            val waveColorB = if (isDark) Color(0xFF2DD4BF).copy(alpha = 0.055f) else Color(0xFF06B6D4).copy(alpha = 0.042f)
                            val pA = Path().apply {
                                moveTo(0f, h)
                                for (i in 0..steps) {
                                    val t = i.toFloat() / steps
                                    val x = t * w
                                    val y = h * 0.56f + sin(t * PI * 1.9 + wavePhase).toFloat() * (h * 0.16f)
                                    lineTo(x, y)
                                }
                                lineTo(w, h)
                                close()
                            }
                            drawPath(pA, Brush.horizontalGradient(listOf(waveColorA, waveColorB, waveColorA)))
                            val pB = Path().apply {
                                moveTo(0f, h)
                                for (i in 0..steps) {
                                    val t = i.toFloat() / steps
                                    val x = t * w
                                    val y = h * 0.72f + sin(t * PI * 2.3 - wavePhase + 1.4).toFloat() * (h * 0.12f)
                                    lineTo(x, y)
                                }
                                lineTo(w, h)
                                close()
                            }
                            drawPath(pB, Brush.horizontalGradient(listOf(waveColorB, waveColorA, waveColorB)))
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(if (isDark) listOf(Color(0xFF15344A), stripBg) else listOf(Color(0xFFDFF2FE), Color.White))).padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 5.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    HeroCapsuleWeatherIcon(
                                        code = weatherCode,
                                        isDay = curWeather?.isDay ?: true,
                                        isDarkPill = isDark,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = curWeather?.temperature?.let { "${it.roundToInt()}°" } ?: if (weatherLoading) "…" else "—°",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 19.sp,
                                                lineHeight = 20.sp,
                                                fontWeight = FontWeight.ExtraBold, platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = weatherShortLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.Bold, platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(17.dp)
                                        .background(if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFC2D4E4)),
                                )

                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    HeroSeaWaveIcon(
                                        tint = seaWaveTint,
                                        seaLevel = seaLevel,
                                        modifier = Modifier.width(24.dp).height(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    SeaStatusIndicator(
                                        color = seaIndicatorColor,
                                        isSummer = isSummerSeason,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = seaStatusLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.ExtraBold, platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(0.85.dp)
                                    .background(stripDivider),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 5.5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    MiniHumidityIcon(tint = Color(0xFF38BDF8), modifier = Modifier.size(13.5.dp))
                                    Text(
                                        text = humidityValText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold, lineHeight = 14.sp, platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = metricTextColor,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    MiniWindIcon(tint = Color(0xFF0D9488), modifier = Modifier.size(13.5.dp))
                                    Text(
                                        text = windValText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold, lineHeight = 14.sp, platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = metricTextColor,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    MiniWaveHeightIcon(tint = Color(0xFF0EA5E9), modifier = Modifier.size(13.5.dp))
                                    Text(
                                        text = waveValText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold, lineHeight = 14.sp, platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = metricTextColor,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    MiniSunEventIcon(isSunset = showSunset, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "$sunEventLabel $sunEventTime",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold, lineHeight = 14.sp, platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = metricTextColor,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.dp)
                                    .background(stripBottomBorder),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(palette.primary),
                        )
                        Text(
                            text = if (s.isArabic) "أبرز الوجهات" else "Lieux phares",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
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
                                            fontSize = 14.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.Bold,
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            mainContent()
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
    if (showAlertsSheet) {
        HomeAlertsBottomSheet(
            events = activeEvents,
            announcements = weeklyAnnouncements,
            seenEventIds = seenEventIds,
            seenAnnouncementIds = seenAnnouncementIds,
            isArabic = s.isArabic,
            onOpenEvent = { evt ->
                showAlertsSheet = false
                onEventSeen(evt.id)
                selectedNoticeEvent = evt
            },
            onOpenAnnouncement = { idx ->
                showAlertsSheet = false
                posterDialogList = weeklyAnnouncements
                posterIndex = idx
            },
            onOpenArchive = {
                showAlertsSheet = false
                onOpenAnnouncementsArchive()
            },
            onDismiss = { showAlertsSheet = false },
        )
    }
}

@Composable private fun HeroCapsuleWeatherIcon(code: Int, isDay: Boolean, isDarkPill: Boolean, modifier: Modifier = Modifier) { val anim = rememberInfiniteTransition(label = "heroWeatherAnim"); val sunAngle by anim.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(48000, easing = LinearEasing), RepeatMode.Restart), label = "sunRot"); val cloudDrift by anim.animateFloat(-1f, 1f, infiniteRepeatable(tween(7200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "cloudFlt"); val rainCycle by anim.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "rainFl"); val flashCycle by anim.animateFloat(0f, 1f, infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart), label = "flash"); val cloudTop = if (isDarkPill) Color(0xFFF1F7FF) else Color(0xFF9AC5E8); val cloudBot = if (isDarkPill) Color(0xFFB5D4F0) else Color(0xFF6B9FCE); val sunIn = Color(0xFFFDE047); val sunOut = Color(0xFFF59E0B); val rainCol = if (isDarkPill) Color(0xFF38BDF8) else Color(0xFF0EA5E9); val bgCol = if (isDarkPill) Color(0xFF0E1F2D) else Color.White; val isClear = code == 0; val isPartly = code in 1..2; val isFog = code in 45..48; val isThunder = code in 95..99; val isRain = code in 51..67 || code in 80..82 || isThunder; Canvas(modifier = modifier) { val w = size.width; val h = size.height; val dxCloud = cloudDrift * w * 0.045f; if (isClear || isPartly) { val cx = if (isClear) w * 0.50f else w * 0.34f; val cy = if (isClear) h * 0.50f else h * 0.35f; val r = if (isClear) w * 0.23f else w * 0.175f; if (isDay) { drawCircle(sunOut.copy(alpha = 0.20f + 0.08f * kotlin.math.abs(cloudDrift)), r * 1.48f, Offset(cx, cy)); drawCircle(Brush.radialGradient(listOf(sunIn, sunOut), Offset(cx - r * 0.2f, cy - r * 0.2f), r * 1.4f), r, Offset(cx, cy)); val inner = r * 1.32f; val outer = if (isClear) r * 1.84f else r * 1.70f; for (i in 0 until 8) { val a = i * PI / 4.0 + sunAngle; val ux = kotlin.math.cos(a).toFloat(); val uy = sin(a).toFloat(); drawLine(sunOut, Offset(cx + ux * inner, cy + uy * inner), Offset(cx + ux * outer, cy + uy * outer), w * 0.075f, StrokeCap.Round) } } else { drawCircle(Color(0xFFFCD34D), r * 1.25f, Offset(cx, cy)); drawCircle(bgCol, r * 0.98f, Offset(cx + r * 0.44f, cy - r * 0.34f)); drawCircle(Color(0xFFFDE68A).copy(alpha = 0.45f + 0.55f * kotlin.math.abs(cloudDrift)), w * 0.055f, Offset(w * 0.78f, h * 0.24f)) } }; if (!isClear) { val top = when { isRain -> h * 0.12f; isFog -> h * 0.16f; else -> h * 0.24f }; val cp = Path().apply { moveTo(w * 0.22f + dxCloud, top + h * 0.46f); cubicTo(w * 0.06f + dxCloud, top + h * 0.46f, w * 0.06f + dxCloud, top + h * 0.20f, w * 0.26f + dxCloud, top + h * 0.20f); cubicTo(w * 0.30f + dxCloud, top + h * 0.01f, w * 0.58f + dxCloud, top + h * 0.00f, w * 0.65f + dxCloud, top + h * 0.17f); cubicTo(w * 0.88f + dxCloud, top + h * 0.15f, w * 0.93f + dxCloud, top + h * 0.46f, w * 0.77f + dxCloud, top + h * 0.46f); close() }; drawPath(cp, Brush.verticalGradient(listOf(cloudTop, cloudBot), top, top + h * 0.48f)) }; if (isFog) { val ms = cloudDrift * w * 0.06f; drawLine(cloudBot.copy(alpha = 0.75f), Offset(w * 0.18f + ms, h * 0.74f), Offset(w * 0.82f + ms, h * 0.74f), w * 0.08f, StrokeCap.Round); drawLine(cloudTop.copy(alpha = 0.85f), Offset(w * 0.28f - ms, h * 0.88f), Offset(w * 0.72f - ms, h * 0.88f), w * 0.075f, StrokeCap.Round) }; if (isRain && !isThunder) { listOf(Triple(0.32f, 0f, 0.66f), Triple(0.52f, 0.33f, 0.68f), Triple(0.71f, 0.66f, 0.66f)).forEach { (xf, po, yb) -> val t = (rainCycle + po) % 1f; val da = if (t < 0.75f) 1f else (1f - (t - 0.75f) / 0.25f); val y0 = h * yb + t * h * 0.16f; val x0 = w * xf - t * w * 0.04f; drawLine(rainCol.copy(alpha = da.coerceIn(0f, 1f)), Offset(x0, y0), Offset(x0 - w * 0.05f, y0 + h * 0.13f), w * 0.08f, StrokeCap.Round) } }; if (isThunder) { val ba = if (flashCycle in 0.08f..0.24f || flashCycle in 0.32f..0.42f) 1f else 0.55f; val bolt = Path().apply { moveTo(w * 0.54f, h * 0.55f); lineTo(w * 0.40f, h * 0.74f); lineTo(w * 0.52f, h * 0.74f); lineTo(w * 0.45f, h * 0.95f); lineTo(w * 0.64f, h * 0.68f); lineTo(w * 0.52f, h * 0.68f); close() }; drawPath(bolt, sunOut.copy(alpha = ba)) } } }
@Composable private fun HeroSeaWaveIcon(tint: Color, seaLevel: Int = 1, modifier: Modifier = Modifier) { val seaAnim = rememberInfiniteTransition(label = "heroSeaAnim"); val dur = when (seaLevel) { 2 -> 3400; 1 -> 4800; else -> 6600 }; val waveShift by seaAnim.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(dur, easing = LinearEasing), RepeatMode.Restart), label = "seaShift"); val amp = when (seaLevel) { 2 -> 0.115f; 1 -> 0.095f; else -> 0.080f }; Canvas(modifier = modifier) { val w = size.width; val h = size.height; val up = Path(); val lo = Path(); for (i in 0..32) { val t = i / 32f; val x = w * 0.10f + t * w * 0.80f; val yu = h * 0.37f + sin(t * PI * 2.0 - waveShift).toFloat() * (h * amp); val yl = h * 0.65f + sin(t * PI * 2.0 - waveShift).toFloat() * (h * amp); if (i == 0) { up.moveTo(x, yu); lo.moveTo(x, yl) } else { up.lineTo(x, yu); lo.lineTo(x, yl) } }; drawPath(up, tint, style = Stroke(w * 0.105f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)); drawPath(lo, tint.copy(alpha = 0.78f), style = Stroke(w * 0.098f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) } }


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
        val steps = 72

        val backPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.32f +
                    sin(t * PI * 1.6 + phase * 1.0).toFloat() * (h * 0.22f) +
                    sin(t * PI * 3.0 - phase * 1.0).toFloat() * (h * 0.06f)
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = backPath,
            color = if (isDark) crestTintA.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.26f),
        )

        val midPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.50f +
                    sin(t * PI * 1.8 - phase * 1.0 + 1.2).toFloat() * (h * 0.19f)
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = midPath,
            color = if (isDark) crestTintB.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.54f),
        )

        val crestStrokePath = Path()
        val frontPath = Path().apply {
            moveTo(0f, h)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = h * 0.68f +
                    sin(t * PI * 1.4 + phase * 1.0 + 2.3).toFloat() * (h * 0.17f)
                lineTo(x, y)
                if (i == 0) crestStrokePath.moveTo(x, y) else crestStrokePath.lineTo(x, y)
            }
            lineTo(w, h + 2f)
            lineTo(0f, h + 2f)
            close()
        }
        drawPath(path = frontPath, color = canvasBg)

       
    }
}

@Composable
private fun SquircleShortcutItem(
    label: String,
    accent: Color,
    tileSize: Dp,
    badgeCount: Int,
    isDark: Boolean,
    onHero: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
) {
    val bgBrush = if (onHero) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.16f),
            )
        )
    } else {
        val bgTop = if (isDark) accent.copy(alpha = 0.24f) else accent.copy(alpha = 0.13f)
        val bgBottom = if (isDark) accent.copy(alpha = 0.12f) else accent.copy(alpha = 0.05f)
        Brush.verticalGradient(listOf(bgTop, bgBottom))
    }
    val borderColor = if (onHero) {
        Color.White.copy(alpha = 0.38f)
    } else if (badgeCount > 0) {
        accent.copy(alpha = 0.72f)
    } else {
        accent.copy(alpha = 0.22f)
    }
    val labelShadow = if (onHero) {
        Shadow(color = Color(0xFF02131C).copy(alpha = 0.65f), offset = Offset(0f, 1.5f), blurRadius = 8f)
    } else null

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
                    .then(
                        if (!onHero && !isDark) {
                            Modifier.shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = accent.copy(alpha = 0.28f),
                                spotColor = accent.copy(alpha = 0.32f),
                            )
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .then(if (onHero) Modifier.background(Color(0xFF071B29).copy(alpha = 0.30f)) else Modifier)
                    .background(bgBrush)
                    .border(1.dp, borderColor, RoundedCornerShape(18.dp)),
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
                        .border(1.5.dp, if (onHero) Color.White else MaterialTheme.colorScheme.background, CircleShape),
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
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (onHero) 12.5.sp else 12.sp,
                shadow = labelShadow,
            ),
            fontWeight = FontWeight.ExtraBold,
            color = if (onHero) Color.White else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
private data class HeroSlideItem(val id: String, val imageUrl: String, val fallbackKey: String, val title: String, val subtitle: String, val ctaLabel: String = "", val ctaTarget: String = "")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeAlertsBottomSheet(
    events: List<EventEntity>,
    announcements: List<AnnouncementEntity>,
    seenEventIds: Set<String>,
    seenAnnouncementIds: Set<String>,
    isArabic: Boolean,
    onOpenEvent: (EventEntity) -> Unit,
    onOpenAnnouncement: (Int) -> Unit,
    onOpenArchive: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = LocalChetaibiPalette.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF0C1D2A) else Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isArabic) "التنبيهات والإعلانات" else "Alertes et annonces",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (announcements.isNotEmpty()) {
                    Text(
                        text = if (isArabic) "الأرشيف" else "Archives",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.primary,
                        modifier = Modifier.springClickable(scaleDown = 0.94f, pressAlpha = 0.78f, onClick = onOpenArchive),
                    )
                }
            }
            if (events.isEmpty() && announcements.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(palette.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(imageVector = Icons.Outlined.Notifications, contentDescription = null, tint = palette.primary, modifier = Modifier.size(24.dp))
                    }
                    Text(
                        text = if (isArabic) "لا توجد تنبيهات جديدة حالياً" else "Aucune alerte pour le moment",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (isArabic) "ستظهر هنا إعلانات البلدية والتنبيهات المهمة فور صدورها" else "Les avis communaux et alertes apparaîtront ici",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                events.forEach { evt ->
                    val isUnseen = !seenEventIds.contains(evt.id)
                    val accent = when (evt.eventType.lowercase()) {
                        "urgent" -> Color(0xFFEF4444)
                        "alert" -> Color(0xFFF59E0B)
                        "event", "festival" -> Color(0xFF10B981)
                        else -> palette.primary
                    }
                    val iconVec = when (evt.eventType.lowercase()) {
                        "urgent" -> Icons.Rounded.WarningAmber
                        "alert" -> Icons.Rounded.NotificationsActive
                        "event", "festival" -> Icons.Rounded.Event
                        "note", "heritage", "season" -> Icons.Rounded.AutoAwesome
                        else -> Icons.Rounded.Article
                    }
                    Surface(
                        color = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFF6FAFC),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isUnseen) accent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().springClickable(scaleDown = 0.98f, pressAlpha = 0.90f) { onOpenEvent(evt) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(imageVector = iconVec, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isArabic) evt.titleAr else evt.titleFr.ifBlank { evt.titleAr },
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = if (isArabic) evt.bodyAr else evt.bodyFr.ifBlank { evt.bodyAr }
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isUnseen) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
                            }
                        }
                    }
                }
                announcements.take(5).forEachIndexed { idx, ann ->
                    val isUnseen = !seenAnnouncementIds.contains(ann.id)
                    val accent = Color(0xFFF97316)
                    Surface(
                        color = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFF6FAFC),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isUnseen) accent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().springClickable(scaleDown = 0.98f, pressAlpha = 0.90f) { onOpenAnnouncement(idx) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(imageVector = Icons.Rounded.Campaign, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isArabic) ann.titleAr else ann.titleFr.ifBlank { ann.titleAr },
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isArabic) "إعلان من البلدية" else "Annonce communale",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isUnseen) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeaStatusIndicator(color: Color, isSummer: Boolean) {
    if (isSummer) {
        val waveAnim = rememberInfiniteTransition(label = "beachFlagAnim")
        val flutter by waveAnim.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "flagFlutter",
        )
        Canvas(modifier = Modifier.size(14.dp)) {
            val w = size.width
            val h = size.height
            val poleX = w * 0.24f
            drawLine(
                color = Color(0xFF64748B),
                start = Offset(poleX, h * 0.12f),
                end = Offset(poleX, h * 0.90f),
                strokeWidth = w * 0.11f,
                cap = StrokeCap.Round,
            )
            val dy = flutter * h * 0.05f
            val flagPath = Path().apply {
                moveTo(poleX + w * 0.04f, h * 0.14f)
                quadraticBezierTo(w * 0.56f, h * 0.12f + dy, w * 0.88f, h * 0.28f - dy)
                quadraticBezierTo(w * 0.56f, h * 0.44f + dy, poleX + w * 0.04f, h * 0.52f)
                close()
            }
            drawPath(flagPath, color = color)
        }
    } else {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
private fun MiniWaveHeightIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val sw = w * 0.12f
        drawLine(tint, Offset(cx, h * 0.16f), Offset(cx, h * 0.84f), sw, StrokeCap.Round)
        drawLine(tint, Offset(cx, h * 0.16f), Offset(cx - w * 0.22f, h * 0.36f), sw, StrokeCap.Round)
        drawLine(tint, Offset(cx, h * 0.16f), Offset(cx + w * 0.22f, h * 0.36f), sw, StrokeCap.Round)
        drawLine(tint, Offset(cx, h * 0.84f), Offset(cx - w * 0.22f, h * 0.64f), sw, StrokeCap.Round)
        drawLine(tint, Offset(cx, h * 0.84f), Offset(cx + w * 0.22f, h * 0.64f), sw, StrokeCap.Round)
    }
}

@Composable
private fun MiniWindIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.12f
        val p1 = Path().apply {
            moveTo(w * 0.12f, h * 0.38f)
            lineTo(w * 0.72f, h * 0.38f)
            cubicTo(w * 0.88f, h * 0.38f, w * 0.88f, h * 0.16f, w * 0.70f, h * 0.16f)
        }
        val p2 = Path().apply {
            moveTo(w * 0.12f, h * 0.62f)
            lineTo(w * 0.80f, h * 0.62f)
            cubicTo(w * 0.94f, h * 0.62f, w * 0.94f, h * 0.84f, w * 0.76f, h * 0.84f)
        }
        drawPath(p1, tint, style = Stroke(sw, cap = StrokeCap.Round))
        drawPath(p2, tint.copy(alpha = 0.82f), style = Stroke(sw, cap = StrokeCap.Round))
    }
}

@Composable
private fun MiniHumidityIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val drop = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            cubicTo(w * 0.78f, h * 0.44f, w * 0.86f, h * 0.64f, w * 0.80f, h * 0.76f)
            cubicTo(w * 0.72f, h * 0.92f, w * 0.28f, h * 0.92f, w * 0.20f, h * 0.76f)
            cubicTo(w * 0.14f, h * 0.64f, w * 0.22f, h * 0.44f, w * 0.50f, h * 0.10f)
            close()
        }
        drawPath(drop, Brush.verticalGradient(listOf(tint.copy(alpha = 0.85f), tint)))
        drawCircle(Color.White.copy(alpha = 0.45f), radius = w * 0.08f, center = Offset(w * 0.39f, h * 0.64f))
    }
}

@Composable
private fun MiniSunEventIcon(isSunset: Boolean, modifier: Modifier = Modifier) {
    val anim = rememberInfiniteTransition(label = "sunEventGlow")
    val glow by anim.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sunEventPulse",
    )
    val sunColor = if (isSunset) Color(0xFFF97316) else Color(0xFFF59E0B)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.66f
        val sunCy = if (isSunset) h * 0.62f else h * 0.58f
        drawCircle(sunColor.copy(alpha = 0.22f * glow), radius = w * 0.30f, center = Offset(w * 0.50f, sunCy))
        drawArc(
            color = sunColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.26f, sunCy - w * 0.24f),
            size = androidx.compose.ui.geometry.Size(w * 0.48f, w * 0.48f),
        )
        val rayColor = sunColor.copy(alpha = 0.85f * glow)
        drawLine(rayColor, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.30f), w * 0.08f, StrokeCap.Round)
        drawLine(rayColor, Offset(w * 0.22f, h * 0.32f), Offset(w * 0.30f, h * 0.40f), w * 0.08f, StrokeCap.Round)
        drawLine(rayColor, Offset(w * 0.78f, h * 0.32f), Offset(w * 0.70f, h * 0.40f), w * 0.08f, StrokeCap.Round)
        drawLine(sunColor.copy(alpha = 0.90f), Offset(w * 0.12f, horizonY), Offset(w * 0.88f, horizonY), w * 0.09f, StrokeCap.Round)
        drawLine(sunColor.copy(alpha = 0.50f), Offset(w * 0.26f, h * 0.82f), Offset(w * 0.74f, h * 0.82f), w * 0.08f, StrokeCap.Round)
    }
}

@Composable
private fun DuotoneTourismIcon(primary: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sx = w * 0.22f; val sy = h * 0.23f; val sr = w * 0.105f; for (i in 0 until 8) { val a = i * PI / 4.0; val ux = kotlin.math.cos(a).toFloat(); val uy = sin(a).toFloat(); drawLine(Color(0xFFFBBF24), Offset(sx + ux * sr * 1.32f, sy + uy * sr * 1.32f), Offset(sx + ux * sr * 1.64f, sy + uy * sr * 1.64f), strokeWidth = w * 0.052f, cap = StrokeCap.Round) }; drawCircle(Color(0xFFFBBF24), radius = sr, center = Offset(sx, sy)); rotate(degrees = 16f, pivot = Offset(w * 0.56f, h * 0.58f)) { val canopy = Path().apply { moveTo(w * 0.24f, h * 0.49f); cubicTo(w * 0.32f, h * 0.18f, w * 0.80f, h * 0.18f, w * 0.88f, h * 0.49f); close() }; drawPath(canopy, color = accent); val centerPanel = Path().apply { moveTo(w * 0.45f, h * 0.49f); cubicTo(w * 0.49f, h * 0.22f, w * 0.63f, h * 0.22f, w * 0.67f, h * 0.49f); close() }; drawPath(centerPanel, color = Color(0xFFFDE047)); drawLine(color = Color(0xFFF59E0B), start = Offset(w * 0.56f, h * 0.47f), end = Offset(w * 0.56f, h * 0.77f), strokeWidth = w * 0.085f, cap = StrokeCap.Round) }
        val seaWave = Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            cubicTo(w * 0.30f, h * 0.66f, w * 0.44f, h * 0.86f, w * 0.62f, h * 0.76f)
            cubicTo(w * 0.74f, h * 0.69f, w * 0.82f, h * 0.74f, w * 0.88f, h * 0.78f)
        }
        drawPath(seaWave, color = primary, style = Stroke(w * 0.105f, cap = StrokeCap.Round))
    }
}

@Composable
private fun DuotoneMemoryIcon(primary: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cr = androidx.compose.ui.geometry.CornerRadius(w * 0.10f, w * 0.10f)
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.12f, h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.58f, h * 0.54f),
            cornerRadius = cr,
        )
        drawRoundRect(
            color = Color(0xFFFFFBEB),
            topLeft = Offset(w * 0.28f, h * 0.28f),
            size = androidx.compose.ui.geometry.Size(w * 0.60f, h * 0.58f),
            cornerRadius = cr,
        )
        drawRoundRect(
            color = Color(0xFFFEF3C7),
            topLeft = Offset(w * 0.35f, h * 0.35f),
            size = androidx.compose.ui.geometry.Size(w * 0.46f, h * 0.34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f, w * 0.05f),
        )
        drawCircle(
            color = primary,
            radius = w * 0.065f,
            center = Offset(w * 0.46f, h * 0.45f),
        )
        val hill = Path().apply {
            moveTo(w * 0.35f, h * 0.69f)
            lineTo(w * 0.53f, h * 0.52f)
            lineTo(w * 0.64f, h * 0.61f)
            lineTo(w * 0.72f, h * 0.54f)
            lineTo(w * 0.81f, h * 0.69f)
            close()
        }
        drawPath(hill, color = accent)
    }
}
