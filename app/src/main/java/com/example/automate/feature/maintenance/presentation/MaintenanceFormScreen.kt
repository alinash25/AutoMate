package com.example.automate.feature.maintenance.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.feature.maintenance.domain.model.MaintenanceType
import com.example.automate.ui.components.SectionCard
import com.example.automate.ui.formatKm

/** Форма запису про виконану роботу з обслуговування. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MaintenanceFormScreen(
    viewModel: MaintenanceViewModel,
    onDone: () -> Unit,
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.startAdding() }

    LaunchedEffect(form.isSaved) {
        if (form.isSaved) {
            viewModel.consumeSaved()
            onDone()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Виконана робота") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                        )
                    }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(
                title = "Тип роботи",
                subtitle = "Від типу залежить інтервал наступного нагадування",
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MaintenanceType.entries.forEach { type ->
                        FilterChip(
                            selected = form.type == type,
                            onClick = { viewModel.onTypeChange(type) },
                            label = { Text(type.label) },
                        )
                    }
                }

                val interval = buildIntervalHint(form.type)
                Text(
                    interval,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = "Показання і вартість") {
                OutlinedTextField(
                    value = form.date,
                    onValueChange = viewModel::onDateChange,
                    label = { Text("Дата роботи (дд.мм.рррр)") },
                    singleLine = true,
                    isError = form.dateError != null,
                    supportingText = form.dateError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.mileage,
                    onValueChange = viewModel::onMileageChange,
                    label = { Text("Пробіг на момент роботи, км") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = form.mileageError != null,
                    supportingText = form.mileageError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )

                (state as? MaintenanceUiState.Content)?.let { content ->
                    Text(
                        "Поточний пробіг авто: ${formatKm(content.vehicle.mileageKm)}. " +
                            "Якщо вказати більше значення, пробіг у гаражі оновиться.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = form.cost,
                        onValueChange = viewModel::onCostChange,
                        label = { Text("Вартість, ₴") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SectionCard(title = "Деталі", subtitle = "Необовʼязково") {
                OutlinedTextField(
                    value = form.serviceName,
                    onValueChange = viewModel::onServiceNameChange,
                    label = { Text("Де виконано") },
                    placeholder = { Text("Назва сервісу або «самостійно»") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.note,
                    onValueChange = viewModel::onNoteChange,
                    label = { Text("Нотатка") },
                    placeholder = { Text("Які саме деталі встановлено") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = viewModel::save,
                enabled = !form.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Зберегти запис") }
        }
    }
}

/** Підказка про інтервал вибраного типу роботи. */
private fun buildIntervalHint(type: MaintenanceType): String {
    val km = type.intervalKm
    val months = type.intervalMonths

    return when {
        km != null && months != null ->
            "Орієнтовний інтервал: ${formatKm(km)} або $months міс., " +
                "залежно від того, що настане раніше."

        km != null -> "Орієнтовний інтервал: ${formatKm(km)}."
        months != null -> "Орієнтовний інтервал: $months міс."
        else -> "Для цього типу роботи нагадування не створюється."
    }
}
