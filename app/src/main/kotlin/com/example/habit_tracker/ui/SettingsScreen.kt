package com.example.habit_tracker.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.habit_tracker.data.AppSettingsState
import com.example.habit_tracker.data.AutoBackupFrequency
import com.example.habit_tracker.data.CloudBackupState
import com.example.habit_tracker.data.FirstDayOfWeekPref
import com.example.habit_tracker.data.StartupTabPref
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.buttons.IrisTextButton
import dev.irisui.content.IrisCard
import dev.irisui.content.IrisDivider
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisListIcon
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.inputs.IrisNumberPicker
import dev.irisui.inputs.IrisSwitch
import dev.irisui.popups.IrisBottomSheet
import dev.irisui.popups.IrisDialog
import dev.irisui.popups.IrisMenuItem
import dev.irisui.popups.IrisPopupMenuBox

@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    archivedCount: Int,
    cloudState: CloudBackupState,
    cloudMessage: String?,
    contentPadding: PaddingValues,
    onOpenAppearance: () -> Unit,
    onOpenProfile: () -> Unit,
    onChangeFirstDayOfWeek: (FirstDayOfWeekPref) -> Unit,
    onChangeDefaultStartupTab: (StartupTabPref) -> Unit,
    onOpenArchivedHabits: () -> Unit,
    onToggleGlobalReminder: (Boolean) -> Unit,
    onChangeGlobalReminderTime: (String) -> Unit,
    onToggleSkipIfCompleted: (Boolean) -> Unit,
    onToggleCloudSignIn: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onChangeBackupFrequency: (AutoBackupFrequency) -> Unit,
    onCloudBackupNow: () -> Unit,
    onCloudRestoreFromDrive: () -> Unit,
    onExportJson: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenDataDetails: () -> Unit,
    onResetAllData: () -> Unit,
) {
    val colors = IrisTheme.colors
    val avatarBmp = rememberFileBitmap(settings.userAvatar)

    var firstDayMenu by remember { mutableStateOf(false) }
    var startupMenu by remember { mutableStateOf(false) }
    var frequencyMenu by remember { mutableStateOf(false) }
    var reminderTimeSheet by remember { mutableStateOf(false) }
    var confirmDriveRestore by remember { mutableStateOf(false) }
    var confirmResetAll by remember { mutableStateOf(false) }
    var showAttributionDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp,
        ),
    ) {
        item {
            IrisText("Settings", style = IrisTheme.typography.largeTitle)
            Spacer(Modifier.height(6.dp))
        }

        // 1. Appearance
        item { IrisSectionHeader("Appearance", topPadding = 14.dp) }
        item {
            IrisGroupedList(dividerStart = 56.dp) {
                item {
                    IrisListItem(
                        headline = "Theme & Appearance",
                        supporting = "Dark/Light mode, accent wheel & wallpaper",
                        leading = { IrisListIcon(AppIcons.Palette, colors.accent) },
                        showChevron = true,
                        onClick = onOpenAppearance,
                    )
                }
                item {
                    IrisListItem(
                        headline = settings.userName.ifBlank { "Offline Profile" },
                        supporting = "Name & profile photo",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (avatarBmp != null) {
                                    Image(
                                        bitmap = avatarBmp,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    )
                                } else {
                                    IrisIcon(
                                        IrisIcons.Person,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        size = 16.dp,
                                    )
                                }
                            }
                        },
                        showChevron = true,
                        onClick = onOpenProfile,
                    )
                }
            }
        }

        // 2. General
        item { IrisSectionHeader("General") }
        item {
            IrisGroupedList {
                item {
                    IrisPopupMenuBox(
                        expanded = firstDayMenu,
                        onDismissRequest = { firstDayMenu = false },
                        modifier = Modifier.fillMaxWidth(),
                        centerOnScreen = true,
                        menu = {
                            FirstDayOfWeekPref.entries.forEach { option ->
                                IrisMenuItem(
                                    text = option.label,
                                    checked = settings.firstDayOfWeek == option,
                                    onClick = { onChangeFirstDayOfWeek(option) },
                                )
                            }
                        },
                    ) {
                        IrisListItem(
                            headline = "First Day of Week",
                            value = settings.firstDayOfWeek.label,
                            showDropdown = true,
                            highlighted = firstDayMenu,
                            onClick = { firstDayMenu = true },
                        )
                    }
                }
                item {
                    IrisPopupMenuBox(
                        expanded = startupMenu,
                        onDismissRequest = { startupMenu = false },
                        modifier = Modifier.fillMaxWidth(),
                        centerOnScreen = true,
                        menu = {
                            StartupTabPref.entries.forEach { option ->
                                IrisMenuItem(
                                    text = option.label,
                                    checked = settings.defaultStartupTab == option,
                                    onClick = { onChangeDefaultStartupTab(option) },
                                )
                            }
                        },
                    ) {
                        IrisListItem(
                            headline = "Default Startup Tab",
                            value = settings.defaultStartupTab.label,
                            showDropdown = true,
                            highlighted = startupMenu,
                            onClick = { startupMenu = true },
                        )
                    }
                }
                item {
                    IrisListItem(
                        headline = "Archived Habits",
                        value = if (archivedCount == 0) "None" else "$archivedCount",
                        showChevron = true,
                        onClick = onOpenArchivedHabits,
                    )
                }
            }
        }

        // 3. Notifications
        item { IrisSectionHeader("Notifications") }
        item {
            IrisGroupedList {
                item {
                    IrisListItem(
                        headline = "Global Daily Reminder",
                        supporting = "Daily check-in alert across active habits",
                        trailing = {
                            IrisSwitch(
                                checked = settings.globalReminderEnabled,
                                onCheckedChange = onToggleGlobalReminder,
                            )
                        },
                        onClick = { onToggleGlobalReminder(!settings.globalReminderEnabled) },
                    )
                }
                item {
                    IrisListItem(
                        headline = "Reminder Time",
                        value = settings.globalReminderTime,
                        enabled = settings.globalReminderEnabled,
                        showChevron = true,
                        onClick = { reminderTimeSheet = true },
                    )
                }
                item {
                    IrisListItem(
                        headline = "Skip if Completed",
                        supporting = "Silence reminder when all habits for today are done",
                        enabled = settings.globalReminderEnabled,
                        trailing = {
                            IrisSwitch(
                                checked = settings.skipReminderIfCompleted,
                                enabled = settings.globalReminderEnabled,
                                onCheckedChange = onToggleSkipIfCompleted,
                            )
                        },
                        onClick = {
                            if (settings.globalReminderEnabled) {
                                onToggleSkipIfCompleted(!settings.skipReminderIfCompleted)
                            }
                        },
                    )
                }
            }
        }

        // 4. Data & Cloud Backup
        item { IrisSectionHeader("Data & Cloud Backup") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IrisCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IrisListIcon(AppIcons.Cloud, colors.accent)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            IrisText("Google Drive Backup", style = IrisTheme.typography.headline)
                            IrisText(
                                text = cloudState.signedInAccount ?: "Not signed in",
                                style = IrisTheme.typography.bodySmall,
                                color = colors.contentSecondary,
                            )
                        }
                        IrisTextButton(
                            text = if (cloudState.signedInAccount == null) "Connect" else "Sign out",
                            onClick = onToggleCloudSignIn,
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    IrisText(
                        text = "Last backup: ${cloudState.lastBackupDisplay ?: "Never"}",
                        style = IrisTheme.typography.caption,
                        color = colors.contentSecondary,
                    )

                    Spacer(Modifier.height(10.dp))
                    IrisDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            IrisText("Auto-Backup", style = IrisTheme.typography.body)
                            IrisText(
                                "Automatically sync snapshot in background",
                                style = IrisTheme.typography.bodySmall,
                                color = colors.contentSecondary,
                            )
                        }
                        IrisSwitch(
                            checked = cloudState.autoBackupEnabled,
                            onCheckedChange = onToggleAutoBackup,
                        )
                    }

                    IrisDivider()
                    IrisPopupMenuBox(
                        expanded = frequencyMenu,
                        onDismissRequest = { frequencyMenu = false },
                        modifier = Modifier.fillMaxWidth(),
                        centerOnScreen = true,
                        menu = {
                            AutoBackupFrequency.entries.forEach { freq ->
                                IrisMenuItem(
                                    text = freq.label,
                                    checked = cloudState.frequency == freq,
                                    onClick = { onChangeBackupFrequency(freq) },
                                )
                            }
                        },
                    ) {
                        IrisListItem(
                            headline = "Backup Frequency",
                            value = cloudState.frequency.label,
                            showDropdown = true,
                            highlighted = frequencyMenu,
                            onClick = { frequencyMenu = true },
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IrisPrimaryButton(
                            text = "Back Up Now",
                            modifier = Modifier.weight(1f),
                            glow = false,
                            onClick = onCloudBackupNow,
                        )
                        IrisSecondaryButton(
                            text = "Restore from Drive",
                            modifier = Modifier.weight(1f),
                            onClick = { confirmDriveRestore = true },
                        )
                    }

                    if (!cloudMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        IrisText(
                            text = cloudMessage,
                            style = IrisTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.accent,
                        )
                    }
                }

                IrisGroupedList(dividerStart = 56.dp) {
                    item {
                        IrisListItem(
                            headline = "Export JSON Backup",
                            supporting = "Save habits & logs as a portable JSON file",
                            leading = { IrisListIcon(AppIcons.Upload, colors.accent) },
                            showChevron = true,
                            onClick = onExportJson,
                        )
                    }
                    item {
                        IrisListItem(
                            headline = "Import JSON / CSV Backup",
                            supporting = "Restore habits & completions from local file",
                            leading = { IrisListIcon(AppIcons.Download, colors.accent) },
                            showChevron = true,
                            onClick = onImportBackup,
                        )
                    }
                    item {
                        IrisListItem(
                            headline = "CSV Tools & ColorOS Tips",
                            supporting = "Legacy CSV export & background reminder guide",
                            leading = { IrisListIcon(AppIcons.Database, colors.accent) },
                            showChevron = true,
                            onClick = onOpenDataDetails,
                        )
                    }
                    item {
                        IrisListItem(
                            headline = "Reset All Data",
                            supporting = "Permanently delete every habit and streak",
                            leading = { IrisListIcon(IrisIcons.Trash, colors.destructive) },
                            onClick = { confirmResetAll = true },
                        )
                    }
                }
            }
        }

        // 5. About
        item { IrisSectionHeader("About") }
        item {
            IrisGroupedList(dividerStart = 56.dp) {
                item {
                    IrisListItem(
                        headline = "App Version",
                        value = "1.0.0",
                        leading = { IrisListIcon(AppIcons.Info, colors.accent) },
                    )
                }
                item {
                    IrisListItem(
                        headline = "Iris UI Kit Attribution",
                        supporting = "ColorOS 17 Jetpack Compose · Apache 2.0",
                        leading = { IrisListIcon(IrisIcons.Star, colors.accent) },
                        showChevron = true,
                        onClick = { showAttributionDialog = true },
                    )
                }
            }
        }
    }

    GlobalReminderTimeSheet(
        visible = reminderTimeSheet,
        initialTime = settings.globalReminderTime,
        onDismissRequest = { reminderTimeSheet = false },
        onSave = { formatted ->
            reminderTimeSheet = false
            onChangeGlobalReminderTime(formatted)
        },
    )

    IrisDialog(
        visible = confirmDriveRestore,
        onDismissRequest = { confirmDriveRestore = false },
        title = "Restore from Drive?",
        message = "This will replace your current local habits and completion logs with the Drive backup snapshot.",
        confirmText = "Restore",
        onConfirm = {
            confirmDriveRestore = false
            onCloudRestoreFromDrive()
        },
    )

    IrisDialog(
        visible = confirmResetAll,
        onDismissRequest = { confirmResetAll = false },
        title = "Reset All Data?",
        message = "This permanently deletes every habit, archived item, and streak history on this device.",
        confirmText = "Reset Everything",
        destructive = true,
        onConfirm = {
            confirmResetAll = false
            onResetAllData()
        },
    )

    IrisDialog(
        visible = showAttributionDialog,
        onDismissRequest = { showAttributionDialog = false },
        title = "Open Source Licenses",
        message = "Habit Tracker is licensed under GNU GPL v3.\n\nUI components powered by Iris UI Kit (Copyright 2026 Markus-Q), licensed under the Apache License, Version 2.0. ColorOS and OnePlus are trademarks of their respective owners.",
        confirmText = "OK",
        dismissText = null,
        onConfirm = { showAttributionDialog = false },
    )
}

@Composable
private fun GlobalReminderTimeSheet(
    visible: Boolean,
    initialTime: String,
    onDismissRequest: () -> Unit,
    onSave: (String) -> Unit,
) {
    var hour by remember(visible, initialTime) {
        mutableIntStateOf(initialTime.split(":").getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 20)
    }
    var minute by remember(visible, initialTime) {
        mutableIntStateOf(initialTime.split(":").getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0)
    }

    IrisBottomSheet(visible = visible, onDismissRequest = onDismissRequest, showHandle = true) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IrisSecondaryButton("Cancel", onDismissRequest)
            IrisText("Global Reminder Time", style = IrisTheme.typography.dialogTitle)
            IrisPrimaryButton(
                text = "Save",
                glow = false,
                onClick = { onSave("%02d:%02d".format(hour, minute)) },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IrisNumberPicker(value = hour, onValueChange = { hour = it }, range = 0..23)
            IrisText(
                ":",
                modifier = Modifier.padding(horizontal = 8.dp),
                style = IrisTheme.typography.numeric,
            )
            IrisNumberPicker(value = minute, onValueChange = { minute = it }, range = 0..59)
        }
        Spacer(Modifier.height(16.dp))
    }
}
