package com.example.habit_tracker.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class AutoBackupFrequency(val key: String, val label: String) {
    DAILY("daily", "Daily"),
    WEEKLY("weekly", "Weekly"),
    MANUAL("manual", "Manual only"),
    ;

    companion object {
        fun fromKey(key: String?): AutoBackupFrequency =
            entries.firstOrNull { it.key == key } ?: DAILY
    }
}

data class CloudBackupState(
    val signedInAccount: String? = null,
    val lastBackupDisplay: String? = null,
    val autoBackupEnabled: Boolean = false,
    val frequency: AutoBackupFrequency = AutoBackupFrequency.DAILY,
    val hasSnapshot: Boolean = false,
)

data class CloudOperationResult(
    val success: Boolean,
    val message: String,
    val state: CloudBackupState,
)

interface CloudBackupRepository {
    suspend fun getState(): CloudBackupState
    suspend fun toggleSignIn(): CloudBackupState
    suspend fun setAutoBackup(enabled: Boolean): CloudBackupState
    suspend fun setFrequency(frequency: AutoBackupFrequency): CloudBackupState
    suspend fun backupNow(dao: HabitDao): CloudOperationResult
    suspend fun restoreFromDrive(dao: HabitDao): CloudOperationResult
}

object BackupSerializer {
    fun encodeJson(habits: List<HabitEntity>, logs: List<LogEntity>): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", LocalDateTime.now().toString())

        val habitsArray = JSONArray()
        for (h in habits) {
            habitsArray.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("createdAt", h.createdAt)
                    put("reminderTime", h.reminderTime)
                    put("sortOrder", h.sortOrder)
                    put("isArchived", h.isArchived)
                },
            )
        }
        root.put("habits", habitsArray)

        val logsArray = JSONArray()
        for (l in logs) {
            logsArray.put(
                JSONObject().apply {
                    put("habitId", l.habitId)
                    put("date", l.date)
                },
            )
        }
        root.put("logs", logsArray)

        return root.toString(2)
    }

    suspend fun importJson(content: String, dao: HabitDao): Int {
        val root = JSONObject(content)
        val habitsArray = root.optJSONArray("habits") ?: JSONArray()
        val logsArray = root.optJSONArray("logs") ?: JSONArray()

        val existing = dao.getAllHabits()
        val idByTitle = existing.associate { it.title.lowercase() to it.id }.toMutableMap()
        val sourceIdToLocalId = mutableMapOf<Int, Int>()

        for (i in 0 until habitsArray.length()) {
            val obj = habitsArray.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isEmpty()) continue
            val srcId = obj.optInt("id", -1)
            val key = title.lowercase()
            val localId = idByTitle[key] ?: dao.insertHabit(
                HabitEntity(
                    title = title,
                    createdAt = obj.optString("createdAt"),
                    reminderTime = obj.optString("reminderTime"),
                    sortOrder = obj.optInt("sortOrder", 0),
                    isArchived = obj.optBoolean("isArchived", false),
                ),
            ).toInt().also { idByTitle[key] = it }

            if (srcId != -1) {
                sourceIdToLocalId[srcId] = localId
            }
        }

        var logsImported = 0
        for (i in 0 until logsArray.length()) {
            val obj = logsArray.optJSONObject(i) ?: continue
            val srcHabitId = obj.optInt("habitId", -1)
            val date = obj.optString("date").trim()
            val localId = sourceIdToLocalId[srcHabitId]
            if (localId != null && date.isNotEmpty()) {
                dao.insertLog(LogEntity(habitId = localId, date = date))
                logsImported++
            }
        }
        return logsImported
    }
}

class LocalStubCloudBackupRepository(context: Context) : CloudBackupRepository {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("cloud_backup_stub_prefs", Context.MODE_PRIVATE)
    private val snapshotFile = File(appContext.filesDir, "cloud_backup_stub.json")
    private val timeFmt = DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm")

    override suspend fun getState(): CloudBackupState = withContext(Dispatchers.IO) {
        readState()
    }

    override suspend fun toggleSignIn(): CloudBackupState = withContext(Dispatchers.IO) {
        val current = readState()
        val nextAccount = if (current.signedInAccount == null) {
            "habit.user@gmail.com (Local Stub)"
        } else {
            null
        }
        prefs.edit().putString("account", nextAccount).apply()
        readState()
    }

    override suspend fun setAutoBackup(enabled: Boolean): CloudBackupState = withContext(Dispatchers.IO) {
        prefs.edit().putBoolean("auto_backup", enabled).apply()
        readState()
    }

    override suspend fun setFrequency(frequency: AutoBackupFrequency): CloudBackupState = withContext(Dispatchers.IO) {
        prefs.edit().putString("frequency", frequency.key).apply()
        readState()
    }

    override suspend fun backupNow(dao: HabitDao): CloudOperationResult = withContext(Dispatchers.IO) {
        val state = readState()
        if (state.signedInAccount == null) {
            return@withContext CloudOperationResult(
                success = false,
                message = "Connect an account first to run Drive backup.",
                state = state,
            )
        }
        val habits = dao.getAllHabits()
        val logs = dao.getAllLogs()
        snapshotFile.writeText(BackupSerializer.encodeJson(habits, logs))
        val stamp = LocalDateTime.now().format(timeFmt)
        prefs.edit().putString("last_backup", stamp).apply()
        val updated = readState()
        CloudOperationResult(
            success = true,
            message = "Backed up ${habits.size} habits & ${logs.size} logs (local Drive stub).",
            state = updated,
        )
    }

    override suspend fun restoreFromDrive(dao: HabitDao): CloudOperationResult = withContext(Dispatchers.IO) {
        val state = readState()
        if (!snapshotFile.exists()) {
            return@withContext CloudOperationResult(
                success = false,
                message = "No cloud backup snapshot found yet.",
                state = state,
            )
        }
        val content = snapshotFile.readText()
        dao.clearLogs()
        dao.clearHabits()
        val restoredLogs = BackupSerializer.importJson(content, dao)
        val restoredHabits = dao.getAllHabits().size
        CloudOperationResult(
            success = true,
            message = "Restored $restoredHabits habits and $restoredLogs completion logs.",
            state = readState(),
        )
    }

    private fun readState(): CloudBackupState = CloudBackupState(
        signedInAccount = prefs.getString("account", null),
        lastBackupDisplay = prefs.getString("last_backup", null),
        autoBackupEnabled = prefs.getBoolean("auto_backup", false),
        frequency = AutoBackupFrequency.fromKey(prefs.getString("frequency", AutoBackupFrequency.DAILY.key)),
        hasSnapshot = snapshotFile.exists(),
    )
}
