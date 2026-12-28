package dz.chetaibi.guide.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dz.chetaibi.guide.ChetaibiApp
import dz.chetaibi.guide.data.repository.SyncResult
import java.util.concurrent.TimeUnit

class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as ChetaibiApp
        val syncResult = app.repository.syncWithServer()
        val weather = app.repository.fetchLiveWeather()
        return when (syncResult) {
            is SyncResult.Success -> {
                ChetaibiNotificationHelper.checkAndNotifyNewItems(
                    context = applicationContext,
                    db = app.database,
                    prefs = app.preferences,
                    weather = weather,
                )
                Result.success()
            }
            is SyncResult.OfflineError -> Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_NAME = "chetaibi_periodic_sync"
        private const val IMMEDIATE_NAME = "chetaibi_immediate_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                req,
            )
        }

        fun triggerWhenConnected(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_NAME,
                ExistingWorkPolicy.REPLACE,
                req,
            )
        }
    }
}
