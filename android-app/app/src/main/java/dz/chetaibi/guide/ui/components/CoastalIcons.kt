package dz.chetaibi.guide.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Tactile spring bounce feedback for modern cards, shortcuts, and buttons.
 */
fun Modifier.springClickable(
    scaleDown: Float = 0.95f,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "springPress",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        )
}

data class AnnouncementKindStyle(
    val labelAr: String,
    val labelFr: String,
    val gradient: List<Color>,
    val ringGradient: List<Color>,
    val badgeColor: Color,
)

fun styleForAnnouncementKind(kind: String): AnnouncementKindStyle = when (kind) {
    "auction" -> AnnouncementKindStyle(
        labelAr = "مزايدة",
        labelFr = "Enchère",
        gradient = listOf(Color(0xFFF59E0B), Color(0xFFD97706)),
        ringGradient = listOf(Color(0xFFFFD166), Color(0xFFF59E0B), Color(0xFFEF4444)),
        badgeColor = Color(0xFFD97706),
    )
    "tender" -> AnnouncementKindStyle(
        labelAr = "استشارة",
        labelFr = "Consultation",
        gradient = listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
        ringGradient = listOf(Color(0xFF818CF8), Color(0xFF4F46E5), Color(0xFF00D2D3)),
        badgeColor = Color(0xFF4F46E5),
    )
    "invitation" -> AnnouncementKindStyle(
        labelAr = "دعوة",
        labelFr = "Invitation",
        gradient = listOf(Color(0xFFFF6B4A), Color(0xFFE11D48)),
        ringGradient = listOf(Color(0xFFFF8A5B), Color(0xFFE11D48), Color(0xFFFFD166)),
        badgeColor = Color(0xFFE11D48),
    )
    else -> AnnouncementKindStyle(
        labelAr = "إعلان",
        labelFr = "Avis",
        gradient = listOf(Color(0xFF00A8B5), Color(0xFF006D77)),
        ringGradient = listOf(Color(0xFF00D2D3), Color(0xFF0096C7), Color(0xFFFFB703)),
        badgeColor = Color(0xFF00A8B5),
    )
}

/**
 * Smart custom duotone icon drawn per municipal announcement kind.
 */
@Composable
fun AnnouncementKindIcon(kind: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (kind) {
            "auction" -> {
                rotate(-32f, pivot = Offset(w * 0.45f, h * 0.36f)) {
                    drawRoundRect(
                        color = Color(0xFFFFF8DC),
                        topLeft = Offset(w * 0.22f, h * 0.22f),
                        size = Size(w * 0.48f, h * 0.22f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    )
                }
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.46f, h * 0.44f),
                    end = Offset(w * 0.78f, h * 0.76f),
                    strokeWidth = w * 0.11f,
                    cap = StrokeCap.Round,
                )
                drawRoundRect(
                    color = Color(0xFFFFF3B0),
                    topLeft = Offset(w * 0.16f, h * 0.75f),
                    size = Size(w * 0.46f, h * 0.12f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                )
            }
            "tender" -> {
                drawRoundRect(
                    color = Color(0xFFE0E7FF),
                    topLeft = Offset(w * 0.18f, h * 0.12f),
                    size = Size(w * 0.58f, h * 0.74f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                )
                for (ly in listOf(0.32f, 0.48f, 0.64f)) {
                    drawLine(
                        color = Color(0xFF4338CA),
                        start = Offset(w * 0.31f, h * ly),
                        end = Offset(w * (if (ly > 0.6f) 0.52f else 0.64f), h * ly),
                        strokeWidth = w * 0.07f,
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(color = Color(0xFFFFD166), radius = w * 0.18f, center = Offset(w * 0.72f, h * 0.73f))
                val check = Path().apply {
                    moveTo(w * 0.64f, h * 0.73f)
                    lineTo(w * 0.70f, h * 0.79f)
                    lineTo(w * 0.80f, h * 0.67f)
                }
                drawPath(check, color = Color(0xFF1E1B4B), style = Stroke(width = w * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "invitation" -> {
                drawRoundRect(
                    color = Color(0xFFFFE4E6),
                    topLeft = Offset(w * 0.12f, h * 0.25f),
                    size = Size(w * 0.76f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                )
                val flap = Path().apply {
                    moveTo(w * 0.17f, h * 0.31f)
                    lineTo(w * 0.50f, h * 0.56f)
                    lineTo(w * 0.83f, h * 0.31f)
                }
                drawPath(flap, color = Color(0xFFBE123C), style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(color = Color(0xFFFFD166), radius = w * 0.13f, center = Offset(w * 0.78f, h * 0.26f))
            }
            else -> {
                val horn = Path().apply {
                    moveTo(w * 0.16f, h * 0.42f)
                    lineTo(w * 0.34f, h * 0.42f)
                    lineTo(w * 0.64f, h * 0.22f)
                    lineTo(w * 0.64f, h * 0.76f)
                    lineTo(w * 0.34f, h * 0.58f)
                    lineTo(w * 0.16f, h * 0.58f)
                    close()
                }
                drawPath(horn, color = Color(0xFFFFF3B0))
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.26f, h * 0.56f),
                    size = Size(w * 0.11f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                )
                val arcPath = Path().apply {
                    moveTo(w * 0.75f, h * 0.34f)
                    quadraticTo(w * 0.90f, h * 0.50f, w * 0.75f, h * 0.66f)
                }
                drawPath(arcPath, color = Color.White, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun DuotoneBeachIcon(primary: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val umbrella = Path().apply {
            moveTo(w * 0.16f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.08f, w * 0.84f, h * 0.50f)
            close()
        }
        drawPath(umbrella, color = accent)
        drawLine(
            color = primary,
            start = Offset(w * 0.50f, h * 0.50f),
            end = Offset(w * 0.44f, h * 0.78f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round,
        )
        val wave = Path().apply {
            moveTo(w * 0.14f, h * 0.80f)
            quadraticTo(w * 0.32f, h * 0.68f, w * 0.50f, h * 0.80f)
            quadraticTo(w * 0.68f, h * 0.92f, w * 0.86f, h * 0.80f)
        }
        drawPath(wave, color = primary, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
    }
}

@Composable
fun DuotoneEmergencyIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = Color(0xFFFCA5A5).copy(alpha = 0.55f), radius = w * 0.24f, center = Offset(w * 0.70f, h * 0.28f))
        drawCircle(color = Color(0xFFEF4444), radius = w * 0.12f, center = Offset(w * 0.70f, h * 0.28f))
        val phone = Path().apply {
            moveTo(w * 0.24f, h * 0.24f)
            lineTo(w * 0.40f, h * 0.28f)
            lineTo(w * 0.42f, h * 0.44f)
            lineTo(w * 0.32f, h * 0.50f)
            quadraticTo(w * 0.42f, h * 0.66f, w * 0.56f, h * 0.70f)
            lineTo(w * 0.64f, h * 0.60f)
            lineTo(w * 0.78f, h * 0.66f)
            lineTo(w * 0.76f, h * 0.82f)
            quadraticTo(w * 0.50f, h * 0.86f, w * 0.30f, h * 0.68f)
            quadraticTo(w * 0.14f, h * 0.48f, w * 0.24f, h * 0.24f)
            close()
        }
        drawPath(phone, color = Color(0xFFDC2626))
    }
}

@Composable
fun DuotoneCompareIcon(primary: Color, secondary: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = secondary,
            topLeft = Offset(w * 0.12f, h * 0.20f),
            size = Size(w * 0.33f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )
        drawRoundRect(
            color = primary,
            topLeft = Offset(w * 0.55f, h * 0.20f),
            size = Size(w * 0.33f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )
        drawLine(
            color = Color(0xFF0B1F2A),
            start = Offset(w * 0.50f, h * 0.10f),
            end = Offset(w * 0.50f, h * 0.90f),
            strokeWidth = w * 0.075f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun DuotoneRouteIcon(emerald: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.76f)
            cubicTo(w * 0.55f, h * 0.76f, w * 0.38f, h * 0.26f, w * 0.74f, h * 0.26f)
        }
        drawPath(path, color = Color(0xFF0B1F2A), style = Stroke(width = w * 0.085f, cap = StrokeCap.Round))
        drawCircle(color = emerald, radius = w * 0.14f, center = Offset(w * 0.24f, h * 0.76f))
        drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(w * 0.24f, h * 0.76f))
        drawCircle(color = accent, radius = w * 0.14f, center = Offset(w * 0.74f, h * 0.26f))
        drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(w * 0.74f, h * 0.26f))
    }
}

@Composable
fun DuotoneMunicipalityIcon(primary: Color, primaryDark: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val roof = Path().apply {
            moveTo(w * 0.10f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.90f, h * 0.38f)
            close()
        }
        drawPath(roof, Brush.horizontalGradient(listOf(primary, primaryDark)))
        for (px in listOf(0.22f, 0.44f, 0.66f)) {
            drawRoundRect(
                color = primaryDark,
                topLeft = Offset(w * px, h * 0.44f),
                size = Size(w * 0.12f, h * 0.30f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
            )
        }
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.10f, h * 0.78f),
            size = Size(w * 0.80f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        )
    }
}
