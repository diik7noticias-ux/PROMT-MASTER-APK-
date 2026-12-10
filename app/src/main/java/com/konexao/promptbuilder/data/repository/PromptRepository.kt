package com.konexao.promptbuilder.data.repository

import com.konexao.promptbuilder.data.model.EdgeFunctionRequest
import com.konexao.promptbuilder.data.model.PromptDto
import com.konexao.promptbuilder.data.model.PromptUi
import com.konexao.promptbuilder.data.model.WizardData
import com.konexao.promptbuilder.data.remote.EdgeFunctionException
import com.konexao.promptbuilder.data.remote.RetrofitClient
import com.konexao.promptbuilder.data.remote.SupabaseClient
import com.squareup.moshi.Types
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import java.util.concurrent.ConcurrentHashMap

class PromptRepository {

    companion object {
        private val promptCache = ConcurrentHashMap<String, PromptUi>()

        fun cachePrompt(prompt: PromptUi): PromptUi {
            promptCache[prompt.id] = prompt
            return prompt
        }

        fun getCachedPrompt(id: String): PromptUi? = promptCache[id]

        fun updateCachedPrompt(id: String, newText: String, newVersion: Int) {
            val current = promptCache[id] ?: return
            promptCache[id] = current.copy(
                promptText = newText,
                version = newVersion,
                createdAt = "Atualizado agora"
            )
        }
    }

    suspend fun getUserPrompts(): Result<List<PromptUi>> {
        return try {
            ensureConfigured()

            val userId = SupabaseClient.auth.currentUserOrNull()?.id
                ?: return Result.failure(IllegalStateException("Sessão não encontrada. Faz login novamente."))

            val rawJson = SupabaseClient.postgrest
                .from("prompts")
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                    order("created_at", Order.DESCENDING)
                }
                .data

            val mapped = parsePrompts(rawJson)
            mapped.forEach { promptCache[it.id] = it }

            Result.success(mapped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPromptById(id: String): Result<PromptUi?> {
        promptCache[id]?.let { return Result.success(it) }
        return try {
            ensureConfigured()

            val rawJson = SupabaseClient.postgrest
                .from("prompts")
                .select {
                    filter {
                        eq("id", id)
                    }
                }
                .data

            val found = parsePrompts(rawJson).firstOrNull()
            if (found != null) {
                promptCache[found.id] = found
            }
            Result.success(found)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePrompt(id: String): Result<Unit> {
        return try {
            ensureConfigured()

            SupabaseClient.postgrest
                .from("prompts")
                .delete {
                    filter {
                        eq("id", id)
                    }
                }

            promptCache.remove(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generatePrompt(wizardData: WizardData): Result<String> {
        return try {
            ensureConfigured()

            val accessToken = SupabaseClient.auth.currentSessionOrNull()?.accessToken
                ?: return Result.failure(
                    IllegalStateException("Sessão expirada. Faz login novamente.")
                )

            val request = EdgeFunctionRequest(
                action = "generate",
                wizardData = wizardData,
                previousPrompt = null,
                adjustmentText = null
            )

            val response = RetrofitClient.callGenerateCustomPrompt(
                accessToken = accessToken,
                request = request
            )

            val generated = response.prompt?.takeIf { it.isNotBlank() }
                ?: return Result.failure(
                    IllegalStateException(
                        response.error ?: "A IA não devolveu nenhum prompt."
                    )
                )

            Result.success(generated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: EdgeFunctionException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Erro ao gerar. Tenta novamente. (${e.message ?: "Rede indisponível"})", e)
            )
        }
    }

    suspend fun adjustPrompt(previousPrompt: String, adjustmentText: String): Result<String> {
        return try {
            ensureConfigured()

            val accessToken = SupabaseClient.auth.currentSessionOrNull()?.accessToken
                ?: return Result.failure(
                    IllegalStateException("Sessão expirada. Faz login novamente.")
                )

            val request = EdgeFunctionRequest(
                action = "adjust",
                wizardData = null,
                previousPrompt = previousPrompt,
                adjustmentText = adjustmentText
            )

            val response = RetrofitClient.callGenerateCustomPrompt(
                accessToken = accessToken,
                request = request
            )

            val adjusted = response.prompt?.takeIf { it.isNotBlank() }
                ?: return Result.failure(
                    IllegalStateException(
                        response.error ?: "Não foi possível ajustar o prompt."
                    )
                )

            Result.success(adjusted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: EdgeFunctionException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Erro ao ajustar. Tenta novamente. (${e.message ?: "Rede indisponível"})", e)
            )
        }
    }

    private fun parsePrompts(rawJson: String): List<PromptUi> {
        val listType = Types.newParameterizedType(List::class.java, PromptDto::class.java)
        val adapter = SupabaseClient.moshi.adapter<List<PromptDto>>(listType)
        val dtos = adapter.fromJson(rawJson).orEmpty()

        return dtos.map { dto ->
            val featuresSummary = dto.answersJson?.features
                ?.takeIf { it.isNotEmpty() }
                ?.joinToString(", ")
                ?: dto.appType

            PromptUi(
                id = dto.id,
                title = dto.title,
                appType = dto.appType,
                summary = featuresSummary,
                designStyle = dto.answersJson?.designStyle ?: "Material 3",
                promptText = dto.generatedPrompt.orEmpty(),
                version = dto.templateVersion,
                createdAt = formatCreatedAt(dto.createdAt)
            )
        }
    }

    private fun ensureConfigured() {
        if (!SupabaseClient.isConfigured) {
            throw IllegalStateException(
                "Supabase não configurado. Define SUPABASE_URL e SUPABASE_ANON_KEY nos Secrets."
            )
        }
    }

    private fun formatCreatedAt(isoTimestamp: String): String {
        return if (isoTimestamp.length >= 10) isoTimestamp.substring(0, 10) else isoTimestamp
    }
}
