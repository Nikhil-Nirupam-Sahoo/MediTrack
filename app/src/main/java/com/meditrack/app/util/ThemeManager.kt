package com.meditrack.app.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/**
 * Stores the user's light/dark preference and applies it through AppCompat so
 * every activity (including the reminder screen) follows the same choice.
 */
object ThemeManager {

    const val MODE_SYSTEM = 0
    const val MODE_LIGHT = 1
    const val MODE_DARK = 2

    private const val PREFS = "appearance"
    private const val KEY_MODE = "theme_mode"

    fun currentMode(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_MODE, MODE_SYSTEM)

    /** Applies the saved choice. Safe to call from Application.onCreate. */
    fun applySaved(context: Context) {
        setNightMode(currentMode(context), persist = false)
    }

    fun setMode(context: Context, mode: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MODE, mode)
            .apply()
        setNightMode(mode, persist = true)
    }

    private fun setNightMode(mode: Int, persist: Boolean) {
        val nightMode = when (mode) {
            MODE_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            MODE_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        if (persist || AppCompatDelegate.getDefaultNightMode() != nightMode) {
            AppCompatDelegate.setDefaultNightMode(nightMode)
        }
    }
}
