package dz.chetaibi.guide.data.remote

import com.google.gson.annotations.SerializedName

data class SyncResponseDto(
    @SerializedName("latest_version") val latestVersion: Int,
    @SerializedName("since_version") val sinceVersion: Int,
    @SerializedName("server_time") val serverTime: String,
    val categories: List<CategoryDto> = emptyList(),
    val places: List<PlaceDto> = emptyList(),
    val itineraries: List<ItineraryDto> = emptyList(),
    val events: List<EventDto> = emptyList(),
    @SerializedName("emergency_contacts") val emergencyContacts: List<EmergencyDto> = emptyList(),
    @SerializedName("history_entries") val historyEntries: List<HistoryDto> = emptyList(),
)

data class CategoryDto(
    val id: String,
    val slug: String,
    @SerializedName("name_ar") val nameAr: String,
    @SerializedName("name_fr") val nameFr: String,
    @SerializedName("icon_key") val iconKey: String,
    @SerializedName("sort_order") val sortOrder: Int,
)

data class PlaceMediaDto(
    val id: String = "",
    val url: String = "",
    @SerializedName("caption_ar") val captionAr: String = "",
    @SerializedName("caption_fr") val captionFr: String = "",
)

data class PlaceDto(
    val id: String,
    @SerializedName("category_id") val categoryId: String,
    val slug: String,
    @SerializedName("name_ar") val nameAr: String,
    @SerializedName("name_fr") val nameFr: String,
    @SerializedName("summary_ar") val summaryAr: String,
    @SerializedName("summary_fr") val summaryFr: String,
    @SerializedName("description_ar") val descriptionAr: String,
    @SerializedName("description_fr") val descriptionFr: String,
    @SerializedName("tips_ar") val tipsAr: String = "",
    @SerializedName("tips_fr") val tipsFr: String = "",
    val latitude: Double?,
    val longitude: Double?,
    @SerializedName("coordinates_verified") val coordinatesVerified: Boolean = false,
    @SerializedName("access_difficulty") val accessDifficulty: String,
    @SerializedName("swimming_status") val swimmingStatus: String,
    @SerializedName("verification_status") val verificationStatus: String,
    @SerializedName("source_note") val sourceNote: String = "",
    val phone: String = "",
    @SerializedName("opening_hours") val openingHours: String = "",
    val amenities: List<String> = emptyList(),
    @SerializedName("image_key") val imageKey: String = "chetaibi_hero_baie",
    @SerializedName("image_url") val imageUrl: String = "",
    val media: List<PlaceMediaDto> = emptyList(),
    @SerializedName("is_featured") val isFeatured: Boolean = false,
    @SerializedName("avg_rating") val avgRating: Double = 0.0,
    @SerializedName("review_count") val reviewCount: Int = 0,
    val version: Int = 1,
    @SerializedName("updated_at") val updatedAt: String = "",
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class ItineraryStopDto(
    @SerializedName("place_id") val placeId: String,
    @SerializedName("stop_order") val stopOrder: Int,
    @SerializedName("note_ar") val noteAr: String = "",
    @SerializedName("note_fr") val noteFr: String = "",
)

data class ItineraryDto(
    val id: String,
    @SerializedName("title_ar") val titleAr: String,
    @SerializedName("title_fr") val titleFr: String,
    @SerializedName("summary_ar") val summaryAr: String,
    @SerializedName("summary_fr") val summaryFr: String,
    @SerializedName("distance_km") val distanceKm: Double,
    @SerializedName("duration_minutes") val durationMinutes: Int,
    val difficulty: String,
    @SerializedName("image_key") val imageKey: String = "chetaibi_hero_baie",
    val stops: List<ItineraryStopDto> = emptyList(),
    val version: Int = 1,
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class EventDto(
    val id: String,
    @SerializedName("title_ar") val titleAr: String,
    @SerializedName("title_fr") val titleFr: String,
    @SerializedName("body_ar") val bodyAr: String,
    @SerializedName("body_fr") val bodyFr: String,
    @SerializedName("event_type") val eventType: String,
    @SerializedName("starts_at") val startsAt: String?,
    @SerializedName("ends_at") val endsAt: String?,
    val version: Int = 1,
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class EmergencyDto(
    val id: String,
    @SerializedName("label_ar") val labelAr: String,
    @SerializedName("label_fr") val labelFr: String,
    val number: String,
    val category: String,
    @SerializedName("description_ar") val descriptionAr: String = "",
    @SerializedName("description_fr") val descriptionFr: String = "",
    val priority: Int = 10,
    val version: Int = 1,
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class HistoryDto(
    val id: String,
    @SerializedName("era_label_ar") val eraLabelAr: String,
    @SerializedName("era_label_fr") val eraLabelFr: String,
    @SerializedName("year_range") val yearRange: String,
    @SerializedName("title_ar") val titleAr: String,
    @SerializedName("title_fr") val titleFr: String,
    @SerializedName("body_ar") val bodyAr: String,
    @SerializedName("body_fr") val bodyFr: String,
    @SerializedName("sort_order") val sortOrder: Int,
    @SerializedName("source_note") val sourceNote: String = "",
)

data class ReviewSubmitDto(
    @SerializedName("place_id") val placeId: String,
    @SerializedName("author_name") val authorName: String,
    val rating: Int,
    val comment: String,
    @SerializedName("client_uuid") val clientUuid: String,
)

data class ReportSubmitDto(
    @SerializedName("report_type") val reportType: String,
    @SerializedName("place_id") val placeId: String?,
    val title: String,
    val details: String,
    @SerializedName("reporter_contact") val reporterContact: String,
    val latitude: Double?,
    val longitude: Double?,
    @SerializedName("client_uuid") val clientUuid: String,
)

data class GenericSubmitResponse(
    val id: String?,
    val status: String?,
    val deduplicated: Boolean? = false,
)

data class PublicReviewDto(
    val id: String,
    @SerializedName("author_name") val authorName: String,
    val rating: Int,
    val comment: String,
    @SerializedName("created_at") val createdAt: String,
)

data class PlaceDetailResponseDto(
    val item: PlaceDto,
    val reviews: List<PublicReviewDto> = emptyList(),
)
