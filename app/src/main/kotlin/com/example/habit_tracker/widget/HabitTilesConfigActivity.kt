package com.example.habit_tracker.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import com.example.habit_tracker.data.HabitDatabase
import com.example.habit_tracker.data.PrefsStore
import com.example.habit_tracker.data.ThemeModePref
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisCard
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.core.irisDarkColors
import dev.irisui.core.irisLightColors
import dev.irisui.inputs.IrisCheckbox
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset
import dev.irisui.ui.IrisApp
import kotlinx.coroutines.launch

class HabitTilesConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setResult(RESULT_CANCELED)
        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val prefs = PrefsStore(this).load()
        val configStore = WidgetConfigStore(this)
        val dao = HabitDatabase.getInstance(this).habitDao()

        setContent {
            val systemDark = isSystemInDarkTheme()
            val isDark = when (prefs.themeMode) {
                ThemeModePref.SYSTEM -> systemDark
                ThemeModePref.LIGHT -> false
                ThemeModePref.DARK -> true
            }
            val accent = Color(prefs.accentColor)
            val onAccent = if (accent.luminance() > 0.5f) Color.Black else Color.White
            val basePalette = if (isDark) irisDarkColors() else irisLightColors()
            val customColors = basePalette.copy(
                accent = accent,
                onAccent = onAccent,
                accentText = accent,
            )

            IrisApp(darkTheme = isDark, colors = customColors) {
                val scope = rememberCoroutineScope()
                val activeHabits by dao.observeActiveHabits().collectAsState(initial = emptyList())
                val preselected = remember { configStore.getSelectedHabitIds(appWidgetId) }
                val selectedIds = remember(activeHabits) {
                    mutableStateListOf<Int>().apply {
                        if (preselected != null && preselected.isNotEmpty()) {
                            addAll(preselected.filter { id -> activeHabits.any { it.id == id } })
                        } else {
                            addAll(activeHabits.map { it.id })
                        }
                    }
                }
                val listState = rememberLazyListState()

                IrisLargeTitleScaffold(
                    title = "Habit Tiles Widget",
                    subtitle = "Choose habits shown on your home screen",
                    scrollOffset = listState.titleScrollOffset(),
                    navigationIcon = { IrisBackButton(onClick = { finish() }) },
                ) { padding ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = padding,
                    ) {
                        item { LargeTitle() }
                        item { IrisSectionHeader("Select Habits", topPadding = 12.dp) }
                        item {
                            Box(Modifier.padding(horizontal = 16.dp)) {
                                if (activeHabits.isEmpty()) {
                                    IrisCard(Modifier.fillMaxWidth()) {
                                        IrisText(
                                            "No active habits yet—add habits in Today and the widget will populate automatically.",
                                            style = IrisTheme.typography.bodySmall,
                                            color = IrisTheme.colors.contentSecondary,
                                        )
                                    }
                                } else {
                                    IrisGroupedList {
                                        activeHabits.forEach { habit ->
                                            item {
                                                val checked = selectedIds.contains(habit.id)
                                                IrisListItem(
                                                    headline = habit.title,
                                                    supporting = habit.reminderTime.takeIf { it.isNotBlank() },
                                                    trailing = {
                                                        IrisCheckbox(
                                                            checked = checked,
                                                            onCheckedChange = { next ->
                                                                if (next && !checked) {
                                                                    selectedIds.add(habit.id)
                                                                } else if (!next) {
                                                                    selectedIds.remove(habit.id)
                                                                }
                                                            },
                                                        )
                                                    },
                                                    onClick = {
                                                        if (checked) {
                                                            selectedIds.remove(habit.id)
                                                        } else {
                                                            selectedIds.add(habit.id)
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    IrisSecondaryButton(
                                        text = "Use Top Active",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            configStore.setSelectedHabitIds(appWidgetId, null)
                                            scope.launch {
                                                HabitTilesWidget().updateAll(this@HabitTilesConfigActivity)
                                                setResult(
                                                    RESULT_OK,
                                                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                                                )
                                                finish()
                                            }
                                        },
                                    )
                                    IrisPrimaryButton(
                                        text = "Save Widget",
                                        modifier = Modifier.weight(1f),
                                        glow = false,
                                        onClick = {
                                            val chosen = if (selectedIds.size == activeHabits.size) {
                                                null
                                            } else {
                                                selectedIds.toList()
                                            }
                                            configStore.setSelectedHabitIds(appWidgetId, chosen)
                                            scope.launch {
                                                HabitTilesWidget().updateAll(this@HabitTilesConfigActivity)
                                                setResult(
                                                    RESULT_OK,
                                                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                                                )
                                                finish()
                                            }
                                        },
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
