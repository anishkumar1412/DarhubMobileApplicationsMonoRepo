package com.darhub.darhubpilot

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.darhub.darhubpilot.data.auth.Auth
import com.darhub.darhubpilot.ui.common.ConnectivityDialogs
import com.darhub.darhubpilot.utils.NetworkMonitor

class App : Application() {
    override fun onCreate() {
        super.onCreate()

        // Connectivity first: Auth's first network call already checks it, and the popup needs it from the first screen.
        NetworkMonitor.init(this)
        ConnectivityDialogs.install(this)

        // Auth must be ready before any screen asks whether a session exists.
        Auth.init(this)

        // Push notifications: start Firebase (when configured) and create the Android channels
        com.darhub.darhubpilot.push.FirebaseBootstrap.init(this)
        com.darhub.darhubpilot.push.NotificationChannels.create(this)

        // FORCE LIGHT MODE
        // This tells the app: "Ignore the system setting, always use Light Mode"
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}