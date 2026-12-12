package com.example.ashavaani.ui.screens

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.data.AppSettings
import com.example.ashavaani.data.SettingsRepository
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.ui.components.InfoCard
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.labelRes
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandPrimaryContainer
import com.example.ashavaani.ui.theme.Dimens
import java.util.Locale

/** Screen 11: language, voice speed, ambulance number, about. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onVoiceSpeedChange: (Float) -> Unit,
    onAmbulanceNumberChange: (String) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onBack: () -> Unit,
    /** Debug builds only: long-press the version line to open the STT override screen. */
    onDebugLongPress: (() -> Unit)? = null,
    /** Debug builds only: visible row at the bottom that opens the Whisper JNI smoke test. */
    onOpenWhisperTest: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName.orEmpty()
        }.getOrDefault("")
    }

    ScreenScaffold(
        titleRes = R.string.settings,
        showBack = true,
        onBack = onBack,
        contentModifier = Modifier.verticalScroll(rememberScrollState())
    ) {
        InfoCard {
            Text(
                text = stringResource(R.string.language),
                style = AppText.sectionTitle,
                color = BrandOnBackground
            )
            AppLanguage.entries.forEach { language ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.TouchTarget)
                        .clickable { onLanguageChange(language) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = language == settings.language,
                        onClick = { onLanguageChange(language) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = BrandPrimary,
                            unselectedColor = BrandOnBackground
                        )
                    )
                    Text(
                        text = stringResource(language.labelRes),
                        style = AppText.body,
                        color = BrandOnBackground
                    )
                }
            }
        }

        Spacer(Modifier.height(Dimens.BlockGap))
        InfoCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.voice_speed),
                    style = AppText.sectionTitle,
                    color = BrandOnBackground
                )
                Text(
                    text = String.format(Locale.US, "%.1fx", settings.voiceSpeed),
                    style = AppText.listItem,
                    color = BrandOnBackground
                )
            }
            Slider(
                value = settings.voiceSpeed,
                onValueChange = onVoiceSpeedChange,
                valueRange = SettingsRepository.MIN_VOICE_SPEED..SettingsRepository.MAX_VOICE_SPEED,
                colors = SliderDefaults.colors(
                    thumbColor = BrandPrimary,
                    activeTrackColor = BrandPrimary,
                    inactiveTrackColor = BrandPrimaryContainer
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.auto_speak),
                    style = AppText.body,
                    color = BrandOnBackground
                )
                Switch(
                    checked = settings.autoSpeak,
                    onCheckedChange = onAutoSpeakChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BrandPrimary,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = BrandPrimaryContainer
                    )
                )
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                labelRes = R.string.test_voice,
                onClick = onTestVoice,
                iconPainter = painterResource(R.drawable.ic_volume_up),
                minor = true
            )
        }

        Spacer(Modifier.height(Dimens.BlockGap))
        InfoCard {
            OutlinedTextField(
                value = settings.ambulanceNumber,
                onValueChange = onAmbulanceNumberChange,
                label = { Text(stringResource(R.string.ambulance_number)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = BrandOnBackground,
                    unfocusedTextColor = BrandOnBackground,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = BrandPrimary,
                    unfocusedBorderColor = BrandPrimary,
                    cursorColor = BrandPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.ambulance_note),
                style = AppText.label,
                color = BrandOnBackground.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(Dimens.BlockGap))
        InfoCard {
            Text(
                text = stringResource(R.string.about),
                style = AppText.sectionTitle,
                color = BrandOnBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.disclaimer),
                style = AppText.listItem,
                color = BrandOnBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${stringResource(R.string.version)} $versionName",
                style = AppText.label,
                color = BrandOnBackground.copy(alpha = 0.7f),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .then(
                        if (onDebugLongPress != null) {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures(onLongPress = { onDebugLongPress() })
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }
        if (onOpenWhisperTest != null) {
            Spacer(Modifier.height(Dimens.BlockGap))
            InfoCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.TouchTarget)
                        .clickable(onClick = onOpenWhisperTest),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Whisper test (debug) >",
                        style = AppText.listItem,
                        color = BrandPrimary
                    )
                }
            }
        }
        Spacer(Modifier.height(Dimens.BlockGap))
    }
}
