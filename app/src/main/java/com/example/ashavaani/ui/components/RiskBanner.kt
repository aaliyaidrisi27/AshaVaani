package com.example.ashavaani.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.domain.RiskLevel
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.Dimens
import com.example.ashavaani.ui.theme.RiskGreen
import com.example.ashavaani.ui.theme.RiskRed
import com.example.ashavaani.ui.theme.RiskYellow
import com.example.ashavaani.ui.theme.RiskYellowText

/** Color + icon + word, fixed per level (docs/DESIGN.md). */
data class RiskStyle(
    val color: Color,
    val contentColor: Color,
    val icon: ImageVector,
    @StringRes val wordRes: Int
)

fun riskStyle(level: RiskLevel): RiskStyle = when (level) {
    RiskLevel.RED -> RiskStyle(RiskRed, Color.White, Icons.Filled.Warning, R.string.risk_red)
    RiskLevel.YELLOW -> RiskStyle(RiskYellow, RiskYellowText, Icons.Filled.Warning, R.string.risk_yellow)
    RiskLevel.GREEN -> RiskStyle(RiskGreen, Color.White, Icons.Filled.Check, R.string.risk_green)
}

/** Full-width 80 dp banner: colored icon in a white circle + 32sp bold word. */
@Composable
fun RiskBanner(level: RiskLevel, modifier: Modifier = Modifier) {
    val style = riskStyle(level)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.RiskBannerHeight)
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(style.color)
            .padding(horizontal = Dimens.ScreenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.color,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(style.wordRes),
            style = AppText.riskWord,
            color = style.contentColor
        )
    }
}
