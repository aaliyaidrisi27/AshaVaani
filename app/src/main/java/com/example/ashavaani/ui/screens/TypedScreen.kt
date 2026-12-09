package com.example.ashavaani.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.ui.components.DisclaimerFooter
import com.example.ashavaani.ui.components.PrimaryButton
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.labelRes
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandPrimaryContainer
import com.example.ashavaani.ui.theme.Dimens

/** Screen 9: typed input with an explicit extraction language. */
@Composable
fun TypedScreen(
    initialLanguage: AppLanguage,
    initialText: String = "",
    onCheck: (String, AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    var extractionLanguage by rememberSaveable { mutableStateOf(initialLanguage) }

    ScreenScaffold(
        showBack = true,
        onBack = onBack,
        contentModifier = Modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        Text(
            text = stringResource(R.string.type_title),
            style = AppText.title,
            color = BrandOnBackground
        )

        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Dimens.RadiusCard))
                .background(Color.White)
                .border(2.dp, BrandPrimary, RoundedCornerShape(Dimens.RadiusCard))
                .padding(Dimens.BlockGap)
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = AppText.body.copy(color = BrandOnBackground),
                cursorBrush = SolidColor(BrandPrimary),
                minLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.language),
            style = AppText.label,
            color = BrandOnBackground.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { language ->
                val selected = language == extractionLanguage
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Dimens.RadiusChip))
                        .background(if (selected) BrandPrimary else BrandPrimaryContainer)
                        .clickable { extractionLanguage = language }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(language.labelRes),
                        style = AppText.chip,
                        color = if (selected) Color.White else BrandOnBackground
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            labelRes = R.string.check,
            onClick = { if (text.isNotBlank()) onCheck(text.trim(), extractionLanguage) },
            enabled = text.isNotBlank()
        )
        Spacer(Modifier.height(8.dp))
        DisclaimerFooter()
    }
}
