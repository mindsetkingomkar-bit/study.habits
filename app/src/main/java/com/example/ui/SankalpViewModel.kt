package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SankalpFocusApp
import com.example.data.db.CoinTransactionEntity
import com.example.data.db.DailyHabitEntity
import com.example.data.db.DailyRecordEntity
import com.example.data.db.HiddenRankThresholdEntity
import com.example.data.db.OathHistoryEntity
import com.example.data.prefs.LiveTimerState
import com.example.data.prefs.UserPrefsSnapshot
import com.example.domain.DateUtils
import com.example.service.InstalledAppInfo
import com.example.service.PermissionStatus
import com.example.service.StudyTimerService
import com.example.service.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SankalpUiState(
    val prefs: UserPrefsSnapshot = UserPrefsSnapshot(),
    val timer: LiveTimerState = LiveTimerState(),
    val dailyRecords: List<DailyRecordEntity> = emptyList(),
    val habits: List<DailyHabitEntity> = emptyList(),
    val oathHistory: List<OathHistoryEntity> = emptyList(),
    val recentTransactions: List<CoinTransactionEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val permissionStatus: PermissionStatus = PermissionStatus(
        hasOverlay = false,
        hasUsageStats = false,
        hasAccessibility = false,
        hasDeviceAdmin = false,
        hasNotifications = false
    ),
    val isVeryCloseToPromotion: Boolean = false,
    val todayStudyMinutes: Int = 0,
    val todayCoinsEarned: Int = 0,
    val isSyncing: Boolean = false,
    val statusBanner: String? = null
)

class SankalpViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SankalpFocusApp
    private val repository = app.container.focusRepository
    private val syncManager = app.container.syncManager

    private val installedAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val permissionStatusFlow = MutableStateFlow(UsageStatsHelper.getPermissionStatus(app))
    private val isSyncingFlow = MutableStateFlow(false)
    private val statusBannerFlow = MutableStateFlow<String?>(null)

    private data class AuxiliaryState(
        val installedApps: List<InstalledAppInfo>,
        val permissionStatus: PermissionStatus,
        val isSyncing: Boolean,
        val statusBanner: String?
    )

    private val auxFlow = combine(
        installedAppsFlow,
        permissionStatusFlow,
        isSyncingFlow,
        statusBannerFlow
    ) { apps, perms, syncing, banner ->
        AuxiliaryState(apps, perms, syncing, banner)
    }

    private data class DbBundle(
        val records: List<DailyRecordEntity>,
        val habits: List<DailyHabitEntity>,
        val thresholds: List<HiddenRankThresholdEntity>,
        val oaths: List<OathHistoryEntity>,
        val transactions: List<CoinTransactionEntity>
    )

    private val dbFlow = combine(
        repository.dailyRecordsFlow,
        repository.habitsFlow,
        repository.thresholdsFlow,
        repository.oathHistoryFlow,
        repository.recentTransactionsFlow
    ) { records, habits, thresholds, oaths, transactions ->
        DbBundle(records, habits, thresholds, oaths, transactions)
    }

    val uiState: StateFlow<SankalpUiState> = combine(
        repository.prefsFlow,
        repository.timerFlow,
        dbFlow,
        auxFlow
    ) { prefs, timer, db, aux ->
        val today = DateUtils.todayKey()
        val todayRecord = db.records.firstOrNull { it.dateKey == today }
        val nextThreshold = db.thresholds
            .filter { it.rankIndex > prefs.currentRankIndex }
            .minByOrNull { it.rankIndex }
        val isVeryClose = nextThreshold != null &&
            (nextThreshold.requiredSemesterCoins - prefs.semesterJarCoins) in 1..3

        SankalpUiState(
            prefs = prefs,
            timer = timer,
            dailyRecords = db.records,
            habits = db.habits,
            oathHistory = db.oaths,
            recentTransactions = db.transactions,
            installedApps = aux.installedApps,
            permissionStatus = aux.permissionStatus,
            isVeryCloseToPromotion = isVeryClose,
            todayStudyMinutes = todayRecord?.studyMinutes ?: 0,
            todayCoinsEarned = todayRecord?.coinsEarned ?: 0,
            isSyncing = aux.isSyncing,
            statusBanner = aux.statusBanner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SankalpUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.initializeDefaultsIfNeeded()
            repository.triggerHonestyPromptForTodayIfNeeded()
            installedAppsFlow.value = UsageStatsHelper.getInstalledLaunchableApps(app)
        }
    }

    fun refreshPermissionsAndApps() {
        permissionStatusFlow.value = UsageStatsHelper.getPermissionStatus(app)
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureTodayState()
            repository.triggerHonestyPromptForTodayIfNeeded()
            if (installedAppsFlow.value.isEmpty()) {
                installedAppsFlow.value = UsageStatsHelper.getInstalledLaunchableApps(app)
            }
        }
    }

    fun startOrResumeTimer() {
        StudyTimerService.startOrResume(app)
    }

    fun pauseTimer() {
        StudyTimerService.sendAction(app, StudyTimerService.ACTION_PAUSE)
    }

    fun resetTimer() {
        StudyTimerService.sendAction(app, StudyTimerService.ACTION_RESET)
    }

    fun toggleTimerMode() {
        StudyTimerService.sendAction(app, StudyTimerService.ACTION_TOGGLE_MODE)
    }

    fun setTimerTargetMinutes(minutes: Int) {
        StudyTimerService.sendAction(app, StudyTimerService.ACTION_SET_TARGET, targetMinutes = minutes)
    }

    fun incrementDailyMissionTarget() {
        viewModelScope.launch { repository.incrementDailyMissionTarget() }
    }

    fun toggleHabit(habitId: Long) {
        viewModelScope.launch { repository.toggleHabitCompletion(habitId) }
    }

    fun addHabit(title: String) {
        viewModelScope.launch { repository.addCustomHabit(title) }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch { repository.deleteHabit(habitId) }
    }

    fun activatePmBooster() {
        viewModelScope.launch {
            val activated = repository.activatePmTwoXBooster()
            statusBannerFlow.value = if (activated) {
                "PM 2x Coin Hour Booster activated for 60 minutes!"
            } else {
                "Weekly 2x Coin Hour Booster already used this week."
            }
        }
    }

    fun spendCoinForAppPass(packageName: String) {
        viewModelScope.launch {
            val ok = repository.spendCoinForAppPass(packageName)
            statusBannerFlow.value = if (ok) {
                if (packageName == com.example.domain.FocusRepository.PACKAGE_INSTAGRAM) {
                    "Instagram Pass unlocked for 5 minutes."
                } else {
                    "YouTube Pass unlocked for 10 minutes."
                }
            } else {
                "0 Coins available. Study 10 minutes to earn +1 Coin."
            }
        }
    }

    fun dismissPendingOath() {
        viewModelScope.launch { repository.dismissPendingOath() }
    }

    fun submitHonestyCheckIn(badHabitOccurred: Boolean) {
        viewModelScope.launch { repository.submitHonestyCheckIn(badHabitOccurred) }
    }

    fun openHonestyCheckInNow() {
        viewModelScope.launch {
            repository.prefs.updatePrefs {
                it.copy(pendingHonestyDialogDateKey = DateUtils.todayKey())
            }
        }
    }

    fun toggleWhitelistedApp(packageName: String) {
        viewModelScope.launch { repository.toggleWhitelistedApp(packageName) }
    }

    fun updateAppsScriptUrl(url: String) {
        viewModelScope.launch {
            repository.updateAppsScriptUrl(url)
            statusBannerFlow.value = "Apps Script Sync URL saved."
        }
    }

    fun backupToDriveNow() {
        if (isSyncingFlow.value) return
        viewModelScope.launch {
            isSyncingFlow.value = true
            val result = syncManager.backupToDrive()
            isSyncingFlow.value = false
            statusBannerFlow.value = result.fold(
                onSuccess = { "Backup saved to Google Drive." },
                onFailure = { "Backup failed: ${it.message ?: "Check network/URL"}" }
            )
        }
    }

    fun restoreFromDriveNow() {
        if (isSyncingFlow.value) return
        viewModelScope.launch {
            isSyncingFlow.value = true
            val result = syncManager.restoreFromDrive()
            isSyncingFlow.value = false
            statusBannerFlow.value = result.fold(
                onSuccess = { it },
                onFailure = { "Restore failed: ${it.message ?: "Check backup file"}" }
            )
        }
    }

    fun dismissOnboarding() {
        viewModelScope.launch { repository.markOnboardingDismissed() }
    }

    fun clearStatusBanner() {
        statusBannerFlow.value = null
    }
}
