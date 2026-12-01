package com.example.automate.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.data.local.VehicleEntity
import com.example.automate.data.toInfo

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
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = viewModel::analyze,
            enabled = !state.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.loading) "Аналіз..." else "Проаналізувати")
        }

        OutlinedButton(
            onClick = onOpenHistory,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Історія діагностик")
        }

        OutlinedButton(
            onClick = onOpenMaintenance,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Обслуговування і ремонти")
        }

        if (state.loading) {
            CircularProgressIndicator()
        }

        if (state.error.isNotEmpty()) {
            Text(state.error, color = MaterialTheme.colorScheme.error)
        }

        if (state.result.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = state.result,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

/** Активне авто з гаража або підказка додати його. */
@Composable
private fun ActiveVehicleCard(vehicle: VehicleEntity?, onOpenGarage: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Активне авто", style = MaterialTheme.typography.titleSmall)
            Text(
                vehicle?.toInfo()?.label() ?: "Не вибрано. Діагностика буде без урахування авто.",
                style = MaterialTheme.typography.bodyLarge,
            )
            TextButton(onClick = onOpenGarage) {
                Text(if (vehicle == null) "Додати авто в гараж" else "Мій гараж")
            }
        }
    }
}
