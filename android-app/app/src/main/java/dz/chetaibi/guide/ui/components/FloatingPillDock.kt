package dz.chetaibi.guide.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette

data class DockNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Modern Flagship Anchored Bottom Navigation Bar (Airbnb / Google Maps / Material 3 Expressive style).
 * Full-width 100% opaque surface with crisp top divider, clear labels under all 5 icons,
 * and a smoothly animated tinted indicator capsule for the active tab — zero white-on-white washout
 * and zero text bleed-through.
 */
@Composable
fun FloatingPillDock(
    items: List<DockNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalChetaibiPalette.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barBg = if (isDark) Color(0xFF0D222D) else Color.White
    val dividerColor = if (isDark) Color(0xFF1E3A48) else Color(0xFFDCE7EE)
    val inactiveTint = if (isDark) Color(0xFF93AEBC) else Color(0xFF647B8A)
    val activeBg = palette.primary.copy(alpha = if (isDark) 0.22f else 0.14f)
    val activeFg = palette.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barBg),
    ) {
        HorizontalDivider(thickness = 1.dp, color = dividerColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(66.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val capsuleBg by animateColorAsState(
                    targetValue = if (selected) activeBg else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navCapsuleBg",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) activeFg else inactiveTint,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navFg",
                )
                val capsuleWidth by animateDpAsState(
                    targetValue = if (selected) 56.dp else 40.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navCapsuleW",
                )
                val interaction = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelect(item.route) },
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(capsuleWidth)
                            .height(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(capsuleBg),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fgColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                        ),
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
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
