package dz.chetaibi.guide.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import dz.chetaibi.guide.ui.components.preloadPlaceImages
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.data.local.OnboardingSeedData
import dz.chetaibi.guide.data.local.OnboardingSlideEntity
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.i18n.AppStrings
import kotlinx.coroutines.launch

private fun accentColorFor(key: String): Color = when (key) {
    "coral" -> Color(0xFFFF6B4A)
    "emerald" -> Color(0xFF10B981)
    "gold" -> Color(0xFFE09F24)
    else -> Color(0xFF00A8B5)
}

/**
 * Flagship customizable multi-slide Onboarding Screen.
 * Slides, photos, badges, headlines, descriptions & accent colors sync dynamically from the Admin Dashboard.
 */
@Composable
fun OnboardingScreen(
    slides: List<OnboardingSlideEntity>,
    serverApiBase: String,
    language: String,
    s: AppStrings,
    onLanguageChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val activeSlides = remember(slides) {
        val list = slides.filter { it.isPublished }.sortedBy { it.sortOrder }
        if (list.isNotEmpty()) list else OnboardingSeedData.slides
    }
    val context = LocalContext.current
    LaunchedEffect(activeSlides, serverApiBase) {
        val urls = activeSlides.map { it.imageUrl }.filter { it.isNotBlank() }
        if (urls.isNotEmpty()) {
            preloadPlaceImages(context, serverApiBase, urls)
        }
    }
    val pagerState = rememberPagerState(pageCount = { activeSlides.size })
    val scope = rememberCoroutineScope()
    val currentSlide = activeSlides[pagerState.currentPage.coerceIn(0, activeSlides.lastIndex)]
    val accent by animateColorAsState(
        targetValue = accentColorFor(currentSlide.accentColor),
        animationSpec = spring(),
        label = "onbAccent",
    )
    val isLast = pagerState.currentPage >= activeSlides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF061E29)),
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = (activeSlides.size - 1).coerceIn(1, 3),
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val slide = activeSlides.getOrNull(page) ?: return@HorizontalPager
            Box(modifier = Modifier.fillMaxSize()) {
                PlaceMediaImage(
                    imageUrl = slide.imageUrl,
                    fallbackKey = slide.imageKey.ifBlank { "" },
                    serverApiBase = serverApiBase,
                    contentDescription = if (s.isArabic) slide.titleAr else slide.titleFr,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xFF031721).copy(alpha = 0.42f),
                                0.36f to Color(0xFF031721).copy(alpha = 0.16f),
                                0.64f to Color(0xFF031721).copy(alpha = 0.64f),
                                1.0f to Color(0xFF031721).copy(alpha = 0.94f),
                            )
                        ),
                )
            }
        }

        // Sleek Top Controls: Language Switcher + Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = Color(0xFF041C27).copy(alpha = 0.44f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    listOf("ar" to "العربية", "fr" to "Français").forEach { (code, label) ->
                        val active = language == code
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .springClickable(scaleDown = 0.93f, pressAlpha = 0.88f) { onLanguageChange(code) }
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) Color.White else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color(0xFF062530) else Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            if (!isLast) {
                Surface(
                    color = Color(0xFF041C27).copy(alpha = 0.38f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                    modifier = Modifier.springClickable(scaleDown = 0.92f, pressAlpha = 0.86f, onClick = onDone),
                ) {
                    Text(
                        text = if (s.isArabic) "تخطي" else "Passer",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.94f),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Bottom Storytelling Panel with Animated Dots & Dynamic Accent CTA
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val badgeText = if (s.isArabic) currentSlide.badgeAr else currentSlide.badgeFr.ifBlank { currentSlide.badgeAr }
            if (badgeText.isNotBlank()) {
                Surface(
                    color = accent,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            Text(
                text = if (s.isArabic) currentSlide.titleAr else currentSlide.titleFr.ifBlank { currentSlide.titleAr },
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 30.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Black,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val bodyText = if (s.isArabic) currentSlide.bodyAr else currentSlide.bodyFr.ifBlank { currentSlide.bodyAr }
            if (bodyText.isNotBlank()) {
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(6.dp))

            // Animated expanding page dots
            if (activeSlides.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    activeSlides.forEachIndexed { idx, _ ->
                        val active = idx == pagerState.currentPage
                        val dotW by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = spring(),
                            label = "dotWidth",
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(dotW)
                                .height(8.dp)
                                .springClickable(scaleDown = 0.85f, pressAlpha = 0.85f) {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .clip(CircleShape)
                                .background(if (active) accent else Color.White.copy(alpha = 0.42f)),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Button(
                onClick = {
                    if (isLast) onDone()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = if (isLast) {
                        if (s.isArabic) "ابدأ الاستكشاف" else "Commencer l’exploration"
                    } else {
                        if (s.isArabic) "التالي" else "Suivant"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
