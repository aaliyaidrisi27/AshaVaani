package com.example.ashavaani.ui.nav

import android.content.Context
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ashavaani.AppContainer
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.ui.ProvideAppLanguage
import com.example.ashavaani.ui.listening.ListeningViewModel
import com.example.ashavaani.ui.log.LogViewModel
import com.example.ashavaani.ui.settings.SettingsViewModel
import com.example.ashavaani.ui.theme.ASHAVaaniTheme
import com.example.ashavaani.ui.triage.TriageViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Stage 3 back-stack contract (docs/DECISIONS.md):
 * Result Back -> Confirm, Checklist result Back -> Checklist, Confirm Back -> entry screen,
 * Listening Back cancels and returns Home.
 */
@RunWith(AndroidJUnit4::class)
class BackStackTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var container: AppContainer
    private lateinit var navController: TestNavHostController
    private lateinit var triage: TriageViewModel
    private lateinit var listening: ListeningViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        container = AppContainer(context)
        val settings = SettingsViewModel(container.settingsRepository).apply {
            setLanguage(AppLanguage.EN)
        }
        triage = TriageViewModel(
            extractor = container.extractor,
            ruleEngine = container.ruleEngine,
            caseRepository = container.caseRepository,
            settingsRepository = container.settingsRepository
        )
        listening = ListeningViewModel(container.sttController)
        navController = TestNavHostController(context).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
        }
        compose.setContent {
            ProvideAppLanguage(AppLanguage.EN) {
                ASHAVaaniTheme {
                    AppNavHost(
                        triageViewModel = triage,
                        logViewModel = LogViewModel(container.caseRepository),
                        settingsViewModel = settings,
                        listeningViewModel = listening,
                        ttsSpeaker = container.ttsSpeaker,
                        sttController = container.sttController,
                        signs = container.signs,
                        navController = navController
                    )
                }
            }
        }
    }

    @After
    fun tearDown() {
        container.shutdown()
    }

    private fun route(): String? = navController.currentBackStackEntry?.destination?.route

    @Test
    fun resultBackReturnsToConfirmThenTyped() {
        compose.onNodeWithText("Type instead").performClick()
        compose.waitForRoute(Routes.TYPED)

        compose.onNode(hasSetTextAction()).performTextInput("heavy bleeding")
        compose.onNodeWithText("Check").performClick()
        compose.waitForRoute(Routes.CONFIRM)

        compose.onNodeWithText("Correct").performClick()
        compose.waitForRoute(Routes.RISK)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForRoute(Routes.CONFIRM)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForRoute(Routes.TYPED)
    }

    @Test
    fun checklistResultBackReturnsToChecklist() {
        compose.onNodeWithText("Select signs").performClick()
        compose.waitForRoute(Routes.CHECKLIST)

        compose.onNodeWithText("Heavy bleeding").performClick()
        compose.onNodeWithText("Check").performClick()
        compose.waitForRoute(Routes.RISK)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForRoute(Routes.CHECKLIST)
    }

    @Test
    fun listeningBackCancelsAndReturnsHome() {
        compose.runOnUiThread { navController.navigate(Routes.LISTENING) }
        compose.waitForRoute(Routes.LISTENING)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForRoute(Routes.HOME)
        assertEquals(Routes.HOME, route())
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.waitForRoute(
        expected: String
    ) {
        waitUntil(timeoutMillis = 10_000) { route() == expected }
    }
}
