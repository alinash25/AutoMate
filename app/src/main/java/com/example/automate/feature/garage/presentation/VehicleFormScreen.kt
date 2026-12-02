package com.example.automate.feature.garage.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.automate.feature.garage.domain.model.FuelType
import com.example.automate.feature.garage.domain.model.VehicleField
import com.example.automate.ui.components.SectionCard

/**
 * Форма додавання і редагування авто.
 *
 * Обовʼязкові поля це лише марка, модель і пробіг: VIN, держномер та обʼєм бака
 * потрібні не всім, і вимагати їх означало б не пустити користувача далі через
 * дані, яких він зараз не має під рукою.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VehicleFormScreen(
    viewModel: GarageViewModel,
    vehicleId: Long?,
    onDone: () -> Unit,
) {
    val form by viewModel.form.collectAsStateWithLifecycle()

    // Форма наповнюється один раз на відкриття екрана: повторний виклик під час
    // рекомпозиції затирав би введене користувачем.
    LaunchedEffect(vehicleId) {
        if (vehicleId == null) viewModel.startAdding() else viewModel.loadForEditing(vehicleId)
    }

    LaunchedEffect(form.isSaved) {
        if (form.isSaved) {
            viewModel.consumeSaved()
            onDone()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (form.isEditing) "Редагувати авто" else "Нове авто") },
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
            SectionCard(title = "Автомобіль") {
                OutlinedTextField(
                    value = form.brand,
                    onValueChange = viewModel::onBrandChange,
                    label = { Text("Марка") },
                    placeholder = { Text("Наприклад, Volkswagen") },
                    singleLine = true,
                    isError = form.errors.containsKey(VehicleField.BRAND),
                    supportingText = form.errors[VehicleField.BRAND]?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = form.model,
                    onValueChange = viewModel::onModelChange,
                    label = { Text("Модель") },
                    placeholder = { Text("Наприклад, Passat B7") },
                    singleLine = true,
                    isError = form.errors.containsKey(VehicleField.MODEL),
                    supportingText = form.errors[VehicleField.MODEL]?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = form.year,
                        onValueChange = viewModel::onYearChange,
                        label = { Text("Рік") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = form.errors.containsKey(VehicleField.YEAR),
                        supportingText = form.errors[VehicleField.YEAR]?.let { { Text(it) } },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = form.mileage,
                        onValueChange = viewModel::onMileageChange,
                        label = { Text("Пробіг, км") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = form.errors.containsKey(VehicleField.MILEAGE),
                        supportingText = form.errors[VehicleField.MILEAGE]?.let { { Text(it) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SectionCard(title = "Пальне") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FuelType.entries.forEach { fuel ->
                        FilterChip(
                            selected = form.fuel == fuel,
                            onClick = { viewModel.onFuelChange(fuel) },
                            label = { Text(fuel.label) },
                        )
                    }
                }

                if (form.fuel.consumesLiquidFuel) {
                    OutlinedTextField(
                        value = form.tankLiters,
                        onValueChange = viewModel::onTankChange,
                        label = { Text("Обʼєм бака, л (необовʼязково)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = form.errors.containsKey(VehicleField.TANK),
                        supportingText = form.errors[VehicleField.TANK]?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            SectionCard(
                title = "Документи",
                subtitle = "Необовʼязкові поля, потрібні для власного обліку",
            ) {
                OutlinedTextField(
                    value = form.plate,
                    onValueChange = viewModel::onPlateChange,
                    label = { Text("Держномер") },
                    placeholder = { Text("BC1234AA") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.vin,
                    onValueChange = viewModel::onVinChange,
                    label = { Text("VIN-код") },
                    singleLine = true,
                    supportingText = { Text("17 символів") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = viewModel::save,
                enabled = !form.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (form.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(end = 8.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Text(if (form.isEditing) "Зберегти зміни" else "Додати авто")
            }
        }
    }
}
