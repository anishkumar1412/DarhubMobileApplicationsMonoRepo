package com.darhub.darhubfarmer.push

/** Keys and action shared by the notification that is shown, the screen that opens and the backend payload. */
object PushIntents {
    /** Declared on MainActivity. The backend sets it as `clickAction`, so tapping a notification the system showed
     *  while the app was closed opens the app with the push `data` as intent extras. */
    const val ACTION_OPEN = "com.darhub.action.OPEN_NOTIFICATION"

    // The same names the backend puts into the FCM `data` (services/notificationTemplates.js)
    const val EXTRA_SCREEN = "screen"
    const val EXTRA_BOOKING_ID = "booking_id"
    const val EXTRA_NOTIFICATION_ID = "notification_id"
}
