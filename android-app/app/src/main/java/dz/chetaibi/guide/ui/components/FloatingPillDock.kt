package dz.chetaibi.guide.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette

data class DockNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Modern 100% opaque Floating Pill Bottom Dock with smooth bottom fade scrim.
 * Adapts cleanly to light mode (pure white) and dark mode (deep coastal surface) with zero bleed-through.
 */
@Composable
fun FloatingPillDock(
    items: List<DockNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalChetaibiPalette.current
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    val dockSurface = if (isDark) MaterialTheme.colorScheme.surface.copy(alpha = 1f) else Color.White
    val dockBorder = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val inactiveTint = if (isDark) Color.White.copy(alpha = 0.72f) else palette.lightInk.copy(alpha = 0.60f)
    val activeBg = palette.primary
    val activeFg = Color.White

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to bg.copy(alpha = 0f),
                    0.42f to bg.copy(alpha = 0.80f),
                    1.0f to bg.copy(alpha = 0.99f),
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .shadow(
                    elevation = if (isDark) 14.dp else 10.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = Color(0xFF0A2A38).copy(alpha = if (isDark) 0.35f else 0.10f),
                    spotColor = Color(0xFF0A2A38).copy(alpha = if (isDark) 0.35f else 0.12f),
                )
                .clip(RoundedCornerShape(999.dp))
                .background(dockSurface)
                .border(1.dp, dockBorder, RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val bgColor by animateColorAsState(
                    targetValue = if (selected) activeBg else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockBg",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) activeFg else inactiveTint,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockFg",
                )
                val interaction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(bgColor)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelect(item.route) },
                        )
                        .padding(horizontal = if (selected) 15.dp else 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = fgColor,
                        modifier = Modifier.size(22.dp),
                    )
                    AnimatedVisibility(
                        visible = selected,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally(),
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = fgColor,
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
