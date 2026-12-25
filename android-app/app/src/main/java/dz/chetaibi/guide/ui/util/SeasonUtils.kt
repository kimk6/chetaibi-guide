package dz.chetaibi.guide.ui.util

import java.util.Calendar

/**
 * Smart season & Arabic formatting helpers for Chétaïbi.
 * Official swimming season set to June 2 – September 30.
 */
object ChetaibiSeason {
    fun isSwimmingSeasonNow(): Boolean {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return (month == 6 && day >= 2) || (month in 7..9)
    }

    fun isShoulderSeasonNow(): Boolean {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return month == 5 || (month == 6 && day == 1) || month == 10
    }

    fun isEventCurrentlyActive(startsAt: String?, endsAt: String?): Boolean {
        if (startsAt.isNullOrBlank() && endsAt.isNullOrBlank()) return true
        val cal = Calendar.getInstance()
        val today = String.format(
            java.util.Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
        val afterStart = startsAt.isNullOrBlank() || today >= startsAt.take(10)
        val beforeEnd = endsAt.isNullOrBlank() || today <= endsAt.take(10)
        return afterStart && beforeEnd
    }

    /**
     * Fixes Arabic RTL reversal for year ranges like "2021 - الآن", "1830-1841", "1869–1962".
     * Uses explicit Unicode Directional Isolate markers so start always reads before end.
     */
    fun formatPeriodRange(raw: String, isArabic: Boolean): String {
        val normalized = raw.trim().replace("–", "-").replace("—", "-")
        if (!normalized.contains("-")) return normalized
        val parts = normalized.split("-", limit = 2).map { it.trim() }
        if (parts.size != 2) return normalized
        val start = parts[0]
        val end = parts[1]
        // Wrap digits/range with Right-to-Left/Left-to-Right isolate carefully:
        // In Arabic UI, "2021 – الآن" reads naturally right-to-left using RLM/LRI around start digit.
        return if (isArabic) {
            "\u2066$start\u2069 – \u2066$end\u2069"
        } else {
            "$start – $end"
        }
    }
}
