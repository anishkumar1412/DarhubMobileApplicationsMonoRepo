package com.darhub.darhubfarmer.utils

import android.content.Context
import android.content.SharedPreferences
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.auth.SecureTokenStore
import com.darhub.darhubfarmer.data.auth.StoredTokens

/**
 * SessionManager: Handles local storage of user data.
 * Features: Login persistence, Profile editing, and Settings.
 */
class SessionManager(context: Context) {

    // SAFETY FIX: Use applicationContext to prevent memory leaks!
    private val appContext = context.applicationContext

    // Using a new preference file name for the new app to avoid conflicts
    private val prefs: SharedPreferences = appContext.getSharedPreferences("darhub_session", Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = prefs.edit()

    // Tokens never live in the plain preferences file: they are encrypted with a Keystore key
    private val secure = SecureTokenStore.get(appContext)

    init { migrateLegacyTokens() }

    /** Older versions kept the tokens in plain text in this file; move them once and wipe the plain copy. */
    private fun migrateLegacyTokens() {
        val access = prefs.getString(KEY_ACCESS_TOKEN, null)
        val refresh = prefs.getString(KEY_REFRESH_TOKEN, null)
        if (access == null && refresh == null) return
        if (!access.isNullOrBlank() && !refresh.isNullOrBlank() && secure.load() == null) {
            secure.save(StoredTokens(access, refresh))
        }
        prefs.edit().remove(KEY_ACCESS_TOKEN).remove(KEY_REFRESH_TOKEN).apply()
    }

    companion object {
        const val KEY_IS_LOGGED_IN = "isLoggedIn"
        const val KEY_NAME = "userName"
        const val KEY_EMAIL = "userEmail"
        const val KEY_PHONE = "userPhone"
        const val KEY_LOCATION = "userLocation"
        const val KEY_PROFILE_IMAGE = "userProfileImage"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_ACCESS_TOKEN = "accessToken"
        const val KEY_REFRESH_TOKEN = "refreshToken"
        const val KEY_USER_ID = "userId"
    }

    // --- 1. DATA CLASS (Modern Kotlin Approach) ---
    /**
     * A clean, type-safe data class to hold user details instead of a HashMap.
     */
    data class UserProfile(
        val id: Int,
        val name: String,
        val email: String,
        val phone: String,
        val location: String,
        val profileImage: String?
    )

    // --- 2. SESSION INITIALIZATION ---

    fun createLoginSession(id: Int, name: String, email: String, phone: String, location: String, accessToken: String? = null, refreshToken: String? = null) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putInt(KEY_USER_ID, id)
        editor.putString(KEY_NAME, name)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_PHONE, phone)
        editor.putString(KEY_LOCATION, location)
        editor.apply()
        if (!accessToken.isNullOrBlank() && !refreshToken.isNullOrBlank()) {
            secure.save(StoredTokens(accessToken, refreshToken))
        }
    }

    fun getUserId(): Int = prefs.getInt(KEY_USER_ID, 0)

    fun saveTokens(accessToken: String, refreshToken: String) {
        secure.save(StoredTokens(accessToken, refreshToken))
    }

    fun updateProfile(name: String, email: String, location: String) {
        editor.putString(KEY_NAME, name)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_LOCATION, location)
        editor.apply()
    }

    fun updateFromMeUser(user: com.darhub.darhubfarmer.data.network.models.UserData) {
        val profile = user.profile
        val firstName = profile?.firstName ?: user.firstName ?: ""
        val lastName = profile?.lastName ?: user.lastName ?: ""
        val fullName = "$firstName $lastName".trim().ifEmpty { user.username ?: "Farmer User" }

        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putInt(KEY_USER_ID, user.id)
        editor.putString(KEY_NAME, fullName)
        user.email?.let { editor.putString(KEY_EMAIL, it) }
        user.mobileNumber?.let { editor.putString(KEY_PHONE, it) }
        profile?.userImageUrl?.let { if (it.isNotBlank()) editor.putString(KEY_PROFILE_IMAGE, it) }
        editor.apply()
    }

    fun saveProfileImage(uriString: String) {
        editor.putString(KEY_PROFILE_IMAGE, uriString)
        editor.apply()
    }

    // --- 4. DATA RETRIEVAL ---

    fun getUserName(): String {
        return prefs.getString(KEY_NAME, appContext.getString(R.string.default_user_name))
            ?: appContext.getString(R.string.default_user_name)
    }

    /**
     * Now returns a type-safe UserProfile data class instead of a HashMap.
     * Usage in Activity:
     * val user = sessionManager.getUserDetails()
     * val name = user.name
     */
    fun getUserDetails(): UserProfile {
        return UserProfile(
            id = prefs.getInt(KEY_USER_ID, 0),
            name = prefs.getString(KEY_NAME, appContext.getString(R.string.default_user_name)) ?: "",
            email = prefs.getString(KEY_EMAIL, "") ?: "",
            phone = prefs.getString(KEY_PHONE, "") ?: "",
            location = prefs.getString(KEY_LOCATION, appContext.getString(R.string.default_location)) ?: "",
            profileImage = prefs.getString(KEY_PROFILE_IMAGE, null)
        )
    }

    fun getAccessToken(): String? = secure.load()?.accessToken
    fun getRefreshToken(): String? = secure.load()?.refreshToken

    fun clearTokens() = secure.clear()

    // --- 5. SETTINGS (Notifications) ---

    fun setNotificationsEnabled(isEnabled: Boolean) {
        editor.putBoolean(KEY_NOTIFICATIONS, isEnabled)
        editor.apply()
    }

    fun isNotificationsEnabled(): Boolean {
        return prefs.getBoolean(KEY_NOTIFICATIONS, true) // Default is TRUE (ON)
    }

    // --- 6. ACCOUNT ACTIONS ---

    /** Signed in means the flag is set AND a token pair is really stored (a half-cleared session is not a session). */
    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false) && secure.load() != null

    fun logoutUser() {
        // this phone must stop receiving this farmer's notifications (also when the session simply expired)
        com.darhub.darhubfarmer.push.PushRegistrar.clearLocal(appContext)
        secure.clear()
        editor.clear()
        editor.apply()
        // the next farmer on this phone must never see this farmer's bookings
        com.darhub.darhubfarmer.data.repository.BookingDetailStore.clear()
        com.darhub.darhubfarmer.data.repository.MainRepository.setFarmerOrders(emptyList())
    }
}