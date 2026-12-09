package com.example.habit_tracker.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.habit_tracker.data.AppSettingsState
import com.example.habit_tracker.data.BgTypePref
import com.example.habit_tracker.data.ThemeModePref
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisCard
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisListIcon
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.irisClickable
import dev.irisui.effects.touchMotion
import dev.irisui.inputs.IrisSlider
import dev.irisui.inputs.IrisTextField
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.IrisSegmentedTabs
import dev.irisui.navigation.titleScrollOffset
import dev.irisui.popups.IrisDialog
import kotlin.math.roundToInt

private val ACCENT_SWATCHES = listOf(
    Color(0xFF6EE7B7),
    Color(0xFF5390F5),
    Color(0xFFF59E0B),
    Color(0xFFEC4899),
    Color(0xFFA78BFA),
)

private val BG_SWATCHES = listOf(
    Color(0xFF0A0F1A),
    Color(0xFF141118),
    Color(0xFF0E1713),
    Color(0xFF1A1410),
)

@Composable
fun SettingsTab(
    settings: AppSettingsState,
    contentPadding: PaddingValues,
    onOpenProfile: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenData: () -> Unit,
) {
    val colors = IrisTheme.colors
    val avatarBmp = rememberFileBitmap(settings.userAvatar)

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
            IrisText("Settings", style = IrisTheme.typography.largeTitle)
            Spacer(Modifier.height(4.dp))
        }

        item {
            IrisGroupedList {
                item {
                    IrisListItem(
                        headline = settings.userName.ifBlank { "Offline Profile" },
                        supporting = "Tap to set name & profile photo",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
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
                                    IrisIcon(IrisIcons.Person, contentDescription = null, tint = colors.accent)
                                }
                            }
                        },
                        showChevron = true,
                        onClick = onOpenProfile,
                    )
                }
            }
        }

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
                        headline = "Backup & Data",
                        supporting = "CSV export/import & reset local data",
                        leading = { IrisListIcon(AppIcons.Database, colors.accent) },
                        showChevron = true,
                        onClick = onOpenData,
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileSettingsPage(
    initialName: String,
    initialAvatarPath: String,
    onPickAvatar: (onPicked: (String) -> Unit) -> Unit,
    onSave: (name: String, avatarPath: String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = IrisTheme.colors
    val listState = rememberLazyListState()
    var name by remember(initialName) { mutableStateOf(initialName) }
    var avatarPath by remember(initialAvatarPath) { mutableStateOf(initialAvatarPath) }
    val avatarBmp = rememberFileBitmap(avatarPath)

    IrisLargeTitleScaffold(
        title = "Offline Profile",
        scrollOffset = listState.titleScrollOffset(),
        modifier = Modifier.background(if (colors.isDark) Color.Black else Color(0xFFF0F1F2)),
        navigationIcon = { IrisBackButton(onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = padding,
        ) {
            item { LargeTitle() }
            item {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    IrisCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .touchMotion(shape = CircleShape)
                                    .clip(CircleShape)
                                    .background(colors.surfaceVariant)
                                    .irisClickable(onClick = {
                                        onPickAvatar { pickedPath -> avatarPath = pickedPath }
                                    }),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (avatarBmp != null) {
                                    Image(
                                        bitmap = avatarBmp,
                                        contentDescription = "Profile photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    )
                                } else {
                                    IrisIcon(
                                        IrisIcons.Person,
                                        contentDescription = "Choose photo",
                                        tint = colors.accent,
                                        size = 34.dp,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            IrisText(
                                "Tap photo to change",
                                style = IrisTheme.typography.bodySmall,
                                color = colors.contentSecondary,
                            )
                            Spacer(Modifier.height(16.dp))
                            IrisTextField(
                                value = name,
                                onValueChange = { name = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = "Your Name",
                                placeholder = "Enter your name",
                            )
                            Spacer(Modifier.height(16.dp))
                            IrisPrimaryButton(
                                text = "Save Profile",
                                modifier = Modifier.fillMaxWidth(),
                                glow = false,
                                onClick = {
                                    onSave(name.trim(), avatarPath)
                                    onBack()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceSettingsPage(
    settings: AppSettingsState,
    onPickWallpaper: (onPicked: (String) -> Unit) -> Unit,
    onUpdate: (AppSettingsState) -> Unit,
    onBack: () -> Unit,
) {
    val colors = IrisTheme.colors
    val listState = rememberLazyListState()
    var blur by remember(settings.bgBlur) { mutableFloatStateOf(settings.bgBlur) }
    var dim by remember(settings.bgDim) { mutableFloatStateOf(settings.bgDim) }

    IrisLargeTitleScaffold(
        title = "Theme & Appearance",
        scrollOffset = listState.titleScrollOffset(),
        modifier = Modifier.background(if (colors.isDark) Color.Black else Color(0xFFF0F1F2)),
        navigationIcon = { IrisBackButton(onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = padding,
        ) {
            item { LargeTitle() }

            item { IrisSectionHeader("Theme Mode", topPadding = 12.dp) }
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    IrisCard(Modifier.fillMaxWidth()) {
                        IrisSegmentedTabs(
                            options = ThemeModePref.entries.map { it.label },
                            selectedIndex = ThemeModePref.entries.indexOf(settings.themeMode),
                            onSelectedChange = { idx ->
                                onUpdate(settings.copy(themeMode = ThemeModePref.entries[idx]))
                            },
                        )
                        Spacer(Modifier.height(18.dp))
                        IrisText(
                            "Accent Color (Drag or Tap)",
                            style = IrisTheme.typography.headline,
                        )
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            HsvColorWheel(
                                selected = Color(settings.accentColor),
                                onColorChanged = { c ->
                                    onUpdate(settings.copy(accentColor = c.toArgbInt()))
                                },
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            ACCENT_SWATCHES.forEach { swatch ->
                                val swatchInt = swatch.toArgbInt()
                                val selected = settings.accentColor == swatchInt
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp)
                                        .size(30.dp)
                                        .touchMotion(shape = CircleShape)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 2.4.dp else 0.dp,
                                            color = if (selected) colors.content else Color.Transparent,
                                            shape = CircleShape,
                                        )
                                        .irisClickable(onClick = {
                                            onUpdate(settings.copy(accentColor = swatchInt))
                                        }),
                                )
                            }
                        }
                    }
                }
            }

            item { IrisSectionHeader("Background & Wallpaper") }
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    IrisCard(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IrisChip(
                                text = BgTypePref.BLACK.label,
                                selected = settings.bgType == BgTypePref.BLACK,
                                onClick = { onUpdate(settings.copy(bgType = BgTypePref.BLACK)) },
                            )
                            IrisChip(
                                text = BgTypePref.SOLID.label,
                                selected = settings.bgType == BgTypePref.SOLID,
                                onClick = { onUpdate(settings.copy(bgType = BgTypePref.SOLID)) },
                            )
                            IrisChip(
                                text = BgTypePref.IMAGE.label,
                                selected = settings.bgType == BgTypePref.IMAGE,
                                onClick = {
                                    onPickWallpaper { path ->
                                        onUpdate(settings.copy(bgType = BgTypePref.IMAGE, bgImage = path))
                                    }
                                },
                            )
                        }

                        if (settings.bgType == BgTypePref.SOLID) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                BG_SWATCHES.forEach { swatch ->
                                    val swatchInt = swatch.toArgbInt()
                                    val selected = settings.bgSolid == swatchInt
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 6.dp)
                                            .size(34.dp)
                                            .touchMotion(shape = CircleShape)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.dp else 0.8.dp,
                                                color = if (selected) colors.accent else colors.divider,
                                                shape = CircleShape,
                                            )
                                            .irisClickable(onClick = {
                                                onUpdate(settings.copy(bgSolid = swatchInt))
                                            }),
                                    )
                                }
                            }
                        }

                        if (settings.bgType == BgTypePref.IMAGE) {
                            Spacer(Modifier.height(14.dp))
                            IrisText(
                                "Wallpaper Blur: ${blur.roundToInt()}",
                                style = IrisTheme.typography.bodySmall,
                                color = colors.contentSecondary,
                            )
                            Spacer(Modifier.height(6.dp))
                            IrisSlider(
                                value = blur,
                                onValueChange = {
                                    blur = it
                                    onUpdate(settings.copy(bgBlur = it))
                                },
                                valueRange = 0f..30f,
                            )
                            Spacer(Modifier.height(10.dp))
                            IrisText(
                                "Wallpaper Dim: ${(dim * 100f).roundToInt()}%",
                                style = IrisTheme.typography.bodySmall,
                                color = colors.contentSecondary,
                            )
                            Spacer(Modifier.height(6.dp))
                            IrisSlider(
                                value = dim,
                                onValueChange = {
                                    dim = it
                                    onUpdate(settings.copy(bgDim = it))
                                },
                                valueRange = 0f..0.85f,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun DataManagementPage(
    statusMessage: String?,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onClearAllData: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = IrisTheme.colors
    val listState = rememberLazyListState()
    var confirmErase by remember { mutableStateOf(false) }

    IrisLargeTitleScaffold(
        title = "Backup & Data",
        scrollOffset = listState.titleScrollOffset(),
        modifier = Modifier.background(if (colors.isDark) Color.Black else Color(0xFFF0F1F2)),
        navigationIcon = { IrisBackButton(onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = padding,
        ) {
            item { LargeTitle() }

            item { IrisSectionHeader("Offline CSV Backup", topPadding = 12.dp) }
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    IrisCard(Modifier.fillMaxWidth()) {
                        IrisText(
                            "Export your habits and history as a .csv file or restore from another device.",
                            style = IrisTheme.typography.bodySmall,
                            color = colors.contentSecondary,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IrisPrimaryButton(
                                text = "Export CSV",
                                leadingIcon = AppIcons.Upload,
                                modifier = Modifier.weight(1f),
                                glow = false,
                                onClick = onExportCsv,
                            )
                            IrisSecondaryButton(
                                text = "Import CSV",
                                leadingIcon = AppIcons.Download,
                                modifier = Modifier.weight(1f),
                                onClick = onImportCsv,
                            )
                        }
                        if (!statusMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            IrisText(
                                statusMessage,
                                style = IrisTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.accent,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        IrisText(
                            "ColorOS Reminder Tip: For reliable background reminders on OnePlus/OPPO, open App Info > Battery usage and allow background activity (\"No restrictions\") plus Auto-launch.",
                            style = IrisTheme.typography.caption,
                            color = colors.contentSecondary,
                        )
                    }
                }
            }

            item { IrisSectionHeader("Danger Zone") }
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    IrisCard(Modifier.fillMaxWidth()) {
                        IrisText(
                            "Permanently wipe all habits and completion history from local storage.",
                            style = IrisTheme.typography.bodySmall,
                            color = colors.contentSecondary,
                        )
                        Spacer(Modifier.height(14.dp))
                        IrisSecondaryButton(
                            text = "Clear All Local Data",
                            leadingIcon = IrisIcons.Trash,
                            modifier = Modifier.fillMaxWidth(),
                            contentColor = colors.destructive,
                            onClick = { confirmErase = true },
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    IrisDialog(
        visible = confirmErase,
        onDismissRequest = { confirmErase = false },
        title = "Erase All Data?",
        message = "This permanently deletes every habit and all streak history on this device.",
        confirmText = "Erase Everything",
        destructive = true,
        onConfirm = {
            confirmErase = false
            onClearAllData()
            onBack()
        },
    )
}
