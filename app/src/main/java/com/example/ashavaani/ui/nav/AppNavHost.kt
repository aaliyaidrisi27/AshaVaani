package com.example.ashavaani.ui.nav

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ashavaani.BuildConfig
import com.example.ashavaani.R
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.domain.Symptom
import com.example.ashavaani.domain.TextNormalizer
import com.example.ashavaani.domain.TriageResult
import com.example.ashavaani.speech.SttController
import com.example.ashavaani.speech.TtsSpeaker
import com.example.ashavaani.speech.TtsState
import com.example.ashavaani.ui.listening.ListeningViewModel
import com.example.ashavaani.ui.log.LogViewModel
import com.example.ashavaani.ui.screens.ChecklistScreen
import com.example.ashavaani.ui.screens.ConfirmScreen
import com.example.ashavaani.ui.screens.DebugSttScreen
import com.example.ashavaani.ui.screens.DebugWhisperScreen
import com.example.ashavaani.ui.screens.HomeScreen
import com.example.ashavaani.ui.screens.ListeningScreen
import com.example.ashavaani.ui.screens.LogScreen
import com.example.ashavaani.ui.screens.PermissionsScreen
import com.example.ashavaani.ui.screens.ProcessingScreen
import com.example.ashavaani.ui.screens.RetryScreen
import com.example.ashavaani.ui.screens.RetryVariant
import com.example.ashavaani.ui.screens.RiskScreen
import com.example.ashavaani.ui.screens.SettingsScreen
import com.example.ashavaani.ui.screens.TypedScreen
import com.example.ashavaani.ui.settings.SettingsViewModel
import com.example.ashavaani.ui.spokenTextFor
import com.example.ashavaani.ui.triage.TriageViewModel
import com.example.ashavaani.ui.whisper.WhisperDebugViewModel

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
    const val LISTENING = "listening"
    const val PERMISSIONS = "permissions"
    const val DEBUG_STT = "debug_stt"
    const val DEBUG_WHISPER = "debug_whisper"

    /** Typed screen, optionally pre-filled (used by the "Edit text" retry action). */
    fun typed(initialText: String = ""): String = "typed?initial=${Uri.encode(initialText)}"
}

/** Stage 3 graph: home, permissions, listening, typed, confirm, processing, risk, retry, log, settings, checklist. */
@Composable
fun AppNavHost(
    triageViewModel: TriageViewModel,
    logViewModel: LogViewModel,
    settingsViewModel: SettingsViewModel,
    listeningViewModel: ListeningViewModel,
    ttsSpeaker: TtsSpeaker,
    sttController: SttController,
    signs: List<Symptom>,
    navController: NavHostController = rememberNavController()
) {
    val triageState by triageViewModel.state.collectAsState()
    val settings by settingsViewModel.settings.collectAsState()
    val language = settings.language

    NavHost(navController = navController, startDestination = Routes.HOME) {

        composable(Routes.HOME) {
            val context = LocalContext.current
            HomeScreen(
                language = language,
                onLanguageChange = settingsViewModel::setLanguage,
                // Mic permission is requested only from the Permissions screen, on mic tap.
                onSpeak = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    navController.navigate(
                        if (granted) Routes.LISTENING else Routes.PERMISSIONS
                    )
                },
                onTypeInstead = { navController.navigate(Routes.typed()) },
                onChecklist = { navController.navigate(Routes.CHECKLIST) },
                onCaseLog = { navController.navigate(Routes.LOG) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.PERMISSIONS) {
            PermissionsScreen(
                onGranted = {
                    navController.navigate(Routes.LISTENING) {
                        popUpTo(Routes.PERMISSIONS) { inclusive = true }
                    }
                },
                onTypeInstead = {
                    navController.navigate(Routes.typed()) {
                        popUpTo(Routes.PERMISSIONS) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.LISTENING) {
            val context = LocalContext.current
            val listeningState by listeningViewModel.state.collectAsState()
            LaunchedEffect(language) { listeningViewModel.start(language) }
            // Leaving the screen by any route stops recognition and drops the microphone.
            DisposableEffect(Unit) {
                onDispose { listeningViewModel.cancel() }
            }
            ListeningScreen(
                state = listeningState,
                onStop = listeningViewModel::stop,
                onRetry = { listeningViewModel.start(language) },
                onTryHindi = { settingsViewModel.setLanguage(AppLanguage.HI) },
                onTypeInstead = {
                    navController.navigate(Routes.typed()) {
                        popUpTo(Routes.LISTENING) { inclusive = true }
                    }
                },
                onVoiceSettings = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)) }
                },
                onFinal = { text ->
                    triageViewModel.start(language)
                    triageViewModel.updateTranscript(text)
                    navController.navigate(Routes.CONFIRM)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.DEBUG_STT) {
            DebugSttScreen(
                selected = sttController.debugEngineKind(),
                onSelect = sttController::setDebugEngineKind,
                onOpenWhisper = { navController.navigate(Routes.DEBUG_WHISPER) },
                onBack = { navController.popBackStack() }
            )
        }

        if (BuildConfig.DEBUG) {
            composable(Routes.DEBUG_WHISPER) {
                val context = LocalContext.current
                val whisperViewModel: WhisperDebugViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { WhisperDebugViewModel(context, language.code) }
                    }
                )
                val whisperState by whisperViewModel.state.collectAsState()
                DebugWhisperScreen(
                    state = whisperState,
                    onRefresh = whisperViewModel::refresh,
                    onSelectModel = whisperViewModel::selectModel,
                    onSelectWav = whisperViewModel::selectWav,
                    onLanguage = whisperViewModel::setLanguage,
                    onThreads = whisperViewModel::setThreads,
                    onRecord = whisperViewModel::startRecording,
                    onStopRecording = whisperViewModel::stopRecording,
                    onRun = whisperViewModel::run,
                    onBack = { navController.popBackStack() }
                )
            }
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
                        // Keep the checklist on the stack: Result Back returns to it.
                        navController.navigate(Routes.RISK)
                    }
                },
                onNoDanger = {
                    triageViewModel.startChecklist(language)
                    triageViewModel.chooseNoDanger()
                    navController.navigate(Routes.RISK)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CONFIRM) {
            val listeningState by listeningViewModel.state.collectAsState()
            val fromListening =
                navController.previousBackStackEntry?.destination?.route == Routes.LISTENING
            ConfirmScreen(
                transcript = triageState.transcript,
                onTranscriptChange = triageViewModel::updateTranscript,
                debugEngineName = if (fromListening) listeningState.engineName else null,
                onCorrect = {
                    // Keep Confirm: Result Back must return here (docs/UI_SPEC_V2.md).
                    navController.navigate(Routes.PROCESSING)
                },
                onSpeakAgain = {
                    navController.navigate(Routes.LISTENING) {
                        popUpTo(Routes.HOME)
                    }
                },
                onNoDanger = {
                    triageViewModel.chooseNoDanger()
                    navController.navigate(Routes.RISK)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PROCESSING) {
            ProcessingScreen(
                analyze = { triageViewModel.analyze() },
                onResult = { result ->
                    val target = if (result is TriageResult.Retry) Routes.RETRY else Routes.RISK
                    // Replace Processing only; Confirm (or Checklist) stays for Back.
                    navController.navigate(target) {
                        popUpTo(Routes.PROCESSING) { inclusive = true }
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
                val context = LocalContext.current
                val ttsState by ttsSpeaker.state.collectAsState()
                val isSpeaking by ttsSpeaker.isSpeaking.collectAsState()
                val spokenText = remember(result) { spokenTextFor(context, result) }
                RiskScreen(
                    result = result,
                    voiceMissing = ttsState == TtsState.VOICE_MISSING,
                    isSpeaking = isSpeaking,
                    autoSpeak = settings.autoSpeak,
                    onListen = { ttsSpeaker.speak(spokenText, language) },
                    onStopSpeaking = { ttsSpeaker.stop() },
                    onInstallVoice = { TtsSpeaker.startVoiceInstall(context) },
                    onSave = { triageViewModel.save() },
                    onSaved = { navController.popBackStack(Routes.HOME, inclusive = false) },
                    onBack = { navController.popBackStack() }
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
                    navController.navigate(Routes.RISK)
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
            val context = LocalContext.current
            SettingsScreen(
                settings = settings,
                onLanguageChange = settingsViewModel::setLanguage,
                onVoiceSpeedChange = { speed ->
                    settingsViewModel.setVoiceSpeed(speed)
                    ttsSpeaker.setSpeechRate(speed)
                },
                onAmbulanceNumberChange = settingsViewModel::setAmbulanceNumber,
                onAutoSpeakChange = settingsViewModel::setAutoSpeak,
                onTestVoice = {
                    ttsSpeaker.speak(context.getString(R.string.test_voice_sample), language)
                },
                onBack = { navController.popBackStack() },
                onDebugLongPress = if (BuildConfig.DEBUG) {
                    { navController.navigate(Routes.DEBUG_STT) }
                } else {
                    null
                },
                onOpenWhisperTest = if (BuildConfig.DEBUG) {
                    { navController.navigate(Routes.DEBUG_WHISPER) }
                } else {
                    null
                }
            )
        }
    }
}
