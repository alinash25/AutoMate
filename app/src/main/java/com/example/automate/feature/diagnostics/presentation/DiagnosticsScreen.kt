package com.example.automate.feature.diagnostics.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.ui.severityLabel

@Composable
fun DiagnosticsScreen(
    viewModel: DiagnosticsViewModel,
    onOpenHistory: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenMaintenance: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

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

        OutlinedButton(
            onClick = onOpenMaintenance,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Обслуговування і ремонти")
        }

        when (val result = state.result) {
            DiagnosticsUiState.Idle -> Unit

            DiagnosticsUiState.Loading -> CircularProgressIndicator()

            is DiagnosticsUiState.Success -> DiagnosisCard(result.diagnosis)

            is DiagnosticsUiState.Error -> ErrorBlock(
                error = result.error,
                canRetry = result.canRetry,
                onRetry = viewModel::retry,
            )
        }
    }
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

            Text(
                text = "Серйозність: ${severityLabel(diagnosis.severity.name.lowercase())}",
                style = MaterialTheme.typography.bodyMedium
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
                vehicle?.label() ?: "Не вибрано. Діагностика буде без урахування авто.",
                style = MaterialTheme.typography.bodyLarge,
            )
            TextButton(onClick = onOpenGarage) {
                Text(if (vehicle == null) "Додати авто в гараж" else "Мій гараж")
            }
        }
    }
}
