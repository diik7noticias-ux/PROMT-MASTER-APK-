package com.konexao.promptbuilder.data.repository

import com.konexao.promptbuilder.data.local.AppSessionStorage
import com.konexao.promptbuilder.data.model.ProfileDto
import com.konexao.promptbuilder.data.remote.SupabaseClient
import io.github.jan.supabase.gotrue.providers.builtin.Email
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class AuthRepository {

    companion object {
        private const val ADMIN_EMAIL = "diik7noticias@gmail.com"
        private const val FAKE_EMAIL_PREFIX = "konexao.app."
        private const val FAKE_EMAIL_DOMAIN = "gmail.com"
    }

    suspend fun register(
        phone: String,
        pin: String,
        fullName: String,
        residence: String,
        masterCode: String
    ): Result<Unit> {
        return try {
            ensureConfigured()
            val cleanPhone = phone.trim().replace(" ", "")
            val fakeEmail = toSyntheticEmail(cleanPhone)

            val userInfo = SupabaseClient.auth.signUpWith(Email) {
                email = fakeEmail
                password = toAuthPassword(pin)
            }

            if (SupabaseClient.auth.currentSessionOrNull() == null) {
                runCatching {
                    SupabaseClient.auth.signInWith(Email) {
                        email = fakeEmail
                        password = toAuthPassword(pin)
                    }
                }
            }

            val userId = userInfo?.id
                ?: SupabaseClient.auth.currentUserOrNull()?.id
                ?: throw IllegalStateException("Não foi possível obter o identificador do utilizador.")

            val profile = ProfileDto(
                id = userId,
                email = fakeEmail,
                role = "USER",
                fullName = fullName.trim(),
                residence = residence.trim(),
                displayPhone = cleanPhone,
                masterCodeHash = masterCode
            )

            val jsonString = SupabaseClient.moshi
                .adapter(ProfileDto::class.java)
                .toJson(profile)
            val jsonObject = Json.parseToJsonElement(jsonString).jsonObject

            SupabaseClient.postgrest.from("profiles").upsert(jsonObject)
            AppSessionStorage.saveAuthMeta(isAdmin = false)

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(phone: String, pin: String): Result<Boolean> {
        return try {
            ensureConfigured()
            val cleanPhone = phone.trim().replace(" ", "")
            val fakeEmail = toSyntheticEmail(cleanPhone)

            SupabaseClient.auth.signInWith(Email) {
                email = fakeEmail
                password = toAuthPassword(pin)
            }

            val loggedIn = SupabaseClient.auth.currentUserOrNull() != null
            if (loggedIn) {
                AppSessionStorage.saveAuthMeta(isAdmin = false)
            }
            Result.success(loggedIn)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginWithMasterCode(phone: String, masterCode: String): Result<Boolean> {
        return try {
            val isValid = masterCode.trim().uppercase().startsWith("PM-")
            if (isValid) {
                AppSessionStorage.saveAuthMeta(
                    isAdmin = false,
                    masterCodePhone = phone.trim().ifBlank { "Utilizador" }
                )
            }
            Result.success(isValid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginAdmin(email: String, password: String): Result<Boolean> {
        return try {
            ensureConfigured()
            val cleanEmail = email.trim()

            SupabaseClient.auth.signInWith(Email) {
                this.email = cleanEmail
                this.password = password
            }

            val currentEmail = SupabaseClient.auth.currentUserOrNull()?.email ?: cleanEmail
            if (currentEmail.equals(ADMIN_EMAIL, ignoreCase = true)) {
                AppSessionStorage.saveAuthMeta(isAdmin = true)
                Result.success(true)
            } else {
                SupabaseClient.auth.signOut()
                AppSessionStorage.clearAllAuthAndDraft()
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout() {
        try {
            if (SupabaseClient.isConfigured) {
                SupabaseClient.auth.signOut()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Ignora erros ao terminar sessão localmente
        } finally {
            AppSessionStorage.clearAllAuthAndDraft()
        }
    }

    suspend fun hasPersistedSession(): Boolean {
        if (!SupabaseClient.isConfigured) {
            return AppSessionStorage.getMasterCodePhone() != null
        }
        runCatching { SupabaseClient.auth.awaitInitialization() }
        if (SupabaseClient.auth.currentSessionOrNull() != null) {
            return true
        }
        if (AppSessionStorage.hasSavedSupabaseSession()) {
            val loaded = runCatching { SupabaseClient.auth.loadFromStorage() }.getOrDefault(false)
            if (loaded || SupabaseClient.auth.currentSessionOrNull() != null) {
                return true
            }
        }
        return AppSessionStorage.getMasterCodePhone() != null
    }

    fun currentUserDisplayName(): String {
        val email = runCatching { SupabaseClient.auth.currentUserOrNull()?.email }.getOrNull()
        val localPart = email?.substringBefore("@")?.removePrefix(FAKE_EMAIL_PREFIX)
        return localPart?.takeIf { it.isNotBlank() }
            ?: AppSessionStorage.getMasterCodePhone()
            ?: "Utilizador"
    }

    private fun toSyntheticEmail(cleanPhone: String): String {
        val digits = cleanPhone.filter { it.isDigit() }
        return "$FAKE_EMAIL_PREFIX$digits@$FAKE_EMAIL_DOMAIN"
    }

    private fun toAuthPassword(pin: String): String {
        // Supabase Auth exige no mínimo 6 carateres e diversidade básica
        return "Pm!${pin.trim()}#k"
    }

    private fun ensureConfigured() {
        if (!SupabaseClient.isConfigured) {
            throw IllegalStateException(
                "Define SUPABASE_URL e SUPABASE_ANON_KEY no painel Secrets do AI Studio e recompila o app."
            )
        }
    }
}
