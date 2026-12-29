package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.ui.components.NoticeDetailBottomSheet
import dz.chetaibi.guide.ui.components.noticeStyleFor
import dz.chetaibi.guide.ui.components.resolveNoticeDisplayTitle
import dz.chetaibi.guide.ui.components.springClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dz.chetaibi.guide.data.local.ArchivePhotoEntity
import dz.chetaibi.guide.data.local.HistoryEntryEntity
import dz.chetaibi.guide.data.local.MayorEntity
import dz.chetaibi.guide.data.local.MunicipalityProfileEntity
import dz.chetaibi.guide.data.local.ThenAndNowEntity
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.ThenAndNowSlider
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.CautionAmber
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.util.ChetaibiSeason

@Composable
fun MunicipalityHeritageScreen(
    profile: MunicipalityProfileEntity?,
    mayors: List<MayorEntity>,
    historyEntries: List<HistoryEntryEntity>,
    archivePhotos: List<ArchivePhotoEntity>,
    thenAndNow: List<ThenAndNowEntity>,
    events: List<EventEntity> = emptyList(),
    seenEventIds: Set<String> = emptySet(),
    onEventSeen: (String) -> Unit = {},
    serverApiBase: String,
    initialSection: Int = 0,
    s: AppStrings,
    onOpenPlace: (String) -> Unit,
) {
    val palette = LocalChetaibiPalette.current
    val mappedInitial = when (initialSection) {
        0 -> 0
        1, 2 -> 1
        else -> 2
    }
    var activeTab by remember(initialSection) { mutableIntStateOf(mappedInitial) }
    var memorySubTab by remember(initialSection) { mutableIntStateOf(if (initialSection == 2) 1 else 0) }
    var mediaSubTab by remember(initialSection) { mutableIntStateOf(if (initialSection == 4) 1 else 0) }
    var lightboxArchive by remember { mutableStateOf<ArchivePhotoEntity?>(null) }
    var selectedNotice by remember { mutableStateOf<EventEntity?>(null) }
    val activeNotices = remember(events) {
        events.filter { ChetaibiSeason.isEventCurrentlyActive(it.startsAt, it.endsAt) }
    }
    var fullscreenCompare by remember { mutableStateOf<ThenAndNowEntity?>(null) }

    val sortedMayors = remember(mayors) {
        mayors.sortedWith(
            compareByDescending<MayorEntity> { it.isCurrent }.thenByDescending { it.sortOrder }
        )
    }

    val tabs = listOf(
        Triple(if (s.isArabic) "البلدية" else "Commune", Icons.Default.AccountBalance, 0),
        Triple(if (s.isArabic) "التاريخ والذاكرة" else "Mémoire", Icons.Default.AutoStories, 1),
        Triple(if (s.isArabic) "الأرشيف والصور" else "Archives", Icons.Default.PhotoLibrary, 2),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Dynamic gradient header synced with the user's selected theme preset
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(palette.heroGradient)),
        ) {
            // Subtle coastal halo accent
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 46.dp, y = (-36).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 12.dp, bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (s.isArabic) "بلدية شطايبي" else "Commune de Chétaïbi",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (s.isArabic) "المقر الرسمي والذاكرة المحلية" else "APC officielle & mémoire locale",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.84f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    ) {
                        Text(
                            text = if (s.isArabic) "عنابة · 23" else "Annaba · 23",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Sleek 5-tab capsule switcher — every label is short and single-line
                Surface(
                    color = Color.Black.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        tabs.forEach { (label, icon, idx) ->
                            val selected = activeTab == idx
                            Surface(
                                color = if (selected) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { activeTab = idx },
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 7.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) palette.primaryDark else Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        color = if (selected) palette.primaryDark else Color.White.copy(alpha = 0.92f),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            0 -> MunicipalityOverviewContent(
                activeNotices = activeNotices,
                seenEventIds = seenEventIds,
                onOpenNotice = { evt ->
                    onEventSeen(evt.id)
                    selectedNotice = evt
                },
                profile = profile,
                sortedMayors = sortedMayors,
                historyCount = historyEntries.size,
                compareCount = thenAndNow.size,
                serverApiBase = serverApiBase,
                s = s,
                onSwitchTab = { target ->
                    when (target) {
                        1 -> { activeTab = 1; memorySubTab = 0 }
                        2 -> { activeTab = 1; memorySubTab = 1 }
                        3 -> { activeTab = 2; mediaSubTab = 0 }
                        4 -> { activeTab = 2; mediaSubTab = 1 }
                        else -> activeTab = 0
                    }
                },
            )
            1 -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to (if (s.isArabic) "رؤساء البلدية (${sortedMayors.size})" else "Maires (${sortedMayors.size})"),
                        1 to (if (s.isArabic) "التسلسل التاريخي" else "Chronologie"),
                    ).forEach { (idx, lbl) ->
                        val active = memorySubTab == idx
                        Surface(
                            color = if (active) palette.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .springClickable(scaleDown = 0.96f) { memorySubTab = idx },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                if (memorySubTab == 0) {
                    MayorsListContent(
                        sortedMayors = sortedMayors,
                        serverApiBase = serverApiBase,
                        s = s,
                    )
                } else {
                    HistoryTimelineContent(
                        historyEntries = historyEntries,
                        serverApiBase = serverApiBase,
                        s = s,
                    )
                }
            }
            else -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to (if (s.isArabic) "بين الأمس واليوم" else "Hier & Aujourd’hui"),
                        1 to (if (s.isArabic) "أرشيف الصور (${archivePhotos.size})" else "Photos (${archivePhotos.size})"),
                    ).forEach { (idx, lbl) ->
                        val active = mediaSubTab == idx
                        Surface(
                            color = if (active) palette.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .springClickable(scaleDown = 0.96f) { mediaSubTab = idx },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                if (mediaSubTab == 0) {
                    ThenAndNowListContent(
                        items = thenAndNow,
                        serverApiBase = serverApiBase,
                        s = s,
                        onFullscreen = { fullscreenCompare = it },
                        onOpenPlace = onOpenPlace,
                    )
                } else {
                    ArchiveGalleryContent(
                        photos = archivePhotos,
                        serverApiBase = serverApiBase,
                        s = s,
                        onOpen = { lightboxArchive = it },
                    )
                }
            }
        }
    }

    // Lightbox for old archive photos
    lightboxArchive?.let { photo ->
        Dialog(
            onDismissRequest = { lightboxArchive = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    PlaceMediaImage(
                        imageUrl = photo.imageUrl,
                        fallbackKey = "",
                        serverApiBase = serverApiBase,
                        contentDescription = photo.titleAr,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.height(14.dp))
                    if (photo.yearLabel.isNotBlank()) {
                        Surface(color = palette.secondary, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                photo.yearLabel,
                                color = Color(0xFF10252A),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(if (s.isArabic) photo.titleAr else photo.titleFr, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    val cap = if (s.isArabic) photo.captionAr else photo.captionFr
                    if (cap.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(cap, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                    if (photo.creditNote.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(photo.creditNote, style = MaterialTheme.typography.labelSmall, color = Color(0xFFD4EEF2))
                    }
                }
                IconButton(
                    onClick = { lightboxArchive = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }
        }
    }

    // Fullscreen interactive Before/After comparison modal
    fullscreenCompare?.let { item ->
        Dialog(
            onDismissRequest = { fullscreenCompare = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF071B20)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(if (s.isArabic) item.titleAr else item.titleFr, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    ThenAndNowSlider(
                        oldImageUrl = item.oldImageUrl,
                        newImageUrl = item.newImageUrl,
                        oldLabel = item.oldYearLabel,
                        newLabel = item.newYearLabel,
                        serverApiBase = serverApiBase,
                        isArabic = s.isArabic,
                        height = 380.dp,
                    )
                    val desc = if (s.isArabic) item.descriptionAr else item.descriptionFr
                    if (desc.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.88f))
                    }
                }
                IconButton(
                    onClick = { fullscreenCompare = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }
        }
    }

    selectedNotice?.let { evt ->
        NoticeDetailBottomSheet(
            event = evt,
            isArabic = s.isArabic,
            onDismiss = { selectedNotice = null },
        )
    }
}

@Composable
private fun MunicipalityOverviewContent(
    activeNotices: List<EventEntity> = emptyList(),
    seenEventIds: Set<String> = emptySet(),
    onOpenNotice: (EventEntity) -> Unit = {},
    profile: MunicipalityProfileEntity?,
    sortedMayors: List<MayorEntity>,
    historyCount: Int,
    compareCount: Int,
    serverApiBase: String,
    s: AppStrings,
    onSwitchTab: (Int) -> Unit,
) {
    val palette = LocalChetaibiPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var descExpanded by remember { mutableStateOf(false) }
    var emailCopied by remember { mutableStateOf(false) }
    val services: List<String> = remember(profile?.servicesJson) {
        try {
            val type = object : TypeToken<List<String>>() {}.type
            Gson().fromJson<List<String>>(profile?.servicesJson ?: "[]", type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
    val currentMayor = sortedMayors.firstOrNull { it.isCurrent } ?: sortedMayors.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (activeNotices.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (s.isArabic) "بلاغات وتنويهات سارية" else "Avis & notes en cours",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    activeNotices.forEach { evt ->
                        val st = noticeStyleFor(evt.eventType)
                        val title = resolveNoticeDisplayTitle(evt, s.isArabic)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, st.color.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .springClickable(scaleDown = 0.98f) { onOpenNotice(evt) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(st.color.copy(alpha = 0.14f)),
                                ) {
                                    Icon(
                                        imageVector = st.icon,
                                        contentDescription = null,
                                        tint = st.color,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (!seenEventIds.contains(evt.id)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(st.color),
                                            )
                                        }
                                    Text(
                                        text = if (s.isArabic) st.labelAr else st.labelFr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = st.color,
                                        fontWeight = FontWeight.ExtraBold,
                                    ) }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        if (profile != null) {
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(198.dp),
                        ) {
                            PlaceMediaImage(
                                imageUrl = profile.heroImageUrl,
                                fallbackKey = "",
                                serverApiBase = serverApiBase,
                                contentDescription = profile.nameAr,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
0.0f to Color(0xFF071E26).copy(alpha = 0.28f),
0.42f to Color(0xFF071E26).copy(alpha = 0.12f),
0.72f to Color(0xFF071E26).copy(alpha = 0.68f),
1.0f to Color(0xFF071E26).copy(alpha = 0.94f),
)
                                    ),
                            )
                            val founded = if (s.isArabic) profile.foundedNoteAr else profile.foundedNoteFr
                            if (founded.isNotBlank()) {
                                Surface(
                                    color = palette.secondary,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(14.dp),
                                ) {
                                    Text(
                                        founded,
                                        color = Color(0xFF10252A),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        if (s.isArabic) "مقر المجلس الشعبي البلدي" else "Siège de l’APC",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                                Text(
                                    if (s.isArabic) profile.nameAr else profile.nameFr,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val descText = if (s.isArabic) profile.descriptionAr else profile.descriptionFr
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    descText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = if (descExpanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (descText.length > 120) {
                                    Text(
                                        text = if (descExpanded) {
                                            if (s.isArabic) "عرض أقل" else "Réduire"
                                        } else {
                                            if (s.isArabic) "اقرأ المزيد" else "Lire la suite"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { descExpanded = !descExpanded }
                                            .padding(vertical = 2.dp),
                                    )
                                }
                            }

                            // Structured tonal contact info container
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ContactInfoRow(
                                        icon = Icons.Default.LocationOn,
                                        text = "${if (s.isArabic) profile.addressAr else profile.addressFr} · ${profile.postalCode}",
                                    )
                                    val hours = if (s.isArabic) profile.openingHoursAr else profile.openingHoursFr
                                    if (hours.isNotBlank()) {
                                        ContactInfoRow(icon = Icons.Default.Schedule, text = hours)
                                    }
                                    if (profile.phone.isNotBlank()) {
                                        ContactInfoRow(icon = Icons.Default.Phone, text = profile.phone, isLtr = true)
                                    }
                                    if (profile.email.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Default.Email,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Text(
                                                        profile.email,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = if (emailCopied) palette.emerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (emailCopied) palette.emerald.copy(alpha = 0.45f)
                                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable {
                                                        clipboard.setText(AnnotatedString(profile.email))
                                                        emailCopied = true
                                                    },
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                ) {
                                                    Icon(
                                                        if (emailCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                        contentDescription = null,
                                                        tint = if (emailCopied) palette.emerald else MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Text(
                                                        if (emailCopied) {
                                                            if (s.isArabic) "تم" else "Copié"
                                                        } else {
                                                            if (s.isArabic) "نسخ" else "Copier"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (emailCopied) palette.emerald else MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Crisp single-line aligned action buttons
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (profile.latitude != null && profile.longitude != null) {
                                    Button(
                                        onClick = {
                                            val label = if (s.isArabic) profile.nameAr else profile.nameFr
                                            dz.chetaibi.guide.ui.util.SafeIntents.openGeo(context, profile.latitude, profile.longitude, label, s.isArabic)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.primaryDark,
                                            contentColor = Color.White,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp),
                                    ) {
                                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (s.isArabic) "الاتجاهات" else "Itinéraire",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                if (profile.email.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            dz.chetaibi.guide.ui.util.SafeIntents.openEmail(context, profile.email, s.isArabic)
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Email,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (s.isArabic) "مراسلة" else "Écrire",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                if (profile.phone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            dz.chetaibi.guide.ui.util.SafeIntents.openDialer(context, profile.phone, s.isArabic)
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier
                                            .size(width = 48.dp, height = 42.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Phone,
                                            contentDescription = if (s.isArabic) "اتصال" else "Appeler",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prominent Current Mayor teaser card so visitors immediately discover the Mayors directory
        if (sortedMayors.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(palette.heroGradient))
                        .border(1.5.dp, palette.secondary.copy(alpha = 0.9f), RoundedCornerShape(24.dp))
                        .clickable { onSwitchTab(1) }
                        .padding(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (currentMayor != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(palette.secondary.copy(alpha = 0.22f))
                                        .padding(2.5.dp),
                                ) {
                                    PlaceMediaImage(
                                        imageUrl = currentMayor.photoUrl,
                                        fallbackKey = "",
                                        serverApiBase = serverApiBase,
                                        contentDescription = currentMayor.nameAr,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .border(2.dp, palette.secondary, CircleShape),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        color = palette.secondary,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            if (currentMayor.isCurrent) {
                                                if (s.isArabic) "رئيس المجلس الحالي" else "Président en exercice"
                                            } else {
                                                if (s.isArabic) "رؤساء المجلس البلدي" else "Présidents d’APC"
                                            },
                                            color = Color(0xFF0A2229),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        if (s.isArabic) currentMayor.nameAr else currentMayor.nameFr,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        ChetaibiSeason.formatPeriodRange(
                                            if (s.isArabic) currentMayor.periodAr else currentMayor.periodFr,
                                            s.isArabic,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = palette.primaryDark,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (s.isArabic) {
                                            "عرض سجل جميع الرؤساء (${sortedMayors.size})"
                                        } else {
                                            "Voir tous les présidents (${sortedMayors.size})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.primaryDark,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = palette.primaryDark,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick jump tiles to History & Then/Now
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickSectionTile(
                    icon = Icons.Default.AutoStories,
                    title = if (s.isArabic) "الخط الزمني" else "Chronologie",
                    subtitle = formatHistoryCount(historyCount, s.isArabic),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onSwitchTab(2) },
                )
                QuickSectionTile(
                    icon = Icons.Default.Compare,
                    title = if (s.isArabic) "الأمس واليوم" else "Hier & Auj.",
                    subtitle = formatCompareCount(compareCount, s.isArabic),
                    accentColor = palette.accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onSwitchTab(3) },
                )
            }
        }

        // Administrative Services Card
        if (services.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Text(
                                if (s.isArabic) "المصالح والخدمات الإدارية" else "Services administratifs",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            services.chunked(2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    pair.forEach { raw ->
                                        val label = if (raw.contains("|")) {
                                            if (s.isArabic) raw.substringBefore("|").trim() else raw.substringAfter("|").trim()
                                        } else raw
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary),
                                                )
                                                Text(
                                                    label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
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
private fun MayorsListContent(
    sortedMayors: List<MayorEntity>,
    serverApiBase: String,
    s: AppStrings,
) {
    val palette = LocalChetaibiPalette.current
    val currentMayor = sortedMayors.firstOrNull { it.isCurrent }
    val previousMayors = if (currentMayor != null) sortedMayors.filterNot { it.id == currentMayor.id } else sortedMayors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (s.isArabic) "رؤساء المجلس الشعبي البلدي" else "Présidents d’APC",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = if (s.isArabic) "رئيس المجلس الحالي ثم الرؤساء السابقون" else "Président en exercice et anciens mandats",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (sortedMayors.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    CountPill(text = formatMayorCount(sortedMayors.size, s.isArabic))
                }
            }
        }

        if (sortedMayors.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                    ) {
                        Icon(
                            Icons.Default.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            if (s.isArabic) "لا توجد بيانات رؤساء مسجّلة بعد" else "Aucun président enregistré pour le moment",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        currentMayor?.let { m ->
            item(key = "current-${m.id}") {
                // Flagship high-contrast card for current mayor (synced with theme preset)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(palette.heroGradient))
                        .border(2.dp, palette.secondary, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(palette.secondary.copy(alpha = 0.22f))
                                .padding(3.dp),
                        ) {
                            PlaceMediaImage(
                                imageUrl = m.photoUrl,
                                fallbackKey = "",
                                serverApiBase = serverApiBase,
                                contentDescription = m.nameAr,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .border(2.5.dp, palette.secondary, CircleShape),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Surface(color = palette.secondary, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    if (s.isArabic) "رئيس المجلس الحالي" else "Président en exercice",
                                    color = Color(0xFF082429),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                if (s.isArabic) m.nameAr else m.nameFr,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                ChetaibiSeason.formatPeriodRange(if (s.isArabic) m.periodAr else m.periodFr, s.isArabic),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.SemiBold,
                            )
                            val bio = if (s.isArabic) m.bioAr else m.bioFr
                            if (bio.isNotBlank()) {
                                Text(
                                    bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (previousMayors.isNotEmpty() && currentMayor != null) {
            item {
                Text(
                    text = if (s.isArabic) "الرؤساء السابقون" else "Anciens présidents",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        itemsIndexed(previousMayors, key = { _, item -> item.id }) { idx, m ->
            val isLast = idx == previousMayors.lastIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                // Continuous vertical timeline rail
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(22.dp)
                        .fillMaxHeight(),
                ) {
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.5.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    )
                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (isLast) 0.dp else 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PlaceMediaImage(
                            imageUrl = m.photoUrl,
                            fallbackKey = "",
                            serverApiBase = serverApiBase,
                            contentDescription = m.nameAr,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    if (s.isArabic) m.nameAr else m.nameFr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        if (s.isArabic) "العهدة ${m.sortOrder}" else "Mandat ${m.sortOrder}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                ChetaibiSeason.formatPeriodRange(if (s.isArabic) m.periodAr else m.periodFr, s.isArabic),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val bio = if (s.isArabic) m.bioAr else m.bioFr
                            if (bio.isNotBlank()) {
                                Text(
                                    bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (m.isDec) {
                                Surface(
                                    color = CautionAmber.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        if (s.isArabic) "مندوبية تنفيذية بلدية" else "Délégation exécutive",
                                        color = CautionAmber,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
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
private fun ContactInfoRow(icon: ImageVector, text: String, isLtr: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
        if (isLtr) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun QuickSectionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CountPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun HistoryTimelineContent(
    historyEntries: List<HistoryEntryEntity>,
    serverApiBase: String,
    s: AppStrings,
) {
    val palette = LocalChetaibiPalette.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    val eraTextColor = if (isDark) Color(0xFFFFE599) else Color(0xFF5D3A08)
    var expandedId by remember { mutableStateOf(historyEntries.firstOrNull()?.id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (s.isArabic) "رحلة شطايبي عبر الزمن" else "Chétaïbi à travers les siècles",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        if (s.isArabic) "من تاكاتوا الرومانية وتكوش إلى اليوم" else "De l’antique Tacatua et Tekkouch à aujourd’hui",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (historyEntries.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    CountPill(text = formatHistoryCount(historyEntries.size, s.isArabic))
                }
            }
        }

        itemsIndexed(historyEntries, key = { _, item -> item.id }) { idx, h ->
            val isLast = idx == historyEntries.lastIndex
            val expanded = expandedId == h.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                // Continuous vertical timeline rail matched to dynamic card height
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight(),
                ) {
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (expanded) palette.accent else MaterialTheme.colorScheme.primary)
                            .border(
                                3.dp,
                                if (expanded) palette.secondary else palette.primary.copy(alpha = 0.35f),
                                CircleShape,
                            ),
                    )
                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .weight(1f)
                                .background(palette.primary.copy(alpha = 0.3f)),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (expanded) palette.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (expanded) 3.dp else 1.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 12.dp)
                        .clickable { expandedId = if (expanded) null else h.id },
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(color = palette.primaryDark, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        ChetaibiSeason.formatPeriodRange(h.yearRange, s.isArabic),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                                Surface(color = palette.secondary.copy(alpha = 0.22f), shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        if (s.isArabic) h.eraLabelAr else h.eraLabelFr,
                                        color = eraTextColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            if (s.isArabic) h.titleAr else h.titleFr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (h.imageUrl.isNotBlank()) {
                                    PlaceMediaImage(
                                        imageUrl = h.imageUrl,
                                        fallbackKey = "",
                                        serverApiBase = serverApiBase,
                                        contentDescription = h.titleAr,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(164.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                    )
                                }
                                Text(
                                    if (s.isArabic) h.bodyAr else h.bodyFr,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        if (!expanded) {
                            Text(
                                if (s.isArabic) h.bodyAr else h.bodyFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThenAndNowListContent(
    items: List<ThenAndNowEntity>,
    serverApiBase: String,
    s: AppStrings,
    onFullscreen: (ThenAndNowEntity) -> Unit,
    onOpenPlace: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (s.isArabic) "بين الأمس واليوم" else "Hier & Aujourd’hui",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        if (s.isArabic) "حرّك الفاصل لمقارنة معالم شطايبي" else "Glissez le curseur pour comparer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (items.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    CountPill(text = formatCompareCount(items.size, s.isArabic))
                }
            }
        }
        items(items, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThenAndNowSlider(
                        oldImageUrl = item.oldImageUrl,
                        newImageUrl = item.newImageUrl,
                        oldLabel = item.oldYearLabel,
                        newLabel = item.newYearLabel,
                        serverApiBase = serverApiBase,
                        isArabic = s.isArabic,
                        height = 230.dp,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (s.isArabic) item.titleAr else item.titleFr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { onFullscreen(item) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Fullscreen,
                                    contentDescription = if (s.isArabic) "ملء الشاشة" else "Plein écran",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    val desc = if (s.isArabic) item.descriptionAr else item.descriptionFr
                    if (desc.isNotBlank()) {
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!item.placeId.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onOpenPlace(item.placeId) },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (s.isArabic) "عرض الموقع على الخريطة" else "Voir le lieu",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveGalleryContent(
    photos: List<ArchivePhotoEntity>,
    serverApiBase: String,
    s: AppStrings,
    onOpen: (ArchivePhotoEntity) -> Unit,
) {
    val rows = photos.chunked(2)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (s.isArabic) "أرشيف صور شطايبي" else "Galerie d’archives",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        if (s.isArabic) "اضغط على أي صورة لعرضها بالحجم الكامل" else "Appuyez pour agrandir",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (photos.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    CountPill(text = formatArchiveCount(photos.size, s.isArabic))
                }
            }
        }
        items(rows) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { photo ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpen(photo) },
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(4f / 3f),
                            ) {
                                PlaceMediaImage(
                                    imageUrl = photo.imageUrl,
                                    fallbackKey = "",
                                    serverApiBase = serverApiBase,
                                    contentDescription = photo.titleAr,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (photo.yearLabel.isNotBlank()) {
                                    Surface(
                                        color = Color(0xFF0A1F24).copy(alpha = 0.78f),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp),
                                    ) {
                                        Text(
                                            photo.yearLabel,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                if (s.isArabic) photo.titleAr else photo.titleFr,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun formatMayorCount(n: Int, isArabic: Boolean): String = if (!isArabic) {
    if (n <= 1) "$n président" else "$n présidents"
} else when {
    n == 1 -> "رئيس واحد"
    n == 2 -> "رئيسان"
    n in 3..10 -> "$n رؤساء"
    else -> "$n رئيساً"
}

private fun formatHistoryCount(n: Int, isArabic: Boolean): String = if (!isArabic) {
    if (n <= 1) "$n étape" else "$n étapes"
} else when {
    n == 1 -> "محطة واحدة"
    n == 2 -> "محطتان"
    n in 3..10 -> "$n محطات"
    else -> "$n محطة"
}

private fun formatCompareCount(n: Int, isArabic: Boolean): String = if (!isArabic) {
    if (n <= 1) "$n comparatif" else "$n comparatifs"
} else when {
    n == 1 -> "مقارنة واحدة"
    n == 2 -> "مقارنتان"
    n in 3..10 -> "$n مقارنات"
    else -> "$n مقارنة"
}

private fun formatArchiveCount(n: Int, isArabic: Boolean): String = if (!isArabic) {
    if (n <= 1) "$n photo" else "$n photos"
} else when {
    n == 1 -> "صورة واحدة"
    n == 2 -> "صورتان"
    n in 3..10 -> "$n صور"
    else -> "$n صورة"
}
