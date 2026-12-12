package com.darhub.krishikart.ui.util

import android.content.Context
import android.content.SharedPreferences
import com.darhub.krishikart.R
import com.darhub.krishikart.data.network.models.User
import com.darhub.krishikart.ui.viewmodel.AppViewModel.UserAddress
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * SessionManager: Handles local storage of user data and JWT Auth Tokens.
 * Features: Login persistence, JWT Token storage, Profile editing, and Settings.
 */
class SessionManager(context: Context) {

    // SAFETY FIX: Use applicationContext to prevent memory leaks!
    private val appContext = context.applicationContext

    // Using preference file name "darhub_session"
    private val prefs: SharedPreferences = appContext.getSharedPreferences("darhub_session", Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = prefs.edit()

    companion object {
        const val KEY_IS_LOGGED_IN = "isLoggedIn"
        const val KEY_NAME = "userName"
        const val KEY_EMAIL = "userEmail"
        const val KEY_PHONE = "userPhone"
        const val KEY_LOCATION = "userLocation"
        const val KEY_PROFILE_IMAGE = "userProfileImage"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_ACCESS_TOKEN_EXPIRY = "access_token_expiry"
        const val KEY_REFRESH_TOKEN_EXPIRY = "refresh_token_expiry"
        const val KEY_USER_ID = "user_id"

        // Extended Profile Keys
        const val KEY_DOB = "user_dob"
        const val KEY_GENDER = "user_gender"
        const val KEY_MARITAL_STATUS = "user_marital_status"
        const val KEY_EDUCATION = "user_education"
        const val KEY_OCCUPATION = "user_occupation"
        const val KEY_ADDRESS_LINE = "user_address_line"
        const val KEY_PINCODE = "user_pincode"
        const val KEY_VILLAGE_CITY = "user_village_city"
        const val KEY_STATE = "user_state"
        const val KEY_DISTRICT = "user_district"
        const val KEY_TALUKA = "user_taluka"
        
        const val KEY_USER_ADDRESSES = "user_addresses"
    }

    // --- 1. DATA CLASSES ---
    data class UserProfile(
        val name: String,
        val email: String,
        val phone: String,
        val location: String,
        val profileImage: String?
    )

    data class ExtendedProfile(
        val dob: String,
        val gender: String,
        val maritalStatus: String,
        val education: String,
        val occupation: String,
        val addressLine: String,
        val pincode: String,
        val villageCity: String,
        val state: String,
        val district: String,
        val taluka: String
    )

    private fun formatUserName(rawName: String?): String {
        if (rawName.isNullOrBlank()) return appContext.getString(R.string.default_user_name)
        val parts = rawName.split("_", " ").filter { it.isNotBlank() }
        val nameParts = parts.filter { part -> !part.all { it.isDigit() } }
        return if (nameParts.isNotEmpty()) {
            nameParts.joinToString(" ")
        } else {
            parts.firstOrNull() ?: appContext.getString(R.string.default_user_name)
        }
    }

    // --- 2. SESSION INITIALIZATION ---

    fun createLoginSession(
        name: String,
        email: String,
        phone: String,
        location: String,
        accessToken: String? = null,
        refreshToken: String? = null,
        expiryTime: String? = null,
        refreshExpiryTime: String? = null
    ) {
        val cleanedName = formatUserName(name)
        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putString(KEY_NAME, cleanedName)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_PHONE, phone)
        editor.putString(KEY_LOCATION, location)
        accessToken?.let { editor.putString(KEY_ACCESS_TOKEN, it) }
        refreshToken?.let { editor.putString(KEY_REFRESH_TOKEN, it) }
        expiryTime?.let { editor.putString(KEY_ACCESS_TOKEN_EXPIRY, it) }
        refreshExpiryTime?.let { editor.putString(KEY_REFRESH_TOKEN_EXPIRY, it) }
        editor.apply()
    }

    // --- 3. JWT TOKEN MANAGEMENT ---

    fun saveAuthTokens(
        accessToken: String?,
        refreshToken: String?,
        expiryTime: String? = null,
        refreshExpiryTime: String? = null
    ) {
        accessToken?.let { editor.putString(KEY_ACCESS_TOKEN, it) }
        refreshToken?.let { editor.putString(KEY_REFRESH_TOKEN, it) }
        expiryTime?.let { editor.putString(KEY_ACCESS_TOKEN_EXPIRY, it) }
        refreshExpiryTime?.let { editor.putString(KEY_REFRESH_TOKEN_EXPIRY, it) }
        editor.apply()
    }

    fun saveUser(user: User) {
        val fullName = listOfNotNull(user.firstName, user.lastName)
            .joinToString(" ")
            .ifBlank { user.username ?: "Farmer" }
        user.idString.takeIf { it.isNotBlank() }?.let { saveUserId(it) }
        editor.putString(KEY_NAME, formatUserName(fullName))
        user.email?.let { editor.putString(KEY_EMAIL, it) }
        user.mobileNumber?.let { editor.putString(KEY_PHONE, it) }
        user.dateOfBirth?.let { editor.putString(KEY_DOB, it) }

        user.address?.let { addr ->
            val locationStr = listOfNotNull(addr.addressLine1, addr.panchayatOrVillage, addr.district, addr.state)
                .filter { it.isNotBlank() }
                .joinToString(", ")
            if (locationStr.isNotBlank()) {
                editor.putString(KEY_LOCATION, locationStr)
            }
            addr.state?.let { editor.putString(KEY_STATE, it) }
            addr.district?.let { editor.putString(KEY_DISTRICT, it) }
            addr.blockOrTaluka?.let { editor.putString(KEY_TALUKA, it) }
            addr.panchayatOrVillage?.let { editor.putString(KEY_VILLAGE_CITY, it) }
            addr.addressLine1?.let { editor.putString(KEY_ADDRESS_LINE, it) }
            addr.pincode?.let { editor.putString(KEY_PINCODE, it) }
        }
        editor.apply()
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    fun getAccessTokenExpiry(): String? = prefs.getString(KEY_ACCESS_TOKEN_EXPIRY, null)

    fun getRefreshTokenExpiry(): String? = prefs.getString(KEY_REFRESH_TOKEN_EXPIRY, null)

    fun saveUserId(userId: String) {
        editor.putString(KEY_USER_ID, userId).apply()
    }

    fun getUserId(): String = prefs.getString(KEY_USER_ID, "USR001") ?: "USR001"

    // --- 4. DYNAMIC PROFILE UPDATES ---

    fun updateProfile(name: String, email: String, location: String, phone: String? = null) {
        val cleanedName = formatUserName(name)
        editor.putString(KEY_NAME, cleanedName)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_LOCATION, location)
        if (!phone.isNullOrEmpty()) {
            editor.putString(KEY_PHONE, phone)
        }
        editor.apply()
    }

    fun saveExtendedProfile(
        dob: String,
        gender: String,
        maritalStatus: String,
        education: String,
        occupation: String,
        addressLine: String,
        pincode: String,
        villageCity: String,
        state: String,
        district: String,
        taluka: String
    ) {
        editor.putString(KEY_DOB, dob)
        editor.putString(KEY_GENDER, gender)
        editor.putString(KEY_MARITAL_STATUS, maritalStatus)
        editor.putString(KEY_EDUCATION, education)
        editor.putString(KEY_OCCUPATION, occupation)
        editor.putString(KEY_ADDRESS_LINE, addressLine)
        editor.putString(KEY_PINCODE, pincode)
        editor.putString(KEY_VILLAGE_CITY, villageCity)
        editor.putString(KEY_STATE, state)
        editor.putString(KEY_DISTRICT, district)
        editor.putString(KEY_TALUKA, taluka)
        editor.apply()
    }

    fun saveProfileImage(uriString: String) {
        editor.putString(KEY_PROFILE_IMAGE, uriString)
        editor.apply()
    }

    // --- 5. DATA RETRIEVAL ---

    fun getUserName(): String {
        val name = prefs.getString(KEY_NAME, appContext.getString(R.string.default_user_name))
            ?: appContext.getString(R.string.default_user_name)
        return formatUserName(name)
    }

    fun getUserDetails(): UserProfile {
        val name = prefs.getString(KEY_NAME, appContext.getString(R.string.default_user_name)) ?: ""
        return UserProfile(
            name = formatUserName(name),
            email = prefs.getString(KEY_EMAIL, "") ?: "",
            phone = prefs.getString(KEY_PHONE, "") ?: "",
            location = prefs.getString(KEY_LOCATION, appContext.getString(R.string.default_location)) ?: "",
            profileImage = prefs.getString(KEY_PROFILE_IMAGE, null)
        )
    }

    fun getExtendedProfile(): ExtendedProfile {
        return ExtendedProfile(
            dob = prefs.getString(KEY_DOB, "") ?: "",
            gender = prefs.getString(KEY_GENDER, "") ?: "",
            maritalStatus = prefs.getString(KEY_MARITAL_STATUS, "") ?: "",
            education = prefs.getString(KEY_EDUCATION, "") ?: "",
            occupation = prefs.getString(KEY_OCCUPATION, "") ?: "",
            addressLine = prefs.getString(KEY_ADDRESS_LINE, "") ?: "",
            pincode = prefs.getString(KEY_PINCODE, "") ?: "",
            villageCity = prefs.getString(KEY_VILLAGE_CITY, "") ?: "",
            state = prefs.getString(KEY_STATE, "") ?: "",
            district = prefs.getString(KEY_DISTRICT, "") ?: "",
            taluka = prefs.getString(KEY_TALUKA, "") ?: ""
        )
    }

    // --- ADDRESS MANAGEMENT ---

    fun saveUserAddresses(addresses: List<UserAddress>) {
        val json = Gson().toJson(addresses)
        editor.putString(KEY_USER_ADDRESSES, json)
        editor.apply()
    }

    fun getUserAddresses(): List<UserAddress> {
        val json = prefs.getString(KEY_USER_ADDRESSES, null)
        if (json.isNullOrEmpty()) return emptyList()
        val type = object : TypeToken<List<UserAddress>>() {}.type
        return try {
            Gson().fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // The order being paid, kept so a payment can be recovered if the app is closed.
    fun savePendingPayment(orderId: String?) {
        editor.putString("pending_payment_order", orderId).apply()
    }

    fun getPendingPayment(): String? = prefs.getString("pending_payment_order", null)

    // --- 6. SETTINGS ---

    fun setNotificationsEnabled(isEnabled: Boolean) {
        editor.putBoolean(KEY_NOTIFICATIONS, isEnabled)
        editor.apply()
    }

    fun isNotificationsEnabled(): Boolean {
        return prefs.getBoolean(KEY_NOTIFICATIONS, true)
    }

    // --- 7. ACCOUNT ACTIONS ---

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun logoutUser() {
        editor.clear()
        editor.apply()
    }
}
