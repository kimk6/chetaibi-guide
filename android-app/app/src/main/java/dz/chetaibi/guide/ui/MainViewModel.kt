package dz.chetaibi.guide.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dz.chetaibi.guide.ChetaibiApp
import dz.chetaibi.guide.data.local.ArchivePhotoEntity
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.EmergencyContactEntity
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.data.local.HistoryEntryEntity
import dz.chetaibi.guide.data.local.ItineraryEntity
import dz.chetaibi.guide.data.local.MayorEntity
import dz.chetaibi.guide.data.local.MunicipalityProfileEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.local.ThenAndNowEntity
import dz.chetaibi.guide.data.remote.PublicReviewDto
import dz.chetaibi.guide.data.remote.HeroMoodImageDto
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.data.sync.ChetaibiNotificationHelper
import dz.chetaibi.guide.data.sync.SyncWorker
import dz.chetaibi.guide.ui.components.preloadPlaceImages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ChetaibiApp
    private val repo = app.repository
    private val prefs = app.preferences

    // Internal only (used for resolving uploaded /uploads/... images; never displayed in public UI)
    val internalMediaBase: String = dz.chetaibi.guide.BuildConfig.API_BASE_URL

    val language: StateFlow<String> = prefs.language.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ar")
    val darkMode: StateFlow<Boolean> = prefs.darkMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val colorTheme: StateFlow<String> = prefs.colorTheme.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "azure")
    val pushNotificationsEnabled: StateFlow<Boolean> = prefs.pushNotificationsEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val seenAnnouncementIds: StateFlow<Set<String>> = prefs.seenAnnouncementIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val seenEventIds: StateFlow<Set<String>> = prefs.seenEventIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val heroDismissedAnnIds: StateFlow<Set<String>> = prefs.heroDismissedAnnIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val onboardingDone: StateFlow<Boolean?> = prefs.onboardingDone.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val categories: StateFlow<List<CategoryEntity>> = repo.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val places: StateFlow<List<PlaceEntity>> = repo.places.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val itineraries: StateFlow<List<ItineraryEntity>> = repo.itineraries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val events: StateFlow<List<EventEntity>> = repo.events.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val emergencyContacts: StateFlow<List<EmergencyContactEntity>> = repo.emergencyContacts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val historyEntries: StateFlow<List<HistoryEntryEntity>> = repo.historyEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val municipalityProfile: StateFlow<MunicipalityProfileEntity?> = repo.municipalityProfile.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val mayors: StateFlow<List<MayorEntity>> = repo.mayors.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val archivePhotos: StateFlow<List<ArchivePhotoEntity>> = repo.archivePhotos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val thenAndNow: StateFlow<List<ThenAndNowEntity>> = repo.thenAndNow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val announcements: StateFlow<List<dz.chetaibi.guide.data.local.AnnouncementEntity>> = repo.announcements.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val directoryItems: StateFlow<List<dz.chetaibi.guide.data.local.DirectoryItemEntity>> = repo.directoryItems.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val onboardingSlides: StateFlow<List<dz.chetaibi.guide.data.local.OnboardingSlideEntity>> = repo.onboardingSlides.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favoriteIds: StateFlow<List<String>> = repo.favoriteIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Pick a fresh random beach photo once per app launch (stable across tab navigation!)
    val heroBeachSeed: Int = kotlin.random.Random.nextInt(0, 10_000)

    // Play the smooth Hero typewriter effect once per app launch
    private val _heroTypewriterDone = MutableStateFlow(false)
    val heroTypewriterDone: StateFlow<Boolean> = _heroTypewriterDone.asStateFlow()

    fun markHeroTypewriterDone() {
        _heroTypewriterDone.value = true
    }

    private var reviewsJob: Job? = null

    private val _liveReviews = MutableStateFlow<List<PublicReviewDto>>(emptyList())
    val liveReviews: StateFlow<List<PublicReviewDto>> = _liveReviews.asStateFlow()

    private val _weather = MutableStateFlow<WeatherResponseDto?>(null)
    val weather: StateFlow<WeatherResponseDto?> = _weather.asStateFlow()

    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    private val _heroMoodImages = MutableStateFlow<List<HeroMoodImageDto>>(emptyList())
    val heroMoodImages: StateFlow<List<HeroMoodImageDto>> = _heroMoodImages.asStateFlow()

    private val _heroCustomSubtitleAr = MutableStateFlow("")
    val heroCustomSubtitleAr: StateFlow<String> = _heroCustomSubtitleAr.asStateFlow()

    private val _heroCustomSubtitleFr = MutableStateFlow("")
    val heroCustomSubtitleFr: StateFlow<String> = _heroCustomSubtitleFr.asStateFlow()

    private val _heroReady = MutableStateFlow(false)
    val heroReady: StateFlow<Boolean> = _heroReady.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.places.collectLatest { list ->
                if (list.isEmpty()) return@collectLatest
                val beachesWithPhoto = list.filter { it.categoryId == "cat-beaches" && it.imageUrl.isNotBlank() }
                val heroUrl = if (beachesWithPhoto.isNotEmpty()) {
                    listOf(beachesWithPhoto[heroBeachSeed % beachesWithPhoto.size].imageUrl)
                } else emptyList()
                val featuredUrls = list.filter { it.isFeatured && it.imageUrl.isNotBlank() }.map { it.imageUrl }
                val otherUrls = list.filter { !it.isFeatured && it.imageUrl.isNotBlank() }.map { it.imageUrl }
                preloadPlaceImages(app, internalMediaBase, heroUrl + featuredUrls + otherUrls)
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repo.onboardingSlides.collectLatest { slides ->
                val urls = slides.filter { it.isPublished && it.imageUrl.isNotBlank() }.map { it.imageUrl }
                if (urls.isNotEmpty()) {
                    preloadPlaceImages(app, internalMediaBase, urls)
                }
            }
        }
        viewModelScope.launch {
            repo.ensureSeeded()
            // Show last cached Chétaïbi weather immediately, then refresh live in background
            _weather.value = repo.getCachedWeather()
            val cachedHero = repo.getCachedHeroMoodsResponse()
            _heroMoodImages.value = cachedHero.items
            _heroCustomSubtitleAr.value = cachedHero.customSubtitleAr.trim()
            _heroCustomSubtitleFr.value = cachedHero.customSubtitleFr.trim()
            _heroReady.value = true
            val cachedMoodUrls = _heroMoodImages.value.map { it.imageUrl }.filter { it.isNotBlank() }
            if (cachedMoodUrls.isNotEmpty()) {
                launch(Dispatchers.IO) {
                    preloadPlaceImages(app, internalMediaBase, cachedMoodUrls)
                }
            }
            refreshWeather()
            launch(Dispatchers.IO) {
                val freshHero = repo.fetchHeroMoodsResponse()
                if (freshHero.items.isNotEmpty()) {
                    preloadPlaceImages(app, internalMediaBase, freshHero.items.map { it.imageUrl })
                }
                _heroMoodImages.value = freshHero.items
                _heroCustomSubtitleAr.value = freshHero.customSubtitleAr.trim()
                _heroCustomSubtitleFr.value = freshHero.customSubtitleFr.trim()
            }
            // Silent background refresh for fresh municipal and tourism data + queued feedback
            repo.syncWithServer()
            ChetaibiNotificationHelper.checkAndNotifyNewItems(app, app.database, prefs, _weather.value)
        }
    }

    fun refreshWeather() {
        if (_weatherLoading.value) return
        viewModelScope.launch {
            _weatherLoading.value = true
            try {
                val res = repo.fetchLiveWeather()
                if (res != null) _weather.value = res
            } finally {
                _weatherLoading.value = false
            }
        }
    }

    fun toggleFavorite(placeId: String) {
        viewModelScope.launch {
            repo.toggleFavorite(placeId, favoriteIds.value.contains(placeId))
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch { prefs.setLanguage(lang) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun setPushNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setPushNotificationsEnabled(enabled) }
    }

    fun setColorTheme(themeId: String) {
        viewModelScope.launch { prefs.setColorTheme(themeId) }
    }

    fun markAnnouncementSeen(id: String) {
        viewModelScope.launch { prefs.markAnnouncementSeen(id) }
    }

    fun markEventSeen(id: String) {
        viewModelScope.launch { prefs.markEventSeen(id) }
    }

    fun markEventsSeen(ids: Collection<String>) {
        viewModelScope.launch { prefs.markEventsSeen(ids) }
    }

    fun dismissHeroAnnouncements(ids: Collection<String>) {
        viewModelScope.launch { prefs.dismissHeroAnnouncements(ids) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefs.setOnboardingDone() }
    }

    fun loadPlaceReviews(placeId: String) {
        reviewsJob?.cancel()
        _liveReviews.value = emptyList()
        reviewsJob = viewModelScope.launch {
            _liveReviews.value = repo.fetchLiveReviews(placeId)
        }
    }

    fun submitReview(placeId: String, author: String, rating: Int, comment: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val sentLive = repo.queueOrSendReview(placeId, author, rating, comment)
            if (!sentLive) SyncWorker.triggerWhenConnected(app)
            onDone(sentLive)
        }
    }

    fun submitReport(
        type: String,
        placeId: String?,
        title: String,
        details: String,
        contact: String,
        onDone: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val sentLive = repo.queueOrSendReport(type, placeId, title, details, contact)
            if (!sentLive) SyncWorker.triggerWhenConnected(app)
            onDone(sentLive)
        }
    }
}
