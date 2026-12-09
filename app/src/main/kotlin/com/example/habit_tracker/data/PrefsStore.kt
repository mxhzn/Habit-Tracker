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
    )

    fun saveAppearance(state: AppSettingsState) {
        prefs.edit()
            .putString("theme_mode", state.themeMode.key)
            .putInt("accent_color", state.accentColor)
            .putString("bg_type", state.bgType.key)
            .putInt("bg_solid", state.bgSolid)
            .putString("bg_image", state.bgImage)
            .putFloat("bg_blur", state.bgBlur)
            .putFloat("bg_dim", state.bgDim)
            .apply()
    }

    fun saveProfile(name: String, avatarPath: String) {
        prefs.edit()
            .putString("user_name", name)
            .putString("user_avatar", avatarPath)
            .apply()
    }
}
