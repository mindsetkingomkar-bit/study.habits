package com.example.domain

import com.example.data.db.AppDao
import com.example.data.db.CoinTransactionEntity
import com.example.data.db.DailyHabitEntity
import com.example.data.db.DailyRecordEntity
import com.example.data.db.HiddenRankThresholdEntity
import com.example.data.db.OathHistoryEntity
import com.example.data.db.StudySessionEntity
import com.example.data.prefs.LiveTimerState
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.UserPrefsSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FocusRepository(
    private val dao: AppDao,
    val prefs: PreferencesRepository
) {
    companion object {
        const val PACKAGE_INSTAGRAM = "com.instagram.android"
        const val PACKAGE_YOUTUBE = "com.google.android.youtube"
        const val COIN_INTERVAL_SECONDS = 600L // 10 minutes = 600s
        const val ZERO_PAUSE_COMBO_SECONDS = 1800L // 30 minutes = 1800s
    }

    private val mutex = Mutex()

    val prefsFlow: Flow<UserPrefsSnapshot> = prefs.prefsFlow
    val timerFlow: Flow<LiveTimerState> = prefs.timerFlow
    val dailyRecordsFlow: Flow<List<DailyRecordEntity>> = dao.observeAllDailyRecords()
    val habitsFlow: Flow<List<DailyHabitEntity>> = dao.observeAllHabits()
    val thresholdsFlow: Flow<List<HiddenRankThresholdEntity>> = dao.observeThresholds()
    val oathHistoryFlow: Flow<List<OathHistoryEntity>> = dao.observeOathHistory()
    val recentTransactionsFlow: Flow<List<CoinTransactionEntity>> = dao.observeRecentTransactions()
    val allSessionsFlow: Flow<List<StudySessionEntity>> = dao.observeAllSessions()

    suspend fun initializeDefaultsIfNeeded() = mutex.withLock {
        val existingThresholds = dao.getThresholdsOnce()
        if (existingThresholds.isEmpty()) {
            val generated = PoliticalRank.generateHiddenThresholds()
            dao.insertThresholds(generated)
        }
        val existingHabits = dao.getAllHabitsOnce()
        if (existingHabits.isEmpty()) {
            val today = DateUtils.todayKey()
            dao.insertHabits(
                listOf(
                    DailyHabitEntity(title = "Morning Revision / Flashcards", lastCompletedDateKey = today),
                    DailyHabitEntity(title = "Hydration & Desk Setup", lastCompletedDateKey = today),
                    DailyHabitEntity(title = "Zero Reels Before Study", lastCompletedDateKey = today)
                )
            )
        }
        val existingOaths = dao.getOathHistoryOnce()
        if (existingOaths.isEmpty()) {
            dao.insertOath(
                OathHistoryEntity(
                    rankIndex = 0,
                    rankTitle = PoliticalRank.CADET.title,
                    achievedAtMillis = System.currentTimeMillis(),
                    semesterCoinsAtOath = 0,
                    perkDescription = PoliticalRank.CADET.ministryPerkDescription
                )
            )
        }
        ensureTodayStateLocked()
    }

    suspend fun ensureTodayState() = mutex.withLock {
        ensureTodayStateLocked()
    }

    private suspend fun ensureTodayStateLocked() {
        val today = DateUtils.todayKey()
        val snap = prefs.getSnapshot()
        if (snap.todayDateKey != today) {
            // Roll over to new day
            prefs.updatePrefs {
                it.copy(
                    todayDateKey = today,
                    todayEarnedMissionCoins = 0
                )
            }
            val habits = dao.getAllHabitsOnce()
            val yesterday = DateUtils.yesterdayKey()
            habits.forEach { habit ->
                if (habit.isCompletedToday && habit.lastCompletedDateKey != today) {
                    dao.updateHabit(
                        habit.copy(
                            isCompletedToday = false,
                            streakCount = if (habit.lastCompletedDateKey == yesterday) habit.streakCount else 0
                        )
                    )
                } else if (!habit.isCompletedToday && habit.lastCompletedDateKey != yesterday && habit.lastCompletedDateKey != today) {
                    dao.updateHabit(habit.copy(streakCount = 0))
                }
            }
        }
        if (dao.getDailyRecordOnce(today) == null) {
            dao.upsertDailyRecord(DailyRecordEntity(dateKey = today))
        }
    }

    /**
     * Called when 10 minutes of active study complete.
     * Awards 1 Coin (or 2 Coins if PM 2x Booster is active) to BOTH Semester Jar and Spendable Wallet.
     * Also checks Box A completion bonus (+1 Coin) and 30-min zero-pause combo (+1 Coin).
     */
    suspend fun awardTenMinuteStudyCoin(wasZeroPauseCombo: Boolean): Int = mutex.withLock {
        ensureTodayStateLocked()
        val now = System.currentTimeMillis()
        val today = DateUtils.todayKey(now)
        val snap = prefs.getSnapshot()

        val isBoosterActive = snap.activeBoosterUntilMillis > now
        val baseCoin = if (isBoosterActive) 2 else 1

        var totalAwarded = baseCoin
        val newTodayMissionCoins = snap.todayEarnedMissionCoins + baseCoin
        var newMissionBonusDate = snap.missionBonusAwardedDateKey

        // Box A completion bonus: completing all dailyMissionTarget coins awards +1 Bonus Coin
        val reachedMissionBonus =
            newTodayMissionCoins >= snap.dailyMissionTarget &&
                snap.missionBonusAwardedDateKey != today
        if (reachedMissionBonus) {
            totalAwarded += 1
            newMissionBonusDate = today
        }

        // 30 continuous minutes without pausing awards +1 Zero-Pause Combo Coin
        if (wasZeroPauseCombo) {
            totalAwarded += 1
        }

        val newSemesterJar = snap.semesterJarCoins + totalAwarded
        val newSpendable = snap.spendableWalletCoins + totalAwarded

        prefs.updatePrefs {
            it.copy(
                semesterJarCoins = newSemesterJar,
                spendableWalletCoins = newSpendable,
                todayEarnedMissionCoins = newTodayMissionCoins,
                missionBonusAwardedDateKey = newMissionBonusDate,
                noConfidenceWarnings = 0 // Studying clears No-Confidence streak warnings
            )
        }

        // Record transactions
        dao.insertTransaction(
            CoinTransactionEntity(
                timestamp = now,
                dateKey = today,
                amount = baseCoin,
                walletType = "BOTH",
                category = if (isBoosterActive) "BOOSTER" else "STUDY",
                description = if (isBoosterActive) "10m Study (2x PM Booster)" else "10m Deep Study Block"
            )
        )
        if (reachedMissionBonus) {
            dao.insertTransaction(
                CoinTransactionEntity(
                    timestamp = now + 1,
                    dateKey = today,
                    amount = 1,
                    walletType = "BOTH",
                    category = "MISSION_BONUS",
                    description = "Box A Mission Complete Bonus"
                )
            )
        }
        if (wasZeroPauseCombo) {
            dao.insertTransaction(
                CoinTransactionEntity(
                    timestamp = now + 2,
                    dateKey = today,
                    amount = 1,
                    walletType = "BOTH",
                    category = "COMBO_BONUS",
                    description = "30m Zero-Pause Combo Bonus"
                )
            )
        }

        val currentRecord = dao.getDailyRecordOnce(today) ?: DailyRecordEntity(dateKey = today)
        dao.upsertDailyRecord(
            currentRecord.copy(
                studyMinutes = currentRecord.studyMinutes + 10,
                coinsEarned = currentRecord.coinsEarned + totalAwarded
            )
        )

        checkRankPromotionLocked(newSemesterJar, now)
        totalAwarded
    }

    suspend fun recordCompletedStudySession(
        startTimeMillis: Long,
        endTimeMillis: Long,
        durationSeconds: Long,
        coinsEarned: Int,
        mode: String,
        wasZeroPauseCombo: Boolean
    ) = mutex.withLock {
        if (durationSeconds < 5L) return@withLock
        val today = DateUtils.todayKey(endTimeMillis)
        dao.insertSession(
            StudySessionEntity(
                dateKey = today,
                startTimeMillis = startTimeMillis,
                endTimeMillis = endTimeMillis,
                durationSeconds = durationSeconds,
                coinsEarned = coinsEarned,
                mode = mode,
                wasZeroPauseCombo = wasZeroPauseCombo
            )
        )
        // Add remaining partial study minutes if duration was under 10 mins or had leftover mins
        val recordedBlockMinutes = coinsEarned * 10
        val actualMinutes = (durationSeconds / 60L).toInt()
        val extraMinutes = (actualMinutes - recordedBlockMinutes).coerceAtLeast(0)
        if (extraMinutes > 0) {
            val rec = dao.getDailyRecordOnce(today) ?: DailyRecordEntity(dateKey = today)
            dao.upsertDailyRecord(rec.copy(studyMinutes = rec.studyMinutes + extraMinutes))
        }
    }

    private suspend fun checkRankPromotionLocked(newSemesterJar: Int, nowMillis: Long) {
        val snap = prefs.getSnapshot()
        val thresholds = dao.getThresholdsOnce().sortedBy { it.rankIndex }
        var targetRank = snap.currentRankIndex
        for (threshold in thresholds) {
            if (threshold.rankIndex > targetRank && newSemesterJar >= threshold.requiredSemesterCoins) {
                targetRank = threshold.rankIndex
            }
        }
        if (targetRank > snap.currentRankIndex) {
            var updatedShields = snap.streakShieldCount
            var updatedVeto = snap.presidentialVetoAvailable
            var supremeUnlocked = snap.supremeGoldThemeUnlocked

            for (rIdx in (snap.currentRankIndex + 1)..targetRank) {
                val rank = PoliticalRank.fromIndex(rIdx)
                if (rank == PoliticalRank.DEFENCE_MINISTER) {
                    updatedShields += 1
                }
                if (rank == PoliticalRank.PRESIDENT) {
                    updatedVeto = true
                }
                if (rank == PoliticalRank.SUPREME_LEADER) {
                    supremeUnlocked = true
                }
                dao.insertOath(
                    OathHistoryEntity(
                        rankIndex = rIdx,
                        rankTitle = rank.title,
                        achievedAtMillis = nowMillis,
                        semesterCoinsAtOath = newSemesterJar,
                        perkDescription = rank.ministryPerkDescription
                    )
                )
            }

            prefs.updatePrefs {
                it.copy(
                    currentRankIndex = targetRank,
                    pendingOathRankIndex = targetRank,
                    streakShieldCount = updatedShields,
                    presidentialVetoAvailable = updatedVeto,
                    supremeGoldThemeUnlocked = supremeUnlocked
                )
            }
        }
    }

    /**
     * Spend 1 Coin from Spendable Wallet for Instagram (5m) or YouTube (10m).
     * Returns true if pass activated.
     */
    suspend fun spendCoinForAppPass(packageName: String): Boolean = mutex.withLock {
        ensureTodayStateLocked()
        val snap = prefs.getSnapshot()
        if (snap.spendableWalletCoins <= 0) return@withLock false

        val durationMinutes = when (packageName) {
            PACKAGE_INSTAGRAM -> 5
            PACKAGE_YOUTUBE -> 10
            else -> return@withLock false
        }
        val now = System.currentTimeMillis()
        val expiresAt = now + durationMinutes * 60_000L
        val today = DateUtils.todayKey(now)

        prefs.updatePrefs {
            it.copy(
                spendableWalletCoins = it.spendableWalletCoins - 1,
                activePassPackage = packageName,
                activePassExpiresAtMillis = expiresAt
            )
        }

        val isInsta = packageName == PACKAGE_INSTAGRAM
        dao.insertTransaction(
            CoinTransactionEntity(
                timestamp = now,
                dateKey = today,
                amount = -1,
                walletType = "SPENDABLE",
                category = if (isInsta) "INSTAGRAM_PASS" else "YOUTUBE_PASS",
                description = if (isInsta) "Instagram Pass (5 mins)" else "YouTube Pass (10 mins)"
            )
        )
        val rec = dao.getDailyRecordOnce(today) ?: DailyRecordEntity(dateKey = today)
        dao.upsertDailyRecord(
            rec.copy(
                instagramCoinsSpent = rec.instagramCoinsSpent + if (isInsta) 1 else 0,
                youtubeCoinsSpent = rec.youtubeCoinsSpent + if (!isInsta) 1 else 0
            )
        )
        true
    }

    suspend fun clearExpiredPass() = mutex.withLock {
        prefs.updatePrefs {
            it.copy(activePassPackage = "", activePassExpiresAtMillis = 0L)
        }
    }

    suspend fun recordBlockedAttempt(estimatedSavedMinutes: Int = 5) = mutex.withLock {
        ensureTodayStateLocked()
        val today = DateUtils.todayKey()
        prefs.updatePrefs {
            it.copy(totalDistractionMinutesBlocked = it.totalDistractionMinutesBlocked + estimatedSavedMinutes)
        }
        val rec = dao.getDailyRecordOnce(today) ?: DailyRecordEntity(dateKey = today)
        dao.upsertDailyRecord(rec.copy(distractionBlockedCount = rec.distractionBlockedCount + 1))
    }

    suspend fun toggleHabitCompletion(habitId: Long) = mutex.withLock {
        ensureTodayStateLocked()
        val today = DateUtils.todayKey()
        val habits = dao.getAllHabitsOnce()
        val target = habits.firstOrNull { it.id == habitId } ?: return@withLock
        val newCompleted = !target.isCompletedToday
        val updated = target.copy(
            isCompletedToday = newCompleted,
            lastCompletedDateKey = if (newCompleted) today else target.lastCompletedDateKey,
            streakCount = if (newCompleted) target.streakCount + 1 else (target.streakCount - 1).coerceAtLeast(0)
        )
        dao.updateHabit(updated)

        // Home Minister perk: +1 Bonus Coin on completing all non-study daily habits today
        val snap = prefs.getSnapshot()
        if (newCompleted &&
            snap.currentRankIndex >= PoliticalRank.HOME_MINISTER.index &&
            snap.habitBonusAwardedDateKey != today
        ) {
            val refreshedHabits = dao.getAllHabitsOnce()
            if (refreshedHabits.isNotEmpty() && refreshedHabits.all { it.isCompletedToday }) {
                val now = System.currentTimeMillis()
                val newSem = snap.semesterJarCoins + 1
                prefs.updatePrefs {
                    it.copy(
                        semesterJarCoins = newSem,
                        spendableWalletCoins = it.spendableWalletCoins + 1,
                        habitBonusAwardedDateKey = today
                    )
                }
                dao.insertTransaction(
                    CoinTransactionEntity(
                        timestamp = now,
                        dateKey = today,
                        amount = 1,
                        walletType = "BOTH",
                        category = "HABIT_BONUS",
                        description = "Home Minister Perk: Daily Habits Complete"
                    )
                )
                val rec = dao.getDailyRecordOnce(today) ?: DailyRecordEntity(dateKey = today)
                dao.upsertDailyRecord(rec.copy(coinsEarned = rec.coinsEarned + 1))
                checkRankPromotionLocked(newSem, now)
            }
        }
    }

    suspend fun addCustomHabit(title: String) = mutex.withLock {
        val clean = title.trim()
        if (clean.isEmpty()) return@withLock
        dao.insertHabit(
            DailyHabitEntity(
                title = clean,
                isCompletedToday = false,
                lastCompletedDateKey = DateUtils.todayKey(),
                streakCount = 0
            )
        )
    }

    suspend fun deleteHabit(id: Long) = mutex.withLock {
        dao.deleteHabitById(id)
    }

    suspend fun incrementDailyMissionTarget() = mutex.withLock {
        prefs.updatePrefs { it.copy(dailyMissionTarget = (it.dailyMissionTarget + 1).coerceAtMost(20)) }
    }

    suspend fun activatePmTwoXBooster(): Boolean = mutex.withLock {
        val now = System.currentTimeMillis()
        val week = DateUtils.weekKey(now)
        val snap = prefs.getSnapshot()
        if (snap.currentRankIndex < PoliticalRank.PM.index) return@withLock false
        if (snap.lastBoosterUsedWeekKey == week) return@withLock false

        prefs.updatePrefs {
            it.copy(
                activeBoosterUntilMillis = now + 60 * 60_000L, // 1 full hour
                lastBoosterUsedWeekKey = week
            )
        }
        true
    }

    suspend fun submitHonestyCheckIn(badHabitOccurred: Boolean) = mutex.withLock {
        ensureTodayStateLocked()
        val now = System.currentTimeMillis()
        val today = DateUtils.todayKey(now)
        val rec = dao.getDailyRecordOnce(today) ?: DailyRecordEntity(dateKey = today)
        if (rec.honestyCheckedIn) {
            prefs.updatePrefs { it.copy(pendingHonestyDialogDateKey = "") }
            return@withLock
        }

        if (badHabitOccurred) {
            prefs.updatePrefs {
                it.copy(
                    spendableWalletCoins = it.spendableWalletCoins - 2,
                    pendingHonestyDialogDateKey = ""
                )
            }
            dao.insertTransaction(
                CoinTransactionEntity(
                    timestamp = now,
                    dateKey = today,
                    amount = -2,
                    walletType = "SPENDABLE",
                    category = "HONESTY_PENALTY",
                    description = "9:30 PM Honesty Check-in Penalty"
                )
            )
            checkDebtNoConfidenceLocked()
        } else {
            prefs.updatePrefs { it.copy(pendingHonestyDialogDateKey = "") }
        }
        dao.upsertDailyRecord(
            rec.copy(
                honestyCheckedIn = true,
                badHabitReported = badHabitOccurred
            )
        )
    }

    suspend fun applyLateNightPenaltyIfNeeded() = mutex.withLock {
        val now = System.currentTimeMillis()
        val today = DateUtils.todayKey(now)
        val rec = dao.getDailyRecordOnce(today) ?: DailyRecordEntity(dateKey = today)
        if (rec.lateNightPenaltyApplied) return@withLock

        prefs.updatePrefs {
            it.copy(spendableWalletCoins = it.spendableWalletCoins - 2)
        }
        dao.insertTransaction(
            CoinTransactionEntity(
                timestamp = now,
                dateKey = today,
                amount = -2,
                walletType = "SPENDABLE",
                category = "LATE_NIGHT_PENALTY",
                description = "Late-Night Screen Use (>5m, 11:30 PM–6:00 AM)"
            )
        )
        dao.upsertDailyRecord(rec.copy(lateNightPenaltyApplied = true))
        checkDebtNoConfidenceLocked()
    }

    suspend fun evaluateMidnightZeroStudyPenalty(targetDateKey: String) = mutex.withLock {
        val rec = dao.getDailyRecordOnce(targetDateKey) ?: DailyRecordEntity(dateKey = targetDateKey)
        if (rec.zeroStudyPenaltyApplied) return@withLock
        if (rec.coinsEarned > 0) {
            prefs.updatePrefs { it.copy(noConfidenceWarnings = 0) }
            return@withLock
        }

        val now = System.currentTimeMillis()
        prefs.updatePrefs {
            it.copy(
                spendableWalletCoins = it.spendableWalletCoins - 3,
                noConfidenceWarnings = it.noConfidenceWarnings + 1
            )
        }
        dao.insertTransaction(
            CoinTransactionEntity(
                timestamp = now,
                dateKey = targetDateKey,
                amount = -3,
                walletType = "SPENDABLE",
                category = "ZERO_STUDY_PENALTY",
                description = "Zero-Study Day Midnight Penalty ($targetDateKey)"
            )
        )
        dao.upsertDailyRecord(rec.copy(zeroStudyPenaltyApplied = true))
        checkNoConfidenceMotionDemotionLocked()
    }

    private suspend fun checkDebtNoConfidenceLocked() {
        val snap = prefs.getSnapshot()
        if (snap.spendableWalletCoins <= -10) {
            checkNoConfidenceMotionDemotionLocked(forceDemotionIfTriggered = true)
        }
    }

    private suspend fun checkNoConfidenceMotionDemotionLocked(forceDemotionIfTriggered: Boolean = false) {
        val snap = prefs.getSnapshot()
        val shouldDemote = snap.noConfidenceWarnings >= 3 || (forceDemotionIfTriggered && snap.spendableWalletCoins <= -10)
        if (!shouldDemote || snap.currentRankIndex <= 0) return

        // Check Presidential Veto first, then Defence Minister Streak Shield
        if (snap.presidentialVetoAvailable) {
            prefs.updatePrefs {
                it.copy(
                    presidentialVetoAvailable = false,
                    noConfidenceWarnings = 0
                )
            }
            return
        }
        if (snap.streakShieldCount > 0) {
            prefs.updatePrefs {
                it.copy(
                    streakShieldCount = it.streakShieldCount - 1,
                    noConfidenceWarnings = 0
                )
            }
            return
        }

        val demotedRank = (snap.currentRankIndex - 1).coerceAtLeast(0)
        prefs.updatePrefs {
            it.copy(
                currentRankIndex = demotedRank,
                noConfidenceWarnings = 0
            )
        }
    }

    suspend fun dismissPendingOath() = mutex.withLock {
        prefs.updatePrefs { it.copy(pendingOathRankIndex = -1) }
    }

    suspend fun toggleWhitelistedApp(packageName: String) = mutex.withLock {
        prefs.updatePrefs { snap ->
            val updated = snap.whitelistedApps.toMutableSet()
            if (updated.contains(packageName)) updated.remove(packageName) else updated.add(packageName)
            snap.copy(whitelistedApps = updated)
        }
    }

    suspend fun updateAppsScriptUrl(url: String) = mutex.withLock {
        prefs.updatePrefs { it.copy(appsScriptUrl = url.trim().ifBlank { PreferencesRepository.DEFAULT_APPS_SCRIPT_URL }) }
    }

    suspend fun markOnboardingDismissed() = mutex.withLock {
        prefs.updatePrefs { it.copy(onboardingDismissed = true) }
    }

    suspend fun triggerHonestyPromptForTodayIfNeeded() = mutex.withLock {
        val today = DateUtils.todayKey()
        if (!DateUtils.isAfterHonestyCheckInTime()) return@withLock
        val rec = dao.getDailyRecordOnce(today)
        if (rec?.honestyCheckedIn != true) {
            prefs.updatePrefs { it.copy(pendingHonestyDialogDateKey = today) }
        }
    }
}
