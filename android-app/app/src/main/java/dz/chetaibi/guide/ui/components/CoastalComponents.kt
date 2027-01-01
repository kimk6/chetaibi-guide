package dz.chetaibi.guide.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import dz.chetaibi.guide.data.local.EventEntity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Directions
import com.google.gson.Gson
import com.google.gson.JsonArray
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Landscape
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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

// Bundled generated artwork removed; PlaceMediaImage displays real R2 media or a clean coastal gradient.

fun categoryIcon(iconKey: String): ImageVector = when (iconKey) {
    "beach" -> Icons.Default.BeachAccess
    "forest" -> Icons.Default.Forest
    "history" -> Icons.Default.AccountBalance
    "port" -> Icons.Default.DirectionsBoat
    "services" -> Icons.Default.LocationCity
    "food" -> Icons.Default.Restaurant
    else -> Icons.Default.Place
}

private const val MAX_IMAGE_BYTES = 10L * 1024L * 1024L
private const val MAX_IMAGE_DIMENSION_PX = 960
private const val MAX_DISK_CACHE_BYTES = 120L * 1024L * 1024L

internal object ImageMemoryCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 6L).toInt().coerceIn(16 * 1024, 48 * 1024)
    val lru = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }
}

fun clearImageMemoryCache() {
    ImageMemoryCache.lru.evictAll()
}

fun resolveRemoteImageUrl(serverApiBase: String, relativeOrAbsolute: String): String {
    val trimmed = relativeOrAbsolute.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.startsWith("https://")) return trimmed
    if (trimmed.startsWith("http://")) {
        return try {
            val host = URL(trimmed).host.lowercase()
            if (host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2") trimmed else ""
        } catch (_: Exception) {
            ""
        }
    }
    if (trimmed.contains("..") || trimmed.contains("\\")) return ""
    val origin = serverApiBase.substringBefore("/api/").trimEnd('/')
    if (!origin.startsWith("https://") && !origin.startsWith("http://localhost") && !origin.startsWith("http://127.0.0.1") && !origin.startsWith("http://10.0.2.2")) {
        return ""
    }
    return if (trimmed.startsWith("/")) "$origin$trimmed" else "$origin/$trimmed"
}

private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int = MAX_IMAGE_DIMENSION_PX): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

private fun decodeSampledFile(file: File, maxDim: Int = MAX_IMAGE_DIMENSION_PX): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(file.absolutePath, opts)
}

private fun readStreamCapped(stream: java.io.InputStream, maxBytes: Long): ByteArray? {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    var total = 0L
    while (true) {
        val n = stream.read(buf)
        if (n <= 0) break
        total += n
        if (total > maxBytes) return null
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

private fun pruneDiskCacheIfNeeded(cacheDir: File) {
    try {
        val files = cacheDir.listFiles() ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_DISK_CACHE_BYTES) return
        files.sortBy { it.lastModified() }
        for (f in files) {
            if (total <= MAX_DISK_CACHE_BYTES * 3 / 4) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    } catch (_: Exception) {
    }
}
private fun cachedImageFileFor(context: Context, resolvedUrl: String): File {
    val hash = MessageDigest.getInstance("SHA-256").digest(resolvedUrl.toByteArray()).joinToString("") { "%02x".format(it) }.take(24)
    val cacheDir = File(context.cacheDir, "place_images").apply { mkdirs() }
    return File(cacheDir, "$hash.img")
}

private fun decodeFromDiskCache(context: Context, resolvedUrl: String): Bitmap? {
    return try {
        val cachedFile = cachedImageFileFor(context, resolvedUrl)
        if (cachedFile.exists() && cachedFile.length() in 1..MAX_IMAGE_BYTES) {
            val decoded = decodeSampledFile(cachedFile)
            if (decoded != null) return decoded
            cachedFile.delete()
        }
        null
    } catch (_: Exception) {
        null
    }
}

private fun fetchAndCacheRemoteImage(context: Context, resolvedUrl: String): Bitmap? {
    var conn: HttpURLConnection? = null
    return try {
        val cachedFile = cachedImageFileFor(context, resolvedUrl)
        val cacheDir = cachedFile.parentFile ?: File(context.cacheDir, "place_images").apply { mkdirs() }
        conn = (URL(resolvedUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 8000
            instanceFollowRedirects = true
        }
        if (conn.responseCode == 200) {
            val contentLength = conn.contentLengthLong
            if (contentLength > MAX_IMAGE_BYTES) return null
            val finalUrl = conn.url?.toString() ?: resolvedUrl
            val finalHost = try { URL(finalUrl).host.lowercase() } catch (_: Exception) { "" }
            if (!finalUrl.startsWith("https://") && finalHost !in setOf("localhost", "127.0.0.1", "10.0.2.2")) {
                return null
            }
            val bytes = conn.inputStream.use { readStreamCapped(it, MAX_IMAGE_BYTES) } ?: return null
            val decoded = decodeSampledBitmap(bytes) ?: return null
            pruneDiskCacheIfNeeded(cacheDir)
            val tmpFile = File(cacheDir, "${cachedFile.nameWithoutExtension}.tmp")
            val bytesToStore = if (bytes.size > 350 * 1024) {
                val compressedOut = java.io.ByteArrayOutputStream()
                if (decoded.compress(Bitmap.CompressFormat.JPEG, 82, compressedOut)) {
                    compressedOut.toByteArray()
                } else bytes
            } else bytes
            tmpFile.writeBytes(bytesToStore)
            tmpFile.renameTo(cachedFile)
            decoded
        } else null
    } catch (_: Exception) {
        null
    } finally {
        conn?.disconnect()
    }
}

suspend fun preloadPlaceImages(context: Context, serverApiBase: String, imageUrls: List<String>) {
    withContext(Dispatchers.IO) {
        val resolved = imageUrls.map { resolveRemoteImageUrl(serverApiBase, it) }.filter { it.isNotEmpty() }.distinct()
        val uncached = mutableListOf<String>()
        for (url in resolved.take(28)) {
            if (ImageMemoryCache.lru.get(url) != null) continue
            val fromDisk = decodeFromDiskCache(context, url)
            if (fromDisk != null) {
                ImageMemoryCache.lru.put(url, fromDisk)
            } else {
                uncached.add(url)
            }
        }
        coroutineScope {
            uncached.take(18).map { url ->
                async(Dispatchers.IO) {
                    if (ImageMemoryCache.lru.get(url) == null) {
                        val fetched = fetchAndCacheRemoteImage(context, url)
                        if (fetched != null) {
                            ImageMemoryCache.lru.put(url, fetched)
                        }
                    }
                }
            }.awaitAll()
        }  
    }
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
    alignment: Alignment = Alignment.Center,
) {
    val context = LocalContext.current
    val resolvedUrl = remember(imageUrl, serverApiBase) {
        resolveRemoteImageUrl(serverApiBase, imageUrl)
    }
    var currentBitmap by remember {
        mutableStateOf(if (resolvedUrl.isNotEmpty()) ImageMemoryCache.lru.get(resolvedUrl) else null)
    }
    var previousBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val crossfadeAlpha = remember {
        androidx.compose.animation.core.Animatable(if (currentBitmap != null) 1f else 0f)
    }

    LaunchedEffect(resolvedUrl) {
        if (resolvedUrl.isEmpty()) return@LaunchedEffect
        val cached = ImageMemoryCache.lru.get(resolvedUrl)
        val nextBmp = cached
            ?: withContext(Dispatchers.IO) { decodeFromDiskCache(context, resolvedUrl) }?.also {
                ImageMemoryCache.lru.put(resolvedUrl, it)
            }
            ?: withContext(Dispatchers.IO) { fetchAndCacheRemoteImage(context, resolvedUrl) }?.also {
                ImageMemoryCache.lru.put(resolvedUrl, it)
            }
        if (nextBmp != null && nextBmp !== currentBitmap) {
            if (currentBitmap != null) {
                previousBitmap = currentBitmap
                currentBitmap = nextBmp
                crossfadeAlpha.snapTo(0f)
                crossfadeAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 260, easing = LinearEasing),
                )
                previousBitmap = null
            } else {
                currentBitmap = nextBmp
                if (cached != null) {
                    crossfadeAlpha.snapTo(1f)
                } else {
                    crossfadeAlpha.snapTo(0f)
                    crossfadeAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 180, easing = LinearEasing),
                    )
                }
            }
        }
    }

    val imageAlpha = crossfadeAlpha.value
    
    Box(modifier = modifier) {
        if (currentBitmap == null && previousBitmap == null) {
            val shimmerTransition = rememberInfiniteTransition(label = "placeShimmer")
            val translateAnim by shimmerTransition.animateFloat(
                initialValue = -400f,
                targetValue = 1200f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1250, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "placeShimmerOffset",
            )
            val shimmerBrush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0A4D5C),
                    Color(0xFF157688),
                    Color(0xFF2897A8),
                    Color(0xFF157688),
                    Color(0xFF0A4D5C),
                ),
                start = Offset(translateAnim, 0f),
                end = Offset(translateAnim + 420f, 320f),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(shimmerBrush),
            ) {
                Icon(
                    imageVector = Icons.Default.Landscape,
                    contentDescription = contentDescription,
                    tint = Color.White.copy(alpha = 0.24f),
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        if (previousBitmap != null && imageAlpha < 1f) {
            Image(
                bitmap = previousBitmap!!.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
            alignment = alignment,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap!!.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
            alignment = alignment,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = imageAlpha },
            )
        }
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
    if (status == "not_applicable") return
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

private val sharedGson = Gson()

fun detectBeachType(place: PlaceEntity): String? {
    if (place.categoryId != "cat-beaches") return null
    val text = "${place.nameAr} ${place.nameFr} ${place.summaryAr} ${place.summaryFr} ${place.descriptionAr} ${place.descriptionFr}".lowercase()
    return when {
        text.contains("رملي") || text.contains("رمال") || text.contains("sable") -> "sandy"
        text.contains("صخري") || text.contains("صخور") || text.contains("rocheux") || text.contains("roche") -> "rocky"
        text.contains("حصوي") || text.contains("حصى") || text.contains("galets") || text.contains("مختلط") || text.contains("mixte") -> "pebble"
        else -> null
    }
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
    val palette = dz.chetaibi.guide.ui.theme.LocalChetaibiPalette.current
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
    val inSwimSeason = dz.chetaibi.guide.ui.util.ChetaibiSeason.isSwimmingSeasonNow()
    val mediaCount = remember(place.mediaJson) {
        if (place.mediaJson.isBlank() || place.mediaJson.trim() == "[]") 0
        else try {
            sharedGson.fromJson(place.mediaJson, JsonArray::class.java)?.size() ?: 0
        } catch (_: Exception) {
            0
        }
    }
    val beachType = remember(place.id, place.categoryId, place.nameAr, place.nameFr, place.summaryAr, place.summaryFr, place.descriptionAr, place.descriptionFr) {
        detectBeachType(place)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .springClickable(scaleDown = 0.985f, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp),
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
                                0.0f to Color.Black.copy(alpha = 0.14f),
                                0.45f to Color.Transparent,
                                1.0f to Color(0xFF061E29).copy(alpha = 0.62f),
                            )
                        )
                )

                // Top-Start: Excursion or Verified badge for immediate scan clarity
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    if (isExcursion) {
                        Surface(color = palette.secondary, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                if (s.isArabic) "رحلة مجاورة" else "Excursion",
                                color = Color(0xFF14213D),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    } else if (place.verificationStatus == "verified") {
                        Surface(color = Color(0xFF061E29).copy(alpha = 0.58f), shape = RoundedCornerShape(999.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.verifiedBadge, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Top-End: Refined dark glass favorite heart
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(36.dp)
                        .springClickable(scaleDown = 0.85f, pressAlpha = 0.88f, onClick = onToggleFavorite)
                        .clip(CircleShape)
                        .background(Color(0xFF061E29).copy(alpha = 0.48f)),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) palette.accent else Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }

                // Bottom-Start: Rating & distance pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                ) {
                    if (place.avgRating > 0.0) {
                        Surface(color = Color(0xFF061E29).copy(alpha = 0.68f), shape = RoundedCornerShape(999.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SandGold, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(String.format(java.util.Locale.US, "%.1f", place.avgRating), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (distKm != null) {
                        Surface(color = Color.White.copy(alpha = 0.94f), shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f %s", distKm, s.kmUnit),
                                color = palette.primaryDark,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Bottom-End: Album count badge when multiple photos exist
                if (mediaCount > 1) {
                    Surface(
                        color = Color(0xFF061E29).copy(alpha = 0.68f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Collections,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = mediaCount.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = cleanTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (inSwimSeason && place.swimmingStatus != "not_applicable") {
                        Spacer(Modifier.width(8.dp))
                        SwimStatusBadge(place.swimmingStatus, s)
                    }
                    if (place.categoryId == "cat-beaches" && beachType != null) {
                        Spacer(Modifier.width(6.dp))
                        val beachLabel = when (beachType) {
                            "sandy" -> if (s.isArabic) "رملي" else "Sable"
                            "rocky" -> if (s.isArabic) "صخري" else "Rocheux"
                            "pebble" -> if (s.isArabic) "حصوي" else "Galets"
                            else -> ""
                        }
                        if (beachLabel.isNotEmpty()) {
                            Surface(
                                color = palette.primary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = beachLabel,
                                    color = palette.primary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
             val summaryText = (if (s.isArabic) place.summaryAr else place.summaryFr).replace(" (Muharur)", "").replace("(Muharur)", "")
val cardContext = LocalContext.current
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp),
verticalAlignment = Alignment.CenterVertically,
) {
Text(
text = summaryText,
style = MaterialTheme.typography.bodySmall,
color = MaterialTheme.colorScheme.onSurfaceVariant,
maxLines = 2,
overflow = TextOverflow.Ellipsis,
modifier = Modifier.weight(1f),
)
if (place.latitude != null && place.longitude != null) {
Surface(
color = palette.primary.copy(alpha = 0.11f),
shape = RoundedCornerShape(12.dp),
modifier = Modifier
.size(34.dp)
.springClickable(scaleDown = 0.9f) {
dz.chetaibi.guide.ui.util.SafeIntents.openGeo(
cardContext,
place.latitude,
place.longitude,
cleanTitle,
s.isArabic,
)
},
) {
Box(contentAlignment = Alignment.Center) {
Icon(
imageVector = Icons.Default.Directions,
contentDescription = if (s.isArabic) "الاتجاهات" else "Itinéraire",
tint = palette.primary,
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
data class NoticeStyle(
    val labelAr: String,
    val labelFr: String,
    val color: Color,
    val icon: ImageVector,
)

fun noticeStyleFor(eventType: String): NoticeStyle = when (eventType.lowercase()) {
    "urgent" -> NoticeStyle("تحذير عاجل", "Alerte urgente", Color(0xFFEF4444), Icons.Default.Warning)
    "alert" -> NoticeStyle("تنبيه مهم", "Avis important", Color(0xFFF59E0B), Icons.Default.NotificationsActive)
    "notice", "info" -> NoticeStyle("تنويه / بلاغ", "Note officielle", Color(0xFF38BDF8), Icons.Default.Info)
    "note", "heritage", "season" -> NoticeStyle("ملاحظة", "Remarque", Color(0xFF10B981), Icons.Default.AutoAwesome)
    "event", "festival" -> NoticeStyle("فعالية / موعد", "Événement", Color(0xFFA855F7), Icons.Default.Event)
    else -> NoticeStyle("تنويه", "Info", Color(0xFF38BDF8), Icons.Default.Info)
}

fun resolveNoticeDisplayTitle(event: EventEntity, isArabic: Boolean): String {
    val raw = (if (isArabic) event.titleAr else event.titleFr.ifBlank { event.titleAr }).trim()
    val norm = raw.replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ة", "ه").replace("ى", "ي").lowercase()
    val words = norm.split(Regex("\\s+")).filter { it.isNotBlank() }
    val genericSet = setOf("تنويه", "تنبيه", "تحذير", "ملاحظه", "بلاغ", "فعاليه", "اعلان", "خبر", "معلومه", "info", "alerte", "avis", "note")
    val isGeneric = raw.isBlank() || (words.size == 1 && words[0] in genericSet)
    if (!isGeneric) return raw
    return when (event.eventType.lowercase()) {
        "urgent" -> if (isArabic) "تحذير عاجل من بلدية شطايبي" else "Alerte urgente de la commune"
        "alert" -> if (isArabic) "تنبيه مهم للمواطنين والزوار" else "Avis important aux citoyens"
        "note", "heritage", "season" -> if (isArabic) "ملاحظة جديدة لك اليوم" else "Nouvelle remarque du jour"
        "event", "festival" -> if (isArabic) "فعالية قادمة في شطايبي" else "Événement à venir à Chétaïbi"
        else -> if (isArabic) "تنويه جديد من بلدية شطايبي" else "Nouvelle note de la commune"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticeDetailBottomSheet(
    event: EventEntity,
    isArabic: Boolean,
    onDismiss: () -> Unit,
) {
    val style = noticeStyleFor(event.eventType)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val title = resolveNoticeDisplayTitle(event, isArabic)
    val body = (if (isArabic) event.bodyAr else event.bodyFr.ifBlank { event.bodyAr }).trim()
    val shareText = buildString {
        append(if (isArabic) style.labelAr else style.labelFr)
        append(" · ")
        append(title)
        if (body.isNotBlank() && body != title) {
            append("\n\n")
            append(body)
        }
        append("\n\n— ")
        append(if (isArabic) "دليل شطايبي" else "Guide Chétaïbi")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                color = style.color.copy(alpha = 0.10f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, style.color.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(style.color.copy(alpha = 0.18f)),
                    ) {
                        Icon(
                            imageVector = style.icon,
                            contentDescription = null,
                            tint = style.color,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isArabic) style.labelAr else style.labelFr,
                            style = MaterialTheme.typography.labelMedium,
                            color = style.color,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp, lineHeight = 22.sp),
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (body.isNotBlank() && body != title) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = style.color),
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(
                        text = if (isArabic) "تمت القراءة" else "Lu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, if (isArabic) "مشاركة" else "Partager"))
                    },
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "مشاركة" else "Partager",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .springClickable(scaleDown = 0.92f) {
                            clipboard.setText(AnnotatedString(shareText))
                            Toast.makeText(
                                context,
                                if (isArabic) "تم نسخ النص" else "Texte copié",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = if (isArabic) "نسخ" else "Copier",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun HeroNoticeCustomIcon(
    type: String,
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (type.lowercase()) {
            "announcement" -> {
                val body = Path().apply {
                    moveTo(w * 0.20f, h * 0.38f)
                    lineTo(w * 0.56f, h * 0.24f)
                    lineTo(w * 0.56f, h * 0.74f)
                    lineTo(w * 0.20f, h * 0.60f)
                    close()
                }
                drawPath(body, color = tint.copy(alpha = 0.28f))
                drawPath(body, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.26f, h * 0.62f), Offset(w * 0.32f, h * 0.82f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                val wave = Path().apply {
                    moveTo(w * 0.70f, h * 0.34f)
                    quadraticTo(w * 0.84f, h * 0.49f, w * 0.70f, h * 0.64f)
                }
                drawPath(wave, color = tint, style = stroke)
            }
            "urgent" -> {
                val tri = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.82f)
                    lineTo(w * 0.12f, h * 0.82f)
                    close()
                }
                drawPath(tri, color = tint.copy(alpha = 0.24f))
                drawPath(tri, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.60f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.72f))
            }
            "alert" -> {
                val bell = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    cubicTo(w * 0.28f, h * 0.16f, w * 0.24f, h * 0.40f, w * 0.24f, h * 0.56f)
                    lineTo(w * 0.16f, h * 0.72f)
                    lineTo(w * 0.84f, h * 0.72f)
                    lineTo(w * 0.76f, h * 0.56f)
                    cubicTo(w * 0.76f, h * 0.40f, w * 0.72f, h * 0.16f, w * 0.50f, h * 0.16f)
                    close()
                }
                drawPath(bell, color = tint.copy(alpha = 0.25f))
                drawPath(bell, color = tint, style = stroke)
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.83f))
            }
            "note", "heritage", "season" -> {
                val star = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    quadraticTo(w * 0.55f, h * 0.45f, w * 0.90f, h * 0.50f)
                    quadraticTo(w * 0.55f, h * 0.55f, w * 0.50f, h * 0.90f)
                    quadraticTo(w * 0.45f, h * 0.55f, w * 0.10f, h * 0.50f)
                    quadraticTo(w * 0.45f, h * 0.45f, w * 0.50f, h * 0.10f)
                    close()
                }
                drawPath(star, color = tint.copy(alpha = 0.30f))
                drawPath(star, color = tint, style = stroke)
            }
            "event", "festival" -> {
                drawRoundRect(
                    color = tint.copy(alpha = 0.22f),
                    topLeft = Offset(w * 0.16f, h * 0.24f),
                    size = Size(w * 0.68f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.24f),
                    size = Size(w * 0.68f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.18f, h * 0.44f), Offset(w * 0.82f, h * 0.44f), strokeWidth = w * 0.09f)
                drawLine(tint, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.34f, h * 0.28f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.66f, h * 0.28f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.64f))
            }
            else -> {
                drawCircle(tint.copy(alpha = 0.22f), radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(tint, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.33f))
                drawLine(tint, Offset(w * 0.50f, h * 0.47f), Offset(w * 0.50f, h * 0.68f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
            }
        }
    }
}
