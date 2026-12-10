package com.konexao.promptbuilder.data.mock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class ProjectPrompt(
    val id: String,
    val title: String,
    val appType: String,
    val summary: String,
    val designStyle: String,
    val promptText: String,
    val version: Int = 1,
    val createdAt: String
)

object MockPromptStore {

    private val initialPrompts = listOf(
        ProjectPrompt(
            id = "1",
            title = "VerdeShop — E-commerce Sustentável",
            appType = "Loja / E-commerce",
            summary = "Catálogo, Carrinho & Checkout, Pagamentos, Login, Push",
            designStyle = "Material 3 Expressivo",
            promptText = """
                # PROMPT MESTRE — VerdeShop (Loja / E-commerce)

                ## 1. Identidade & Objetivo
                Cria uma aplicação Android moderna em Kotlin e Jetpack Compose chamada "VerdeShop", focada na venda de moda e produtos sustentáveis para clientes finais.

                ## 2. Stack & Configuração de Build
                - Kotlin 2.0.0, AGP 8.5.0, Gradle 8.7, Compose BOM 2024.09.00
                - Material Design 3 com suporte a Dynamic Color e Tema Escuro
                - Arquitetura MVVM + Clean Architecture + StateFlow

                ## 3. Ecrãs e Fluxos Principais
                - Ecrã Inicial: Catálogo com pesquisa e filtros por categoria
                - Detalhe do Produto: Galeria, tamanhos, avaliações e botão adicionar ao carrinho
                - Carrinho & Checkout: Resumo, morada e pagamento integrado
                - Autenticação: Telefone/E-mail e histórico de encomendas

                ## 4. Qualidade & Segurança
                - Edge-to-edge obrigatório com tratamento de WindowInsets
                - Acessibilidade (touch targets >= 48dp, contentDescription)
                - Sem chaves de API hardcoded no cliente.
            """.trimIndent(),
            version = 2,
            createdAt = "Hoje, 10:30"
        ),
        ProjectPrompt(
            id = "2",
            title = "ClubeLeitura — Rede Social",
            appType = "Rede Social",
            summary = "Feed Social, Chat em Tempo Real, Perfil, Notificações Push",
            designStyle = "Minimalista Editorial",
            promptText = """
                # PROMPT MESTRE — ClubeLeitura (Rede Social)

                ## 1. Identidade & Objetivo
                Cria uma rede social Android em Kotlin e Jetpack Compose para leitores partilharem resenhas, listas de leitura e debaterem livros em tempo real.

                ## 2. Arquitetura e Dados
                - Persistência na nuvem com autenticação segura e políticas RLS
                - Feed em tempo real, chat entre leitores e notificações push

                ## 3. Design & UI
                - Estilo Minimalista Editorial em Material 3 com tipografia limpa e legível.
            """.trimIndent(),
            version = 1,
            createdAt = "Ontem, 15:45"
        ),
        ProjectPrompt(
            id = "3",
            title = "ContaCerta — Finanças Familiares",
            appType = "Finanças",
            summary = "Dashboard & Gráficos, Biometria, Offline-first (Room)",
            designStyle = "Material 3 Expressivo",
            promptText = """
                # PROMPT MESTRE — ContaCerta (Finanças)

                ## 1. Identidade & Objetivo
                App Android de gestão de orçamento familiar com controlo de despesas mensais, metas de poupança e proteção por biometria.

                ## 2. Arquitetura e Segurança
                - Offline-first com Room + sincronização na nuvem
                - Bloqueio biométrico no arranque e gráficos nativos em Compose.
            """.trimIndent(),
            version = 1,
            createdAt = "05 Dez, 18:20"
        )
    )

    private val _prompts = MutableStateFlow(initialPrompts)
    val prompts: StateFlow<List<ProjectPrompt>> = _prompts.asStateFlow()

    fun getById(id: String): ProjectPrompt? {
        return _prompts.value.find { it.id == id }
    }

    fun addPrompt(
        title: String,
        appType: String,
        summary: String,
        designStyle: String,
        promptText: String
    ): ProjectPrompt {
        val created = ProjectPrompt(
            id = UUID.randomUUID().toString(),
            title = title,
            appType = appType,
            summary = summary,
            designStyle = designStyle,
            promptText = promptText,
            version = 1,
            createdAt = "Agora mesmo"
        )
        _prompts.update { current -> listOf(created) + current }
        return created
    }

    fun updatePromptText(id: String, newText: String) {
        _prompts.update { list ->
            list.map { item ->
                if (item.id == id) {
                    item.copy(
                        promptText = newText,
                        version = item.version + 1,
                        createdAt = "Atualizado agora"
                    )
                } else {
                    item
                }
            }
        }
    }

    fun deletePrompt(id: String) {
        _prompts.update { list -> list.filterNot { it.id == id } }
    }
}
