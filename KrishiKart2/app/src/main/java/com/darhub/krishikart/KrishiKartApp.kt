package com.darhub.krishikart

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.darhub.krishikart.data.network.RetrofitClient
import com.darhub.krishikart.ui.util.WindowInsetsHandler
import com.razorpay.Checkout

class KrishiKartApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
        Checkout.preload(applicationContext)
        // Force Light Mode globally
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        // Register global window insets handler to prevent system UI clashing across all screens and fragments
        WindowInsetsHandler.register(this)
    }
}
