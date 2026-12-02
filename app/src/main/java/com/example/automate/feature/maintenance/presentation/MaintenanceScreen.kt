package com.example.automate.feature.maintenance.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.usecase.ReminderStatus
import com.example.automate.feature.maintenance.domain.usecase.ServiceReminder
import com.example.automate.ui.components.EmptyState
import com.example.automate.ui.components.LabeledValue
import com.example.automate.ui.components.SectionCard
import com.example.automate.ui.components.StatusChip
import com.example.automate.ui.formatDate
import com.example.automate.ui.formatDaysLeft
import com.example.automate.ui.formatKm
import com.example.automate.ui.formatKmLeft
import com.example.automate.ui.formatMileage
import com.example.automate.ui.formatMoney
import com.example.automate.ui.reminderAppearance
import com.example.automate.ui.reminderStatusLabel

/**
 * Екран обслуговування: нагадування вгорі, виконані роботи нижче.
 *
 * Такий порядок свідомий: водій відкриває цей екран з питанням «що треба
 * зробити», а не «що я вже зробив». Прострочені роботи завдяки сортуванню в
 * use case виявляються першими в списку.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceScreen(
    viewModel: MaintenanceViewModel,
    onAddRecord: () -> Unit,
    onOpenGarage: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<MaintenanceRecord?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Обслуговування") }) },
        floatingActionButton = {
            if (state is MaintenanceUiState.Content) {
                ExtendedFloatingActionButton(
                    onClick = onAddRecord,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Додати роботу") },
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val current = state) {
                MaintenanceUiState.NoVehicle -> EmptyState(
                    icon = Icons.Filled.DirectionsCar,
                    title = "Спочатку додайте авто",
                    description = "Нагадування про заміну масла, фільтрів і ГРМ " +
                        "рахуються від пробігу конкретного автомобіля.",
                    actionLabel = "Відкрити гараж",
                    onAction = onOpenGarage,
                    modifier = Modifier.align(Alignment.Center),
                )

                is MaintenanceUiState.Content -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        SectionCard(
                            title = current.vehicle.displayName,
                            subtitle = "Поточний пробіг за даними гаража",
                            icon = Icons.Filled.DirectionsCar,
                        ) {
                            LabeledValue(
                                label = "Пробіг",
                                value = formatMileage(current.vehicle.mileageKm),
                                monospace = true,
                            )
                            LabeledValue(
                                label = "Витрачено на обслуговування",
                                value = formatMoney(current.records.sumOf { it.cost ?: 0.0 }),
                            )
                        }
                    }

                    item {
                        Text(
                            "Нагадування",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    items(current.reminders, key = { it.type.name }) { reminder ->
                        ReminderCard(reminder)
                    }

                    item {
                        Text(
                            "Виконані роботи",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }

                    if (current.records.isEmpty()) {
                        item {
                            Text(
                                "Записів ще немає. Додайте виконану роботу, щоб " +
                                    "застосунок почав рахувати інтервали.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(current.records, key = { it.id }) { record ->
                            RecordRow(
                                record = record,
                                onDelete = { pendingDelete = record },
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Видалити запис?") },
            text = {
                Text(
                    "${record.type.label} на пробігу ${formatKm(record.mileageKm)}. " +
                        "Після видалення нагадування для цього типу роботи " +
                        "буде перераховано."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(record.id)
                        pendingDelete = null
                    }
                ) { Text("Видалити") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Скасувати") }
            },
        )
    }
}

@Composable
private fun ReminderCard(reminder: ServiceReminder) {
    val appearance = reminderAppearance(reminder.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = appearance.container),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = appearance.icon,
                        contentDescription = null,
                        tint = appearance.content,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        reminder.type.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = appearance.content,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
                StatusChip(
                    text = reminderStatusLabel(reminder.status),
                    containerColor = appearance.content.copy(alpha = 0.14f),
                    contentColor = appearance.content,
                )
            }

            if (reminder.status == ReminderStatus.UNKNOWN) {
                Text(
                    "Немає жодного запису про цю роботу, тому інтервал ще " +
                        "не відлічується.",
                    style = MaterialTheme.typography.bodySmall,
                    color = appearance.content,
                )
            } else {
                reminder.kmLeft?.let { km ->
                    Text(
                        "За пробігом: ${formatKmLeft(km)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = appearance.content,
                    )
                }
                reminder.daysLeft?.let { days ->
                    Text(
                        "За часом: ${formatDaysLeft(days)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = appearance.content,
                    )
                }
                reminder.lastPerformedAt?.let { at ->
                    Text(
                        "Останній раз: ${formatDate(at)}" +
                            (reminder.lastMileageKm?.let { ", ${formatKm(it)}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = appearance.content,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordRow(
    record: MaintenanceRecord,
    onDelete: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Build,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(record.type.label, style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(
                        formatDate(record.performedAt),
                        formatKm(record.mileageKm),
                        record.cost?.let { formatMoney(it) },
                        record.serviceName,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                record.note?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Видалити запис")
            }
        }
        HorizontalDivider()
    }
}
