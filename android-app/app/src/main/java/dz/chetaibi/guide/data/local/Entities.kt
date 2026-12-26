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
    val imageUrl: String = "",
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
    val imageUrl: String = "",
)

@Entity(tableName = "municipality_profile")
data class MunicipalityProfileEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameFr: String,
    val foundedNoteAr: String,
    val foundedNoteFr: String,
    val descriptionAr: String,
    val descriptionFr: String,
    val addressAr: String,
    val addressFr: String,
    val postalCode: String,
    val dairaAr: String,
    val dairaFr: String,
    val wilayaAr: String,
    val wilayaFr: String,
    val phone: String,
    val email: String,
    val openingHoursAr: String,
    val openingHoursFr: String,
    val servicesJson: String,
    val heroImageUrl: String,
    val latitude: Double?,
    val longitude: Double?,
    val version: Int,
)

@Entity(tableName = "mayors")
data class MayorEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameFr: String,
    val periodAr: String,
    val periodFr: String,
    val isDec: Boolean,
    val isCurrent: Boolean,
    val photoUrl: String,
    val bioAr: String,
    val bioFr: String,
    val sortOrder: Int,
    val version: Int,
)

@Entity(tableName = "archive_photos")
data class ArchivePhotoEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val titleFr: String,
    val eraLabel: String,
    val yearLabel: String,
    val captionAr: String,
    val captionFr: String,
    val imageUrl: String,
    val creditNote: String,
    val sortOrder: Int,
    val version: Int,
)

@Entity(tableName = "then_and_now")
data class ThenAndNowEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val titleFr: String,
    val descriptionAr: String,
    val descriptionFr: String,
    val oldYearLabel: String,
    val newYearLabel: String,
    val oldImageUrl: String,
    val newImageUrl: String,
    val placeId: String?,
    val sortOrder: Int,
    val version: Int,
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

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val titleFr: String,
    val kind: String, // "announcement" | "auction" | "tender" | "invitation"
    val imageUrl: String,
    val imagesJson: String = "[]",
    val startsAt: String?,
    val endsAt: String?,
    val sortOrder: Int,
    val isPublished: Boolean,
    val version: Int,
    val createdAt: String = "",
)

@Entity(tableName = "directory_items")
data class DirectoryItemEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameFr: String,
    val category: String, // "admin" | "health" | "education" | "religion" | "transport" | "commerce" | "tourism" | "other"
    val descriptionAr: String,
    val descriptionFr: String,
    val addressAr: String,
    val phone: String,
    val openingHoursAr: String,
    val latitude: Double?,
    val longitude: Double?,
    val sortOrder: Int,
    val isPublished: Boolean,
    val version: Int,
)

@Entity(tableName = "onboarding_slides")
data class OnboardingSlideEntity(
    @PrimaryKey val id: String,
    val badgeAr: String,
    val badgeFr: String,
    val titleAr: String,
    val titleFr: String,
    val bodyAr: String,
    val bodyFr: String,
    val imageUrl: String,
    val imageKey: String,
    val accentColor: String, // "azure" | "coral" | "emerald" | "gold"
    val sortOrder: Int,
    val isPublished: Boolean,
    val version: Int,
)
