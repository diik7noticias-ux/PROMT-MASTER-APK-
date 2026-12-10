package com.konexao.promptbuilder.data.model

import kotlinx.serialization.Serializable

@Serializable
data class WizardData(
    val appType: String,
    val appName: String,
    val appGoal: String,
    val targetAudience: String,
    val screens: List<String>,
    val entryScreen: String,
    val dataStorage: String,
    val authMethod: String,
    val offlineFirst: Boolean,
    val capabilities: List<String>,
    val aiRole: String,
    val designStyle: String,
    val language: String,
    val extraRules: String,
    val primaryColor: String = "Azul Padrão (#1976D2)",
    val secondaryColor: String = "Verde Padrão (#388E3C)",
    val fontFamily: String = "Roboto (Padrão Android)",
    val uiComponents: List<String> = listOf("Cards (Material 3)", "Bottom Navigation"),
    val features: List<String> = screens + capabilities,
    val extraNotes: String = extraRules
)

@Serializable
data class EdgeFunctionRequest(
    val action: String,
    val wizardData: WizardData? = null,
    val previousPrompt: String? = null,
    val adjustmentText: String? = null
)

@Serializable
data class VersionsUsedDto(
    val agp: String = "",
    val gradle: String = "",
    val kotlin: String = "",
    val ksp: String = "",
    val composeBom: String = ""
)

@Serializable
data class EdgeFunctionResponse(
    val prompt: String? = null,
    val versionsUsed: VersionsUsedDto? = null,
    val warnings: List<String> = emptyList(),
    val error: String? = null,
    val detail: String? = null,
    val message: String? = null
)
