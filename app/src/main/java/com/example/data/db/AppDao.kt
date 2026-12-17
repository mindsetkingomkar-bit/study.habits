package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // Study Sessions
    @Query("SELECT * FROM study_sessions ORDER BY startTimeMillis DESC")
    fun observeAllSessions(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions ORDER BY startTimeMillis DESC")
    suspend fun getAllSessionsOnce(): List<StudySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: StudySessionEntity): Long

    // Coin Transactions
    @Query("SELECT * FROM coin_transactions ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentTransactions(): Flow<List<CoinTransactionEntity>>

    @Query("SELECT * FROM coin_transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsOnce(): List<CoinTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: CoinTransactionEntity): Long

    // Daily Records
    @Query("SELECT * FROM daily_records ORDER BY dateKey DESC")
    fun observeAllDailyRecords(): Flow<List<DailyRecordEntity>>

    @Query("SELECT * FROM daily_records ORDER BY dateKey DESC")
    suspend fun getAllDailyRecordsOnce(): List<DailyRecordEntity>

    @Query("SELECT * FROM daily_records WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyRecord(dateKey: String): Flow<DailyRecordEntity?>

    @Query("SELECT * FROM daily_records WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyRecordOnce(dateKey: String): DailyRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyRecord(record: DailyRecordEntity)

    // Daily Habits
    @Query("SELECT * FROM daily_habits ORDER BY id ASC")
    fun observeAllHabits(): Flow<List<DailyHabitEntity>>

    @Query("SELECT * FROM daily_habits ORDER BY id ASC")
    suspend fun getAllHabitsOnce(): List<DailyHabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: DailyHabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<DailyHabitEntity>)

    @Update
    suspend fun updateHabit(habit: DailyHabitEntity)

    @Query("DELETE FROM daily_habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    // Hidden Rank Thresholds
    @Query("SELECT * FROM hidden_rank_thresholds ORDER BY rankIndex ASC")
    fun observeThresholds(): Flow<List<HiddenRankThresholdEntity>>

    @Query("SELECT * FROM hidden_rank_thresholds ORDER BY rankIndex ASC")
    suspend fun getThresholdsOnce(): List<HiddenRankThresholdEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThresholds(thresholds: List<HiddenRankThresholdEntity>)

    // Oath History
    @Query("SELECT * FROM oath_history ORDER BY achievedAtMillis DESC")
    fun observeOathHistory(): Flow<List<OathHistoryEntity>>

    @Query("SELECT * FROM oath_history ORDER BY achievedAtMillis DESC")
    suspend fun getOathHistoryOnce(): List<OathHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOath(oath: OathHistoryEntity): Long

    // Transactional Restore from Drive Backup
    @Query("DELETE FROM study_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM coin_transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM daily_records")
    suspend fun clearDailyRecords()

    @Query("DELETE FROM daily_habits")
    suspend fun clearHabits()

    @Query("DELETE FROM hidden_rank_thresholds")
    suspend fun clearThresholds()

    @Query("DELETE FROM oath_history")
    suspend fun clearOathHistory()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(items: List<StudySessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(items: List<CoinTransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyRecords(items: List<DailyRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOaths(items: List<OathHistoryEntity>)

    @Transaction
    suspend fun restoreAllData(
        sessions: List<StudySessionEntity>,
        transactions: List<CoinTransactionEntity>,
        dailyRecords: List<DailyRecordEntity>,
        habits: List<DailyHabitEntity>,
        thresholds: List<HiddenRankThresholdEntity>,
        oaths: List<OathHistoryEntity>
    ) {
        clearSessions()
        clearTransactions()
        clearDailyRecords()
        clearHabits()
        clearThresholds()
        clearOathHistory()

        if (sessions.isNotEmpty()) insertSessions(sessions)
        if (transactions.isNotEmpty()) insertTransactions(transactions)
        if (dailyRecords.isNotEmpty()) insertDailyRecords(dailyRecords)
        if (habits.isNotEmpty()) insertHabits(habits)
        if (thresholds.isNotEmpty()) insertThresholds(thresholds)
        if (oaths.isNotEmpty()) insertOaths(oaths)
    }
}
