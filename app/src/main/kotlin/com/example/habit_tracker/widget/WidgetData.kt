package com.example.habit_tracker.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.example.habit_tracker.HabitWidgetProvider
import com.example.habit_tracker.MainActivity
import com.example.habit_tracker.data.HabitDatabase
import com.example.habit_tracker.data.HabitStats
import com.example.habit_tracker.data.LogEntity
import com.example.habit_tracker.data.PrefsStore
import com.example.habit_tracker.data.ThemeModePref
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WidgetHabit(
    val id: Int,
    val title: String,
    val reminderTime: String,
    val completedToday: Boolean,
    val currentStreak: Int,
)

data class WidgetSnapshot(
    val done: Int,
    val total: Int,
    val pct: Int,
    val accentColor: Color,
    val isDark: Boolean,
    val habits: List<WidgetHabit>,
)

val HabitIdParamKey = ActionParameters.Key<Int>("habit_id")

fun openTodayIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        putExtra("open_today", true)
    }

suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
    val settings = PrefsStore(context).load()
    val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val isDark = when (settings.themeMode) {
        ThemeModePref.SYSTEM -> systemDark
        ThemeModePref.LIGHT -> false
        ThemeModePref.DARK -> true
    }

    val dao = HabitDatabase.getInstance(context).habitDao()
    val active = dao.getActiveHabits()
    val logs = dao.getAllLogs()
    val logsMap = HabitStats.logsByHabitMap(logs)
    val today = LocalDate.now()
    val todayKey = HabitStats.dateKey(today)

    val items = active.map { h ->
        val dates = logsMap[h.id].orEmpty()
        val streaks = HabitStats.calculateStreaks(dates, today)
        WidgetHabit(
            id = h.id,
            title = h.title,
            reminderTime = h.reminderTime,
            completedToday = dates.contains(todayKey),
            currentStreak = streaks.current,
        )
    }
    val done = items.count { it.completedToday }
    val total = items.size
    val pct = if (total == 0) 0 else (done * 100) / total
    return WidgetSnapshot(
        done = done,
        total = total,
        pct = pct,
        accentColor = Color(settings.accentColor),
        isDark = isDark,
        habits = items,
    )
}

fun renderRingBitmap(
    sizePx: Int,
    progress: Float,
    accentArgb: Int,
    trackArgb: Int,
    strokePx: Float,
): Bitmap {
    val safeSize = sizePx.coerceAtLeast(32)
    val bmp = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val pad = strokePx / 2f + 2f
    val rect = RectF(pad, pad, safeSize - pad, safeSize - pad)

    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        color = trackArgb
        strokeCap = Paint.Cap.ROUND
    }
    canvas.drawArc(rect, 0f, 360f, false, trackPaint)

    val sweep = (progress.coerceIn(0f, 1f)) * 360f
    if (sweep > 0.5f) {
        val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = accentArgb
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, -90f, sweep, false, progPaint)
    }
    return bmp
}

fun colorToArgb(color: Color): Int = android.graphics.Color.argb(
    (color.alpha * 255f + 0.5f).toInt(),
    (color.red * 255f + 0.5f).toInt(),
    (color.green * 255f + 0.5f).toInt(),
    (color.blue * 255f + 0.5f).toInt(),
)

fun blendAlpha(argb: Int, alpha: Float): Int =
    ColorUtils.setAlphaComponent(argb, (alpha.coerceIn(0f, 1f) * 255f).toInt())

class ToggleWidgetHabitAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val habitId = parameters[HabitIdParamKey] ?: return
        val dao = HabitDatabase.getInstance(context).habitDao()
        val todayKey = HabitStats.dateKey(LocalDate.now())
        val exists = dao.getAllLogs().any { it.habitId == habitId && it.date == todayKey }
        if (exists) {
            dao.deleteLog(habitId, todayKey)
        } else {
            dao.insertLog(LogEntity(habitId = habitId, date = todayKey))
        }
        context.sendBroadcast(
            Intent(HabitWidgetProvider.ACTION_HABITS_CHANGED).setPackage(context.packageName),
        )
        HabitProgressWidget().updateAll(context)
        HabitTilesWidget().updateAll(context)
    }
}

class WidgetConfigStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("habit_tiles_widget_prefs", Context.MODE_PRIVATE)

    fun getSelectedHabitIds(appWidgetId: Int): List<Int>? {
        if (!prefs.contains("ids_$appWidgetId")) return null
        val raw = prefs.getString("ids_$appWidgetId", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.toIntOrNull() }
    }

    fun setSelectedHabitIds(appWidgetId: Int, ids: List<Int>?) {
        val editor = prefs.edit()
        if (ids == null) {
            editor.remove("ids_$appWidgetId")
        } else {
            editor.putString("ids_$appWidgetId", ids.joinToString(","))
        }
        editor.apply()
    }

    fun clearWidget(appWidgetId: Int) {
        prefs.edit().remove("ids_$appWidgetId").apply()
    }
}

fun refreshAllGlanceWidgetsAsync(context: Context) {
    val appCtx = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
        runCatching { HabitProgressWidget().updateAll(appCtx) }
        runCatching { HabitTilesWidget().updateAll(appCtx) }
    }
}
