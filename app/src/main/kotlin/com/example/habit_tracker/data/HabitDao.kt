package com.example.habit_tracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE is_archived = 0 ORDER BY sort_order ASC, id DESC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE is_archived = 1 ORDER BY sort_order ASC, id DESC")
    fun observeArchivedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM logs")
    fun observeLogs(): Flow<List<LogEntity>>

    @Query("SELECT * FROM habits WHERE is_archived = 0 ORDER BY sort_order ASC, id DESC")
    suspend fun getActiveHabits(): List<HabitEntity>

    @Query("SELECT * FROM habits ORDER BY sort_order ASC, id DESC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM logs")
    suspend fun getAllLogs(): List<LogEntity>

    @Query("SELECT MIN(sort_order) FROM habits")
    suspend fun getMinSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Query("UPDATE habits SET title = :title, reminder_time = :reminderTime WHERE id = :id")
    suspend fun updateHabit(id: Int, title: String, reminderTime: String)

    @Query("UPDATE habits SET is_archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Int, archived: Boolean)

    @Query("UPDATE habits SET sort_order = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Int, sortOrder: Int)

    @Transaction
    suspend fun updateSortOrders(orderedIds: List<Int>) {
        orderedIds.forEachIndexed { index, id ->
            updateSortOrder(id = id, sortOrder = index)
        }
    }

    @Query("SELECT EXISTS(SELECT 1 FROM logs WHERE habit_id = :habitId AND date = :date)")
    suspend fun isLoggedOnDate(habitId: Int, date: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLog(log: LogEntity)

    @Query("DELETE FROM logs WHERE habit_id = :habitId AND date = :date")
    suspend fun deleteLog(habitId: Int, date: String)

    @Query("DELETE FROM logs WHERE habit_id = :habitId")
    suspend fun deleteLogsForHabit(habitId: Int)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Int)

    @Query("DELETE FROM logs")
    suspend fun clearLogs()

    @Query("DELETE FROM habits")
    suspend fun clearHabits()
}
