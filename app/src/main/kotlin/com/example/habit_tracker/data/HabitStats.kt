package com.example.habit_tracker.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class HabitItem(
    val id: Int,
    val title: String,
    val createdAt: String,
    val reminderTime: String,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val currentStreak: Int,
    val bestStreak: Int,
    val completedOnDate: Boolean,
)

data class StreakResult(
    val current: Int,
    val best: Int,
)

data class AchievementRates(
    val daily: Int,
    val weekly: Int,
    val monthly: Int,
)

data class CsvImportRow(
    val title: String,
    val createdAt: String,
    val logDate: String,
)

object HabitStats {
    fun dateKey(date: LocalDate): String = date.toString()

    fun parseDateOrNull(raw: String): LocalDate? =
        raw.trim().takeIf { it.isNotEmpty() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }

    fun logsByHabitMap(logs: List<LogEntity>): Map<Int, Set<String>> {
        val map = mutableMapOf<Int, MutableSet<String>>()
        for (log in logs) {
            map.getOrPut(log.habitId) { mutableSetOf() }.add(log.date)
        }
        return map
    }

    fun calculateStreaks(
        dates: Set<String>,
        today: LocalDate = LocalDate.now(),
    ): StreakResult {
        if (dates.isEmpty()) return StreakResult(0, 0)

        var current = 0
        var check = today
        if (!dates.contains(dateKey(check))) {
            check = check.minusDays(1)
        }
        while (dates.contains(dateKey(check))) {
            current++
            check = check.minusDays(1)
        }

        val sorted = dates.mapNotNull(::parseDateOrNull).sorted()
        if (sorted.isEmpty()) return StreakResult(current, current)

        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            val diff = ChronoUnit.DAYS.between(sorted[i - 1], sorted[i])
            if (diff == 1L) {
                run++
                if (run > best) best = run
            } else if (diff > 1L) {
                run = 1
            }
        }
        return StreakResult(current = current, best = maxOf(best, current))
    }

    fun earliestDate(
        habits: List<HabitItem>,
        logsByHabit: Map<Int, Set<String>>,
    ): LocalDate? {
        var minDate: LocalDate? = null
        for (h in habits) {
            val d = parseDateOrNull(h.createdAt)
            if (d != null && (minDate == null || d.isBefore(minDate))) {
                minDate = d
            }
        }
        for (dates in logsByHabit.values) {
            for (k in dates) {
                val d = parseDateOrNull(k)
                if (d != null && (minDate == null || d.isBefore(minDate))) {
                    minDate = d
                }
            }
        }
        return minDate
    }

    fun habitStartDate(
        habit: HabitItem,
        dates: Set<String>,
        today: LocalDate = LocalDate.now(),
    ): LocalDate {
        var start = parseDateOrNull(habit.createdAt)
        for (k in dates) {
            val d = parseDateOrNull(k)
            if (d != null && (start == null || d.isBefore(start))) {
                start = d
            }
        }
        return start ?: today
    }

    fun computeRates(
        habits: List<HabitItem>,
        logsByHabit: Map<Int, Set<String>>,
        today: LocalDate = LocalDate.now(),
    ): AchievementRates {
        if (habits.isEmpty()) return AchievementRates(0, 0, 0)
        val first = earliestDate(habits, logsByHabit) ?: today
        val elapsedTotal = (ChronoUnit.DAYS.between(first, today).toInt() + 1).coerceAtLeast(1)

        fun rateOver(maxDays: Int): Int {
            val span = minOf(elapsedTotal, maxDays)
            if (span <= 0) return 0
            var done = 0
            var possible = 0
            for (i in 0 until span) {
                val d = today.minusDays(i.toLong())
                val key = dateKey(d)
                var active = 0
                for (h in habits) {
                    val hDates = logsByHabit[h.id].orEmpty()
                    val hFirst = habitStartDate(h, hDates, today)
                    if (!d.isBefore(hFirst)) {
                        active++
                        if (hDates.contains(key)) done++
                    }
                }
                possible += active
            }
            return if (possible == 0) 0 else ((done.toDouble() / possible.toDouble()) * 100.0).roundToInt()
        }

        return AchievementRates(
            daily = rateOver(1),
            weekly = rateOver(7),
            monthly = rateOver(30),
        )
    }

    fun buildHabitItems(
        entities: List<HabitEntity>,
        logsByHabit: Map<Int, Set<String>>,
        selectedDate: LocalDate,
        today: LocalDate = LocalDate.now(),
    ): List<HabitItem> {
        val targetKey = dateKey(selectedDate)
        return entities.map { entity ->
            val dates = logsByHabit[entity.id].orEmpty()
            val streaks = calculateStreaks(dates, today)
            HabitItem(
                id = entity.id,
                title = entity.title,
                createdAt = entity.createdAt,
                reminderTime = entity.reminderTime,
                sortOrder = entity.sortOrder,
                isArchived = entity.isArchived,
                currentStreak = streaks.current,
                bestStreak = streaks.best,
                completedOnDate = dates.contains(targetKey),
            )
        }
    }

    fun exportCsvString(
        habits: List<HabitEntity>,
        logs: List<LogEntity>,
    ): String {
        val titleById = habits.associate { it.id to it.title }
        val sb = StringBuilder("habit_title,created_at,completed_date\n")
        for (h in habits) {
            val t = h.title.replace("\"", "\"\"")
            sb.append('"').append(t).append("\",\"").append(h.createdAt).append("\",\"\"\n")
        }
        for (l in logs) {
            val t = titleById[l.habitId]?.replace("\"", "\"\"").orEmpty()
            if (t.isNotEmpty()) {
                sb.append('"').append(t).append("\",\"\",\"").append(l.date).append("\"\n")
            }
        }
        return sb.toString()
    }

    fun parseCsvRow(row: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < row.length) {
            val ch = row[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < row.length && row[i + 1] == '"') {
                    cur.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == ',' && !inQuotes) {
                out.add(cur.toString())
                cur.clear()
            } else {
                cur.append(ch)
            }
            i++
        }
        out.add(cur.toString())
        return out
    }

    fun parseCsvImport(content: String): List<CsvImportRow> {
        val lines = content.split(Regex("\\r?\\n"))
        if (lines.size < 2) return emptyList()
        val rows = mutableListOf<CsvImportRow>()
        for (i in 1 until lines.size) {
            val parts = parseCsvRow(lines[i])
            val title = parts.firstOrNull()?.trim().orEmpty()
            if (title.isEmpty()) continue
            val created = parts.getOrNull(1)?.trim().orEmpty()
            val logDate = parts.getOrNull(2)?.trim().orEmpty()
            rows.add(CsvImportRow(title = title, createdAt = created, logDate = logDate))
        }
        return rows
    }
}
