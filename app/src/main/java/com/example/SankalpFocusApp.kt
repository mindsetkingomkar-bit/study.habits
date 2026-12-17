package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.db.AppDatabase
import com.example.data.prefs.PreferencesRepository
import com.example.domain.FocusRepository
import com.example.sync.AppsScriptSyncManager
import com.example.worker.DailyDriveSyncWorker
import com.example.worker.DailyMaintenanceWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getInstance(context)
    val prefsRepository: PreferencesRepository = PreferencesRepository(context)
    val focusRepository: FocusRepository = FocusRepository(database.appDao(), prefsRepository)
    val syncManager: AppsScriptSyncManager = AppsScriptSyncManager(database.appDao(), prefsRepository)
}

class SankalpFocusApp : Application() {

    companion object {
        const val CHANNEL_TIMER = "study_timer_channel"
        const val CHANNEL_ALERTS = "sankalp_alerts_channel"
    }

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        appScope.launch {
            container.focusRepository.initializeDefaultsIfNeeded()
        }
        scheduleWorkers()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val timerChannel = NotificationChannel(
                CHANNEL_TIMER,
                getString(R.string.timer_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.timer_notification_channel_desc)
                setShowBadge(false)
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                getString(R.string.alerts_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.alerts_notification_channel_desc)
            }

            nm.createNotificationChannel(timerChannel)
            nm.createNotificationChannel(alertsChannel)
        }
    }

    private fun scheduleWorkers() {
        val wm = WorkManager.getInstance(this)

        val maintenanceWork = PeriodicWorkRequestBuilder<DailyMaintenanceWorker>(
            1, TimeUnit.HOURS
        ).build()
        wm.enqueueUniquePeriodicWork(
            "sankalp_daily_maintenance",
            ExistingPeriodicWorkPolicy.KEEP,
            maintenanceWork
        )

        val syncConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val syncWork = PeriodicWorkRequestBuilder<DailyDriveSyncWorker>(
            24, TimeUnit.HOURS
        ).setConstraints(syncConstraints).build()
        wm.enqueueUniquePeriodicWork(
            "sankalp_daily_drive_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncWork
        )
    }
}
