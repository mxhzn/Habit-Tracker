package com.example.habit_tracker.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.habit_tracker.data.HabitDatabase
import com.example.habit_tracker.data.PrefsStore
import java.util.Calendar

object HabitReminderScheduler {
    const val CHANNEL_ID = "habit_reminders"
    const val GLOBAL_REMINDER_ID = 900_000
    const val EXTRA_HABIT_ID = "habit_id"
    const val EXTRA_HABIT_TITLE = "habit_title"
    const val EXTRA_REMINDER_TIME = "reminder_time"
    const val EXTRA_IS_GLOBAL = "is_global"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Habit Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Daily reminders for your habits"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleHabit(context: Context, habitId: Int, title: String, hhmm: String) {
        ensureChannel(context)
        val triggerAt = nextTriggerMillis(hhmm) ?: return
        val pi = alarmPendingIntent(context, habitId, title, hhmm, isGlobal = false)
        scheduleExactOrFallback(context, triggerAt, pi)
    }

    fun cancelHabit(context: Context, habitId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmPendingIntent(context, habitId, "", "", isGlobal = false)
        alarmManager.cancel(pi)
        pi.cancel()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(habitId)
    }

    fun scheduleGlobalReminder(context: Context, hhmm: String) {
        ensureChannel(context)
        val triggerAt = nextTriggerMillis(hhmm) ?: return
        val pi = alarmPendingIntent(context, GLOBAL_REMINDER_ID, "Daily Check-in", hhmm, isGlobal = true)
        scheduleExactOrFallback(context, triggerAt, pi)
    }

    fun cancelGlobalReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmPendingIntent(context, GLOBAL_REMINDER_ID, "", "", isGlobal = true)
        alarmManager.cancel(pi)
        pi.cancel()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(GLOBAL_REMINDER_ID)
    }

    suspend fun rescheduleAll(context: Context) {
        val habits = HabitDatabase.getInstance(context).habitDao().getActiveHabits()
        for (h in habits) {
            if (h.reminderTime.isNotBlank()) {
                scheduleHabit(context, h.id, h.title, h.reminderTime)
            }
        }
        val settings = PrefsStore(context).load()
        if (settings.globalReminderEnabled) {
            scheduleGlobalReminder(context, settings.globalReminderTime)
        }
    }

    private fun nextTriggerMillis(hhmm: String): Long? {
        val parts = hhmm.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    private fun scheduleExactOrFallback(context: Context, triggerAtMillis: Long, pi: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun alarmPendingIntent(
        context: Context,
        requestCode: Int,
        title: String,
        hhmm: String,
        isGlobal: Boolean,
    ): PendingIntent {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, requestCode)
            putExtra(EXTRA_HABIT_TITLE, title)
            putExtra(EXTRA_REMINDER_TIME, hhmm)
            putExtra(EXTRA_IS_GLOBAL, isGlobal)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
