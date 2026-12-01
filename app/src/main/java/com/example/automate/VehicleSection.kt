package com.example.automate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.automate.data.VehicleField
import com.example.automate.data.VehicleInfo
import com.example.automate.data.VehicleRules
import com.example.automate.data.VehicleValidation

/**
 * Блок «Мій автомобіль» над полем коду.
 *
 * Згорнутий стан показує збережене авто, розгорнутий — форму з перевіркою полів.
 * Дані авто передаються в запит /analyze (brand, model, year), щоб результат
 * стосувався конкретного автомобіля, а не «авто взагалі».
 */
@Composable
fun VehicleSection(
    vehicle: VehicleInfo?,
    onSave: (VehicleInfo) -> Unit,
    onClear: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Мій автомобіль", style = MaterialTheme.typography.titleMedium)
            if (editing) {
                VehicleForm(
                    initial = vehicle,
                    onSave = {
                        onSave(it)
                        editing = false
                    },
                    onCancel = { editing = false },
                )
            } else if (vehicle == null) {
                Text(
                    "Додайте авто, щоб діагностика враховувала марку, модель і рік.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = { editing = true }) { Text("Додати автомобіль") }
            } else {
                Text(vehicle.label(), style = MaterialTheme.typography.bodyLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { editing = true }) { Text("Змінити") }
                    TextButton(onClick = onClear) { Text("Прибрати") }
                }
            }
        }
    }
}

@Composable
private fun VehicleForm(
    initial: VehicleInfo?,
    onSave: (VehicleInfo) -> Unit,
    onCancel: () -> Unit,
) {
    var brand by remember { mutableStateOf(initial?.brand.orEmpty()) }
    var model by remember { mutableStateOf(initial?.model.orEmpty()) }
    var year by remember { mutableStateOf(initial?.year?.toString().orEmpty()) }
    var mileage by remember { mutableStateOf(initial?.mileageKm?.toString().orEmpty()) }
    var errors by remember { mutableStateOf<Map<VehicleField, String>>(emptyMap()) }

    @Composable
    fun field(
        value: String,
        onChange: (String) -> Unit,
        label: String,
        key: VehicleField,
        number: Boolean = false,
    ) = OutlinedTextField(
        value = value,
        onValueChange = {
            onChange(it)
            errors = errors - key
        },
        label = { Text(label) },
        singleLine = true,
        isError = key in errors,
        supportingText = errors[key]?.let { { Text(it) } },
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth(),
    )

    field(brand, { brand = it }, "Марка *", VehicleField.BRAND)
    field(model, { model = it }, "Модель *", VehicleField.MODEL)
    field(year, { year = it }, "Рік випуску", VehicleField.YEAR, number = true)
    field(mileage, { mileage = it }, "Пробіг, км", VehicleField.MILEAGE, number = true)

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
            when (val r = VehicleRules.validate(brand, model, year, mileage)) {
                is VehicleValidation.Valid -> onSave(r.vehicle)
                is VehicleValidation.Invalid -> errors = r.errors
            }
        }) { Text("Зберегти") }
        TextButton(onClick = onCancel) { Text("Скасувати") }
    }
}
