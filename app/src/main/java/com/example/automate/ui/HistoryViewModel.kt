package com.example.automate.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.data.HistoryRepository
import com.example.automate.data.local.DiagnosticRecordEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Empty : HistoryUiState
    data class Records(val items: List<DiagnosticRecordEntity>) : HistoryUiState
}

class HistoryViewModel(
    private val repository: HistoryRepository,
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = repository.observeAll()
        .map { records ->
            if (records.isEmpty()) HistoryUiState.Empty else HistoryUiState.Records(records)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState.Loading,
        )

    private val _selected = MutableStateFlow<DiagnosticRecordEntity?>(null)
    val selected: StateFlow<DiagnosticRecordEntity?> = _selected.asStateFlow()

    fun loadRecord(id: Long) {
        viewModelScope.launch {
            // Спочатку скидаємо попередній запис: інакше під час завантаження
            // екран деталей показував дані попередньо відкритого результату
            // (дефект FT-09, виправлено у лабораторній роботі 7).
            _selected.value = null
            _selected.value = repository.findById(id)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clear() }
    }
}
