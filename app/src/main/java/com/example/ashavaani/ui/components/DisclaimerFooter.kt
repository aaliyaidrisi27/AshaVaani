package com.example.ashavaani.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground

/** Footer on all main screens: 14sp, centered, maroon at 70% alpha. */
@Composable
fun DisclaimerFooter(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.disclaimer),
        style = AppText.footer,
        color = BrandOnBackground.copy(alpha = 0.7f),
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    )
}
