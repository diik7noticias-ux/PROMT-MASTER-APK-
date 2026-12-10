package com.konexao.promptbuilder

import android.app.Application
import com.konexao.promptbuilder.data.remote.SupabaseClient

class KonexaoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SupabaseClient.init(this)
    }
}
