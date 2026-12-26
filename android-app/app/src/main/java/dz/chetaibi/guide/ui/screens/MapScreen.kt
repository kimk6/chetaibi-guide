package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

@Composable
fun MapScreen(
    places: List<PlaceEntity>,
    categories: List<CategoryEntity> = emptyList(),
    serverApiBase: String,
    s: AppStrings,
    onBack: (() -> Unit)? = null,
    onOpenPlace: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalChetaibiPalette.current
    var selectedCatId by remember { mutableStateOf("all") }
    val filteredPlaces = remember(places, selectedCatId) {
        if (selectedCatId == "all") places else places.filter { it.categoryId == selectedCatId }
    }
    var selectedId by remember { mutableStateOf(places.firstOrNull()?.id) }
    var layer by remember { mutableStateOf(MapLayerType.SATELLITE) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    val selected = filteredPlaces.find { it.id == selectedId } ?: filteredPlaces.firstOrNull()

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed real map underneath floating controls
        RealChetaibiMap(
            places = filteredPlaces,
            selectedPlaceId = selected?.id,
            layerType = layer,
            isArabic = s.isArabic,
            onMapRef = { mapViewRef = it },
            onSelectPlace = { selectedId = it.id },
            modifier = Modifier.fillMaxSize(),
        )

        // Floating back button + layer switcher + category filter pills with status bar padding
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onBack != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shape = CircleShape,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(42.dp)
                            .springClickable(scaleDown = 0.88f, pressAlpha = 0.86f, onClick = onBack),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (s.isArabic) "رجوع" else "Retour",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(999.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                    ) {
                        val layers = listOf(
                            MapLayerType.SATELLITE to (if (s.isArabic) "قمر صناعي" else "Satellite"),
                            MapLayerType.STREET to (if (s.isArabic) "خريطة" else "Plan"),
                            MapLayerType.TOPO to (if (s.isArabic) "تضاريس" else "Topo"),
                        )
                        layers.forEach { (type, label) ->
                            val active = layer == type
                            Surface(
                                color = if (active) palette.primaryDark else Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.springClickable(scaleDown = 0.93f, pressAlpha = 0.88f) { layer = type },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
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
                            onClick = {
                                selectedCatId = "all"
                                selectedId = places.firstOrNull()?.id
                            },
                            label = { Text(s.allCategories, maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                selectedContainerColor = palette.primaryContainer,
                                selectedLabelColor = palette.primaryDark,
                            ),
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = {
                                selectedCatId = cat.id
                                selectedId = places.firstOrNull { it.categoryId == cat.id }?.id
                            },
                            label = { Text(if (s.isArabic) cat.nameAr else cat.nameFr, maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                selectedContainerColor = palette.primaryContainer,
                                selectedLabelColor = palette.primaryDark,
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
            ) { Icon(Icons.Default.Add, contentDescription = null, tint = palette.primaryDark) }

            SmallFloatingActionButton(
                onClick = { mapViewRef?.controller?.zoomOut() },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface,
            ) { Icon(Icons.Default.Remove, contentDescription = null, tint = palette.primaryDark) }

            SmallFloatingActionButton(
                onClick = {
                    mapViewRef?.controller?.animateTo(GeoPoint(37.0630, 7.3810))
                    mapViewRef?.controller?.setZoom(13.1)
                },
                shape = CircleShape,
                containerColor = palette.primaryDark,
            ) { Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color.White) }
        }

        // Refined bottom place preview card with full untruncated title & balanced single-line buttons
        if (selected != null) {
            val dist = if (selected.latitude != null && selected.longitude != null) {
                GeoUtils.haversineKm(GeoUtils.CHETAIBI_CENTER_LAT, GeoUtils.CHETAIBI_CENTER_LNG, selected.latitude, selected.longitude)
            } else null
            val catLabel = categories.find { it.id == selected.categoryId }?.let { if (s.isArabic) it.nameAr else it.nameFr }
            val cleanTitle = (if (s.isArabic) selected.nameAr else selected.nameFr)
                .replace("(رحلة مجاورة)", "")
                .replace("(Excursion)", "", ignoreCase = true)
                .trim()

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, bottom = 16.dp)
                    .springClickable(scaleDown = 0.98f, pressAlpha = 0.96f) { onOpenPlace(selected.id) },
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlaceMediaImage(
                            imageUrl = selected.imageUrl,
                            fallbackKey = selected.imageKey,
                            serverApiBase = serverApiBase,
                            contentDescription = cleanTitle,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!catLabel.isNullOrBlank()) {
                                StatusPill(catLabel, palette.primaryContainer, palette.primaryDark)
                            }
                            Text(
                                text = cleanTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (dist != null) {
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f %s ", dist, s.kmUnit) + s.distanceFromCenter,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onOpenPlace(selected.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryDark),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = s.viewDetails,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (selected.latitude != null && selected.longitude != null) {
                            OutlinedButton(
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                onClick = {
                                    dz.chetaibi.guide.ui.util.SafeIntents.openGeo(context, selected.latitude, selected.longitude, cleanTitle, s.isArabic)
                                },
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.primaryDark)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = s.openInMaps,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primaryDark,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
