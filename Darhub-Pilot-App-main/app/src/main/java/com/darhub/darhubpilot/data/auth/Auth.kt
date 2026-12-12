package com.darhub.darhubpilot.data.auth

import android.content.Context
import com.darhub.darhubpilot.data.network.ApiClient
import com.darhub.darhubpilot.data.network.RetrofitTokenRefresher

/**
 * Process-wide wiring of the auth pieces. [init] is called once from [com.darhub.darhubpilot.App].
 * Everything else asks for [tokenManager] / [repository] here instead of building its own.
 */
object Auth {

    private lateinit var appContext: Context

    lateinit var tokenManager: TokenManager
        private set

    val repository: AuthRepository by lazy {
        AuthRepository(
            api = ApiClient.apiService,
            tokenManager = tokenManager,
            profileStore = SessionProfileStore(appContext),
            registrationFactory = ContentResolverRegistrationFactory(appContext.contentResolver)
        )
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        tokenManager = TokenManager(
            storage = KeystoreTokenStorage(appContext),
            refresher = RetrofitTokenRefresher(ApiClient.BASE_URL, ApiClient.createRefreshClient()),
            onSessionExpired = {
                com.darhub.darhubpilot.push.PushRegistrar.clearLocal(appContext)
                SessionProfileStore(appContext).clear()
                SessionEvents.notifySessionExpired()
            }
        )
    }
}
