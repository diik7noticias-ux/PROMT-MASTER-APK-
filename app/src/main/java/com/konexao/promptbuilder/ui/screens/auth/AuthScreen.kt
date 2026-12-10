package com.konexao.promptbuilder.ui.screens.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private const val TITLE_APP = "PROMT MASTER APK"
private const val SUBTITLE_LOGIN = "Entra com o teu telefone e PIN para começar"
private const val SUBTITLE_ADMIN = "Área exclusiva para administradores"
private const val LABEL_PHONE = "Telefone"
private const val LABEL_CONFIRM_PHONE = "Confirmar Telefone"
private const val LABEL_LOGIN_PIN = "PIN (4 a 6 dígitos)"
private const val LABEL_REGISTER_PIN = "PIN (6 dígitos)"
private const val LABEL_CONFIRM_PIN = "Confirmar PIN"
private const val LABEL_MASTER_CODE = "Código Mestre"
private const val LABEL_FULL_NAME = "Nome Completo"
private const val LABEL_RESIDENCE = "Residência"
private const val LABEL_EMAIL = "E-mail"
private const val LABEL_PASSWORD = "Senha"
private const val BTN_LOGIN = "Entrar"
private const val BTN_NEXT = "Avançar"
private const val BTN_PREVIOUS = "Anterior"
private const val BTN_FINALIZE = "Finalizar Registo"
private const val BTN_ADMIN_LOGIN = "Entrar como Admin"
private const val LINK_USE_MASTER_CODE = "Esqueci-me, usar Código Mestre"
private const val LINK_USE_PIN = "Voltar a usar PIN"
private const val LINK_CREATE_ACCOUNT = "Criar nova conta"
private const val LINK_ALREADY_HAVE_ACCOUNT = "Já tens conta? Entrar"
private const val LINK_ADMIN_ACCESS = "Acesso Restrito"
private const val LINK_BACK_USER_LOGIN = "Voltar ao Login de Utilizador"
private const val DIALOG_TITLE_MASTER_CODE = "O teu Código Mestre"
private const val DIALOG_WARNING_MASTER_CODE =
    "Guarda este código! Ele é a única forma de recuperares a tua conta se esqueceres o PIN."
private const val BTN_COPY_CODE = "Copiar Código"
private const val BTN_ENTER_APP = "Já guardei, entrar no app"
private const val TOAST_CODE_COPIED = "Código copiado!"
private const val TITLE_ADMIN_SECTION = "Acesso Restrito"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    onUserLoginSuccess: () -> Unit,
    onAdminLoginSuccess: () -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    val authMode by viewModel.authMode.collectAsStateWithLifecycle()
    val registerStep by viewModel.registerStep.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.authEvents.collect { event ->
            when (event) {
                is AuthEvent.UserSuccess -> onUserLoginSuccess()
                is AuthEvent.AdminSuccess -> onAdminLoginSuccess()
            }
        }
    }

    val handleBackNavigation: () -> Unit = {
        if (authMode == AuthMode.USER_REGISTER && registerStep > 1) {
            viewModel.previousRegisterStep()
        } else {
            viewModel.setAuthMode(AuthMode.USER_LOGIN)
        }
    }

    BackHandler(enabled = authMode != AuthMode.USER_LOGIN) {
        handleBackNavigation()
    }

    Scaffold(
        topBar = {
            if (authMode != AuthMode.USER_LOGIN) {
                TopAppBar(
                    title = {
                        Text(
                            text = when (authMode) {
                                AuthMode.USER_REGISTER -> "Criar Conta"
                                AuthMode.ADMIN_LOGIN -> TITLE_ADMIN_SECTION
                                AuthMode.USER_LOGIN -> ""
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = handleBackNavigation,
                            modifier = Modifier.testTag("auth_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.setAuthMode(AuthMode.USER_LOGIN) },
                            modifier = Modifier.testTag("auth_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fechar"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = TITLE_APP,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    when (authMode) {
                        AuthMode.USER_LOGIN -> {
                            UserLoginSection(
                                viewModel = viewModel,
                                isLoading = isLoading,
                                error = error
                            )
                        }
                        AuthMode.USER_REGISTER -> {
                            UserRegisterSection(
                                viewModel = viewModel,
                                isLoading = isLoading,
                                error = error
                            )
                        }
                        AuthMode.ADMIN_LOGIN -> {
                            AdminLoginSection(
                                viewModel = viewModel,
                                isLoading = isLoading,
                                error = error
                            )
                        }
                    }
                }

                // Rodapé com acesso restrito visível no Login de Utilizador
                if (authMode == AuthMode.USER_LOGIN) {
                    TextButton(
                        onClick = { viewModel.setAuthMode(AuthMode.ADMIN_LOGIN) },
                        modifier = Modifier
                            .padding(top = 24.dp)
                            .testTag("admin_access_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = LINK_ADMIN_ACCESS,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun UserLoginSection(
    viewModel: AuthViewModel,
    isLoading: Boolean,
    error: String?
) {
    val phone by viewModel.loginPhone.collectAsStateWithLifecycle()
    val pin by viewModel.loginPin.collectAsStateWithLifecycle()
    val masterCode by viewModel.loginMasterCode.collectAsStateWithLifecycle()
    val useMasterCode by viewModel.useMasterCode.collectAsStateWithLifecycle()

    Text(
        text = SUBTITLE_LOGIN,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(28.dp))

    if (!useMasterCode) {
        OutlinedTextField(
            value = phone,
            onValueChange = viewModel::updateLoginPhone,
            label = { Text(LABEL_PHONE) },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_phone_input")
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = viewModel::updateLoginPin,
            label = { Text(LABEL_LOGIN_PIN) },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_pin_input")
        )
    } else {
        OutlinedTextField(
            value = masterCode,
            onValueChange = viewModel::updateLoginMasterCode,
            label = { Text(LABEL_MASTER_CODE) },
            placeholder = { Text("PM-XXXX-XXXX-XXXX") },
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_master_code_input")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        TextButton(
            onClick = viewModel::toggleUseMasterCode,
            modifier = Modifier.testTag("toggle_master_code_button")
        ) {
            Text(text = if (useMasterCode) LINK_USE_PIN else LINK_USE_MASTER_CODE)
        }
    }

    if (error != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = viewModel::loginUser,
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("login_submit_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text(text = BTN_LOGIN)
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    TextButton(
        onClick = { viewModel.setAuthMode(AuthMode.USER_REGISTER) },
        modifier = Modifier.testTag("go_to_register_button")
    ) {
        Text(text = LINK_CREATE_ACCOUNT)
    }
}

@Composable
private fun UserRegisterSection(
    viewModel: AuthViewModel,
    isLoading: Boolean,
    error: String?
) {
    val step by viewModel.registerStep.collectAsStateWithLifecycle()
    val regPhone by viewModel.regPhone.collectAsStateWithLifecycle()
    val regConfirmPhone by viewModel.regConfirmPhone.collectAsStateWithLifecycle()
    val fullName by viewModel.fullName.collectAsStateWithLifecycle()
    val residence by viewModel.residence.collectAsStateWithLifecycle()
    val regPin by viewModel.regPin.collectAsStateWithLifecycle()
    val regConfirmPin by viewModel.regConfirmPin.collectAsStateWithLifecycle()
    val showMasterCode by viewModel.showMasterCode.collectAsStateWithLifecycle()
    val generatedMasterCode by viewModel.generatedMasterCode.collectAsStateWithLifecycle()

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    Text(
        text = "Criar Conta (Passo $step de 3)",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(modifier = Modifier.height(12.dp))

    LinearProgressIndicator(
        progress = { step / 3f },
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(24.dp))

    when (step) {
        1 -> {
            OutlinedTextField(
                value = regPhone,
                onValueChange = viewModel::updateRegPhone,
                label = { Text(LABEL_PHONE) },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_phone_input")
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = regConfirmPhone,
                onValueChange = viewModel::updateRegConfirmPhone,
                label = { Text(LABEL_CONFIRM_PHONE) },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_confirm_phone_input")
            )
        }
        2 -> {
            OutlinedTextField(
                value = fullName,
                onValueChange = viewModel::updateFullName,
                label = { Text(LABEL_FULL_NAME) },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_fullname_input")
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = residence,
                onValueChange = viewModel::updateResidence,
                label = { Text(LABEL_RESIDENCE) },
                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_residence_input")
            )
        }
        3 -> {
            OutlinedTextField(
                value = regPin,
                onValueChange = viewModel::updateRegPin,
                label = { Text(LABEL_REGISTER_PIN) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_pin_input")
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = regConfirmPin,
                onValueChange = viewModel::updateRegConfirmPin,
                label = { Text(LABEL_CONFIRM_PIN) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_confirm_pin_input")
            )
        }
    }

    if (error != null) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Spacer(modifier = Modifier.height(24.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (step > 1) {
            OutlinedButton(
                onClick = viewModel::previousRegisterStep,
                enabled = !isLoading,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("reg_prev_button")
            ) {
                Text(text = BTN_PREVIOUS)
            }
        }

        Button(
            onClick = {
                if (step < 3) {
                    viewModel.nextRegisterStep()
                } else {
                    viewModel.finalizeRegistration()
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag(if (step < 3) "reg_next_button" else "reg_finalize_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(text = if (step < 3) BTN_NEXT else BTN_FINALIZE)
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    TextButton(
        onClick = { viewModel.setAuthMode(AuthMode.USER_LOGIN) },
        modifier = Modifier.testTag("back_to_login_from_register")
    ) {
        Text(text = LINK_ALREADY_HAVE_ACCOUNT)
    }

    if (showMasterCode) {
        AlertDialog(
            onDismissRequest = { /* Obrigatório confirmar que guardou o código */ },
            icon = {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = DIALOG_TITLE_MASTER_CODE,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = generatedMasterCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp, horizontal = 12.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = DIALOG_WARNING_MASTER_CODE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::completeRegisterAndEnter,
                    modifier = Modifier.testTag("confirm_master_code_saved_button")
                ) {
                    Text(text = BTN_ENTER_APP)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(generatedMasterCode))
                        Toast.makeText(context, TOAST_CODE_COPIED, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("copy_master_code_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = BTN_COPY_CODE)
                }
            }
        )
    }
}

@Composable
private fun AdminLoginSection(
    viewModel: AuthViewModel,
    isLoading: Boolean,
    error: String?
) {
    val email by viewModel.adminEmail.collectAsStateWithLifecycle()
    val password by viewModel.adminPassword.collectAsStateWithLifecycle()

    Text(
        text = TITLE_ADMIN_SECTION,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.secondary
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = SUBTITLE_ADMIN,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(28.dp))

    OutlinedTextField(
        value = email,
        onValueChange = viewModel::updateAdminEmail,
        label = { Text(LABEL_EMAIL) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_email_input")
    )

    Spacer(modifier = Modifier.height(16.dp))

    OutlinedTextField(
        value = password,
        onValueChange = viewModel::updateAdminPassword,
        label = { Text(LABEL_PASSWORD) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_password_input")
    )

    if (error != null) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Spacer(modifier = Modifier.height(24.dp))

    Button(
        onClick = viewModel::loginAdmin,
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("admin_login_submit_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text(text = BTN_ADMIN_LOGIN)
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    TextButton(
        onClick = { viewModel.setAuthMode(AuthMode.USER_LOGIN) },
        modifier = Modifier.testTag("back_to_user_login_button")
    ) {
        Text(text = LINK_BACK_USER_LOGIN)
    }
}
