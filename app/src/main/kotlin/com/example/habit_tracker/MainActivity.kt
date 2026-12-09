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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.habit_tracker.data.AppSettingsState
import com.example.habit_tracker.data.BackupSerializer
import com.example.habit_tracker.data.BgTypePref
import com.example.habit_tracker.data.CloudBackupState
import com.example.habit_tracker.data.HabitDatabase
import com.example.habit_tracker.data.HabitEntity
import com.example.habit_tracker.data.HabitItem
import com.example.habit_tracker.data.HabitStats
import com.example.habit_tracker.data.LocalStubCloudBackupRepository
import com.example.habit_tracker.data.LogEntity
import com.example.habit_tracker.data.PrefsStore
import com.example.habit_tracker.data.ThemeModePref
import com.example.habit_tracker.notifications.HabitReminderScheduler
import com.example.habit_tracker.ui.AppIcons
import com.example.habit_tracker.ui.AppearanceSettingsPage
import com.example.habit_tracker.ui.ArchivedHabitsPage
import com.example.habit_tracker.ui.BackgroundLayer
import com.example.habit_tracker.ui.DataManagementPage
import com.example.habit_tracker.ui.HabitEditorSheet
import com.example.habit_tracker.ui.ProfileSettingsPage
import com.example.habit_tracker.ui.SettingsScreen
import com.example.habit_tracker.ui.SummaryTab
import com.example.habit_tracker.ui.TodayTab
import com.example.habit_tracker.ui.WelcomeOverlay
import dev.irisui.buttons.IrisRoundPlusButton
import dev.irisui.core.IrisEasing
import dev.irisui.core.IrisIcons
import dev.irisui.core.irisDarkColors
import dev.irisui.core.irisLightColors
import dev.irisui.navigation.IrisBottomNavPill
import dev.irisui.navigation.IrisPageHost
import dev.irisui.navigation.IrisScaffold
import dev.irisui.navigation.NavItem
import dev.irisui.navigation.rememberPageStack
import dev.irisui.ui.IrisApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private sealed interface AppRoute {
    data object Home : AppRoute
    data object Profile : AppRoute
    data object Appearance : AppRoute
    data object ArchivedHabits : AppRoute
    data object Data : AppRoute
}

class MainActivity : ComponentActivity() {
    private var openTodaySignal by mutableIntStateOf(0)
    private var forceOpenToday by mutableStateOf(false)

    private var pendingImageTargetName: String = "avatar"
    private var onImageCopied: ((String) -> Unit)? = null
    private var onBackupUriPicked: ((Uri) -> Unit)? = null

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

    private val openBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onBackupUriPicked?.invoke(uri)
        }
        onBackupUriPicked = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        HabitReminderScheduler.ensureChannel(this)
        requestNotificationPermissionIfNeeded()

        forceOpenToday = shouldOpenToday(intent)

        val db = HabitDatabase.getInstance(this)
        val prefs = PrefsStore(this)

        setContent {
            val initialSettings = remember { prefs.load() }
            val startPage = if (forceOpenToday) 1 else initialSettings.defaultStartupTab.pageIndex

            HabitTrackerRoot(
                context = this,
                db = db,
                prefs = prefs,
                initialSettings = initialSettings,
                initialPage = startPage,
                openTodaySignal = openTodaySignal,
                onPickImage = { filePrefix, callback ->
                    pendingImageTargetName = filePrefix
                    onImageCopied = callback
                    pickImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onPickBackupFile = { callback ->
                    onBackupUriPicked = callback
                    openBackupLauncher.launch(
                        arrayOf(
                            "application/json",
                            "text/csv",
                            "text/comma-separated-values",
                            "text/*",
                            "*/*",
                        ),
                    )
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
    initialSettings: AppSettingsState,
    initialPage: Int,
    openTodaySignal: Int,
    onPickImage: (String, (String) -> Unit) -> Unit,
    onPickBackupFile: ((Uri) -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dao = remember(db) { db.habitDao() }
    val cloudRepo = remember(context) { LocalStubCloudBackupRepository(context) }

    var settings by remember { mutableStateOf(initialSettings) }
    var cloudState by remember { mutableStateOf(CloudBackupState()) }
    var cloudMessage by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var editorVisible by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitItem?>(null) }
    var dataStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        cloudState = cloudRepo.getState()
    }

    val activeEntities by dao.observeActiveHabits().collectAsState(initial = emptyList())
    val archivedEntities by dao.observeArchivedHabits().collectAsState(initial = emptyList())
    val logEntities by dao.observeLogs().collectAsState(initial = emptyList())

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
    val selectedItems = remember(activeEntities, logsByHabit, selectedDate) {
        HabitStats.buildHabitItems(activeEntities, logsByHabit, selectedDate)
    }
    val todayItems = remember(activeEntities, logsByHabit) {
        HabitStats.buildHabitItems(activeEntities, logsByHabit, LocalDate.now())
    }
    val archivedItems = remember(archivedEntities, logsByHabit) {
        HabitStats.buildHabitItems(archivedEntities, logsByHabit, LocalDate.now())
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

    fun updateSettings(next: AppSettingsState) {
        settings = next
        prefs.saveAll(next)
        HabitWidgetProvider.refreshAll(context)
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    fun triggerImportBackup() {
        onPickBackupFile { uri ->
            scope.launch {
                val msg = withContext(Dispatchers.IO) {
                    val content = context.contentResolver
                        .openInputStream(uri)
                        ?.bufferedReader()
                        ?.readText()
                        .orEmpty()
                    val trimmed = content.trimStart()
                    if (trimmed.startsWith("{")) {
                        val importedLogs = runCatching { BackupSerializer.importJson(content, dao) }
                            .getOrDefault(0)
                        "Imported $importedLogs JSON completion records"
                    } else {
                        val rows = HabitStats.parseCsvImport(content)
                        val existing = dao.getAllHabits()
                        val idByTitle = existing.associate { it.title.lowercase() to it.id }.toMutableMap()
                        var logsAdded = 0
                        val todayStr = HabitStats.dateKey(LocalDate.now())
                        for (row in rows) {
                            val key = row.title.lowercase()
                            var habitId = idByTitle[key]
                            if (habitId == null) {
                                val created = row.createdAt.ifBlank { todayStr }
                                val minOrder = dao.getMinSortOrder() ?: 0
                                habitId = dao.insertHabit(
                                    HabitEntity(
                                        title = row.title,
                                        createdAt = created,
                                        reminderTime = "",
                                        sortOrder = minOrder - 1,
                                    ),
                                ).toInt()
                                idByTitle[key] = habitId
                            }
                            if (row.logDate.isNotBlank()) {
                                dao.insertLog(LogEntity(habitId = habitId, date = row.logDate))
                                logsAdded++
                            }
                        }
                        "Imported $logsAdded CSV completion records"
                    }
                }
                dataStatus = msg
                cloudMessage = msg
                HabitWidgetProvider.refreshAll(context)
            }
        }
    }

    IrisApp(darkTheme = isDark, colors = customColors) {
        val stack = rememberPageStack<AppRoute>(AppRoute.Home)
        val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 3 })
        var pillDragProgress by remember { mutableStateOf<Float?>(null) }
        var tapPrevPage by remember { mutableStateOf<Int?>(null) }
        val tapAnim = remember { Animatable(1f) }

        LaunchedEffect(openTodaySignal) {
            if (openTodaySignal > 0) {
                while (stack.canPop) stack.pop()
                pagerState.scrollToPage(1)
            }
        }

        LaunchedEffect(pillDragProgress) {
            val frac = pillDragProgress
            if (frac != null) {
                val nearest = frac.roundToInt().coerceIn(0, 2)
                if (pagerState.currentPage != nearest) {
                    pagerState.scrollToPage(nearest)
                }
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
                        val visualIndex = pillDragProgress?.roundToInt()?.coerceIn(0, 2)
                            ?: pagerState.currentPage
                        val pageOffset = pagerState.currentPage + pagerState.currentPageOffsetFraction

                        @Composable
                        fun RenderTabPage(page: Int, padding: PaddingValues) {
                            when (page) {
                                0 -> SummaryTab(
                                    habits = todayItems,
                                    logsByHabit = logsByHabit,
                                    contentPadding = padding,
                                )

                                1 -> TodayTab(
                                    userName = settings.userName,
                                    selectedDate = selectedDate,
                                    firstDayOfWeek = settings.firstDayOfWeek,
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
                                    onMoveHabit = { fromIndex, toIndex ->
                                        if (fromIndex in selectedItems.indices && toIndex in selectedItems.indices && fromIndex != toIndex) {
                                            val reordered = selectedItems.toMutableList()
                                            val moved = reordered.removeAt(fromIndex)
                                            reordered.add(toIndex, moved)
                                            val orderedIds = reordered.map { it.id }
                                            scope.launch {
                                                withContext(Dispatchers.IO) {
                                                    dao.updateSortOrders(orderedIds)
                                                }
                                                HabitWidgetProvider.refreshAll(context)
                                            }
                                        }
                                    },
                                )

                                else -> SettingsScreen(
                                    settings = settings,
                                    archivedCount = archivedItems.size,
                                    cloudState = cloudState,
                                    cloudMessage = cloudMessage,
                                    contentPadding = padding,
                                    onOpenAppearance = { stack.push(AppRoute.Appearance) },
                                    onOpenProfile = { stack.push(AppRoute.Profile) },
                                    onChangeFirstDayOfWeek = { firstDay ->
                                        updateSettings(settings.copy(firstDayOfWeek = firstDay))
                                    },
                                    onChangeDefaultStartupTab = { tab ->
                                        updateSettings(settings.copy(defaultStartupTab = tab))
                                    },
                                    onOpenArchivedHabits = { stack.push(AppRoute.ArchivedHabits) },
                                    onToggleGlobalReminder = { enabled ->
                                        updateSettings(settings.copy(globalReminderEnabled = enabled))
                                        if (enabled) {
                                            HabitReminderScheduler.scheduleGlobalReminder(
                                                context,
                                                settings.globalReminderTime,
                                            )
                                        } else {
                                            HabitReminderScheduler.cancelGlobalReminder(context)
                                        }
                                    },
                                    onChangeGlobalReminderTime = { hhmm ->
                                        updateSettings(settings.copy(globalReminderTime = hhmm))
                                        if (settings.globalReminderEnabled) {
                                            HabitReminderScheduler.scheduleGlobalReminder(context, hhmm)
                                        }
                                    },
                                    onToggleSkipIfCompleted = { skip ->
                                        updateSettings(settings.copy(skipReminderIfCompleted = skip))
                                    },
                                    onToggleCloudSignIn = {
                                        scope.launch {
                                            cloudState = cloudRepo.toggleSignIn()
                                            cloudMessage = null
                                        }
                                    },
                                    onToggleAutoBackup = { enabled ->
                                        scope.launch {
                                            cloudState = cloudRepo.setAutoBackup(enabled)
                                        }
                                    },
                                    onChangeBackupFrequency = { freq ->
                                        scope.launch {
                                            cloudState = cloudRepo.setFrequency(freq)
                                        }
                                    },
                                    onCloudBackupNow = {
                                        scope.launch {
                                            val res = cloudRepo.backupNow(dao)
                                            cloudState = res.state
                                            cloudMessage = res.message
                                        }
                                    },
                                    onCloudRestoreFromDrive = {
                                        scope.launch {
                                            val res = cloudRepo.restoreFromDrive(dao)
                                            cloudState = res.state
                                            cloudMessage = res.message
                                            HabitWidgetProvider.refreshAll(context)
                                        }
                                    },
                                    onExportJson = {
                                        scope.launch {
                                            val file = withContext(Dispatchers.IO) {
                                                val habits = dao.getAllHabits()
                                                val logs = dao.getAllLogs()
                                                val json = BackupSerializer.encodeJson(habits, logs)
                                                val fileName = "habit_tracker_backup_${HabitStats.dateKey(LocalDate.now())}.json"
                                                File(context.cacheDir, fileName).apply { writeText(json) }
                                            }
                                            shareFile(file, "application/json", "Export Habits JSON")
                                        }
                                    },
                                    onImportBackup = { triggerImportBackup() },
                                    onOpenDataDetails = {
                                        dataStatus = null
                                        stack.push(AppRoute.Data)
                                    },
                                    onResetAllData = {
                                        scope.launch {
                                            val habits = withContext(Dispatchers.IO) { dao.getAllHabits() }
                                            for (h in habits) {
                                                HabitReminderScheduler.cancelHabit(context, h.id)
                                            }
                                            withContext(Dispatchers.IO) {
                                                dao.clearLogs()
                                                dao.clearHabits()
                                            }
                                            cloudMessage = "All local data cleared."
                                            HabitWidgetProvider.refreshAll(context)
                                        }
                                    },
                                )
                            }
                        }

                        IrisScaffold(
                            bottomBar = {
                                IrisBottomNavPill(
                                    items = navItems,
                                    selectedIndex = visualIndex,
                                    onSelectedChange = { /* Handled continuously by onDragProgress & onTabTap */ },
                                    pageOffset = pageOffset,
                                    onDragProgress = { frac -> pillDragProgress = frac },
                                    onTabTap = { target ->
                                        val prev = pagerState.currentPage
                                        if (target != prev) {
                                            scope.launch {
                                                tapPrevPage = prev
                                                tapAnim.snapTo(0f)
                                                pagerState.scrollToPage(target)
                                                tapAnim.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = tween(
                                                        durationMillis = 200,
                                                        easing = IrisEasing.Decelerate,
                                                    ),
                                                )
                                                tapPrevPage = null
                                            }
                                        }
                                    },
                                )
                            },
                            floatingActionButton = if (visualIndex == 1) {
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
                            Box(Modifier.fillMaxSize()) {
                                // Outgoing cross-fade layer during direct pill tap
                                val outgoingPage = tapPrevPage
                                if (outgoingPage != null && pillDragProgress == null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                alpha = (1f - tapAnim.value).coerceIn(0f, 1f)
                                                val s = 1f - 0.02f * tapAnim.value
                                                scaleX = s
                                                scaleY = s
                                            },
                                    ) {
                                        RenderTabPage(outgoingPage, padding)
                                    }
                                }

                                // Mode (a) 1:1 horizontal swipe with ColorOS spring physics + Mode (c) tap target layer
                                HorizontalPager(
                                    state = pagerState,
                                    userScrollEnabled = pillDragProgress == null,
                                    flingBehavior = PagerDefaults.flingBehavior(
                                        state = pagerState,
                                        snapAnimationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                                    ),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = when {
                                                pillDragProgress != null -> 0f
                                                outgoingPage != null -> tapAnim.value
                                                else -> 1f
                                            }
                                            val s = if (outgoingPage != null) 0.97f + 0.03f * tapAnim.value else 1f
                                            scaleX = s
                                            scaleY = s
                                        },
                                ) { page ->
                                    RenderTabPage(page, padding)
                                }

                                // Mode (b) Continuous cross-fade layer while dragging inside IrisBottomNavPill
                                val dragFrac = pillDragProgress
                                if (dragFrac != null) {
                                    val clamped = dragFrac.coerceIn(0f, 2f)
                                    val floorIdx = floor(clamped).toInt().coerceIn(0, 2)
                                    val ceilIdx = ceil(clamped).toInt().coerceIn(0, 2)
                                    val t = clamped - floorIdx

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                alpha = 1f - t
                                                val s = 1f - 0.02f * t
                                                scaleX = s
                                                scaleY = s
                                            },
                                    ) {
                                        RenderTabPage(floorIdx, padding)
                                    }

                                    if (ceilIdx != floorIdx && t > 0.001f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    alpha = t
                                                    val s = 0.98f + 0.02f * t
                                                    scaleX = s
                                                    scaleY = s
                                                },
                                        ) {
                                            RenderTabPage(ceilIdx, padding)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AppRoute.Profile -> ProfileSettingsPage(
                        initialName = settings.userName,
                        initialAvatarPath = settings.userAvatar,
                        onPickAvatar = { cb -> onPickImage("avatar", cb) },
                        onSave = { name, avatarPath ->
                            updateSettings(settings.copy(userName = name, userAvatar = avatarPath))
                        },
                        onBack = { stack.pop() },
                    )

                    AppRoute.Appearance -> AppearanceSettingsPage(
                        settings = settings,
                        onPickWallpaper = { cb -> onPickImage("wallpaper", cb) },
                        onUpdate = { updated -> updateSettings(updated) },
                        onBack = { stack.pop() },
                    )

                    AppRoute.ArchivedHabits -> ArchivedHabitsPage(
                        archivedHabits = archivedItems,
                        onUnarchive = { habit ->
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    dao.setArchived(habit.id, archived = false)
                                }
                                if (habit.reminderTime.isNotBlank()) {
                                    HabitReminderScheduler.scheduleHabit(context, habit.id, habit.title, habit.reminderTime)
                                }
                                HabitWidgetProvider.refreshAll(context)
                            }
                        },
                        onDelete = { habit ->
                            scope.launch {
                                HabitReminderScheduler.cancelHabit(context, habit.id)
                                withContext(Dispatchers.IO) {
                                    dao.deleteLogsForHabit(habit.id)
                                    dao.deleteHabitById(habit.id)
                                }
                                HabitWidgetProvider.refreshAll(context)
                            }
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
                                shareFile(file, "text/csv", "Export Habits CSV")
                            }
                        },
                        onImportBackup = { triggerImportBackup() },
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
                            val minOrder = dao.getMinSortOrder() ?: 0
                            dao.insertHabit(
                                HabitEntity(
                                    title = title,
                                    createdAt = HabitStats.dateKey(LocalDate.now()),
                                    reminderTime = reminderTime,
                                    sortOrder = minOrder - 1,
                                    isArchived = false,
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
            onArchive = { target ->
                editorVisible = false
                scope.launch {
                    HabitReminderScheduler.cancelHabit(context, target.id)
                    withContext(Dispatchers.IO) {
                        dao.setArchived(target.id, archived = true)
                    }
                    HabitWidgetProvider.refreshAll(context)
                }
            },
            onDelete = { target ->
                editorVisible = false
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
