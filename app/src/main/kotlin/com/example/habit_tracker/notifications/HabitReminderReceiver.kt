package com.example.habit_tracker.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.habit_tracker.MainActivity
import com.example.habit_tracker.R
import com.example.habit_tracker.data.HabitDatabase
import com.example.habit_tracker.data.HabitStats
import com.example.habit_tracker.data.PrefsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isGlobal = intent.getBooleanExtra(HabitReminderScheduler.EXTRA_IS_GLOBAL, false)
        if (isGlobal) {
            handleGlobalReminder(context)
            return
        }

        val habitId = intent.getIntExtra(HabitReminderScheduler.EXTRA_HABIT_ID, -1)
        val title = intent.getStringExtra(HabitReminderScheduler.EXTRA_HABIT_TITLE).orEmpty()
        val hhmm = intent.getStringExtra(HabitReminderScheduler.EXTRA_REMINDER_TIME).orEmpty()
        if (habitId == -1 || title.isBlank()) return

        HabitReminderScheduler.ensureChannel(context)

        val openPi = openTodayPendingIntent(context, habitId)
        val markDoneIntent = Intent(context, HabitNotificationActionReceiver::class.java).apply {
            action = HabitNotificationActionReceiver.ACTION_MARK_DONE
            putExtra(HabitReminderScheduler.EXTRA_HABIT_ID, habitId)
        }
        val markDonePi = PendingIntent.getBroadcast(
            context,
            habitId + 100_000,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (canPostNotifications(context)) {
            val notification = NotificationCompat.Builder(context, HabitReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Habit Reminder")
                .setContentText(title)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .addAction(0, "Mark done", markDonePi)
                .build()

            NotificationManagerCompat.from(context).notify(habitId, notification)
        }

        if (hhmm.isNotBlank()) {
            HabitReminderScheduler.scheduleHabit(context, habitId, title, hhmm)
        }
    }

    private fun handleGlobalReminder(context: Context) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = PrefsStore(context).load()
                if (!settings.globalReminderEnabled) return@launch

                HabitReminderScheduler.ensureChannel(context)
                val dao = HabitDatabase.getInstance(context).habitDao()
                val activeHabits = dao.getActiveHabits()
                val todayKey = HabitStats.dateKey(LocalDate.now())
                val doneIds = dao.getAllLogs()
                    .filter { it.date == todayKey }
                    .map { it.habitId }
                    .toSet()

                val allDone = activeHabits.isNotEmpty() && activeHabits.all { doneIds.contains(it.id) }
                val shouldSkip = settings.skipReminderIfCompleted && allDone

                if (!shouldSkip && canPostNotifications(context)) {
                    val remaining = activeHabits.count { !doneIds.contains(it.id) }
                    val body = when {
                        activeHabits.isEmpty() -> "Open Habit Tracker to track today's goals."
                        remaining == 1 -> "1 habit remaining for today."
                        else -> "$remaining habits remaining for today."
                    }
                    val notification = NotificationCompat.Builder(context, HabitReminderScheduler.CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle("Daily Habit Check-in")
                        .setContentText(body)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setContentIntent(openTodayPendingIntent(context, HabitReminderScheduler.GLOBAL_REMINDER_ID))
                        .build()

                    NotificationManagerCompat.from(context)
                        .notify(HabitReminderScheduler.GLOBAL_REMINDER_ID, notification)
                }

                HabitReminderScheduler.scheduleGlobalReminder(context, settings.globalReminderTime)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun openTodayPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open_today", true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}
