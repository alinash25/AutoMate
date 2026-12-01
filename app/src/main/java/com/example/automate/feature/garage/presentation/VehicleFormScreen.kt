package com.example.automate.feature.garage.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.automate.feature.garage.domain.model.FuelKind
import com.example.automate.feature.garage.domain.model.VehicleField
import com.example.automate.feature.garage.domain.model.VehicleRules
import com.example.automate.feature.garage.domain.model.VehicleValidation

/**
 * Форма додавання або редагування авто.
 *
 * Правила перевірки ті самі, що й у лаб. 3 ([VehicleRules]); пробіг тепер
 * обовʼязковий, додано номерний знак і тип пального.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VehicleFormScreen(
    vehicleId: Long?,
    viewModel: GarageViewModel,
    onDone: () -> Unit,
) {
    var brand by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable { mutableStateOf("") }
    var year by rememberSaveable { mutableStateOf("") }
    var mileage by rememberSaveable { mutableStateOf("") }
    var plate by rememberSaveable { mutableStateOf("") }
    var fuel by rememberSaveable { mutableStateOf(FuelKind.PETROL) }
    var errors by remember { mutableStateOf<Map<VehicleField, String>>(emptyMap()) }
    var loaded by rememberSaveable { mutableStateOf(vehicleId == null) }

    LaunchedEffect(vehicleId) {
        if (vehicleId != null && !loaded) {
            viewModel.load(vehicleId)?.let {
                brand = it.brand
                model = it.model
                year = it.year?.toString().orEmpty()
                mileage = it.mileageKm.toString()
                plate = it.plate.orEmpty()
                fuel = it.fuel
            }
            loaded = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vehicleId == null) "Нове авто" else "Редагування авто") },
                navigationIcon = { TextButton(onClick = onDone) { Text("Скасувати") } },
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            @Composable
            fun field(value: String, onChange: (String) -> Unit, label: String, key: VehicleField?, number: Boolean = false) =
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

            field(brand, { brand = it }, "Марка *", VehicleField.BRAND)
            field(model, { model = it }, "Модель *", VehicleField.MODEL)
            field(year, { year = it }, "Рік випуску", VehicleField.YEAR, number = true)
            field(mileage, { mileage = it }, "Поточний пробіг, км *", VehicleField.MILEAGE, number = true)
            field(plate, { plate = it }, "Номерний знак", null)

            Text("Пальне", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FuelKind.entries.forEach { kind ->
                    FilterChip(
                        selected = fuel == kind,
                        onClick = { fuel = kind },
                        label = { Text(kind.label) },
                    )
                }
            }

            Button(
                onClick = {
                    when (val r = VehicleRules.validate(brand, model, year, mileage, plate, fuel)) {
                        is VehicleValidation.Valid -> viewModel.save(vehicleId, r.vehicle, onDone)
                        is VehicleValidation.Invalid -> errors = r.errors
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Зберегти") }
        }
    }
}
