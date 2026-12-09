package com.example.habit_tracker.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.habit_tracker.data.AppSettingsState
import com.example.habit_tracker.data.BgTypePref
import com.example.habit_tracker.data.FirstDayOfWeekPref
import com.example.habit_tracker.data.HabitItem
import dev.irisui.buttons.IrisIconButton
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.buttons.IrisTextButton
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisListItem
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.glass
import dev.irisui.effects.irisClickable
import dev.irisui.inputs.IrisNumberPicker
import dev.irisui.inputs.IrisSwitch
import dev.irisui.inputs.IrisTextField
import dev.irisui.popups.IrisBottomSheet
import dev.irisui.popups.IrisDialog
import dev.irisui.popups.IrisDialogContainer
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun rememberFileBitmap(path: String): ImageBitmap? = remember(path) {
    if (path.isBlank()) return@remember null
    val f = File(path)
    if (!f.exists()) return@remember null
    runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull()
}

@Composable
fun BackgroundLayer(settings: AppSettingsState) {
    val colors = IrisTheme.colors
    when (settings.bgType) {
        BgTypePref.SOLID -> Box(Modifier.fillMaxSize().background(Color(settings.bgSolid)))
        BgTypePref.IMAGE -> {
            val bmp = rememberFileBitmap(settings.bgImage)
            if (bmp != null) {
                Box(Modifier.fillMaxSize()) {
                    val blurMod = if (settings.bgBlur > 0.1f) Modifier.blur(settings.bgBlur.dp) else Modifier
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(blurMod),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = settings.bgDim.coerceIn(0f, 0.85f))),
                    )
                }
            } else {
                Box(Modifier.fillMaxSize().background(colors.background))
            }
        }
        BgTypePref.BLACK -> Box(Modifier.fillMaxSize().background(colors.background))
    }
}

@Composable
fun WelcomeOverlay(
    userName: String,
    userAvatarPath: String,
) {
    var visible by remember { mutableStateOf(true) }
    val alphaAnim = remember { Animatable(1f) }
    val scaleAnim = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        delay(1150)
        alphaAnim.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 480, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
        )
        visible = false
    }
    LaunchedEffect(Unit) {
        delay(1150)
        scaleAnim.animateTo(
            targetValue = 0.94f,
            animationSpec = tween(durationMillis = 450, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
        )
    }

    if (!visible) return

    val colors = IrisTheme.colors
    val avatarBmp = rememberFileBitmap(userAvatarPath)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = alphaAnim.value }
            .background(colors.background.copy(alpha = 0.72f))
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                }
                .glass(IrisTheme.shapes.dialog, GlassDefaults.dialog())
                .clip(IrisTheme.shapes.dialog)
                .border(1.3.dp, colors.accent.copy(alpha = 0.50f), IrisTheme.shapes.dialog)
                .padding(horizontal = 30.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .border(2.dp, colors.accent, CircleShape)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.16f)),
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
                    IrisIcon(IrisIcons.Check, contentDescription = null, tint = colors.accent, size = 36.dp)
                }
            }
            Spacer(Modifier.height(16.dp))
            IrisText(
                "Welcome back,",
                style = IrisTheme.typography.subtitleSmall,
                color = colors.contentSecondary,
            )
            Spacer(Modifier.height(4.dp))
            IrisText(
                text = userName.ifBlank { "Habit Tracker" },
                style = IrisTheme.typography.title.copy(fontWeight = FontWeight.Bold),
                color = colors.accent,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun HsvColorWheel(
    selected: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hsv = remember(selected) {
        FloatArray(3).also {
            android.graphics.Color.colorToHSV(selected.toArgbInt(), it)
        }
    }

    fun pick(offset: Offset, sizePx: Float) {
        val r = sizePx / 2f
        val dx = offset.x - r
        val dy = offset.y - r
        val dist = hypot(dx, dy).coerceIn(0f, r)
        val angle = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
        val sat = (dist / r).coerceIn(0.15f, 1.0f)
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(angle.toFloat(), sat, 1f))
        onColorChanged(Color(argb))
    }

    Canvas(
        modifier = modifier
            .size(180.dp)
            .pointerInput(Unit) {
                detectTapGestures { pos -> pick(pos, size.width.toFloat()) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    pick(change.position, size.width.toFloat())
                }
            },
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val sweep = Brush.sweepGradient(
            listOf(
                Color(0xFFFF0000),
                Color(0xFFFFFF00),
                Color(0xFF00FF00),
                Color(0xFF00FFFF),
                Color(0xFF0000FF),
                Color(0xFFFF00FF),
                Color(0xFFFF0000),
            ),
            center = center,
        )
        val radial = Brush.radialGradient(
            listOf(Color.White, Color.Transparent),
            center = center,
            radius = radius,
        )
        drawCircle(brush = sweep, radius = radius, center = center)
        drawCircle(brush = radial, radius = radius, center = center)

        val rad = Math.toRadians(hsv[0].toDouble())
        val thumbDist = radius * hsv[1]
        val thumb = Offset(
            center.x + cos(rad).toFloat() * thumbDist,
            center.y + sin(rad).toFloat() * thumbDist,
        )
        drawCircle(color = selected, radius = 11.dp.toPx(), center = thumb)
        drawCircle(
            color = Color.White,
            radius = 11.dp.toPx(),
            center = thumb,
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}

fun Color.toArgbInt(): Int = android.graphics.Color.argb(
    (alpha * 255f + 0.5f).toInt(),
    (red * 255f + 0.5f).toInt(),
    (green * 255f + 0.5f).toInt(),
    (blue * 255f + 0.5f).toInt(),
)

@Composable
fun HabitEditorSheet(
    visible: Boolean,
    existing: HabitItem?,
    onDismissRequest: () -> Unit,
    onSave: (title: String, reminderTime: String) -> Unit,
    onArchive: (HabitItem) -> Unit,
    onDelete: (HabitItem) -> Unit,
) {
    var title by remember(visible, existing) { mutableStateOf(existing?.title.orEmpty()) }
    val initialRem = existing?.reminderTime.orEmpty()
    var reminderEnabled by remember(visible, existing) { mutableStateOf(initialRem.contains(":")) }
    var hour by remember(visible, existing) {
        mutableIntStateOf(
            initialRem.split(":").getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9,
        )
    }
    var minute by remember(visible, existing) {
        mutableIntStateOf(
            initialRem.split(":").getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0,
        )
    }
    var confirmArchive by remember(visible, existing) { mutableStateOf(false) }
    var confirmDelete by remember(visible, existing) { mutableStateOf(false) }

    val colors = IrisTheme.colors
    IrisBottomSheet(visible = visible, onDismissRequest = onDismissRequest, showHandle = true) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IrisSecondaryButton("Cancel", onDismissRequest)
            IrisText(
                if (existing == null) "New Habit" else "Edit Habit",
                style = IrisTheme.typography.dialogTitle,
            )
            IrisPrimaryButton(
                text = "Save",
                enabled = title.trim().isNotEmpty(),
                glow = false,
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty()) {
                        val rem = if (reminderEnabled) {
                            "%02d:%02d".format(hour, minute)
                        } else {
                            ""
                        }
                        onSave(trimmed, rem)
                    }
                },
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IrisTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "e.g., Read 15 mins",
            )

            IrisGroupedList(color = colors.surfaceElevated) {
                item {
                    IrisListItem(
                        headline = "Daily reminder",
                        supporting = if (reminderEnabled) {
                            "Reminder at %02d:%02d".format(hour, minute)
                        } else {
                            "Optional"
                        },
                        trailing = {
                            IrisSwitch(
                                checked = reminderEnabled,
                                onCheckedChange = { reminderEnabled = it },
                            )
                        },
                        onClick = { reminderEnabled = !reminderEnabled },
                    )
                }
                if (reminderEnabled) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IrisNumberPicker(
                                value = hour,
                                onValueChange = { hour = it },
                                range = 0..23,
                            )
                            IrisText(
                                ":",
                                modifier = Modifier.padding(horizontal = 8.dp),
                                style = IrisTheme.typography.numeric,
                            )
                            IrisNumberPicker(
                                value = minute,
                                onValueChange = { minute = it },
                                range = 0..59,
                            )
                        }
                    }
                }
            }

            if (existing != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IrisSecondaryButton(
                        text = "Archive",
                        leadingIcon = AppIcons.Archive,
                        modifier = Modifier.weight(1f),
                        onClick = { confirmArchive = true },
                    )
                    IrisSecondaryButton(
                        text = "Delete",
                        leadingIcon = IrisIcons.Trash,
                        modifier = Modifier.weight(1f),
                        contentColor = colors.destructive,
                        onClick = { confirmDelete = true },
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    IrisDialog(
        visible = confirmArchive && existing != null,
        onDismissRequest = { confirmArchive = false },
        title = "Archive Habit?",
        message = existing?.let { "Hide \"${it.title}\" from Today while keeping its streak history? You can restore it anytime from Settings." },
        confirmText = "Archive",
        onConfirm = {
            confirmArchive = false
            existing?.let(onArchive)
        },
    )

    IrisDialog(
        visible = confirmDelete && existing != null,
        onDismissRequest = { confirmDelete = false },
        title = "Delete Habit?",
        message = existing?.let { "Remove \"${it.title}\" and all of its streak history permanently?" },
        confirmText = "Delete",
        destructive = true,
        onConfirm = {
            confirmDelete = false
            existing?.let(onDelete)
        },
    )
}

@Composable
fun IrisDatePickerDialog(
    visible: Boolean,
    selectedDate: LocalDate,
    firstDayOfWeek: FirstDayOfWeekPref,
    onDateSelected: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val today = LocalDate.now()
    val minDate = today.minusDays(365)
    var displayedMonth by remember(visible, selectedDate) {
        mutableStateOf(YearMonth.from(selectedDate))
    }

    IrisDialogContainer(visible = visible, onDismissRequest = onDismissRequest) {
        val colors = IrisTheme.colors
        val firstOfMonth = displayedMonth.atDay(1)
        val leadingEmpty = when (firstDayOfWeek) {
            FirstDayOfWeekPref.MONDAY -> firstOfMonth.dayOfWeek.value - 1
            FirstDayOfWeekPref.SUNDAY -> firstOfMonth.dayOfWeek.value % 7
        }
        val daysInMonth = displayedMonth.lengthOfMonth()
        val totalCells = leadingEmpty + daysInMonth
        val rows = (totalCells + 6) / 7
        val canPrev = displayedMonth.isAfter(YearMonth.from(minDate))
        val canNext = displayedMonth.isBefore(YearMonth.from(today))
        val headers = when (firstDayOfWeek) {
            FirstDayOfWeekPref.MONDAY -> listOf("M", "T", "W", "T", "F", "S", "S")
            FirstDayOfWeekPref.SUNDAY -> listOf("S", "M", "T", "W", "T", "F", "S")
        }

        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IrisIconButton(
                    icon = AppIcons.ChevronLeft,
                    onClick = { if (canPrev) displayedMonth = displayedMonth.minusMonths(1) },
                    enabled = canPrev,
                    contentDescription = "Previous month",
                    size = 36.dp,
                )
                IrisText(
                    "${displayedMonth.month.getDisplayName(TextStyle.SHORT, Locale.US)} ${displayedMonth.year}",
                    style = IrisTheme.typography.dialogTitle,
                )
                IrisIconButton(
                    icon = IrisIcons.ChevronRight,
                    onClick = { if (canNext) displayedMonth = displayedMonth.plusMonths(1) },
                    enabled = canNext,
                    contentDescription = "Next month",
                    size = 36.dp,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                headers.forEach { wd ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        IrisText(
                            wd,
                            style = IrisTheme.typography.caption,
                            color = colors.contentSecondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c
                        val dayNum = idx - leadingEmpty + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = displayedMonth.atDay(dayNum)
                            val enabled = !date.isBefore(minDate) && !date.isAfter(today)
                            val isSelected = date == selectedDate
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.accent else Color.Transparent)
                                    .then(
                                        if (enabled) {
                                            Modifier.irisClickable(onClick = { onDateSelected(date) })
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                IrisText(
                                    text = "$dayNum",
                                    style = IrisTheme.typography.bodySmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = when {
                                        isSelected -> colors.onAccent
                                        enabled -> colors.content
                                        else -> colors.contentTertiary
                                    },
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IrisTextButton("Cancel", onClick = onDismissRequest)
            }
        }
    }
}
