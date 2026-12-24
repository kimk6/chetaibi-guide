package dz.chetaibi.guide.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.ui.theme.EdoughPine
import dz.chetaibi.guide.ui.theme.HarborTerracotta
import dz.chetaibi.guide.ui.theme.SandGold
import dz.chetaibi.guide.ui.theme.TealBright
import dz.chetaibi.guide.ui.theme.TealDeep
import kotlin.math.hypot

/**
 * Interactive offline vector map of the Chétaïbi – Sidi Akkacha – Cap de Fer peninsula.
 * Projects real WGS84 coordinates (lat 37.02..37.11, lon 7.15..7.43) so visitors can
 * inspect locations and distances with zero cellular signal or paid map API keys.
 */
@Composable
fun PeninsulaOfflineMap(
    places: List<PlaceEntity>,
    selectedPlaceId: String?,
    isArabic: Boolean,
    onSelectPlace: (PlaceEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val minLat = 37.020
    val maxLat = 37.110
    val minLon = 7.150
    val maxLon = 7.435

    fun project(lat: Double, lon: Double, w: Float, h: Float): Offset {
        val nx = ((lon - minLon) / (maxLon - minLon)).toFloat()
        val ny = (1.0 - (lat - minLat) / (maxLat - minLat)).toFloat()
        val cx = w / 2f
        val cy = h / 2f
        return Offset(
            x = (nx * w - cx) * zoom + cx + pan.x,
            y = (ny * h - cy) * zoom + cy + pan.y,
        )
    }

    // Approximate Mediterranean coastline contour along Cap de Fer -> Sidi Akkacha -> Chétaïbi -> Oued El Ghenem
    val coastPoints = remember {
        listOf(
            37.020 to 7.150,
            37.078 to 7.168, // Cap de Fer
            37.088 to 7.212, // Northernmost mainland point of Algeria
            37.076 to 7.260,
            37.074 to 7.290, // Sidi Akkacha
            37.070 to 7.330,
            37.067 to 7.350, // Sables d'Or
            37.070 to 7.365, // Fontaine Romaine headland
            37.066 to 7.381, // Chétaïbi bay
            37.067 to 7.388, // Fishing port
            37.055 to 7.398,
            37.040 to 7.409, // Oued El Ghenem
            37.020 to 7.430,
        )
    }

    Box(
        modifier = modifier
            .background(Color(0xFFCDE9EE))
            .pointerInput(Unit) {
                detectTransformGestures { _, panChange, zoomChange, _ ->
                    zoom = (zoom * zoomChange).coerceIn(1f, 3.2f)
                    pan = Offset(
                        x = (pan.x + panChange.x).coerceIn(-450f * zoom, 450f * zoom),
                        y = (pan.y + panChange.y).coerceIn(-300f * zoom, 300f * zoom),
                    )
                }
            }
            .pointerInput(places, zoom, pan) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    var closest: PlaceEntity? = null
                    var bestDist = 48f
                    for (p in places) {
                        val lat = p.latitude ?: continue
                        val lon = p.longitude ?: continue
                        val pt = project(lat, lon, w, h)
                        val d = hypot(pt.x - tapOffset.x, pt.y - tapOffset.y)
                        if (d < bestDist) {
                            bestDist = d
                            closest = p
                        }
                    }
                    closest?.let(onSelectPlace)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle sea depth grid lines
            for (i in 1..6) {
                val y = h * i / 7f
                drawLine(Color(0xFFB5DFE7), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }
            for (i in 1..6) {
                val x = w * i / 7f
                drawLine(Color(0xFFB5DFE7), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            }

            // Landmass polygon (Edough massif coastal foothills)
            val landPath = Path().apply {
                val first = project(coastPoints.first().first, coastPoints.first().second, w, h)
                moveTo(first.x, h + 100f)
                lineTo(first.x, first.y)
                for (pt in coastPoints.drop(1)) {
                    val o = project(pt.first, pt.second, w, h)
                    lineTo(o.x, o.y)
                }
                val last = project(coastPoints.last().first, coastPoints.last().second, w, h)
                lineTo(last.x, h + 100f)
                close()
            }
            drawPath(landPath, color = Color(0xFFDCE7CF))
            drawPath(landPath, color = Color(0xFF9EBC89), style = Stroke(width = 3f))

            // Coastal scenic road line (Cap de Fer <-> Sidi Akkacha <-> Chétaïbi <-> Oued El Ghenem)
            val roadPath = Path().apply {
                val pts = listOf(
                    37.078 to 7.175,
                    37.070 to 7.288,
                    37.064 to 7.349,
                    37.063 to 7.380,
                    37.041 to 7.405,
                )
                val p0 = project(pts.first().first, pts.first().second, w, h)
                moveTo(p0.x, p0.y)
                for (pt in pts.drop(1)) {
                    val o = project(pt.first, pt.second, w, h)
                    lineTo(o.x, o.y)
                }
            }
            drawPath(roadPath, color = SandGold.copy(alpha = 0.85f), style = Stroke(width = 4f))

            // Island marker: Île de Sainte-Piastre (37.085, 7.33139)
            val islandPt = project(37.08500, 7.33139, w, h)
            drawCircle(color = Color(0xFF8A9A86), radius = 8f * zoom.coerceAtMost(1.8f), center = islandPt)
            drawCircle(color = Color.White, radius = 11f * zoom.coerceAtMost(1.8f), center = islandPt, style = Stroke(width = 1.5f))

            // Compass / Mediterranean label
            drawText(
                textMeasurer = textMeasurer,
                text = if (isArabic) "البحر الأبيض المتوسط" else "Mer Méditerranée",
                topLeft = Offset(w * 0.34f, 18f),
                style = TextStyle(color = TealDeep.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            )
            drawText(
                textMeasurer = textMeasurer,
                text = if (isArabic) "غابات إيدوغ" else "Massif de l’Edough",
                topLeft = Offset(w * 0.42f, h * 0.82f),
                style = TextStyle(color = EdoughPine.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )

            // Place pins
            for (p in places) {
                val lat = p.latitude ?: continue
                val lon = p.longitude ?: continue
                val pt = project(lat, lon, w, h)
                val isSelected = p.id == selectedPlaceId
                val pinColor = when {
                    isSelected -> HarborTerracotta
                    p.categoryId == "cat-beaches" -> TealDeep
                    p.categoryId == "cat-nature" -> EdoughPine
                    p.categoryId == "cat-heritage" -> SandGold
                    else -> TealBright
                }
                if (isSelected) {
                    drawCircle(pinColor.copy(alpha = 0.25f), radius = 24f, center = pt)
                }
                drawCircle(Color.White, radius = if (isSelected) 13f else 9.5f, center = pt)
                drawCircle(pinColor, radius = if (isSelected) 10f else 7f, center = pt)

                if (isSelected || zoom >= 1.5f || p.isFeatured) {
                    val label = (if (isArabic) p.nameAr else p.nameFr).take(18)
                    val measured = textMeasurer.measure(
                        text = label,
                        style = TextStyle(color = Color(0xFF13262B), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (pt.x - measured.size.width / 2f).coerceIn(8f, (w - measured.size.width - 8f).coerceAtLeast(8f)),
                            y = (pt.y + 12f).coerceAtMost(h - 24f),
                        ),
                    )
                }
            }
        }
    }
}
