package com.example.ashavaani.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.speech.SttEngineKind
import com.example.ashavaani.ui.components.InfoCard
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.Dimens

/**
 * Debug-only engine override. Never reachable in release builds (the Settings entry point is
 * created only when BuildConfig.DEBUG) and its labels intentionally live here instead of
 * strings.xml so release builds get no new user-facing resources.
 */
@Composable
fun DebugSttScreen(
    selected: SttEngineKind,
    onSelect: (SttEngineKind) -> Unit,
    onOpenWhisper: () -> Unit,
    onBack: () -> Unit
) {
    var current by remember { mutableStateOf(selected) }

    ScreenScaffold(showBack = true, onBack = onBack) {
        Text(
            text = "Debug: speech engine",
            style = AppText.title,
            color = BrandOnBackground
        )
        Spacer(Modifier.height(Dimens.BlockGap))
        InfoCard {
            Text(
                text = "Release builds always use Auto. This screen exists only in debug builds.",
                style = AppText.listItem,
                color = BrandOnBackground
            )
        }
        Spacer(Modifier.height(Dimens.BlockGap))
        SttEngineKind.entries.forEach { kind ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.TouchTarget)
                    .clickable {
                        current = kind
                        onSelect(kind)
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = kind == current, onClick = {
                    current = kind
                    onSelect(kind)
                })
                Text(
                    text = kind.debugLabel,
                    style = AppText.body,
                    color = BrandOnBackground,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(Dimens.BlockGap))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.TouchTarget)
                .clickable(onClick = onOpenWhisper),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Whisper JNI smoke test (model + WAV) >",
                style = AppText.listItem,
                color = BrandOnBackground
            )
        }
    }
}

private val SttEngineKind.debugLabel: String
    get() = when (this) {
        SttEngineKind.AUTO -> "Auto (default)"
        SttEngineKind.WHISPER -> "Whisper (Stage 3b bridge, debug test only)"
        SttEngineKind.SPEECH_RECOGNIZER -> "SpeechRecognizer"
    }
