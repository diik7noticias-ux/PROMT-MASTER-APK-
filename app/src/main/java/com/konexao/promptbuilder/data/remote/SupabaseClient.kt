package com.konexao.promptbuilder.data.remote

import android.content.Context
import com.konexao.promptbuilder.BuildConfig
import com.konexao.promptbuilder.data.local.AppSessionStorage
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import io.github.jan.supabase.SupabaseClient as KtorSupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.engine.okhttp.OkHttp

object SupabaseClient {

    private var _client: KtorSupabaseClient? = null

    val client: KtorSupabaseClient
        get() = _client ?: error("SupabaseClient não foi inicializado. Chama SupabaseClient.init(context) na Application.")

    val auth get() = client.auth
    val postgrest get() = client.postgrest

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val isConfigured: Boolean
        get() = !BuildConfig.SUPABASE_URL.contains("COLOQUE_A_URL_AQUI") &&
            !BuildConfig.SUPABASE_URL.contains("xxxx.supabase.co") &&
            !BuildConfig.SUPABASE_ANON_KEY.contains("COLOQUE_A_CHAVE_AQUI") &&
            BuildConfig.SUPABASE_ANON_KEY != "eyJ..." &&
            BuildConfig.SUPABASE_URL.isNotBlank() &&
            BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    fun init(context: Context) {
        AppSessionStorage.init(context)
        if (_client != null) return
        _client = createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            httpEngine = OkHttp.create()
            install(Auth) {
                sessionManager = AppSessionStorage.createSupabaseSessionManager()
                autoLoadFromStorage = true
                alwaysAutoRefresh = true
            }
            install(Postgrest)
        }
    }
}
