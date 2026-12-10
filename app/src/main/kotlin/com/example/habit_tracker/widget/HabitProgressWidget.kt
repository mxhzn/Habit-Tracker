package com.example.habit_tracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.habit_tracker.data.HabitDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HabitProgressWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = HabitDatabase.getInstance(context).habitDao()
        val initialHabits = withContext(Dispatchers.IO) { dao.getActiveHabits() }
        val initialLogs = withContext(Dispatchers.IO) { dao.getAllLogs() }

        provideContent {
            val activeHabits by dao.observeActiveHabits().collectAsState(initial = initialHabits)
            val logs by dao.observeLogs().collectAsState(initial = initialLogs)
            val tick by WidgetSignalBus.refreshTick.collectAsState()
            val snapshot = remember(activeHabits, logs, tick) {
                buildWidgetSnapshot(context, activeHabits, logs)
            }
            HabitProgressContent(snapshot)
        }
    }
}

@Composable
private fun HabitProgressContent(snapshot: WidgetSnapshot) {
    val context = LocalContext.current
    val size = LocalSize.current
    val w = size.width
    val h = size.height

    val accent = snapshot.accentColor
    val accentArgb = colorToArgb(accent)
    val bgColor = if (snapshot.isDark) Color(0xD811151E) else Color(0xEBFFFFFF)
    val cardFill = if (snapshot.isDark) Color(0x1CFFFFFF) else Color(0x10000000)
    val cardDoneFill = accent.copy(alpha = if (snapshot.isDark) 0.22f else 0.16f)
    val textPrimary = ColorProvider(if (snapshot.isDark) Color(0xF0FFFFFF) else Color(0xE6000000))
    val textSecondary = ColorProvider(if (snapshot.isDark) Color(0x99FFFFFF) else Color(0x8A000000))
    val accentProvider = ColorProvider(accent)
    val trackArgb = if (snapshot.isDark) 0x33FFFFFF else 0x22000000

    val is1x1 = w < 115.dp && h < 115.dp
    val isShortWide = h < 115.dp && w >= 115.dp
    val isCompactSquare = w < 220.dp && h >= 115.dp

    val openTodayAction = actionStartActivity(openTodayIntent(context))
    val openSummaryAction = actionStartActivity(openSummaryIntent(context))

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(22.dp)
            .background(bgColor)
            .padding(if (is1x1) 8.dp else 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            is1x1 -> {
                val ringDp = (minOf(w.value, h.value) - 18f).coerceIn(44f, 72f).dp
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .clickable(openSummaryAction),
                    contentAlignment = Alignment.Center,
                ) {
                    ProgressRingView(
                        ringSize = ringDp,
                        done = snapshot.done,
                        total = snapshot.total,
                        pct = snapshot.pct,
                        accentArgb = accentArgb,
                        trackArgb = trackArgb,
                        textProvider = textPrimary,
                        fontSizeSp = if (ringDp >= 58.dp) 14f else 12f,
                        onClick = openSummaryAction,
                    )
                }
            }

            isShortWide -> {
                val ringDp = (h.value - 20f).coerceIn(42f, 64f).dp
                val maxChips = when {
                    w >= 300.dp -> 3
                    w >= 210.dp -> 2
                    else -> 0
                }
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = GlanceModifier.padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProgressRingView(
                            ringSize = ringDp,
                            done = snapshot.done,
                            total = snapshot.total,
                            pct = snapshot.pct,
                            accentArgb = accentArgb,
                            trackArgb = trackArgb,
                            textProvider = textPrimary,
                            fontSizeSp = 12f,
                            onClick = openSummaryAction,
                        )
                        Spacer(GlanceModifier.width(10.dp))
                        Column(modifier = GlanceModifier.clickable(openTodayAction)) {
                            Text(
                                text = "Daily ${snapshot.pct}%",
                                style = TextStyle(
                                    color = accentProvider,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Text(
                                text = "${snapshot.done}/${snapshot.total} done",
                                style = TextStyle(color = textSecondary, fontSize = 11.sp),
                            )
                        }
                    }

                    if (maxChips > 0 && snapshot.habits.isNotEmpty()) {
                        Row(
                            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            snapshot.habits.take(maxChips).forEach { habit ->
                                Box(
                                    modifier = GlanceModifier
                                        .defaultWeight()
                                        .fillMaxHeight()
                                        .padding(horizontal = 3.dp, vertical = 4.dp)
                                        .cornerRadius(14.dp)
                                        .background(if (habit.completedToday) cardDoneFill else cardFill)
                                        .clickable(
                                            actionRunCallback<ToggleWidgetHabitAction>(
                                                actionParametersOf(HabitIdParamKey to habit.id),
                                            ),
                                        )
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = "${if (habit.completedToday) "✓" else "○"} ${habit.title}",
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = if (habit.completedToday) textSecondary else textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = if (habit.completedToday) {
                                                TextDecoration.LineThrough
                                            } else {
                                                TextDecoration.None
                                            },
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            isCompactSquare -> {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProgressRingView(
                            ringSize = 46.dp,
                            done = snapshot.done,
                            total = snapshot.total,
                            pct = snapshot.pct,
                            accentArgb = accentArgb,
                            trackArgb = trackArgb,
                            textProvider = textPrimary,
                            fontSizeSp = 12f,
                            onClick = openSummaryAction,
                        )
                        Spacer(GlanceModifier.width(10.dp))
                        Column(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .clickable(openTodayAction),
                        ) {
                            Text(
                                text = "Daily ${snapshot.pct}%",
                                style = TextStyle(
                                    color = accentProvider,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Text(
                                text = "${snapshot.done} of ${snapshot.total} done",
                                style = TextStyle(color = textSecondary, fontSize = 11.sp),
                            )
                        }
                    }

                    HabitChecklistArea(
                        habits = snapshot.habits,
                        cardFill = cardFill,
                        cardDoneFill = cardDoneFill,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        accentProvider = accentProvider,
                        onEmptyOpen = openTodayAction,
                        compact = true,
                    )
                }
            }

            else -> {
                val isTall = h >= 260.dp
                val ringDp = if (isTall) 60.dp else 52.dp
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(bottom = if (isTall) 12.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProgressRingView(
                            ringSize = ringDp,
                            done = snapshot.done,
                            total = snapshot.total,
                            pct = snapshot.pct,
                            accentArgb = accentArgb,
                            trackArgb = trackArgb,
                            textProvider = textPrimary,
                            fontSizeSp = if (isTall) 14f else 13f,
                            onClick = openSummaryAction,
                        )
                        Spacer(GlanceModifier.width(12.dp))
                        Row(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .clickable(openTodayAction),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = "Today",
                                    style = TextStyle(
                                        color = textPrimary,
                                        fontSize = if (isTall) 18.sp else 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                Text(
                                    text = if (snapshot.total == 0) {
                                        "Tap to add your first habit"
                                    } else {
                                        "${snapshot.done} of ${snapshot.total} completed"
                                    },
                                    style = TextStyle(color = textSecondary, fontSize = 12.sp),
                                )
                            }
                            Box(
                                modifier = GlanceModifier
                                    .cornerRadius(99.dp)
                                    .background(accent.copy(alpha = 0.20f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = "${snapshot.pct}%",
                                    style = TextStyle(
                                        color = accentProvider,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }

                    HabitChecklistArea(
                        habits = snapshot.habits,
                        cardFill = cardFill,
                        cardDoneFill = cardDoneFill,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        accentProvider = accentProvider,
                        onEmptyOpen = openTodayAction,
                        compact = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressRingView(
    ringSize: Dp,
    done: Int,
    total: Int,
    pct: Int,
    accentArgb: Int,
    trackArgb: Int,
    textProvider: ColorProvider,
    fontSizeSp: Float,
    onClick: Action,
) {
    val bmp = remember(ringSize, pct, accentArgb, trackArgb) {
        renderRingBitmap(
            sizePx = (ringSize.value * 3f).toInt().coerceAtLeast(96),
            progress = pct / 100f,
            accentArgb = accentArgb,
            trackArgb = trackArgb,
            strokePx = 14f,
        )
    }
    Box(
        modifier = GlanceModifier
            .size(ringSize)
            .clickable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(bmp),
            contentDescription = "$done of $total completed",
            modifier = GlanceModifier.fillMaxSize(),
        )
        Text(
            text = "$done/$total",
            style = TextStyle(
                color = textProvider,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun ColumnScope.HabitChecklistArea(
    habits: List<WidgetHabit>,
    cardFill: Color,
    cardDoneFill: Color,
    textPrimary: ColorProvider,
    textSecondary: ColorProvider,
    accentProvider: ColorProvider,
    onEmptyOpen: Action,
    compact: Boolean,
) {
    if (habits.isEmpty()) {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .cornerRadius(16.dp)
                .background(cardFill)
                .clickable(onEmptyOpen)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Tap to add habits in Today",
                style = TextStyle(color = textSecondary, fontSize = 12.sp),
            )
        }
        return
    }

    LazyColumn(
        modifier = GlanceModifier
            .fillMaxWidth()
            .defaultWeight(),
    ) {
        items(habits, itemId = { it.id.toLong() }) { habit ->
            val toggleAction = actionRunCallback<ToggleWidgetHabitAction>(
                actionParametersOf(HabitIdParamKey to habit.id),
            )
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(bottom = if (compact) 5.dp else 7.dp),
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(14.dp)
                        .background(if (habit.completedToday) cardDoneFill else cardFill)
                        .clickable(toggleAction)
                        .padding(
                            horizontal = if (compact) 10.dp else 12.dp,
                            vertical = if (compact) 7.dp else 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(if (compact) 18.dp else 22.dp)
                            .cornerRadius(99.dp)
                            .background(
                                if (habit.completedToday) Color(0x336EE7B7) else Color(0x20FFFFFF),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (habit.completedToday) "✓" else "○",
                            style = TextStyle(
                                color = if (habit.completedToday) accentProvider else textSecondary,
                                fontSize = if (compact) 11.sp else 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    Spacer(GlanceModifier.width(if (compact) 8.dp else 10.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = habit.title,
                            maxLines = 1,
                            style = TextStyle(
                                color = if (habit.completedToday) textSecondary else textPrimary,
                                fontSize = if (compact) 12.sp else 14.sp,
                                fontWeight = FontWeight.Medium,
                                textDecoration = if (habit.completedToday) {
                                    TextDecoration.LineThrough
                                } else {
                                    TextDecoration.None
                                },
                            ),
                        )
                        if (!compact && habit.reminderTime.isNotBlank()) {
                            Text(
                                text = habit.reminderTime,
                                style = TextStyle(color = textSecondary, fontSize = 10.sp),
                            )
                        }
                    }
                    if (!compact && habit.currentStreak > 0) {
                        Text(
                            text = "${habit.currentStreak}d",
                            style = TextStyle(
                                color = accentProvider,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }
    }
}
