package com.darhub.darhubfarmer.push

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.home.MainActivity

/** Draws a notification when a push arrives while the app is open (the system draws it itself when the app is closed). */
object PushNotificationPresenter {

    fun show(context: Context, title: String?, body: String?, data: Map<String, String>) {
        if (title.isNullOrBlank() && body.isNullOrBlank()) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        // Android 13+: showing needs the runtime permission; without it notify() would be silently dropped
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val notificationId = data[PushIntents.EXTRA_NOTIFICATION_ID]
        val open = Intent(context, MainActivity::class.java).apply {
            action = PushIntents.ACTION_OPEN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data.forEach { (k, v) -> putExtra(k, v) }
        }
        val pending = PendingIntent.getActivity(
            context,
            (notificationId ?: System.nanoTime().toString()).hashCode(),
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.idFor(data["category"]))
            .setSmallIcon(R.drawable.ic_push_bell)
            .setColor(ContextCompat.getColor(context, R.color.brand_green))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        // Same id = the same notification: a re-sent push replaces itself instead of piling up
        manager.notify((notificationId ?: System.nanoTime().toString()).hashCode(), notification)
    }
}
