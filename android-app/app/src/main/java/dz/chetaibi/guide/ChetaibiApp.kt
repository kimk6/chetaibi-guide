package dz.chetaibi.guide

import android.app.Application
import dz.chetaibi.guide.data.local.AppDatabase
import dz.chetaibi.guide.data.preferences.AppPreferences
import dz.chetaibi.guide.data.repository.ChetaibiRepository
import dz.chetaibi.guide.data.sync.ChetaibiNotificationHelper
import dz.chetaibi.guide.data.sync.SyncWorker

class ChetaibiApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var repository: ChetaibiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        preferences = AppPreferences(this)
        repository = ChetaibiRepository(database, preferences)
        ChetaibiNotificationHelper.ensureChannels(this)
        SyncWorker.schedulePeriodic(this)
    }
}
