
package com.example.automate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.automate.network.AnalyzeRequest
import com.example.automate.network.RetrofitClient
import com.example.automate.ui.theme.AutoMateTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("AutoMate", style = MaterialTheme.typography.headlineLarge)

        Text(
            "Діагностика автомобіля за OBD-II кодом",
            style = MaterialTheme.typography.bodyLarge
        )

        OutlinedTextField(
            value = code,
            onValueChange = {
                code = it.uppercase()
                error = ""
                result = ""
            },
            label = { Text("OBD-II код помилки") },
            placeholder = { Text("Наприклад, P0301") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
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
            Text(if (loading) "Аналіз..." else "Проаналізувати")
        }

        if (loading) {
            CircularProgressIndicator()
        }

        if (error.isNotEmpty()) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        if (result.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = result,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}
