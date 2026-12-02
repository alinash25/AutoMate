package com.example.automate.feature.assistance.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.feature.assistance.data.AssistanceRepository
import com.example.automate.feature.assistance.domain.model.AssistanceContact
import com.example.automate.feature.assistance.domain.model.AssistanceKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Стан екрана допомоги з урахуванням фільтра й пошуку. */
data class AssistanceUiState(
    val contacts: List<AssistanceContact> = emptyList(),
    val query: String = "",
    val kindFilter: AssistanceKind? = null,
)

/** Стан форми додавання власного сервісу. */
data class AssistanceFormState(
    val name: String = "",
    val kind: AssistanceKind = AssistanceKind.SERVICE,
    val city: String = "",
    val phone: String = "",
    val note: String = "",
    val nameError: String? = null,
    val phoneError: String? = null,
    val isSaved: Boolean = false,
)

/**
 * ViewModel довідника допомоги.
 *
 * Фільтрація робиться в памʼяті: список контактів малий, і запит до бази на
 * кожну літеру пошуку був би зайвим навантаженням заради кількох рядків.
 */
class AssistanceViewModel(
    private val repository: AssistanceRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _kindFilter = MutableStateFlow<AssistanceKind?>(null)

    val uiState: StateFlow<AssistanceUiState> =
        combine(
            repository.observeContacts(),
            _query,
            _kindFilter,
        ) { contacts, query, kind ->
            val filtered = contacts
                .filter { kind == null || it.kind == kind }
                .filter { contact ->
                    query.isBlank() ||
                        contact.name.contains(query, ignoreCase = true) ||
                        contact.city.contains(query, ignoreCase = true) ||
                        contact.phone.contains(query)
                }

            AssistanceUiState(contacts = filtered, query = query, kindFilter = kind)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AssistanceUiState(),
        )

    private val _form = MutableStateFlow(AssistanceFormState())
    val form: StateFlow<AssistanceFormState> = _form.asStateFlow()

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onKindFilterChange(value: AssistanceKind?) {
        _kindFilter.value = value
    }

    fun isCustom(contact: AssistanceContact): Boolean = repository.isCustom(contact)

    fun startAdding() {
        _form.value = AssistanceFormState()
    }

    fun onNameChange(value: String) {
        _form.value = _form.value.copy(name = value, nameError = null)
    }

    fun onKindChange(value: AssistanceKind) {
        _form.value = _form.value.copy(kind = value)
    }

    fun onCityChange(value: String) {
        _form.value = _form.value.copy(city = value)
    }

    fun onPhoneChange(value: String) {
        _form.value = _form.value.copy(
            phone = value.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' },
            phoneError = null,
        )
    }

    fun onNoteChange(value: String) {
        _form.value = _form.value.copy(note = value)
    }

    fun save() {
        val state = _form.value
        var nameError: String? = null
        var phoneError: String? = null

        if (state.name.isBlank()) nameError = "Вкажіть назву сервісу"
        if (AssistanceRepository.normalizePhone(state.phone).length < 3) {
            phoneError = "Вкажіть коректний номер телефону"
        }

        if (nameError != null || phoneError != null) {
            _form.value = state.copy(nameError = nameError, phoneError = phoneError)
            return
        }

        viewModelScope.launch {
            repository.add(
                name = state.name,
                kind = state.kind,
                city = state.city,
                phone = state.phone,
                note = state.note,
                createdAt = System.currentTimeMillis(),
            )
            _form.value = _form.value.copy(isSaved = true)
        }
    }

    fun delete(contact: AssistanceContact) {
        val rawId = contact.id.removePrefix(AssistanceRepository.CUSTOM_PREFIX).toLongOrNull()
            ?: return
        viewModelScope.launch { repository.delete(rawId) }
    }

    fun consumeSaved() {
        _form.value = _form.value.copy(isSaved = false)
    }
}
