package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.repository.GeoUtils
import dz.chetaibi.guide.ui.components.MapLayerType
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.RealChetaibiMap
import dz.chetaibi.guide.ui.components.StatusPill
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.TealContainer
import dz.chetaibi.guide.ui.theme.TealDeep
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

@Composable
fun MapScreen(
    places: List<PlaceEntity>,
    categories: List<CategoryEntity> = emptyList(),
    serverApiBase: String,
    s: AppStrings,
    onOpenPlace: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedCatId by remember { mutableStateOf("all") }
    val filteredPlaces = remember(places, selectedCatId) {
        if (selectedCatId == "all") places else places.filter { it.categoryId == selectedCatId }
    }
    var selectedId by remember { mutableStateOf(places.firstOrNull()?.id) }
    var layer by remember { mutableStateOf(MapLayerType.SATELLITE) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    val selected = filteredPlaces.find { it.id == selectedId } ?: filteredPlaces.firstOrNull()

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed real map underneath floating controls (zero top black band!)
        RealChetaibiMap(
            places = filteredPlaces,
            selectedPlaceId = selected?.id,
            layerType = layer,
            isArabic = s.isArabic,
            onMapRef = { mapViewRef = it },
            onSelectPlace = { selectedId = it.id },
            modifier = Modifier.fillMaxSize(),
        )

        // Floating layer switcher + category filter pills with proper status bar padding
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 6.dp,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    val layers = listOf(
                        MapLayerType.SATELLITE to (if (s.isArabic) "قمر صناعي" else "Satellite"),
                        MapLayerType.STREET to (if (s.isArabic) "خريطة" else "Plan"),
                        MapLayerType.TOPO to (if (s.isArabic) "تضاريس" else "Topo"),
                    )
                    layers.forEach { (type, label) ->
                        val active = layer == type
                        Surface(
                            color = if (active) TealDeep else Color.Transparent,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { layer = type },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            if (categories.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedCatId == "all",
                            onClick = { selectedCatId = "all" },
                            label = { Text(s.allCategories) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                selectedContainerColor = TealContainer,
                                selectedLabelColor = TealDeep,
                            ),
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(if (s.isArabic) cat.nameAr else cat.nameFr) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                selectedContainerColor = TealContainer,
                                selectedLabelColor = TealDeep,
                            ),
                        )
                    }
                }
            }
        }

        // Zoom + recenter controls
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
        ) {
            SmallFloatingActionButton(
                onClick = { mapViewRef?.controller?.zoomIn() },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface,
            ) { Icon(Icons.Default.Add, contentDescription = null, tint = TealDeep) }

            SmallFloatingActionButton(
                onClick = { mapViewRef?.controller?.zoomOut() },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface,
            ) { Icon(Icons.Default.Remove, contentDescription = null, tint = TealDeep) }

            SmallFloatingActionButton(
                onClick = {
                    mapViewRef?.controller?.animateTo(GeoPoint(37.0630, 7.3810))
                    mapViewRef?.controller?.setZoom(13.1)
                },
                shape = CircleShape,
                containerColor = TealDeep,
            ) { Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color.White) }
        }

        // Refined bottom place preview card
        if (selected != null) {
            val dist = if (selected.latitude != null && selected.longitude != null) {
                GeoUtils.haversineKm(GeoUtils.CHETAIBI_CENTER_LAT, GeoUtils.CHETAIBI_CENTER_LNG, selected.latitude, selected.longitude)
            } else null
            val catLabel = categories.find { it.id == selected.categoryId }?.let { if (s.isArabic) it.nameAr else it.nameFr }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 104.dp)
                    .clickable { onOpenPlace(selected.id) },
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlaceMediaImage(
                            imageUrl = selected.imageUrl,
                            fallbackKey = selected.imageKey,
                            serverApiBase = serverApiBase,
                            contentDescription = null,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!catLabel.isNullOrBlank()) {
                                StatusPill(catLabel, TealContainer, TealDeep)
                            }
                            Text(
                                text = (if (s.isArabic) selected.nameAr else selected.nameFr).replace("(رحلة مجاورة)", "").trim(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (dist != null) {
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f %s ", dist, s.kmUnit) + s.distanceFromCenter,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onOpenPlace(selected.id) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text(s.viewDetails) }
                        if (selected.latitude != null && selected.longitude != null) {
                            OutlinedButton(
                                shape = RoundedCornerShape(12.dp),
                                onClick = {
                                    val label = Uri.encode(if (s.isArabic) selected.nameAr else selected.nameFr)
                                    val uri = Uri.parse("geo:${selected.latitude},${selected.longitude}?q=${selected.latitude},${selected.longitude}($label)")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                },
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.openInMaps)
                            }
                        }
                    }
                }
            }
        }
    }
}
