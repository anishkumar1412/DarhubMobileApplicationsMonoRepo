package com.darhub.darhubpilot.data.network

import com.darhub.darhubpilot.data.auth.RefreshApiResult
import com.darhub.darhubpilot.data.auth.TokenRefresher
import com.darhub.darhubpilot.data.model.RefreshResponse
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Header
import retrofit2.http.POST
import java.io.IOException

/** POST api/refresh-token: the refresh token goes in the Authorization header as `Bearer <refreshToken>`. */
interface AuthRefreshApi {
    @POST("api/refresh-token")
    fun refresh(@Header("Authorization") bearerRefreshToken: String): Call<RefreshResponse>
}

/**
 * Calls the refresh endpoint on its own bare HTTP client: no AuthInterceptor, no TokenAuthenticator.
 * That is what makes a refresh loop impossible.
 */
class RetrofitTokenRefresher(baseUrl: String, client: OkHttpClient) : TokenRefresher {

    private val api: AuthRefreshApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AuthRefreshApi::class.java)

    override fun refresh(refreshToken: String): RefreshApiResult = try {
        val response = api.refresh("Bearer $refreshToken").execute()
        val body = response.body()
        when {
            response.isSuccessful && body?.success == true &&
                !body.token.isNullOrBlank() && !body.refreshToken.isNullOrBlank() ->
                RefreshApiResult.Success(body.token, body.refreshToken)
            // 400 REFRESH_TOKEN_REQUIRED, 401 REFRESH_TOKEN_EXPIRED, 403, 404 user gone: the refresh token is dead
            response.code() in listOf(400, 401, 403, 404) -> RefreshApiResult.Rejected
            // 429, 5xx, or an unexpected body: unknown, so do not end the session
            else -> RefreshApiResult.TransientFailure
        }
    } catch (_: IOException) {
        RefreshApiResult.TransientFailure
    }
}
