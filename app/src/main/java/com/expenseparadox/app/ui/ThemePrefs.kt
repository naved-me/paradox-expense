package com.expenseparadox.app.ui

import android.content.Context

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppAccent(val label: String, val primaryHex: Long) {
    OCEAN("Ocean", 0xFF1D4ED8),
    EMERALD("Emerald", 0xFF0F766E),
    AMBER("Amber", 0xFFD97706),
    VIOLET("Violet", 0xFF7C3AED),
    CUSTOM("Custom", 0xFF1D4ED8)
}

object ThemePrefs {
    private const val PREFS_NAME = "paradox_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_WIDGET_OPACITY = "widget_opacity"
    private const val KEY_APP_ACCENT = "app_accent"
    private const val KEY_CUSTOM_ACCENT_HEX = "custom_accent_hex"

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
            .getString(KEY_APP_ACCENT, AppAccent.OCEAN.name)
        return runCatching { AppAccent.valueOf(raw ?: AppAccent.OCEAN.name) }
            .getOrDefault(AppAccent.OCEAN)
    }

    fun saveAccent(context: Context, accent: AppAccent) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_ACCENT, accent.name)
            .apply()
    }

    fun loadCustomAccentHex(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_CUSTOM_ACCENT_HEX, 0xFFE11D48)
    }

    fun saveCustomAccentHex(context: Context, hex: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_CUSTOM_ACCENT_HEX, hex)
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
