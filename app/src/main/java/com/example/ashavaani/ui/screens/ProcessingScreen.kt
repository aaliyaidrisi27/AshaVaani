package com.example.ashavaani.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.ashavaani.domain.TriageResult
import com.example.ashavaani.ui.LocalAppLanguage
import com.example.ashavaani.ui.englishString
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandBackground
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import kotlinx.coroutines.delay

/**
 * Screen 10: brief progress screen, shown even on the instant keyword path.
 * Back cancels; nothing is saved from here.
 */
@Composable
fun ProcessingScreen(
    analyze: suspend () -> TriageResult,
    onResult: (TriageResult) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                modifier = Modifier.size(72.dp),
                color = BrandPrimary,
                strokeWidth = 6.dp
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.processing),
                style = AppText.title,
                color = BrandOnBackground,
                textAlign = TextAlign.Center
            )
            if (LocalAppLanguage.current != AppLanguage.EN) {
                Text(
                    text = englishString(R.string.processing_subtitle),
                    style = AppText.buttonSubtitle,
                    color = BrandOnBackground.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(450)
        onResult(analyze())
    }
}
