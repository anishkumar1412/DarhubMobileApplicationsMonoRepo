package com.darhub.darhubpilot.data.network

import com.darhub.darhubpilot.BuildConfig
import com.darhub.darhubpilot.data.auth.Auth
import com.darhub.darhubpilot.data.auth.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Builds the HTTP stack:
 *
 *   UI -> AuthRepository -> DarhubApiService -> [AuthInterceptor -> TokenAuthenticator] -> backend
 *                                                       |
 *                                                  TokenManager -> TokenStorage (encrypted)
 *
 * The base URL comes from `darhub.api.baseUrl` in local.properties (see app/build.gradle.kts).
 */
object ApiClient {

    val BASE_URL: String = BuildConfig.API_BASE_URL

    /** Authenticated client used for every normal API call. */
    fun createClient(tokenManager: TokenManager, debugLogging: Boolean = BuildConfig.DEBUG): OkHttpClient =
        baseBuilder(debugLogging)
            .addInterceptor(AuthInterceptor(tokenManager))
            .authenticator(TokenAuthenticator(tokenManager))
            .build()

    /**
     * Bare client for the refresh call only: no AuthInterceptor, no TokenAuthenticator,
     * which makes a refresh loop structurally impossible.
     */
    fun createRefreshClient(debugLogging: Boolean = BuildConfig.DEBUG): OkHttpClient =
        baseBuilder(debugLogging).build()

    private fun baseBuilder(debugLogging: Boolean) = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS) // an unreachable server is reported after 15s, not 30s
        // The server sleeps when idle and takes 30-60 s to wake: 30 s made the first request of the day fail
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS) // registration uploads documents
        .addInterceptor(
            // BASIC logs only "METHOD url -> status": never headers or bodies, so no token, password or OTP can reach logcat.
            HttpLoggingInterceptor().apply {
                level = if (debugLogging) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
                redactHeader("Authorization")
            }
        )

    fun createApiService(baseUrl: String, client: OkHttpClient): DarhubApiService =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DarhubApiService::class.java)

    val apiService: DarhubApiService by lazy {
        createApiService(BASE_URL, createClient(Auth.tokenManager))
    }
}
