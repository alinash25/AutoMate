package com.example.automate.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.data.FuelKind
import com.example.automate.data.formatKm
import com.example.automate.data.local.VehicleEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(
    viewModel: GarageViewModel,
    onAddVehicle: () -> Unit,
    onEditVehicle: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<VehicleEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Мій гараж") },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddVehicle,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Додати авто") },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = uiState) {
                GarageUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                GarageUiState.Empty -> Text(
                    "У гаражі ще немає автомобілів.\nДодайте перше авто: воно стане активним " +
                        "для діагностики і журналу обслуговування.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                )
                is GarageUiState.Vehicles -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            "Натисніть на авто, щоб зробити його активним.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    items(s.items, key = { it.id }) { vehicle ->
                        VehicleRow(
                            vehicle = vehicle,
                            active = vehicle.id == s.activeId,
                            onSelect = { viewModel.select(vehicle.id) },
                            onEdit = { onEditVehicle(vehicle.id) },
                            onDelete = { pendingDelete = vehicle },
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { vehicle ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Видалити авто?") },
            text = {
                Text("${vehicle.brand} ${vehicle.model} буде видалено разом з журналом обслуговування. Дію не можна скасувати.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(vehicle.id)
                    pendingDelete = null
                }) { Text("Видалити") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Скасувати") } },
        )
    }
}

@Composable
private fun VehicleRow(
    vehicle: VehicleEntity,
    active: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
        colors = if (active) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.DirectionsCar,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 12.dp),
                )
                Text(
                    "${vehicle.brand} ${vehicle.model}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (active) AssistChip(onClick = {}, label = { Text("Активне") })
            }
            Text(
                listOfNotNull(
                    vehicle.year?.toString(),
                    "${formatKm(vehicle.mileageKm)} км",
                    FuelKind.fromStorage(vehicle.fuel).label,
                    vehicle.plate,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row {
                TextButton(onClick = onEdit) { Text("Редагувати") }
                TextButton(onClick = onDelete) { Text("Видалити") }
            }
        }
    }
}
