package com.ayrashahid.android.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ayrashahid.android.core.di.AppContainer
import com.ayrashahid.android.presentation.screens.ApiKeyConfigScreen
import com.ayrashahid.android.presentation.screens.ConversationScreen
import com.ayrashahid.android.presentation.screens.HomeDashboardScreen
import com.ayrashahid.android.presentation.screens.MemoryCentreScreen
import com.ayrashahid.android.presentation.screens.ModelManagerScreen
import com.ayrashahid.android.presentation.screens.OnboardingScreen
import com.ayrashahid.android.presentation.screens.PersonaStudioScreen
import com.ayrashahid.android.presentation.screens.PrivacyScreen
import com.ayrashahid.android.presentation.screens.SettingsScreen
import com.ayrashahid.android.presentation.screens.SkillsCentreScreen
import com.ayrashahid.android.presentation.screens.SplashScreen
import com.ayrashahid.android.presentation.viewmodel.ApiConfigViewModel
import com.ayrashahid.android.presentation.viewmodel.AyraViewModelFactory
import com.ayrashahid.android.presentation.viewmodel.MainSessionController
import com.ayrashahid.android.presentation.viewmodel.MemoryCentreViewModel
import com.ayrashahid.android.presentation.viewmodel.ModelManagerViewModel
import com.ayrashahid.android.presentation.viewmodel.PersonaStudioViewModel
import com.ayrashahid.android.presentation.viewmodel.SkillsCentreViewModel
import kotlinx.coroutines.launch

object AyraRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val CHAT = "chat"
    const val SETTINGS = "settings"
    const val API_KEY = "api_key"
    const val MODELS = "models"
    const val PERSONAS = "personas"
    const val MEMORY = "memory"
    const val SKILLS = "skills"
    const val PRIVACY = "privacy"
}

@Composable
fun AyraNavGraph(
    container: AppContainer,
    sessionController: MainSessionController
) {
    val navController = rememberNavController()
    val factory = AyraViewModelFactory(container)
    val scope = rememberCoroutineScope()

    NavHost(navController = navController, startDestination = AyraRoutes.SPLASH) {
        composable(AyraRoutes.SPLASH) {
            SplashScreen(container = container) { completed ->
                navController.navigate(if (completed) AyraRoutes.HOME else AyraRoutes.ONBOARDING) {
                    popUpTo(AyraRoutes.SPLASH) { inclusive = true }
                }
            }
        }
        composable(AyraRoutes.ONBOARDING) {
            OnboardingScreen {
                scope.launch {
                    container.preferences.setOnboardingCompleted(true)
                    navController.navigate(AyraRoutes.HOME) {
                        popUpTo(AyraRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            }
        }
        composable(AyraRoutes.HOME) {
            HomeDashboardScreen(
                controller = sessionController,
                onOpenChat = { navController.navigate(AyraRoutes.CHAT) },
                onOpenSettings = { navController.navigate(AyraRoutes.SETTINGS) },
                onOpenPersonas = { navController.navigate(AyraRoutes.PERSONAS) },
                onOpenMemory = { navController.navigate(AyraRoutes.MEMORY) },
                onOpenSkills = { navController.navigate(AyraRoutes.SKILLS) }
            )
        }
        composable(AyraRoutes.CHAT) {
            ConversationScreen(sessionController, onBack = { navController.popBackStack() })
        }
        composable(AyraRoutes.SETTINGS) {
            SettingsScreen(
                container = container,
                onBack = { navController.popBackStack() },
                onOpenApiKey = { navController.navigate(AyraRoutes.API_KEY) },
                onOpenModels = { navController.navigate(AyraRoutes.MODELS) },
                onOpenPersonas = { navController.navigate(AyraRoutes.PERSONAS) },
                onOpenMemory = { navController.navigate(AyraRoutes.MEMORY) },
                onOpenSkills = { navController.navigate(AyraRoutes.SKILLS) },
                onOpenPrivacy = { navController.navigate(AyraRoutes.PRIVACY) }
            )
        }
        composable(AyraRoutes.API_KEY) {
            val vm: ApiConfigViewModel = viewModel(factory = factory)
            ApiKeyConfigScreen(vm, onKeyChanged = { sessionController.refreshPreferences() }, onBack = { navController.popBackStack() })
        }
        composable(AyraRoutes.MODELS) {
            val vm: ModelManagerViewModel = viewModel(factory = factory)
            ModelManagerScreen(vm, onSelectionChanged = { sessionController.refreshPreferences() }, onBack = { navController.popBackStack() })
        }
        composable(AyraRoutes.PERSONAS) {
            val vm: PersonaStudioViewModel = viewModel(factory = factory)
            PersonaStudioScreen(vm, onPersonaChanged = { sessionController.refreshPreferences() }, onBack = { navController.popBackStack() })
        }
        composable(AyraRoutes.MEMORY) {
            val vm: MemoryCentreViewModel = viewModel(factory = factory)
            MemoryCentreScreen(vm, onBack = { navController.popBackStack() })
        }
        composable(AyraRoutes.SKILLS) {
            val vm: SkillsCentreViewModel = viewModel(factory = factory)
            SkillsCentreScreen(vm, onBack = { navController.popBackStack() })
        }
        composable(AyraRoutes.PRIVACY) {
            PrivacyScreen(onBack = { navController.popBackStack() })
        }
    }
}
