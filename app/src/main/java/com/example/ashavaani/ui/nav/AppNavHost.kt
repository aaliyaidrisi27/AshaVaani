package com.example.ashavaani.ui.nav

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ashavaani.domain.Symptom
import com.example.ashavaani.domain.TextNormalizer
import com.example.ashavaani.domain.TriageResult
import com.example.ashavaani.ui.log.LogViewModel
import com.example.ashavaani.ui.screens.ChecklistScreen
import com.example.ashavaani.ui.screens.ConfirmScreen
import com.example.ashavaani.ui.screens.HomeScreen
import com.example.ashavaani.ui.screens.LogScreen
import com.example.ashavaani.ui.screens.ProcessingScreen
import com.example.ashavaani.ui.screens.RetryScreen
import com.example.ashavaani.ui.screens.RetryVariant
import com.example.ashavaani.ui.screens.RiskScreen
import com.example.ashavaani.ui.screens.SettingsScreen
import com.example.ashavaani.ui.screens.TypedScreen
import com.example.ashavaani.ui.settings.SettingsViewModel
import com.example.ashavaani.ui.triage.TriageViewModel

object Routes {
    const val HOME = "home"
    const val TYPED = "typed?initial={initial}"
    const val CONFIRM = "confirm"
    const val PROCESSING = "processing"
    const val RISK = "risk"
    const val RETRY = "retry"
    const val LOG = "log"
    const val SETTINGS = "settings"
    const val CHECKLIST = "checklist"

    /** Typed screen, optionally pre-filled (used by the "Edit text" retry action). */
    fun typed(initialText: String = ""): String = "typed?initial=${Uri.encode(initialText)}"
}

/** Stage 1 graph: home, typed, confirm, processing, risk, retry, log, settings, checklist. */
@Composable
fun AppNavHost(
    triageViewModel: TriageViewModel,
    logViewModel: LogViewModel,
    settingsViewModel: SettingsViewModel,
    signs: List<Symptom>,
    navController: NavHostController = rememberNavController()
) {
    val triageState by triageViewModel.state.collectAsState()
    val settings by settingsViewModel.settings.collectAsState()
    val language = settings.language

    NavHost(navController = navController, startDestination = Routes.HOME) {

        composable(Routes.HOME) {
            HomeScreen(
                language = language,
                onLanguageChange = settingsViewModel::setLanguage,
                // Stage 1 has no speech recognition yet, so the mic opens typed input.
                onSpeak = { navController.navigate(Routes.typed()) },
                onTypeInstead = { navController.navigate(Routes.typed()) },
                onChecklist = { navController.navigate(Routes.CHECKLIST) },
                onCaseLog = { navController.navigate(Routes.LOG) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(
            route = Routes.TYPED,
            arguments = listOf(
                navArgument("initial") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entry ->
            TypedScreen(
                language = language,
                onLanguageChange = settingsViewModel::setLanguage,
                initialText = entry.arguments?.getString("initial").orEmpty(),
                onCheck = { text ->
                    triageViewModel.start(language)
                    triageViewModel.updateTranscript(text)
                    navController.navigate(Routes.CONFIRM)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CHECKLIST) {
            ChecklistScreen(
                signs = signs,
                onCheck = { signIds, transcript ->
                    triageViewModel.startChecklist(language)
                    triageViewModel.updateTranscript(transcript)
                    if (triageViewModel.evaluateChecklist(signIds) != null) {
                        navController.navigate(Routes.RISK) {
                            popUpTo(Routes.HOME)
                        }
                    }
                },
                onNoDanger = {
                    triageViewModel.startChecklist(language)
                    triageViewModel.chooseNoDanger()
                    navController.navigate(Routes.RISK) {
                        popUpTo(Routes.HOME)
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CONFIRM) {
            ConfirmScreen(
                transcript = triageState.transcript,
                onTranscriptChange = triageViewModel::updateTranscript,
                onCorrect = {
                    navController.navigate(Routes.PROCESSING) {
                        popUpTo(Routes.CONFIRM) { inclusive = true }
                    }
                },
                onSpeakAgain = { navController.popBackStack(Routes.HOME, inclusive = false) },
                onNoDanger = {
                    triageViewModel.chooseNoDanger()
                    navController.navigate(Routes.RISK) {
                        popUpTo(Routes.HOME)
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PROCESSING) {
            ProcessingScreen(
                analyze = { triageViewModel.analyze() },
                onResult = { result ->
                    val target = if (result is TriageResult.Retry) Routes.RETRY else Routes.RISK
                    navController.navigate(target) {
                        popUpTo(Routes.HOME)
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }

        composable(Routes.RISK) {
            val result = triageState.result as? TriageResult.Risk
            if (result == null) {
                LaunchedEffect(Unit) { navController.popBackStack(Routes.HOME, inclusive = false) }
            } else {
                RiskScreen(
                    result = result,
                    onListenAgain = { /* Stage 2: TTS */ },
                    onSave = { triageViewModel.save() },
                    onSaved = { navController.popBackStack(Routes.HOME, inclusive = false) },
                    onBack = { navController.popBackStack(Routes.HOME, inclusive = false) }
                )
            }
        }

        composable(Routes.RETRY) {
            val hasText = TextNormalizer.hasContent(TextNormalizer.normalize(triageState.transcript))
            RetryScreen(
                variant = if (hasText) RetryVariant.NO_SIGN_FOUND else RetryVariant.UNINTELLIGIBLE,
                onSpeakAgain = { navController.popBackStack(Routes.HOME, inclusive = false) },
                onEditText = {
                    navController.navigate(Routes.typed(triageState.transcript)) {
                        popUpTo(Routes.RETRY) { inclusive = true }
                    }
                },
                onNoDanger = {
                    triageViewModel.chooseNoDanger()
                    navController.navigate(Routes.RISK) {
                        popUpTo(Routes.HOME)
                    }
                },
                onBack = { navController.popBackStack(Routes.HOME, inclusive = false) }
            )
        }

        composable(Routes.LOG) {
            val cases by logViewModel.cases.collectAsState()
            LogScreen(
                cases = cases,
                language = language,
                onBack = { navController.popBackStack() },
                onHome = { navController.popBackStack(Routes.HOME, inclusive = false) }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                onLanguageChange = settingsViewModel::setLanguage,
                onVoiceSpeedChange = settingsViewModel::setVoiceSpeed,
                onAmbulanceNumberChange = settingsViewModel::setAmbulanceNumber,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
