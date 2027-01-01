package com.expenseparadox.app.ui

import android.content.Context

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppAccent(val label: String, val primaryHex: Long) {
    EMERALD("Emerald", 0xFF0F766E),
    OCEAN("Ocean", 0xFF1D4ED8),
    AMBER("Amber", 0xFFD97706),
    VIOLET("Violet", 0xFF7C3AED)
}

object ThemePrefs {
    private const val PREFS_NAME = "paradox_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_WIDGET_OPACITY = "widget_opacity"
    private const val KEY_APP_ACCENT = "app_accent"

    fun load(context: Context): ThemeMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    fun save(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }

    fun loadAccent(context: Context): AppAccent {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_APP_ACCENT, AppAccent.EMERALD.name)
        return runCatching { AppAccent.valueOf(raw ?: AppAccent.EMERALD.name) }
            .getOrDefault(AppAccent.EMERALD)
    }

    fun saveAccent(context: Context, accent: AppAccent) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_ACCENT, accent.name)
            .apply()
    }

    fun loadWidgetOpacity(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_WIDGET_OPACITY, 95)
            .coerceIn(0, 100)
    }

    fun saveWidgetOpacity(context: Context, opacity: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WIDGET_OPACITY, opacity.coerceIn(0, 100))
            .apply()
    }
}
