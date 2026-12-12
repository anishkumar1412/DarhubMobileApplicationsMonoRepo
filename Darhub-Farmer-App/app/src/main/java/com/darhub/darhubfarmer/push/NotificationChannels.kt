package com.darhub.darhubfarmer.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.darhub.darhubfarmer.R

/**
 * The Android notification channels. Their ids are part of the contract with the backend: the server puts the
 * channel in every push (services/push/message.js, ANDROID_CHANNELS), so a push is shown with the right importance
 * and users can switch one kind off in system Settings without losing the others.
 */
object NotificationChannels {
    const val BOOKING = "darhub_booking"
    const val WORK = "darhub_work"
    const val SYSTEM = "darhub_system"

    /** The channel for a category sent by the server (booking | work | system). */
    fun idFor(category: String?): String = when (category) {
        "booking" -> BOOKING
        "work" -> WORK
        else -> SYSTEM
    }

    /** Safe to call on every start: Android ignores a channel that already exists. */
    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(BOOKING, context.getString(R.string.push_channel_booking), NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = context.getString(R.string.push_channel_booking_desc) },
                NotificationChannel(WORK, context.getString(R.string.push_channel_work), NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = context.getString(R.string.push_channel_work_desc) },
                NotificationChannel(SYSTEM, context.getString(R.string.push_channel_system), NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = context.getString(R.string.push_channel_system_desc) }
            )
        )
    }
}
