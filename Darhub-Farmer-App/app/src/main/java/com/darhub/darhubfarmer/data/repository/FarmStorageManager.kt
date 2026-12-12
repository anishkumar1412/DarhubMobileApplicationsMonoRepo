package com.darhub.darhubfarmer.data.repository

import android.content.Context
import com.darhub.darhubfarmer.utils.SessionManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Persists the saved-farms list. Each logged-in farmer has their own list, so farms never leak
 * between accounts that share a phone.
 */
object FarmStorageManager {
    private const val PREFS_NAME = "darhub_farm_prefs"
    private const val LEGACY_KEY = "permanent_farms_list" // one shared list, used before per-user storage
    private const val KEY_PREFIX = "farms_user_"

    private fun key(context: Context) =
        KEY_PREFIX + SessionManager(context.applicationContext).getUserDetails().id

    fun saveFarmsToDisk(context: Context, farms: List<SavedFarm>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(key(context), Gson().toJson(farms)).apply()
    }

    fun loadFarmsFromDisk(context: Context): MutableList<SavedFarm> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val type = object : TypeToken<MutableList<SavedFarm>>() {}.type

        val own = prefs.getString(key(context), null)
        if (!own.isNullOrEmpty()) return parse(own, type)

        // First use after the update: hand the old shared list to the current farmer once, then drop it.
        val legacy = prefs.getString(LEGACY_KEY, null)
        if (!legacy.isNullOrEmpty()) {
            val farms = parse<MutableList<SavedFarm>>(legacy, type)
            prefs.edit().putString(key(context), legacy).remove(LEGACY_KEY).apply()
            return farms
        }
        return mutableListOf()
    }

    private fun <T> parse(json: String, type: java.lang.reflect.Type): T = try {
        Gson().fromJson(json, type)
    } catch (_: Exception) {
        @Suppress("UNCHECKED_CAST")
        mutableListOf<SavedFarm>() as T
    }
}
