package com.example.habit_tracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habit_tracker.data.FirstDayOfWeekPref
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
import dev.irisui.effects.ReorderableColumn
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.TouchMotionDefaults
import dev.irisui.effects.irisClickable
import dev.irisui.effects.physicsDrag
import dev.irisui.effects.touchMotion
import dev.irisui.inputs.IrisCircularProgress
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI

private val MONDAY_INITIALS = listOf("M", "T", "W", "T", "F", "S", "S")
private val SUNDAY_INITIALS = listOf("S", "M", "T", "W", "T", "F", "S")
private val DATE_TITLE_FMT = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
private val MONTH_YEAR_FMT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

private fun weekStartOf(date: LocalDate, firstDay: FirstDayOfWeekPref): LocalDate = when (firstDay) {
    FirstDayOfWeekPref.MONDAY -> date.minusDays((date.dayOfWeek.value - 1).toLong())
    FirstDayOfWeekPref.SUNDAY -> date.minusDays((date.dayOfWeek.value % 7).toLong())
}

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

private fun springOmegaSq(seconds: Float): Float {
    val omega = (2.0 * PI / seconds).toFloat()
    return omega * omega
}

@Composable
private fun RoundHabitCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IrisTheme.colors
    val haptics = LocalColorOSHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.accent.copy(alpha = 0f),
        animationSpec = spring(1f, springOmegaSq(0.28f)),
        label = "roundCheckFill",
    )
    val ringColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.contentTertiary,
        animationSpec = spring(1f, springOmegaSq(0.28f)),
        label = "roundCheckRing",
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(1f, springOmegaSq(0.32f)),
        label = "roundCheckProgress",
    )

    Box(
        modifier = modifier
            .size(32.dp)
            .touchMotion(
                shape = CircleShape,
                dragAxes = TouchDragAxes.None,
                claimAxes = TouchDragAxes.None,
                highlightAlpha = 0f,
            )
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                interactionSource = interaction,
                indication = null,
                onValueChange = { next ->
                    haptics.perform(IrisHaptic.Tap)
                    onCheckedChange(next)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val strokePx = 1.8.dp.toPx()
            val radius = size.minDimension / 2f
            drawCircle(color = fill, radius = radius)
            if (checkProgress < 1f) {
                drawCircle(
                    color = ringColor,
                    radius = radius - strokePx / 2f,
                    style = Stroke(width = strokePx),
                )
            }
            if (checkProgress > 0f) {
                val w = size.width
                val path = Path().apply {
                    moveTo(0.26f * w, 0.52f * w)
                    lineTo(0.44f * w, 0.69f * w)
                    lineTo(0.75f * w, 0.34f * w)
                }
                val measure = PathMeasure().apply { setPath(path, false) }
                val partial = Path()
                measure.getSegment(0f, measure.length * checkProgress, partial, true)
                drawPath(
                    path = partial,
                    color = colors.onAccent,
                    style = Stroke(
                        width = 1.9.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

@Composable
fun TodayTab(
    userName: String,
    selectedDate: LocalDate,
    firstDayOfWeek: FirstDayOfWeekPref,
    habits: List<HabitItem>,
    logsByHabit: Map<Int, Set<String>>,
    contentPadding: PaddingValues,
    onSelectDate: (LocalDate) -> Unit,
    onToggleHabit: (HabitItem) -> Unit,
    onEditHabit: (HabitItem) -> Unit,
    onMoveHabit: (fromIndex: Int, toIndex: Int) -> Unit,
) {
    val colors = IrisTheme.colors
    val haptics = LocalColorOSHaptics.current
    val today = LocalDate.now()
    val isToday = selectedDate == today
    var weekStart by remember(selectedDate, firstDayOfWeek) {
        mutableStateOf(weekStartOf(selectedDate, firstDayOfWeek))
    }
    var showDatePicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val doneCount = habits.count { it.completedOnDate }
    val weekdayLabels = if (firstDayOfWeek == FirstDayOfWeekPref.MONDAY) MONDAY_INITIALS else SUNDAY_INITIALS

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
                                    weekStart = weekStartOf(today, firstDayOfWeek)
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
                                text = weekdayLabels[i],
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

        if (habits.isNotEmpty()) {
            item(key = "habits_reorder_column") {
                ReorderableColumn(
                    items = habits,
                    key = { it.id },
                    onMove = onMoveHabit,
                    dragAfterLongPress = true,
                    modifier = Modifier.fillMaxWidth(),
                ) { habit, isDragging, handle ->
                    val cardColor = if (habit.completedOnDate) {
                        colors.accent.copy(alpha = if (colors.isDark) 0.12f else 0.09f).compositeOver(colors.surface)
                    } else {
                        colors.surface
                    }
                    val borderColor = when {
                        isDragging -> colors.accent
                        habit.completedOnDate -> colors.accent.copy(alpha = 0.45f)
                        else -> colors.divider.copy(alpha = 0.4f)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(handle)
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
                                    width = if (isDragging || habit.completedOnDate) 1.2.dp else 0.6.dp,
                                    color = borderColor,
                                    shape = IrisTheme.shapes.card,
                                )
                                .irisClickable(
                                    haptic = IrisHaptic.Tap,
                                    onClick = { if (!isDragging) onToggleHabit(habit) },
                                )
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RoundHabitCheckbox(
                                checked = habit.completedOnDate,
                                onCheckedChange = { if (!isDragging) onToggleHabit(habit) },
                            )
                            Spacer(Modifier.width(10.dp))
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
                            Spacer(Modifier.width(2.dp))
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
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .physicsDrag(maxDistance = 12.dp, liftScale = 1.15f, maxTilt = 8f),
                                contentAlignment = Alignment.Center,
                            ) {
                                IrisIcon(
                                    AppIcons.DragHandle,
                                    contentDescription = "Hold and drag to reorder",
                                    tint = colors.contentTertiary,
                                    size = 16.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    IrisDatePickerDialog(
        visible = showDatePicker,
        selectedDate = selectedDate,
        firstDayOfWeek = firstDayOfWeek,
        onDateSelected = { picked ->
            showDatePicker = false
            weekStart = weekStartOf(picked, firstDayOfWeek)
            onSelectDate(picked)
        },
        onDismissRequest = { showDatePicker = false },
    )
}
