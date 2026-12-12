package com.example.ashavaani.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.whisper.WhisperProblem
import com.example.ashavaani.ui.components.DisclaimerFooter
import com.example.ashavaani.ui.components.InfoCard
import com.example.ashavaani.ui.components.MicButton
import com.example.ashavaani.ui.components.PrimaryButton
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.listening.ListeningPhase
import com.example.ashavaani.ui.listening.ListeningUiState
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandSurface
import com.example.ashavaani.ui.theme.Dimens

/**
 * Screen 2: listening. Stage 3 keeps the Stage 1 visual language; the v2 mascot/waveform
 * restyle is a later stage. Back cancels recognition (handled by the caller's DisposableEffect).
 */
@Composable
fun ListeningScreen(
    state: ListeningUiState,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onTryHindi: () -> Unit,
    onTypeInstead: () -> Unit,
    onVoiceSettings: () -> Unit,
    onFinal: (String) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(state.phase, state.transcript) {
        if (state.phase == ListeningPhase.FINAL && state.transcript.isNotBlank()) {
            onFinal(state.transcript)
        }
    }

    ScreenScaffold(
        titleRes = R.string.listening,
        showBack = true,
        onBack = onBack
    ) {
        state.engineName?.let {
            Text(
                text = it,
                style = AppText.label,
                color = BrandOnBackground.copy(alpha = 0.6f)
            )
        }

        if (state.phase == ListeningPhase.LISTENING) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                MicButton(onClick = onStop, listening = true)
            }
            Text(
                text = stringResource(R.string.listening_tap_to_stop),
                style = AppText.title,
                color = BrandOnBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(Dimens.BlockGap))
            TranscriptBox(state.transcript)
            Spacer(Modifier.height(Dimens.BlockGap))
            PrimaryButton(labelRes = R.string.stop, onClick = onStop)
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                labelRes = R.string.type_instead,
                onClick = onTypeInstead,
                minor = true
            )
        } else if (state.phase == ListeningPhase.TRANSCRIBING) {
            // Batch engines (Whisper): the audio is recorded, the text is not ready yet.
            InfoCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = BrandPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.working_on_it),
                        style = AppText.body,
                        color = BrandOnBackground
                    )
                }
            }
        } else if (state.phase == ListeningPhase.FINAL) {
            TranscriptBox(state.transcript)
        } else {
            if (state.phase == ListeningPhase.NO_SPEECH) {
                InfoCard {
                    Text(
                        text = stringResource(R.string.retry_msg),
                        style = AppText.body,
                        color = BrandOnBackground
                    )
                }
            } else {
                val messageRes = when {
                    state.phase != ListeningPhase.UNAVAILABLE -> R.string.voice_error
                    state.modelProblem == WhisperProblem.MISSING ->
                        R.string.whisper_model_missing
                    state.modelProblem == WhisperProblem.INVALID ->
                        R.string.whisper_model_invalid
                    else -> R.string.voice_unavailable
                }
                InfoCard {
                    Text(
                        text = stringResource(messageRes),
                        style = AppText.body,
                        color = BrandOnBackground
                    )
                    if (state.phase == ListeningPhase.UNAVAILABLE) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.voice_unavailable_hint),
                            style = AppText.listItem,
                            color = BrandOnBackground.copy(alpha = 0.8f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(Dimens.BlockGap))
            if (state.phase == ListeningPhase.NO_SPEECH || state.phase == ListeningPhase.ERROR) {
                PrimaryButton(labelRes = R.string.try_again, onClick = onRetry)
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    labelRes = R.string.type_instead,
                    onClick = onTypeInstead,
                    minor = true
                )
            } else {
                PrimaryButton(labelRes = R.string.type_instead, onClick = onTypeInstead)
                if (state.languageUnavailable && state.language != AppLanguage.HI) {
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton(
                        labelRes = R.string.try_hindi,
                        onClick = onTryHindi,
                        minor = true
                    )
                }
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    labelRes = R.string.voice_input_settings,
                    onClick = onVoiceSettings,
                    minor = true
                )
            }
        }

        Spacer(Modifier.height(Dimens.BlockGap))
        DisclaimerFooter()
    }
}

@Composable
private fun TranscriptBox(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .background(BrandSurface, RoundedCornerShape(Dimens.RadiusCard))
            .padding(Dimens.BlockGap)
    ) {
        Text(
            text = text,
            style = AppText.body,
            color = BrandOnBackground
        )
    }
}
