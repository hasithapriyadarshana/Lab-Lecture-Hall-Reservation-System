package com.example.lablecturehallreservationsystem.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/**
 * Persists the currently signed-in user session and UI theme preference.
 */
class SessionManager(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var currentUserId: String?
        get() = prefs.getString(KEY_USER_ID, null)
        set(value) = prefs.edit().putString(KEY_USER_ID, value).apply()

    val isLoggedIn: Boolean
        get() = !currentUserId.isNullOrBlank()

    var isDarkModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()
            applyTheme(value)
        }

    fun applySavedTheme() {
        applyTheme(isDarkModeEnabled)
    }

    fun toggleDarkMode(): Boolean {
        val next = !isDarkModeEnabled
        isDarkModeEnabled = next
        return next
    }

    fun logout() {
        prefs.edit().remove(KEY_USER_ID).apply()
    }

    private fun applyTheme(darkMode: Boolean) {
        AppCompatDelegate.setDefaultNightMode(
            if (darkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    companion object {
        private const val PREFS_NAME = "campus_space_session"
        private const val KEY_USER_ID = "logged_in_user_id"
        private const val KEY_DARK_MODE = "dark_mode_enabled"
    }
}
