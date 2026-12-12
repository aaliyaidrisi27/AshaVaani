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
import com.example.ashavaani.speech.whisper.WhisperModelKind
import com.example.ashavaani.speech.whisper.WhisperModelState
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
 * Debug-only whisper.cpp screen (Stage 3b-1 WAV smoke test, Stage 3b-2 model validation +
 * microphone recording). Labels are intentionally hardcoded like DebugSttScreen so release
 * builds get no new strings. The release STT path (SttController) is untouched.
 */
@Composable
fun DebugWhisperScreen(
    state: WhisperDebugState,
    onRefresh: () -> Unit,
    onSelectModel: (WhisperModelKind) -> Unit,
    onSelectWav: (String) -> Unit,
    onLanguage: (String) -> Unit,
    onThreads: (Int) -> Unit,
    onRecord: () -> Unit,
    onStopRecording: () -> Unit,
    onRun: () -> Unit,
    onBack: () -> Unit
) {
    val modelReady = state.modelState is WhisperModelState.Ready
    val canRecord = !state.running && !state.recording && state.jniLoaded && modelReady
    val canRunWav = canRecord && state.selectedWav != null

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
            Text(
                text = "Model (size + SHA-256 checked before load)",
                style = AppText.sectionTitle,
                color = BrandOnBackground
            )
            WhisperModelKind.entries.forEach { kind ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.TouchTarget)
                        .clickable { onSelectModel(kind) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = kind == state.modelKind,
                        onClick = { onSelectModel(kind) },
                        colors = androidx.compose.material3.RadioButtonDefaults.colors(
                            selectedColor = BrandPrimary,
                            unselectedColor = BrandOnBackground
                        )
                    )
                    Column {
                        Text(
                            text = kind.spec.fileName,
                            style = AppText.listItem,
                            color = BrandOnBackground
                        )
                        Text(
                            text = "expected ${formatBytes(kind.spec.sizeBytes)}",
                            style = AppText.label,
                            color = BrandOnBackground.copy(alpha = 0.7f)
                        )
                    }
                }
            }
            DebugLine(
                "State",
                when {
                    state.checkingModel -> "Checking size and checksum..."
                    else -> modelStateLabel(state.modelState)
                }
            )
            state.modelSizeBytes?.let { DebugLine("File size", formatBytes(it)) }
            DebugLine("Path", state.modelPath)
            if (!state.jniLoaded) {
                DebugLine("JNI library", "NOT available on this ABI")
            }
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
                text = "Microphone (16 kHz mono, max 30 s)",
                style = AppText.sectionTitle,
                color = BrandOnBackground
            )
            Text(
                text = "Records in memory, checks for silence, then transcribes with the selected " +
                    "language and threads. RECORD_AUDIO is required.",
                style = AppText.label,
                color = BrandOnBackground.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = if (state.recording) onStopRecording else onRecord,
                enabled = if (state.recording) true else canRecord,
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
                Text(
                    text = if (state.recording) "Stop and transcribe" else "Record",
                    style = AppText.button
                )
            }
            if (state.recording) {
                Text(
                    text = "Recording... tap Stop and transcribe when done (auto-stops at 30 s).",
                    style = AppText.label,
                    color = BrandOnBackground.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 8.dp)
                )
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
            enabled = canRunWav,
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
                text = if (state.running) "Transcribing..." else "Run Whisper on WAV",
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
                state.source?.let { DebugLine("Source", it) }
                state.recordMs?.let { DebugLine("Recording", formatMillis(it)) }
                state.audioMs?.let { DebugLine("Audio", formatMillis(it)) }
                state.loadMs?.let { DebugLine("Model load", "$it ms") }
                state.transcribeMs?.let { DebugLine("Transcribe", "$it ms") }
                state.totalMs?.let { DebugLine("Total elapsed", "$it ms") }
                state.audioMs?.let { audioMs ->
                    state.transcribeMs?.let { transcribeMs ->
                        if (audioMs > 0) {
                            DebugLine(
                                "Real-time factor",
                                String.format(
                                    Locale.US,
                                    "%.2fx",
                                    transcribeMs.toDouble() / audioMs
                                )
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

/** Debug label for one model validation state. */
internal fun modelStateLabel(state: WhisperModelState): String = when (state) {
    WhisperModelState.Missing -> "Missing (file not found)"
    is WhisperModelState.Invalid -> "Invalid: ${state.reason}"
    is WhisperModelState.Ready -> "Ready (size + SHA-256 verified)"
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

private fun formatMillis(ms: Long): String =
    String.format(Locale.US, "%.2f s", ms / 1000.0)

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MiB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KiB", bytes / 1024.0)
    else -> "$bytes B"
}
