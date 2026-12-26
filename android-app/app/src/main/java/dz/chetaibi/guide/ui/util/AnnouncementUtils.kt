package dz.chetaibi.guide.ui.util

import dz.chetaibi.guide.data.local.AnnouncementEntity
import dz.chetaibi.guide.ui.components.styleForAnnouncementKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class AnnouncementHeading(
    val showKindBadge: Boolean,
    val mainTitle: String,
    val kindLabel: String,
)

private const val WEEK_MILLIS = 7L * 24L * 60L * 60L * 1000L

private fun normalizeLabel(raw: String): String {
    return raw.trim()
        .lowercase(Locale.ROOT)
        .replace('إ', 'ا')
        .replace('أ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace("  ", " ")
}

fun resolveAnnouncementHeading(ann: AnnouncementEntity, isArabic: Boolean): AnnouncementHeading {
    val st = styleForAnnouncementKind(ann.kind)
    val kindLabel = if (isArabic) st.labelAr else st.labelFr
    val rawTitle = (if (isArabic) ann.titleAr else ann.titleFr).trim()
    val normRaw = normalizeLabel(rawTitle)
    val normKindAr = normalizeLabel(st.labelAr)
    val normKindFr = normalizeLabel(st.labelFr)
    val isBlankOrDuplicate = rawTitle.isEmpty() ||
        normRaw == normKindAr ||
        normRaw == normKindFr ||
        (ann.kind == "announcement" && (normRaw == "اعلان" || normRaw == "اعلان بلدي"))

    return if (isBlankOrDuplicate) {
        AnnouncementHeading(
            showKindBadge = false,
            mainTitle = kindLabel,
            kindLabel = kindLabel,
        )
    } else {
        AnnouncementHeading(
            showKindBadge = true,
            mainTitle = rawTitle,
            kindLabel = kindLabel,
        )
    }
}

fun parseIsoDateMillis(raw: String?): Long? {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd",
    )
    for (p in patterns) {
        try {
            val fmt = SimpleDateFormat(p, Locale.US).apply {
                timeZone = if (p.endsWith("'Z'")) TimeZone.getTimeZone("UTC") else TimeZone.getTimeZone("Africa/Algiers")
                isLenient = false
            }
            val parsed = fmt.parse(s)
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
        }
    }
    if (s.length >= 10) {
        try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Africa/Algiers")
                isLenient = false
            }
            val parsed = fmt.parse(s.take(10))
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
        }
    }
    return null
}

fun announcementEffectiveDateMillis(ann: AnnouncementEntity): Long? {
    return parseIsoDateMillis(ann.startsAt) ?: parseIsoDateMillis(ann.createdAt)
}

/**
 * Filters announcements to active Story window:
 * published with image, not expired (endsAt), and within the last 7 days from startsAt / createdAt.
 */
fun isAnnouncementWithinWeek(ann: AnnouncementEntity, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (!ann.isPublished || ann.imageUrl.isBlank()) return false
    val startsMs = parseIsoDateMillis(ann.startsAt)
    val endsMs = parseIsoDateMillis(ann.endsAt)
    if (startsMs != null && startsMs > nowMillis + 24L * 60L * 60L * 1000L) return false
    if (endsMs != null && endsMs + 24L * 60L * 60L * 1000L < nowMillis) return false
    val effectiveMs = announcementEffectiveDateMillis(ann) ?: return true
    return (nowMillis - effectiveMs) <= WEEK_MILLIS
}

fun sortedPublishedAnnouncements(list: List<AnnouncementEntity>): List<AnnouncementEntity> {
    return list
        .filter { it.isPublished && it.imageUrl.isNotBlank() }
        .sortedWith(
            compareByDescending<AnnouncementEntity> { announcementEffectiveDateMillis(it) ?: Long.MIN_VALUE }
                .thenByDescending { it.sortOrder }
                .thenByDescending { it.version }
        )
}

fun formatAnnouncementDate(ann: AnnouncementEntity, isArabic: Boolean): String {
    val ms = announcementEffectiveDateMillis(ann) ?: return ""
    val locale = if (isArabic) Locale("ar", "DZ") else Locale.FRENCH
    return try {
        val fmt = SimpleDateFormat("d MMMM yyyy", locale).apply {
            timeZone = TimeZone.getTimeZone("Africa/Algiers")
        }
        fmt.format(Date(ms))
    } catch (_: Exception) {
        (ann.startsAt?.takeIf { it.isNotBlank() } ?: ann.createdAt).take(10)
    }
}
