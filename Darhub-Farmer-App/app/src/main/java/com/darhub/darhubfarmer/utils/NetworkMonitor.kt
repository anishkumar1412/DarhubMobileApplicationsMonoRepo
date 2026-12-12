package com.darhub.darhubfarmer.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the phone currently has an internet connection, kept up to date by Android's connectivity callbacks.
 *
 * Used for two things: the "No internet connection" popup ([com.darhub.darhubfarmer.ui.common.ConnectivityDialogs])
 * and telling "you are offline" apart from "the server is unreachable" when a request fails.
 *
 * "Online" means the default network is able to reach the internet (it has the INTERNET capability). A Wi-Fi
 * network that is connected but has no real internet still counts as online here; requests on it fail with
 * "unable to connect to the server", which is accurate. Until [init] runs (unit tests) the device counts as online.
 */
object NetworkMonitor {

    private val _online = MutableStateFlow(true)

    /** Emits the current state first, then every change. */
    val online: StateFlow<Boolean> = _online.asStateFlow()

    fun isOnline(): Boolean = _online.value

    private var connectivityManager: ConnectivityManager? = null

    fun init(context: Context) {
        if (connectivityManager != null) return
        val cm = context.applicationContext.getSystemService(ConnectivityManager::class.java) ?: return
        connectivityManager = cm
        _online.value = currentlyOnline(cm)

        try {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { _online.value = currentlyOnline(cm) }
                override fun onLost(network: Network) { _online.value = currentlyOnline(cm) }
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    _online.value = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            })
        } catch (_: SecurityException) {
            // ACCESS_NETWORK_STATE missing/denied: keep the value read above rather than crash
        }
    }

    /** Re-reads the state on demand (the popup's Retry button). */
    fun refresh(): Boolean {
        val cm = connectivityManager ?: return true
        return currentlyOnline(cm).also { _online.value = it }
    }

    private fun currentlyOnline(cm: ConnectivityManager): Boolean = try {
        val capabilities = cm.getNetworkCapabilities(cm.activeNetwork)
        capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    } catch (_: SecurityException) {
        true
    }
}
