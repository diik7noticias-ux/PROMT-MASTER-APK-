package com.konexao.promptbuilder.data.remote

import com.konexao.promptbuilder.BuildConfig
import com.konexao.promptbuilder.data.model.EdgeFunctionRequest
import com.konexao.promptbuilder.data.model.EdgeFunctionResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class EdgeFunctionException(
    val statusCode: Int,
    override val message: String
) : Exception(message)

object RetrofitClient {

    private const val TIMEOUT_MS = 60_000L

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val httpClient: HttpClient by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(jsonConfig)
            }
            install(HttpTimeout) {
                requestTimeoutMillis = TIMEOUT_MS
                connectTimeoutMillis = 30_000L
                socketTimeoutMillis = TIMEOUT_MS
            }
        }
    }

    suspend fun callGenerateCustomPrompt(
        accessToken: String,
        request: EdgeFunctionRequest
    ): EdgeFunctionResponse {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val endpoint = "$baseUrl/functions/v1/generate-custom-prompt"

        val response = httpClient.post(endpoint) {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            header("apikey", BuildConfig.SUPABASE_ANON_KEY)
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        if (response.status.isSuccess()) {
            return response.body()
        }

        val rawBody = runCatching { response.bodyAsText() }.getOrDefault("")
        val parsedResponse = runCatching {
            jsonConfig.decodeFromString<EdgeFunctionResponse>(rawBody)
        }.getOrNull()
        val parsedError = parsedResponse?.error?.takeIf { it.isNotBlank() }
            ?: parsedResponse?.message?.takeIf { it.isNotBlank() }
        val serverDetail = listOfNotNull(
            parsedError,
            parsedResponse?.detail?.takeIf { it.isNotBlank() }
        ).joinToString(" — ").ifBlank { rawBody.take(180).trim() }

        val friendlyMessage = when (response.status.value) {
            401 -> "Sessão expirada ou não autorizada. Faz login novamente."
            404 -> "Função 'generate-custom-prompt' não encontrada no Supabase (404). Confirma o nome e o Deploy."
            429 -> parsedError ?: "Limite de gerações por hora atingido. Tenta mais tarde."
            in 500..599 -> if (serverDetail.isNotBlank()) {
                "Erro no servidor (${response.status.value}): $serverDetail"
            } else {
                "O servidor encontrou um erro (${response.status.value}) ao gerar. Tenta novamente."
            }
            else -> parsedError ?: "Erro ao gerar (${response.status.value}). Tenta novamente."
        }

        throw EdgeFunctionException(response.status.value, friendlyMessage)
    }
}
