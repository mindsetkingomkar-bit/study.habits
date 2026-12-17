package com.example.sync

import com.example.data.db.CoinTransactionEntity
import com.example.data.db.DailyHabitEntity
import com.example.data.db.DailyRecordEntity
import com.example.data.db.HiddenRankThresholdEntity
import com.example.data.db.OathHistoryEntity
import com.example.data.db.StudySessionEntity
import com.example.data.prefs.UserPrefsSnapshot
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val version: Int = 1,
    val fileName: String = "habit_focus_backup.json",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val prefs: UserPrefsSnapshot,
    val sessions: List<StudySessionEntity>,
    val transactions: List<CoinTransactionEntity>,
    val dailyRecords: List<DailyRecordEntity>,
    val habits: List<DailyHabitEntity>,
    val thresholds: List<HiddenRankThresholdEntity>,
    val oaths: List<OathHistoryEntity>
)
