package com.darhub.darhubpilot.utils

import android.content.Context
import android.content.SharedPreferences
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.auth.Auth

/**
 * SessionManager: Handles local storage of the pilot's display details (name, e-mail, phone, ...) and settings.
 * The login tokens are NOT stored here: they live in the encrypted token store owned by
 * [com.darhub.darhubpilot.data.auth.TokenManager]; this class only asks it whether a session exists.
 */
class SessionManager(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("pilot_session", Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = prefs.edit()

    companion object {
        const val KEY_IS_LOGGED_IN = "isLoggedIn"
        const val KEY_NAME = "userName"
        const val KEY_EMAIL = "userEmail"
        const val KEY_PHONE = "userPhone"
        const val KEY_LOCATION = "userLocation"
        const val KEY_PROFILE_IMAGE = "userProfileImage"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
    }

    // --- 1. SESSION INITIALIZATION ---

    fun createLoginSession(name: String, email: String, phone: String, location: String) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putString(KEY_NAME, name)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_PHONE, phone)
        editor.putString(KEY_LOCATION, location)
        editor.apply()
    }

    // --- 2. DYNAMIC PROFILE UPDATES ---

    fun updateProfile(name: String, location: String, phone: String? = null, email: String? = null) {
        editor.putString(KEY_NAME, name)
        editor.putString(KEY_LOCATION, location)
        phone?.let { editor.putString(KEY_PHONE, it) }
        email?.let { editor.putString(KEY_EMAIL, it) }
        editor.apply()
    }

    fun saveProfileImage(uriString: String) {
        editor.putString(KEY_PROFILE_IMAGE, uriString)
        editor.apply()
    }

    // --- 3. DATA RETRIEVAL ---

    /**
     * Helper specifically for Dashboard and Home headers.
     */
    fun getUserName(): String {
        return prefs.getString(KEY_NAME, context.getString(R.string.default_pilot_name))
            ?: context.getString(R.string.default_pilot_name)
    }

    fun getUserDetails(): HashMap<String, String?> {
        val user = HashMap<String, String?>()
        user[KEY_NAME] = prefs.getString(KEY_NAME, context.getString(R.string.default_pilot_name))
        user[KEY_EMAIL] = prefs.getString(KEY_EMAIL, "")
        user[KEY_PHONE] = prefs.getString(KEY_PHONE, "")
        user[KEY_LOCATION] = prefs.getString(KEY_LOCATION, context.getString(R.string.default_location))
        user[KEY_PROFILE_IMAGE] = prefs.getString(KEY_PROFILE_IMAGE, null)
        return user
    }

    // --- 4. SETTINGS (Notifications) ---

    fun setNotificationsEnabled(isEnabled: Boolean) {
        editor.putBoolean(KEY_NOTIFICATIONS, isEnabled)
        editor.apply()
    }

    fun isNotificationsEnabled(): Boolean {
        return prefs.getBoolean(KEY_NOTIFICATIONS, true) // Default is TRUE (ON)
    }

    // --- 5. ACCOUNT ACTIONS ---

    /** Logged in only while a login session (token) really exists, not merely because a flag was once set. */
    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false) && Auth.tokenManager.hasStoredSession()

    /** Wipes the cached details and the login tokens, so no protected call can use stale credentials. */
    fun logoutUser() {
        editor.clear()
        editor.commit()
        Auth.tokenManager.clearTokens()
    }
}