package dz.chetaibi.guide.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
 * Iconic Floating Dark Pill Dock (4 items):
 * - Active tab keeps its glowing rounded capsule (icon + bold label side-by-side).
 * - Inactive tabs show a crisp small label directly underneath the icon for instant clarity.
 */
@Composable
fun FloatingPillDock(
    items: List<DockNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalChetaibiPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.30f),
                )
                .clip(RoundedCornerShape(999.dp))
                .background(palette.dockBg.copy(alpha = 1f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val bgColor by animateColorAsState(
                    targetValue = if (selected) palette.dockActiveBg else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockBg",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) palette.dockActiveInk else Color.White.copy(alpha = 0.84f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockFg",
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) palette.dockActiveInk else Color.White.copy(alpha = 0.70f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockLabel",
                )

                if (selected) {
                    Row(
                        modifier = Modifier
                            .height(50.dp)
                            .springClickable(scaleDown = 0.92f, pressAlpha = 0.90f) { onSelect(item.route) }
                            .clip(RoundedCornerShape(999.dp))
                            .background(bgColor)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fgColor,
                            modifier = Modifier.size(21.dp),
                        )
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
                } else {
                    Column(
                        modifier = Modifier
                            .height(52.dp)
                            .springClickable(scaleDown = 0.90f, pressAlpha = 0.78f) { onSelect(item.route) }
                            .clip(RoundedCornerShape(18.dp))
                            .padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fgColor,
                            modifier = Modifier.size(21.dp),
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = labelColor,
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
