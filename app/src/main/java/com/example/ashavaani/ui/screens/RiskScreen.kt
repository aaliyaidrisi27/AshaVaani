package com.example.ashavaani.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.domain.RiskLevel
import com.example.ashavaani.domain.TriageResult
import com.example.ashavaani.ui.actionTextRes
import com.example.ashavaani.ui.components.AppTopBar
import com.example.ashavaani.ui.components.DisclaimerFooter
import com.example.ashavaani.ui.components.InfoCard
import com.example.ashavaani.ui.components.PrimaryButton
import com.example.ashavaani.ui.components.RiskBanner
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.components.SignChip
import com.example.ashavaani.ui.components.riskStyle
import com.example.ashavaani.ui.signNameRes
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandBackground
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.Dimens
import kotlinx.coroutines.launch

/**
 * Screens 9-11: risk banner + matched signs + action from the rules JSON, read aloud by the
 * system TTS engine. The `referral` button is deferred to its own screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RiskScreen(
    result: TriageResult.Risk,
    voiceMissing: Boolean,
    isSpeaking: Boolean,
    autoSpeak: Boolean,
    onListen: () -> Unit,
    onStopSpeaking: () -> Unit,
    onInstallVoice: () -> Unit,
    onSave: suspend () -> Unit,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    // Speak once on open when the setting is on; stop when leaving the screen.
    LaunchedEffect(result, autoSpeak) {
        if (autoSpeak) onListen()
    }
    DisposableEffect(Unit) {
        onDispose { onStopSpeaking() }
    }
    val headingRes = when (result.level) {
        RiskLevel.RED -> R.string.danger_signs_found
        RiskLevel.YELLOW -> R.string.warning_signs_found
        RiskLevel.GREEN -> R.string.check_result
    }
    // GREEN has no actionKey in the rules JSON; use the "refer if worried" line, not risk_green.
    val actionRes = if (result.level == RiskLevel.GREEN) {
        R.string.refer_if_worried
    } else {
        actionTextRes(result.actionKey) ?: riskStyle(result.level).wordRes
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandBackground)
            .navigationBarsPadding()
    ) {
        AppTopBar(titleRes = R.string.result, showBack = true, onBack = onBack)
        RiskBanner(level = result.level)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.ScreenPadding)
        ) {
            InfoCard {
                Text(
                    text = stringResource(headingRes),
                    style = AppText.sectionTitle,
                    color = BrandOnBackground
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (result.level == RiskLevel.GREEN && result.matchedSigns.isEmpty()) {
                        SignChip(
                            text = stringResource(R.string.no_danger),
                            icon = Icons.Filled.Check,
                            outlined = true
                        )
                    }
                    result.matchedSigns.forEach { sign ->
                        val nameRes = signNameRes(sign.id)
                        if (nameRes != null) {
                            SignChip(text = stringResource(nameRes))
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = BrandOnBackground.copy(alpha = 0.2f)
                )
                Text(
                    text = stringResource(actionRes),
                    style = AppText.button,
                    color = BrandOnBackground
                )
            }

            if (voiceMissing) {
                Spacer(Modifier.height(Dimens.BlockGap))
                InfoCard {
                    Text(
                        text = stringResource(R.string.voice_missing),
                        style = AppText.body,
                        color = BrandOnBackground
                    )
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton(
                        labelRes = R.string.install_voice,
                        onClick = onInstallVoice,
                        minor = true
                    )
                }
            }
        }

        SecondaryButton(
            labelRes = R.string.listen_again,
            onClick = if (isSpeaking) onStopSpeaking else onListen,
            iconPainter = painterResource(R.drawable.ic_volume_up),
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding)
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            labelRes = R.string.save_finish,
            onClick = {
                if (!saving) {
                    saving = true
                    scope.launch {
                        onSave()
                        onSaved()
                    }
                }
            },
            enabled = !saving,
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding)
        )
        DisclaimerFooter(Modifier.padding(horizontal = Dimens.ScreenPadding))
    }
}
