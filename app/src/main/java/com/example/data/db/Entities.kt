package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val coinsEarned: Int,
    val mode: String, // "STOPWATCH" or "TIMER"
    val wasZeroPauseCombo: Boolean
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "coin_transactions")
data class CoinTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val dateKey: String,
    val amount: Int,
    val walletType: String, // "BOTH", "SPENDABLE", "SEMESTER"
    val category: String,
    val description: String
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey val dateKey: String,
    val studyMinutes: Int = 0,
    val coinsEarned: Int = 0,
    val distractionBlockedCount: Int = 0,
    val instagramCoinsSpent: Int = 0,
    val youtubeCoinsSpent: Int = 0,
    val honestyCheckedIn: Boolean = false,
    val badHabitReported: Boolean = false,
    val lateNightPenaltyApplied: Boolean = false,
    val zeroStudyPenaltyApplied: Boolean = false
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "daily_habits")
data class DailyHabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val isCompletedToday: Boolean = false,
    val lastCompletedDateKey: String = "",
    val streakCount: Int = 0
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "hidden_rank_thresholds")
data class HiddenRankThresholdEntity(
    @PrimaryKey val rankIndex: Int,
    val rankTitle: String,
    val requiredSemesterCoins: Int
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "oath_history")
data class OathHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rankIndex: Int,
    val rankTitle: String,
    val achievedAtMillis: Long,
    val semesterCoinsAtOath: Int,
    val perkDescription: String
)
