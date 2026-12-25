package dz.chetaibi.guide.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GuideDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM places")
    suspend fun countPlaces(): Int

    @Query("SELECT * FROM places ORDER BY isFeatured DESC, nameAr ASC")
    fun observeAllPlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places WHERE id = :id LIMIT 1")
    fun observePlaceById(id: String): Flow<PlaceEntity?>

    @Query("SELECT * FROM itineraries ORDER BY distanceKm ASC")
    fun observeItineraries(): Flow<List<ItineraryEntity>>

    @Query("SELECT * FROM events ORDER BY eventType ASC, id ASC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM emergency_contacts ORDER BY priority ASC")
    fun observeEmergencyContacts(): Flow<List<EmergencyContactEntity>>

    @Query("SELECT * FROM history_entries ORDER BY sortOrder ASC")
    fun observeHistory(): Flow<List<HistoryEntryEntity>>

    @Query("SELECT placeId FROM favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(fav: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE placeId = :placeId")
    suspend fun removeFavorite(placeId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaces(items: List<PlaceEntity>)

    @Query("DELETE FROM places WHERE id = :id")
    suspend fun deletePlaceById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItineraries(items: List<ItineraryEntity>)

    @Query("DELETE FROM itineraries WHERE id = :id")
    suspend fun deleteItineraryById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(items: List<EventEntity>)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteEventById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmergencyContacts(items: List<EmergencyContactEntity>)

    @Query("DELETE FROM emergency_contacts WHERE id = :id")
    suspend fun deleteEmergencyById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(items: List<HistoryEntryEntity>)

    @Query("DELETE FROM history_entries WHERE id = :id")
    suspend fun deleteHistoryById(id: String)

    // Municipality, Mayors, Archive Photos, Then & Now
    @Query("SELECT * FROM municipality_profile WHERE id = 'apc-chetaibi' LIMIT 1")
    fun observeMunicipalityProfile(): Flow<MunicipalityProfileEntity?>

    @Query("SELECT COUNT(*) FROM municipality_profile")
    suspend fun countMunicipality(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMunicipalityProfile(profile: MunicipalityProfileEntity)

    @Query("SELECT * FROM mayors ORDER BY isCurrent DESC, sortOrder DESC")
    fun observeMayors(): Flow<List<MayorEntity>>

    @Query("SELECT COUNT(*) FROM mayors")
    suspend fun countMayors(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMayors(items: List<MayorEntity>)

    @Query("DELETE FROM mayors WHERE id = :id")
    suspend fun deleteMayorById(id: String)

    @Query("SELECT * FROM archive_photos ORDER BY sortOrder ASC")
    fun observeArchivePhotos(): Flow<List<ArchivePhotoEntity>>

    @Query("SELECT COUNT(*) FROM archive_photos")
    suspend fun countArchivePhotos(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArchivePhotos(items: List<ArchivePhotoEntity>)

    @Query("DELETE FROM archive_photos WHERE id = :id")
    suspend fun deleteArchivePhotoById(id: String)

    @Query("SELECT * FROM then_and_now ORDER BY sortOrder ASC")
    fun observeThenAndNow(): Flow<List<ThenAndNowEntity>>

    @Query("SELECT COUNT(*) FROM then_and_now")
    suspend fun countThenAndNow(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertThenAndNow(items: List<ThenAndNowEntity>)

    @Query("DELETE FROM then_and_now WHERE id = :id")
    suspend fun deleteThenAndNowById(id: String)

    // Municipal Stories Announcements (image-only poster viewer)
    @Query("SELECT * FROM announcements WHERE isPublished = 1 AND imageUrl != '' ORDER BY sortOrder DESC, id DESC")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncements(items: List<AnnouncementEntity>)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: String)

    // Chétaïbi Directory (دليل شطايبي — Facilities, Institutions & Services)
    @Query("SELECT * FROM directory_items WHERE isPublished = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeDirectoryItems(): Flow<List<DirectoryItemEntity>>

    @Query("SELECT COUNT(*) FROM directory_items")
    suspend fun countDirectoryItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDirectoryItems(items: List<DirectoryItemEntity>)

    @Query("DELETE FROM directory_items WHERE id = :id")
    suspend fun deleteDirectoryItemById(id: String)

    // Customizable First-Launch Onboarding Slides (شاشة البداية)
    @Query("SELECT * FROM onboarding_slides WHERE isPublished = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeOnboardingSlides(): Flow<List<OnboardingSlideEntity>>

    @Query("SELECT COUNT(*) FROM onboarding_slides")
    suspend fun countOnboardingSlides(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOnboardingSlides(items: List<OnboardingSlideEntity>)

    @Query("DELETE FROM onboarding_slides WHERE id = :id")
    suspend fun deleteOnboardingSlideById(id: String)

    // Pending offline outbox
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSubmission(item: PendingSubmissionEntity)

    @Query("SELECT * FROM pending_submissions ORDER BY createdAt ASC")
    suspend fun getPendingSubmissions(): List<PendingSubmissionEntity>

    @Query("SELECT COUNT(*) FROM pending_submissions")
    fun observePendingCount(): Flow<Int>

    @Query("DELETE FROM pending_submissions WHERE clientUuid = :uuid")
    suspend fun deleteSubmission(uuid: String)

    @Query("UPDATE pending_submissions SET attempts = attempts + 1, lastError = :error WHERE clientUuid = :uuid")
    suspend fun markSubmissionAttempt(uuid: String, error: String)
}
