package com.darhub.darhubfarmer.push

import android.content.Intent
import androidx.lifecycle.LifecycleCoroutineScope
import kotlinx.coroutines.launch

/** What a tapped notification asks for: which screen, which booking. Read from the intent MainActivity was opened with. */
data class PushTarget(val screen: String?, val bookingId: String?, val notificationId: String?) {
    companion object {
        /** Null when the intent did not come from a notification tap. */
        fun from(intent: Intent?): PushTarget? {
            if (intent == null) return null
            val id = intent.getStringExtra(PushIntents.EXTRA_NOTIFICATION_ID)
            val screen = intent.getStringExtra(PushIntents.EXTRA_SCREEN)
            if (id == null && screen == null) return null
            return PushTarget(screen, intent.getStringExtra(PushIntents.EXTRA_BOOKING_ID), id)
        }
    }

    /** Opening a notification marks it read, so the badge goes down. */
    fun markRead(scope: LifecycleCoroutineScope, repository: com.darhub.darhubfarmer.notifications.NotificationRepository) {
        val id = notificationId ?: return
        scope.launch { repository.markRead(id) }
    }
}
