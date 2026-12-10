package com.konexao.promptbuilder.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String,
    val email: String,
    val role: String = "USER",
    @Json(name = "full_name")
    val fullName: String? = null,
    val residence: String? = null,
    @Json(name = "display_phone")
    val displayPhone: String? = null,
    @Json(name = "master_code_hash")
    val masterCodeHash: String? = null
)

@JsonClass(generateAdapter = true)
data class AnswersJsonDto(
    val features: List<String>? = null,
    val designStyle: String? = null,
    val extraNotes: String? = null
)

@JsonClass(generateAdapter = true)
data class PromptDto(
    val id: String,
    @Json(name = "user_id")
    val userId: String,
    val title: String,
    @Json(name = "app_type")
    val appType: String,
    @Json(name = "answers_json")
    val answersJson: AnswersJsonDto? = null,
    @Json(name = "generated_prompt")
    val generatedPrompt: String? = null,
    @Json(name = "template_version")
    val templateVersion: Int = 1,
    @Json(name = "created_at")
    val createdAt: String = ""
)

data class PromptUi(
    val id: String,
    val title: String,
    val appType: String,
    val summary: String,
    val designStyle: String,
    val promptText: String,
    val version: Int,
    val createdAt: String
)
