package com.example.habit_tracker

import com.example.habit_tracker.data.HabitEntity
import com.example.habit_tracker.data.HabitItem
import com.example.habit_tracker.data.HabitStats
import com.example.habit_tracker.data.LogEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HabitStatsTest {
    @Test
    fun calculateStreaks_handlesTodayAndYesterdayGracefully() {
        val today = LocalDate.of(2026, 12, 9)
        val dates = setOf("2026-12-08", "2026-12-07", "2026-12-06", "2026-12-01", "2026-12-02")
        val res = HabitStats.calculateStreaks(dates, today)
        assertEquals(3, res.current)
        assertEquals(3, res.best)
    }

    @Test
    fun calculateStreaks_keepsHigherHistoricalBest() {
        val today = LocalDate.of(2026, 12, 9)
        val dates = setOf(
            "2026-12-09",
            "2026-11-01", "2026-11-02", "2026-11-03", "2026-11-04",
        )
        val res = HabitStats.calculateStreaks(dates, today)
        assertEquals(1, res.current)
        assertEquals(4, res.best)
    }

    @Test
    fun computeRates_respectsHabitStartDates() {
        val today = LocalDate.of(2026, 12, 9)
        val habits = listOf(
            HabitItem(id = 1, title = "Read", createdAt = "2026-12-08", reminderTime = "", currentStreak = 1, bestStreak = 1, completedOnDate = true),
            HabitItem(id = 2, title = "Run", createdAt = "2026-12-09", reminderTime = "", currentStreak = 0, bestStreak = 0, completedOnDate = false),
        )
        val logs = mapOf(1 to setOf("2026-12-08", "2026-12-09"))
        val rates = HabitStats.computeRates(habits, logs, today)
        assertEquals(50, rates.daily)
        assertEquals(67, rates.weekly)
        assertEquals(67, rates.monthly)
    }

    @Test
    fun csvExportAndImport_roundTripsQuotedTitles() {
        val habits = listOf(HabitEntity(id = 1, title = "Read \"Deep Work\", daily", createdAt = "2026-12-09", reminderTime = ""))
        val logs = listOf(LogEntity(habitId = 1, date = "2026-12-09"))
        val csv = HabitStats.exportCsvString(habits, logs)
        val parsed = HabitStats.parseCsvImport(csv)
        assertEquals(2, parsed.size)
        assertEquals("Read \"Deep Work\", daily", parsed[0].title)
        assertEquals("2026-12-09", parsed[0].createdAt)
        assertEquals("2026-12-09", parsed[1].logDate)
    }
}
