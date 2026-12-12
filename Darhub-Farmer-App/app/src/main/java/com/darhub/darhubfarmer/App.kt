package com.darhub.darhubfarmer

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import com.darhub.darhubfarmer.data.auth.SessionEvents
import com.darhub.darhubfarmer.utils.NetworkMonitor
import com.darhub.darhubfarmer.ui.auth.LoginActivity
import com.darhub.darhubfarmer.ui.common.ServerDialogs
import com.darhub.darhubfarmer.ui.splash.SplashActivity
import com.darhub.darhubfarmer.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class App : Application() {

    companion object {
        lateinit var instance: App
            private set

        /** Minimum gap between two "unable to reach server" dialogs, so a burst of failed calls shows one. */
        private const val UNREACHABLE_COOLDOWN_MS = 8_000L
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var resumed = WeakReference<Activity>(null)
    private var lastUnreachableAt = 0L

    override fun onCreate() {
        super.onCreate()
        NetworkMonitor.init(this)
        instance = this

        // Push notifications: start Firebase (when configured) and create the Android channels
        com.darhub.darhubfarmer.push.FirebaseBootstrap.init(this)
        com.darhub.darhubfarmer.push.NotificationChannels.create(this)

        // FORCE LIGHT MODE
        // This tells the app: "Ignore the system setting, always use Light Mode"
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) { resumed = WeakReference(activity) }
            override fun onActivityPaused(activity: Activity) { if (resumed.get() === activity) resumed = WeakReference(null) }
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })

        appScope.launch { SessionEvents.expired.collect { onSessionExpired() } }
        appScope.launch { SessionEvents.unreachable.collect { onServerUnreachable() } }
    }

    /** The refresh token was rejected: tell the farmer and send them to login, dropping everything behind it. */
    private fun onSessionExpired() {
        val activity = resumed.get()
        // Splash and the login flow handle "no session" themselves
        if (activity == null || activity is SplashActivity || activity.javaClass.name.startsWith("com.darhub.darhubfarmer.ui.auth.")) return
        Toast.makeText(this, R.string.msg_session_expired_login, Toast.LENGTH_LONG).show()
        activity.startActivity(
            Intent(activity, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        )
    }

    private fun onServerUnreachable() {
        val activity = resumed.get() ?: return
        // Splash shows its own dialog with Retry/Close; the login screen shows one for its own request
        if (activity is SplashActivity || activity is LoginActivity) return
        val now = System.currentTimeMillis()
        if (now - lastUnreachableAt < UNREACHABLE_COOLDOWN_MS || ServerDialogs.isShowing) return
        lastUnreachableAt = now
        ServerDialogs.showUnreachable(activity)
    }
}
