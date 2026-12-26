package dz.chetaibi.guide.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dz.chetaibi.guide.data.local.AnnouncementEntity
import dz.chetaibi.guide.ui.util.announcementImageUrls
import kotlin.math.abs

private data class PosterSlide(
    val announcementId: String,
    val imageUrl: String,
    val key: String,
)

/**
 * Pure Image-Only Fullscreen Municipal Announcement Poster Viewer.
 * Flattens multi-image announcements so users swipe seamlessly across all photos
 * of each announcement and directly on to the next announcement in order.
 */
@Composable
fun AnnouncementPosterDialog(
    announcements: List<AnnouncementEntity>,
    initialIndex: Int,
    serverApiBase: String,
    isArabic: Boolean = true,
    onSeen: (String) -> Unit,
    onOpenArchive: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    if (announcements.isEmpty()) return
    val slides = remember(announcements) {
        val out = mutableListOf<PosterSlide>()
        announcements.forEach { ann ->
            val urls = announcementImageUrls(ann)
            urls.forEachIndexed { i, u ->
                out.add(PosterSlide(announcementId = ann.id, imageUrl = u, key = "${ann.id}#$i#$u"))
            }
        }
        out
    }
    if (slides.isEmpty()) return

    val targetAnnId = announcements.getOrNull(initialIndex.coerceIn(0, announcements.lastIndex))?.id
    val initialSlideIdx = remember(slides, targetAnnId) {
        slides.indexOfFirst { it.announcementId == targetAnnId }.coerceAtLeast(0)
    }

    ZoomableMediaDialog(
        slideKeys = slides.map { it.key },
        imageUrls = slides.map { it.imageUrl },
        fallbackKey = "chetaibi_hero_baie",
        initialIndex = initialSlideIdx,
        serverApiBase = serverApiBase,
        showStoryBars = true,
        showCounterPill = false,
        onPageChanged = { idx ->
            slides.getOrNull(idx)?.let { onSeen(it.announcementId) }
        },
        topStartAction = if (onOpenArchive != null) {
            {
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .springClickable(scaleDown = 0.94f) {
                            onDismiss()
                            onOpenArchive()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "أرشيف الإعلانات" else "Archives",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        } else null,
        onDismiss = onDismiss,
    )
}

/**
 * Fullscreen pinch-to-zoom, double-tap zoom, swipeable photo album viewer for Places & Beaches.
 */
@Composable
fun ImageAlbumDialog(
    imageUrls: List<String>,
    fallbackKey: String,
    initialIndex: Int,
    serverApiBase: String,
    onDismiss: () -> Unit,
) {
    if (imageUrls.isEmpty()) return
    ZoomableMediaDialog(
        slideKeys = imageUrls.mapIndexed { i, u -> "$i#$u" },
        imageUrls = imageUrls,
        fallbackKey = fallbackKey,
        initialIndex = initialIndex.coerceIn(0, imageUrls.lastIndex),
        serverApiBase = serverApiBase,
        showStoryBars = false,
        showCounterPill = imageUrls.size > 1,
        onPageChanged = {},
        topStartAction = null,
        onDismiss = onDismiss,
    )
}

@Composable
private fun ZoomableMediaDialog(
    slideKeys: List<String>,
    imageUrls: List<String>,
    fallbackKey: String,
    initialIndex: Int,
    serverApiBase: String,
    showStoryBars: Boolean,
    showCounterPill: Boolean,
    onPageChanged: (Int) -> Unit,
    topStartAction: (@Composable () -> Unit)?,
    onDismiss: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, imageUrls.lastIndex),
        pageCount = { imageUrls.size },
    )
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage, slideKeys) {
        isCurrentPageZoomed = false
        onPageChanged(pagerState.currentPage)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val url = imageUrls.getOrNull(page) ?: return@HorizontalPager
                val itemKey = slideKeys.getOrNull(page) ?: "$page"
                var scale by remember(itemKey) { mutableFloatStateOf(1f) }
                var offset by remember(itemKey) { mutableStateOf(Offset.Zero) }

                LaunchedEffect(pagerState.currentPage) {
                    if (pagerState.currentPage != page && scale != 1f) {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }

                LaunchedEffect(scale, pagerState.currentPage) {
                    if (pagerState.currentPage == page) {
                        isCurrentPageZoomed = scale > 1.04f
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .pointerInput(itemKey) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.15f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.4f
                                    }
                                },
                            )
                        }
                        .pointerInput(itemKey) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pointerCount = event.changes.count { it.pressed }
                                    if (pointerCount >= 2 || scale > 1.04f) {
                                        val zoomChange = if (pointerCount >= 2) event.calculateZoom() else 1f
                                        val panChange = event.calculatePan()
                                        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                                        if (nextScale > 1.04f) {
                                            val maxX = (size.width * (nextScale - 1f)) / 2f
                                            val maxY = (size.height * (nextScale - 1f)) / 2f
                                            offset = Offset(
                                                x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                                y = (offset.y + panChange.y).coerceIn(-maxY, maxY),
                                            )
                                        } else {
                                            offset = Offset.Zero
                                        }
                                        scale = nextScale
                                        if (pointerCount >= 2 || abs(panChange.x) > 0f || abs(panChange.y) > 0f) {
                                            event.changes.forEach { change ->
                                                if (change.positionChanged()) change.consume()
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                ) {
                    PlaceMediaImage(
                        imageUrl = url,
                        fallbackKey = fallbackKey,
                        serverApiBase = serverApiBase,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                }
            }

            if (showStoryBars && imageUrls.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(imageUrls.size) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (idx <= pagerState.currentPage) Color.White
                                    else Color.White.copy(alpha = 0.30f)
                                ),
                        )
                    }
                }
            }

            if (topStartAction != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(top = if (showStoryBars && imageUrls.size > 1) 26.dp else 14.dp, start = 14.dp),
                ) {
                    topStartAction()
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = if (showStoryBars && imageUrls.size > 1) 26.dp else 14.dp, end = 14.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
            ) {
                Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
            }

            if (showCounterPill && imageUrls.size > 1) {
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${imageUrls.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
