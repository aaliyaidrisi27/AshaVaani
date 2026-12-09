package com.example.ashavaani.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.ui.components.DisclaimerFooter
import com.example.ashavaani.ui.components.InfoCard
import com.example.ashavaani.ui.components.PrimaryButton
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.secondaryLabel
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimaryContainer

/** Screen 7: "didn't catch that" prompt. Friendly, never a risk level, not saved. */
@Composable
fun RetryScreen(
    onSpeakAgain: () -> Unit,
    onNoDanger: () -> Unit,
    onBack: () -> Unit
) {
    ScreenScaffold(showBack = true, onBack = onBack) {
        Spacer(Modifier.weight(0.5f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            InfoCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(BrandPrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_mic),
                            contentDescription = null,
                            tint = BrandOnBackground,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.retry_msg),
                        style = AppText.button,
                        color = BrandOnBackground,
                        textAlign = TextAlign.Center
                    )
                    val subtitle = secondaryLabel(R.string.retry_msg)
                    if (subtitle != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = AppText.buttonSubtitle,
                            color = BrandOnBackground.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(labelRes = R.string.speak_again, onClick = onSpeakAgain)
        Spacer(Modifier.height(12.dp))
        SecondaryButton(labelRes = R.string.no_danger, onClick = onNoDanger)
        Spacer(Modifier.weight(1f))
        DisclaimerFooter(Modifier.padding(top = 8.dp))
    }
}
