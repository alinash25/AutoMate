package com.example.automate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.automate.network.AnalyzeRequest
import com.example.automate.network.AnalyzeResponse
import com.example.automate.network.RetrofitClient
import com.example.automate.ui.theme.AutoMateTheme
import kotlinx.coroutines.launch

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
    var state by remember { mutableStateOf<DiagnosisState>(DiagnosisState.Idle) }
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
            onClick = { analyze() },
            enabled = state !is DiagnosisState.Loading,
            modifier = Modifier.fillMaxWidth(),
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
    }
}
