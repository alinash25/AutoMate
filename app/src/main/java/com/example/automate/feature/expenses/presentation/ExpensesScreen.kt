package com.example.automate.feature.expenses.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.feature.expenses.domain.model.Expense
import com.example.automate.feature.expenses.domain.model.ExpenseCategory
import com.example.automate.feature.expenses.domain.usecase.CategoryTotal
import com.example.automate.feature.expenses.domain.usecase.ExpensePeriod
import com.example.automate.feature.expenses.domain.usecase.ExpenseSummary
import com.example.automate.feature.expenses.domain.usecase.FuelConsumption
import com.example.automate.ui.components.EmptyState
import com.example.automate.ui.components.LabeledValue
import com.example.automate.ui.components.SectionCard
import com.example.automate.ui.formatConsumption
import com.example.automate.ui.formatDate
import com.example.automate.ui.formatKm
import com.example.automate.ui.formatLiters
import com.example.automate.ui.formatMoney
import com.example.automate.ui.formatPercent

/**
 * Екран витрат: зведення й аналітика вгорі, перелік витрат нижче.
 *
 * Середня витрата пального винесена в окрему помітну картку, бо це головна
 * цифра, заради якої водій веде облік заправок, а не просто сума грошей.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    viewModel: ExpensesViewModel,
    onAddExpense: () -> Unit,
    onOpenGarage: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val period by viewModel.period.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Expense?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Витрати") }) },
        floatingActionButton = {
            if (state is ExpensesUiState.Content) {
                ExtendedFloatingActionButton(
                    onClick = onAddExpense,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Додати витрату") },
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val current = state) {
                ExpensesUiState.NoVehicle -> EmptyState(
                    icon = Icons.Filled.DirectionsCar,
                    title = "Спочатку додайте авто",
                    description = "Витрати на пальне, ремонт і обслуговування " +
                        "ведуться окремо для кожного автомобіля.",
                    actionLabel = "Відкрити гараж",
                    onAction = onOpenGarage,
                    modifier = Modifier.align(Alignment.Center),
                )

                is ExpensesUiState.Content -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { FuelConsumptionCard(current.fuelConsumption) }

                    item {
                        PeriodSelector(
                            selected = period,
                            onSelect = viewModel::onPeriodChange,
                        )
                    }

                    item { SummaryCard(current.summary) }

                    item {
                        Text(
                            "Останні витрати",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    if (current.expenses.isEmpty()) {
                        item {
                            Text(
                                "Витрат ще немає. Додайте заправку або ремонт, щоб " +
                                    "побачити аналітику.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(current.expenses, key = { it.id }) { expense ->
                            ExpenseRow(
                                expense = expense,
                                onDelete = { pendingDelete = expense },
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { expense ->
        AlertDialogDelete(
            expense = expense,
            onConfirm = {
                viewModel.delete(expense.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun FuelConsumptionCard(consumption: FuelConsumption) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocalGasStation,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    "Середня витрата пального",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }

            when (consumption) {
                is FuelConsumption.Calculated -> {
                    Text(
                        formatConsumption(consumption.litersPer100Km),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                    Text(
                        "За ${formatKm(consumption.totalDistanceKm)} і " +
                            "${formatLiters(consumption.totalLiters)} " +
                            "(${pluralIntervals(consumption.intervalsUsed)} між повними заправками).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Пальне в розрахунку: ${formatMoney(consumption.totalFuelCost)}, " +
                            "${formatMoney(consumption.costPer100Km)} на 100 км.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                is FuelConsumption.NotEnoughData -> Text(
                    text = notEnoughDataHint(consumption.reason),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private fun notEnoughDataHint(reason: FuelConsumption.NotEnoughData.Reason): String =
    when (reason) {
        FuelConsumption.NotEnoughData.Reason.NO_FUEL_RECORDS ->
            "Додайте заправки, щоб застосунок порахував витрату пального."

        FuelConsumption.NotEnoughData.Reason.NEED_SECOND_FULL_TANK ->
            "Потрібна ще одна повна заправка з указаним пробігом: витрата " +
                "рахується за відстанню між двома повними баками."

        FuelConsumption.NotEnoughData.Reason.NO_MILEAGE ->
            "У заправок не вказано пробіг, тому відстань невідома. Додайте " +
                "пробіг на момент заправки."

        FuelConsumption.NotEnoughData.Reason.ZERO_DISTANCE ->
            "Між заправками немає пройденої відстані. Перевірте введений пробіг."
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodSelector(
    selected: ExpensePeriod,
    onSelect: (ExpensePeriod) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExpensePeriod.entries.forEach { period ->
            FilterChip(
                selected = selected == period,
                onClick = { onSelect(period) },
                label = { Text(period.label) },
            )
        }
    }
}

@Composable
private fun SummaryCard(summary: ExpenseSummary) {
    SectionCard(
        title = "Разом за ${summary.period.label.lowercase()}",
        icon = Icons.Filled.Payments,
    ) {
        LabeledValue(
            label = "Усі витрати",
            value = formatMoney(summary.total),
            monospace = true,
        )
        summary.costPerKm?.let { perKm ->
            LabeledValue(
                label = "Вартість кілометра",
                value = formatMoney(perKm),
            )
        }
        LabeledValue(
            label = "Кількість записів",
            value = summary.recordCount.toString(),
        )

        if (summary.byCategory.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            summary.byCategory.forEach { category ->
                CategoryBar(category)
            }
        }
    }
}

@Composable
private fun CategoryBar(total: CategoryTotal) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "${total.category.label} · ${formatPercent(total.share)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                formatMoney(total.amount),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        LinearProgressIndicator(
            progress = { total.share.toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
        )
    }
}

@Composable
private fun ExpenseRow(
    expense: Expense,
    onDelete: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(
                    imageVector = if (expense.category == ExpenseCategory.FUEL) {
                        Icons.Filled.LocalGasStation
                    } else {
                        Icons.Filled.Payments
                    },
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp).size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(expense.category.label, style = MaterialTheme.typography.titleSmall)
                Text(
                    buildString {
                        append(formatDate(expense.spentAt))
                        expense.liters?.let { append(" · ").append(formatLiters(it)) }
                        if (expense.category == ExpenseCategory.FUEL) {
                            append(if (expense.isFullTank) " · повний бак" else " · часткова")
                        }
                        expense.note?.takeIf { it.isNotBlank() }
                            ?.let { append(" · ").append(it) }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                formatMoney(expense.amount),
                style = MaterialTheme.typography.titleSmall,
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Видалити витрату")
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun AlertDialogDelete(
    expense: Expense,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Видалити витрату?") },
        text = {
            Text(
                "${expense.category.label} на ${formatMoney(expense.amount)} " +
                    "від ${formatDate(expense.spentAt)}."
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Видалити") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } },
    )
}

/**
 * Українська множина для слова «інтервал»: 1 інтервал, 2 інтервали, 5 інтервалів.
 */
private fun pluralIntervals(count: Int): String {
    val n = count % 100
    val n1 = count % 10
    val word = when {
        n in 11..14 -> "інтервалів"
        n1 == 1 -> "інтервал"
        n1 in 2..4 -> "інтервали"
        else -> "інтервалів"
    }
    return "$count $word"
}
