package com.example.ashavaani.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ashavaani.AppContainer
import com.example.ashavaani.ui.log.LogViewModel
import com.example.ashavaani.ui.listening.ListeningViewModel
import com.example.ashavaani.ui.nav.AppNavHost
import com.example.ashavaani.ui.settings.SettingsViewModel
import com.example.ashavaani.ui.theme.ASHAVaaniTheme
import com.example.ashavaani.ui.triage.TriageViewModel

/** Activity-scoped view models + language provider around the whole graph. */
@Composable
fun AshaVaaniRoot(container: AppContainer) {
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { SettingsViewModel(container.settingsRepository) } }
    )
    val triageViewModel: TriageViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                TriageViewModel(
                    extractor = container.extractor,
                    ruleEngine = container.ruleEngine,
                    caseRepository = container.caseRepository,
                    settingsRepository = container.settingsRepository
                )
            }
        }
    )
    val logViewModel: LogViewModel = viewModel(
        factory = viewModelFactory { initializer { LogViewModel(container.caseRepository) } }
    )
    val listeningViewModel: ListeningViewModel = viewModel(
        factory = viewModelFactory {
            initializer { ListeningViewModel(container.sttController) }
        }
    )

    val settings by settingsViewModel.settings.collectAsState()

    ProvideAppLanguage(settings.language) {
        ASHAVaaniTheme {
            AppNavHost(
                triageViewModel = triageViewModel,
                logViewModel = logViewModel,
                settingsViewModel = settingsViewModel,
                listeningViewModel = listeningViewModel,
                ttsSpeaker = container.ttsSpeaker,
                sttController = container.sttController,
                signs = container.signs
            )
        }
    }
}
