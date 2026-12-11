package com.example.ashavaani.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandPrimaryContainer
import com.example.ashavaani.ui.theme.Dimens

/**
 * 200 dp mic button with two blush halo rings (+24 dp each).
 * [listening] is now used by the Stage 3 Listening screen; the v2 restyle changes sizes.
 */
@Composable
fun MicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    listening: Boolean = false
) {
    Box(modifier = modifier.size(272.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f
            drawCircle(
                color = BrandPrimaryContainer.copy(alpha = 0.20f),
                radius = maxRadius,
                center = center
            )
            drawCircle(
                color = BrandPrimaryContainer.copy(alpha = 0.40f),
                radius = maxRadius - 24.dp.toPx(),
                center = center
            )
        }
        Box(
            modifier = Modifier
                .size(Dimens.MicSize)
                .clip(CircleShape)
                .background(if (listening) BrandPrimary.copy(alpha = 0.9f) else BrandPrimary)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_mic),
                contentDescription = stringResource(R.string.speak),
                tint = Color.White,
                modifier = Modifier.size(80.dp)
            )
        }
    }
}
