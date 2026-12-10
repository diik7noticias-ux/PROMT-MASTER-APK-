package com.konexao.promptbuilder.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UserUi(
    val email: String,
    val role: String,
    val createdAt: String
)

class AdminViewModel : ViewModel() {

    private val _baseTemplate = MutableStateFlow(
        "Cria uma aplicação Android profissional em Kotlin e Jetpack Compose seguindo Clean Architecture e Material 3."
    )
    val baseTemplate: StateFlow<String> = _baseTemplate.asStateFlow()

    private val _users = MutableStateFlow(
        listOf(
            UserUi("admin@konexao.com", "ADMIN", "01/12/2026"),
            UserUi("daniel@konexao.com", "EDITOR", "02/12/2026"),
            UserUi("maria.silva@gmail.com", "USER", "04/12/2026"),
            UserUi("joao.santos@outlook.com", "USER", "05/12/2026"),
            UserUi("ana.costa@sapo.pt", "USER", "06/12/2026")
        )
    )
    val users: StateFlow<List<UserUi>> = _users.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _saveSuccess = MutableStateFlow(false)
    val saveSuccess: StateFlow<Boolean> = _saveSuccess.asStateFlow()

    fun updateBaseTemplate(newTemplate: String) {
        _baseTemplate.value = newTemplate
    }

    fun saveTemplate(onSaved: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            delay(800)
            _isSaving.value = false
            _saveSuccess.value = true
            onSaved()
        }
    }

    fun resetSaveSuccess() {
        _saveSuccess.value = false
    }
}
