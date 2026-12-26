package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.remote.PlaceMediaDto
import dz.chetaibi.guide.data.remote.PublicReviewDto
import dz.chetaibi.guide.data.repository.GeoUtils
import dz.chetaibi.guide.ui.components.ImageAlbumDialog
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.StatusPill
import dz.chetaibi.guide.ui.components.SwimStatusBadge
import dz.chetaibi.guide.ui.components.VerificationBadge
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.HarborTerracotta
import dz.chetaibi.guide.ui.theme.SandGold
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.theme.TealDeep
import kotlinx.coroutines.launch

@Composable
fun PlaceDetailScreen(
    place: PlaceEntity,
    isFavorite: Boolean,
    serverApiBase: String,
    reviews: List<PublicReviewDto>,
    s: AppStrings,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLoadReviews: (String) -> Unit,
    onSubmitReview: (placeId: String, author: String, rating: Int, comment: String, onDone: (Boolean) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalChetaibiPalette.current
    val scope = rememberCoroutineScope()
    var showReviewDialog by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var openAlbumIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(place.id) {
        feedbackBanner = null
        onLoadReviews(place.id)
    }

    val galleryUrls = remember(place.imageUrl, place.mediaJson) {
        val list = mutableListOf<String>()
        if (place.imageUrl.isNotBlank()) list.add(place.imageUrl)
        try {
            val type = object : TypeToken<List<PlaceMediaDto>>() {}.type
            val extra: List<PlaceMediaDto> = Gson().fromJson(place.mediaJson, type) ?: emptyList()
            for (m in extra) if (m.url.isNotBlank() && !list.contains(m.url)) list.add(m.url)
        } catch (_: Exception) {
        }
        if (list.isEmpty()) list.add("") // Fallback to bundled artwork
        list
    }

    val pagerState = rememberPagerState(pageCount = { galleryUrls.size })

    val diffText = when (place.accessDifficulty) {
        "easy" -> s.diffEasy
        "moderate" -> s.diffModerate
        else -> s.diffRugged
    }
    val distKm = if (place.latitude != null && place.longitude != null) {
        GeoUtils.haversineKm(GeoUtils.CHETAIBI_CENTER_LAT, GeoUtils.CHETAIBI_CENTER_LNG, place.latitude, place.longitude)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                PlaceMediaImage(
                    imageUrl = galleryUrls[page],
                    fallbackKey = place.imageKey,
                    serverApiBase = serverApiBase,
                    contentDescription = if (s.isArabic) place.nameAr else place.nameFr,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { openAlbumIndex = page },
                )
            }
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(14.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f)),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = TealDeep)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(14.dp),
            ) {
                IconButton(
                    onClick = {
                        val name = if (s.isArabic) place.nameAr else place.nameFr
                        val share = "$name\n${GeoUtils.formatCoordsLtr(place.latitude, place.longitude)}"
                        dz.chetaibi.guide.ui.util.SafeIntents.shareText(context, share, name, s.isArabic)
                    },
                    modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.92f)),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = TealDeep)
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.92f)),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) HarborTerracotta else TealDeep,
                    )
                }
            }

            if (galleryUrls.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    repeat(galleryUrls.size) { idx ->
                        Box(
                            modifier = Modifier
                                .size(if (pagerState.currentPage == idx) 9.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (pagerState.currentPage == idx) Color.White else Color.White.copy(alpha = 0.45f))
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .clickable { openAlbumIndex = pagerState.currentPage },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Collections, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${pagerState.currentPage + 1}/${galleryUrls.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (galleryUrls.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(galleryUrls) { idx, url ->
                    val selected = pagerState.currentPage == idx
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) palette.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier
                            .width(74.dp)
                            .height(58.dp)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            PlaceMediaImage(
                                imageUrl = url,
                                fallbackKey = place.imageKey,
                                serverApiBase = serverApiBase,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (idx == 0) {
                                Surface(
                                    color = palette.primary.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(bottomEnd = 8.dp),
                                    modifier = Modifier.align(Alignment.TopStart),
                                ) {
                                    Text(
                                        text = if (s.isArabic) "رئيسية" else "Une",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val rawName = if (s.isArabic) place.nameAr else place.nameFr
            val isExcursion = place.id == "plc-cap-de-fer" || rawName.contains("رحلة مجاورة") || rawName.contains("Excursion", ignoreCase = true)
            val displayName = rawName
                .replace("(رحلة مجاورة)", "")
                .replace("(Excursion)", "", ignoreCase = true)
                .trim()
            Text(displayName, style = MaterialTheme.typography.headlineMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerificationBadge(place.verificationStatus, s)
                if (isExcursion) {
                    Surface(
                        color = SandGold.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = if (s.isArabic) "رحلة مجاورة" else "Excursion voisine",
                            color = Color(0xFF5D3A08),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    SwimStatusBadge(place.swimmingStatus, s)
                }
            }

            // 3-stat summary strip
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatCell(if (s.isArabic) "الوصول" else "Accès", diffText)
                    if (distKm != null) {
                        StatCell(if (s.isArabic) "المسافة" else "Distance", String.format(java.util.Locale.US, "%.1f %s", distKm, s.kmUnit))
                    }
                    StatCell(
                        if (s.isArabic) "التقييم" else "Note",
                        if (place.avgRating > 0) String.format(java.util.Locale.US, "%.1f ★", place.avgRating) else "—",
                    )
                }
            }

            if (feedbackBanner != null) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(feedbackBanner!!, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }

            Text(if (s.isArabic) place.descriptionAr else place.descriptionFr, style = MaterialTheme.typography.bodyLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (place.latitude != null && place.longitude != null) {
                    Button(
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            val label = if (s.isArabic) place.nameAr else place.nameFr
                            dz.chetaibi.guide.ui.util.SafeIntents.openGeo(context, place.latitude, place.longitude, label, s.isArabic)
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openInMaps, maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                    }
                }
                if (place.phone.isNotBlank()) {
                    OutlinedButton(
                        shape = RoundedCornerShape(14.dp),
                        onClick = { dz.chetaibi.guide.ui.util.SafeIntents.openDialer(context, place.phone, s.isArabic) },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.callNow, maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val tips = if (s.isArabic) place.tipsAr else place.tipsFr
            if (tips.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(s.visitTips, style = MaterialTheme.typography.titleMedium)
                        Text(tips, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.coordinatesLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(GeoUtils.formatCoordsLtr(place.latitude, place.longitude), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(s.reviewsTitle, style = MaterialTheme.typography.titleMedium)
                OutlinedButton(shape = RoundedCornerShape(12.dp), onClick = { showReviewDialog = true }) { Text(s.addReview) }
            }

            if (reviews.isEmpty()) {
                Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                reviews.forEach { rev ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(rev.authorName, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = SandGold, modifier = Modifier.size(16.dp))
                                    Text("${rev.rating}/5", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    openAlbumIndex?.let { startIdx ->
        ImageAlbumDialog(
            imageUrls = galleryUrls,
            fallbackKey = place.imageKey,
            initialIndex = startIdx,
            serverApiBase = serverApiBase,
            onDismiss = { openAlbumIndex = null },
        )
    }

    if (showReviewDialog) {
        var author by remember { mutableStateOf("") }
        var comment by remember { mutableStateOf("") }
        var rating by remember { mutableFloatStateOf(5f) }

        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(s.addReview) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = author, onValueChange = { author = it.take(80) }, label = { Text(s.authorName) }, singleLine = true)
                    Text("${rating.toInt()} / 5 ★")
                    Slider(value = rating, onValueChange = { rating = it }, valueRange = 1f..5f, steps = 3)
                    OutlinedTextField(value = comment, onValueChange = { comment = it.take(1000) }, label = { Text(s.commentHint) }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    enabled = author.trim().length >= 2 && comment.trim().length >= 4,
                    onClick = {
                        onSubmitReview(place.id, author, rating.toInt(), comment) { sentLive ->
                            feedbackBanner = if (sentLive) s.sentModeration else s.queuedOffline
                        }
                        showReviewDialog = false
                    },
                ) { Text(s.send) }
            },
            dismissButton = { TextButton(onClick = { showReviewDialog = false }) { Text("×") } },
        )
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
