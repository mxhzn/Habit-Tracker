package com.example.habit_tracker

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HabitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { id ->
            render(context, appWidgetManager, id, appWidgetManager.getAppWidgetOptions(id))
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        render(context, appWidgetManager, appWidgetId, newOptions)
    }

    private fun render(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        options: Bundle,
    ) {
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        val is1x1 = minW < 115 && minH < 115
        val is4x2 = minW >= 220

        var done = 0
        var total = 0
        val items = mutableListOf<Triple<Int, Boolean, String>>()

        try {
            val dbFile = context.getDatabasePath("habits_v2.db")
            if (dbFile.exists()) {
                val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val doneIds = mutableSetOf<Int>()
                db.rawQuery("SELECT habit_id FROM logs WHERE date = ?", arrayOf(today)).use { c ->
                    while (c.moveToNext()) doneIds.add(c.getInt(0))
                }
                val cursor = try {
                    db.rawQuery(
                        "SELECT id, title FROM habits WHERE is_archived = 0 ORDER BY sort_order ASC, id DESC",
                        null,
                    )
                } catch (_: Exception) {
                    db.rawQuery("SELECT id, title FROM habits ORDER BY id DESC", null)
                }
                cursor.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getInt(0)
                        val title = c.getString(1) ?: ""
                        val isDone = doneIds.contains(id)
                        total++
                        if (isDone) done++
                        if (items.size < 4) items.add(Triple(id, isDone, title))
                    }
                }
                db.close()
            }
        } catch (_: Exception) {
        }

        val pct = if (total == 0) 0 else (done * 100) / total
        val views = RemoteViews(context.packageName, R.layout.habit_widget).apply {
            setTextViewText(R.id.widget_count, "$done/$total")
            setProgressBar(R.id.widget_ring, 100, pct, false)
            setViewVisibility(R.id.widget_daily, if (is1x1) View.GONE else View.VISIBLE)
            setTextViewText(R.id.widget_daily, "Daily $pct%")
            setViewVisibility(R.id.widget_list_col, if (is4x2 && items.isNotEmpty()) View.VISIBLE else View.GONE)

            val rowIds = intArrayOf(
                R.id.widget_item_0,
                R.id.widget_item_1,
                R.id.widget_item_2,
                R.id.widget_item_3,
            )
            for (i in 0 until 4) {
                if (i < items.size && is4x2) {
                    val (hid, isDone, title) = items[i]
                    setViewVisibility(rowIds[i], View.VISIBLE)
                    setTextViewText(rowIds[i], "${if (isDone) "✓" else "○"}  $title")
                    val toggleIntent = Intent(context, HabitToggleReceiver::class.java).apply {
                        putExtra("habit_id", hid)
                    }
                    val pi = PendingIntent.getBroadcast(
                        context,
                        hid,
                        toggleIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    setOnClickPendingIntent(rowIds[i], pi)
                } else {
                    setViewVisibility(rowIds[i], View.GONE)
                }
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("open_today", true)
            }
            val openPi = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            setOnClickPendingIntent(R.id.widget_ring_col, openPi)
        }
        manager.updateAppWidget(widgetId, views)
    }

    companion object {
        const val ACTION_HABITS_CHANGED = "com.example.habit_tracker.ACTION_HABITS_CHANGED"

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, HabitWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val update = Intent(context, HabitWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(update)
            }
        }
    }
}
