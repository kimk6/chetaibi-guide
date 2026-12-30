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
    @SerializedName("municipality_profile") val municipalityProfile: MunicipalityProfileDto? = null,
    val mayors: List<MayorDto> = emptyList(),
    @SerializedName("archive_photos") val archivePhotos: List<ArchivePhotoDto> = emptyList(),
    @SerializedName("then_and_now") val thenAndNow: List<ThenAndNowDto> = emptyList(),
    val announcements: List<AnnouncementDto> = emptyList(),
    @SerializedName("directory_items") val directoryItems: List<DirectoryItemDto> = emptyList(),
    @SerializedName("onboarding_slides") val onboardingSlides: List<OnboardingSlideDto> = emptyList(),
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
    @SerializedName("image_key") val imageKey: String = "",
    @SerializedName("image_url") val imageUrl: String = "",
    val media: List<PlaceMediaDto> = emptyList(),
    @SerializedName("is_featured") val isFeatured: Boolean = false,
    @SerializedName("is_published") val isPublished: Boolean = true,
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
    @SerializedName("image_key") val imageKey: String = "",
    @SerializedName("image_url") val imageUrl: String = "",
    val stops: List<ItineraryStopDto> = emptyList(),
    @SerializedName("is_published") val isPublished: Boolean = true,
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
    @SerializedName("is_published") val isPublished: Boolean = true,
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
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class MunicipalityProfileDto(
    val id: String = "apc-chetaibi",
    @SerializedName("name_ar") val nameAr: String = "",
    @SerializedName("name_fr") val nameFr: String = "",
    @SerializedName("founded_note_ar") val foundedNoteAr: String = "",
    @SerializedName("founded_note_fr") val foundedNoteFr: String = "",
    @SerializedName("description_ar") val descriptionAr: String = "",
    @SerializedName("description_fr") val descriptionFr: String = "",
    @SerializedName("address_ar") val addressAr: String = "",
    @SerializedName("address_fr") val addressFr: String = "",
    @SerializedName("postal_code") val postalCode: String = "23014",
    @SerializedName("daira_ar") val dairaAr: String = "",
    @SerializedName("daira_fr") val dairaFr: String = "",
    @SerializedName("wilaya_ar") val wilayaAr: String = "",
    @SerializedName("wilaya_fr") val wilayaFr: String = "",
    val phone: String = "",
    val email: String = "",
    @SerializedName("opening_hours_ar") val openingHoursAr: String = "",
    @SerializedName("opening_hours_fr") val openingHoursFr: String = "",
    val services: List<String> = emptyList(),
    @SerializedName("hero_image_url") val heroImageUrl: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val version: Int = 1,
)

data class MayorDto(
    val id: String,
    @SerializedName("name_ar") val nameAr: String,
    @SerializedName("name_fr") val nameFr: String,
    @SerializedName("period_ar") val periodAr: String,
    @SerializedName("period_fr") val periodFr: String,
    @SerializedName("is_dec") val isDec: Boolean = false,
    @SerializedName("is_current") val isCurrent: Boolean = false,
    @SerializedName("photo_url") val photoUrl: String = "",
    @SerializedName("bio_ar") val bioAr: String = "",
    @SerializedName("bio_fr") val bioFr: String = "",
    @SerializedName("sort_order") val sortOrder: Int = 0,
    val version: Int = 1,
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class ArchivePhotoDto(
    val id: String,
    @SerializedName("title_ar") val titleAr: String,
    @SerializedName("title_fr") val titleFr: String,
    @SerializedName("era_label") val eraLabel: String = "",
    @SerializedName("year_label") val yearLabel: String = "",
    @SerializedName("caption_ar") val captionAr: String = "",
    @SerializedName("caption_fr") val captionFr: String = "",
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("credit_note") val creditNote: String = "",
    @SerializedName("sort_order") val sortOrder: Int = 0,
    val version: Int = 1,
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class ThenAndNowDto(
    val id: String,
    @SerializedName("title_ar") val titleAr: String,
    @SerializedName("title_fr") val titleFr: String,
    @SerializedName("description_ar") val descriptionAr: String = "",
    @SerializedName("description_fr") val descriptionFr: String = "",
    @SerializedName("old_year_label") val oldYearLabel: String = "أمس",
    @SerializedName("new_year_label") val newYearLabel: String = "اليوم",
    @SerializedName("old_image_url") val oldImageUrl: String = "",
    @SerializedName("new_image_url") val newImageUrl: String = "",
    @SerializedName("place_id") val placeId: String? = null,
    @SerializedName("sort_order") val sortOrder: Int = 0,
    val version: Int = 1,
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class AnnouncementDto(
    val id: String,
    @SerializedName("title_ar") val titleAr: String,
    @SerializedName("title_fr") val titleFr: String = "",
    val kind: String = "announcement",
    @SerializedName("image_url") val imageUrl: String = "",
    val images: List<String> = emptyList(),
    @SerializedName("starts_at") val startsAt: String? = null,
    @SerializedName("ends_at") val endsAt: String? = null,
    @SerializedName("sort_order") val sortOrder: Int = 0,
    @SerializedName("is_published") val isPublished: Boolean = true,
    val version: Int = 1,
    @SerializedName("created_at") val createdAt: String = "",
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class DirectoryItemDto(
    val id: String,
    @SerializedName("name_ar") val nameAr: String,
    @SerializedName("name_fr") val nameFr: String = "",
    val category: String = "other",
    @SerializedName("description_ar") val descriptionAr: String = "",
    @SerializedName("description_fr") val descriptionFr: String = "",
    @SerializedName("address_ar") val addressAr: String = "",
    val phone: String = "",
    @SerializedName("opening_hours_ar") val openingHoursAr: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("sort_order") val sortOrder: Int = 0,
    @SerializedName("is_published") val isPublished: Boolean = true,
    val version: Int = 1,
    @SerializedName("deleted_at") val deletedAt: String? = null,
)

data class OnboardingSlideDto(
    val id: String,
    @SerializedName("badge_ar") val badgeAr: String = "",
    @SerializedName("badge_fr") val badgeFr: String = "",
    @SerializedName("title_ar") val titleAr: String,
    @SerializedName("title_fr") val titleFr: String = "",
    @SerializedName("body_ar") val bodyAr: String = "",
    @SerializedName("body_fr") val bodyFr: String = "",
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("image_key") val imageKey: String = "",
    @SerializedName("accent_color") val accentColor: String = "azure",
    @SerializedName("sort_order") val sortOrder: Int = 1,
    @SerializedName("is_published") val isPublished: Boolean = true,
    val version: Int = 1,
    @SerializedName("deleted_at") val deletedAt: String? = null,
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

data class WeatherLocationDto(
    @SerializedName("name_ar") val nameAr: String = "شطايبي",
    @SerializedName("name_fr") val nameFr: String = "Chétaïbi",
    @SerializedName("wilaya_ar") val wilayaAr: String = "عنابة",
    @SerializedName("wilaya_fr") val wilayaFr: String = "Annaba",
    val latitude: Double = 37.0681,
    val longitude: Double = 7.3814,
)

data class WeatherCurrentDto(
    val time: String = "",
    val temperature: Double? = null,
    @SerializedName("apparent_temperature") val apparentTemperature: Double? = null,
    val humidity: Int? = null,
    @SerializedName("is_day") val isDay: Boolean = true,
    val precipitation: Double = 0.0,
    @SerializedName("weather_code") val weatherCode: Int = 0,
    @SerializedName("cloud_cover") val cloudCover: Int = 0,
    @SerializedName("wind_speed") val windSpeed: Double = 0.0,
    @SerializedName("wind_direction") val windDirection: Double = 0.0,
    @SerializedName("wind_gusts") val windGusts: Double = 0.0,
    val pressure: Double? = null,
)

data class MarineCurrentDto(
    @SerializedName("wave_height") val waveHeight: Double? = null,
    @SerializedName("wave_direction") val waveDirection: Double? = null,
    @SerializedName("wave_period") val wavePeriod: Double? = null,
    @SerializedName("sea_surface_temperature") val seaSurfaceTemp: Double? = null,
    @SerializedName("swell_wave_height") val swellWaveHeight: Double? = null,
    @SerializedName("swell_wave_period") val swellWavePeriod: Double? = null,
)

data class SeaAdviceDto(
    val level: String = "safe",
    @SerializedName("label_ar") val labelAr: String = "",
    @SerializedName("label_fr") val labelFr: String = "",
    @SerializedName("advice_ar") val adviceAr: String = "",
    @SerializedName("advice_fr") val adviceFr: String = "",
)

data class WeatherHourlyDto(
    val time: String = "",
    val temperature: Double? = null,
    @SerializedName("weather_code") val weatherCode: Int = 0,
    @SerializedName("wind_speed") val windSpeed: Double? = null,
    @SerializedName("wind_direction") val windDirection: Double? = null,
    @SerializedName("precip_probability") val precipProbability: Int = 0,
    @SerializedName("wave_height") val waveHeight: Double? = null,
    @SerializedName("wave_direction") val waveDirection: Double? = null,
    @SerializedName("sea_temp") val seaTemp: Double? = null,
)

data class WeatherDailyDto(
    val date: String = "",
    @SerializedName("weather_code") val weatherCode: Int = 0,
    @SerializedName("temp_max") val tempMax: Double? = null,
    @SerializedName("temp_min") val tempMin: Double? = null,
    val sunrise: String? = null,
    val sunset: String? = null,
    @SerializedName("uv_max") val uvMax: Double? = null,
    @SerializedName("precip_probability_max") val precipProbabilityMax: Int = 0,
    @SerializedName("wind_speed_max") val windSpeedMax: Double? = null,
)

data class SeasonInfoDto(
    val id: String = "off_season",
    @SerializedName("is_swimming_season") val isSwimmingSeason: Boolean = false,
    @SerializedName("label_ar") val labelAr: String = "",
    @SerializedName("label_fr") val labelFr: String = "",
    @SerializedName("dates_ar") val datesAr: String = "2 جوان – 30 سبتمبر",
    @SerializedName("dates_fr") val datesFr: String = "2 juin – 30 septembre",
)

data class BoatingAdviceDto(
    val level: String = "safe",
    @SerializedName("label_ar") val labelAr: String = "",
    @SerializedName("label_fr") val labelFr: String = "",
)

data class WeatherResponseDto(
    val location: WeatherLocationDto = WeatherLocationDto(),
    val season: SeasonInfoDto = SeasonInfoDto(),
    val current: WeatherCurrentDto = WeatherCurrentDto(),
    val marine: MarineCurrentDto = MarineCurrentDto(),
    @SerializedName("sea_advice") val seaAdvice: SeaAdviceDto = SeaAdviceDto(),
    @SerializedName("boating_advice") val boatingAdvice: BoatingAdviceDto? = null,
    @SerializedName("best_window_ar") val bestWindowAr: String = "",
    @SerializedName("best_window_fr") val bestWindowFr: String = "",
    val hourly: List<WeatherHourlyDto> = emptyList(),
    val daily: List<WeatherDailyDto> = emptyList(),
    @SerializedName("fetched_at") val fetchedAt: String = "",
)

data class HeroMoodImageDto(
    val id: String,
    val mood: String = "sunny",
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("caption_ar") val captionAr: String = "",
    @SerializedName("caption_fr") val captionFr: String = "",
    @SerializedName("subtitle_ar") val subtitleAr: String = "",
    @SerializedName("subtitle_fr") val subtitleFr: String = "",
    @SerializedName("cta_label_ar") val ctaLabelAr: String = "",
    @SerializedName("cta_label_fr") val ctaLabelFr: String = "",
    @SerializedName("cta_target") val ctaTarget: String = "",
    @SerializedName("sort_order") val sortOrder: Int = 0,
    @SerializedName("is_published") val isPublished: Boolean = true,
)

data class HeroMoodsResponseDto(
    val items: List<HeroMoodImageDto> = emptyList(),
    @SerializedName("custom_subtitle_ar") val customSubtitleAr: String = "",
    @SerializedName("custom_subtitle_fr") val customSubtitleFr: String = "",
)
