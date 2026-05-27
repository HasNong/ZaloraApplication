package com.example.zaloraapplication.utils

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages user login session using SharedPreferences.
 * Mirrors the PHP $_SESSION variables used by the web app:
 *   - user_id, user_name, user_email, role
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("zalora_session", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_ROLE = "role"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
    }

    /**
     * Save login session after successful authentication.
     * @param role One of: "customer", "seller", "driver"
     */
    fun createSession(userId: String, userName: String, email: String, role: String) {
        prefs.edit().apply {
            putString(KEY_USER_ID, userId)
            putString(KEY_USER_NAME, userName)
            putString(KEY_USER_EMAIL, email)
            putString(KEY_ROLE, role)
            putBoolean(KEY_IS_LOGGED_IN, true)
            apply()
        }
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun getUserId(): String = prefs.getString(KEY_USER_ID, "") ?: ""

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "") ?: ""

    fun setUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name).apply()
    }

    fun getUserEmail(): String = prefs.getString(KEY_USER_EMAIL, "") ?: ""

    /**
     * Returns "customer", "seller", or "driver".
     */
    fun getRole(): String = prefs.getString(KEY_ROLE, "") ?: ""

    /**
     * Clear all session data on logout.
     */
    fun logout() {
        prefs.edit().clear().apply()
    }
}
