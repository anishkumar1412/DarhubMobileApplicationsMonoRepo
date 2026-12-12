package com.darhub.darhubfarmer.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives what Firebase delivers to this app.
 *
 *  - onNewToken: FCM issued a new token for this install: tell the backend.
 *  - onMessageReceived: runs when a push arrives while the app is OPEN (or for data-only pushes). When the app is
 *    closed, a push that carries a `notification` block is drawn by the system and tapping it fires
 *    PushIntents.ACTION_OPEN on MainActivity with the `data` as extras.
 */
class DarhubMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        PushRegistrar.onTokenRefreshed(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        PushNotificationPresenter.show(
            context = applicationContext,
            title = message.notification?.title ?: message.data["title"],
            body = message.notification?.body ?: message.data["body"],
            data = message.data
        )
    }
}
