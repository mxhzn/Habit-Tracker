package com.example.habit_tracker.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.habit_tracker.data.HabitDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HabitTilesWidget : GlanceAppWidget() {
    companion object {
        private val COMPACT_1X1 = DpSize(56.dp, 56.dp)
        private val WIDE_2X1 = DpSize(120.dp, 56.dp)
        private val SMALL_2X2 = DpSize(120.dp, 120.dp)
        private val WIDE_4X1 = DpSize(240.dp, 56.dp)
        private val MEDIUM_4X2 = DpSize(240.dp, 120.dp)
        private val LARGE_4X4 = DpSize(240.dp, 240.dp)
        private val XL_5X5 = DpSize(320.dp, 320.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_1X1, WIDE_2X1, SMALL_2X2, WIDE_4X1, MEDIUM_4X2, LARGE_4X4, XL_5X5),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = HabitDatabase.getInstance(context).habitDao()
        val initialHabits = withContext(Dispatchers.IO) { dao.getActiveHabits() }
        val initialLogs = withContext(Dispatchers.IO) { dao.getAllLogs() }
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)

        provideContent {
            val activeHabits by dao.observeActiveHabits().collectAsState(initial = initialHabits)
            val logs by dao.observeLogs().collectAsState(initial = initialLogs)
            val tick by WidgetSignalBus.refreshTick.collectAsState()

            val snapshot = remember(activeHabits, logs, tick) {
                buildWidgetSnapshot(context, activeHabits, logs)
            }
            val selectedHabits = remember(snapshot, appWidgetId, tick) {
                val configuredIds = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    WidgetConfigStore(context).getSelectedHabitIds(appWidgetId)
                } else {
                    null
                }
                if (configuredIds.isNullOrEmpty()) {
                    snapshot.habits
                } else {
                    val byId = snapshot.habits.associateBy { it.id }
                    configuredIds.mapNotNull { byId[it] }.ifEmpty { snapshot.habits }
                }
            }
            HabitTilesContent(snapshot = snapshot, habits = selectedHabits)
        }
    }
}

@Composable
private fun HabitTilesContent(
    snapshot: WidgetSnapshot,
    habits: List<WidgetHabit>,
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val w = size.width
    val h = size.height

    val accent = snapshot.accentColor
    val bgColor = if (snapshot.isDark) Color(0xD811151E) else Color(0xEBFFFFFF)
    val tileFill = if (snapshot.isDark) Color(0x1EFFFFFF) else Color(0x10000000)
    val tileDoneFill = accent.copy(alpha = if (snapshot.isDark) 0.28f else 0.20f)
    val textPrimary = ColorProvider(if (snapshot.isDark) Color(0xF0FFFFFF) else Color(0xE6000000))
    val textSecondary = ColorProvider(if (snapshot.isDark) Color(0x99FFFFFF) else Color(0x8A000000))
    val accentProvider = ColorProvider(accent)

    val is1x1 = w < 115.dp && h < 115.dp
    val showHeader = !is1x1 && h >= 105.dp
    // Enforce >= ~105dp minimum tile width so habit names never crush into "Pro..."
    val cols = when {
        w < 230.dp -> 1
        w < 310.dp -> 2
        else -> 3
    }
    val outerPad = if (is1x1) 6.dp else 10.dp
    val headerH = if (showHeader) 26.dp else 0.dp
    val availH = (h - outerPad * 2 - headerH).coerceAtLeast(36.dp)
    val maxRows = if (is1x1) 1 else (availH.value / 46f).toInt().coerceIn(1, 8)
    val visible = habits.take(cols * maxRows)
    val openTodayAction = actionStartActivity(openTodayIntent(context))

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(22.dp)
            .background(bgColor)
            .padding(outerPad),
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            if (showHeader) {
                val doneCount = habits.count { it.completedToday }
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .clickable(openTodayAction),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Habits",
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(
                            color = textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = "$doneCount/${habits.size}",
                        style = TextStyle(
                            color = accentProvider,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }

            if (visible.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .cornerRadius(16.dp)
                        .background(tileFill)
                        .clickable(openTodayAction)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (is1x1) "Add" else "Tap to add habits",
                        style = TextStyle(color = textSecondary, fontSize = 12.sp),
                    )
                }
            } else {
                val rows = visible.chunked(cols)
                val rowHeightDp = availH.value / rows.size.coerceAtLeast(1)
                val showTwoLines = rowHeightDp >= 58f
                val showStreak = rowHeightDp >= 54f && (w.value / cols) >= 100f

                rows.forEach { rowItems ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowItems.forEach { habit ->
                            Box(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .fillMaxHeight()
                                    .padding(3.dp),
                            ) {
                                Column(
                                    modifier = GlanceModifier
                                        .fillMaxSize()
                                        .cornerRadius(16.dp)
                                        .background(if (habit.completedToday) tileDoneFill else tileFill)
                                        .clickable(
                                            actionRunCallback<ToggleWidgetHabitAction>(
                                                actionParametersOf(HabitIdParamKey to habit.id),
                                            ),
                                        )
                                        .padding(
                                            horizontal = if (is1x1) 6.dp else 10.dp,
                                            vertical = if (is1x1) 4.dp else 8.dp,
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = GlanceModifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (habit.completedToday) "✓" else "○",
                                            style = TextStyle(
                                                color = if (habit.completedToday) accentProvider else textSecondary,
                                                fontSize = if (is1x1) 12.sp else 13.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                        Spacer(GlanceModifier.width(5.dp))
                                        Text(
                                            text = habit.title,
                                            modifier = GlanceModifier.defaultWeight(),
                                            maxLines = if (showTwoLines) 2 else 1,
                                            style = TextStyle(
                                                color = if (habit.completedToday) textSecondary else textPrimary,
                                                fontSize = if (is1x1) 11.sp else 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                textDecoration = if (habit.completedToday) {
                                                    TextDecoration.LineThrough
                                                } else {
                                                    TextDecoration.None
                                                },
                                            ),
                                        )
                                    }
                                    if (showStreak && habit.currentStreak > 0) {
                                        Text(
                                            text = "${habit.currentStreak}d streak",
                                            maxLines = 1,
                                            style = TextStyle(
                                                color = accentProvider,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(GlanceModifier.defaultWeight())
                        }
                    }
                }
            }
        }
    }
}
