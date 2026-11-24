package com.example.automate.feature.diagnostics.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.ui.components.StatusChip
import com.example.automate.ui.formatMileage
import com.example.automate.ui.severityAppearance
import com.example.automate.ui.severityLabel
import com.example.automate.ui.sourceLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    viewModel: DiagnosticsViewModel,
    onOpenHistory: () -> Unit,
    onOpenGarage: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text("AutoMate") }) }) { padding ->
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

        ActiveVehicleCard(vehicle = state.vehicle, onOpenGarage = onOpenGarage)

        OutlinedTextField(
            value = state.code,
            onValueChange = viewModel::onCodeChange,
            label = { Text("OBD-II код помилки") },
            placeholder = { Text("Наприклад, P0301") },
            singleLine = true,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        VehicleSection(
            state = state,
            onToggle = viewModel::toggleVehicleSection,
            onBrandChange = viewModel::onBrandChange,
            onModelChange = viewModel::onModelChange,
            onYearChange = viewModel::onYearChange,
        )

        Button(
            onClick = viewModel::analyze,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.isLoading) "Аналіз..." else "Проаналізувати")
        }

        OutlinedButton(
            onClick = onOpenHistory,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Історія діагностик")
        }

        when (val result = state.result) {
            DiagnosticsUiState.Idle -> Unit

            DiagnosticsUiState.Loading -> LoadingBlock()

            is DiagnosticsUiState.Success -> DiagnosisCard(result.diagnosis)

            is DiagnosticsUiState.NoResult -> NoResultBlock(
                code = result.code,
                onStartOver = viewModel::clearResult,
            )

            is DiagnosticsUiState.Error -> ErrorBlock(
                error = result.error,
                canRetry = result.canRetry,
                onRetry = viewModel::retry,
            )
        }
    }
    }
}

@Composable
private fun LoadingBlock() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text(
            "Аналізуємо код. Це може зайняти кілька секунд.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun VehicleSection(
    state: DiagnosticsScreenState,
    onToggle: () -> Unit,
    onBrandChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
) {
    TextButton(onClick = onToggle, enabled = !state.isLoading) {
        Text(
            when {
                state.vehicleSectionExpanded -> "Згорнути дані автомобіля"
                state.vehicle != null -> "Змінити дані авто для цього запиту"
                else -> "Додати дані автомобіля (необов'язково)"
            }
        )
    }

    if (!state.vehicleSectionExpanded) {
        if (state.hasVehicleInput) {
            Text(
                text = "Враховуємо: ${listOf(state.brand, state.model, state.year)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")}" +
                    if (state.usesActiveVehicle) " (активне авто з гаража)" else "",
                style = MaterialTheme.typography.bodySmall
            )
        }
        return
    }

    Text(
        text = "Марка, модель і рік допомагають врахувати відомі особливості " +
            "саме вашого автомобіля. Інших даних застосунок не передає.",
        style = MaterialTheme.typography.bodySmall
    )

    OutlinedTextField(
        value = state.brand,
        onValueChange = onBrandChange,
        label = { Text("Марка") },
        placeholder = { Text("Skoda") },
        singleLine = true,
        enabled = !state.isLoading,
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = state.model,
        onValueChange = onModelChange,
        label = { Text("Модель") },
        placeholder = { Text("Octavia") },
        singleLine = true,
        enabled = !state.isLoading,
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = state.year,
        onValueChange = onYearChange,
        label = { Text("Рік випуску") },
        placeholder = { Text("2014") },
        singleLine = true,
        enabled = !state.isLoading,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun DiagnosisCard(diagnosis: Diagnosis) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(diagnosis.code, style = MaterialTheme.typography.titleLarge)
            Text(diagnosis.problem, style = MaterialTheme.typography.bodyLarge)

            val appearance = severityAppearance(diagnosis.severity)
            StatusChip(
                text = "Серйозність: ${severityLabel(diagnosis.severity.name.lowercase())}",
                containerColor = appearance.container,
                contentColor = appearance.content,
            )

            if (diagnosis.possibleCauses.isNotEmpty()) {
                Text("Можливі причини", style = MaterialTheme.typography.titleSmall)
                diagnosis.possibleCauses.forEach { cause ->
                    Text("• $cause", style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (diagnosis.recommendations.isNotEmpty()) {
                Text("Рекомендації", style = MaterialTheme.typography.titleSmall)
                diagnosis.recommendations.forEach { recommendation ->
                    Text("• $recommendation", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Text(
                text = if (diagnosis.needsService) {
                    "Потрібен візит до автосервісу"
                } else {
                    "Візит до автосервісу можна відкласти до планового ТО"
                },
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider()

            // Джерело показується завжди: воно пояснює, наскільки точним
            // є розбір і звідки він узявся.
            Text(
                text = "Джерело розбору: ${sourceLabel(diagnosis.source)}",
                style = MaterialTheme.typography.bodySmall
            )

            // Ідентифікатор запиту потрібен, щоб знайти цей самий запит у логах
            // backend при зверненні за підтримкою (дефект FT-10).
            diagnosis.requestId?.let { requestId ->
                Text(
                    text = "Номер запиту: $requestId",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun NoResultBlock(code: String, onStartOver: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Пояснення немає", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Код $code виглядає правильно, але застосунок не може " +
                    "дати для нього надійного розбору. Це обмеження довідника, " +
                    "а не ознака того, що з автомобілем усе гаразд.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Що робити: перевірити код на сканері ще раз або " +
                    "пройти приладову діагностику в автосервісі.",
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onStartOver) {
                Text("Ввести інший код")
            }
        }
    }
}

@Composable
private fun ErrorBlock(
    error: DiagnosticError,
    canRetry: Boolean,
    onRetry: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = error.userMessage,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyLarge
            )

            if (canRetry) {
                Button(onClick = onRetry) {
                    Text("Повторити")
                }
            }
        }
    }
}

/** Активне авто з гаража або підказка додати його. */
@Composable
private fun ActiveVehicleCard(vehicle: Vehicle?, onOpenGarage: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Активне авто", style = MaterialTheme.typography.titleSmall)
            Text(
                vehicle?.let { "${it.fullName}, ${formatMileage(it.mileageKm)}" } ?: "Не вибрано. Діагностика буде без урахування авто.",
                style = MaterialTheme.typography.bodyLarge,
            )
            TextButton(onClick = onOpenGarage) {
                Text(if (vehicle == null) "Додати авто в гараж" else "Мій гараж")
            }
        }
    }
}
