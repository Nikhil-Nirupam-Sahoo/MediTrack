package com.meditrack.app.data

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val isLoggedIn: Boolean
        get() = userId > 0

    val userId: Long
        get() = prefs.getLong(KEY_USER_ID, -1L)

    val userName: String
        get() = prefs.getString(KEY_USER_NAME, "") ?: ""

    val userEmail: String
        get() = prefs.getString(KEY_USER_EMAIL, "") ?: ""

    val memberSince: Long
        get() = prefs.getLong(KEY_MEMBER_SINCE, 0L)

    fun login(user: User) {
        prefs.edit()
            .putLong(KEY_USER_ID, user.id)
            .putString(KEY_USER_NAME, user.name)
            .putString(KEY_USER_EMAIL, user.email)
            .putLong(KEY_MEMBER_SINCE, user.createdAt)
            .apply()
    }

    fun logout() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_MEMBER_SINCE)
            .apply()
    }

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS, value).apply()

    fun lastStockAlertDate(medicineId: Long): String? =
        prefs.getString("stock_alert_$medicineId", null)

    fun setLastStockAlertDate(medicineId: Long, date: String) {
        prefs.edit().putString("stock_alert_$medicineId", date).apply()
    }

    companion object {
        private const val PREFS_NAME = "meditrack_session"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_MEMBER_SINCE = "member_since"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
    }
}
