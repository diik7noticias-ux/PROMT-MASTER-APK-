package com.konexao.promptbuilder.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.konexao.promptbuilder.data.local.AppSessionStorage
import com.konexao.promptbuilder.data.repository.AuthRepository
import com.konexao.promptbuilder.ui.screens.admin.AdminScreen
import com.konexao.promptbuilder.ui.screens.auth.AuthScreen
import com.konexao.promptbuilder.ui.screens.home.HomeScreen
import com.konexao.promptbuilder.ui.screens.result.ResultScreen
import com.konexao.promptbuilder.ui.screens.wizard.WizardScreen

private data class RestoredEntry(
    val startRoute: String,
    val resumeWizard: Boolean
)

@Composable
fun KonexaoNavGraph() {
    var restoredEntry by remember { mutableStateOf<RestoredEntry?>(null) }

    LaunchedEffect(Unit) {
        val authRepo = AuthRepository()
        val hasSession = authRepo.hasPersistedSession()
        restoredEntry = if (hasSession) {
            when {
                AppSessionStorage.isAdminSession() -> RestoredEntry(Routes.ADMIN, resumeWizard = false)
                else -> RestoredEntry(
                    startRoute = Routes.HOME,
                    resumeWizard = AppSessionStorage.isWizardActive()
                )
            }
        } else {
            RestoredEntry(Routes.AUTH, resumeWizard = false)
        }
    }

    val entry = restoredEntry
    if (entry == null) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        return
    }

    val navController = rememberNavController()

    LaunchedEffect(entry) {
        if (entry.resumeWizard) {
            navController.navigate(Routes.WIZARD) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = entry.startRoute
    ) {
        composable(Routes.AUTH) {
            AuthScreen(
                onUserLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                    }
                },
                onAdminLoginSuccess = {
                    navController.navigate(Routes.ADMIN) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                onNavigateToWizard = {
                    navController.navigate(Routes.WIZARD)
                },
                onNavigateToAdmin = {
                    navController.navigate(Routes.ADMIN)
                },
                onOpenPrompt = { promptId ->
                    navController.navigate(Routes.resultRoute(promptId))
                },
                onLogout = {
                    navController.navigate(Routes.AUTH) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.WIZARD) {
            WizardScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onPromptGenerated = { promptId ->
                    navController.navigate(Routes.resultRoute(promptId)) {
                        popUpTo(Routes.WIZARD) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "${Routes.RESULT}/{${Routes.RESULT_ARG}}",
            arguments = listOf(navArgument(Routes.RESULT_ARG) { type = NavType.StringType })
        ) {
            ResultScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.ADMIN) {
            AdminScreen(
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Routes.AUTH) {
                            popUpTo(Routes.ADMIN) { inclusive = true }
                        }
                    }
                }
            )
        }
    }
}
