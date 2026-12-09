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

/** Which retry card screen 7 should show. Never a risk level; nothing is saved. */
enum class RetryVariant {
    /** Empty or unintelligible text: the original "didn't catch that" prompt. */
    UNINTELLIGIBLE,

    /** Text was understood but no danger sign keyword matched. */
    NO_SIGN_FOUND
}

/**
 * Screen 7: two variants.
 * - [RetryVariant.UNINTELLIGIBLE]: "Didn't catch that" card, speak again.
 * - [RetryVariant.NO_SIGN_FOUND]: "No danger sign found in this text" card with
 *   "Edit text" (pre-filled typed screen) and the explicit "No danger signs" path.
 */
@Composable
fun RetryScreen(
    variant: RetryVariant,
    onSpeakAgain: () -> Unit,
    onEditText: () -> Unit,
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
                    when (variant) {
                        RetryVariant.UNINTELLIGIBLE -> {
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

                        RetryVariant.NO_SIGN_FOUND -> {
                            Text(
                                text = stringResource(R.string.no_sign_found),
                                style = AppText.button,
                                color = BrandOnBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.add_detail_hint),
                                style = AppText.buttonSubtitle,
                                color = BrandOnBackground.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        when (variant) {
            RetryVariant.UNINTELLIGIBLE ->
                PrimaryButton(labelRes = R.string.speak_again, onClick = onSpeakAgain)

            RetryVariant.NO_SIGN_FOUND ->
                PrimaryButton(labelRes = R.string.edit_text, onClick = onEditText)
        }
        Spacer(Modifier.height(12.dp))
        SecondaryButton(labelRes = R.string.no_danger, onClick = onNoDanger)
        Spacer(Modifier.weight(1f))
        DisclaimerFooter(Modifier.padding(top = 8.dp))
    }
}
