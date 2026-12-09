package com.example.habit_tracker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: String = "",
    @ColumnInfo(name = "reminder_time")
    val reminderTime: String = "",
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,
)

@Entity(
    tableName = "logs",
    primaryKeys = ["habit_id", "date"],
)
data class LogEntity(
    @ColumnInfo(name = "habit_id")
    val habitId: Int,
    @ColumnInfo(name = "date")
    val date: String,
)
