package dz.chetaibi.guide.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dz.chetaibi.guide.ChetaibiApp
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.EmergencyContactEntity
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.data.local.HistoryEntryEntity
import dz.chetaibi.guide.data.local.ItineraryEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.remote.PublicReviewDto
import dz.chetaibi.guide.data.repository.SyncResult
import dz.chetaibi.guide.data.sync.SyncWorker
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

    val language: StateFlow<String> = prefs.language.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ar")
    val darkMode: StateFlow<Boolean> = prefs.darkMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val onboardingDone: StateFlow<Boolean> = prefs.onboardingDone.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val lastSyncVersion: StateFlow<Int> = prefs.lastSyncVersion.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)
    val lastSyncTime: StateFlow<String> = prefs.lastSyncTime.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val serverUrl: StateFlow<String> = prefs.serverUrl.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), dz.chetaibi.guide.BuildConfig.API_BASE_URL)

    val categories: StateFlow<List<CategoryEntity>> = repo.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val places: StateFlow<List<PlaceEntity>> = repo.places.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val itineraries: StateFlow<List<ItineraryEntity>> = repo.itineraries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val events: StateFlow<List<EventEntity>> = repo.events.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val emergencyContacts: StateFlow<List<EmergencyContactEntity>> = repo.emergencyContacts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val historyEntries: StateFlow<List<HistoryEntryEntity>> = repo.historyEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favoriteIds: StateFlow<List<String>> = repo.favoriteIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pendingCount: StateFlow<Int> = repo.pendingCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _syncStatus = MutableStateFlow<SyncResult?>(null)
    val syncStatus: StateFlow<SyncResult?> = _syncStatus.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _liveReviews = MutableStateFlow<List<PublicReviewDto>>(emptyList())
    val liveReviews: StateFlow<List<PublicReviewDto>> = _liveReviews.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            // Quiet initial sync attempt if backend is reachable
            _isSyncing.value = true
            _syncStatus.value = repo.syncWithServer()
            _isSyncing.value = false
        }
    }

    fun triggerSync() {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncStatus.value = repo.syncWithServer()
            _isSyncing.value = false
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

    fun completeOnboarding() {
        viewModelScope.launch { prefs.setOnboardingDone() }
    }

    fun updateServerUrl(url: String) {
        viewModelScope.launch { prefs.setServerUrl(url) }
    }

    fun loadPlaceReviews(placeId: String) {
        viewModelScope.launch {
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
