package com.example.automate.feature.diagnostics.data

import com.example.automate.feature.diagnostics.data.mapper.toDiagnosticError
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.google.gson.JsonSyntaxException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ErrorMapperTest {

    private fun httpError(code: Int): HttpException = HttpException(
        Response.error<Any>(
            code,
            """{"detail":"текст"}""".toResponseBody("application/json".toMediaType())
        )
    )

    @Test
    fun `422 стає InvalidCode`() {
        assertEquals(DiagnosticError.InvalidCode, httpError(422).toDiagnosticError())
    }

    @Test
    fun `404 стає UnknownCode`() {
        assertEquals(DiagnosticError.UnknownCode, httpError(404).toDiagnosticError())
    }

    @Test
    fun `503 і 504 стають ServiceUnavailable`() {
        assertEquals(DiagnosticError.ServiceUnavailable, httpError(503).toDiagnosticError())
        assertEquals(DiagnosticError.ServiceUnavailable, httpError(504).toDiagnosticError())
    }

    @Test
    fun `500 стає ServiceUnavailable`() {
        assertEquals(DiagnosticError.ServiceUnavailable, httpError(500).toDiagnosticError())
    }

    @Test
    fun `таймаут читання стає Timeout`() {
        assertEquals(DiagnosticError.Timeout, SocketTimeoutException().toDiagnosticError())
    }

    @Test
    fun `недосяжний хост і відмова з'єднання стають NoConnection`() {
        assertEquals(DiagnosticError.NoConnection, UnknownHostException().toDiagnosticError())
        assertEquals(DiagnosticError.NoConnection, ConnectException().toDiagnosticError())
        assertEquals(DiagnosticError.NoConnection, IOException().toDiagnosticError())
    }

    @Test
    fun `помилка розбору JSON стає InvalidResponse`() {
        assertEquals(
            DiagnosticError.InvalidResponse,
            JsonSyntaxException("broken").toDiagnosticError()
        )
    }

    @Test
    fun `невідоме виключення стає Unknown`() {
        assertEquals(DiagnosticError.Unknown, IllegalStateException().toDiagnosticError())
    }

    @Test
    fun `вже визначена категорія не змінюється`() {
        assertEquals(DiagnosticError.EmptyCode, DiagnosticError.EmptyCode.toDiagnosticError())
    }

    @Test
    fun `повідомлення для користувача не містить назви виключення`() {
        val message = UnknownHostException("automate.local").toDiagnosticError().userMessage

        assertEquals(false, message.contains("Exception"))
        assertEquals(false, message.contains("automate.local"))
    }
}
