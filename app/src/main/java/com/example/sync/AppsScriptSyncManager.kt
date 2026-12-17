package com.example.sync

import com.example.data.db.AppDao
import com.example.data.prefs.PreferencesRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AppsScriptSyncManager(
    private val dao: AppDao,
    private val prefs: PreferencesRepository
) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(BackupPayload::class.java)

    suspend fun backupToDrive(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val snapshot = prefs.getSnapshot()
            val url = snapshot.appsScriptUrl.ifBlank { PreferencesRepository.DEFAULT_APPS_SCRIPT_URL }

            val payload = BackupPayload(
                exportedAtMillis = System.currentTimeMillis(),
                prefs = snapshot,
                sessions = dao.getAllSessionsOnce(),
                transactions = dao.getAllTransactionsOnce(),
                dailyRecords = dao.getAllDailyRecordsOnce(),
                habits = dao.getAllHabitsOnce(),
                thresholds = dao.getThresholdsOnce(),
                oaths = dao.getOathHistoryOnce()
            )
            val json = payloadAdapter.toJson(payload)
            val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(url)
                .post(body)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = "Backup failed (HTTP ${response.code})"
                    prefs.updatePrefs { it.copy(lastSyncStatus = msg) }
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val now = System.currentTimeMillis()
                val statusMsg = "Synced to Drive (${payload.sessions.size} sessions)"
                prefs.updatePrefs {
                    it.copy(
                        lastSyncTimestamp = now,
                        lastSyncStatus = statusMsg
                    )
                }
                Result.success(responseBody.ifBlank { statusMsg })
            }
        } catch (e: Exception) {
            val errMsg = "Sync error: ${e.message ?: "Network failure"}"
            prefs.updatePrefs { it.copy(lastSyncStatus = errMsg) }
            Result.failure(e)
        }
    }

    suspend fun restoreFromDrive(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val currentSnapshot = prefs.getSnapshot()
            val url = currentSnapshot.appsScriptUrl.ifBlank { PreferencesRepository.DEFAULT_APPS_SCRIPT_URL }

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty().trim()
                if (!response.isSuccessful || rawBody.isEmpty()) {
                    val msg = "Restore failed (HTTP ${response.code})"
                    prefs.updatePrefs { it.copy(lastSyncStatus = msg) }
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                val jsonToParse = extractBackupJson(rawBody)
                val parsed = payloadAdapter.fromJson(jsonToParse)
                    ?: throw IllegalStateException("Invalid backup format in Drive response")

                dao.restoreAllData(
                    sessions = parsed.sessions,
                    transactions = parsed.transactions,
                    dailyRecords = parsed.dailyRecords,
                    habits = parsed.habits,
                    thresholds = parsed.thresholds,
                    oaths = parsed.oaths
                )

                val now = System.currentTimeMillis()
                val restoredPrefs = parsed.prefs.copy(
                    appsScriptUrl = url,
                    lastSyncTimestamp = now,
                    lastSyncStatus = "Restored from Drive"
                )
                prefs.writeSnapshot(restoredPrefs)

                Result.success("Restored ${parsed.sessions.size} sessions & ${parsed.dailyRecords.size} days")
            }
        } catch (e: Exception) {
            val errMsg = "Restore error: ${e.message ?: "Invalid response"}"
            prefs.updatePrefs { it.copy(lastSyncStatus = errMsg) }
            Result.failure(e)
        }
    }

    private fun extractBackupJson(raw: String): String {
        val obj = JSONObject(raw)
        return when {
            obj.has("prefs") -> raw
            obj.has("data") && obj.get("data") is JSONObject -> obj.getJSONObject("data").toString()
            obj.has("backup") && obj.get("backup") is JSONObject -> obj.getJSONObject("backup").toString()
            obj.has("content") && obj.get("content") is String -> obj.getString("content")
            else -> raw
        }
    }
}
