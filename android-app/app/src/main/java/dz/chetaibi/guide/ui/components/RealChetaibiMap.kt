package dz.chetaibi.guide.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import kotlin.math.hypot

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

private fun makeCategoryPinDrawable(
    context: Context,
    colorHex: Int,
    categoryId: String,
    selected: Boolean,
): BitmapDrawable {
    val size = if (selected) 96 else 72
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f - 4f
    val r = if (selected) 30f else 22f

    if (selected) {
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorHex
            alpha = 75
        }
        c.drawCircle(cx, cy, r + 12f, halo)
    }
    c.drawCircle(cx, cy + 4f, r + 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44000000 })
    c.drawCircle(cx, cy, r + 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorHex })

    // Crisp white glyph inside pin matching category!
    val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = if (selected) 4f else 3.2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val fillGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    val s = r * 0.48f

    when (categoryId) {
        "cat-beaches" -> {
            // Two ocean waves
            val p1 = Path().apply {
                moveTo(cx - s, cy - s * 0.2f)
                quadTo(cx - s * 0.5f, cy - s * 0.7f, cx, cy - s * 0.2f)
                quadTo(cx + s * 0.5f, cy + s * 0.3f, cx + s, cy - s * 0.2f)
            }
            val p2 = Path().apply {
                moveTo(cx - s, cy + s * 0.4f)
                quadTo(cx - s * 0.5f, cy - s * 0.1f, cx, cy + s * 0.4f)
                quadTo(cx + s * 0.5f, cy + s * 0.9f, cx + s, cy + s * 0.4f)
            }
            c.drawPath(p1, glyph)
            c.drawPath(p2, glyph)
        }
        "cat-nature" -> {
            // Pine tree silhouette
            val tree = Path().apply {
                moveTo(cx, cy - s)
                lineTo(cx - s * 0.85f, cy + s * 0.35f)
                lineTo(cx + s * 0.85f, cy + s * 0.35f)
                close()
            }
            c.drawPath(tree, fillGlyph)
            c.drawLine(cx, cy + s * 0.35f, cx, cy + s * 0.9f, glyph)
        }
        "cat-heritage" -> {
            // Classical temple/arch columns
            c.drawLine(cx - s * 0.9f, cy - s * 0.5f, cx + s * 0.9f, cy - s * 0.5f, glyph)
            c.drawLine(cx - s * 0.6f, cy - s * 0.4f, cx - s * 0.6f, cy + s * 0.7f, glyph)
            c.drawLine(cx, cy - s * 0.4f, cx, cy + s * 0.7f, glyph)
            c.drawLine(cx + s * 0.6f, cy - s * 0.4f, cx + s * 0.6f, cy + s * 0.7f, glyph)
            c.drawLine(cx - s * 0.95f, cy + s * 0.75f, cx + s * 0.95f, cy + s * 0.75f, glyph)
        }
        "cat-harbor" -> {
            // Simple boat/anchor arc
            c.drawArc(RectF(cx - s * 0.7f, cy - s * 0.2f, cx + s * 0.7f, cy + s * 0.85f), 0f, 180f, false, glyph)
            c.drawLine(cx, cy - s * 0.8f, cx, cy + s * 0.85f, glyph)
            c.drawLine(cx - s * 0.5f, cy - s * 0.3f, cx + s * 0.5f, cy - s * 0.3f, glyph)
        }
        "cat-food" -> {
            // Fork & knife hint
            c.drawLine(cx - s * 0.4f, cy - s * 0.75f, cx - s * 0.4f, cy + s * 0.8f, glyph)
            c.drawLine(cx + s * 0.4f, cy - s * 0.75f, cx + s * 0.4f, cy + s * 0.8f, glyph)
            c.drawCircle(cx + s * 0.4f, cy - s * 0.4f, s * 0.28f, fillGlyph)
        }
        else -> {
            // Municipality / Services building
            c.drawRect(RectF(cx - s * 0.7f, cy - s * 0.5f, cx + s * 0.7f, cy + s * 0.8f), glyph)
            c.drawLine(cx - s * 0.9f, cy - s * 0.5f, cx, cy - s * 0.95f, glyph)
            c.drawLine(cx, cy - s * 0.95f, cx + s * 0.9f, cy - s * 0.5f, glyph)
        }
    }

    return BitmapDrawable(context.resources, bmp)
}

private fun makeClusterDrawable(context: Context, count: Int): BitmapDrawable {
    val size = 84
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f
    c.drawCircle(cx, cy, 38f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x550C5E6E })
    c.drawCircle(cx, cy, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
    c.drawCircle(cx, cy, 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0C5E6E.toInt() })
    val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 28f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val yOff = cy - (txtPaint.descent() + txtPaint.ascent()) / 2f
    c.drawText("$count", cx, yOff, txtPaint)
    return BitmapDrawable(context.resources, bmp)
}

private fun colorForPlace(p: PlaceEntity, selected: Boolean): Int {
    if (selected) return 0xFFC85A32.toInt()
    return when (p.categoryId) {
        "cat-beaches" -> 0xFF0C5E6E.toInt()
        "cat-nature" -> 0xFF2D6A4F.toInt()
        "cat-heritage" -> 0xFFB06D27.toInt()
        "cat-harbor" -> 0xFF1B8C9C.toInt()
        "cat-food" -> 0xFFB42318.toInt()
        else -> 0xFF3E565D.toInt()
    }
}

private data class PinCluster(
    val places: MutableList<PlaceEntity>,
    var avgLat: Double,
    var avgLng: Double,
)

private fun clusterPlaces(places: List<PlaceEntity>, zoom: Double): List<PinCluster> {
    if (zoom >= 13.7) {
        return places.mapNotNull { p ->
            val lat = p.latitude ?: return@mapNotNull null
            val lng = p.longitude ?: return@mapNotNull null
            PinCluster(mutableListOf(p), lat, lng)
        }
    }
    val threshold = when {
        zoom < 11.5 -> 0.035
        zoom < 12.6 -> 0.018
        else -> 0.008
    }
    val clusters = mutableListOf<PinCluster>()
    for (p in places) {
        val lat = p.latitude ?: continue
        val lng = p.longitude ?: continue
        val match = clusters.firstOrNull { hypot(it.avgLat - lat, it.avgLng - lng) < threshold }
        if (match != null) {
            match.places.add(p)
            match.avgLat = match.places.mapNotNull { it.latitude }.average()
            match.avgLng = match.places.mapNotNull { it.longitude }.average()
        } else {
            clusters.add(PinCluster(mutableListOf(p), lat, lng))
        }
    }
    return clusters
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
        cfg.userAgentValue = "dz.chetaibi.guide/2.2"
        cfg.expirationOverrideDuration = 1000L * 60L * 60L * 24L * 30L
        true
    }

    fun populateMarkers(view: MapView) {
        view.overlays.clear()
        val clusters = clusterPlaces(places, view.zoomLevelDouble)
        for (cl in clusters) {
            if (cl.places.size == 1) {
                val p = cl.places.first()
                val lat = p.latitude ?: continue
                val lon = p.longitude ?: continue
                val isSelected = p.id == selectedPlaceId
                val marker = Marker(view).apply {
                    position = GeoPoint(lat, lon)
                    title = if (isArabic) p.nameAr else p.nameFr
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = makeCategoryPinDrawable(context, colorForPlace(p, isSelected), p.categoryId, isSelected)
                    setOnMarkerClickListener { _, _ ->
                        onSelectPlace(p)
                        view.controller.animateTo(GeoPoint(lat, lon))
                        true
                    }
                }
                view.overlays.add(marker)
            } else {
                val marker = Marker(view).apply {
                    position = GeoPoint(cl.avgLat, cl.avgLng)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = makeClusterDrawable(context, cl.places.size)
                    setOnMarkerClickListener { _, _ ->
                        view.controller.animateTo(GeoPoint(cl.avgLat, cl.avgLng), (view.zoomLevelDouble + 1.6).coerceAtMost(16.0), 400L)
                        true
                    }
                }
                view.overlays.add(marker)
            }
        }
        view.invalidate()
    }

    val mapView = remember {
        MapView(context).apply {
            // Match Mediterranean teal-blue so loading/edge tiles never flash black!
            setBackgroundColor(android.graphics.Color.parseColor("#18566B"))
            setTileSource(EsriSatelliteSource)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(13.1)
            controller.setCenter(GeoPoint(37.0630, 7.3810))
            minZoomLevel = 10.0
            maxZoomLevel = 19.0
        }
    }

    DisposableEffect(places, selectedPlaceId, isArabic) {
        onMapRef(mapView)
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = false
            override fun onZoom(event: ZoomEvent?): Boolean {
                populateMarkers(mapView)
                return false
            }
        }
        mapView.addMapListener(listener)
        mapView.onResume()
        onDispose {
            mapView.removeMapListener(listener)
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
                populateMarkers(view)
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
