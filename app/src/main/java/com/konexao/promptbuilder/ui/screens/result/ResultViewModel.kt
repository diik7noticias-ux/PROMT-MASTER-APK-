package com.konexao.promptbuilder.ui.screens.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.konexao.promptbuilder.data.repository.PromptRepository
import com.konexao.promptbuilder.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RefinementMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String
)

class ResultViewModel(
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val promptRepository = PromptRepository()

    private val promptId: String = android.net.Uri.decode(
        savedStateHandle.get<String>(Routes.RESULT_ARG) ?: ""
    )

    val quickRefinements = listOf(
        "Mais detalhado nas telas",
        "Adicionar modo offline",
        "Simplificar arquitetura",
        "Reforçar segurança RLS",
        "Adaptar para tablet"
    )

    private val initialProject = PromptRepository.getCachedPrompt(promptId)

    private val _title = MutableStateFlow(initialProject?.title ?: "Prompt Mestre")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _prompt = MutableStateFlow(initialProject?.promptText ?: "")
    val prompt: StateFlow<String> = _prompt.asStateFlow()

    private val _version = MutableStateFlow(initialProject?.version ?: 1)
    val version: StateFlow<Int> = _version.asStateFlow()

    private val _refinementInput = MutableStateFlow("")
    val refinementInput: StateFlow<String> = _refinementInput.asStateFlow()

    private val _isRefining = MutableStateFlow(false)
    val isRefining: StateFlow<Boolean> = _isRefining.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            RefinementMessage(
                isUser = false,
                text = "O teu Prompt Mestre está pronto! Podes pedir ajustes aqui (ex.: mais detalhe nas telas, regras de segurança ou suporte a tablet) e eu atualizo o documento para ti."
            )
        )
    )
    val messages: StateFlow<List<RefinementMessage>> = _messages.asStateFlow()

    init {
        if (initialProject == null && promptId.isNotBlank()) {
            loadPromptFromSupabase()
        }
    }

    private fun loadPromptFromSupabase() {
        viewModelScope.launch {
            promptRepository.getPromptById(promptId).onSuccess { loaded ->
                if (loaded != null) {
                    _title.value = loaded.title
                    _prompt.value = loaded.promptText
                    _version.value = loaded.version
                }
            }
        }
    }

    fun updateRefinementInput(value: String) {
        _refinementInput.value = value
    }

    fun sendRefinement(instructionOverride: String? = null) {
        val instruction = (instructionOverride ?: _refinementInput.value).trim()
        if (instruction.isEmpty() || _isRefining.value) return

        val currentPrompt = _prompt.value
        if (currentPrompt.isBlank()) {
            _messages.update {
                it + RefinementMessage(
                    isUser = false,
                    text = "Ainda não existe nenhum prompt carregado para ajustar."
                )
            }
            return
        }

        if (instructionOverride == null) {
            _refinementInput.value = ""
        }

        _messages.update { it + RefinementMessage(isUser = true, text = instruction) }

        viewModelScope.launch {
            _isRefining.value = true

            val result = promptRepository.adjustPrompt(
                previousPrompt = currentPrompt,
                adjustmentText = instruction
            )

            result.onSuccess { adjustedPrompt ->
                _prompt.value = adjustedPrompt
                val nextVersion = _version.value + 1
                _version.value = nextVersion
                PromptRepository.updateCachedPrompt(promptId, adjustedPrompt, nextVersion)

                _messages.update {
                    it + RefinementMessage(
                        isUser = false,
                        text = "Pronto! Apliquei \"$instruction\" e atualizei o Prompt Mestre para a versão v$nextVersion. Consulta o separador \"Prompt Mestre\" para copiar."
                    )
                }
            }.onFailure { throwable ->
                val errorMsg = throwable.message ?: "Erro ao ajustar. Tenta novamente."
                _messages.update {
                    it + RefinementMessage(
                        isUser = false,
                        text = errorMsg
                    )
                }
            }

            _isRefining.value = false
        }
    }
}
