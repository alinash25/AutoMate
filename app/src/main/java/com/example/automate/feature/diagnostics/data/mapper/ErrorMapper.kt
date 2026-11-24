package com.example.automate.feature.diagnostics.data.mapper

import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.google.gson.JsonParseException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Перетворює технічне виключення у визначену категорію помилки.
 *
 * Це єдине місце, де типи Retrofit, OkHttp і Gson зустрічаються з предметною
 * областю. Вище шару data вони не виходять.
 */
fun Throwable.toDiagnosticError(): DiagnosticError = when (this) {
    is DiagnosticError -> this

    is HttpException -> when (code()) {
        422 -> DiagnosticError.InvalidCode
        404 -> DiagnosticError.UnknownCode
        503, 504 -> DiagnosticError.ServiceUnavailable
        in 500..599 -> DiagnosticError.ServiceUnavailable
        else -> DiagnosticError.Unknown
    }

    is SocketTimeoutException -> DiagnosticError.Timeout
    is UnknownHostException, is ConnectException -> DiagnosticError.NoConnection
    is JsonParseException -> DiagnosticError.InvalidResponse
    is IOException -> DiagnosticError.NoConnection

    else -> DiagnosticError.Unknown
}
