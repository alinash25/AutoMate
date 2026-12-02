package com.example.automate.feature.expenses.presentation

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.feature.expenses.domain.model.ExpenseCategory
import com.example.automate.ui.components.SectionCard

/** Форма додавання витрати. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseFormScreen(
    viewModel: ExpensesViewModel,
    onDone: () -> Unit,
) {
    val form by viewModel.form.collectAsStateWithLifecycle()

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
                title = { Text("Нова витрата") },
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
            SectionCard(title = "Категорія") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpenseCategory.entries.forEach { category ->
                        FilterChip(
                            selected = form.category == category,
                            onClick = { viewModel.onCategoryChange(category) },
                            label = { Text(category.label) },
                        )
                    }
                }
            }

            SectionCard(title = "Сума і пробіг") {
                OutlinedTextField(
                    value = form.amount,
                    onValueChange = viewModel::onAmountChange,
                    label = { Text("Сума, ₴") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = form.amountError != null,
                    supportingText = form.amountError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = form.mileage,
                    onValueChange = viewModel::onMileageChange,
                    label = { Text("Пробіг на момент витрати, км (необовʼязково)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Поля пального зʼявляються лише для заправки: решті категорій літри
            // і повний бак не потрібні, і показувати їх усім означало б плутати.
            if (form.category.requiresLiters) {
                SectionCard(
                    title = "Заправка",
                    subtitle = "Для розрахунку витрати пального потрібні літри " +
                        "і пробіг двох повних заправок",
                ) {
                    OutlinedTextField(
                        value = form.liters,
                        onValueChange = viewModel::onLitersChange,
                        label = { Text("Літри") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = form.litersError != null,
                        supportingText = form.litersError?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Заправив до повного бака",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                "Лише повні заправки беруть участь у розрахунку витрати",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = form.isFullTank,
                            onCheckedChange = viewModel::onFullTankChange,
                        )
                    }
                }
            }

            SectionCard(title = "Нотатка", subtitle = "Необовʼязково") {
                OutlinedTextField(
                    value = form.note,
                    onValueChange = viewModel::onNoteChange,
                    label = { Text("Коментар") },
                    placeholder = { Text("Наприклад, заправка на трасі") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = viewModel::save,
                enabled = !form.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Зберегти витрату") }
        }
    }
}
