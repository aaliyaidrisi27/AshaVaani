package com.example.ashavaani.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.ui.components.DisclaimerFooter
import com.example.ashavaani.ui.components.PrimaryButton
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.components.dashedBorder
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandSurface
import com.example.ashavaani.ui.theme.Dimens

/** Screen 3: confirm the transcript before running the rules. */
@Composable
fun ConfirmScreen(
    transcript: String,
    onTranscriptChange: (String) -> Unit,
    onCorrect: () -> Unit,
    onSpeakAgain: () -> Unit,
    onNoDanger: () -> Unit,
    onBack: () -> Unit,
    /** Debug builds only: active STT engine name. */
    debugEngineName: String? = null
) {
    ScreenScaffold(
        showBack = true,
        onBack = onBack,
        contentModifier = Modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        debugEngineName?.let {
            Text(
                text = it,
                style = AppText.label,
                color = BrandOnBackground.copy(alpha = 0.6f)
            )
        }
        Text(
            text = stringResource(R.string.confirm_title),
            style = AppText.title,
            color = BrandOnBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrandSurface, RoundedCornerShape(Dimens.RadiusCard))
                .dashedBorder(BrandPrimary, 1.5.dp, Dimens.RadiusCard)
                .padding(Dimens.BlockGap)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.you_said),
                    style = AppText.label,
                    color = BrandOnBackground.copy(alpha = 0.7f)
                )
                BasicTextField(
                    value = transcript,
                    onValueChange = onTranscriptChange,
                    textStyle = AppText.body.copy(color = BrandOnBackground),
                    cursorBrush = SolidColor(BrandPrimary),
                    minLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
                Text(
                    text = stringResource(R.string.tap_to_edit),
                    style = AppText.label,
                    color = BrandOnBackground.copy(alpha = 0.6f)
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton(labelRes = R.string.correct, onClick = onCorrect)
        Spacer(Modifier.height(12.dp))
        SecondaryButton(labelRes = R.string.speak_again, onClick = onSpeakAgain)
        Spacer(Modifier.height(12.dp))
        SecondaryButton(labelRes = R.string.no_danger, onClick = onNoDanger)
        Spacer(Modifier.height(8.dp))
        DisclaimerFooter()
    }
}
