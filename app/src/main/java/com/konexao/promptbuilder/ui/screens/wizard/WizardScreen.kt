package com.konexao.promptbuilder.ui.screens.wizard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private const val TITLE_WIZARD = "Criador de Prompts"
private const val BTN_PREVIOUS = "Anterior"
private const val BTN_NEXT = "Avançar"
private const val BTN_GENERATE = "✨ Gerar Prompt Mestre"
private const val LOADING_TEXT = "A construir Prompt Mestre…"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WizardScreen(
    onNavigateBack: () -> Unit,
    onPromptGenerated: (String) -> Unit,
    viewModel: WizardViewModel = viewModel()
) {
    val currentStep by viewModel.currentStep.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val stepTitle = when (currentStep) {
        1 -> "Identidade e Objetivo"
        2 -> "Fluxos e Ecrãs Principais"
        3 -> "Arquitetura e Dados"
        4 -> "Capacidades e IA"
        else -> "Visual, Regras e Resumo"
    }

    BackHandler {
        if (currentStep > 1) {
            viewModel.previousStep()
        } else {
            viewModel.abandonWizard()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = TITLE_WIZARD, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Passo $currentStep de ${WizardViewModel.TOTAL_STEPS} · $stepTitle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (currentStep > 1) {
                                viewModel.previousStep()
                            } else {
                                viewModel.abandonWizard()
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier.testTag("wizard_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.abandonWizard()
                            onNavigateBack()
                        },
                        modifier = Modifier.testTag("wizard_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (error != null) {
                        Text(
                            text = error!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (currentStep > 1) {
                            OutlinedButton(
                                onClick = viewModel::previousStep,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("wizard_prev_button")
                            ) {
                                Text(BTN_PREVIOUS)
                            }
                        }

                        Button(
                            onClick = {
                                if (currentStep < WizardViewModel.TOTAL_STEPS) {
                                    viewModel.nextStep()
                                } else {
                                    viewModel.generatePrompt(onPromptGenerated)
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag(
                                    if (currentStep < WizardViewModel.TOTAL_STEPS) {
                                        "wizard_next_button"
                                    } else {
                                        "wizard_generate_button"
                                    }
                                )
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(text = LOADING_TEXT)
                            } else {
                                Text(
                                    text = if (currentStep < WizardViewModel.TOTAL_STEPS) {
                                        BTN_NEXT
                                    } else {
                                        BTN_GENERATE
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LinearProgressIndicator(
                progress = { currentStep.toFloat() / WizardViewModel.TOTAL_STEPS },
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (currentStep) {
                    1 -> Step1Identity(viewModel)
                    2 -> Step2Flows(viewModel)
                    3 -> Step3Architecture(viewModel)
                    4 -> Step4Capabilities(viewModel)
                    5 -> Step5VisualAndSummary(viewModel)
                }
            }
        }
    }
}

@Composable
private fun Step1Identity(viewModel: WizardViewModel) {
    val selectedAppType by viewModel.selectedAppType.collectAsStateWithLifecycle()
    val appName by viewModel.appName.collectAsStateWithLifecycle()
    val appGoal by viewModel.appGoal.collectAsStateWithLifecycle()
    val targetAudience by viewModel.targetAudience.collectAsStateWithLifecycle()
    val presetMessage by viewModel.presetAppliedMessage.collectAsStateWithLifecycle()

    Text(
        text = "Que tipo de aplicação queres criar?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        viewModel.appTypes.forEach { type ->
            FilterChip(
                selected = selectedAppType == type,
                onClick = { viewModel.selectAppType(type) },
                label = { Text(type) },
                leadingIcon = if (selectedAppType == type) {
                    {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null
            )
        }
    }

    if (presetMessage != null) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "$presetMessage. Podes personalizar tudo nos passos seguintes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }

    OutlinedTextField(
        value = appName,
        onValueChange = viewModel::updateAppName,
        label = { Text("Nome da App (opcional)") },
        placeholder = { Text("Ex.: VerdeShop, ContaCerta…") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = appGoal,
        onValueChange = viewModel::updateAppGoal,
        label = { Text("Objetivo em 1-2 frases (opcional)") },
        placeholder = { Text("Ex.: Permitir encomendar produtos locais com entrega em 30 min.") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth()
    )

    Text(
        text = "Público-alvo",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        viewModel.audiences.forEach { audience ->
            FilterChip(
                selected = targetAudience == audience,
                onClick = { viewModel.selectAudience(audience) },
                label = { Text(audience) }
            )
        }
    }
}

@Composable
private fun Step2Flows(viewModel: WizardViewModel) {
    val selectedScreens by viewModel.selectedScreens.collectAsStateWithLifecycle()
    val entryScreen by viewModel.entryScreen.collectAsStateWithLifecycle()

    Text(
        text = "Ecrãs e Módulos Principais",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Já aplicámos uma pré-seleção recomendada para o teu projeto. Ajusta conforme precisares:",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    viewModel.availableScreens.forEach { screen ->
        val isChecked = selectedScreens.contains(screen)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.toggleScreen(screen) },
            colors = CardDefaults.cardColors(
                containerColor = if (isChecked) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { viewModel.toggleScreen(screen) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = screen, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

    Text(
        text = "Qual é o ecrã inicial após abrir a app?",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        viewModel.entryScreens.forEach { screen ->
            FilterChip(
                selected = entryScreen == screen,
                onClick = { viewModel.selectEntryScreen(screen) },
                label = { Text(screen) }
            )
        }
    }
}

@Composable
private fun Step3Architecture(viewModel: WizardViewModel) {
    val dataStorage by viewModel.dataStorage.collectAsStateWithLifecycle()
    val authMethod by viewModel.authMethod.collectAsStateWithLifecycle()
    val offlineFirst by viewModel.offlineFirst.collectAsStateWithLifecycle()

    Text(
        text = "Onde ficam guardados os dados?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )

    viewModel.dataStorageOptions.forEach { option ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = dataStorage == option,
                    onClick = { viewModel.selectDataStorage(option) }
                )
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = dataStorage == option,
                onClick = { viewModel.selectDataStorage(option) }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = option, style = MaterialTheme.typography.bodyLarge)
        }
    }

    HorizontalDivider()

    Text(
        text = "Método de Autenticação",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        viewModel.authOptions.forEach { option ->
            FilterChip(
                selected = authMethod == option,
                onClick = { viewModel.selectAuthMethod(option) },
                label = { Text(option) }
            )
        }
    }

    HorizontalDivider()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.setOfflineFirst(!offlineFirst) }
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Suporte Offline-First (Room)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Permite trabalhar sem internet e sincronizar depois.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = offlineFirst,
                onCheckedChange = viewModel::setOfflineFirst
            )
        }
    }
}

@Composable
private fun Step4Capabilities(viewModel: WizardViewModel) {
    val selectedCapabilities by viewModel.selectedCapabilities.collectAsStateWithLifecycle()
    val aiRole by viewModel.aiRole.collectAsStateWithLifecycle()

    Text(
        text = "Capacidades do Dispositivo e IA",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Seleciona as integrações e sensores necessários para o projeto:",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    viewModel.availableCapabilities.forEach { capability ->
        val isChecked = selectedCapabilities.contains(capability)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.toggleCapability(capability) },
            colors = CardDefaults.cardColors(
                containerColor = if (isChecked) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { viewModel.toggleCapability(capability) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = capability, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    AnimatedVisibility(visible = selectedCapabilities.contains("IA Generativa")) {
        OutlinedTextField(
            value = aiRole,
            onValueChange = viewModel::updateAiRole,
            label = { Text("Para que serve a IA nesta app?") },
            placeholder = { Text("Ex.: Recomendar produtos, resumir notas ou chat assistente.") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Step5VisualAndSummary(viewModel: WizardViewModel) {
    val selectedAppType by viewModel.selectedAppType.collectAsStateWithLifecycle()
    val appName by viewModel.appName.collectAsStateWithLifecycle()
    val selectedScreens by viewModel.selectedScreens.collectAsStateWithLifecycle()
    val dataStorage by viewModel.dataStorage.collectAsStateWithLifecycle()
    val authMethod by viewModel.authMethod.collectAsStateWithLifecycle()
    val selectedStyle by viewModel.selectedStyle.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val primaryColor by viewModel.primaryColor.collectAsStateWithLifecycle()
    val secondaryColor by viewModel.secondaryColor.collectAsStateWithLifecycle()
    val fontFamily by viewModel.fontFamily.collectAsStateWithLifecycle()
    val selectedUiComponents by viewModel.selectedUiComponents.collectAsStateWithLifecycle()
    val extraRules by viewModel.extraRules.collectAsStateWithLifecycle()

    Text(
        text = "Estilo Visual",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )

    viewModel.designStyles.forEach { style ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = selectedStyle == style,
                    onClick = { viewModel.selectStyle(style) }
                )
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selectedStyle == style,
                onClick = { viewModel.selectStyle(style) }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = style, style = MaterialTheme.typography.bodyLarge)
        }
    }

    HorizontalDivider()

    Text(
        text = "Design System (Cores e Tipografia)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )

    ColorOptionDropdown(
        label = "Cor Primária",
        selectedOption = primaryColor,
        options = viewModel.colorOptions,
        onOptionSelected = viewModel::selectPrimaryColor,
        testTag = "wizard_primary_color_dropdown"
    )

    ColorOptionDropdown(
        label = "Cor Secundária",
        selectedOption = secondaryColor,
        options = viewModel.colorOptions,
        onOptionSelected = viewModel::selectSecondaryColor,
        testTag = "wizard_secondary_color_dropdown"
    )

    FontOptionDropdown(
        label = "Fonte de Letra",
        selectedOption = fontFamily,
        options = viewModel.fontOptions,
        onOptionSelected = viewModel::selectFontFamily,
        testTag = "wizard_font_dropdown"
    )

    DesignSystemPreviewCard(
        appTitle = appName.ifBlank { "Projeto $selectedAppType" },
        primaryColorOption = primaryColor,
        secondaryColorOption = secondaryColor,
        fontOption = fontFamily,
        uiComponents = selectedUiComponents
    )

    HorizontalDivider()

    Text(
        text = "Componentes de UI",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Escolhe os elementos principais da interface:",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    viewModel.uiComponentOptions.forEach { component ->
        val isChecked = selectedUiComponents.contains(component)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.toggleUiComponent(component) },
            colors = CardDefaults.cardColors(
                containerColor = if (isChecked) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { viewModel.toggleUiComponent(component) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = component, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    HorizontalDivider()

    Text(
        text = "Idioma da App",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        viewModel.languages.forEach { lang ->
            FilterChip(
                selected = selectedLanguage == lang,
                onClick = { viewModel.selectLanguage(lang) },
                label = { Text(lang) }
            )
        }
    }

    OutlinedTextField(
        value = extraRules,
        onValueChange = viewModel::updateExtraRules,
        label = { Text("Regras Extra ou Restrições (opcional)") },
        placeholder = { Text("Ex.: Suporte a tablets, sem dados mockados, tema escuro padrão…") },
        minLines = 3,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth()
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Resumo do Prompt Mestre",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "• App: ${appName.ifBlank { selectedAppType }} ($selectedAppType)",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Ecrãs: ${selectedScreens.size} selecionados · Componentes UI: ${selectedUiComponents.size}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Dados: $dataStorage · Auth: $authMethod",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Cores: $primaryColor / $secondaryColor",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Estilo: $selectedStyle · Fonte: $fontFamily · Idioma: $selectedLanguage",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorOptionDropdown(
    label: String,
    selectedOption: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedColor = parseOptionColor(selectedOption, MaterialTheme.colorScheme.primary)

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(selectedColor)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(testTag)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                val optionColor = parseOptionColor(option, MaterialTheme.colorScheme.primary)
                DropdownMenuItem(
                    text = { Text(option) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(optionColor)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontOptionDropdown(
    label: String,
    selectedOption: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = {
                Icon(Icons.Default.TextFields, contentDescription = null)
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(testTag)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontFamily = resolvePreviewFontFamily(option)
                        )
                    },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DesignSystemPreviewCard(
    appTitle: String,
    primaryColorOption: String,
    secondaryColorOption: String,
    fontOption: String,
    uiComponents: Set<String>
) {
    val primary = parseOptionColor(primaryColorOption, MaterialTheme.colorScheme.primary)
    val secondary = parseOptionColor(secondaryColorOption, MaterialTheme.colorScheme.secondary)
    val onPrimary = if (primary.luminance() > 0.45f) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val onSecondary = if (secondary.luminance() > 0.45f) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSecondary
    }
    val previewFont = resolvePreviewFontFamily(fontOption)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_design_preview_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(primary)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = appTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = previewFont,
                        color = onPrimary
                    )
                }

                Surface(
                    color = secondary,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = previewFont,
                        color = onSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Pré-visualização do Tema & Tipografia",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = previewFont
                )
                Text(
                    text = "Fonte: $fontOption",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = previewFont,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (uiComponents.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        uiComponents.take(4).forEach { component ->
                            Surface(
                                color = primary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = component,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = previewFont,
                                    color = primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseOptionColor(option: String, fallback: Color): Color {
    val hexMatch = Regex("#[0-9A-Fa-f]{6}").find(option)?.value ?: return fallback
    return runCatching { Color(android.graphics.Color.parseColor(hexMatch)) }
        .getOrElse { fallback }
}

private fun resolvePreviewFontFamily(fontOption: String): FontFamily {
    return when {
        fontOption.contains("Montserrat", ignoreCase = true) ||
            fontOption.contains("Poppins", ignoreCase = true) -> FontFamily.SansSerif
        fontOption.contains("Inter", ignoreCase = true) ||
            fontOption.contains("Open Sans", ignoreCase = true) -> FontFamily.SansSerif
        else -> FontFamily.Default
    }
}
