package com.darhub.darhubfarmer.push

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import com.google.android.gms.tasks.Task
import com.google.firebase.messaging.FirebaseMessaging
import com.darhub.darhubfarmer.BuildConfig
import com.darhub.darhubfarmer.data.network.models.RegisterDeviceRequest
import com.darhub.darhubfarmer.data.network.models.UnregisterDeviceRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Keeps the backend informed of this phone's FCM token.
 *
 *  - [sync]              after login / on app start: gets the token and registers it (does nothing if it is already known)
 *  - [onTokenRefreshed]  FCM rotated the token (called by DarhubMessagingService)
 *  - [unregisterFromServer] + [clearLocal]  logout: stop pushes to this phone for this account
 *
 * Registering is an upsert on the server, so any of this can be repeated safely. A failure (offline, server asleep)
 * is simply retried the next time the app starts.
 */
object PushRegistrar {

    private const val PREFS = "darhub_push"
    private const val KEY_TOKEN = "registered_token"
    private const val KEY_SYNCED_AT = "synced_at"
    private const val KEY_DEVICE_ID = "device_id"
    private const val RESYNC_AFTER_MS = 12L * 60 * 60 * 1000   // re-announce the phone twice a day (keeps last_seen fresh on the server)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncing = AtomicBoolean(false)

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun isLoggedIn(context: Context): Boolean = com.darhub.darhubfarmer.utils.SessionManager(context).isLoggedIn()

    /** A random id made once per install (not the hardware id): lets the server retire this phone's older token. */
    private fun deviceId(context: Context): String {
        val p = prefs(context)
        return p.getString(KEY_DEVICE_ID, null) ?: UUID.randomUUID().toString().also { p.edit { putString(KEY_DEVICE_ID, it) } }
    }

    fun sync(context: Context, force: Boolean = false) {
        val app = context.applicationContext
        if (!FirebaseBootstrap.isReady(app) || !isLoggedIn(app) || !syncing.compareAndSet(false, true)) return
        scope.launch {
            try {
                val token = fetchToken() ?: return@launch
                register(app, token, force)
            } finally {
                syncing.set(false)
            }
        }
    }

    fun onTokenRefreshed(context: Context, token: String) {
        val app = context.applicationContext
        if (!isLoggedIn(app)) return            // registered after the next login instead
        scope.launch { register(app, token, force = true) }
    }

    private suspend fun register(app: Context, token: String, force: Boolean) {
        val p = prefs(app)
        val known = p.getString(KEY_TOKEN, null) == token
        val recent = System.currentTimeMillis() - p.getLong(KEY_SYNCED_AT, 0L) < RESYNC_AFTER_MS
        if (known && recent && !force) return

        val request = RegisterDeviceRequest(
            fcmToken = token,
            app = "farmer",
            platform = "android",
            deviceId = deviceId(app),
            deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".take(120),
            appVersion = BuildConfig.VERSION_NAME,
            osVersion = Build.VERSION.RELEASE,
            locale = app.resources.configuration.locales[0].language.ifBlank { Locale.getDefault().language }
        )
        val ok = try {
            com.darhub.darhubfarmer.data.network.RetrofitClient.apiService.registerDevice(request).isSuccessful
        } catch (e: Exception) {
            false
        }
        if (ok) p.edit { putString(KEY_TOKEN, token); putLong(KEY_SYNCED_AT, System.currentTimeMillis()) }
    }

    /** Logout, step 1 (needs the session, so call it BEFORE the tokens are cleared): this phone leaves the account. */
    suspend fun unregisterFromServer(context: Context) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val token = prefs(app).getString(KEY_TOKEN, null) ?: return@withContext
        try {
            com.darhub.darhubfarmer.data.network.RetrofitClient.apiService.unregisterDevice(UnregisterDeviceRequest(token))
        } catch (_: Exception) {
            // Offline: clearLocal() below deletes the token anyway, so FCM rejects pushes to it and the server drops it
        }
    }

    /** Logout, step 2 (also when the session simply expired): forget the token here, which also kills it at FCM. */
    fun clearLocal(context: Context) {
        val app = context.applicationContext
        prefs(app).edit { remove(KEY_TOKEN); remove(KEY_SYNCED_AT) }
        if (FirebaseBootstrap.isReady(app)) runCatching { FirebaseMessaging.getInstance().deleteToken() }
    }

    private suspend fun fetchToken(): String? = suspendCancellableCoroutine { cont ->
        runCatching { FirebaseMessaging.getInstance().token }
            .onSuccess { task: Task<String> ->
                task.addOnCompleteListener { cont.resume(if (it.isSuccessful) it.result else null) }
            }
            .onFailure { cont.resume(null) }
    }
}
