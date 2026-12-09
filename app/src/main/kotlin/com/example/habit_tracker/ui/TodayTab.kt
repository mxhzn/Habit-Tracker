package com.example.habit_tracker.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habit_tracker.data.HabitItem
import com.example.habit_tracker.data.HabitStats
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.content.IrisCard
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.TouchMotionDefaults
import dev.irisui.effects.irisClickable
import dev.irisui.effects.touchMotion
import dev.irisui.inputs.IrisCircularProgress
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val WEEKDAY_INITIALS = listOf("M", "T", "W", "T", "F", "S", "S")
private val DATE_TITLE_FMT = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
private val MONTH_YEAR_FMT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

private fun mondayOf(date: LocalDate): LocalDate =
    date.minusDays((date.dayOfWeek.value - 1).toLong())

private fun greetingText(userName: String): String {
    val hour = LocalTime.now().hour
    val base = when {
        hour < 12 -> "Good Morning"
        hour < 17 -> "Good Afternoon"
        else -> "Good Evening"
    }
    val trimmed = userName.trim()
    return if (trimmed.isEmpty()) base else "$base, $trimmed"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayTab(
    userName: String,
    selectedDate: LocalDate,
    habits: List<HabitItem>,
    logsByHabit: Map<Int, Set<String>>,
    contentPadding: PaddingValues,
    onSelectDate: (LocalDate) -> Unit,
    onToggleHabit: (HabitItem) -> Unit,
    onEditHabit: (HabitItem) -> Unit,
    onDeleteHabit: (HabitItem) -> Unit,
) {
    val colors = IrisTheme.colors
    val haptics = LocalColorOSHaptics.current
    val today = LocalDate.now()
    val isToday = selectedDate == today
    var weekStart by remember(selectedDate) { mutableStateOf(mondayOf(selectedDate)) }
    var showDatePicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val doneCount = habits.count { it.completedOnDate }

    fun shiftWeek(deltaWeeks: Long) {
        val nextStart = weekStart.plusWeeks(deltaWeeks)
        if (nextStart.isAfter(today)) return
        haptics.perform(IrisHaptic.Selection)
        weekStart = nextStart
        val candidate = selectedDate.plusWeeks(deltaWeeks)
        onSelectDate(if (candidate.isAfter(today)) today else candidate)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth()) {
                IrisText(
                    text = greetingText(userName),
                    style = IrisTheme.typography.chip.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        IrisText(
                            text = if (isToday) "Today" else selectedDate.format(DATE_TITLE_FMT),
                            style = IrisTheme.typography.largeTitle,
                        )
                        IrisText(
                            text = if (habits.isEmpty()) {
                                "Tap + to add a goal"
                            } else {
                                "$doneCount of ${habits.size} completed"
                            },
                            style = IrisTheme.typography.subtitleSmall,
                            color = colors.contentSecondary,
                        )
                    }
                    if (!isToday) {
                        Box(
                            modifier = Modifier
                                .touchMotion(shape = IrisTheme.shapes.pill)
                                .clip(IrisTheme.shapes.pill)
                                .background(colors.surface)
                                .border(0.8.dp, colors.divider, IrisTheme.shapes.pill)
                                .irisClickable(onClick = {
                                    weekStart = mondayOf(today)
                                    onSelectDate(today)
                                })
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            IrisText(
                                "Today",
                                style = IrisTheme.typography.chip.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accent,
                            )
                        }
                    }
                }
            }
        }

        item {
            var dragSum by remember { mutableFloatStateOf(0f) }
            IrisCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(weekStart, selectedDate) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragSum = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragSum += dragAmount },
                            onDragEnd = {
                                if (dragSum < -90f) shiftWeek(1L)
                                else if (dragSum > 90f) shiftWeek(-1L)
                            },
                        )
                    },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IrisIconButton(
                        icon = AppIcons.ChevronLeft,
                        onClick = { shiftWeek(-1L) },
                        contentDescription = "Previous week",
                        style = IconButtonStyle.Plain,
                        size = 32.dp,
                        tint = colors.contentSecondary,
                    )
                    Row(
                        modifier = Modifier
                            .clip(IrisTheme.shapes.pill)
                            .irisClickable(onClick = { showDatePicker = true })
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IrisText(
                            selectedDate.format(MONTH_YEAR_FMT),
                            style = IrisTheme.typography.chip.copy(fontWeight = FontWeight.SemiBold),
                        )
                        IrisIcon(
                            AppIcons.ChevronDown,
                            contentDescription = "Pick date",
                            tint = colors.accent,
                            size = 16.dp,
                        )
                    }
                    IrisIconButton(
                        icon = IrisIcons.ChevronRight,
                        onClick = { shiftWeek(1L) },
                        enabled = !weekStart.plusWeeks(1L).isAfter(today),
                        contentDescription = "Next week",
                        style = IconButtonStyle.Plain,
                        size = 32.dp,
                        tint = colors.contentSecondary,
                    )
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    for (i in 0 until 7) {
                        val day = weekStart.plusDays(i.toLong())
                        val isSel = day == selectedDate
                        val isFuture = day.isAfter(today)
                        val dayKey = HabitStats.dateKey(day)
                        val total = habits.size
                        val dayDone = if (total == 0 || isFuture) 0 else {
                            habits.count { h -> logsByHabit[h.id]?.contains(dayKey) == true }
                        }
                        val ratio = if (total == 0 || isFuture) 0f else (dayDone.toFloat() / total.toFloat()).coerceIn(0f, 1f)

                        Column(
                            modifier = Modifier
                                .width(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSel) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (isSel) colors.accent else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .then(
                                    if (!isFuture) {
                                        Modifier.irisClickable(
                                            haptic = IrisHaptic.Selection,
                                            onClick = { onSelectDate(day) },
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            IrisText(
                                text = WEEKDAY_INITIALS[i],
                                style = IrisTheme.typography.caption,
                                color = if (isFuture) colors.contentTertiary else colors.contentSecondary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                                IrisCircularProgress(
                                    progress = ratio,
                                    size = 26.dp,
                                    strokeWidth = 2.4.dp,
                                )
                                IrisText(
                                    text = "${day.dayOfMonth}",
                                    style = IrisTheme.typography.caption.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isFuture) colors.contentTertiary else colors.content,
                                )
                            }
                        }
                    }
                }
            }
        }

        items(habits, key = { it.id }) { habit ->
            val cardColor = if (habit.completedOnDate) {
                colors.accent.copy(alpha = if (colors.isDark) 0.12f else 0.09f).compositeOver(colors.surface)
            } else {
                colors.surface
            }
            val borderColor = if (habit.completedOnDate) {
                colors.accent.copy(alpha = 0.45f)
            } else {
                colors.divider.copy(alpha = 0.4f)
            }
            val interactionSource = remember { MutableInteractionSource() }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .touchMotion(
                        shape = IrisTheme.shapes.card,
                        dragAxes = TouchDragAxes.None,
                        claimAxes = TouchDragAxes.None,
                        highlight = colors.pressOverlay.copy(alpha = 1f),
                        highlightAlpha = colors.pressOverlay.alpha,
                        highlightIn = TouchMotionDefaults.RowHighlightIn,
                        highlightOut = TouchMotionDefaults.RowHighlightOut,
                    )
                    .clip(IrisTheme.shapes.card)
                    .background(cardColor)
                    .border(
                        width = if (habit.completedOnDate) 1.1.dp else 0.6.dp,
                        color = borderColor,
                        shape = IrisTheme.shapes.card,
                    )
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            haptics.perform(IrisHaptic.Tap)
                            onToggleHabit(habit)
                        },
                        onLongClick = {
                            haptics.perform(IrisHaptic.Edge)
                            onDeleteHabit(habit)
                        },
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IrisIcon(
                    imageVector = if (habit.completedOnDate) AppIcons.CheckCircle else AppIcons.RadioUnchecked,
                    contentDescription = if (habit.completedOnDate) "Completed" else "Incomplete",
                    tint = if (habit.completedOnDate) colors.accent else colors.contentTertiary,
                    size = 24.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    IrisText(
                        text = habit.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = IrisTheme.typography.headline.copy(
                            textDecoration = if (habit.completedOnDate) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (habit.completedOnDate) colors.contentSecondary else colors.content,
                    )
                    if (habit.reminderTime.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IrisIcon(
                                IrisIcons.Bell,
                                contentDescription = null,
                                tint = colors.accent,
                                size = 12.dp,
                            )
                            IrisText(
                                habit.reminderTime,
                                style = IrisTheme.typography.caption,
                                color = colors.contentSecondary,
                            )
                        }
                    }
                }
                IrisIconButton(
                    icon = AppIcons.Edit,
                    onClick = { onEditHabit(habit) },
                    contentDescription = "Edit habit",
                    style = IconButtonStyle.Plain,
                    size = 34.dp,
                    tint = colors.contentTertiary,
                )
                Spacer(Modifier.width(4.dp))
                IrisIcon(
                    AppIcons.Flame,
                    contentDescription = null,
                    tint = colors.accent,
                    size = 16.dp,
                )
                Spacer(Modifier.width(3.dp))
                IrisText(
                    "${habit.currentStreak}d",
                    style = IrisTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }

    IrisDatePickerDialog(
        visible = showDatePicker,
        selectedDate = selectedDate,
        onDateSelected = { picked ->
            showDatePicker = false
            weekStart = mondayOf(picked)
            onSelectDate(picked)
        },
        onDismissRequest = { showDatePicker = false },
    )
}
