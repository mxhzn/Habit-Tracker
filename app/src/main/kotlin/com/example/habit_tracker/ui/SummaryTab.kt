package com.example.habit_tracker.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habit_tracker.data.HabitItem
import com.example.habit_tracker.data.HabitStats
import dev.irisui.content.IrisCard
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.irisClickable
import java.time.LocalDate
import kotlin.math.roundToInt

private val QUOTES = listOf(
    "Small daily improvements over time lead to stunning results.",
    "Discipline is choosing between what you want now and what you want most.",
    "You do not rise to the level of your goals; you fall to the level of your systems.",
    "Consistency beats intensity every single time.",
    "Focus on being 1% better today than you were yesterday.",
)

private val DAY_LETTERS = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun SummaryTab(
    habits: List<HabitItem>,
    logsByHabit: Map<Int, Set<String>>,
    contentPadding: PaddingValues,
) {
    val colors = IrisTheme.colors
    val today = LocalDate.now()
    val quote = remember { QUOTES.random() }
    var showAllStreaks by remember { mutableStateOf(false) }
    var expandedHabitId by remember { mutableStateOf<Int?>(null) }

    val rates = remember(habits, logsByHabit, today) {
        HabitStats.computeRates(habits, logsByHabit, today)
    }
    val earliest = remember(habits, logsByHabit) {
        HabitStats.earliestDate(habits, logsByHabit)
    }
    val sorted = remember(habits) {
        habits.sortedByDescending { it.currentStreak }
    }
    val visibleStreaks = if (showAllStreaks) sorted else sorted.take(6)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IrisText("Summary", style = IrisTheme.typography.largeTitle)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IrisText("Streaks", style = IrisTheme.typography.title)
                if (sorted.size > 6) {
                    IrisText(
                        text = if (showAllStreaks) "Show less" else "Show all (${sorted.size})",
                        modifier = Modifier
                            .clip(IrisTheme.shapes.pill)
                            .irisClickable(onClick = { showAllStreaks = !showAllStreaks })
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        style = IrisTheme.typography.chip.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                    )
                }
            }
        }

        if (sorted.isEmpty()) {
            item {
                IrisCard(Modifier.fillMaxWidth()) {
                    IrisText(
                        "Add habits in Today to start building streaks.",
                        style = IrisTheme.typography.bodySmall,
                        color = colors.contentSecondary,
                    )
                }
            }
        } else {
            val pairCount = (visibleStreaks.size + 1) / 2
            items(pairCount) { rowIndex ->
                val left = visibleStreaks[rowIndex * 2]
                val right = visibleStreaks.getOrNull(rowIndex * 2 + 1)
                val expanded = when (expandedHabitId) {
                    left.id -> left
                    right?.id -> right
                    else -> null
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StreakCard(
                            habit = left,
                            isOpen = expandedHabitId == left.id,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                expandedHabitId = if (expandedHabitId == left.id) null else left.id
                            },
                        )
                        if (right != null) {
                            StreakCard(
                                habit = right,
                                isOpen = expandedHabitId == right.id,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    expandedHabitId = if (expandedHabitId == right.id) null else right.id
                                },
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    if (expanded != null) {
                        ThirtyDayDotsCard(
                            habit = expanded,
                            doneDates = logsByHabit[expanded.id].orEmpty(),
                            today = today,
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            IrisText("Achievement", style = IrisTheme.typography.title)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RateTile("Daily", "${rates.daily}%", Modifier.weight(1f))
                RateTile("Weekly", "${rates.weekly}%", Modifier.weight(1f))
                RateTile("Monthly", "${rates.monthly}%", Modifier.weight(1f))
            }
        }

        item {
            SevenDayChartCard(
                habits = habits,
                logsByHabit = logsByHabit,
                earliest = earliest,
                today = today,
            )
        }

        item {
            Spacer(Modifier.height(6.dp))
            IrisText(
                text = "“$quote”",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = IrisTheme.typography.caption.copy(fontStyle = FontStyle.Italic),
                color = colors.contentTertiary,
            )
        }
    }
}

@Composable
private fun StreakCard(
    habit: HabitItem,
    isOpen: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = IrisTheme.colors
    val bg = if (isOpen) {
        colors.accent.copy(alpha = if (colors.isDark) 0.12f else 0.09f).compositeOver(colors.surface)
    } else {
        colors.surface
    }
    IrisCard(
        modifier = modifier.then(
            if (isOpen) {
                Modifier.border(1.1.dp, colors.accent.copy(alpha = 0.45f), IrisTheme.shapes.card)
            } else {
                Modifier
            },
        ),
        color = bg,
        onClick = onClick,
        contentPadding = PaddingValues(15.dp),
    ) {
        IrisText(
            text = habit.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = IrisTheme.typography.headline,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IrisIcon(AppIcons.Flame, contentDescription = null, tint = colors.accent, size = 16.dp)
            Spacer(Modifier.width(3.dp))
            IrisText(
                "${habit.currentStreak}d",
                style = IrisTheme.typography.label.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.width(10.dp))
            IrisIcon(AppIcons.Trophy, contentDescription = null, tint = colors.contentSecondary, size = 15.dp)
            Spacer(Modifier.width(3.dp))
            IrisText(
                "${habit.bestStreak}d",
                style = IrisTheme.typography.bodySmall,
                color = colors.contentSecondary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThirtyDayDotsCard(
    habit: HabitItem,
    doneDates: Set<String>,
    today: LocalDate,
) {
    val colors = IrisTheme.colors
    IrisCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
    ) {
        IrisText(
            "${habit.title} · Last 30 days",
            style = IrisTheme.typography.caption,
            color = colors.contentSecondary,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (idx in 0 until 30) {
                val d = today.minusDays((29 - idx).toLong())
                val hit = doneDates.contains(HabitStats.dateKey(d))
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (hit) colors.accent else colors.surfaceVariant),
                )
            }
        }
    }
}

@Composable
private fun RateTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = IrisTheme.colors
    IrisCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            IrisText(
                text = value,
                style = IrisTheme.typography.title.copy(fontWeight = FontWeight.Bold),
                color = colors.accent,
            )
            Spacer(Modifier.height(4.dp))
            IrisText(
                text = label,
                style = IrisTheme.typography.bodySmall,
                color = colors.contentSecondary,
            )
        }
    }
}

@Composable
private fun SevenDayChartCard(
    habits: List<HabitItem>,
    logsByHabit: Map<Int, Set<String>>,
    earliest: LocalDate?,
    today: LocalDate,
) {
    val colors = IrisTheme.colors

    fun dayRatio(day: LocalDate): Float? {
        if (habits.isEmpty()) return null
        if (earliest != null && day.isBefore(earliest)) return null
        val key = HabitStats.dateKey(day)
        var done = 0
        var active = 0
        for (h in habits) {
            if (h.createdAt.isEmpty() || h.createdAt <= key) {
                active++
                if (logsByHabit[h.id]?.contains(key) == true) done++
            }
        }
        return if (active == 0) null else (done.toFloat() / active.toFloat()).coerceIn(0f, 1f)
    }

    IrisCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        IrisText("Last 7 Days", style = IrisTheme.typography.headline)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            for (idx in 0 until 7) {
                val d = today.minusDays((6 - idx).toLong())
                val ratio = dayRatio(d)
                val isToday = idx == 6
                val label = if (ratio == null) "–" else "${(ratio * 100f).roundToInt()}%"
                val targetHeight = if (ratio == null || ratio <= 0f) {
                    0.dp
                } else {
                    (68f * ratio).coerceIn(8f, 68f).dp
                }
                val animHeight by animateDpAsState(
                    targetValue = targetHeight,
                    animationSpec = tween(durationMillis = 300),
                    label = "bar_$idx",
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IrisText(
                        label,
                        style = IrisTheme.typography.caption.copy(fontSize = 10.sp),
                        color = colors.contentTertiary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(68.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceVariant),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(animHeight)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isToday) colors.accent else colors.accent.copy(alpha = 0.65f),
                                ),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    IrisText(
                        text = DAY_LETTERS[d.dayOfWeek.value - 1],
                        style = IrisTheme.typography.caption.copy(
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (isToday) colors.content else colors.contentSecondary,
                    )
                }
            }
        }
    }
}
