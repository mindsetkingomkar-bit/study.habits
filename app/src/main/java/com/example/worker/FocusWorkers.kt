package com.example.worker

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.SankalpFocusApp
import com.example.domain.DateUtils
import com.example.service.UsageStatsHelper

class DailyMaintenanceWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SankalpFocusApp ?: return Result.success()
        val repo = app.container.focusRepository
        repo.initializeDefaultsIfNeeded()

        // 1. Evaluate yesterday's midnight zero-study penalty (-3 Coins)
        val yesterday = DateUtils.yesterdayKey()
        repo.evaluateMidnightZeroStudyPenalty(yesterday)

        // 2. Check late-night screen usage (> 5 mins between 11:30 PM and 6:00 AM)
        if (DateUtils.isLateNightWindow() || UsageStatsHelper.getLateNightUsageSeconds(applicationContext) > 300L) {
            val lateSeconds = UsageStatsHelper.getLateNightUsageSeconds(applicationContext)
            if (lateSeconds > 300L) {
                repo.applyLateNightPenaltyIfNeeded()
            }
        }

        // 3. Trigger 9:30 PM Honesty Check-in prompt & notification
        if (DateUtils.isAfterHonestyCheckInTime()) {
            val today = DateUtils.todayKey()
            val beforeSnap = repo.prefs.getSnapshot()
            repo.triggerHonestyPromptForTodayIfNeeded()
            val afterSnap = repo.prefs.getSnapshot()
            if (afterSnap.pendingHonestyDialogDateKey == today && beforeSnap.pendingHonestyDialogDateKey != today) {
                postHonestyNotification(applicationContext)
            }
        }

        return Result.success()
    }

    private fun postHonestyNotification(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pending = PendingIntent.getActivity(
            context,
            202,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, SankalpFocusApp.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_sankalp)
            .setContentTitle("9:30 PM Honesty Check-in")
            .setContentText("Tap to log your evening integrity check-in for Sankalp Focus.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(2002, notification)
    }
}

class DailyDriveSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SankalpFocusApp ?: return Result.success()
        val result = app.container.syncManager.backupToDrive()
        return if (result.isSuccess) Result.success() else Result.retry()
    }
}
