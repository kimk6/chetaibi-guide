package dz.chetaibi.guide.data.repository

import androidx.room.withTransaction
import com.google.gson.Gson
import dz.chetaibi.guide.data.local.AnnouncementEntity
import dz.chetaibi.guide.data.local.AppDatabase
import dz.chetaibi.guide.data.local.ArchivePhotoEntity
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.ChetaibiSeedData
import dz.chetaibi.guide.data.local.DirectoryItemEntity
import dz.chetaibi.guide.data.local.DirectorySeedData
import dz.chetaibi.guide.data.local.EmergencyContactEntity
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.data.local.FavoriteEntity
import dz.chetaibi.guide.data.local.HistoryEntryEntity
import dz.chetaibi.guide.data.local.ItineraryEntity
import dz.chetaibi.guide.data.local.MayorEntity
import dz.chetaibi.guide.data.local.MunicipalSeedData
import dz.chetaibi.guide.data.local.MunicipalityProfileEntity
import dz.chetaibi.guide.data.local.OnboardingSeedData
import dz.chetaibi.guide.data.local.OnboardingSlideEntity
import dz.chetaibi.guide.data.local.PendingSubmissionEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.local.ThenAndNowEntity
import dz.chetaibi.guide.data.preferences.AppPreferences
import dz.chetaibi.guide.data.remote.ChetaibiApi
import dz.chetaibi.guide.data.remote.PublicReviewDto
import dz.chetaibi.guide.data.remote.ReportSubmitDto
import dz.chetaibi.guide.data.remote.ReviewSubmitDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed class SyncResult {
    data class Success(val updatedPlaces: Int, val latestVersion: Int, val pushedCount: Int) : SyncResult()
    data class OfflineError(val message: String) : SyncResult()
}

private const val MAX_SUBMISSION_ATTEMPTS = 8

class ChetaibiRepository(
    private val db: AppDatabase,
    private val prefs: AppPreferences,
) {
    private val dao = db.guideDao()
    private val gson = Gson()
    private val syncMutex = Mutex()
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
    @Volatile
    private var cachedApi: Pair<String, ChetaibiApi>? = null

    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val places: Flow<List<PlaceEntity>> = dao.observeAllPlaces()
    val itineraries: Flow<List<ItineraryEntity>> = dao.observeItineraries()
    val events: Flow<List<EventEntity>> = dao.observeEvents()
    val emergencyContacts: Flow<List<EmergencyContactEntity>> = dao.observeEmergencyContacts()
    val historyEntries: Flow<List<HistoryEntryEntity>> = dao.observeHistory()
    val municipalityProfile: Flow<MunicipalityProfileEntity?> = dao.observeMunicipalityProfile()
    val mayors: Flow<List<MayorEntity>> = dao.observeMayors()
    val archivePhotos: Flow<List<ArchivePhotoEntity>> = dao.observeArchivePhotos()
    val thenAndNow: Flow<List<ThenAndNowEntity>> = dao.observeThenAndNow()
    val announcements: Flow<List<AnnouncementEntity>> = dao.observeAnnouncements()
    val directoryItems: Flow<List<DirectoryItemEntity>> = dao.observeDirectoryItems()
    val onboardingSlides: Flow<List<OnboardingSlideEntity>> = dao.observeOnboardingSlides()
    val favoriteIds: Flow<List<String>> = dao.observeFavoriteIds()
    val pendingCount: Flow<Int> = dao.observePendingCount()

    fun observePlace(id: String): Flow<PlaceEntity?> = dao.observePlaceById(id)

    suspend fun ensureSeeded() {
        db.withTransaction {
            if (dao.countPlaces() == 0) {
                dao.upsertCategories(ChetaibiSeedData.categories)
                dao.upsertPlaces(ChetaibiSeedData.places)
                dao.upsertItineraries(ChetaibiSeedData.itineraries)
                dao.upsertEvents(ChetaibiSeedData.events)
                dao.upsertEmergencyContacts(ChetaibiSeedData.emergencyContacts)
                dao.upsertHistory(ChetaibiSeedData.historyEntries)
            }
            if (dao.countMunicipality() == 0) {
                dao.upsertMunicipalityProfile(MunicipalSeedData.profile)
            }
            if (dao.countMayors() == 0) {
                dao.upsertMayors(MunicipalSeedData.mayors)
            }
            if (dao.countArchivePhotos() == 0) {
                dao.upsertArchivePhotos(MunicipalSeedData.archivePhotos)
            }
            if (dao.countThenAndNow() == 0) {
                dao.upsertThenAndNow(MunicipalSeedData.thenAndNow)
            }
            if (dao.countDirectoryItems() == 0) {
                dao.upsertDirectoryItems(DirectorySeedData.items)
            }
            if (dao.countOnboardingSlides() == 0) {
                dao.upsertOnboardingSlides(OnboardingSeedData.slides)
            }
        }
    }

    suspend fun toggleFavorite(placeId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.removeFavorite(placeId)
        else dao.insertFavorite(FavoriteEntity(placeId, System.currentTimeMillis()))
    }

    private fun buildApi(baseUrl: String): ChetaibiApi {
        val current = cachedApi
        if (current != null && current.first == baseUrl) return current.second
        return synchronized(this) {
            val again = cachedApi
            if (again != null && again.first == baseUrl) return@synchronized again.second
            val created = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ChetaibiApi::class.java)
            cachedApi = baseUrl to created
            created
        }
    }

    suspend fun fetchLiveReviews(placeId: String): List<PublicReviewDto> {
        return try {
            val api = buildApi(prefs.getServerUrl())
            api.getPlaceDetail(placeId).reviews
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getCachedWeather(): dz.chetaibi.guide.data.remote.WeatherResponseDto? {
        return try {
            val raw = prefs.getCachedWeatherJson() ?: return null
            gson.fromJson(raw, dz.chetaibi.guide.data.remote.WeatherResponseDto::class.java)
        } catch (_: Exception) {
            null
        }
    }
    suspend fun getCachedHeroMoods(): List<dz.chetaibi.guide.data.remote.HeroMoodImageDto> {
        return try {
            val raw = prefs.getCachedHeroMoodsJson() ?: return emptyList()
            val res = gson.fromJson(raw, dz.chetaibi.guide.data.remote.HeroMoodsResponseDto::class.java)
            res?.items ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
    
    suspend fun fetchHeroMoods(): List<dz.chetaibi.guide.data.remote.HeroMoodImageDto> {
        return try {
            val api = buildApi(prefs.getServerUrl())
            val fresh = api.getHeroMoods()
            prefs.saveHeroMoodsJson(gson.toJson(fresh))
            fresh.items
        } catch (_: Exception) {
            getCachedHeroMoods()
        }
    }

    suspend fun getCachedHeroMoodsResponse(): dz.chetaibi.guide.data.remote.HeroMoodsResponseDto {
        return try {
            val raw = prefs.getCachedHeroMoodsJson() ?: return dz.chetaibi.guide.data.remote.HeroMoodsResponseDto()
            gson.fromJson(raw, dz.chetaibi.guide.data.remote.HeroMoodsResponseDto::class.java)
                ?: dz.chetaibi.guide.data.remote.HeroMoodsResponseDto()
        } catch (_: Exception) {
            dz.chetaibi.guide.data.remote.HeroMoodsResponseDto()
        }
    }

    suspend fun fetchHeroMoodsResponse(): dz.chetaibi.guide.data.remote.HeroMoodsResponseDto {
        return try {
            val api = buildApi(prefs.getServerUrl())
            val fresh = api.getHeroMoods()
            prefs.saveHeroMoodsJson(gson.toJson(fresh))
            fresh
        } catch (_: Exception) {
            getCachedHeroMoodsResponse()
        }
    }
    
    suspend fun fetchLiveWeather(): dz.chetaibi.guide.data.remote.WeatherResponseDto? {
        return try {
            val api = buildApi(prefs.getServerUrl())
            val fresh = api.getWeather()
            if (fresh != null) {
                prefs.saveWeatherJson(gson.toJson(fresh))
                fresh
            } else {
                getCachedWeather()
            }
        } catch (_: Exception) {
            getCachedWeather()
        }
    }

    private fun isPermanentClientError(e: Exception): Boolean {
        if (e !is HttpException) return false
        val code = e.code()
        return code in 400..499 && code != 408 && code != 429
    }

    suspend fun queueOrSendReview(
        placeId: String,
        authorName: String,
        rating: Int,
        comment: String,
    ): Boolean {
        val dto = ReviewSubmitDto(
            placeId = placeId,
            authorName = authorName.trim().take(80),
            rating = rating.coerceIn(1, 5),
            comment = comment.trim().take(1000),
            clientUuid = UUID.randomUUID().toString(),
        )
        return try {
            buildApi(prefs.getServerUrl()).submitReview(dto)
            true // Sent immediately
        } catch (e: Exception) {
            if (!isPermanentClientError(e)) {
                dao.enqueueSubmission(
                    PendingSubmissionEntity(
                        clientUuid = dto.clientUuid,
                        kind = "review",
                        payloadJson = gson.toJson(dto),
                        createdAt = System.currentTimeMillis(),
                    )
                )
            }
            false // Queued for offline retry (or rejected as invalid 4xx)
        }
    }

    suspend fun queueOrSendReport(
        reportType: String,
        placeId: String?,
        title: String,
        details: String,
        contact: String,
        lat: Double? = null,
        lng: Double? = null,
    ): Boolean {
        val dto = ReportSubmitDto(
            reportType = reportType,
            placeId = placeId,
            title = title.trim().take(140),
            details = details.trim().take(2000),
            reporterContact = contact.trim().take(120),
            latitude = lat,
            longitude = lng,
            clientUuid = UUID.randomUUID().toString(),
        )
        return try {
            buildApi(prefs.getServerUrl()).submitReport(dto)
            true
        } catch (e: Exception) {
            if (!isPermanentClientError(e)) {
                dao.enqueueSubmission(
                    PendingSubmissionEntity(
                        clientUuid = dto.clientUuid,
                        kind = "report",
                        payloadJson = gson.toJson(dto),
                        createdAt = System.currentTimeMillis(),
                    )
                )
            }
            false
        }
    }

    suspend fun syncWithServer(): SyncResult = syncMutex.withLock {
        return try {
            val api = buildApi(prefs.getServerUrl())

            // 1. Push queued offline submissions first (idempotent via client_uuid)
            var pushed = 0
            for (pending in dao.getPendingSubmissions()) {
                if (pending.attempts >= MAX_SUBMISSION_ATTEMPTS) {
                    dao.deleteSubmission(pending.clientUuid)
                    continue
                }
                try {
                    if (pending.kind == "review") {
                        val dto = gson.fromJson(pending.payloadJson, ReviewSubmitDto::class.java)
                        api.submitReview(dto)
                    } else {
                        val dto = gson.fromJson(pending.payloadJson, ReportSubmitDto::class.java)
                        api.submitReport(dto)
                    }
                    dao.deleteSubmission(pending.clientUuid)
                    pushed++
                } catch (e: Exception) {
                    if (isPermanentClientError(e)) {
                        dao.deleteSubmission(pending.clientUuid)
                    } else {
                        dao.markSubmissionAttempt(pending.clientUuid, (e.message ?: "error").take(200))
                    }
                }
            }

            // 2. Pull delta changes since last version
            val sinceVersion = prefs.getLastSyncVersion()
            val response = api.sync(sinceVersion)

            db.withTransaction {
                if (response.categories.isNotEmpty()) {
                    dao.upsertCategories(
                        response.categories.map {
                            CategoryEntity(it.id, it.slug, it.nameAr, it.nameFr, it.iconKey, it.sortOrder)
                        }
                    )
                }

                val activePlaces = mutableListOf<PlaceEntity>()
                for (p in response.places) {
                    if (p.deletedAt != null || !p.isPublished) {
                        dao.deletePlaceById(p.id)
                    } else {
                        activePlaces.add(
                            PlaceEntity(
                                id = p.id,
                                categoryId = p.categoryId,
                                slug = p.slug,
                                nameAr = p.nameAr,
                                nameFr = p.nameFr,
                                summaryAr = p.summaryAr,
                                summaryFr = p.summaryFr,
                                descriptionAr = p.descriptionAr,
                                descriptionFr = p.descriptionFr,
                                tipsAr = p.tipsAr,
                                tipsFr = p.tipsFr,
                                latitude = p.latitude,
                                longitude = p.longitude,
                                coordinatesVerified = p.coordinatesVerified,
                                accessDifficulty = p.accessDifficulty,
                                swimmingStatus = p.swimmingStatus,
                                verificationStatus = p.verificationStatus,
                                sourceNote = p.sourceNote,
                                phone = p.phone,
                                openingHours = p.openingHours,
                                amenitiesCsv = p.amenities.joinToString(","),
                                imageKey = p.imageKey,
                                imageUrl = p.imageUrl,
                                mediaJson = gson.toJson(p.media),
                                isFeatured = p.isFeatured,
                                avgRating = p.avgRating,
                                reviewCount = p.reviewCount,
                                version = p.version,
                                updatedAt = p.updatedAt,
                            )
                        )
                    }
                }
                if (activePlaces.isNotEmpty()) dao.upsertPlaces(activePlaces)

                val activeItn = mutableListOf<ItineraryEntity>()
                for (it in response.itineraries) {
                    if (it.deletedAt != null || !it.isPublished) {
                        dao.deleteItineraryById(it.id)
                    } else {
                        activeItn.add(
                            ItineraryEntity(
                                id = it.id,
                                titleAr = it.titleAr,
                                titleFr = it.titleFr,
                                summaryAr = it.summaryAr,
                                summaryFr = it.summaryFr,
                                distanceKm = it.distanceKm,
                                durationMinutes = it.durationMinutes,
                                difficulty = it.difficulty,
                                imageKey = it.imageKey,
                                imageUrl = it.imageUrl,
                                stopsJson = gson.toJson(it.stops),
                                version = it.version,
                            )
                        )
                    }
                }
                if (activeItn.isNotEmpty()) dao.upsertItineraries(activeItn)

                val activeEvents = mutableListOf<EventEntity>()
                for (ev in response.events) {
                    if (ev.deletedAt != null || !ev.isPublished) dao.deleteEventById(ev.id)
                    else activeEvents.add(
                        EventEntity(ev.id, ev.titleAr, ev.titleFr, ev.bodyAr, ev.bodyFr, ev.eventType, ev.startsAt, ev.endsAt, ev.version)
                    )
                }
                if (activeEvents.isNotEmpty()) dao.upsertEvents(activeEvents)

                val activeEmg = mutableListOf<EmergencyContactEntity>()
                for (em in response.emergencyContacts) {
                    if (em.deletedAt != null) dao.deleteEmergencyById(em.id)
                    else activeEmg.add(
                        EmergencyContactEntity(em.id, em.labelAr, em.labelFr, em.number, em.category, em.descriptionAr, em.descriptionFr, em.priority, em.version)
                    )
                }
                if (activeEmg.isNotEmpty()) dao.upsertEmergencyContacts(activeEmg)

                for (hi in response.historyEntries) {
                    if (hi.deletedAt != null) {
                        dao.deleteHistoryById(hi.id)
                    } else {
                        dao.upsertHistory(
                            listOf(
                                HistoryEntryEntity(hi.id, hi.eraLabelAr, hi.eraLabelFr, hi.yearRange, hi.titleAr, hi.titleFr, hi.bodyAr, hi.bodyFr, hi.sortOrder, hi.sourceNote, hi.imageUrl)
                            )
                        )
                    }
                }

                response.municipalityProfile?.let { mp ->
                    dao.upsertMunicipalityProfile(
                        MunicipalityProfileEntity(
                            id = mp.id,
                            nameAr = mp.nameAr,
                            nameFr = mp.nameFr,
                            foundedNoteAr = mp.foundedNoteAr,
                            foundedNoteFr = mp.foundedNoteFr,
                            descriptionAr = mp.descriptionAr,
                            descriptionFr = mp.descriptionFr,
                            addressAr = mp.addressAr,
                            addressFr = mp.addressFr,
                            postalCode = mp.postalCode,
                            dairaAr = mp.dairaAr,
                            dairaFr = mp.dairaFr,
                            wilayaAr = mp.wilayaAr,
                            wilayaFr = mp.wilayaFr,
                            phone = mp.phone,
                            email = mp.email,
                            openingHoursAr = mp.openingHoursAr,
                            openingHoursFr = mp.openingHoursFr,
                            servicesJson = gson.toJson(mp.services),
                            heroImageUrl = mp.heroImageUrl,
                            latitude = mp.latitude,
                            longitude = mp.longitude,
                            version = mp.version,
                        )
                    )
                }

                val activeMayors = mutableListOf<MayorEntity>()
                for (m in response.mayors) {
                    if (m.deletedAt != null) dao.deleteMayorById(m.id)
                    else activeMayors.add(
                        MayorEntity(m.id, m.nameAr, m.nameFr, m.periodAr, m.periodFr, m.isDec, m.isCurrent, m.photoUrl, m.bioAr, m.bioFr, m.sortOrder, m.version)
                    )
                }
                if (activeMayors.isNotEmpty()) dao.upsertMayors(activeMayors)

                val activeArc = mutableListOf<ArchivePhotoEntity>()
                for (a in response.archivePhotos) {
                    if (a.deletedAt != null) dao.deleteArchivePhotoById(a.id)
                    else activeArc.add(
                        ArchivePhotoEntity(a.id, a.titleAr, a.titleFr, a.eraLabel, a.yearLabel, a.captionAr, a.captionFr, a.imageUrl, a.creditNote, a.sortOrder, a.version)
                    )
                }
                if (activeArc.isNotEmpty()) dao.upsertArchivePhotos(activeArc)

                val activeTn = mutableListOf<ThenAndNowEntity>()
                for (tn in response.thenAndNow) {
                    if (tn.deletedAt != null) dao.deleteThenAndNowById(tn.id)
                    else activeTn.add(
                        ThenAndNowEntity(tn.id, tn.titleAr, tn.titleFr, tn.descriptionAr, tn.descriptionFr, tn.oldYearLabel, tn.newYearLabel, tn.oldImageUrl, tn.newImageUrl, tn.placeId, tn.sortOrder, tn.version)
                    )
                }
                if (activeTn.isNotEmpty()) dao.upsertThenAndNow(activeTn)

                val activeAnn = mutableListOf<AnnouncementEntity>()
                for (ann in response.announcements) {
                    if (ann.deletedAt != null || !ann.isPublished) dao.deleteAnnouncementById(ann.id)
                    else activeAnn.add(
                        AnnouncementEntity(
                            id = ann.id,
                            titleAr = ann.titleAr,
                            titleFr = ann.titleFr.ifBlank { ann.titleAr },
                            kind = ann.kind,
                            imageUrl = ann.imageUrl.ifBlank { ann.images.firstOrNull().orEmpty() },
                            imagesJson = gson.toJson(
                                (listOf(ann.imageUrl) + ann.images)
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .distinct()
                            ),
                            startsAt = ann.startsAt,
                            endsAt = ann.endsAt,
                            sortOrder = ann.sortOrder,
                            isPublished = ann.isPublished,
                            version = ann.version,
                            createdAt = ann.createdAt,
                        )
                    )
                }
                if (activeAnn.isNotEmpty()) dao.upsertAnnouncements(activeAnn)

                val activeDir = mutableListOf<DirectoryItemEntity>()
                for (d in response.directoryItems) {
                    if (d.deletedAt != null || !d.isPublished) dao.deleteDirectoryItemById(d.id)
                    else activeDir.add(
                        DirectoryItemEntity(
                            id = d.id,
                            nameAr = d.nameAr,
                            nameFr = d.nameFr.ifBlank { d.nameAr },
                            category = d.category,
                            descriptionAr = d.descriptionAr,
                            descriptionFr = d.descriptionFr.ifBlank { d.descriptionAr },
                            addressAr = d.addressAr,
                            phone = d.phone,
                            openingHoursAr = d.openingHoursAr,
                            latitude = d.latitude,
                            longitude = d.longitude,
                            sortOrder = d.sortOrder,
                            isPublished = d.isPublished,
                            version = d.version,
                        )
                    )
                }
                if (activeDir.isNotEmpty()) dao.upsertDirectoryItems(activeDir)

                val activeOnb = mutableListOf<OnboardingSlideEntity>()
                for (o in response.onboardingSlides) {
                    if (o.deletedAt != null || !o.isPublished) dao.deleteOnboardingSlideById(o.id)
                    else activeOnb.add(
                        OnboardingSlideEntity(
                            id = o.id,
                            badgeAr = o.badgeAr,
                            badgeFr = o.badgeFr.ifBlank { o.badgeAr },
                            titleAr = o.titleAr,
                            titleFr = o.titleFr.ifBlank { o.titleAr },
                            bodyAr = o.bodyAr,
                            bodyFr = o.bodyFr.ifBlank { o.bodyAr },
                            imageUrl = o.imageUrl,
                            imageKey = o.imageKey.ifBlank { "" },
                            accentColor = o.accentColor.ifBlank { "azure" },
                            sortOrder = o.sortOrder,
                            isPublished = o.isPublished,
                            version = o.version,
                        )
                    )
                }
                if (activeOnb.isNotEmpty()) dao.upsertOnboardingSlides(activeOnb)
            }

            prefs.updateSyncCursor(response.latestVersion, response.serverTime)
            SyncResult.Success(response.places.size, response.latestVersion, pushed)
        } catch (e: Exception) {
            SyncResult.OfflineError(e.message ?: "offline")
        }
    }
}
