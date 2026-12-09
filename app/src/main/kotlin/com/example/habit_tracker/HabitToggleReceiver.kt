package com.example.habit_tracker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HabitToggleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getIntExtra("habit_id", -1)
        if (habitId == -1) return

        try {
            val dbFile = context.getDatabasePath("habits_v2.db")
            if (dbFile.exists()) {
                val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READWRITE)
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                var exists = false
                db.rawQuery(
                    "SELECT 1 FROM logs WHERE habit_id = ? AND date = ?",
                    arrayOf(habitId.toString(), today),
                ).use { c -> exists = c.moveToFirst() }

                if (exists) {
                    db.execSQL("DELETE FROM logs WHERE habit_id = ? AND date = ?", arrayOf(habitId, today))
                } else {
                    db.execSQL("INSERT OR IGNORE INTO logs(habit_id, date) VALUES(?, ?)", arrayOf(habitId, today))
                }
                db.close()
            }
        } catch (_: Exception) {
        }

        HabitWidgetProvider.refreshAll(context)
        context.sendBroadcast(
            Intent(HabitWidgetProvider.ACTION_HABITS_CHANGED).setPackage(context.packageName),
        )
    }
}
