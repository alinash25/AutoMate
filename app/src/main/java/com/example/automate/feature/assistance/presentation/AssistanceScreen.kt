package com.example.automate.feature.assistance.presentation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automate.feature.assistance.domain.model.AssistanceContact
import com.example.automate.feature.assistance.domain.model.AssistanceKind
import com.example.automate.ui.components.StatusChip

/**
 * Екран допомоги на дорозі.
 *
 * Дзвінок відкриває системний набірник через `ACTION_DIAL`, а не `ACTION_CALL`:
 * застосунок не набирає номер сам і не потребує дозволу `CALL_PHONE`.
 * Користувач бачить номер і натискає виклик свідомо.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssistanceScreen(
    viewModel: AssistanceViewModel,
    onAddContact: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = { TopAppBar(title = { Text("Допомога на дорозі") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddContact,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Свій сервіс") },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Пошук за назвою, містом або номером") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.kindFilter == null,
                    onClick = { viewModel.onKindFilterChange(null) },
                    label = { Text("Усі") },
                )
                AssistanceKind.entries.forEach { kind ->
                    FilterChip(
                        selected = state.kindFilter == kind,
                        onClick = { viewModel.onKindFilterChange(kind) },
                        label = { Text(kind.label) },
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.contacts, key = { it.id }) { contact ->
                        ContactCard(
                            contact = contact,
                            isCustom = viewModel.isCustom(contact),
                            onCall = { dial(context, contact.phone) },
                            onRoute = { openMap(context, contact) },
                            onDelete = { viewModel.delete(contact) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactCard(
    contact: AssistanceContact,
    isCustom: Boolean,
    onCall: () -> Unit,
    onRoute: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (contact.kind == AssistanceKind.EMERGENCY) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (contact.kind == AssistanceKind.EMERGENCY) {
                        Icons.Filled.LocalHospital
                    } else {
                        Icons.Filled.Call
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(contact.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOf(contact.kind.label, contact.city)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isCustom) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Видалити сервіс")
                    }
                }
            }

            if (contact.description.isNotBlank()) {
                Text(
                    contact.description,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = onCall) {
                    Icon(
                        Icons.Filled.Call,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        contact.phone,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                // Маршрут показується лише для сервісів з містом: для номера 112
                // відкривати карту немає сенсу.
                if (contact.city.isNotBlank() && contact.kind != AssistanceKind.EMERGENCY) {
                    StatusChip(
                        text = "Маршрут",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.clickableRoute(onRoute),
                    )
                }
            }
        }
    }
}

private fun Modifier.clickableRoute(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))

/**
 * Відкриває системний набірник з підставленим номером.
 *
 * `ACTION_DIAL` не потребує дозволів і завжди безпечний: користувач підтверджує
 * виклик сам. Якщо на пристрої немає застосунку-набірника (рідкісний випадок на
 * емуляторі без телефонії), показується підказка замість падіння.
 */
private fun dial(context: Context, phone: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Немає застосунку для дзвінків", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Відкриває карту з пошуком за назвою і містом сервісу.
 *
 * Координат у застосунку немає, тому передається текстовий запит `geo:0,0?q=…`,
 * який карти перетворюють на пошук. Якщо застосунку карт немає, показується
 * підказка.
 */
private fun openMap(context: Context, contact: AssistanceContact) {
    val query = Uri.encode("${contact.name} ${contact.city}")
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Немає застосунку для карт", Toast.LENGTH_SHORT).show()
    }
}
