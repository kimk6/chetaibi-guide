package dz.chetaibi.guide.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "chetaibi_prefs")

class AppPreferences(private val context: Context) {
    companion object {
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        val KEY_COLOR_THEME = stringPreferencesKey("color_theme")
        val KEY_SEEN_ANNOUNCEMENTS = stringPreferencesKey("seen_announcement_ids"); val KEY_SEEN_EVENTS = stringPreferencesKey("seen_event_ids")
        val KEY_HERO_DISMISSED_ANNS = stringPreferencesKey("hero_dismissed_ann_ids")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val KEY_LAST_SYNC_VERSION = intPreferencesKey("last_sync_version")
        val KEY_LAST_SYNC_TIME = stringPreferencesKey("last_sync_time")
        val KEY_SERVER_URL = stringPreferencesKey("server_url")
        val KEY_WEATHER_CACHE = stringPreferencesKey("weather_cache_json")
        val KEY_HERO_MOODS_CACHE = stringPreferencesKey("hero_moods_cache_json")
        val KEY_PUSH_NOTIFICATIONS = booleanPreferencesKey("push_notifications_enabled")
        val KEY_NOTIFIED_IDS = stringPreferencesKey("notified_item_ids")
        val KEY_NOTIFIED_INIT = booleanPreferencesKey("notified_baseline_ready")
    }

    val language: Flow<String> = context.dataStore.data.map { it[KEY_LANGUAGE] ?: "ar" }
    val darkMode: Flow<Boolean> = context.dataStore.data.map { it[KEY_DARK_MODE] ?: false }
    val colorTheme: Flow<String> = context.dataStore.data.map { it[KEY_COLOR_THEME] ?: "azure" }
    val pushNotificationsEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_PUSH_NOTIFICATIONS] ?: true }
    val seenAnnouncementIds: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_SEEN_ANNOUNCEMENTS] ?: ""
        if (raw.isBlank()) emptySet() else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val seenEventIds: Flow<Set<String>> = context.dataStore.data.map { prefs -> val raw = prefs[KEY_SEEN_EVENTS] ?: ""; if (raw.isBlank()) emptySet() else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet() }

    val heroDismissedAnnIds: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_HERO_DISMISSED_ANNS] ?: ""
        if (raw.isBlank()) emptySet() else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[KEY_ONBOARDING_DONE] ?: false }
    val lastSyncVersion: Flow<Int> = context.dataStore.data.map { it[KEY_LAST_SYNC_VERSION] ?: 0 }
    val lastSyncTime: Flow<String> = context.dataStore.data.map { it[KEY_LAST_SYNC_TIME] ?: "" }
    val serverUrl: Flow<String> = context.dataStore.data.map {
        dz.chetaibi.guide.BuildConfig.API_BASE_URL
    }

    suspend fun getLastSyncVersion(): Int = lastSyncVersion.first()
    suspend fun getServerUrl(): String = dz.chetaibi.guide.BuildConfig.API_BASE_URL
    suspend fun getCachedWeatherJson(): String? = context.dataStore.data.map { it[KEY_WEATHER_CACHE] }.first()
    suspend fun getCachedHeroMoodsJson(): String? = context.dataStore.data.map { it[KEY_HERO_MOODS_CACHE] }.first()
    suspend fun getPushNotificationsEnabled(): Boolean = pushNotificationsEnabled.first()
    suspend fun isNotifiedBaselineReady(): Boolean = context.dataStore.data.map { it[KEY_NOTIFIED_INIT] ?: false }.first()
    suspend fun getNotifiedIds(): Set<String> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_NOTIFIED_IDS] ?: ""
        if (raw.isBlank()) emptySet() else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }.first()

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[KEY_LANGUAGE] = if (lang == "fr") "fr" else "ar" }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DARK_MODE] = enabled }
    }

    suspend fun setPushNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PUSH_NOTIFICATIONS] = enabled }
    }

    suspend fun initializeNotifiedIds(ids: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFIED_IDS] = ids.toList().takeLast(200).joinToString(",")
            prefs[KEY_NOTIFIED_INIT] = true
        }
    }

    suspend fun markItemsNotified(newIds: Set<String>) {
        context.dataStore.edit { prefs ->
            val current = (prefs[KEY_NOTIFIED_IDS] ?: "")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
            for (id in newIds) {
                current.remove(id)
                current.add(id)
            }
            prefs[KEY_NOTIFIED_IDS] = current.takeLast(200).joinToString(",")
            prefs[KEY_NOTIFIED_INIT] = true
        }
    }

    suspend fun setColorTheme(themeId: String) {
        val safe = when (themeId) {
            "coral", "edough", "azure" -> themeId
            else -> "azure"
        }
        context.dataStore.edit { it[KEY_COLOR_THEME] = safe }
    }

    suspend fun markAnnouncementSeen(id: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[KEY_SEEN_ANNOUNCEMENTS] ?: "")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
            current.remove(id)
            current.add(id)
            prefs[KEY_SEEN_ANNOUNCEMENTS] = current.takeLast(120).joinToString(",")
        }
    }

    suspend fun markEventSeen(id: String) { context.dataStore.edit { prefs -> val current = (prefs[KEY_SEEN_EVENTS] ?: "").split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList(); current.remove(id); current.add(id); prefs[KEY_SEEN_EVENTS] = current.takeLast(120).joinToString(",") } }

    suspend fun markEventsSeen(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = (prefs[KEY_SEEN_EVENTS] ?: "")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
            for (id in ids) {
                current.remove(id)
                current.add(id)
            }
            prefs[KEY_SEEN_EVENTS] = current.takeLast(120).joinToString(",")
        }
    }

    suspend fun dismissHeroAnnouncements(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = (prefs[KEY_HERO_DISMISSED_ANNS] ?: "")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
            for (id in ids) {
                current.remove(id)
                current.add(id)
            }
            prefs[KEY_HERO_DISMISSED_ANNS] = current.takeLast(120).joinToString(",")
        }
    }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = true }
    }

    suspend fun updateSyncCursor(version: Int, isoTime: String) {
        context.dataStore.edit {
            it[KEY_LAST_SYNC_VERSION] = version
            it[KEY_LAST_SYNC_TIME] = isoTime
        }
    }

    suspend fun saveWeatherJson(json: String) {
        context.dataStore.edit { it[KEY_WEATHER_CACHE] = json }
    }

    suspend fun saveHeroMoodsJson(json: String) {
        context.dataStore.edit { it[KEY_HERO_MOODS_CACHE] = json }
    }

    suspend fun resetSyncCursor() {
        context.dataStore.edit { it[KEY_LAST_SYNC_VERSION] = 0 }
    }
}
