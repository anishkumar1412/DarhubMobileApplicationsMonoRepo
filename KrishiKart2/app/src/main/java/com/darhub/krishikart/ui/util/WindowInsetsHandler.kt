package com.darhub.krishikart.ui.util

import android.R
import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.darhub.krishikart.R as AppR

object WindowInsetsHandler {

    /**
     * Registers application-level activity lifecycle callbacks to automatically enable
     * edge-to-edge layout and apply system bar window insets padding to every activity
     * and its hosted fragments.
     * Guarantees a solid green status bar (top) with white icons, and a white navigation bar (bottom) with dark icons.
     */
    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                private fun applySystemBarColors(activity: Activity) {
                    val window = activity.window
                    val greenColor = ContextCompat.getColor(activity, AppR.color.primary_green)
                    val whiteColor = ContextCompat.getColor(activity, AppR.color.white)

                    // Top Status Bar -> Green
                    window.statusBarColor = greenColor

                    // Bottom Navigation Bar -> White
                    window.navigationBarColor = whiteColor

                    // Window DecorView Background -> White
                    window.decorView.setBackgroundColor(whiteColor)

                    // System Bar Icons: Top = White icons (on green), Bottom = Dark icons (on white)
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = false
                        isAppearanceLightNavigationBars = true
                    }
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                    val window = activity.window

                    // Enable edge-to-edge rendering for the activity window
                    WindowCompat.setDecorFitsSystemWindows(window, false)

                    applySystemBarColors(activity)

                    // Apply system bar insets padding to the activity content view
                    activity.findViewById<View>(R.id.content)?.let { contentView ->
                        ViewCompat.setOnApplyWindowInsetsListener(contentView) { v, insets ->
                            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                            v.updatePadding(
                                left = systemBars.left,
                                top = systemBars.top,
                                right = systemBars.right,
                                bottom = systemBars.bottom,
                            )
                            insets
                        }
                    }
                }

                override fun onActivityStarted(activity: Activity) {
                    applySystemBarColors(activity)
                }

                override fun onActivityResumed(activity: Activity) {
                    applySystemBarColors(activity)
                }

                override fun onActivityPaused(activity: Activity) {}
                override fun onActivityStopped(activity: Activity) {}
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
                override fun onActivityDestroyed(activity: Activity) {}
            }
        )
    }
}
