# Migration Plan: Flutter -> Native Kotlin (Jetpack Compose + Material 3)

This document captures every screen, component, data model, persistence mechanism, native Android integration, and CI/build step in the current Flutter codebase so nothing is lost during the rewrite to 100% native Kotlin with Jetpack Compose (Material 3).

---

## 1. App Architecture & Entry Point

### Source References
- `lib/main.dart` (`HabitTrackerApp`, `HomeScreen`)
- `android_widget/MainActivity.kt`
- `android_widget/AndroidManifest.xml`
- `android_widget/res/xml/shortcuts.xml`
- `android_widget/res/values/strings.xml`

### Core Behavior to Preserve
- **App Name / Application ID**: `Habit Tracker` / `com.example.habit_tracker` (or updated applicationId if desired; note widget/shortcut/database continuity).
- **Edge-to-Edge System UI**: Transparent status bar and navigation bar (`enableEdgeToEdge()`), with light/dark system bar icon appearance dynamically matched to the active theme.
- **Top-Level Navigation**:
  - 3-page horizontal pager (`HorizontalPager`, 3 pages) with smooth animated transitions:
    - Page `0`: **Summary** (`SummaryTab`)
    - Page `1`: **Today** (`HabitsTab`)
    - Page `2`: **Settings**
  - **Floating Pill Bottom Navigation Bar** (`ColorOSPillNav` -> Compose frosted/translucent pill):
    - 3 destinations: `Summary` (`Icons.Outlined.Insights`), `Today` (`Icons.Outlined.CheckCircle`), `Settings` (`Icons.Outlined.Tune`).
    - Supports both tap selection and horizontal drag scrubbing across tabs with haptic feedback and animated pill indicator scaling (`1.07` while dragging).
  - **Floating Action Button (`+ Habit`)**: Visible only when on the **Today** tab (`page == 1`); opens the Add/Edit Habit modal bottom sheet.
- **Custom Background Layer**:
  - Supports 3 background modes rendered behind the scaffold:
    1. `black`: Pitch Black (`#000000`) in dark mode, `#F2F3F5` in light mode.
    2. `solid`: Custom solid background color (`bg_solid`).
    3. `image`: Local wallpaper image with configurable blur (`0..30`, `Modifier.blur` / RenderEffect on Android 12+) and dark scrim opacity (`0.0..0.85`).
- **Welcome Overlay**:
  - Shown on launch for `1150ms`, then fades out (`480ms`) and scales down (`1.0` -> `0.94`, `450ms`).
  - Displays circular user avatar (or accent check icon), `"Welcome back,"`, and `user_name` (or `"Habit Tracker"` if unset).
- **Lifecycle & Deep-Link / Tile Launch**:
  - Reload habits and refresh home-screen widget on `ON_RESUME` (`LifecycleEventEffect` / `ProcessLifecycleOwner`).
  - Handle `"open_today"` intent extra (from `HabitTileService`) and `"habittracker://today"` app shortcut (from `shortcuts.xml`) both on cold start and `onNewIntent`, navigating the pager to Page `1` (`Today`).

---

## 2. Screens, UI Components, Sheets & Dialogs

### 2.1 Tab 0 — Summary (`lib/summary_tab.dart`)
- **Header**: `"Summary"`
- **Streaks Grid**:
  - Habits sorted descending by `currentStreak`.
  - Empty state card: `"Add habits in Today to start building streaks."`
  - Shows up to **6** cards initially; if `habits.size > 6`, renders a `"Show all (<n>)"` / `"Show less"` toggle.
  - 2-column layout; each card shows habit `title`, current streak (`🔥 <n>d`), and best streak (`🏆 <n>d`).
  - Tapping a streak card expands/collapses a **Last 30 days** dot matrix card directly underneath that row (30 circles from `today - 29d` to `today`, accent-colored when completed, raised-surface color when missed).
- **Achievement Tiles**:
  - 3 equal-width cards showing **Daily**, **Weekly**, and **Monthly** completion percentages.
- **Last 7 Days Bar Chart**:
  - 7 vertical bars (`today - 6d` through `today`), showing percentage label above each bar (or `–` when no habit existed on that day) and single-letter weekday (`M T W T F S S`) below. Today's bar uses full accent; prior days use `0.65` alpha.
- **Quote Footer**:
  - Randomly picks one of the 5 motivational quotes per session and displays it centered in italic tertiary text.

### 2.2 Tab 1 — Today (`lib/habits_tab.dart`)
- **Greeting & Header**:
  - Time-based greeting: `"Good Morning"` (`< 12:00`), `"Good Afternoon"` (`12:00..16:59`), `"Good Evening"` (`>= 17:00`), plus `", <user_name>"` when set.
  - Title: `"Today"` when `_selectedDate == today`, otherwise `"EEE, MMM d"` (e.g., `"Mon, Dec 9"`).
  - Subtitle: `"Tap + Habit to add a goal"` when empty, else `"<done> of <total> completed"`.
  - `"Today"` pill button appears top-right when viewing a past date to jump back to today.
- **Weekly Calendar Strip**:
  - Horizontal swipe or `<` / `>` chevron buttons shift by 1 week (clamped so week start does not advance past today).
  - Tapping `"MMM yyyy"` opens a Material 3 `DatePickerDialog` constrained to `[today - 365 days, today]`.
  - 7 day cells (Mon–Sun): weekday initial, circular progress indicator (`completed / total` for that date), and day-of-month number. Future dates are disabled.
- **Habit List**:
  - Each habit card shows:
    - Completion status icon (`CheckCircle` vs `RadioButtonUnchecked`)
    - Title (strikethrough + muted color when completed on selected date)
    - Optional reminder indicator (`🔔 HH:mm`) when `reminderTime` is non-empty
    - Edit icon button -> opens Edit Habit sheet
    - Current streak (`🔥 <n>d`)
  - **Interactions**:
    - Tap card: toggles completion for `_selectedDate`, updates DB & home-screen widget, triggers light haptic feedback.
    - Long-press card: opens Delete Habit confirmation dialog.
    - Tap edit icon: opens Edit Habit modal bottom sheet.

### 2.3 Modal Bottom Sheet — New / Edit Habit (`lib/main.dart`)
- Title: `"New Habit"` or `"Edit Habit"`.
- Autofocused text input (`"e.g., Read 15 mins"`).
- Optional daily reminder selector:
  - Displays `"Add daily reminder (optional)"` or `"Reminder at HH:mm"` with a clear (`×`) button.
  - Opens Material 3 `TimePickerDialog` (defaults to `09:00` or existing `HH:mm`; stored as 24-hour `HH:mm`).
- `"Save"` button:
  - Inserts or updates habit in SQLite.
  - Schedules or cancels daily exact reminder notification.
  - Triggers medium haptic feedback, closes sheet, refreshes list & widget.

### 2.4 Dialog — Delete Habit (`lib/main.dart`)
- Title: `"Delete Habit?"`
- Body: `'Remove "<title>" and its streak history?'`
- Actions: `Cancel` and `Delete` (danger color; cancels reminder notification, deletes habit and its logs from SQLite, refreshes UI & widget).

### 2.5 Tab 2 — Settings (`lib/main.dart`)
- Header: `"Settings"`
- Three navigation cards:
  1. **Offline Profile** (avatar preview, user name or `"Offline Profile"`, `"Tap to set name & profile photo"`)
  2. **Theme & Appearance** (`"Dark/Light mode, accent wheel & wallpaper"`)
  3. **Backup & Data** (`"CSV export/import & reset local data"`)

### 2.6 Sub-page — Offline Profile (`lib/settings_pages.dart`)
- Circular avatar preview; tapping launches system photo picker (`PickVisualMedia(ImageOnly)`) and copies image into app-private storage (`filesDir/avatar.<ext>`).
- `"Your Name"` text field.
- `"Save Profile"` button persists `user_name` and `user_avatar` and pops back.

### 2.7 Sub-page — Theme & Appearance (`lib/settings_pages.dart`)
- **Theme Mode**: 3 selectable chips (`System`, `Light`, `Dark`).
- **Accent Color**:
  - Custom Compose `Canvas` HSV color wheel (`180dp`, hue `0..360°`, saturation `0.15..1.0`, value `1.0`) supporting tap & drag selection.
  - 5 preset swatches: `#6EE7B7`, `#5390F5`, `#F59E0B`, `#EC4899`, `#A78BFA`.
- **Background & Wallpaper**:
  - 3 selectable chips: `Pitch Black` (`black`), `Solid Color` (`solid`), `Gallery` (`image`).
  - If `Solid Color`: 4 dark swatches (`#0A0F1A`, `#141118`, `#0E1713`, `#1A1410`).
  - If `Gallery`: launches system photo picker, copies image to `filesDir/wallpaper.<ext>`, and reveals two sliders:
    - `Wallpaper Blur` (`0..30`)
    - `Wallpaper Dim` (`0%..85%`, i.e., `0.0..0.85`)

### 2.8 Sub-page — Backup & Data (`lib/settings_pages.dart`)
- **Offline CSV Backup** card:
  - `"Export CSV"` button: writes backup CSV to cache dir and launches `Intent.ACTION_SEND` via `FileProvider`.
  - `"Import CSV"` button: opens `OpenDocument` picker (`*/*` or `text/*`), imports habits and completion dates, shows Snackbar `"Imported <count> completion records"`.
  - Displays ColorOS/OnePlus/OPPO background battery & auto-launch tip for reliable reminders.
- **Danger Zone** card:
  - `"Clear All Local Data"` button -> `"Erase All Data?"` confirmation dialog -> `"Erase Everything"` wipes `logs` and `habits` tables and updates widget.

### 2.9 Custom Glass UI Tokens (`lib/glass_ui.dart`)
- Palette tokens for Light / Dark / Wallpaper-translucent modes:
  - `page`, `card`, `cardRaised`, `text`, `textSecondary`, `textTertiary`, `hairline`, `floatingGlass`, `pillActive`, `danger` (`#F07167`).
- `GlassBox`: superellipse/rounded card (`20dp`–`26dp`), subtle `0.8dp`–`1.1dp` border, optional accent glow tint when active/completed, optional backdrop blur.
- `GlassTap`: press-down spring scale (`0.945`), radial touch-point highlight gradient, light haptic feedback on tap.

---

## 3. Data Models, Business Logic & Local Storage

### 3.1 Domain Model (`Habit`)
- `id: Long` (auto-increment primary key)
- `title: String`
- `createdAt: String` (`yyyy-MM-dd`)
- `reminderTime: String` (`""` or `"HH:mm"`)
- Computed fields:
  - `currentStreak: Int`
  - `bestStreak: Int`
  - `completedOnDate: Boolean`

### 3.2 Streak & Rate Algorithms (`lib/db.dart`)
- **`calculateStreaks(dates: Set<String>)`**:
  - `current`: starts at `today`; if `today` is not in `dates`, steps back to `yesterday`, then counts consecutive days backwards present in `dates`.
  - `best`: sorts parsed dates ascending, counts longest consecutive 1-day run, and returns `max(best, current)`.
- **`computeRates(habits, logsByHabit)`**:
  - Finds `earliestDate` across all `habit.createdAt` values and all log dates.
  - `elapsedTotal = daysBetween(earliestDate, today) + 1`.
  - For `maxDays` in `{1 (daily), 7 (weekly), 30 (monthly)}`:
    - `span = min(elapsedTotal, maxDays)`.
    - For each day `d` in `[today - (span - 1), today]`: counts every habit whose `_habitStart` (`min(createdAt, earliestLogDate)`) is `<= d` into `possible`, and increments `done` if `logs[habit.id]` contains `d`.
    - Returns `round((done / possible) * 100)` (or `0` if `possible == 0`).

### 3.3 SQLite Database (`habits_v2.db`, schema version `3`)
Use **Room** (or `SQLiteOpenHelper`) with the **exact same filename, table names, and column names** so `HabitWidgetProvider` / `HabitToggleReceiver` (and any existing on-device `habits_v2.db`) stay compatible:
- Database name: `habits_v2.db` (`context.getDatabasePath("habits_v2.db")`)
- Table `habits`:
  - `id INTEGER PRIMARY KEY AUTOINCREMENT`
  - `title TEXT`
  - `created_at TEXT`
  - `reminder_time TEXT`
- Table `logs`:
  - `habit_id INTEGER NOT NULL`
  - `date TEXT NOT NULL`
  - `PRIMARY KEY (habit_id, date)`
- Note: Existing Flutter `sqflite` migrations handled `v1 -> v2` (`ADD COLUMN created_at TEXT`) and `v2 -> v3` (`ADD COLUMN reminder_time TEXT`). Include equivalent Room `Migration(1, 2)` and `Migration(2, 3)` if upgrading an older database.

### 3.4 Preferences & Media Storage
Store appearance and profile settings in `SharedPreferences` (or Jetpack DataStore; `SharedPreferences` named e.g. `"habit_tracker_prefs"` is simple and synchronous at startup for avoiding theme flash):
- `theme_mode`: String (`"system" | "light" | "dark"`, default `"system"`)
- `accent_color`: Int ARGB (default `0xFF6EE7B7.toInt()`)
- `bg_type`: String (`"black" | "solid" | "image"`, default `"black"`)
- `bg_solid`: Int ARGB (default `0xFF0A0F1A.toInt()`)
- `bg_image`: String file path (default `""`)
- `bg_blur`: Float (default `12f`)
- `bg_dim`: Float (default `0.45f`)
- `user_name`: String (default `""`)
- `user_avatar`: String file path (default `""`)
- Local images copied to `context.filesDir`: `avatar.<ext>` and `wallpaper.<ext>`.

### 3.5 CSV Backup Format (`lib/db.dart`)
- Filename: `habit_tracker_backup_yyyy-MM-dd.csv`
- Header: `habit_title,created_at,completed_date`
- Habit rows: `"<escaped_title>","<created_at>",""`
- Log rows: `"<escaped_title>","","<yyyy-MM-dd>"`
- Import: RFC-4180 quote-aware parser; matches `habit_title` case-insensitively (inserting missing habits with `created_at` fallback to today) and inserts log dates with `INSERT OR IGNORE`.

---

## 4. Native Android Features to Keep & Unify

### 4.1 Notifications (`lib/notifications.dart`)
- Channel: ID `"habit_reminders"`, Name `"Habit Reminders"`, Description `"Daily reminders for your habits"`, `IMPORTANCE_HIGH`.
- Permissions: `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`.
- Scheduling: `AlarmManager` (`setExactAndAllowWhileIdle`) targeting next occurrence of `HH:mm` in local timezone, rescheduled daily on fire and after `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` for all habits with non-empty `reminder_time`.
- Action button: `"Mark done"` -> `BroadcastReceiver` inserts `(habit_id, today)` into `logs`, refreshes widget, and cancels the notification without launching the Activity.

### 4.2 Home-Screen Widget, Toggle Receiver & Quick Settings Tile (`android_widget/`)
- **`HabitWidgetProvider.kt`**:
  - **Change needed**: Remove `es.antonborri.home_widget.HomeWidgetProvider` and `HomeWidgetLaunchIntent` imports (Flutter plugin dependencies). Extend `android.appwidget.AppWidgetProvider` directly and build the launch `PendingIntent` via `PendingIntent.getActivity(...)` for `MainActivity`.
  - Keep responsive layout logic (`is1x1`, `is4x2`), `habits_v2.db` read query, `widget_ring`, `widget_count`, `widget_daily`, and up to 4 clickable habit rows (`HabitToggleReceiver`).
  - Trigger widget updates (`ACTION_APPWIDGET_UPDATE`) whenever habits/logs change in the app.
- **`HabitToggleReceiver.kt`**: Keep as-is (toggles today's log directly in `habits_v2.db` and broadcasts `ACTION_APPWIDGET_UPDATE`).
- **`HabitTileService.kt`**: Keep as-is (launches `MainActivity` with `open_today = true`).
- **`res/` XML files**: Migrate `layout/habit_widget.xml`, `drawable/*`, `values/strings.xml`, `xml/habit_widget_info.xml`, `xml/shortcuts.xml` (plus `file_paths.xml` for CSV `FileProvider` sharing) directly into `app/src/main/res/`, ensuring `xmlns:android="http://schemas.android.com/apk/res/android"` is fixed on all XML files (currently `android_widget/` uses placeholder `http://android.com` that `build.yml` patched at build time).

---

## 5. CI Workflow Update Plan (`.github/workflows/build.yml`)

### Current Flutter Workflow
Currently `.github/workflows/build.yml`:
1. Installs JDK 21 (`temurin`) and Flutter (`stable`).
2. Runs `flutter create app --platforms=android`, copies `lib/` and `android_widget/`, patches `AndroidManifest.xml`, `res/*.xml`, and `build.gradle.kts` via an inline Python 3 script, runs `flutter pub add ...`, and compiles `flutter build apk --release`.

### Target Jetpack Compose + Gradle Workflow
Once the repository is structured as a standard root-level Android Gradle project (`settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradlew`, `gradle/wrapper/`, `app/`):
1. Remove `subosito/flutter-action@v2`, `flutter create`, `flutter pub add`, and the inline Python patching script.
2. Keep `actions/checkout@v4` and `actions/setup-java@v4` (`distribution: 'temurin'`, `java-version: '21'`).
3. Add `gradle/actions/setup-gradle@v4` (optional, for Gradle dependency/build caching).
4. Make wrapper executable and build with Gradle:
   ```yaml
   - name: Build Debug APK
     run: |
       chmod +x gradlew
       ./gradlew assembleDebug
   ```
   *(Optionally add `./gradlew testDebugUnitTest` before or after `assembleDebug`, and `./gradlew assembleRelease` if release builds are needed.)*
5. Update artifact upload path:
   ```yaml
   - uses: actions/upload-artifact@v4
     with:
       name: habit-tracker-apk
       path: app/build/outputs/apk/debug/app-debug.apk
   ```

---

## 6. Suggested Native Kotlin / Compose Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (`androidx.compose.material3`) + `material-icons-extended`
- **Database**: Room (`androidx.room:room-runtime`, `room-ktx`, KSP) or `SQLiteOpenHelper` targeting `habits_v2.db`
- **Image Picking**: Android Photo Picker (`ActivityResultContracts.PickVisualMedia`)
- **Unit Tests**: JUnit 4 tests for `calculateStreaks`, `computeRates`, and CSV parsing/formatting (`app/src/test/`)
