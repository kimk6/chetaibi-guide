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
 * Always apply BEFORE `.shadow(...)`, `.clip(...)`, `.background(...)`, or `.border(...)`
 * so the entire rounded layer + shadow scales uniformly without corner clipping distortion.
 */
fun Modifier.springClickable(
    enabled: Boolean = true,
    scaleDown: Float = 0.95f,
    pressAlpha: Float = 0.94f,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && pressed
    val scale by animateFloatAsState(
        targetValue = if (active) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "springPress",
    )
    val alpha by animateFloatAsState(
        targetValue = if (active) pressAlpha else 1f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = if (active) 60 else 140),
        label = "springAlpha",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .clickable(
            enabled = enabled,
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
 * Renders standalone cleanly without needing a circle container.
 */
@Composable
fun AnnouncementKindIcon(
    kind: String,
    modifier: Modifier = Modifier,
    onDark: Boolean = true,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (kind) {
            "auction" -> {
                val head = if (onDark) Color(0xFFFDE68A) else Color(0xFFD97706)
                val handle = if (onDark) Color.White else Color(0xFF92400E)
                val base = if (onDark) Color(0xFFFFF3B0) else Color(0xFFF59E0B)
                rotate(-32f, pivot = Offset(w * 0.45f, h * 0.36f)) {
                    drawRoundRect(
                        color = head,
                        topLeft = Offset(w * 0.20f, h * 0.20f),
                        size = Size(w * 0.50f, h * 0.23f),
                        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                    )
                }
                drawLine(
                    color = handle,
                    start = Offset(w * 0.45f, h * 0.43f),
                    end = Offset(w * 0.80f, h * 0.77f),
                    strokeWidth = w * 0.11f,
                    cap = StrokeCap.Round,
                )
                drawRoundRect(
                    color = base,
                    topLeft = Offset(w * 0.14f, h * 0.76f),
                    size = Size(w * 0.49f, h * 0.12f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                )
            }
            "tender" -> {
                val page = if (onDark) Color(0xFFE0E7FF) else Color(0xFF4F46E5)
                val lines = if (onDark) Color(0xFF4338CA) else Color.White
                drawRoundRect(
                    color = page,
                    topLeft = Offset(w * 0.16f, h * 0.10f),
                    size = Size(w * 0.59f, h * 0.76f),
                    cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
                )
                for (ly in listOf(0.31f, 0.47f, 0.63f)) {
                    drawLine(
                        color = lines,
                        start = Offset(w * 0.29f, h * ly),
                        end = Offset(w * (if (ly > 0.6f) 0.50f else 0.62f), h * ly),
                        strokeWidth = w * 0.075f,
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(color = Color(0xFFFBBF24), radius = w * 0.19f, center = Offset(w * 0.73f, h * 0.73f))
                val check = Path().apply {
                    moveTo(w * 0.65f, h * 0.73f)
                    lineTo(w * 0.71f, h * 0.79f)
                    lineTo(w * 0.81f, h * 0.67f)
                }
                drawPath(check, color = Color(0xFF1E1B4B), style = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "invitation" -> {
                val card = if (onDark) Color(0xFFFFE4E6) else Color(0xFFE11D48)
                val flapColor = if (onDark) Color(0xFFBE123C) else Color.White
                drawRoundRect(
                    color = card,
                    topLeft = Offset(w * 0.10f, h * 0.23f),
                    size = Size(w * 0.80f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                )
                val flap = Path().apply {
                    moveTo(w * 0.16f, h * 0.30f)
                    lineTo(w * 0.50f, h * 0.56f)
                    lineTo(w * 0.84f, h * 0.30f)
                }
                drawPath(flap, color = flapColor, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(color = Color(0xFFFBBF24), radius = w * 0.135f, center = Offset(w * 0.80f, h * 0.24f))
            }
            else -> {
                val hornColor = if (onDark) Color(0xFFFEF08A) else Color(0xFF008A9B)
                val accentColor = if (onDark) Color.White else Color(0xFFFF6B4A)
                val horn = Path().apply {
                    moveTo(w * 0.12f, h * 0.40f)
                    lineTo(w * 0.31f, h * 0.40f)
                    lineTo(w * 0.65f, h * 0.18f)
                    lineTo(w * 0.65f, h * 0.78f)
                    lineTo(w * 0.31f, h * 0.58f)
                    lineTo(w * 0.12f, h * 0.58f)
                    close()
                }
                drawPath(horn, color = hornColor)
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(w * 0.23f, h * 0.56f),
                    size = Size(w * 0.12f, h * 0.23f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                )
                val arc1 = Path().apply {
                    moveTo(w * 0.75f, h * 0.33f)
                    quadraticTo(w * 0.89f, h * 0.48f, w * 0.75f, h * 0.63f)
                }
                val arc2 = Path().apply {
                    moveTo(w * 0.86f, h * 0.23f)
                    quadraticTo(w * 1.01f, h * 0.48f, w * 0.86f, h * 0.73f)
                }
                drawPath(arc1, color = accentColor, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))
                drawPath(arc2, color = accentColor.copy(alpha = 0.65f), style = Stroke(width = w * 0.065f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun DuotoneAnnouncementsIcon(primary: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val horn = Path().apply {
            moveTo(w * 0.10f, h * 0.41f)
            lineTo(w * 0.31f, h * 0.41f)
            lineTo(w * 0.65f, h * 0.18f)
            lineTo(w * 0.65f, h * 0.76f)
            lineTo(w * 0.31f, h * 0.57f)
            lineTo(w * 0.10f, h * 0.57f)
            close()
        }
        drawPath(horn, color = primary)
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.22f, h * 0.55f),
            size = Size(w * 0.12f, h * 0.25f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        )
        val w1 = Path().apply {
            moveTo(w * 0.74f, h * 0.32f)
            quadraticTo(w * 0.88f, h * 0.47f, w * 0.74f, h * 0.62f)
        }
        val w2 = Path().apply {
            moveTo(w * 0.84f, h * 0.22f)
            quadraticTo(w * 0.99f, h * 0.47f, w * 0.84f, h * 0.72f)
        }
        drawPath(w1, color = accent, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round))
        drawPath(w2, color = accent.copy(alpha = 0.55f), style = Stroke(width = w * 0.065f, cap = StrokeCap.Round))
    }
}

@Composable
fun DuotoneDirectoryIcon(primary: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Sleek open guide/directory folio with bookmark ribbon
        drawRoundRect(
            color = primary.copy(alpha = 0.20f),
            topLeft = Offset(w * 0.12f, h * 0.14f),
            size = Size(w * 0.76f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
        )
        drawRoundRect(
            color = primary,
            topLeft = Offset(w * 0.12f, h * 0.14f),
            size = Size(w * 0.22f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
        )
        for (ly in listOf(0.35f, 0.52f, 0.69f)) {
            drawLine(
                color = primary,
                start = Offset(w * 0.45f, h * ly),
                end = Offset(w * (if (ly > 0.6f) 0.68f else 0.77f), h * ly),
                strokeWidth = w * 0.08f,
                cap = StrokeCap.Round,
            )
        }
        // Bright accent bookmark tab
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.64f, h * 0.08f),
            size = Size(w * 0.16f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        )
    }
}

@Composable
fun DuotoneMapIcon(primary: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Sleek 3-panel folded coastal map
        val leftPanel = Path().apply {
            moveTo(w * 0.10f, h * 0.26f)
            lineTo(w * 0.37f, h * 0.16f)
            lineTo(w * 0.37f, h * 0.78f)
            lineTo(w * 0.10f, h * 0.88f)
            close()
        }
        val midPanel = Path().apply {
            moveTo(w * 0.37f, h * 0.16f)
            lineTo(w * 0.63f, h * 0.26f)
            lineTo(w * 0.63f, h * 0.88f)
            lineTo(w * 0.37f, h * 0.78f)
            close()
        }
        val rightPanel = Path().apply {
            moveTo(w * 0.63f, h * 0.26f)
            lineTo(w * 0.90f, h * 0.16f)
            lineTo(w * 0.90f, h * 0.78f)
            lineTo(w * 0.63f, h * 0.88f)
            close()
        }
        drawPath(leftPanel, color = primary.copy(alpha = 0.28f))
        drawPath(midPanel, color = primary.copy(alpha = 0.14f))
        drawPath(rightPanel, color = primary.copy(alpha = 0.32f))
        // Subtle fold seams
        drawLine(primary.copy(alpha = 0.65f), Offset(w * 0.37f, h * 0.18f), Offset(w * 0.37f, h * 0.76f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        drawLine(primary.copy(alpha = 0.65f), Offset(w * 0.63f, h * 0.28f), Offset(w * 0.63f, h * 0.86f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        // Outer soft contour
        drawPath(leftPanel, color = primary, style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
        drawPath(midPanel, color = primary, style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
        drawPath(rightPanel, color = primary, style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
        // Accent location pin hovering cleanly on top center-end
        val px = w * 0.64f
        val py = h * 0.36f
        val pin = Path().apply {
            moveTo(px, py + h * 0.24f)
            quadraticTo(px - w * 0.17f, py + h * 0.04f, px - w * 0.14f, py - h * 0.06f)
            quadraticTo(px - w * 0.12f, py - h * 0.24f, px, py - h * 0.24f)
            quadraticTo(px + w * 0.12f, py - h * 0.24f, px + w * 0.14f, py - h * 0.06f)
            quadraticTo(px + w * 0.17f, py + h * 0.04f, px, py + h * 0.24f)
            close()
        }
        drawPath(pin, color = accent)
        drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(px, py - h * 0.07f))
    }
}

@Composable
fun DuotoneCitizenVoiceIcon(primary: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bubble = Path().apply {
            moveTo(w * 0.24f, h * 0.16f)
            lineTo(w * 0.76f, h * 0.16f)
            quadraticTo(w * 0.89f, h * 0.16f, w * 0.89f, h * 0.30f)
            lineTo(w * 0.89f, h * 0.60f)
            quadraticTo(w * 0.89f, h * 0.74f, w * 0.76f, h * 0.74f)
            lineTo(w * 0.44f, h * 0.74f)
            lineTo(w * 0.24f, h * 0.88f)
            lineTo(w * 0.27f, h * 0.74f)
            lineTo(w * 0.24f, h * 0.74f)
            quadraticTo(w * 0.11f, h * 0.74f, w * 0.11f, h * 0.60f)
            lineTo(w * 0.11f, h * 0.30f)
            quadraticTo(w * 0.11f, h * 0.16f, w * 0.24f, h * 0.16f)
            close()
        }
        drawPath(bubble, color = primary)
        drawLine(
            color = Color.White,
            start = Offset(w * 0.29f, h * 0.38f),
            end = Offset(w * 0.71f, h * 0.38f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(w * 0.29f, h * 0.54f),
            end = Offset(w * 0.56f, h * 0.54f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = accent,
            radius = w * 0.135f,
            center = Offset(w * 0.82f, h * 0.20f),
        )
    }
}

@Composable
fun DuotoneNotesAlertIcon(primary: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Sleek rounded memo note with subtle folded corner and alert dot
        drawRoundRect(
            color = primary.copy(alpha = 0.20f),
            topLeft = Offset(w * 0.14f, h * 0.12f),
            size = Size(w * 0.72f, h * 0.76f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
        )
        for (ly in listOf(0.36f, 0.54f, 0.72f)) {
            drawLine(
                color = primary,
                start = Offset(w * 0.30f, h * ly),
                end = Offset(w * (if (ly > 0.6f) 0.56f else 0.70f), h * ly),
                strokeWidth = w * 0.085f,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(
            color = accent,
            radius = w * 0.14f,
            center = Offset(w * 0.80f, h * 0.20f),
        )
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

data class EventCardStyle(
    val labelAr: String,
    val labelFr: String,
    val bgLight: Color,
    val bgDark: Color,
    val borderLight: Color,
    val borderDark: Color,
    val accent: Color,
    val badgeBgLight: Color,
    val badgeBgDark: Color,
)

fun styleForEventType(type: String): EventCardStyle = when (type) {
    "heritage" -> EventCardStyle(
        labelAr = "تراث وتاريخ",
        labelFr = "Patrimoine",
        bgLight = Color(0xFFFBF5E8),
        bgDark = Color(0xFF2B2316),
        borderLight = Color(0xFFE7D3AD),
        borderDark = Color(0xFF5A4624),
        accent = Color(0xFFA86F1A),
        badgeBgLight = Color(0xFFF3E4C6),
        badgeBgDark = Color(0xFF3E311B),
    )
    "season" -> EventCardStyle(
        labelAr = "موسم",
        labelFr = "Saison",
        bgLight = Color(0xFFE8F7F9),
        bgDark = Color(0xFF102A30),
        borderLight = Color(0xFFB5E1E7),
        borderDark = Color(0xFF1F535E),
        accent = Color(0xFF008090),
        badgeBgLight = Color(0xFFCEEBF0),
        badgeBgDark = Color(0xFF163D46),
    )
    "festival" -> EventCardStyle(
        labelAr = "فعالية",
        labelFr = "Événement",
        bgLight = Color(0xFFEFEDFE),
        bgDark = Color(0xFF1E1B36),
        borderLight = Color(0xFFCECAF8),
        borderDark = Color(0xFF3E3874),
        accent = Color(0xFF5046C8),
        badgeBgLight = Color(0xFFDFDCFC),
        badgeBgDark = Color(0xFF2D2854),
    )
    "alert" -> EventCardStyle(
        labelAr = "تنبيه مهم",
        labelFr = "Alerte",
        bgLight = Color(0xFFFEF2F2),
        bgDark = Color(0xFF32171A),
        borderLight = Color(0xFFF8C7C7),
        borderDark = Color(0xFF6B282E),
        accent = Color(0xFFDC2626),
        badgeBgLight = Color(0xFFFEE2E2),
        badgeBgDark = Color(0xFF4B2024),
    )
    else -> EventCardStyle(
        labelAr = "معلومة",
        labelFr = "Information",
        bgLight = Color(0xFFEDF5FE),
        bgDark = Color(0xFF132438),
        borderLight = Color(0xFFC2DCFB),
        borderDark = Color(0xFF23476D),
        accent = Color(0xFF2563EB),
        badgeBgLight = Color(0xFFD9EAFC),
        badgeBgDark = Color(0xFF1B3452),
    )
}

/**
 * Calm custom icon for the 5 municipal/tourism event card styles.
 */
@Composable
fun EventCustomIcon(type: String, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.08f
        when (type) {
            "heritage" -> {
                // Classic Roman arch & twin columns (Tacatua heritage feel)
                val pediment = Path().apply {
                    moveTo(w * 0.14f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.34f)
                    close()
                }
                drawPath(pediment, color = tint.copy(alpha = 0.25f))
                drawPath(pediment, color = tint, style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round))
                val arch = Path().apply {
                    moveTo(w * 0.34f, h * 0.78f)
                    lineTo(w * 0.34f, h * 0.52f)
                    quadraticTo(w * 0.50f, h * 0.34f, w * 0.66f, h * 0.52f)
                    lineTo(w * 0.66f, h * 0.78f)
                }
                drawPath(arch, color = tint, style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round))
                drawLine(tint, Offset(w * 0.21f, h * 0.36f), Offset(w * 0.21f, h * 0.78f), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.79f, h * 0.36f), Offset(w * 0.79f, h * 0.78f), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.12f, h * 0.82f), Offset(w * 0.88f, h * 0.82f), strokeWidth = strokeW * 1.1f, cap = StrokeCap.Round)
            }
            "season" -> {
                // Warm sun over gentle sea wave
                drawCircle(tint.copy(alpha = 0.22f), radius = w * 0.25f, center = Offset(w * 0.50f, h * 0.38f))
                drawCircle(tint, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.38f))
                for (i in listOf(-60f, -25f, 10f, 45f)) {
                    val rad = Math.toRadians(i.toDouble() - 90.0)
                    val sx = w * 0.50f + kotlin.math.cos(rad).toFloat() * w * 0.22f
                    val sy = h * 0.38f + kotlin.math.sin(rad).toFloat() * h * 0.22f
                    val ex = w * 0.50f + kotlin.math.cos(rad).toFloat() * w * 0.31f
                    val ey = h * 0.38f + kotlin.math.sin(rad).toFloat() * h * 0.31f
                    drawLine(tint, Offset(sx, sy), Offset(ex, ey), strokeWidth = strokeW * 0.75f, cap = StrokeCap.Round)
                }
                val wave1 = Path().apply {
                    moveTo(w * 0.12f, h * 0.66f)
                    quadraticTo(w * 0.31f, h * 0.54f, w * 0.50f, h * 0.66f)
                    quadraticTo(w * 0.69f, h * 0.78f, w * 0.88f, h * 0.66f)
                }
                val wave2 = Path().apply {
                    moveTo(w * 0.18f, h * 0.82f)
                    quadraticTo(w * 0.34f, h * 0.72f, w * 0.50f, h * 0.82f)
                    quadraticTo(w * 0.66f, h * 0.92f, w * 0.82f, h * 0.82f)
                }
                drawPath(wave1, color = tint, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))
                drawPath(wave2, color = tint.copy(alpha = 0.55f), style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round))
            }
            "festival" -> {
                // Four-point festive sparkle star + secondary dot star
                val star = Path().apply {
                    moveTo(w * 0.46f, h * 0.14f)
                    quadraticTo(w * 0.52f, h * 0.46f, w * 0.82f, h * 0.52f)
                    quadraticTo(w * 0.52f, h * 0.58f, w * 0.46f, h * 0.88f)
                    quadraticTo(w * 0.40f, h * 0.58f, w * 0.12f, h * 0.52f)
                    quadraticTo(w * 0.40f, h * 0.46f, w * 0.46f, h * 0.14f)
                    close()
                }
                drawPath(star, color = tint.copy(alpha = 0.24f))
                drawPath(star, color = tint, style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round))
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.78f, h * 0.22f))
                drawCircle(tint.copy(alpha = 0.55f), radius = w * 0.05f, center = Offset(w * 0.20f, h * 0.24f))
            }
            "alert" -> {
                // Refined shield with exclamation mark
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.82f, h * 0.25f)
                    lineTo(w * 0.80f, h * 0.56f)
                    quadraticTo(w * 0.74f, h * 0.78f, w * 0.50f, h * 0.88f)
                    quadraticTo(w * 0.26f, h * 0.78f, w * 0.20f, h * 0.56f)
                    lineTo(w * 0.18f, h * 0.25f)
                    close()
                }
                drawPath(shield, color = tint.copy(alpha = 0.16f))
                drawPath(shield, color = tint, style = Stroke(width = strokeW * 0.9f, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.58f), strokeWidth = strokeW * 1.1f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.71f))
            }
            else -> {
                // Calm info ring
                drawCircle(tint.copy(alpha = 0.16f), radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(width = strokeW * 0.9f))
                drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.31f))
                drawLine(tint, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.50f, h * 0.69f), strokeWidth = strokeW * 1.1f, cap = StrokeCap.Round)
            }
        }
    }
}

data class DirectoryCategoryMeta(
    val id: String,
    val labelAr: String,
    val labelFr: String,
    val tint: Color,
)

val DIRECTORY_CATEGORIES = listOf(
    DirectoryCategoryMeta("all", "الكل", "Tout", Color(0xFF008090)),
    DirectoryCategoryMeta("admin", "الإدارة والأمن", "Admin & Sécurité", Color(0xFF1D4ED8)),
    DirectoryCategoryMeta("health", "الصحة والإسعاف", "Santé & Secours", Color(0xFFDC2626)),
    DirectoryCategoryMeta("transport", "النقل", "Transport", Color(0xFF0891B2)),
    DirectoryCategoryMeta("tourism", "الميناء والسياحة", "Port & Tourisme", Color(0xFF059669)),
    DirectoryCategoryMeta("education", "التعليم", "Éducation", Color(0xFF7C3AED)),
    DirectoryCategoryMeta("religion", "المساجد", "Mosquées", Color(0xFF0F766E)),
    DirectoryCategoryMeta("commerce", "التجارة", "Commerce", Color(0xFFD97706)),
    DirectoryCategoryMeta("other", "أخرى", "Autres", Color(0xFF475569)),
)

fun directoryCategoryMeta(cat: String): DirectoryCategoryMeta =
    DIRECTORY_CATEGORIES.firstOrNull { it.id == cat } ?: DIRECTORY_CATEGORIES.last()

