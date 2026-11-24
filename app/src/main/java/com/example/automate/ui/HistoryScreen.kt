package com.example.automate.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.data.local.DiagnosticRecordEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onOpenRecord: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var recordPendingDelete by remember { mutableStateOf<DiagnosticRecordEntity?>(null) }
    var clearAllRequested by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Історія діагностик") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Назад") }
                },
                actions = {
                    if (uiState is HistoryUiState.Records) {
                        TextButton(onClick = { clearAllRequested = true }) {
                            Text("Очистити")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val currentState = uiState) {
                HistoryUiState.Loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )

                HistoryUiState.Empty -> EmptyHistoryMessage(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp)
                )

                is HistoryUiState.Records -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(currentState.items, key = { it.id }) { record ->
                        HistoryRow(
                            record = record,
                            onClick = { onOpenRecord(record.id) },
                            onDeleteClick = { recordPendingDelete = record }
                        )
                    }
                }
            }
        }
    }

    recordPendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { recordPendingDelete = null },
            title = { Text("Видалити запис?") },
            text = { Text("Запис ${record.code} від ${formatTimestamp(record.createdAt)} буде видалено без можливості відновлення.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(record.id)
                    recordPendingDelete = null
                }) { Text("Видалити") }
            },
            dismissButton = {
                TextButton(onClick = { recordPendingDelete = null }) { Text("Скасувати") }
            }
        )
    }

    if (clearAllRequested) {
        AlertDialog(
            onDismissRequest = { clearAllRequested = false },
            title = { Text("Очистити історію?") },
            text = { Text("Усі збережені результати діагностики буде видалено з пристрою.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAll()
                    clearAllRequested = false
                }) { Text("Очистити") }
            },
            dismissButton = {
                TextButton(onClick = { clearAllRequested = false }) { Text("Скасувати") }
            }
        )
    }
}

@Composable
private fun EmptyHistoryMessage(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Історія порожня",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Тут з'являться результати діагностики після першого успішного запиту.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HistoryRow(
    record: DiagnosticRecordEntity,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.code,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = record.resultSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(formatTimestamp(record.createdAt))
                        record.vehicle?.let { append(" · ").append(it) }
                        append(" · серйозність: ").append(severityLabel(record.severity))
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onDeleteClick) { Text("Видалити") }
        }
    }
}
