package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.repository.GeoUtils
import dz.chetaibi.guide.ui.components.MapLayerType
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.RealChetaibiMap
import dz.chetaibi.guide.ui.components.VerificationBadge
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.TealDeep
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

@Composable
fun MapScreen(
    places: List<PlaceEntity>,
    serverApiBase: String,
    s: AppStrings,
    onOpenPlace: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedId by remember { mutableStateOf(places.firstOrNull()?.id) }
    var layer by remember { mutableStateOf(MapLayerType.SATELLITE) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    val selected = places.find { it.id == selectedId } ?: places.firstOrNull()

    Box(modifier = Modifier.fillMaxSize()) {
        RealChetaibiMap(
            places = places,
            selectedPlaceId = selected?.id,
            layerType = layer,
            isArabic = s.isArabic,
            onMapRef = { mapViewRef = it },
            onSelectPlace = { selectedId = it.id },
            modifier = Modifier.fillMaxSize(),
        )

        // Layer switcher pills on top
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 12.dp, end = 12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                FilterChip(
                    selected = layer == MapLayerType.SATELLITE,
                    onClick = { layer = MapLayerType.SATELLITE },
                    label = { Text(if (s.isArabic) "قمر صناعي" else "Satellite") },
                )
                FilterChip(
                    selected = layer == MapLayerType.STREET,
                    onClick = { layer = MapLayerType.STREET },
                    label = { Text(if (s.isArabic) "خريطة" else "Plan") },
                )
                FilterChip(
                    selected = layer == MapLayerType.TOPO,
                    onClick = { layer = MapLayerType.TOPO },
                    label = { Text(if (s.isArabic) "تضاريس" else "Topo") },
                )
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
            ) { Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = TealDeep) }

            SmallFloatingActionButton(
                onClick = { mapViewRef?.controller?.zoomOut() },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface,
            ) { Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = TealDeep) }

            SmallFloatingActionButton(
                onClick = {
                    mapViewRef?.controller?.animateTo(GeoPoint(GeoUtils.CHETAIBI_CENTER_LAT, GeoUtils.CHETAIBI_CENTER_LNG))
                    mapViewRef?.controller?.setZoom(12.8)
                },
                shape = CircleShape,
                containerColor = TealDeep,
            ) { Icon(Icons.Default.MyLocation, contentDescription = "Center Chétaïbi", tint = androidx.compose.ui.graphics.Color.White) }
        }

        // Bottom place preview card with real thumbnail & external navigation
        if (selected != null) {
            val dist = if (selected.latitude != null && selected.longitude != null) {
                GeoUtils.haversineKm(GeoUtils.CHETAIBI_CENTER_LAT, GeoUtils.CHETAIBI_CENTER_LNG, selected.latitude, selected.longitude)
            } else null

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp)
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
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (s.isArabic) selected.nameAr else selected.nameFr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            VerificationBadge(selected.verificationStatus, s)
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
                                Icon(Icons.Default.Navigation, contentDescription = null)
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
