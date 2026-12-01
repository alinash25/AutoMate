package com.example.automate.feature.maintenance.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.feature.garage.domain.model.formatKm
import com.example.automate.feature.maintenance.domain.model.MaintenanceField
import com.example.automate.feature.maintenance.domain.model.MaintenanceKind
import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.model.MaintenanceRules
import com.example.automate.feature.maintenance.domain.model.MaintenanceValidation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceScreen(
    viewModel: MaintenanceViewModel,
    onOpenGarage: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showForm by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<MaintenanceRecord?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Обслуговування і ремонти") },
            )
        },
        floatingActionButton = {
            if (uiState is MaintenanceUiState.Ready) {
                ExtendedFloatingActionButton(
                    onClick = { showForm = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Додати запис") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = uiState) {
                MaintenanceUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                MaintenanceUiState.NoVehicle -> Column(
                    Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Журнал ведеться для конкретного авто. Спершу додайте автомобіль у гараж.",
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = onOpenGarage) { Text("Відкрити гараж") }
                }
                is MaintenanceUiState.Ready -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { VehicleHeader(s.vehicle, s.records.size, s.totalCost) }
                    if (s.records.isEmpty()) {
                        item {
                            Text(
                                "Записів ще немає. Додайте першу заміну масла чи ремонт, щоб мати історію обслуговування.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    items(s.records, key = { it.id }) { record ->
                        RecordRow(record, onDelete = { pendingDelete = record })
                    }
                }
            }
        }
    }

    val ready = uiState as? MaintenanceUiState.Ready
    if (showForm && ready != null) {
        MaintenanceFormDialog(
            vehicle = ready.vehicle,
            onDismiss = { showForm = false },
            onSave = {
                viewModel.add(it)
                showForm = false
            },
        )
    }

    pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Видалити запис?") },
            text = { Text("${record.kind.label} від ${MaintenanceRules.formatDate(record.performedAt)}") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(record.id)
                    pendingDelete = null
                }) { Text("Видалити") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Скасувати") } },
        )
    }
}

@Composable
private fun VehicleHeader(vehicle: Vehicle, count: Int, total: Double) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${vehicle.brand} ${vehicle.model}", style = MaterialTheme.typography.titleMedium)
            Text("Пробіг: ${formatKm(vehicle.mileageKm)} км", style = MaterialTheme.typography.bodyMedium)
            Text("Записів: $count · витрачено: ${formatMoney(total)}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun RecordRow(record: MaintenanceRecord, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(record.kind.label, style = MaterialTheme.typography.titleSmall)
            Text(
                "${MaintenanceRules.formatDate(record.performedAt)} · ${formatKm(record.mileageKm)} км" +
                    (record.cost?.let { " · ${formatMoney(it)}" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
            )
            record.serviceName?.let { Text("СТО: $it", style = MaterialTheme.typography.bodySmall) }
            record.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            TextButton(onClick = onDelete) { Text("Видалити") }
        }
    }
}

fun formatMoney(value: Double): String = "%,.0f грн".format(value).replace(',', ' ')

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaintenanceFormDialog(
    vehicle: Vehicle,
    onDismiss: () -> Unit,
    onSave: (MaintenanceRecord) -> Unit,
) {
    var kind by rememberSaveable { mutableStateOf(MaintenanceKind.OIL_CHANGE) }
    var date by rememberSaveable { mutableStateOf(MaintenanceRules.formatDate(System.currentTimeMillis())) }
    var mileage by rememberSaveable { mutableStateOf(vehicle.mileageKm.toString()) }
    var cost by rememberSaveable { mutableStateOf("") }
    var service by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var errors by remember { mutableStateOf<Map<MaintenanceField, String>>(emptyMap()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новий запис") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MaintenanceKind.entries.forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) })
                    }
                }
                @Composable
                fun field(value: String, onChange: (String) -> Unit, label: String, key: MaintenanceField?, number: Boolean = false) =
                    OutlinedTextField(
                        value = value,
                        onValueChange = {
                            onChange(it)
                            if (key != null) errors = errors - key
                        },
                        label = { Text(label) },
                        singleLine = true,
                        isError = key != null && key in errors,
                        supportingText = key?.let { k -> errors[k]?.let { { Text(it) } } },
                        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
                        modifier = Modifier.fillMaxWidth(),
                    )
                field(date, { date = it }, "Дата (дд.мм.рррр)", MaintenanceField.DATE)
                field(mileage, { mileage = it }, "Пробіг, км", MaintenanceField.MILEAGE, number = true)
                field(cost, { cost = it }, "Вартість, грн", MaintenanceField.COST, number = true)
                field(service, { service = it }, "СТО", null)
                field(note, { note = it }, "Нотатка", null)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when (val r = MaintenanceRules.validate(vehicle.id, kind, date, mileage, cost, service, note)) {
                    is MaintenanceValidation.Valid -> onSave(r.record)
                    is MaintenanceValidation.Invalid -> errors = r.errors
                }
            }) { Text("Зберегти") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } },
    )
}
