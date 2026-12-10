package com.konexao.promptbuilder.ui.screens.wizard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.konexao.promptbuilder.data.local.AppSessionStorage
import com.konexao.promptbuilder.data.local.WizardDraft
import com.konexao.promptbuilder.data.model.PromptUi
import com.konexao.promptbuilder.data.model.WizardData
import com.konexao.promptbuilder.data.repository.PromptRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class WizardViewModel(
    private val promptRepository: PromptRepository = PromptRepository()
) : ViewModel() {

    companion object {
        const val TOTAL_STEPS = 5

        val COLOR_OPTIONS = listOf(
            "Azul Padrão (#1976D2)",
            "Roxo Criativo (#6200EE)",
            "Verde Padrão (#388E3C)",
            "Laranja Energia (#F57C00)",
            "Preto Minimalista (#212121)"
        )

        val FONT_OPTIONS = listOf(
            "Roboto (Padrão Android)",
            "Inter",
            "Montserrat",
            "Poppins",
            "Open Sans"
        )

        val UI_COMPONENT_OPTIONS = listOf(
            "Bottom Navigation",
            "Cards (Material 3)",
            "Floating Action Button (FAB)",
            "TopAppBar com Pesquisa",
            "Bottom Sheets",
            "Tabs"
        )
    }

    // Opções disponíveis
    val appTypes = listOf(
        "Loja / E-commerce",
        "Rede Social",
        "Delivery",
        "Finanças",
        "Educação",
        "Saúde",
        "Produtividade"
    )
    val audiences = listOf("Clientes Finais", "Equipa / B2B", "Uso Pessoal")
    val availableScreens = listOf(
        "Autenticação",
        "Catálogo & Pesquisa",
        "Feed Social",
        "Carrinho & Checkout",
        "Chat em Tempo Real",
        "Dashboard & Gráficos",
        "Perfil & Definições",
        "Painel Admin"
    )
    val entryScreens = listOf("Catálogo / Feed", "Dashboard", "Mapa", "Chat")
    val dataStorageOptions = listOf(
        "Nuvem (Supabase / PostgreSQL)",
        "Nuvem (Firebase Firestore)",
        "Local apenas (Room + DataStore)",
        "Híbrido (Cache local + Sync na nuvem)"
    )
    val authOptions = listOf(
        "Telefone + PIN",
        "Google Sign-In",
        "E-mail & Senha",
        "Sem Autenticação"
    )
    val availableCapabilities = listOf(
        "Notificações Push",
        "Câmara / Galeria",
        "GPS & Mapas",
        "Pagamentos In-App",
        "Biometria",
        "IA Generativa"
    )
    val designStyles = listOf(
        "Material 3 Expressivo",
        "Minimalista Editorial",
        "Custom Brand Premium"
    )
    val languages = listOf("Português (PT-PT)", "Português (PT-BR)", "Inglês (EN)")
    val colorOptions = COLOR_OPTIONS
    val fontOptions = FONT_OPTIONS
    val uiComponentOptions = UI_COMPONENT_OPTIONS

    // Passo atual
    private val _currentStep = MutableStateFlow(1)
    val currentStep: StateFlow<Int> = _currentStep.asStateFlow()

    // Passo 1: Identidade e Objetivo
    private val _selectedAppType = MutableStateFlow(appTypes[0])
    val selectedAppType: StateFlow<String> = _selectedAppType.asStateFlow()

    private val _appName = MutableStateFlow("")
    val appName: StateFlow<String> = _appName.asStateFlow()

    private val _appGoal = MutableStateFlow("")
    val appGoal: StateFlow<String> = _appGoal.asStateFlow()

    private val _targetAudience = MutableStateFlow(audiences[0])
    val targetAudience: StateFlow<String> = _targetAudience.asStateFlow()

    private val _presetAppliedMessage = MutableStateFlow<String?>(null)
    val presetAppliedMessage: StateFlow<String?> = _presetAppliedMessage.asStateFlow()

    // Passo 2: Fluxos e Ecrãs
    private val _selectedScreens = MutableStateFlow<Set<String>>(emptySet())
    val selectedScreens: StateFlow<Set<String>> = _selectedScreens.asStateFlow()

    private val _entryScreen = MutableStateFlow(entryScreens[0])
    val entryScreen: StateFlow<String> = _entryScreen.asStateFlow()

    // Passo 3: Arquitetura e Dados
    private val _dataStorage = MutableStateFlow(dataStorageOptions[0])
    val dataStorage: StateFlow<String> = _dataStorage.asStateFlow()

    private val _authMethod = MutableStateFlow(authOptions[0])
    val authMethod: StateFlow<String> = _authMethod.asStateFlow()

    private val _offlineFirst = MutableStateFlow(false)
    val offlineFirst: StateFlow<Boolean> = _offlineFirst.asStateFlow()

    // Passo 4: Capacidades e IA
    private val _selectedCapabilities = MutableStateFlow<Set<String>>(emptySet())
    val selectedCapabilities: StateFlow<Set<String>> = _selectedCapabilities.asStateFlow()

    private val _aiRole = MutableStateFlow("")
    val aiRole: StateFlow<String> = _aiRole.asStateFlow()

    // Passo 5: Visual, Design System e Regras
    private val _selectedStyle = MutableStateFlow(designStyles[0])
    val selectedStyle: StateFlow<String> = _selectedStyle.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(languages[0])
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _primaryColor = MutableStateFlow(COLOR_OPTIONS[0])
    val primaryColor: StateFlow<String> = _primaryColor.asStateFlow()

    private val _secondaryColor = MutableStateFlow(COLOR_OPTIONS[2])
    val secondaryColor: StateFlow<String> = _secondaryColor.asStateFlow()

    private val _fontFamily = MutableStateFlow(FONT_OPTIONS[0])
    val fontFamily: StateFlow<String> = _fontFamily.asStateFlow()

    private val _selectedUiComponents = MutableStateFlow(
        setOf("Cards (Material 3)", "Bottom Navigation")
    )
    val selectedUiComponents: StateFlow<Set<String>> = _selectedUiComponents.asStateFlow()

    private val _extraRules = MutableStateFlow("")
    val extraRules: StateFlow<String> = _extraRules.asStateFlow()

    // Estado de geração e validação
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        val savedDraft = AppSessionStorage.loadWizardDraft()
        if (savedDraft != null) {
            restoreDraft(savedDraft)
        } else {
            applySmartPreset(appTypes[0])
            persistDraft()
        }
        AppSessionStorage.setWizardActive(true)
    }

    fun selectAppType(type: String) {
        _selectedAppType.value = type
        applySmartPreset(type)
        _error.value = null
        persistDraft()
    }

    private fun applySmartPreset(type: String) {
        when (type) {
            "Loja / E-commerce" -> {
                _selectedScreens.value = setOf(
                    "Autenticação",
                    "Catálogo & Pesquisa",
                    "Carrinho & Checkout",
                    "Perfil & Definições"
                )
                _entryScreen.value = "Catálogo / Feed"
                _dataStorage.value = "Nuvem (Supabase / PostgreSQL)"
                _authMethod.value = "Telefone + PIN"
                _offlineFirst.value = false
                _selectedCapabilities.value = setOf("Pagamentos In-App", "Notificações Push")
            }
            "Rede Social" -> {
                _selectedScreens.value = setOf(
                    "Autenticação",
                    "Feed Social",
                    "Chat em Tempo Real",
                    "Perfil & Definições"
                )
                _entryScreen.value = "Catálogo / Feed"
                _dataStorage.value = "Nuvem (Supabase / PostgreSQL)"
                _authMethod.value = "Google Sign-In"
                _offlineFirst.value = false
                _selectedCapabilities.value = setOf("Notificações Push", "Câmara / Galeria")
            }
            "Delivery" -> {
                _selectedScreens.value = setOf(
                    "Autenticação",
                    "Catálogo & Pesquisa",
                    "Carrinho & Checkout",
                    "Perfil & Definições"
                )
                _entryScreen.value = "Mapa"
                _dataStorage.value = "Híbrido (Cache local + Sync na nuvem)"
                _authMethod.value = "Telefone + PIN"
                _offlineFirst.value = true
                _selectedCapabilities.value = setOf("GPS & Mapas", "Pagamentos In-App", "Notificações Push")
            }
            "Finanças" -> {
                _selectedScreens.value = setOf(
                    "Autenticação",
                    "Dashboard & Gráficos",
                    "Perfil & Definições"
                )
                _entryScreen.value = "Dashboard"
                _dataStorage.value = "Híbrido (Cache local + Sync na nuvem)"
                _authMethod.value = "E-mail & Senha"
                _offlineFirst.value = true
                _selectedCapabilities.value = setOf("Biometria", "IA Generativa")
                _aiRole.value = "Categorizar despesas automaticamente e sugerir metas de poupança."
            }
            "Educação" -> {
                _selectedScreens.value = setOf(
                    "Autenticação",
                    "Catálogo & Pesquisa",
                    "Dashboard & Gráficos",
                    "Perfil & Definições"
                )
                _entryScreen.value = "Dashboard"
                _dataStorage.value = "Nuvem (Firebase Firestore)"
                _authMethod.value = "Google Sign-In"
                _offlineFirst.value = true
                _selectedCapabilities.value = setOf("Notificações Push", "IA Generativa")
                _aiRole.value = "Gerar resumos de aulas e questionários práticos."
            }
            "Saúde" -> {
                _selectedScreens.value = setOf(
                    "Autenticação",
                    "Dashboard & Gráficos",
                    "Chat em Tempo Real",
                    "Perfil & Definições"
                )
                _entryScreen.value = "Dashboard"
                _dataStorage.value = "Híbrido (Cache local + Sync na nuvem)"
                _authMethod.value = "Telefone + PIN"
                _offlineFirst.value = true
                _selectedCapabilities.value = setOf("Biometria", "Notificações Push")
            }
            else -> {
                _selectedScreens.value = setOf("Dashboard & Gráficos", "Perfil & Definições")
                _entryScreen.value = "Dashboard"
                _dataStorage.value = "Local apenas (Room + DataStore)"
                _authMethod.value = "Sem Autenticação"
                _offlineFirst.value = true
                _selectedCapabilities.value = emptySet()
            }
        }
        _presetAppliedMessage.value = "Pré-seleção inteligente aplicada para $type"
    }

    fun updateAppName(value: String) {
        _appName.value = value
        persistDraft()
    }

    fun updateAppGoal(value: String) {
        _appGoal.value = value
        persistDraft()
    }

    fun selectAudience(audience: String) {
        _targetAudience.value = audience
        persistDraft()
    }

    fun toggleScreen(screen: String) {
        val updated = _selectedScreens.value.toMutableSet()
        if (!updated.add(screen)) updated.remove(screen)
        _selectedScreens.value = updated
        _error.value = null
        persistDraft()
    }

    fun selectEntryScreen(screen: String) {
        _entryScreen.value = screen
        persistDraft()
    }

    fun selectDataStorage(option: String) {
        _dataStorage.value = option
        persistDraft()
    }

    fun selectAuthMethod(option: String) {
        _authMethod.value = option
        persistDraft()
    }

    fun setOfflineFirst(enabled: Boolean) {
        _offlineFirst.value = enabled
        persistDraft()
    }

    fun toggleCapability(capability: String) {
        val updated = _selectedCapabilities.value.toMutableSet()
        if (!updated.add(capability)) updated.remove(capability)
        _selectedCapabilities.value = updated
        persistDraft()
    }

    fun updateAiRole(value: String) {
        _aiRole.value = value
        persistDraft()
    }

    fun selectStyle(style: String) {
        _selectedStyle.value = style
        persistDraft()
    }

    fun selectLanguage(language: String) {
        _selectedLanguage.value = language
        persistDraft()
    }

    fun selectPrimaryColor(color: String) {
        _primaryColor.value = color
        persistDraft()
    }

    fun selectSecondaryColor(color: String) {
        _secondaryColor.value = color
        persistDraft()
    }

    fun selectFontFamily(font: String) {
        _fontFamily.value = font
        persistDraft()
    }

    fun toggleUiComponent(component: String) {
        val updated = _selectedUiComponents.value.toMutableSet()
        if (!updated.add(component)) updated.remove(component)
        _selectedUiComponents.value = updated
        persistDraft()
    }

    fun updateExtraRules(value: String) {
        _extraRules.value = value
        persistDraft()
    }

    fun previousStep() {
        if (_currentStep.value > 1) {
            _currentStep.value -= 1
            _error.value = null
            persistDraft()
        }
    }

    fun nextStep() {
        _error.value = null
        if (_currentStep.value == 2 && _selectedScreens.value.isEmpty()) {
            _error.value = "Seleciona pelo menos um ecrã ou módulo principal."
            return
        }
        if (_currentStep.value < TOTAL_STEPS) {
            _currentStep.value += 1
            persistDraft()
        }
    }

    fun abandonWizard() {
        AppSessionStorage.clearWizardDraft()
    }

    private fun persistDraft() {
        AppSessionStorage.saveWizardDraft(
            WizardDraft(
                currentStep = _currentStep.value,
                selectedAppType = _selectedAppType.value,
                appName = _appName.value,
                appGoal = _appGoal.value,
                targetAudience = _targetAudience.value,
                selectedScreens = _selectedScreens.value.toList(),
                entryScreen = _entryScreen.value,
                dataStorage = _dataStorage.value,
                authMethod = _authMethod.value,
                offlineFirst = _offlineFirst.value,
                selectedCapabilities = _selectedCapabilities.value.toList(),
                aiRole = _aiRole.value,
                selectedStyle = _selectedStyle.value,
                selectedLanguage = _selectedLanguage.value,
                primaryColor = _primaryColor.value,
                secondaryColor = _secondaryColor.value,
                fontFamily = _fontFamily.value,
                selectedUiComponents = _selectedUiComponents.value.toList(),
                extraRules = _extraRules.value
            )
        )
    }

    private fun restoreDraft(draft: WizardDraft) {
        _currentStep.value = draft.currentStep.coerceIn(1, TOTAL_STEPS)
        _selectedAppType.value = draft.selectedAppType
        _appName.value = draft.appName
        _appGoal.value = draft.appGoal
        _targetAudience.value = draft.targetAudience
        _selectedScreens.value = draft.selectedScreens.toSet()
        _entryScreen.value = draft.entryScreen
        _dataStorage.value = draft.dataStorage
        _authMethod.value = draft.authMethod
        _offlineFirst.value = draft.offlineFirst
        _selectedCapabilities.value = draft.selectedCapabilities.toSet()
        _aiRole.value = draft.aiRole
        _selectedStyle.value = draft.selectedStyle
        _selectedLanguage.value = draft.selectedLanguage
        _primaryColor.value = draft.primaryColor
        _secondaryColor.value = draft.secondaryColor
        _fontFamily.value = draft.fontFamily
        _selectedUiComponents.value = draft.selectedUiComponents.toSet()
        _extraRules.value = draft.extraRules
        _presetAppliedMessage.value = "Progresso restaurado para ${draft.selectedAppType}"
    }

    fun generatePrompt(onSuccess: (String) -> Unit) {
        if (_isLoading.value) return

        val appType = _selectedAppType.value
        val resolvedName = _appName.value.trim().ifEmpty { "Projeto $appType" }
        val wizardData = WizardData(
            appType = appType,
            appName = resolvedName,
            appGoal = _appGoal.value.trim(),
            targetAudience = _targetAudience.value,
            screens = _selectedScreens.value.toList(),
            entryScreen = _entryScreen.value,
            dataStorage = _dataStorage.value,
            authMethod = _authMethod.value,
            offlineFirst = _offlineFirst.value,
            capabilities = _selectedCapabilities.value.toList(),
            aiRole = _aiRole.value.trim(),
            designStyle = _selectedStyle.value,
            language = _selectedLanguage.value,
            extraRules = _extraRules.value.trim(),
            primaryColor = _primaryColor.value,
            secondaryColor = _secondaryColor.value,
            fontFamily = _fontFamily.value,
            uiComponents = _selectedUiComponents.value.toList()
        )

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            val result = promptRepository.generatePrompt(wizardData)
            result.onSuccess { generatedPrompt ->
                val summary = (_selectedScreens.value + _selectedCapabilities.value)
                    .take(4)
                    .joinToString(", ")
                    .ifEmpty { _dataStorage.value }

                val cached = PromptRepository.cachePrompt(
                    PromptUi(
                        id = UUID.randomUUID().toString(),
                        title = "$resolvedName — $appType",
                        appType = appType,
                        summary = summary,
                        designStyle = _selectedStyle.value,
                        promptText = generatedPrompt,
                        version = 1,
                        createdAt = "Agora mesmo"
                    )
                )
                AppSessionStorage.clearWizardDraft()
                _isLoading.value = false
                onSuccess(cached.id)
            }.onFailure { throwable ->
                _isLoading.value = false
                _error.value = throwable.message ?: "Erro ao gerar. Tenta novamente."
            }
        }
    }
}
