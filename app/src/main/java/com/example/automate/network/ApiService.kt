
package com.example.automate.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

data class AnalyzeRequest(
    val code: String,
    val brand: String? = null,
    val model: String? = null,
    val year: Int? = null
)

data class AnalyzeResponse(
    val code: String,
    val problem: String,
    val possible_causes: List<String>,
    val severity: String,
    val recommendations: List<String>,
    val needs_service: Boolean
)

interface ApiService {
    @POST("analyze")
    suspend fun analyze(
        @Body request: AnalyzeRequest
    ): AnalyzeResponse
}

object RetrofitClient {
    private const val BASE_URL = "http://10.0.2.2:8000/"

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}