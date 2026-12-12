package com.darhub.darhubpilot.ui.common

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.utils.NetworkMonitor
import kotlinx.coroutines.launch

/**
 * Shows a "No internet connection" popup on whichever screen the pilot is looking at as soon as the phone goes
 * offline, and removes it by itself when the connection comes back. Registered once in [com.darhub.darhubpilot.App],
 * so no screen has to remember to do it.
 *
 * The popup can be closed. It is shown again only after the connection has come back and been lost again (or on
 * the next screen), so a pilot who chooses to read cached information is not nagged on every tap.
 */
object ConnectivityDialogs : Application.ActivityLifecycleCallbacks {

    fun install(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activity !is AppCompatActivity) return

        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var dialog: AlertDialog? = null
                try {
                    NetworkMonitor.online.collect { online ->
                        if (online) {
                            dialog?.dismiss()
                            dialog = null
                        } else if (dialog == null) {
                            dialog = buildDialog(activity).also { it.show() }
                        }
                    }
                } finally {
                    // the screen is stopping or closing: never leave a window behind
                    dialog?.dismiss()
                }
            }
        }
    }

    private fun buildDialog(activity: AppCompatActivity): AlertDialog =
        AlertDialog.Builder(activity)
            .setTitle(R.string.net_offline_title)
            .setMessage(R.string.net_offline_message)
            .setCancelable(true)
            .setPositiveButton(R.string.net_action_retry, null) // set below, so tapping it does not auto-dismiss
            .setNeutralButton(R.string.net_action_settings) { _, _ -> openNetworkSettings(activity) }
            .setNegativeButton(R.string.net_action_close, null)
            .create()
            .also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        if (NetworkMonitor.refresh()) dialog.dismiss()
                        else Toast.makeText(activity, R.string.net_still_offline, Toast.LENGTH_SHORT).show()
                    }
                }
            }

    private fun openNetworkSettings(activity: Activity) {
        try {
            activity.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        } catch (_: Exception) {
            // some devices have no such screen; the popup text already tells the pilot what to do
        }
    }

    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
