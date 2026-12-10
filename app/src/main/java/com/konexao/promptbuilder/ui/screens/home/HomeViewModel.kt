package com.konexao.promptbuilder.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.konexao.promptbuilder.data.mock.ProjectPrompt
import com.konexao.promptbuilder.data.model.PromptUi
import com.konexao.promptbuilder.data.repository.AuthRepository
import com.konexao.promptbuilder.data.repository.PromptRepository
import com.konexao.promptbuilder.ui.state.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val promptRepository: PromptRepository = PromptRepository(),
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _userName = MutableStateFlow(authRepository.currentUserDisplayName())
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _prompts = MutableStateFlow<List<ProjectPrompt>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _errorMessage = MutableStateFlow<String?>(null)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val categories: StateFlow<List<String>> = _prompts
        .combine(_selectedCategory) { prompts, _ ->
            listOf("Todos") + prompts.map { it.appType }.distinct()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Todos"))

    val uiState: StateFlow<UiState<List<ProjectPrompt>>> = combine(
        _prompts,
        _searchQuery,
        _selectedCategory,
        _isLoading,
        _errorMessage
    ) { prompts, query, category, isLoading, errorMessage ->
        when {
            isLoading -> UiState.Loading
            errorMessage != null -> UiState.Error(errorMessage)
            else -> {
                val filtered = prompts.filter { item ->
                    val matchesCategory = category == "Todos" || item.appType == category
                    val matchesQuery = query.isBlank() ||
                        item.title.contains(query, ignoreCase = true) ||
                        item.appType.contains(query, ignoreCase = true) ||
                        item.summary.contains(query, ignoreCase = true)
                    matchesCategory && matchesQuery
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    init {
        loadPrompts()
    }

    fun loadPrompts() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _userName.value = authRepository.currentUserDisplayName()

            val result = promptRepository.getUserPrompts()
            result.onSuccess { list ->
                _prompts.value = list.map { it.toProjectPrompt() }
            }.onFailure { error ->
                _errorMessage.value = error.message ?: "Erro ao carregar projetos do Supabase."
            }

            _isLoading.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun deletePrompt(id: String) {
        viewModelScope.launch {
            val result = promptRepository.deletePrompt(id)
            result.onSuccess {
                _prompts.value = _prompts.value.filterNot { it.id == id }
            }.onFailure { error ->
                _errorMessage.value = error.message ?: "Não foi possível eliminar o projeto."
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null
            _userName.value = authRepository.currentUserDisplayName()

            val result = promptRepository.getUserPrompts()
            result.onSuccess { list ->
                _prompts.value = list.map { it.toProjectPrompt() }
            }.onFailure { error ->
                _errorMessage.value = error.message ?: "Erro ao atualizar projetos."
            }

            _isRefreshing.value = false
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }

    private fun PromptUi.toProjectPrompt(): ProjectPrompt {
        return ProjectPrompt(
            id = id,
            title = title,
            appType = appType,
            summary = summary,
            designStyle = designStyle,
            promptText = promptText,
            version = version,
            createdAt = createdAt
        )
    }
}
