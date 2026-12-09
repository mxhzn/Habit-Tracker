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

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getIntExtra(HabitReminderScheduler.EXTRA_HABIT_ID, -1)
        val title = intent.getStringExtra(HabitReminderScheduler.EXTRA_HABIT_TITLE).orEmpty()
        val hhmm = intent.getStringExtra(HabitReminderScheduler.EXTRA_REMINDER_TIME).orEmpty()
        if (habitId == -1 || title.isBlank()) return

        HabitReminderScheduler.ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open_today", true)
        }
        val openPi = PendingIntent.getActivity(
            context,
            habitId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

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

        val canNotify = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        if (canNotify) {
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
}
