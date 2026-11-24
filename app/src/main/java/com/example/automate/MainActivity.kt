package com.example.automate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.automate.data.SessionHistoryStore
import com.example.automate.data.SessionRecord
import com.example.automate.network.AnalyzeRequest
import com.example.automate.network.AnalyzeResponse
import com.example.automate.network.RetrofitClient
import com.example.automate.ui.theme.AutoMateTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestLocalNetworkIfNeeded()
        setContent {
            AutoMateTheme {
                AutoMateScreen()
            }
        }
    }
}

@Composable
fun AutoMateScreen() {
    var code by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val history by SessionHistoryStore.records.collectAsState()
    val scope = rememberCoroutineScope()

    // Один запуск аналізу. Викликається і кнопкою «Проаналізувати», і кнопкою
    // «Спробувати ще раз» у стані помилки, тобто повтор працює без перезапуску застосунку.
    fun analyze() {
        val normalized = DiagnosticsLogic.normalizeCode(code)
        if (DiagnosticsLogic.isBlank(normalized)) {
            state = DiagnosisState.Error("Введіть OBD-II код, наприклад P0301.")
            return
        }
        scope.launch {
            state = DiagnosisState.Loading
            state = try {
                DiagnosisState.Success(
                    RetrofitClient.api.analyze(AnalyzeRequest(code = normalized))
                )
            } catch (e: Exception) {
                DiagnosisState.Error(DiagnosticsLogic.friendlyError(e))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("AutoMate", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Діагностика автомобіля за OBD-II кодом",
            style = MaterialTheme.typography.bodyLarge,
        )

        OutlinedTextField(
            value = code,
            onValueChange = {
                code = it.uppercase()
                // Будь-яка правка коду повертає екран у початковий стан.
                if (state !is DiagnosisState.Loading) state = DiagnosisState.Idle
            },
            label = { Text("OBD-II код помилки") },
            placeholder = { Text("Наприклад, P0301") },
            singleLine = true,
            enabled = state !is DiagnosisState.Loading,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = {
                if (code.isBlank()) {
                    error = "Введіть OBD-II код"
                    return@Button
                }

                scope.launch {
                    loading = true
                    error = ""
                    result = ""

                    try {
                        val response = RetrofitClient.api.analyze(
                            AnalyzeRequest(code = code.trim())
                        )

                        result = buildString {
                            appendLine("Код: ${response.code}")
                            appendLine("Проблема: ${response.problem}")
                            appendLine("Серйозність: ${response.severity}")
                            appendLine("Можливі причини:")
                            response.possible_causes.forEach {
                                appendLine("• $it")
                            }
                            appendLine("Рекомендації:")
                            response.recommendations.forEach {
                                appendLine("• $it")
                            }
                            append("Потрібен сервіс: ${if (response.needs_service) "Так" else "Ні"}")
                        }

                        // Запис в історію додається лише після успішної відповіді backend.
                        SessionHistoryStore.add(
                            code = response.code,
                            problem = response.problem,
                            severity = response.severity,
                            fullResult = result
                        )

                    } catch (e: Exception) {
                        error = "Помилка: ${e.javaClass.simpleName}: ${e.message}"
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state is DiagnosisState.Loading) "Аналіз..." else "Проаналізувати")
        }

        when (val s = state) {
            is DiagnosisState.Idle -> Unit
            is DiagnosisState.Loading -> CircularProgressIndicator()
            is DiagnosisState.Error -> ErrorBlock(message = s.message, onRetry = { analyze() })
            is DiagnosisState.Success -> ResultCard(result = s.result)
        }
    }
}

@Composable
private fun ErrorBlock(message: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(message, color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = onRetry) {
            Text("Спробувати ще раз")
        }
    }
}

@Composable
private fun ResultCard(result: AnalyzeResponse) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(result.code, style = MaterialTheme.typography.titleLarge)
            Text(result.problem, style = MaterialTheme.typography.bodyLarge)
            Text("Серйозність: ${DiagnosticsLogic.severityLabel(result.severity)}")

            if (result.possible_causes.isNotEmpty()) {
                Text("Можливі причини:", fontWeight = FontWeight.Bold)
                result.possible_causes.forEach { Text("• $it") }
            }
            if (result.recommendations.isNotEmpty()) {
                Text("Рекомендації:", fontWeight = FontWeight.Bold)
                result.recommendations.forEach { Text("• $it") }
            }
            Text(
                if (result.needs_service) "Потрібен візит до автосервісу"
                else "Критичного втручання не потребує",
            )
        }

        if (history.isNotEmpty()) {
            HistorySection(
                records = history,
                onRecordClick = { record ->
                    code = record.code
                    error = ""
                    result = record.fullResult
                },
                onClearClick = { SessionHistoryStore.clear() }
            )
        }
    }
}

@Composable
private fun HistorySection(
    records: List<SessionRecord>,
    onRecordClick: (SessionRecord) -> Unit,
    onClearClick: () -> Unit,
) {
    HorizontalDivider()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Останні запити (${records.size})",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onClearClick) {
            Text("Очистити")
        }
    }

    records.forEach { record ->
        HistoryRow(record = record, onClick = { onRecordClick(record) })
    }
}

@Composable
private fun HistoryRow(record: SessionRecord, onClick: () -> Unit) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${record.code} · ${timeFormat.format(Date(record.createdAt))}",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = record.problem,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
