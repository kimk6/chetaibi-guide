package dz.chetaibi.guide

import dz.chetaibi.guide.data.local.ChetaibiSeedData
import dz.chetaibi.guide.data.repository.GeoUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoAndSeedTest {
    @Test
    fun haversineDistance_sablesDorToChetaibiCenter_isReasonable() {
        val dist = GeoUtils.haversineKm(
            GeoUtils.CHETAIBI_CENTER_LAT,
            GeoUtils.CHETAIBI_CENTER_LNG,
            37.06657,
            7.35010,
        )
        // Expected ~2.6 km west of Chétaïbi town center
        assertTrue("Expected distance between 2.0 and 3.5 km, got $dist", dist in 2.0..3.5)
    }

    @Test
    fun haversineDistance_samePoint_isZero() {
        val dist = GeoUtils.haversineKm(37.06504, 7.37998, 37.06504, 7.37998)
        assertEquals(0.0, dist, 0.0001)
    }

    @Test
    fun formatCoordsLtr_formatsFixedDecimals() {
        assertEquals("37.06504, 7.37998", GeoUtils.formatCoordsLtr(37.06504, 7.37998))
        assertEquals("—", GeoUtils.formatCoordsLtr(null, 7.37998))
    }

    @Test
    fun seedData_hasUniqueIdsAndCompleteBilingualText() {
        val ids = ChetaibiSeedData.places.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ChetaibiSeedData.places.size >= 10)
        for (p in ChetaibiSeedData.places) {
            assertTrue("Missing AR name for ${p.id}", p.nameAr.isNotBlank())
            assertTrue("Missing FR name for ${p.id}", p.nameFr.isNotBlank())
            assertTrue("Missing AR summary for ${p.id}", p.summaryAr.isNotBlank())
            assertTrue("Missing FR summary for ${p.id}", p.summaryFr.isNotBlank())
        }
    }

    @Test
    fun seedData_containsOfficialAlgeriaEmergencyNumbers() {
        val numbers = ChetaibiSeedData.emergencyContacts.map { it.number }.toSet()
        assertTrue(numbers.contains("14"))
        assertTrue(numbers.contains("1021"))
        assertTrue(numbers.contains("1055"))
        assertTrue(numbers.contains("17"))
        assertTrue(numbers.contains("1548"))
        assertTrue(numbers.contains("16"))
    }
}
