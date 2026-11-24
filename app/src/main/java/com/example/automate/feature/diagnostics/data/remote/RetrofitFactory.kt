package com.example.automate.feature.diagnostics.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Створює HTTP-клієнт. Викликається лише з composition root
 * ([com.example.automate.di.AppContainer]): екрани і ViewModel про Retrofit
 * більше не знають.
 */
object RetrofitFactory {

    private const val CONNECT_TIMEOUT_SECONDS = 5L
    private const val READ_TIMEOUT_SECONDS = 15L

    fun createApi(baseUrl: String): DiagnosticsApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DiagnosticsApi::class.java)
    }
}
