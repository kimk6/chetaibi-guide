package dz.chetaibi.guide.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.R
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.repository.GeoUtils
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.CautionAmber
import dz.chetaibi.guide.ui.theme.DangerRed
import dz.chetaibi.guide.ui.theme.EdoughPine
import dz.chetaibi.guide.ui.theme.HarborTerracotta
import dz.chetaibi.guide.ui.theme.SandGold
import dz.chetaibi.guide.ui.theme.TealBright
import dz.chetaibi.guide.ui.theme.TealDeep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

@DrawableRes
fun drawableForKey(key: String): Int = when (key) {
    "chetaibi_sables_dor" -> R.drawable.chetaibi_sables_dor
    "chetaibi_fishing_port" -> R.drawable.chetaibi_fishing_port
    "chetaibi_sainte_piastre" -> R.drawable.chetaibi_sainte_piastre
    "chetaibi_tacatua_heritage" -> R.drawable.chetaibi_tacatua_heritage
    "chetaibi_cap_de_fer" -> R.drawable.chetaibi_cap_de_fer
    else -> R.drawable.chetaibi_hero_baie
}

fun categoryIcon(iconKey: String): ImageVector = when (iconKey) {
    "beach" -> Icons.Default.BeachAccess
    "forest" -> Icons.Default.Forest
    "history" -> Icons.Default.AccountBalance
    "port" -> Icons.Default.DirectionsBoat
    "services" -> Icons.Default.LocationCity
    "food" -> Icons.Default.Restaurant
    else -> Icons.Default.Place
}

private object ImageMemoryCache {
    val lru = object : LruCache<String, Bitmap>(24) {}
}

fun resolveRemoteImageUrl(serverApiBase: String, relativeOrAbsolute: String): String {
    val trimmed = relativeOrAbsolute.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    val origin = serverApiBase.substringBefore("/api/").trimEnd('/')
    return if (trimmed.startsWith("/")) "$origin$trimmed" else "$origin/$trimmed"
}

/**
 * Loads admin-uploaded photos (/uploads/...) asynchronously with memory + disk caching
 * and falls back seamlessly to bundled Chétaïbi artwork when offline or empty.
 */
@Composable
fun PlaceMediaImage(
    imageUrl: String,
    fallbackKey: String,
    serverApiBase: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val resolvedUrl = remember(imageUrl, serverApiBase) {
        resolveRemoteImageUrl(serverApiBase, imageUrl)
    }
    var bitmap by remember(resolvedUrl) {
        mutableStateOf(if (resolvedUrl.isNotEmpty()) ImageMemoryCache.lru.get(resolvedUrl) else null)
    }

    LaunchedEffect(resolvedUrl) {
        if (resolvedUrl.isEmpty() || bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            try {
                val hash = MessageDigest.getInstance("SHA-256")
                    .digest(resolvedUrl.toByteArray())
                    .joinToString("") { "%02x".format(it) }
                    .take(24)
                val cacheDir = File(context.cacheDir, "place_images").apply { mkdirs() }
                val cachedFile = File(cacheDir, "$hash.img")
                if (cachedFile.exists() && cachedFile.length() > 0) {
                    BitmapFactory.decodeFile(cachedFile.absolutePath)
                } else {
                    val conn = (URL(resolvedUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 8000
                        instanceFollowRedirects = true
                    }
                    if (conn.responseCode == 200) {
                        val bytes = conn.inputStream.use { it.readBytes() }
                        cachedFile.writeBytes(bytes)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } else null
                }
            } catch (_: Exception) {
                null
            }
        }
        if (loaded != null) {
            ImageMemoryCache.lru.put(resolvedUrl, loaded)
            bitmap = loaded
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(drawableForKey(fallbackKey)),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

@Composable
fun StatusPill(text: String, container: Color, content: Color) {
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun VerificationBadge(status: String, s: AppStrings) {
    if (status == "pending_field_check") return
    val (label, bg, fg) = when (status) {
        "verified" -> Triple(s.verifiedBadge, EdoughPine.copy(alpha = 0.14f), EdoughPine)
        "seasonal_update" -> Triple(s.seasonalBadge, TealBright.copy(alpha = 0.15f), TealDeep)
        else -> return
    }
    if (label.isBlank()) return
    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            if (status == "verified") {
                Icon(Icons.Default.Verified, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
        }
    }
}

@Composable
fun SwimStatusBadge(status: String, s: AppStrings) {
    if (!dz.chetaibi.guide.ui.util.ChetaibiSeason.isSwimmingSeasonNow()) {
        val label = if (s.isArabic) "خارج موسم السباحة" else "Hors saison"
        StatusPill(label, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val (label, bg, fg) = when (status) {
        "allowed" -> Triple(s.swimAllowed, EdoughPine.copy(alpha = 0.14f), EdoughPine)
        "caution" -> Triple(s.swimCaution, CautionAmber.copy(alpha = 0.14f), CautionAmber)
        "prohibited" -> Triple(s.swimProhibited, DangerRed.copy(alpha = 0.14f), DangerRed)
        else -> Triple(s.swimNa, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    StatusPill(label, bg, fg)
}

@Composable
fun PlaceCard(
    place: PlaceEntity,
    isFavorite: Boolean,
    serverApiBase: String,
    s: AppStrings,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val distKm = remember(place.latitude, place.longitude) {
        if (place.latitude != null && place.longitude != null) {
            GeoUtils.haversineKm(GeoUtils.CHETAIBI_CENTER_LAT, GeoUtils.CHETAIBI_CENTER_LNG, place.latitude, place.longitude)
        } else null
    }
    val cleanTitle = remember(place.nameAr, place.nameFr, s.isArabic) {
        (if (s.isArabic) place.nameAr else place.nameFr)
            .replace("(رحلة مجاورة)", "")
            .replace("(excursion voisine)", "")
            .trim()
    }
    val isExcursion = place.id == "plc-cap-de-fer" || place.nameAr.contains("رحلة مجاورة")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp),
            ) {
                PlaceMediaImage(
                    imageUrl = place.imageUrl,
                    fallbackKey = place.imageKey,
                    serverApiBase = serverApiBase,
                    contentDescription = cleanTitle,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.1f), Color.Transparent, Color(0xFF0A252C).copy(alpha = 0.58f))
                            )
                        )
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .size(40.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) HarborTerracotta else TealDeep,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                ) {
                    if (place.avgRating > 0.0) {
                        Surface(color = Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(999.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SandGold, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(String.format(java.util.Locale.US, "%.1f", place.avgRating), color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (distKm != null) {
                        Surface(color = Color.White.copy(alpha = 0.92f), shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f %s", distKm, s.kmUnit),
                                color = TealDeep,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = (if (s.isArabic) place.summaryAr else place.summaryFr).replace(" (Muharur)", "").replace("(Muharur)", ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isExcursion) {
                        StatusPill(
                            if (s.isArabic) "رحلة مجاورة" else "Excursion voisine",
                            SandGold.copy(alpha = 0.22f),
                            Color(0xFF5D3A08),
                        )
                    }
                    VerificationBadge(place.verificationStatus, s)
                    if (place.swimmingStatus != "not_applicable" && dz.chetaibi.guide.ui.util.ChetaibiSeason.isSwimmingSeasonNow()) {
                        SwimStatusBadge(place.swimmingStatus, s)
                    } else if (place.swimmingStatus != "not_applicable") {
                        SwimStatusBadge(place.swimmingStatus, s)
                    }
                }
            }
        }
    }
}
