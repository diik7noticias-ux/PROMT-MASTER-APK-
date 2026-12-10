package com.konexao.promptbuilder.data.local

import android.content.Context
import android.content.SharedPreferences
import io.github.jan.supabase.gotrue.SessionManager
import io.github.jan.supabase.gotrue.user.UserSession
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class WizardDraft(
    val currentStep: Int = 1,
    val selectedAppType: String = "Loja / E-commerce",
    val appName: String = "",
    val appGoal: String = "",
    val targetAudience: String = "Clientes Finais",
    val selectedScreens: List<String> = emptyList(),
    val entryScreen: String = "Catálogo / Feed",
    val dataStorage: String = "Nuvem (Supabase / PostgreSQL)",
    val authMethod: String = "Telefone + PIN",
    val offlineFirst: Boolean = false,
    val selectedCapabilities: List<String> = emptyList(),
    val aiRole: String = "",
    val selectedStyle: String = "Material 3 Expressivo",
    val selectedLanguage: String = "Português (PT-PT)",
    val primaryColor: String = "Azul Padrão (#1976D2)",
    val secondaryColor: String = "Verde Padrão (#388E3C)",
    val fontFamily: String = "Roboto (Padrão Android)",
    val selectedUiComponents: List<String> = listOf("Cards (Material 3)", "Bottom Navigation"),
    val extraRules: String = ""
)

object AppSessionStorage {

    private const val PREFS_NAME = "konexao_session_prefs"
    private const val KEY_SUPABASE_SESSION = "supabase_user_session"
    private const val KEY_IS_ADMIN = "auth_is_admin"
    private const val KEY_MASTER_CODE_PHONE = "auth_master_code_phone"
    private const val KEY_WIZARD_ACTIVE = "wizard_active"
    private const val KEY_WIZARD_DRAFT = "wizard_draft_json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun createSupabaseSessionManager(): SessionManager {
        return object : SessionManager {
            override suspend fun saveSession(session: UserSession) {
                val encoded = runCatching { json.encodeToString(session) }.getOrNull() ?: return
                prefs?.edit()?.putString(KEY_SUPABASE_SESSION, encoded)?.apply()
            }

            override suspend fun loadSession(): UserSession? {
                val raw = prefs?.getString(KEY_SUPABASE_SESSION, null) ?: return null
                return runCatching { json.decodeFromString<UserSession>(raw) }.getOrNull()
            }

            override suspend fun deleteSession() {
                prefs?.edit()?.remove(KEY_SUPABASE_SESSION)?.apply()
            }
        }
    }

    fun saveAuthMeta(isAdmin: Boolean, masterCodePhone: String? = null) {
        prefs?.edit()?.apply {
            putBoolean(KEY_IS_ADMIN, isAdmin)
            if (masterCodePhone != null) {
                putString(KEY_MASTER_CODE_PHONE, masterCodePhone)
            } else {
                remove(KEY_MASTER_CODE_PHONE)
            }
            apply()
        }
    }

    fun isAdminSession(): Boolean {
        return prefs?.getBoolean(KEY_IS_ADMIN, false) ?: false
    }

    fun getMasterCodePhone(): String? {
        return prefs?.getString(KEY_MASTER_CODE_PHONE, null)?.takeIf { it.isNotBlank() }
    }

    fun hasSavedSupabaseSession(): Boolean {
        return !prefs?.getString(KEY_SUPABASE_SESSION, null).isNullOrBlank()
    }

    fun setWizardActive(active: Boolean) {
        prefs?.edit()?.putBoolean(KEY_WIZARD_ACTIVE, active)?.apply()
    }

    fun isWizardActive(): Boolean {
        return prefs?.getBoolean(KEY_WIZARD_ACTIVE, false) ?: false
    }

    fun saveWizardDraft(draft: WizardDraft) {
        val encoded = runCatching { json.encodeToString(draft) }.getOrNull() ?: return
        prefs?.edit()?.apply {
            putBoolean(KEY_WIZARD_ACTIVE, true)
            putString(KEY_WIZARD_DRAFT, encoded)
            apply()
        }
    }

    fun loadWizardDraft(): WizardDraft? {
        val raw = prefs?.getString(KEY_WIZARD_DRAFT, null) ?: return null
        return runCatching { json.decodeFromString<WizardDraft>(raw) }.getOrNull()
    }

    fun clearWizardDraft() {
        prefs?.edit()?.apply {
            putBoolean(KEY_WIZARD_ACTIVE, false)
            remove(KEY_WIZARD_DRAFT)
            apply()
        }
    }

    fun clearAllAuthAndDraft() {
        prefs?.edit()?.apply {
            remove(KEY_SUPABASE_SESSION)
            remove(KEY_IS_ADMIN)
            remove(KEY_MASTER_CODE_PHONE)
            putBoolean(KEY_WIZARD_ACTIVE, false)
            remove(KEY_WIZARD_DRAFT)
            apply()
        }
    }
}
