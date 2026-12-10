package com.konexao.promptbuilder.ui.navigation

object Routes {
    const val AUTH = "auth"
    const val HOME = "home"
    const val WIZARD = "wizard"
    const val RESULT = "result"
    const val RESULT_ARG = "promptId"
    const val ADMIN = "admin"

    fun resultRoute(promptId: String): String {
        val encoded = android.net.Uri.encode(promptId)
        return "$RESULT/$encoded"
    }
}
