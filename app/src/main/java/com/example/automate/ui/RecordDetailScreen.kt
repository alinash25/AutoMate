package com.example.automate.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDetailScreen(
    recordId: Long,
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
) {
    val record by viewModel.selected.collectAsStateWithLifecycle()

    LaunchedEffect(recordId) {
        viewModel.loadRecord(recordId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(record?.code ?: "Результат") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Назад") }
                }
            )
        }
    ) { padding ->
        val current = record

        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Запис явно позначений як історичний, щоб його не сплутали з новим запуском.
            Text(
                text = "Збережений результат від ${formatTimestamp(current.createdAt)}",
                style = MaterialTheme.typography.bodySmall
            )

            Text("Запит", style = MaterialTheme.typography.titleMedium)
            Text(current.inputSummary, style = MaterialTheme.typography.bodyLarge)

            current.vehicle?.let { vehicle ->
                Text(
                    text = "Автомобіль: $vehicle",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            HorizontalDivider()

            Text("Результат", style = MaterialTheme.typography.titleMedium)
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = current.resultDetails,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Text(
                text = "Серйозність: ${severityLabel(current.severity)} · " +
                    "потрібен сервіс: ${if (current.needsService) "так" else "ні"} · " +
                    "стан: ${current.status}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
