package com.example.habit_tracker.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.habit_tracker.HabitWidgetProvider
import com.example.habit_tracker.data.HabitDatabase
import com.example.habit_tracker.data.HabitStats
import com.example.habit_tracker.data.LogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MARK_DONE) return
        val habitId = intent.getIntExtra(HabitReminderScheduler.EXTRA_HABIT_ID, -1)
        if (habitId == -1) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val todayKey = HabitStats.dateKey(LocalDate.now())
                HabitDatabase.getInstance(context).habitDao().insertLog(
                    LogEntity(habitId = habitId, date = todayKey),
                )
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(habitId)
                HabitWidgetProvider.refreshAll(context)
                context.sendBroadcast(
                    Intent(HabitWidgetProvider.ACTION_HABITS_CHANGED).setPackage(context.packageName),
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_DONE = "com.example.habit_tracker.ACTION_MARK_DONE"
    }
}
