package com.example.habit_tracker

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.habit_tracker.data.AppSettingsState
import com.example.habit_tracker.data.BgTypePref
import com.example.habit_tracker.data.HabitDatabase
import com.example.habit_tracker.data.HabitEntity
import com.example.habit_tracker.data.HabitItem
import com.example.habit_tracker.data.HabitStats
import com.example.habit_tracker.data.LogEntity
import com.example.habit_tracker.data.PrefsStore
import com.example.habit_tracker.data.ThemeModePref
import com.example.habit_tracker.notifications.HabitReminderScheduler
import com.example.habit_tracker.ui.AppIcons
import com.example.habit_tracker.ui.AppearanceSettingsPage
import com.example.habit_tracker.ui.BackgroundLayer
import com.example.habit_tracker.ui.DataManagementPage
import com.example.habit_tracker.ui.HabitEditorSheet
import com.example.habit_tracker.ui.ProfileSettingsPage
import com.example.habit_tracker.ui.SettingsTab
import com.example.habit_tracker.ui.SummaryTab
import com.example.habit_tracker.ui.TodayTab
import com.example.habit_tracker.ui.WelcomeOverlay
import dev.irisui.buttons.IrisRoundPlusButton
import dev.irisui.core.IrisIcons
import dev.irisui.core.irisDarkColors
import dev.irisui.core.irisLightColors
import dev.irisui.navigation.IrisBottomNavPill
import dev.irisui.navigation.IrisPageHost
import dev.irisui.navigation.IrisScaffold
import dev.irisui.navigation.NavItem
import dev.irisui.navigation.rememberPageStack
import dev.irisui.popups.IrisDialog
import dev.irisui.ui.IrisApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

private sealed interface AppRoute {
    data object Home : AppRoute
    data object Profile : AppRoute
    data object Appearance : AppRoute
    data object Data : AppRoute
}

class MainActivity : ComponentActivity() {
    private var openTodaySignal by mutableIntStateOf(0)
    private var initialPage by mutableIntStateOf(0)

    private var pendingImageTargetName: String = "avatar"
    private var onImageCopied: ((String) -> Unit)? = null
    private var onCsvUriPicked: ((Uri) -> Unit)? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val savedPath = copyUriToPrivateFile(uri, pendingImageTargetName)
            if (savedPath != null) {
                onImageCopied?.invoke(savedPath)
            }
        }
        onImageCopied = null
    }

    private val openCsvLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onCsvUriPicked?.invoke(uri)
        }
        onCsvUriPicked = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        HabitReminderScheduler.ensureChannel(this)
        requestNotificationPermissionIfNeeded()

        if (shouldOpenToday(intent)) {
            initialPage = 1
        }

        val db = HabitDatabase.getInstance(this)
        val prefs = PrefsStore(this)

        setContent {
            HabitTrackerRoot(
                context = this,
                db = db,
                prefs = prefs,
                initialPage = initialPage,
                openTodaySignal = openTodaySignal,
                onPickImage = { filePrefix, callback ->
                    pendingImageTargetName = filePrefix
                    onImageCopied = callback
                    pickImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onPickCsv = { callback ->
                    onCsvUriPicked = callback
                    openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*", "*/*"))
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (shouldOpenToday(intent)) {
            openTodaySignal++
        }
    }

    private fun shouldOpenToday(intent: Intent?): Boolean {
        if (intent == null) return false
        return intent.getBooleanExtra("open_today", false) ||
            (intent.action == Intent.ACTION_VIEW && intent.data?.scheme == "habittracker")
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
    }

    private fun copyUriToPrivateFile(uri: Uri, prefix: String): String? {
        return runCatching {
            val mime = contentResolver.getType(uri)
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"
            val dest = File(filesDir, "$prefix.$ext")
            contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.absolutePath
        }.getOrNull()
    }
}

@Composable
private fun HabitTrackerRoot(
    context: Context,
    db: HabitDatabase,
    prefs: PrefsStore,
    initialPage: Int,
    openTodaySignal: Int,
    onPickImage: (String, (String) -> Unit) -> Unit,
    onPickCsv: ((Uri) -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dao = remember(db) { db.habitDao() }
    var settings by remember { mutableStateOf(prefs.load()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var editorVisible by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitItem?>(null) }
    var habitToDelete by remember { mutableStateOf<HabitItem?>(null) }
    var dataStatus by remember { mutableStateOf<String?>(null) }

    val habitEntities by dao.observeHabits().collectAsState(initial = emptyList())
    val logEntities by dao.observeLogs().collectAsState(initial = emptyList())

    // Refresh Room invalidation tracker on resume and when widget/notification receiver modifies SQLite directly.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, db, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                db.invalidationTracker.refreshVersionsAsync()
                HabitWidgetProvider.refreshAll(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                db.invalidationTracker.refreshVersionsAsync()
            }
        }
        val filter = IntentFilter(HabitWidgetProvider.ACTION_HABITS_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            context.unregisterReceiver(receiver)
        }
    }

    val logsByHabit = remember(logEntities) { HabitStats.logsByHabitMap(logEntities) }
    val selectedItems = remember(habitEntities, logsByHabit, selectedDate) {
        HabitStats.buildHabitItems(habitEntities, logsByHabit, selectedDate)
    }
    val todayItems = remember(habitEntities, logsByHabit) {
        HabitStats.buildHabitItems(habitEntities, logsByHabit, LocalDate.now())
    }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeModePref.SYSTEM -> systemDark
        ThemeModePref.LIGHT -> false
        ThemeModePref.DARK -> true
    }
    val accent = Color(settings.accentColor)
    val onAccent = if (accent.luminance() > 0.5f) Color.Black else Color.White
    val hasWallpaper = settings.bgType == BgTypePref.IMAGE &&
        settings.bgImage.isNotBlank() &&
        File(settings.bgImage).exists()
    val basePalette = if (isDark) irisDarkColors() else irisLightColors()
    val customColors = basePalette.copy(
        accent = accent,
        onAccent = onAccent,
        background = when {
            hasWallpaper -> Color.Transparent
            settings.bgType == BgTypePref.SOLID -> Color(settings.bgSolid)
            else -> basePalette.background
        },
        surface = if (hasWallpaper) {
            if (isDark) Color(0xB81C1C1E) else Color(0xD8FFFFFF)
        } else {
            basePalette.surface
        },
        accentText = accent,
    )

    IrisApp(darkTheme = isDark, colors = customColors) {
        val stack = rememberPageStack<AppRoute>(AppRoute.Home)
        val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 3 })

        LaunchedEffect(openTodaySignal) {
            if (openTodaySignal > 0) {
                while (stack.canPop) stack.pop()
                pagerState.animateScrollToPage(1)
            }
        }

        Box(Modifier.fillMaxSize()) {
            BackgroundLayer(settings)

            IrisPageHost(stack) { route ->
                when (route) {
                    AppRoute.Home -> {
                        val navItems = remember {
                            listOf(
                                NavItem("Summary", AppIcons.Insights, AppIcons.InsightsFilled),
                                NavItem("Today", AppIcons.CheckCircle, AppIcons.CheckCircleFilled),
                                NavItem("Settings", IrisIcons.Tune, IrisIcons.Tune),
                            )
                        }
                        IrisScaffold(
                            bottomBar = {
                                IrisBottomNavPill(
                                    items = navItems,
                                    selectedIndex = pagerState.currentPage,
                                    onSelectedChange = { idx ->
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    },
                                )
                            },
                            floatingActionButton = if (pagerState.currentPage == 1) {
                                {
                                    IrisRoundPlusButton(
                                        onClick = {
                                            editingHabit = null
                                            editorVisible = true
                                        },
                                        contentDescription = "New habit",
                                    )
                                }
                            } else {
                                null
                            },
                        ) { padding ->
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                            ) { page ->
                                when (page) {
                                    0 -> SummaryTab(
                                        habits = todayItems,
                                        logsByHabit = logsByHabit,
                                        contentPadding = padding,
                                    )

                                    1 -> TodayTab(
                                        userName = settings.userName,
                                        selectedDate = selectedDate,
                                        habits = selectedItems,
                                        logsByHabit = logsByHabit,
                                        contentPadding = padding,
                                        onSelectDate = { selectedDate = it },
                                        onToggleHabit = { habit ->
                                            scope.launch {
                                                val key = HabitStats.dateKey(selectedDate)
                                                withContext(Dispatchers.IO) {
                                                    if (habit.completedOnDate) {
                                                        dao.deleteLog(habit.id, key)
                                                    } else {
                                                        dao.insertLog(LogEntity(habit.id, key))
                                                    }
                                                }
                                                HabitWidgetProvider.refreshAll(context)
                                            }
                                        },
                                        onEditHabit = { habit ->
                                            editingHabit = habit
                                            editorVisible = true
                                        },
                                        onDeleteHabit = { habit ->
                                            habitToDelete = habit
                                        },
                                    )

                                    else -> SettingsTab(
                                        settings = settings,
                                        contentPadding = padding,
                                        onOpenProfile = { stack.push(AppRoute.Profile) },
                                        onOpenAppearance = { stack.push(AppRoute.Appearance) },
                                        onOpenData = {
                                            dataStatus = null
                                            stack.push(AppRoute.Data)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    AppRoute.Profile -> ProfileSettingsPage(
                        initialName = settings.userName,
                        initialAvatarPath = settings.userAvatar,
                        onPickAvatar = { cb -> onPickImage("avatar", cb) },
                        onSave = { name, avatarPath ->
                            settings = settings.copy(userName = name, userAvatar = avatarPath)
                            prefs.saveProfile(name, avatarPath)
                        },
                        onBack = { stack.pop() },
                    )

                    AppRoute.Appearance -> AppearanceSettingsPage(
                        settings = settings,
                        onPickWallpaper = { cb -> onPickImage("wallpaper", cb) },
                        onUpdate = { updated ->
                            settings = updated
                            prefs.saveAppearance(updated)
                        },
                        onBack = { stack.pop() },
                    )

                    AppRoute.Data -> DataManagementPage(
                        statusMessage = dataStatus,
                        onExportCsv = {
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    val habits = dao.getAllHabits()
                                    val logs = dao.getAllLogs()
                                    val csv = HabitStats.exportCsvString(habits, logs)
                                    val fileName = "habit_tracker_backup_${HabitStats.dateKey(LocalDate.now())}.csv"
                                    File(context.cacheDir, fileName).apply { writeText(csv) }
                                }
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file,
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Export Habits CSV"))
                            }
                        },
                        onImportCsv = {
                            onPickCsv { uri ->
                                scope.launch {
                                    val importedCount = withContext(Dispatchers.IO) {
                                        val content = context.contentResolver
                                            .openInputStream(uri)
                                            ?.bufferedReader()
                                            ?.readText()
                                            .orEmpty()
                                        val rows = HabitStats.parseCsvImport(content)
                                        val existing = dao.getAllHabits()
                                        val idByTitle = existing.associate {
                                            it.title.lowercase() to it.id
                                        }.toMutableMap()
                                        var logsAdded = 0
                                        val todayStr = HabitStats.dateKey(LocalDate.now())
                                        for (row in rows) {
                                            val key = row.title.lowercase()
                                            var habitId = idByTitle[key]
                                            if (habitId == null) {
                                                val created = row.createdAt.ifBlank { todayStr }
                                                habitId = dao.insertHabit(
                                                    HabitEntity(
                                                        title = row.title,
                                                        createdAt = created,
                                                        reminderTime = "",
                                                    ),
                                                ).toInt()
                                                idByTitle[key] = habitId
                                            }
                                            if (row.logDate.isNotBlank()) {
                                                dao.insertLog(LogEntity(habitId = habitId, date = row.logDate))
                                                logsAdded++
                                            }
                                        }
                                        logsAdded
                                    }
                                    dataStatus = "Imported $importedCount completion records"
                                    HabitWidgetProvider.refreshAll(context)
                                }
                            }
                        },
                        onClearAllData = {
                            scope.launch {
                                val habits = withContext(Dispatchers.IO) { dao.getAllHabits() }
                                for (h in habits) {
                                    HabitReminderScheduler.cancelHabit(context, h.id)
                                }
                                withContext(Dispatchers.IO) {
                                    dao.clearLogs()
                                    dao.clearHabits()
                                }
                                HabitWidgetProvider.refreshAll(context)
                            }
                        },
                        onBack = { stack.pop() },
                    )
                }
            }

            WelcomeOverlay(
                userName = settings.userName,
                userAvatarPath = settings.userAvatar,
            )
        }

        HabitEditorSheet(
            visible = editorVisible,
            existing = editingHabit,
            onDismissRequest = { editorVisible = false },
            onSave = { title, reminderTime ->
                val target = editingHabit
                editorVisible = false
                scope.launch {
                    val habitId = withContext(Dispatchers.IO) {
                        if (target == null) {
                            dao.insertHabit(
                                HabitEntity(
                                    title = title,
                                    createdAt = HabitStats.dateKey(LocalDate.now()),
                                    reminderTime = reminderTime,
                                ),
                            ).toInt()
                        } else {
                            dao.updateHabit(target.id, title, reminderTime)
                            target.id
                        }
                    }
                    if (reminderTime.isNotBlank()) {
                        HabitReminderScheduler.scheduleHabit(context, habitId, title, reminderTime)
                    } else {
                        HabitReminderScheduler.cancelHabit(context, habitId)
                    }
                    HabitWidgetProvider.refreshAll(context)
                }
            },
        )

        IrisDialog(
            visible = habitToDelete != null,
            onDismissRequest = { habitToDelete = null },
            title = "Delete Habit?",
            message = habitToDelete?.let { "Remove \"${it.title}\" and its streak history?" },
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                val target = habitToDelete ?: return@IrisDialog
                habitToDelete = null
                scope.launch {
                    HabitReminderScheduler.cancelHabit(context, target.id)
                    withContext(Dispatchers.IO) {
                        dao.deleteLogsForHabit(target.id)
                        dao.deleteHabitById(target.id)
                    }
                    HabitWidgetProvider.refreshAll(context)
                }
            },
        )
    }
}
