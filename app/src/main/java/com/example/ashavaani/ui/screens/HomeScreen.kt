package com.example.ashavaani.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.ui.components.DisclaimerFooter
import com.example.ashavaani.ui.components.MicButton
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.secondaryLabel
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandPrimaryContainer

/** Screen 1: big mic button, type-instead, log and settings shortcuts. */
@Composable
fun HomeScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onSpeak: () -> Unit,
    onTypeInstead: () -> Unit,
    onChecklist: () -> Unit,
    onCaseLog: () -> Unit,
    onSettings: () -> Unit
) {
    ScreenScaffold(
        titleRes = R.string.app_name,
        showLangSwitch = true,
        language = language,
        onLanguageChange = onLanguageChange,
        contentModifier = Modifier.verticalScroll(rememberScrollState())
    ) {
        HomeIllustration(Modifier.fillMaxWidth().height(120.dp))

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            MicButton(onClick = onSpeak)
        }

        Text(
            text = stringResource(R.string.speak),
            style = AppText.title,
            color = BrandOnBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        val speakSubtitle = secondaryLabel(R.string.speak)
        if (speakSubtitle != null) {
            Text(
                text = speakSubtitle,
                style = AppText.buttonSubtitle,
                color = BrandOnBackground.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(16.dp))
        SecondaryButton(
            labelRes = R.string.type_instead,
            onClick = onTypeInstead,
            minor = true
        )
        Spacer(Modifier.height(12.dp))
        SecondaryButton(
            labelRes = R.string.select_signs,
            onClick = onChecklist
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(
                labelRes = R.string.case_log,
                onClick = onCaseLog,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                labelRes = R.string.settings,
                onClick = onSettings,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        DisclaimerFooter()
    }
}

/** Simple vector placeholder: health worker and pregnant woman. */
@Composable
private fun HomeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val ground = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        drawRoundRect(
            color = BrandPrimaryContainer.copy(alpha = 0.45f),
            topLeft = Offset(w * 0.12f, h * 0.93f),
            size = Size(w * 0.76f, h * 0.05f),
            cornerRadius = ground
        )

        // Health worker (left), with a bag.
        drawCircle(BrandOnBackground, radius = h * 0.10f, center = Offset(w * 0.33f, h * 0.26f))
        drawRoundRect(
            color = BrandPrimary,
            topLeft = Offset(w * 0.27f, h * 0.38f),
            size = Size(w * 0.12f, h * 0.48f),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
        )
        drawRoundRect(
            color = BrandOnBackground.copy(alpha = 0.15f),
            topLeft = Offset(w * 0.185f, h * 0.55f),
            size = Size(w * 0.07f, h * 0.16f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )

        // Pregnant woman (right).
        drawCircle(BrandOnBackground, radius = h * 0.10f, center = Offset(w * 0.66f, h * 0.26f))
        drawRoundRect(
            color = BrandPrimaryContainer,
            topLeft = Offset(w * 0.575f, h * 0.38f),
            size = Size(w * 0.17f, h * 0.48f),
            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
        )
        drawCircle(BrandPrimary, radius = h * 0.065f, center = Offset(w * 0.66f, h * 0.60f))
    }
}
