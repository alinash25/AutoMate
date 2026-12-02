package com.example.automate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.automate.data.SessionHistoryStore
import com.example.automate.data.SessionRecord
import com.example.automate.data.VehicleInfo
import com.example.automate.data.VehicleStore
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
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        requestLocalNetworkIfNeeded()
        setContent {
            AutoMateTheme {
                AutoMateScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoMateScreen() {
    var code by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<DiagnosisState>(DiagnosisState.Idle) }
    var inputError by remember { mutableStateOf<String?>(null) }
    val history by SessionHistoryStore.records.collectAsState()
    val vehicle by VehicleStore.vehicle.collectAsState()
    // Авто, для якого отримано поточний результат: показується на картці.
    var analyzedFor by remember { mutableStateOf<VehicleInfo?>(null) }
    val scope = rememberCoroutineScope()

    fun analyze() {
        val normalized = DiagnosticsLogic.normalizeCode(code)
        if (DiagnosticsLogic.isBlank(normalized)) {
            inputError = "Введіть OBD-II код"
            return
        }
        inputError = null
        val car = vehicle
        scope.launch {
            state = DiagnosisState.Loading
            state = try {
                val response = RetrofitClient.api.analyze(
                    AnalyzeRequest(
                        code = normalized,
                        brand = car?.brand,
                        model = car?.model,
                        year = car?.year,
                    )
                )
                analyzedFor = car
                // Запис в історію додається лише після успішної відповіді backend.
                SessionHistoryStore.add(response)
                DiagnosisState.Success(response)
            } catch (e: Exception) {
                DiagnosisState.Error(DiagnosticsLogic.friendlyError(e))
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("AutoMate") }) },
    ) { padding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Діагностика автомобіля за OBD-II кодом",
            style = MaterialTheme.typography.bodyLarge
        )

        VehicleSection(
            vehicle = vehicle,
            onSave = { VehicleStore.save(it) },
            onClear = { VehicleStore.clear() },
        )

        OutlinedTextField(
            value = code,
            onValueChange = {
                code = it.uppercase()
                inputError = null
            },
            label = { Text("OBD-II код помилки") },
            placeholder = { Text("Наприклад, P0301") },
            singleLine = true,
            isError = inputError != null,
            supportingText = inputError?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { analyze() },
            enabled = state !is DiagnosisState.Loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state is DiagnosisState.Loading) "Аналіз..." else "Проаналізувати")
        }

        when (val s = state) {
            is DiagnosisState.Idle -> Unit
            is DiagnosisState.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                Text("Аналізуємо код...")
            }
            is DiagnosisState.Success -> ResultCard(s.result, analyzedFor)
            is DiagnosisState.Error -> ErrorCard(message = s.message, onRetry = { analyze() })
        }

        if (history.isNotEmpty()) {
            HistorySection(
                records = history,
                onRecordClick = { record ->
                    code = record.code
                    inputError = null
                    analyzedFor = null
                    state = DiagnosisState.Success(record.result)
                },
                onClearClick = { SessionHistoryStore.clear() }
            )
        }
    }
    }
}

@Composable
private fun ResultCard(result: AnalyzeResponse, vehicle: VehicleInfo?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(result.code, style = MaterialTheme.typography.titleLarge)
            vehicle?.let {
                Text(
                    "Автомобіль: ${it.label()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(result.problem, style = MaterialTheme.typography.bodyLarge)
            Text(
                "Серйозність: ${DiagnosticsLogic.severityLabel(result.severity)}",
                style = MaterialTheme.typography.bodyMedium
            )
            LabeledList("Можливі причини:", result.possible_causes)
            LabeledList("Рекомендації:", result.recommendations)
            Text(
                if (result.needs_service) "Потрібен візит до автосервісу"
                else "Можна усунути самостійно",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun LabeledList(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        items.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyLarge
            )
            Button(onClick = onRetry) { Text("Спробувати ще раз") }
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
        TextButton(onClick = onClearClick) { Text("Очистити") }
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
