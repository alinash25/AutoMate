package com.example.automate.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.automate.AutoMateApplication
import com.example.automate.data.HistoryRepository
import com.example.automate.network.AnalyzeRequest
import com.example.automate.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DiagnosticsScreenState(
    val code: String = "",
    val loading: Boolean = false,
    val result: String = "",
    val error: String = "",
)

/**
 * ViewModel екрана діагностики.
 *
 * Зберігає стан екрана поза `@Composable`, тому результат не губиться при
 * повороті екрана. Запит до backend виконується тут же, напряму через
 * [RetrofitClient]. Цей технічний борг розбирається в лабораторній роботі 5.
 */
class DiagnosticsViewModel(
    private val historyRepository: HistoryRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DiagnosticsScreenState())
    val state: StateFlow<DiagnosticsScreenState> = _state.asStateFlow()

    fun onCodeChange(value: String) {
        _state.value = _state.value.copy(
            code = value.uppercase(),
            result = "",
            error = "",
        )
    }

    fun analyze() {
        val code = _state.value.code.trim()

        if (code.isBlank()) {
            _state.value = _state.value.copy(error = "Введіть OBD-II код")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, result = "", error = "")

            try {
                val response = RetrofitClient.api.analyze(AnalyzeRequest(code = code))

                val details = buildString {
                    appendLine("Код: ${response.code}")
                    appendLine("Проблема: ${response.problem}")
                    appendLine("Серйозність: ${response.severity}")
                    appendLine("Можливі причини:")
                    response.possible_causes.forEach { appendLine("• $it") }
                    appendLine("Рекомендації:")
                    response.recommendations.forEach { appendLine("• $it") }
                    append("Потрібен сервіс: ${if (response.needs_service) "Так" else "Ні"}")
                }

                // Запис у базу йде лише після успішної відповіді.
                historyRepository.save(
                    code = response.code,
                    problem = response.problem,
                    severity = response.severity,
                    needsService = response.needs_service,
                    details = details,
                )

                _state.value = _state.value.copy(loading = false, result = details)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = "Помилка: ${e.javaClass.simpleName}: ${e.message}",
                )
            }
        }
    }

    companion object {
        fun factory(application: AutoMateApplication): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { DiagnosticsViewModel(application.historyRepository) }
            }
    }
}
