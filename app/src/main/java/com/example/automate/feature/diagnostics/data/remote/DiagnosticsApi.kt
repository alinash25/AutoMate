package com.example.automate.feature.diagnostics.data.remote

import com.example.automate.feature.diagnostics.data.remote.dto.AnalyzeRequestDto
import com.example.automate.feature.diagnostics.data.remote.dto.AnalyzeResponseDto
import retrofit2.http.Body
import retrofit2.http.POST

interface DiagnosticsApi {

    @POST("analyze")
    suspend fun analyze(@Body request: AnalyzeRequestDto): AnalyzeResponseDto
}
