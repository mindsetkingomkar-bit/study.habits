package com.example.service

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import java.util.Calendar

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class PermissionStatus(
    val hasOverlay: Boolean,
    val hasUsageStats: Boolean,
    val hasAccessibility: Boolean,
    val hasDeviceAdmin: Boolean,
    val hasNotifications: Boolean
) {
    val allCoreGranted: Boolean
        get() = hasOverlay && hasUsageStats && hasAccessibility && hasDeviceAdmin
}

object UsageStatsHelper {

    fun getPermissionStatus(context: Context): PermissionStatus {
        return PermissionStatus(
            hasOverlay = hasOverlayPermission(context),
            hasUsageStats = hasUsageStatsPermission(context),
            hasAccessibility = isAccessibilityEnabled(context),
            hasDeviceAdmin = isDeviceAdminActive(context),
            hasNotifications = hasNotificationPermission(context)
        )
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val expectedComponent = ComponentName(context, AppBlockerAccessibilityService::class.java)
        return enabledServices.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
            serviceInfo.packageName == expectedComponent.packageName &&
                serviceInfo.name == expectedComponent.className
        }
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(context, BlockerDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(admin)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openUsageStatsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openDeviceAdminPrompt(context: Context) {
        val admin = ComponentName(context, BlockerDeviceAdminReceiver::class.java)
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Protects Sankalp Focus from impulsive uninstallation during locked study sessions."
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Calculates total active screen usage milliseconds between 11:30 PM yesterday and 6:00 AM today
     * (or current late-night window) using UsageEvents.
     */
    fun getLateNightUsageSeconds(context: Context, nowMillis: Long = System.currentTimeMillis()): Long {
        if (!hasUsageStatsPermission(context)) return 0L
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0L

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)

        val windowStart = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            if (hour < 12) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val windowEnd = Calendar.getInstance().apply {
            timeInMillis = windowStart
            add(Calendar.HOUR_OF_DAY, 6)
            add(Calendar.MINUTE, 30) // 23:30 + 6h30m = 06:00
        }.timeInMillis.coerceAtMost(nowMillis)

        if (windowEnd <= windowStart) return 0L

        val events = usm.queryEvents(windowStart, windowEnd)
        val event = UsageEvents.Event()
        var totalMillis = 0L
        var activeStart = 0L
        var activePkg: String? = null

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            val isPaused = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_PAUSED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            }

            if (isResumed && event.packageName != context.packageName) {
                activeStart = event.timeStamp
                activePkg = event.packageName
            } else if (isPaused && event.packageName == activePkg && activeStart > 0L) {
                totalMillis += (event.timeStamp - activeStart).coerceAtLeast(0L)
                activeStart = 0L
                activePkg = null
            }
        }
        return totalMillis / 1000L
    }

    fun getInstalledLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        val selfPkg = context.packageName
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == selfPkg || pkg == "com.instagram.android") return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareByDescending<InstalledAppInfo> {
                    it.packageName == "com.google.android.youtube" ||
                        it.label.contains("PDF", ignoreCase = true) ||
                        it.label.contains("Note", ignoreCase = true) ||
                        it.label.contains("Drive", ignoreCase = true) ||
                        it.label.contains("Docs", ignoreCase = true)
                }.thenBy { it.label.lowercase() }
            )
    }
}
