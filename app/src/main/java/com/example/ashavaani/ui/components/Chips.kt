package com.example.ashavaani.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ashavaani.domain.RiskLevel
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimaryContainer
import com.example.ashavaani.ui.theme.Dimens
import com.example.ashavaani.ui.theme.RiskGreen

/** 40 dp sign chip; [outlined] is the GREEN "No danger signs" style. */
@Composable
fun SignChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    outlined: Boolean = false
) {
    val shape = RoundedCornerShape(Dimens.RadiusChip)
    val contentColor = if (outlined) RiskGreen else BrandOnBackground
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .then(if (outlined) Modifier.border(1.5.dp, RiskGreen, shape) else Modifier)
            .background(if (outlined) Color.Transparent else BrandPrimaryContainer, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, style = AppText.chip, color = contentColor)
    }
}

/** Compact 32 dp risk badge: level color + icon + word. */
@Composable
fun RiskChip(level: RiskLevel, modifier: Modifier = Modifier) {
    val style = riskStyle(level)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 32.dp)
            .background(style.color, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = style.contentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(style.wordRes),
            style = AppText.riskChip,
            color = style.contentColor
        )
    }
}
