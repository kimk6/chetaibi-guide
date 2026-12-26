package dz.chetaibi.guide.data.repository

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    // Chétaïbi center (OSM node 1213307637)
    const val CHETAIBI_CENTER_LAT = 37.06504
    const val CHETAIBI_CENTER_LNG = 7.37998

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = (sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2))
            .coerceIn(0.0, 1.0)
        val c = 2 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    fun formatCoordsLtr(lat: Double?, lng: Double?): String {
        if (lat == null || lng == null) return "—"
        return String.format(java.util.Locale.US, "%.5f, %.5f", lat, lng)
    }
}
