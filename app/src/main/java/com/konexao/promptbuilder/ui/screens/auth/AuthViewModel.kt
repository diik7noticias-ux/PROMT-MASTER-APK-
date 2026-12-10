package com.konexao.promptbuilder.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.konexao.promptbuilder.data.repository.AuthRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AuthMode {
    USER_LOGIN,
    USER_REGISTER,
    ADMIN_LOGIN
}

sealed class AuthEvent {
    data object UserSuccess : AuthEvent()
    data object AdminSuccess : AuthEvent()
}

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _authMode = MutableStateFlow(AuthMode.USER_LOGIN)
    val authMode: StateFlow<AuthMode> = _authMode.asStateFlow()

    private val _authEvents = Channel<AuthEvent>(Channel.BUFFERED)
    val authEvents = _authEvents.receiveAsFlow()

    // Login Utilizador
    private val _loginPhone = MutableStateFlow("")
    val loginPhone: StateFlow<String> = _loginPhone.asStateFlow()

    private val _loginPin = MutableStateFlow("")
    val loginPin: StateFlow<String> = _loginPin.asStateFlow()

    private val _loginMasterCode = MutableStateFlow("")
    val loginMasterCode: StateFlow<String> = _loginMasterCode.asStateFlow()

    private val _useMasterCode = MutableStateFlow(false)
    val useMasterCode: StateFlow<Boolean> = _useMasterCode.asStateFlow()

    // Registo Utilizador (Passos 1 a 3)
    private val _registerStep = MutableStateFlow(1)
    val registerStep: StateFlow<Int> = _registerStep.asStateFlow()

    private val _regPhone = MutableStateFlow("")
    val regPhone: StateFlow<String> = _regPhone.asStateFlow()

    private val _regConfirmPhone = MutableStateFlow("")
    val regConfirmPhone: StateFlow<String> = _regConfirmPhone.asStateFlow()

    private val _fullName = MutableStateFlow("")
    val fullName: StateFlow<String> = _fullName.asStateFlow()

    private val _residence = MutableStateFlow("")
    val residence: StateFlow<String> = _residence.asStateFlow()

    private val _regPin = MutableStateFlow("")
    val regPin: StateFlow<String> = _regPin.asStateFlow()

    private val _regConfirmPin = MutableStateFlow("")
    val regConfirmPin: StateFlow<String> = _regConfirmPin.asStateFlow()

    private val _showMasterCode = MutableStateFlow(false)
    val showMasterCode: StateFlow<Boolean> = _showMasterCode.asStateFlow()

    private val _generatedMasterCode = MutableStateFlow("")
    val generatedMasterCode: StateFlow<String> = _generatedMasterCode.asStateFlow()

    // Login Admin
    private val _adminEmail = MutableStateFlow("")
    val adminEmail: StateFlow<String> = _adminEmail.asStateFlow()

    private val _adminPassword = MutableStateFlow("")
    val adminPassword: StateFlow<String> = _adminPassword.asStateFlow()

    // Estados comuns
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun setAuthMode(mode: AuthMode) {
        _authMode.value = mode
        _error.value = null
        if (mode == AuthMode.USER_REGISTER) {
            _registerStep.value = 1
            _showMasterCode.value = false
        }
    }

    fun toggleUseMasterCode() {
        _useMasterCode.value = !_useMasterCode.value
        _error.value = null
    }

    fun updateLoginPhone(value: String) {
        _loginPhone.value = value.filter { it.isDigit() || it == '+' || it == ' ' }
        _error.value = null
    }

    fun updateLoginPin(value: String) {
        if (value.length <= 6 && value.all { it.isDigit() }) {
            _loginPin.value = value
            _error.value = null
        }
    }

    fun updateLoginMasterCode(value: String) {
        _loginMasterCode.value = value.uppercase()
        _error.value = null
    }

    fun updateRegPhone(value: String) {
        _regPhone.value = value.filter { it.isDigit() || it == '+' || it == ' ' }
        _error.value = null
    }

    fun updateRegConfirmPhone(value: String) {
        _regConfirmPhone.value = value.filter { it.isDigit() || it == '+' || it == ' ' }
        _error.value = null
    }

    fun updateFullName(value: String) {
        _fullName.value = value
        _error.value = null
    }

    fun updateResidence(value: String) {
        _residence.value = value
        _error.value = null
    }

    fun updateRegPin(value: String) {
        if (value.length <= 6 && value.all { it.isDigit() }) {
            _regPin.value = value
            _error.value = null
        }
    }

    fun updateRegConfirmPin(value: String) {
        if (value.length <= 6 && value.all { it.isDigit() }) {
            _regConfirmPin.value = value
            _error.value = null
        }
    }

    fun updateAdminEmail(value: String) {
        _adminEmail.value = value
        _error.value = null
    }

    fun updateAdminPassword(value: String) {
        _adminPassword.value = value
        _error.value = null
    }

    fun loginUser() {
        val phone = _loginPhone.value.trim()
        val pin = _loginPin.value.trim()
        val master = _loginMasterCode.value.trim().uppercase()

        if (_useMasterCode.value) {
            if (master.isEmpty()) {
                _error.value = "Insere o teu Código Mestre."
                return
            }
        } else {
            if (phone.isEmpty() || pin.length !in 4..6) {
                _error.value = "Insere o telefone e o PIN (4 a 6 dígitos)."
                return
            }
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                if (_useMasterCode.value) {
                    val result = authRepository.loginWithMasterCode(phone, master)
                    result.onSuccess { ok ->
                        if (ok) {
                            _authEvents.send(AuthEvent.UserSuccess)
                        } else {
                            _error.value = "Código Mestre inválido."
                        }
                    }.onFailure { ex ->
                        _error.value = mapErrorMessage(ex, "Código Mestre inválido.")
                    }
                } else {
                    val result = authRepository.login(phone, pin)
                    result.onSuccess { ok ->
                        if (ok) {
                            _authEvents.send(AuthEvent.UserSuccess)
                        } else {
                            _error.value = "Número ou PIN inválidos."
                        }
                    }.onFailure { ex ->
                        _error.value = mapErrorMessage(ex, "Número ou PIN inválidos.")
                    }
                }
            } catch (e: Exception) {
                _error.value = mapErrorMessage(e, "Erro ao autenticar.")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun previousRegisterStep() {
        if (_registerStep.value > 1) {
            _registerStep.value -= 1
            _error.value = null
        }
    }

    fun nextRegisterStep() {
        _error.value = null
        when (_registerStep.value) {
            1 -> {
                val p1 = _regPhone.value.trim()
                val p2 = _regConfirmPhone.value.trim()
                if (p1.length < 9) {
                    _error.value = "Insere um número de telefone válido (mínimo 9 dígitos)."
                    return
                }
                if (p1 != p2) {
                    _error.value = "Os números de telefone não coincidem."
                    return
                }
                _registerStep.value = 2
            }
            2 -> {
                if (_fullName.value.trim().length < 3) {
                    _error.value = "Insere o teu nome completo."
                    return
                }
                if (_residence.value.trim().length < 2) {
                    _error.value = "Insere a tua residência."
                    return
                }
                _registerStep.value = 3
            }
        }
    }

    fun finalizeRegistration() {
        val p1 = _regPin.value
        val p2 = _regConfirmPin.value
        if (p1.length != 6 || !p1.all { it.isDigit() }) {
            _error.value = "O PIN deve ter exatamente 6 dígitos numéricos."
            return
        }
        if (p1 != p2) {
            _error.value = "Os PINs não coincidem."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val newCode = generateMasterCode()
                val result = authRepository.register(
                    phone = _regPhone.value.trim(),
                    pin = p1,
                    fullName = _fullName.value.trim(),
                    residence = _residence.value.trim(),
                    masterCode = newCode
                )

                result.onSuccess {
                    _generatedMasterCode.value = newCode
                    _showMasterCode.value = true
                }.onFailure { ex ->
                    _error.value = mapErrorMessage(ex, "Não foi possível finalizar o registo.")
                }
            } catch (e: Exception) {
                _error.value = mapErrorMessage(e, "Erro ao criar conta.")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun completeRegisterAndEnter() {
        _showMasterCode.value = false
        viewModelScope.launch {
            _authEvents.send(AuthEvent.UserSuccess)
        }
    }

    fun loginAdmin() {
        val email = _adminEmail.value.trim()
        val pass = _adminPassword.value

        if (!email.contains("@") || pass.isEmpty()) {
            _error.value = "Insere o e-mail e a senha de administrador."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val result = authRepository.loginAdmin(email, pass)
                result.onSuccess { isAdmin ->
                    if (isAdmin) {
                        _authEvents.send(AuthEvent.AdminSuccess)
                    } else {
                        _error.value = "Acesso negado: conta sem permissões de administrador."
                    }
                }.onFailure { ex ->
                    _error.value = mapErrorMessage(ex, "Credenciais de administrador inválidas.")
                }
            } catch (e: Exception) {
                _error.value = mapErrorMessage(e, "Erro no acesso de administrador.")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    private fun mapErrorMessage(throwable: Throwable, fallback: String): String {
        val raw = throwable.message.orEmpty()
        return when {
            raw.contains("SUPABASE_URL", ignoreCase = true) -> raw
            raw.contains("Invalid login credentials", ignoreCase = true) -> "Número ou PIN inválidos."
            raw.contains("User already registered", ignoreCase = true) -> "Este número de telefone já está registado."
            raw.contains("Email not confirmed", ignoreCase = true) -> "Conta pendente de confirmação. Desativa 'Confirm email' no painel Authentication do Supabase."
            raw.contains("Email", ignoreCase = true) && raw.contains("is invalid", ignoreCase = true) -> "Formato de identificação rejeitado pelo servidor."
            raw.contains("Password should be", ignoreCase = true) -> "PIN rejeitado pela política de segurança do servidor."
            raw.contains("Unable to resolve host", ignoreCase = true) -> "Sem ligação à internet ou URL do Supabase inválido."
            raw.isNotBlank() -> "$fallback ($raw)"
            else -> fallback
        }
    }

    private fun generateMasterCode(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        fun block(): String = (1..4)
            .map { chars[Random.nextInt(chars.length)] }
            .joinToString("")
        return "PM-${block()}-${block()}-${block()}"
    }
}
