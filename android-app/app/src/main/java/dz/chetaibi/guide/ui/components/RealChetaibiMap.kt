package dz.chetaibi.guide.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.repository.GeoUtils
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

enum class MapLayerType {
    SATELLITE, STREET, TOPO
}

private val EsriSatelliteSource = object : OnlineTileSourceBase(
    "EsriWorldImagery",
    0,
    19,
    256,
    ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

private fun makePinDrawable(context: Context, colorHex: Int, selected: Boolean): BitmapDrawable {
    val size = if (selected) 84 else 62
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f - 4f
    val r = if (selected) 26f else 19f

    if (selected) {
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorHex
            alpha = 70
        }
        c.drawCircle(cx, cy, r + 11f, halo)
    }
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000 }
    c.drawCircle(cx, cy + 4f, r + 2f, shadow)

    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    c.drawCircle(cx, cy, r + 4f, border)

    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorHex }
    c.drawCircle(cx, cy, r, fill)

    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    c.drawCircle(cx, cy, r * 0.36f, dot)

    return BitmapDrawable(context.resources, bmp)
}

private fun colorForPlace(p: PlaceEntity, selected: Boolean): Int {
    if (selected) return 0xFFC85A32.toInt() // Harbor terracotta
    if (!p.coordinatesVerified) return 0xFFB54708.toInt() // Caution amber
    return when (p.categoryId) {
        "cat-beaches" -> 0xFF0C5E6E.toInt()
        "cat-nature" -> 0xFF2D6A4F.toInt()
        "cat-heritage" -> 0xFFC85A32.toInt()
        "cat-harbor" -> 0xFF1B8C9C.toInt()
        else -> 0xFF4A6066.toInt()
    }
}

@Composable
fun RealChetaibiMap(
    places: List<PlaceEntity>,
    selectedPlaceId: String?,
    layerType: MapLayerType,
    isArabic: Boolean,
    onMapRef: (MapView) -> Unit,
    onSelectPlace: (PlaceEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    remember {
        val cfg = Configuration.getInstance()
        val base = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        cfg.osmdroidBasePath = base
        cfg.osmdroidTileCache = File(base, "tiles").apply { mkdirs() }
        cfg.userAgentValue = "dz.chetaibi.guide/1.1"
        cfg.expirationOverrideDuration = 1000L * 60L * 60L * 24L * 30L // 30-day tile cache
        true
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(EsriSatelliteSource)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(12.8)
            controller.setCenter(GeoPoint(GeoUtils.CHETAIBI_CENTER_LAT, GeoUtils.CHETAIBI_CENTER_LNG))
            minZoomLevel = 9.0
            maxZoomLevel = 19.0
        }
    }

    DisposableEffect(Unit) {
        onMapRef(mapView)
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                val targetSource = when (layerType) {
                    MapLayerType.SATELLITE -> EsriSatelliteSource
                    MapLayerType.STREET -> TileSourceFactory.MAPNIK
                    MapLayerType.TOPO -> TileSourceFactory.OpenTopo
                }
                if (view.tileProvider.tileSource.name() != targetSource.name()) {
                    view.setTileSource(targetSource)
                }

                view.overlays.clear()
                for (p in places) {
                    val lat = p.latitude ?: continue
                    val lon = p.longitude ?: continue
                    val isSelected = p.id == selectedPlaceId
                    val marker = Marker(view).apply {
                        position = GeoPoint(lat, lon)
                        title = if (isArabic) p.nameAr else p.nameFr
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = makePinDrawable(context, colorForPlace(p, isSelected), isSelected)
                        setOnMarkerClickListener { _, _ ->
                            onSelectPlace(p)
                            view.controller.animateTo(GeoPoint(lat, lon))
                            true
                        }
                    }
                    view.overlays.add(marker)
                }
                view.invalidate()
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
