package com.example.habit_tracker.data

import android.content.Context
import android.content.SharedPreferences

enum class ThemeModePref(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    ;

    companion object {
        fun fromKey(key: String?): ThemeModePref =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class BgTypePref(val key: String, val label: String) {
    BLACK("black", "Pitch Black"),
    SOLID("solid", "Solid Color"),
    IMAGE("image", "Gallery"),
    ;

    companion object {
        fun fromKey(key: String?): BgTypePref =
            entries.firstOrNull { it.key == key } ?: BLACK
    }
}

enum class FirstDayOfWeekPref(val key: String, val label: String) {
    MONDAY("monday", "Monday"),
    SUNDAY("sunday", "Sunday"),
    ;

    companion object {
        fun fromKey(key: String?): FirstDayOfWeekPref =
            entries.firstOrNull { it.key == key } ?: MONDAY
    }
}

enum class StartupTabPref(val key: String, val label: String, val pageIndex: Int) {
    TODAY("today", "Today", 1),
    SUMMARY("summary", "Summary", 0),
    ;

    companion object {
        fun fromKey(key: String?): StartupTabPref =
            entries.firstOrNull { it.key == key } ?: TODAY
    }
}

data class AppSettingsState(
    val themeMode: ThemeModePref = ThemeModePref.SYSTEM,
    val accentColor: Int = DEFAULT_ACCENT,
    val bgType: BgTypePref = BgTypePref.BLACK,
    val bgSolid: Int = DEFAULT_BG_SOLID,
    val bgImage: String = "",
    val bgBlur: Float = 12f,
    val bgDim: Float = 0.45f,
    val userName: String = "",
    val userAvatar: String = "",
    val firstDayOfWeek: FirstDayOfWeekPref = FirstDayOfWeekPref.MONDAY,
    val defaultStartupTab: StartupTabPref = StartupTabPref.TODAY,
    val globalReminderEnabled: Boolean = false,
    val globalReminderTime: String = "20:00",
    val skipReminderIfCompleted: Boolean = true,
) {
    companion object {
        const val DEFAULT_ACCENT = 0xFF6EE7B7.toInt()
        const val DEFAULT_BG_SOLID = 0xFF0A0F1A.toInt()
    }
}

class PrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("habit_tracker_prefs", Context.MODE_PRIVATE)

    fun load(): AppSettingsState = AppSettingsState(
        themeMode = ThemeModePref.fromKey(prefs.getString("theme_mode", ThemeModePref.SYSTEM.key)),
        accentColor = prefs.getInt("accent_color", AppSettingsState.DEFAULT_ACCENT),
        bgType = BgTypePref.fromKey(prefs.getString("bg_type", BgTypePref.BLACK.key)),
        bgSolid = prefs.getInt("bg_solid", AppSettingsState.DEFAULT_BG_SOLID),
        bgImage = prefs.getString("bg_image", "").orEmpty(),
        bgBlur = prefs.getFloat("bg_blur", 12f),
        bgDim = prefs.getFloat("bg_dim", 0.45f),
        userName = prefs.getString("user_name", "").orEmpty(),
        userAvatar = prefs.getString("user_avatar", "").orEmpty(),
        firstDayOfWeek = FirstDayOfWeekPref.fromKey(
            prefs.getString("first_day_of_week", FirstDayOfWeekPref.MONDAY.key),
        ),
        defaultStartupTab = StartupTabPref.fromKey(
            prefs.getString("default_startup_tab", StartupTabPref.TODAY.key),
        ),
        globalReminderEnabled = prefs.getBoolean("global_reminder_enabled", false),
        globalReminderTime = prefs.getString("global_reminder_time", "20:00") ?: "20:00",
        skipReminderIfCompleted = prefs.getBoolean("skip_reminder_if_completed", true),
    )

    fun saveAll(state: AppSettingsState) {
        prefs.edit()
            .putString("theme_mode", state.themeMode.key)
            .putInt("accent_color", state.accentColor)
            .putString("bg_type", state.bgType.key)
            .putInt("bg_solid", state.bgSolid)
            .putString("bg_image", state.bgImage)
            .putFloat("bg_blur", state.bgBlur)
            .putFloat("bg_dim", state.bgDim)
            .putString("user_name", state.userName)
            .putString("user_avatar", state.userAvatar)
            .putString("first_day_of_week", state.firstDayOfWeek.key)
            .putString("default_startup_tab", state.defaultStartupTab.key)
            .putBoolean("global_reminder_enabled", state.globalReminderEnabled)
            .putString("global_reminder_time", state.globalReminderTime)
            .putBoolean("skip_reminder_if_completed", state.skipReminderIfCompleted)
            .apply()
    }
}
