package com.example.ashavaani.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ashavaani.ui.components.InfoCard
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandPrimaryContainer
import com.example.ashavaani.ui.theme.Dimens
import com.example.ashavaani.ui.whisper.WhisperDebugState
import com.example.ashavaani.ui.whisper.WhisperDebugViewModel
import java.util.Locale

/**
 * Debug-only on-device whisper.cpp smoke test (Stage 3b-1): load ggml-base-q5_1.bin from the
 * app's external files dir `models/`, transcribe a WAV from `test/`, show text + timings.
 * Labels are intentionally hardcoded like DebugSttScreen so release builds get no new strings.
 * The release STT path (SttController) is untouched.
 */
@Composable
fun DebugWhisperScreen(
    state: WhisperDebugState,
    onRefresh: () -> Unit,
    onSelectWav: (String) -> Unit,
    onLanguage: (String) -> Unit,
    onThreads: (Int) -> Unit,
    onRun: () -> Unit,
    onBack: () -> Unit
) {
    val canRun = !state.running && state.jniLoaded && state.modelPresent && state.selectedWav != null

    ScreenScaffold(
        showBack = true,
        onBack = onBack,
        contentModifier = Modifier.verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Debug: whisper.cpp (JNI)",
            style = AppText.title,
            color = BrandOnBackground
        )
        Spacer(Modifier.height(Dimens.BlockGap))

        InfoCard {
            DebugLine("JNI library", if (state.jniLoaded) "loaded (arm64)" else "NOT available on this ABI")
            DebugLine("Model", state.modelPath)
            DebugLine(
                "Model size",
                state.modelSizeBytes?.let { formatBytes(it) } ?: "missing"
            )
            DebugLine("WAV dir", state.wavDir)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onRefresh,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.RadiusButton),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandPrimaryContainer,
                    contentColor = BrandOnBackground
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Refresh files", style = AppText.listItem)
            }
        }

        Spacer(Modifier.height(Dimens.BlockGap))
        InfoCard {
            Text(
                text = "WAV files in test/",
                style = AppText.sectionTitle,
                color = BrandOnBackground
            )
            if (state.wavFiles.isEmpty()) {
                Text(
                    text = "No .wav files. Push one, e.g.\nadb push sample.wav " +
                        "/sdcard/Android/data/com.example.ashavaani/files/test/sample.wav",
                    style = AppText.listItem,
                    color = BrandOnBackground.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                state.wavFiles.forEach { name ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.TouchTarget)
                            .clickable { onSelectWav(name) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = name == state.selectedWav,
                            onClick = { onSelectWav(name) },
                            colors = androidx.compose.material3.RadioButtonDefaults.colors(
                                selectedColor = BrandPrimary,
                                unselectedColor = BrandOnBackground
                            )
                        )
                        Text(
                            text = name,
                            style = AppText.listItem,
                            color = BrandOnBackground
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(Dimens.BlockGap))
        InfoCard {
            Text(
                text = "Language (forced, no auto-detect)",
                style = AppText.sectionTitle,
                color = BrandOnBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("mr", "hi", "en").forEach { code ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.TouchTarget)
                            .clickable { onLanguage(code) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = code == state.language,
                            onClick = { onLanguage(code) },
                            colors = androidx.compose.material3.RadioButtonDefaults.colors(
                                selectedColor = BrandPrimary,
                                unselectedColor = BrandOnBackground
                            )
                        )
                        Text(text = code, style = AppText.body, color = BrandOnBackground)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Threads",
                    style = AppText.sectionTitle,
                    color = BrandOnBackground
                )
                Text(
                    text = state.threads.toString(),
                    style = AppText.listItem,
                    color = BrandOnBackground
                )
            }
            Slider(
                value = state.threads.toFloat(),
                onValueChange = { onThreads(it.toInt()) },
                valueRange = WhisperDebugViewModel.MIN_THREADS.toFloat()..
                    WhisperDebugViewModel.MAX_THREADS.toFloat(),
                steps = WhisperDebugViewModel.MAX_THREADS - WhisperDebugViewModel.MIN_THREADS - 1,
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = BrandPrimary,
                    activeTrackColor = BrandPrimary,
                    inactiveTrackColor = BrandPrimaryContainer
                )
            )
        }

        Spacer(Modifier.height(Dimens.BlockGap))
        Button(
            onClick = onRun,
            enabled = canRun,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.RadiusButton),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandPrimary,
                contentColor = Color.White,
                disabledContainerColor = BrandPrimaryContainer,
                disabledContentColor = BrandOnBackground.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MainButtonHeight)
        ) {
            if (state.running) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.size(8.dp))
            }
            Text(
                text = if (state.running) "Transcribing..." else "Run Whisper",
                style = AppText.button
            )
        }
        if (state.running) {
            Text(
                text = "Loads the model, transcribes, then frees the model.",
                style = AppText.label,
                color = BrandOnBackground.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        state.error?.let { error ->
            Spacer(Modifier.height(Dimens.BlockGap))
            InfoCard {
                Text(
                    text = "Error",
                    style = AppText.sectionTitle,
                    color = BrandOnBackground
                )
                Text(
                    text = error,
                    style = AppText.listItem,
                    color = BrandOnBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        state.text?.let { text ->
            Spacer(Modifier.height(Dimens.BlockGap))
            InfoCard {
                Text(
                    text = "Result",
                    style = AppText.sectionTitle,
                    color = BrandOnBackground
                )
                state.transcribeMs?.let {
                    DebugLine("Transcribe", "$it ms")
                }
                state.loadMs?.let {
                    DebugLine("Model load", "$it ms")
                }
                state.audioMs?.let {
                    DebugLine("Audio", "${it / 1000.0}s")
                    state.transcribeMs?.let { elapsed ->
                        if (it > 0) {
                            DebugLine(
                                "Real-time factor",
                                String.format(Locale.US, "%.2fx", elapsed.toDouble() / it)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = text,
                    style = AppText.body,
                    color = BrandOnBackground
                )
            }
        }

        Spacer(Modifier.height(Dimens.BlockGap))
    }
}

@Composable
private fun DebugLine(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = AppText.label,
            color = BrandOnBackground.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            style = AppText.listItem,
            color = BrandOnBackground
        )
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MiB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KiB", bytes / 1024.0)
    else -> "$bytes B"
}
