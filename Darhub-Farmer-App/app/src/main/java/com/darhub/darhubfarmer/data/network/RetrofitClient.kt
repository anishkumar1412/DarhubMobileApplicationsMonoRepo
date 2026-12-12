package com.darhub.darhubfarmer.data.network

import com.darhub.darhubfarmer.App
import com.darhub.darhubfarmer.data.auth.JwtUtils
import com.darhub.darhubfarmer.data.auth.NetworkProblem
import com.darhub.darhubfarmer.data.auth.SessionEvents
import com.darhub.darhubfarmer.utils.NetworkMonitor
import com.darhub.darhubfarmer.utils.SessionManager
import okhttp3.*
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // Set in local.properties (git-ignored), no code change needed when your IP changes:
    //   darhub.api.baseUrl=http://<LOCAL_IP>:5678/      (physical phone on the same Wi-Fi)
    //   darhub.api.baseUrl=http://10.0.2.2:5678/        (Android emulator, also the default)
    //   darhub.api.baseUrl=https://darhubbackend.onrender.com/   (remote live server)
    val BASE_URL: String = com.darhub.darhubfarmer.BuildConfig.API_BASE_URL

    private val sessionManager by lazy { SessionManager(App.instance) }

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    /**
     * AuthInterceptor: Intercepts all outgoing requests and automatically attaches
     * the "Authorization: Bearer <accessToken>" header, skipping public endpoints.
     */
    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val path = original.url.encodedPath

        // Skip adding accessToken to unauthenticated public endpoints
        val isUnauthenticated = path.contains("api/login") ||
                path.contains("api/otp/") ||
                path.contains("api/user/farmer-registration") ||
                path.contains("api/user/pilot-registration") ||
                path.contains("api/refresh-token")

        val requestBuilder = original.newBuilder()

        if (!isUnauthenticated) {
            sessionManager.getAccessToken()?.let { token ->
                if (token.isNotBlank()) {
                    requestBuilder.header("Authorization", "Bearer $token")
                }
            }
        }

        chain.proceed(requestBuilder.build())
    }

    /**
     * Raises a single app-wide "unable to reach server" signal whenever a request fails at the connection level
     * (offline, DNS, refused, timeout). HTTP error responses are NOT connection failures and pass through.
     */
    private val reachabilityInterceptor = Interceptor { chain ->
        // No internet: say so at once instead of waiting for a connection attempt to fail
        if (!NetworkMonitor.isOnline()) {
            SessionEvents.notifyServerUnreachable(NetworkProblem.OFFLINE)
            throw IOException("No internet connection")
        }
        try {
            chain.proceed(chain.request())
        } catch (e: IOException) {
            SessionEvents.notifyServerUnreachable(NetworkProblem.from(e))
            throw e
        }
    }

    /**
     * Dedicated clean client for token refresh calls to avoid circular dependency and interceptor loops.
     */
    private val refreshClient = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .build()

    private val refreshService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(refreshClient)
            .build()
            .create(ApiService::class.java)
    }

    /**
     * TokenAuthenticator: Catches 401 Unauthorized globally across all network calls,
     * synchronizes token renewal using the stored refreshToken, and seamlessly retries
     * the failed request with the newly issued accessToken.
     */
    private val authenticator = Authenticator { _, response ->
        val failedAuth = response.request.header("Authorization")

        // Only requests that carried our access token can be repaired by refreshing it. A 401 from a public
        // endpoint (e.g. a wrong password at login) is just an answer, and must not touch the session.
        if (failedAuth.isNullOrBlank() || response.request.url.encodedPath.contains("api/refresh-token")) {
            return@Authenticator null
        }

        synchronized(this) {
            val refreshToken = sessionManager.getRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                endSession()
                return@Authenticator null
            }

            // Another request may already have renewed the token while this one waited for the lock
            val currentAccessToken = sessionManager.getAccessToken()
            val failedRequestToken = failedAuth.removePrefix("Bearer ").trim()
            if (!currentAccessToken.isNullOrBlank() && currentAccessToken != failedRequestToken) {
                return@Authenticator response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccessToken")
                    .build()
            }

            // Nothing left to try if the refresh token is itself past its expiry
            if (JwtUtils.isExpired(refreshToken, System.currentTimeMillis(), skewMillis = 0)) {
                endSession()
                return@Authenticator null
            }

            if (response.count() >= 3) return@Authenticator null

            try {
                val refreshCall = refreshService.refreshTokenSync("Bearer $refreshToken").execute()
                val body = refreshCall.body()
                when {
                    refreshCall.isSuccessful && body != null && body.success && body.token.isNotBlank() -> {
                        sessionManager.saveTokens(body.token, body.refreshToken.ifBlank { refreshToken })
                        return@Authenticator response.request.newBuilder()
                            .header("Authorization", "Bearer ${body.token}")
                            .build()
                    }
                    // The server answered and said no: the session is genuinely over
                    refreshCall.code() in listOf(400, 401, 403) || (refreshCall.isSuccessful && body?.success == false) -> {
                        endSession()
                    }
                    // 5xx and anything else is the server's trouble, not a verdict on the session: keep it
                }
            } catch (e: IOException) {
                // Offline or server unreachable: the session may be perfectly valid, so keep it and let the
                // caller's request fail. (The unreachable signal comes from the refresh client below.)
                SessionEvents.notifyServerUnreachable(NetworkProblem.from(e))
            }
            return@Authenticator null
        }
    }

    private fun endSession() {
        sessionManager.logoutUser()
        SessionEvents.notifySessionExpired()
    }

    private fun Response.count(): Int {
        var result = 1
        var r = priorResponse
        while (r != null) {
            result++
            r = r.priorResponse
        }
        return result
    }

    // Standard client with centralized AuthInterceptor and TokenAuthenticator
    private val client = OkHttpClient.Builder()
        .addInterceptor(logging)
        .addInterceptor(reachabilityInterceptor)
        .addInterceptor(authInterceptor)
        .authenticator(authenticator)
        .connectTimeout(20, TimeUnit.SECONDS)
        // The server sleeps when idle and takes 30-60 s to wake: a 30 s limit made the first request of the day fail
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(75, TimeUnit.SECONDS)
        .build()

    // Separate clean client for external APIs (like Weather)
    private val cleanClient = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(30, TimeUnit.SECONDS)
        .build()

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()
            .create(ApiService::class.java)
    }

    private const val WEATHER_BASE_URL = "https://api.openweathermap.org/data/2.5/"

    val weatherService: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl(WEATHER_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(cleanClient)
            .build()
            .create(WeatherApiService::class.java)
    }
}
