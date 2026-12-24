package dz.chetaibi.guide.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val slug: String,
    val nameAr: String,
    val nameFr: String,
    val iconKey: String,
    val sortOrder: Int,
)

@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val slug: String,
    val nameAr: String,
    val nameFr: String,
    val summaryAr: String,
    val summaryFr: String,
    val descriptionAr: String,
    val descriptionFr: String,
    val tipsAr: String,
    val tipsFr: String,
    val latitude: Double?,
    val longitude: Double?,
    val coordinatesVerified: Boolean,
    val accessDifficulty: String,
    val swimmingStatus: String,
    val verificationStatus: String,
    val sourceNote: String,
    val phone: String,
    val openingHours: String,
    val amenitiesCsv: String,
    val imageKey: String,
    val imageUrl: String,
    val mediaJson: String = "[]",
    val isFeatured: Boolean,
    val avgRating: Double,
    val reviewCount: Int,
    val version: Int,
    val updatedAt: String,
)

@Entity(tableName = "itineraries")
data class ItineraryEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val titleFr: String,
    val summaryAr: String,
    val summaryFr: String,
    val distanceKm: Double,
    val durationMinutes: Int,
    val difficulty: String,
    val imageKey: String,
    val stopsJson: String,
    val version: Int,
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val titleFr: String,
    val bodyAr: String,
    val bodyFr: String,
    val eventType: String,
    val startsAt: String?,
    val endsAt: String?,
    val version: Int,
)

@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey val id: String,
    val labelAr: String,
    val labelFr: String,
    val number: String,
    val category: String,
    val descriptionAr: String,
    val descriptionFr: String,
    val priority: Int,
    val version: Int,
)

@Entity(tableName = "history_entries")
data class HistoryEntryEntity(
    @PrimaryKey val id: String,
    val eraLabelAr: String,
    val eraLabelFr: String,
    val yearRange: String,
    val titleAr: String,
    val titleFr: String,
    val bodyAr: String,
    val bodyFr: String,
    val sortOrder: Int,
    val sourceNote: String,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val placeId: String,
    val savedAt: Long,
)

@Entity(tableName = "pending_submissions")
data class PendingSubmissionEntity(
    @PrimaryKey val clientUuid: String,
    val kind: String, // "review" | "report"
    val payloadJson: String,
    val createdAt: Long,
    val attempts: Int = 0,
    val lastError: String = "",
)
