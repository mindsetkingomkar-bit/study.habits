package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.DateUtils
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sankalpDataStore: DataStore<Preferences> by preferencesDataStore(name = "sankalp_prefs")

@JsonClass(generateAdapter = true)
data class UserPrefsSnapshot(
    val semesterJarCoins: Int = 0,
    val spendableWalletCoins: Int = 0,
    val dailyMissionTarget: Int = 5,
    val todayEarnedMissionCoins: Int = 0,
    val missionBonusAwardedDateKey: String = "",
    val todayDateKey: String = DateUtils.todayKey(),
    val currentRankIndex: Int = 0,
    val activeBoosterUntilMillis: Long = 0L,
    val lastBoosterUsedWeekKey: String = "",
    val streakShieldCount: Int = 0,
    val presidentialVetoAvailable: Boolean = false,
    val noConfidenceWarnings: Int = 0,
    val whitelistedApps: Set<String> = emptySet(),
    val appsScriptUrl: String = PreferencesRepository.DEFAULT_APPS_SCRIPT_URL,
    val lastSyncTimestamp: Long = 0L,
    val lastSyncStatus: String = "Not synced yet",
    val activePassPackage: String = "",
    val activePassExpiresAtMillis: Long = 0L,
    val totalDistractionMinutesBlocked: Int = 0,
    val pendingOathRankIndex: Int = -1,
    val pendingHonestyDialogDateKey: String = "",
    val onboardingDismissed: Boolean = false,
    val supremeGoldThemeUnlocked: Boolean = false,
    val habitBonusAwardedDateKey: String = "",
    val lateNightUsageAccumulatorDateKey: String = "",
    val lateNightUsageSeconds: Int = 0
)

data class LiveTimerState(
    val isRunning: Boolean = false,
    val mode: String = "STOPWATCH", // "STOPWATCH" or "TIMER"
    val elapsedSeconds: Long = 0L,
    val targetSeconds: Long = 25 * 60L,
    val currentBlockSeconds: Long = 0L,
    val continuousNoPauseSeconds: Long = 0L,
    val sessionCoinsEarned: Int = 0,
    val sessionStartTimeMillis: Long = 0L,
    val lastCoinBurstMillis: Long = 0L
)

class PreferencesRepository(private val context: Context) {

    companion object {
        const val DEFAULT_APPS_SCRIPT_URL =
            "https://script.google.com/macros/s/AKfycbxV07m6qlePt4M18QxlKcN9SHdC1LEmKGpcOkHfgDMQtgDU7ypwQGuavyCvrHkXZ45JPg/exec"

        private val KEY_SEMESTER_JAR = intPreferencesKey("semester_jar_coins")
        private val KEY_SPENDABLE_WALLET = intPreferencesKey("spendable_wallet_coins")
        private val KEY_DAILY_MISSION_TARGET = intPreferencesKey("daily_mission_target")
        private val KEY_TODAY_EARNED_MISSION = intPreferencesKey("today_earned_mission_coins")
        private val KEY_MISSION_BONUS_DATE = stringPreferencesKey("mission_bonus_awarded_date")
        private val KEY_TODAY_DATE = stringPreferencesKey("today_date_key")
        private val KEY_CURRENT_RANK = intPreferencesKey("current_rank_index")
        private val KEY_BOOSTER_UNTIL = longPreferencesKey("active_booster_until")
        private val KEY_BOOSTER_WEEK = stringPreferencesKey("last_booster_week_key")
        private val KEY_STREAK_SHIELD = intPreferencesKey("streak_shield_count")
        private val KEY_PRESIDENTIAL_VETO = booleanPreferencesKey("presidential_veto_available")
        private val KEY_NO_CONFIDENCE_WARNINGS = intPreferencesKey("no_confidence_warnings")
        private val KEY_WHITELISTED_APPS = stringSetPreferencesKey("whitelisted_apps")
        private val KEY_APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
        private val KEY_LAST_SYNC_TS = longPreferencesKey("last_sync_timestamp")
        private val KEY_LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        private val KEY_ACTIVE_PASS_PKG = stringPreferencesKey("active_pass_package")
        private val KEY_ACTIVE_PASS_EXPIRES = longPreferencesKey("active_pass_expires_at")
        private val KEY_DISTRACTION_BLOCKED_MINS = intPreferencesKey("total_distraction_minutes_blocked")
        private val KEY_PENDING_OATH_RANK = intPreferencesKey("pending_oath_rank_index")
        private val KEY_PENDING_HONESTY_DATE = stringPreferencesKey("pending_honesty_dialog_date")
        private val KEY_ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
        private val KEY_SUPREME_GOLD_UNLOCKED = booleanPreferencesKey("supreme_gold_theme_unlocked")
        private val KEY_HABIT_BONUS_DATE = stringPreferencesKey("habit_bonus_awarded_date")
        private val KEY_LATE_NIGHT_DATE = stringPreferencesKey("late_night_usage_date")
        private val KEY_LATE_NIGHT_SECS = intPreferencesKey("late_night_usage_secs")

        // Live Timer Keys
        private val KEY_TIMER_RUNNING = booleanPreferencesKey("timer_running")
        private val KEY_TIMER_MODE = stringPreferencesKey("timer_mode")
        private val KEY_TIMER_ELAPSED = longPreferencesKey("timer_elapsed_secs")
        private val KEY_TIMER_TARGET = longPreferencesKey("timer_target_secs")
        private val KEY_TIMER_BLOCK_SECS = longPreferencesKey("timer_block_secs")
        private val KEY_TIMER_NO_PAUSE_SECS = longPreferencesKey("timer_no_pause_secs")
        private val KEY_TIMER_SESSION_COINS = intPreferencesKey("timer_session_coins")
        private val KEY_TIMER_START_MILLIS = longPreferencesKey("timer_start_millis")
        private val KEY_TIMER_LAST_COIN_BURST = longPreferencesKey("timer_last_coin_burst")
    }

    val prefsFlow: Flow<UserPrefsSnapshot> = context.sankalpDataStore.data.map { p ->
        UserPrefsSnapshot(
            semesterJarCoins = p[KEY_SEMESTER_JAR] ?: 0,
            spendableWalletCoins = p[KEY_SPENDABLE_WALLET] ?: 0,
            dailyMissionTarget = p[KEY_DAILY_MISSION_TARGET] ?: 5,
            todayEarnedMissionCoins = p[KEY_TODAY_EARNED_MISSION] ?: 0,
            missionBonusAwardedDateKey = p[KEY_MISSION_BONUS_DATE] ?: "",
            todayDateKey = p[KEY_TODAY_DATE] ?: DateUtils.todayKey(),
            currentRankIndex = p[KEY_CURRENT_RANK] ?: 0,
            activeBoosterUntilMillis = p[KEY_BOOSTER_UNTIL] ?: 0L,
            lastBoosterUsedWeekKey = p[KEY_BOOSTER_WEEK] ?: "",
            streakShieldCount = p[KEY_STREAK_SHIELD] ?: 0,
            presidentialVetoAvailable = p[KEY_PRESIDENTIAL_VETO] ?: false,
            noConfidenceWarnings = p[KEY_NO_CONFIDENCE_WARNINGS] ?: 0,
            whitelistedApps = p[KEY_WHITELISTED_APPS] ?: emptySet(),
            appsScriptUrl = p[KEY_APPS_SCRIPT_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_APPS_SCRIPT_URL,
            lastSyncTimestamp = p[KEY_LAST_SYNC_TS] ?: 0L,
            lastSyncStatus = p[KEY_LAST_SYNC_STATUS] ?: "Ready to sync",
            activePassPackage = p[KEY_ACTIVE_PASS_PKG] ?: "",
            activePassExpiresAtMillis = p[KEY_ACTIVE_PASS_EXPIRES] ?: 0L,
            totalDistractionMinutesBlocked = p[KEY_DISTRACTION_BLOCKED_MINS] ?: 0,
            pendingOathRankIndex = p[KEY_PENDING_OATH_RANK] ?: -1,
            pendingHonestyDialogDateKey = p[KEY_PENDING_HONESTY_DATE] ?: "",
            onboardingDismissed = p[KEY_ONBOARDING_DISMISSED] ?: false,
            supremeGoldThemeUnlocked = p[KEY_SUPREME_GOLD_UNLOCKED] ?: false,
            habitBonusAwardedDateKey = p[KEY_HABIT_BONUS_DATE] ?: "",
            lateNightUsageAccumulatorDateKey = p[KEY_LATE_NIGHT_DATE] ?: "",
            lateNightUsageSeconds = p[KEY_LATE_NIGHT_SECS] ?: 0
        )
    }

    val timerFlow: Flow<LiveTimerState> = context.sankalpDataStore.data.map { p ->
        LiveTimerState(
            isRunning = p[KEY_TIMER_RUNNING] ?: false,
            mode = p[KEY_TIMER_MODE] ?: "STOPWATCH",
            elapsedSeconds = p[KEY_TIMER_ELAPSED] ?: 0L,
            targetSeconds = p[KEY_TIMER_TARGET] ?: (25 * 60L),
            currentBlockSeconds = p[KEY_TIMER_BLOCK_SECS] ?: 0L,
            continuousNoPauseSeconds = p[KEY_TIMER_NO_PAUSE_SECS] ?: 0L,
            sessionCoinsEarned = p[KEY_TIMER_SESSION_COINS] ?: 0,
            sessionStartTimeMillis = p[KEY_TIMER_START_MILLIS] ?: 0L,
            lastCoinBurstMillis = p[KEY_TIMER_LAST_COIN_BURST] ?: 0L
        )
    }

    suspend fun getSnapshot(): UserPrefsSnapshot = prefsFlow.first()

    suspend fun getTimerState(): LiveTimerState = timerFlow.first()

    suspend fun updatePrefs(transform: (UserPrefsSnapshot) -> UserPrefsSnapshot) {
        val current = getSnapshot()
        val updated = transform(current)
        writeSnapshot(updated)
    }

    suspend fun writeSnapshot(snapshot: UserPrefsSnapshot) {
        context.sankalpDataStore.edit { p ->
            p[KEY_SEMESTER_JAR] = snapshot.semesterJarCoins.coerceAtLeast(0)
            p[KEY_SPENDABLE_WALLET] = snapshot.spendableWalletCoins
            p[KEY_DAILY_MISSION_TARGET] = snapshot.dailyMissionTarget.coerceAtLeast(1)
            p[KEY_TODAY_EARNED_MISSION] = snapshot.todayEarnedMissionCoins.coerceAtLeast(0)
            p[KEY_MISSION_BONUS_DATE] = snapshot.missionBonusAwardedDateKey
            p[KEY_TODAY_DATE] = snapshot.todayDateKey
            p[KEY_CURRENT_RANK] = snapshot.currentRankIndex.coerceIn(0, 9)
            p[KEY_BOOSTER_UNTIL] = snapshot.activeBoosterUntilMillis
            p[KEY_BOOSTER_WEEK] = snapshot.lastBoosterUsedWeekKey
            p[KEY_STREAK_SHIELD] = snapshot.streakShieldCount.coerceAtLeast(0)
            p[KEY_PRESIDENTIAL_VETO] = snapshot.presidentialVetoAvailable
            p[KEY_NO_CONFIDENCE_WARNINGS] = snapshot.noConfidenceWarnings.coerceAtLeast(0)
            p[KEY_WHITELISTED_APPS] = snapshot.whitelistedApps
            p[KEY_APPS_SCRIPT_URL] = snapshot.appsScriptUrl.ifBlank { DEFAULT_APPS_SCRIPT_URL }
            p[KEY_LAST_SYNC_TS] = snapshot.lastSyncTimestamp
            p[KEY_LAST_SYNC_STATUS] = snapshot.lastSyncStatus
            p[KEY_ACTIVE_PASS_PKG] = snapshot.activePassPackage
            p[KEY_ACTIVE_PASS_EXPIRES] = snapshot.activePassExpiresAtMillis
            p[KEY_DISTRACTION_BLOCKED_MINS] = snapshot.totalDistractionMinutesBlocked.coerceAtLeast(0)
            p[KEY_PENDING_OATH_RANK] = snapshot.pendingOathRankIndex
            p[KEY_PENDING_HONESTY_DATE] = snapshot.pendingHonestyDialogDateKey
            p[KEY_ONBOARDING_DISMISSED] = snapshot.onboardingDismissed
            p[KEY_SUPREME_GOLD_UNLOCKED] = snapshot.supremeGoldThemeUnlocked
            p[KEY_HABIT_BONUS_DATE] = snapshot.habitBonusAwardedDateKey
            p[KEY_LATE_NIGHT_DATE] = snapshot.lateNightUsageAccumulatorDateKey
            p[KEY_LATE_NIGHT_SECS] = snapshot.lateNightUsageSeconds
        }
    }

    suspend fun updateTimerState(transform: (LiveTimerState) -> LiveTimerState) {
        val current = getTimerState()
        val updated = transform(current)
        context.sankalpDataStore.edit { p ->
            p[KEY_TIMER_RUNNING] = updated.isRunning
            p[KEY_TIMER_MODE] = updated.mode
            p[KEY_TIMER_ELAPSED] = updated.elapsedSeconds
            p[KEY_TIMER_TARGET] = updated.targetSeconds
            p[KEY_TIMER_BLOCK_SECS] = updated.currentBlockSeconds
            p[KEY_TIMER_NO_PAUSE_SECS] = updated.continuousNoPauseSeconds
            p[KEY_TIMER_SESSION_COINS] = updated.sessionCoinsEarned
            p[KEY_TIMER_START_MILLIS] = updated.sessionStartTimeMillis
            p[KEY_TIMER_LAST_COIN_BURST] = updated.lastCoinBurstMillis
        }
    }
}
