package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import dz.chetaibi.guide.ui.util.ChetaibiSeason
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import dz.chetaibi.guide.ui.theme.EdoughPine
import dz.chetaibi.guide.ui.theme.HarborTerracotta
import dz.chetaibi.guide.ui.theme.SandGold
import dz.chetaibi.guide.ui.theme.TealBright
import dz.chetaibi.guide.ui.theme.TealDeep

@Composable
fun MunicipalityHeritageScreen(
    profile: MunicipalityProfileEntity?,
    mayors: List<MayorEntity>,
    historyEntries: List<HistoryEntryEntity>,
    archivePhotos: List<ArchivePhotoEntity>,
    thenAndNow: List<ThenAndNowEntity>,
    serverApiBase: String,
    initialSection: Int = 0,
    s: AppStrings,
    onOpenPlace: (String) -> Unit,
) {
    var activeTab by remember(initialSection) { mutableIntStateOf(initialSection) }
    var lightboxArchive by remember { mutableStateOf<ArchivePhotoEntity?>(null) }
    var fullscreenCompare by remember { mutableStateOf<ThenAndNowEntity?>(null) }

    val tabs = listOf(
        Triple(if (s.isArabic) "البلدية" else "Commune", Icons.Default.AccountBalance, 0),
        Triple(if (s.isArabic) "التاريخ" else "Chronologie", Icons.Default.AutoStories, 1),
        Triple(if (s.isArabic) "الأمس واليوم" else "Hier/Auj.", Icons.Default.Compare, 2),
        Triple(if (s.isArabic) "الأرشيف" else "Archives", Icons.Default.PhotoLibrary, 3),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Coastal header with fixed 4-tab bar (zero clipping on 'الأرشيف'!)
        Surface(
            color = TealDeep,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.statusBarsPadding().padding(top = 14.dp, bottom = 12.dp)) {
                Text(
                    text = if (s.isArabic) "بلدية شطايبي وذاكرتها" else "Commune & Mémoire",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
                Text(
                    text = if (s.isArabic) "مقر البلدية · الرؤساء · الخط الزمني · الأرشيف" else "APC · Présidents · Chronologie · Archives",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD4EEF2),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tabs.forEach { (label, icon, idx) ->
                        val selected = activeTab == idx
                        Surface(
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activeTab = idx },
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (selected) TealDeep else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) TealDeep else Color.White,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            0 -> MunicipalityAndMayorsContent(profile, mayors, serverApiBase, s)
            1 -> HistoryTimelineContent(historyEntries, serverApiBase, s)
            2 -> ThenAndNowListContent(thenAndNow, serverApiBase, s, onFullscreen = { fullscreenCompare = it }, onOpenPlace = onOpenPlace)
            else -> ArchiveGalleryContent(archivePhotos, serverApiBase, s, onOpen = { lightboxArchive = it })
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
                        fallbackKey = "chetaibi_tacatua_heritage",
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
                        Surface(color = SandGold, shape = RoundedCornerShape(999.dp)) {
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
}

@Composable
private fun MunicipalityAndMayorsContent(
    profile: MunicipalityProfileEntity?,
    mayors: List<MayorEntity>,
    serverApiBase: String,
    s: AppStrings,
) {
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (profile != null) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                            PlaceMediaImage(
                                imageUrl = profile.heroImageUrl,
                                fallbackKey = "chetaibi_fishing_port",
                                serverApiBase = serverApiBase,
                                contentDescription = profile.nameAr,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF072229).copy(alpha = 0.25f),
                                                Color.Transparent,
                                                Color(0xFF072229).copy(alpha = 0.88f),
                                            )
                                        )
                                    )
                            )
                            val founded = if (s.isArabic) profile.foundedNoteAr else profile.foundedNoteFr
                            if (founded.isNotBlank()) {
                                Surface(
                                    color = SandGold,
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
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                if (s.isArabic) profile.nameAr else profile.nameFr,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                            )
                        }

                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val descText = if (s.isArabic) profile.descriptionAr else profile.descriptionFr
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    descText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = if (descExpanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (descText.length > 130) {
                                    Text(
                                        text = if (descExpanded) {
                                            if (s.isArabic) "إخفاء" else "Réduire"
                                        } else {
                                            if (s.isArabic) "اقرأ المزيد" else "Lire la suite"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TealDeep,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { descExpanded = !descExpanded }
                                            .padding(vertical = 2.dp),
                                    )
                                }
                            }

                            // Address / Hours / Postal code rows
                            InfoLine(Icons.Default.LocationOn, "${if (s.isArabic) profile.addressAr else profile.addressFr} · ${profile.postalCode}")
                            val hours = if (s.isArabic) profile.openingHoursAr else profile.openingHoursFr
                            if (hours.isNotBlank()) {
                                InfoLine(Icons.Default.Schedule, hours)
                            }
                            if (profile.email.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = TealDeep, modifier = Modifier.size(18.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                profile.email,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(profile.email))
                                            emailCopied = true
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            if (emailCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = if (s.isArabic) "نسخ البريد الإلكتروني" else "Copier l’e-mail",
                                            tint = if (emailCopied) EdoughPine else TealDeep,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            // Action buttons
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (profile.latitude != null && profile.longitude != null) {
                                    Button(
                                        onClick = {
                                            val label = Uri.encode(if (s.isArabic) profile.nameAr else profile.nameFr)
                                            val uri = Uri.parse("geo:${profile.latitude},${profile.longitude}?q=${profile.latitude},${profile.longitude}($label)")
                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (s.isArabic) "الاتجاهات" else "Itinéraire")
                                    }
                                }
                                if (profile.email.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${profile.email}")))
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (s.isArabic) "مراسلة" else "Écrire")
                                    }
                                }
                                if (profile.phone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${profile.phone}")))
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            if (services.isNotEmpty()) {
                                Text(
                                    if (s.isArabic) "المصالح والخدمات الإدارية" else "Services administratifs",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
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
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                    ) {
                                                        Icon(
                                                            Icons.Default.VerifiedUser,
                                                            contentDescription = null,
                                                            tint = TealDeep,
                                                            modifier = Modifier.size(15.dp),
                                                        )
                                                        Text(
                                                            label,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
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

        // Reverse chronological Mayors Gallery (newest -> oldest, current pinned at top)
        val sortedMayors = mayors.sortedWith(
            compareByDescending<MayorEntity> { it.isCurrent }.thenByDescending { it.sortOrder }
        )
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    if (s.isArabic) "رؤساء المجلس الشعبي البلدي (من الأحدث إلى الأقدم)" else "Présidents d’APC (du plus récent au plus ancien)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (s.isArabic) "رئيس المجلس الحالي في الصدارة، ثم الرؤساء السابقون حتى عام 1962" else "Président en exercice en tête, puis mandats précédents jusqu’en 1962",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(sortedMayors, key = { it.id }) { m ->
            if (m.isCurrent) {
                // Flagship high-contrast card for current mayor (safe in both Light & Dark themes)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF08353F), Color(0xFF0E5462), Color(0xFF167281))
                            )
                        )
                        .border(2.dp, SandGold, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(SandGold.copy(alpha = 0.2f))
                                .padding(3.dp),
                        ) {
                            PlaceMediaImage(
                                imageUrl = m.photoUrl,
                                fallbackKey = "chetaibi_fishing_port",
                                serverApiBase = serverApiBase,
                                contentDescription = m.nameAr,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .border(2.5.dp, SandGold, CircleShape),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Surface(color = SandGold, shape = RoundedCornerShape(999.dp)) {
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
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                ChetaibiSeason.formatPeriodRange(if (s.isArabic) m.periodAr else m.periodFr, s.isArabic),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFBCEEF4),
                                fontWeight = FontWeight.SemiBold,
                            )
                            val bio = if (s.isArabic) m.bioAr else m.bioFr
                            if (bio.isNotBlank()) {
                                Text(
                                    bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE0F1F4),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        PlaceMediaImage(
                            imageUrl = m.photoUrl,
                            fallbackKey = "chetaibi_fishing_port",
                            serverApiBase = serverApiBase,
                            contentDescription = m.nameAr,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, TealBright.copy(alpha = 0.5f), CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                        fontWeight = FontWeight.SemiBold,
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
                                Text(bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            if (m.isDec) {
                                Surface(color = CautionAmber.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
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
private fun InfoLine(icon: ImageVector, text: String, isLtr: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = TealDeep, modifier = Modifier.size(18.dp))
        if (isLtr) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HistoryTimelineContent(
    historyEntries: List<HistoryEntryEntity>,
    serverApiBase: String,
    s: AppStrings,
) {
    var expandedId by remember { mutableStateOf(historyEntries.firstOrNull()?.id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                Text(
                    if (s.isArabic) "رحلة شطايبي عبر الزمن" else "Chétaïbi à travers les siècles",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (s.isArabic) "من تاكاتوا الرومانية وتكوش إلى شطايبي اليوم" else "De l’antique Tacatua et Tekkouch à Chétaïbi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(historyEntries.indices.toList(), key = { historyEntries[it].id }) { idx ->
            val h = historyEntries[idx]
            val isLast = idx == historyEntries.lastIndex
            val expanded = expandedId == h.id
            Row(modifier = Modifier.fillMaxWidth()) {
                // Vertical timeline rail + glowing node
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (expanded) HarborTerracotta else TealDeep)
                            .border(3.dp, if (expanded) SandGold else TealBright.copy(alpha = 0.4f), CircleShape),
                    )
                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(if (expanded) 180.dp else 92.dp)
                                .background(TealBright.copy(alpha = 0.35f)),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (expanded) 4.dp else 1.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 14.dp)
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
                                Surface(color = TealDeep, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        ChetaibiSeason.formatPeriodRange(h.yearRange, s.isArabic),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                                Surface(color = SandGold.copy(alpha = 0.24f), shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        if (s.isArabic) h.eraLabelAr else h.eraLabelFr,
                                        color = Color(0xFF5D3A08),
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
                                        fallbackKey = "chetaibi_tacatua_heritage",
                                        serverApiBase = serverApiBase,
                                        contentDescription = h.titleAr,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(12.dp)),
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    if (s.isArabic) "بين الأمس واليوم" else "Hier & Aujourd’hui",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (s.isArabic) "حرّك الفاصل لمقارنة معالم شطايبي بين الماضي والحاضر" else "Glissez le curseur pour comparer Chétaïbi hier et aujourd’hui",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(items, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (s.isArabic) item.titleAr else item.titleFr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onFullscreen(item) }) {
                            Icon(Icons.Default.Fullscreen, contentDescription = null, tint = TealDeep)
                        }
                    }
                    val desc = if (s.isArabic) item.descriptionAr else item.descriptionFr
                    if (desc.isNotBlank()) {
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!item.placeId.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onOpenPlace(item.placeId) },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (s.isArabic) "عرض الموقع على الخريطة" else "Voir le lieu")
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
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    if (s.isArabic) "أرشيف صور شطايبي" else "Galerie d’archives",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (s.isArabic) "اضغط على أي صورة لعرضها بالحجم الكامل" else "Appuyez sur une photo pour l’agrandir",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(rows) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { photo ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpen(photo) },
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                                PlaceMediaImage(
                                    imageUrl = photo.imageUrl,
                                    fallbackKey = "chetaibi_tacatua_heritage",
                                    serverApiBase = serverApiBase,
                                    contentDescription = photo.titleAr,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (photo.yearLabel.isNotBlank()) {
                                    Surface(
                                        color = Color(0xFF0A1F24).copy(alpha = 0.78f),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                                    ) {
                                        Text(
                                            photo.yearLabel,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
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
