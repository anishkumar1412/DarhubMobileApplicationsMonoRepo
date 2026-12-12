package com.darhub.darhubfarmer.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.darhub.darhubfarmer.BuildConfig

/**
 * Starts Firebase from the values in local.properties (see build.gradle.kts and docs/PUSH_NOTIFICATIONS.md).
 *
 * The standard way is the google-services.json file plus a Gradle plugin; this app reads the four values itself, so
 * no secret file has to be committed and the app builds and runs even when Firebase is not configured yet.
 * When a value is missing, [isReady] is false and every push feature quietly does nothing.
 */
object FirebaseBootstrap {

    private val configured: Boolean
        get() = BuildConfig.FCM_PROJECT_ID.isNotBlank() &&
            BuildConfig.FCM_APPLICATION_ID.isNotBlank() &&
            BuildConfig.FCM_API_KEY.isNotBlank() &&
            BuildConfig.FCM_SENDER_ID.isNotBlank()

    /** Call once from Application.onCreate. */
    fun init(context: Context) {
        if (!configured || FirebaseApp.getApps(context).isNotEmpty()) return
        FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setProjectId(BuildConfig.FCM_PROJECT_ID)
                .setApplicationId(BuildConfig.FCM_APPLICATION_ID)
                .setApiKey(BuildConfig.FCM_API_KEY)
                .setGcmSenderId(BuildConfig.FCM_SENDER_ID)
                .build()
        )
    }

    fun isReady(context: Context): Boolean = FirebaseApp.getApps(context).isNotEmpty()
}
