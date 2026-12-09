package com.example.habit_tracker

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.habit_tracker.widget.HabitProgressWidget
import com.example.habit_tracker.widget.refreshAllGlanceWidgetsAsync

class HabitWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitProgressWidget()

    companion object {
        const val ACTION_HABITS_CHANGED = "com.example.habit_tracker.ACTION_HABITS_CHANGED"

        fun refreshAll(context: Context) {
            refreshAllGlanceWidgetsAsync(context)
        }
    }
}
