package dz.chetaibi.guide.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.data.local.AnnouncementEntity
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.components.AnnouncementKindIcon
import dz.chetaibi.guide.ui.components.AnnouncementPosterDialog
import dz.chetaibi.guide.ui.components.DuotoneAnnouncementsIcon
import dz.chetaibi.guide.ui.components.DuotoneNotesAlertIcon
import dz.chetaibi.guide.ui.components.EventCustomIcon
import dz.chetaibi.guide.ui.components.PlaceMediaImage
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

/**
 * Full-page edge-to-edge Notifications screen (mounted inside NavHost instead of a Dialog
 * to eliminate MIUI/Android status-bar cutout glitches and enable smooth predictive back).
 *
 * Strictly preserves user order with NO tabs:
 *   1. Official BMS / Severe marine alert (if active)
 *   2. Notes & alerts ("ملاحظات وتنبيهات")
 *   3. Municipal announcements ("إعلانات البلدية") + link to Archive
 */
@Composable
fun NotificationsScreen(
    events: List<EventEntity>,
    announcements: List<AnnouncementEntity>,
    seenAnnouncementIds: Set<String>,
    weather: WeatherResponseDto?,
    serverApiBase: String,
    s: AppStrings,
    onBack: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenAnnouncementsArchive: () -> Unit,
    onAnnouncementSeen: (String) -> Unit,
) {
    val palette = LocalChetaibiPalette.current
    val canvasBg = MaterialTheme.colorScheme.background
    val isDark = canvasBg.luminance() < 0.5f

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
    val feedEvents = remember(activeEvents, adminAlertEvent) {
        activeEvents.filter { it.id != adminAlertEvent?.id }
    }
    val unseenAnnCount = remember(weeklyAnnouncements, seenAnnouncementIds) {
        weeklyAnnouncements.count { !seenAnnouncementIds.contains(it.id) }
    }
    val unreadTotal = unseenAnnCount + (if (bmsAlertActive) 1 else 0)

    var posterIndex by remember { mutableStateOf<Int?>(null) }
    var posterDialogList by remember { mutableStateOf<List<AnnouncementEntity>>(emptyList()) }

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { contentVisible = true }

    val inf = rememberInfiniteTransition(label = "notifPulse")
    val alertDotAlpha by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing), RepeatMode.Reverse),
        label = "alertPulse",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
    ) {
        // Seamless full-bleed header extending right behind the status bar (zero gap!)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (isDark) 0.dp else 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.statusBarsPadding()) {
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .springClickable(scaleDown = 0.90f, pressAlpha = 0.80f, onClick = onBack)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.5f else 0.72f)),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (s.isArabic) "رجوع" else "Retour",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = if (s.isArabic) "الإشعارات" else "Notifications",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = if (unreadTotal > 0) {
                                    if (s.isArabic) {
                                        when (unreadTotal) {
                                            1 -> "إشعار جديد واحد"
                                            2 -> "إشعاران جديدان"
                                            in 3..10 -> "$unreadTotal إشعارات جديدة"
                                            else -> "$unreadTotal إشعاراً جديداً"
                                        }
                                    } else {
                                        if (unreadTotal == 1) "1 non lu" else "$unreadTotal non lus"
                                    }
                                } else {
                                    if (s.isArabic) "آخر مستجدات بلدية شطايبي" else "Actualités de la commune"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unreadTotal > 0) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (unreadTotal > 0) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }

                    if (unseenAnnCount > 0) {
                        Surface(
                            color = palette.primary.copy(alpha = if (isDark) 0.22f else 0.10f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.springClickable(scaleDown = 0.93f, pressAlpha = 0.85f) {
                                weeklyAnnouncements.forEach { onAnnouncementSeen(it.id) }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Default.DoneAll,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (s.isArabic) "قراءة الكل" else "Tout lu",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            }
        }

        // Smooth scrollable grouped feed (NO tabs)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Official BMS / Severe Marine Warning FIRST
            if (bmsAlertActive) {
                item(key = "bms_alert") {
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 6 },
                    ) {
                        Surface(
                            color = if (isDark) Color(0xFF33171A) else Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFF5A3A3).copy(alpha = if (isDark) 0.5f else 0.8f)),
                            shape = RoundedCornerShape(22.dp),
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
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFDC2626)),
                                    ) {
                                        Icon(
                                            Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFDC2626).copy(alpha = alertDotAlpha)),
                                            )
                                            Text(
                                                text = if (s.isArabic) "إنذار جوي / بحري BMS" else "Alerte météo / BMS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFDC2626),
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                        Text(
                                            text = adminAlertEvent?.let {
                                                if (s.isArabic) it.titleAr else it.titleFr
                                            } ?: if (s.isArabic) "اضطراب بحري أو رياح قوية في شطايبي" else "Mer agitée ou fortes rafales à Chétaïbi",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                Text(
                                    text = adminAlertEvent?.let {
                                        if (s.isArabic) it.bodyAr else it.bodyFr
                                    } ?: if (s.isArabic) {
                                        "تُسجَّل حالياً هبّات رياح أو اضطراب بحري قوي قبالة سواحل شطايبي. يُنصح بمتابعة النشرة البحرية وتوخي الحذر."
                                    } else {
                                        "Fortes rafales ou mer agitée signalées au large de Chétaïbi. Consultez la météo marine."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 19.sp,
                                )
                                Button(
                                    onClick = onOpenWeather,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(42.dp),
                                ) {
                                    Text(
                                        text = if (s.isArabic) "عرض تفاصيل الطقس والبحر" else "Voir météo & mer",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Notes & Alerts ("ملاحظات وتنبيهات") — FIRST before Municipal Announcements
            if (feedEvents.isNotEmpty()) {
                item(key = "notes_header") {
                    SectionLabelRow(
                        title = if (s.isArabic) "ملاحظات وتنبيهات" else "Remarques & alertes",
                        count = feedEvents.size,
                        accent = palette.primary,
                    ) {
                        DuotoneNotesAlertIcon(
                            primary = palette.primary,
                            accent = palette.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                itemsIndexed(feedEvents, key = { _, ev -> "ev_${ev.id}" }) { index, ev ->
                    val evStyle = styleForEventType(ev.eventType)
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(tween(240, delayMillis = (index * 35).coerceAtMost(180))) +
                            slideInVertically(tween(260, delayMillis = (index * 35).coerceAtMost(180))) { it / 5 },
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isDark) evStyle.bgDark else evStyle.bgLight,
                            border = BorderStroke(1.dp, if (isDark) evStyle.borderDark else evStyle.borderLight.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(13.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(if (isDark) evStyle.badgeBgDark else evStyle.badgeBgLight),
                                ) {
                                    EventCustomIcon(
                                        type = ev.eventType,
                                        tint = evStyle.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        color = if (isDark) evStyle.badgeBgDark else evStyle.badgeBgLight,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = if (s.isArabic) evStyle.labelAr else evStyle.labelFr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = evStyle.accent,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        text = if (s.isArabic) ev.titleAr else ev.titleFr,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (s.isArabic) ev.bodyAr else ev.bodyFr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 19.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Municipal Announcements ("إعلانات البلدية")
            if (activeAnnouncements.isNotEmpty()) {
                item(key = "ann_header") {
                    SectionLabelRow(
                        title = if (s.isArabic) "إعلانات البلدية" else "Annonces communales",
                        count = activeAnnouncements.size,
                        accent = palette.accent,
                        modifier = Modifier.padding(top = if (bmsAlertActive || feedEvents.isNotEmpty()) 8.dp else 0.dp),
                    ) {
                        DuotoneAnnouncementsIcon(
                            primary = palette.primary,
                            accent = palette.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                itemsIndexed(activeAnnouncements, key = { _, ann -> "ann_${ann.id}" }) { idx, ann ->
                    val st = styleForAnnouncementKind(ann.kind)
                    val heading = resolveAnnouncementHeading(ann, s.isArabic)
                    val dateText = formatAnnouncementDate(ann, s.isArabic)
                    val photoCount = announcementImageUrls(ann).size
                    val isWeekly = isAnnouncementWithinWeek(ann)
                    val isUnread = isWeekly && !seenAnnouncementIds.contains(ann.id)

                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(tween(240, delayMillis = (idx * 35).coerceAtMost(210))) +
                            slideInVertically(tween(260, delayMillis = (idx * 35).coerceAtMost(210))) { it / 6 },
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isUnread) {
                                if (isDark) st.badgeColor.copy(alpha = 0.11f) else Color.White
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shadowElevation = if (isDark || !isUnread) 0.dp else 2.dp,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isUnread) 0.65f else 0.42f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .springClickable(scaleDown = 0.98f, pressAlpha = 0.94f) {
                                    if (isWeekly) {
                                        posterDialogList = weeklyAnnouncements
                                        posterIndex = weeklyAnnouncements.indexOfFirst { it.id == ann.id }.coerceAtLeast(0)
                                    } else {
                                        posterDialogList = activeAnnouncements
                                        posterIndex = idx
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Clean portrait poster thumbnail
                                Box(
                                    modifier = Modifier
                                        .width(66.dp)
                                        .height(82.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.linearGradient(st.gradient)),
                                ) {
                                    PlaceMediaImage(
                                        imageUrl = ann.imageUrl,
                                        fallbackKey = "",
                                        serverApiBase = serverApiBase,
                                        contentDescription = heading.mainTitle,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (photoCount > 1) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color.Black.copy(alpha = 0.72f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Collections,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp),
                                            )
                                            Text(
                                                text = "$photoCount",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    ) {
                                        AnnouncementKindIcon(
                                            kind = ann.kind,
                                            onDark = isDark,
                                            modifier = Modifier.size(26.dp),
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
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
                                                fontWeight = if (isUnread) FontWeight.Black else FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        // Famous-app subtle unread dot (instead of noisy full colored border!)
                                        if (isUnread) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(st.badgeColor),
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
                                                    maxLines = 1,
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.width(1.dp))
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
                                                maxLines = 1,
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
                }

                item(key = "archive_link") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.primary.copy(alpha = if (isDark) 0.18f else 0.09f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .springClickable(scaleDown = 0.98f, pressAlpha = 0.90f, onClick = onOpenAnnouncementsArchive),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (s.isArabic) "عرض أرشيف الإعلانات الكامل" else "Voir toutes les archives",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Empty state
            if (!bmsAlertActive && feedEvents.isEmpty() && activeAnnouncements.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Icon(
                                Icons.Default.NotificationsNone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = if (s.isArabic) "لا توجد إشعارات حالياً" else "Aucune notification",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (s.isArabic) {
                                "ستظهر هنا إعلانات البلدية والملاحظات والتنبيهات الجوية فور صدورها."
                            } else {
                                "Les avis communaux et alertes apparaîtront ici dès publication."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            item(key = "bottom_pad") {
                Spacer(Modifier.height(14.dp))
            }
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

@Composable
private fun SectionLabelRow(
    title: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            icon()
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Surface(
            color = accent.copy(alpha = 0.12f),
            shape = RoundedCornerShape(999.dp),
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}
