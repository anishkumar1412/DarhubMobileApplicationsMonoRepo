package com.darhub.krishikart.data.network

import android.content.Context
import com.darhub.krishikart.ui.util.SessionManager
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = "http://139.59.28.202:5000/"

    private val gson = GsonBuilder()
        .setLenient()
        .create()

    private var session: SessionManager? = null

    fun init(context: Context) {
        session = SessionManager(context)
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // The server requires a login on profile and order routes: add the token to every call.
            .addInterceptor { chain ->
                val request = chain.request()
                val token = session?.getAccessToken()
                if (request.header("Authorization") != null || token.isNullOrBlank()) {
                    chain.proceed(request)
                } else {
                    chain.proceed(request.newBuilder().header("Authorization", "Bearer $token").build())
                }
            }
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    val instance: ApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

        retrofit.create(ApiService::class.java)
    }
}
