package com.example.habit_tracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY id DESC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM logs")
    fun observeLogs(): Flow<List<LogEntity>>

    @Query("SELECT * FROM habits ORDER BY id DESC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM logs")
    suspend fun getAllLogs(): List<LogEntity>

    @Insert
    suspend fun insertHabit(habit: HabitEntity): Long

    @Query("UPDATE habits SET title = :title, reminder_time = :reminderTime WHERE id = :id")
    suspend fun updateHabit(id: Int, title: String, reminderTime: String)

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
