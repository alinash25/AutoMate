package com.example.automate.feature.assistance.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.example.automate.feature.assistance.domain.model.AssistanceKind
import com.example.automate.ui.components.SectionCard

/** Форма додавання власного автосервісу або евакуатора. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssistanceFormScreen(
    viewModel: AssistanceViewModel,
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
                title = { Text("Свій сервіс") },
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
            SectionCard(title = "Тип") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Екстрені служби до власних контактів не додаються: їх перелік
                    // фіксований і вбудований.
                    AssistanceKind.entries
                        .filter { it != AssistanceKind.EMERGENCY }
                        .forEach { kind ->
                            FilterChip(
                                selected = form.kind == kind,
                                onClick = { viewModel.onKindChange(kind) },
                                label = { Text(kind.label) },
                            )
                        }
                }
            }

            SectionCard(title = "Контакт") {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = viewModel::onNameChange,
                    label = { Text("Назва") },
                    placeholder = { Text("Наприклад, СТО «Авто Плюс»") },
                    singleLine = true,
                    isError = form.nameError != null,
                    supportingText = form.nameError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.phone,
                    onValueChange = viewModel::onPhoneChange,
                    label = { Text("Телефон") },
                    placeholder = { Text("+380XXXXXXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = form.phoneError != null,
                    supportingText = form.phoneError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.city,
                    onValueChange = viewModel::onCityChange,
                    label = { Text("Місто або адреса") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.note,
                    onValueChange = viewModel::onNoteChange,
                    label = { Text("Нотатка") },
                    placeholder = { Text("Графік роботи, спеціалізація") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Зберегти сервіс") }
        }
    }
}
