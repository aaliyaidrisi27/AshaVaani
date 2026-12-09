package com.example.ashavaani.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ashavaani.ui.secondaryLabel
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandPrimaryContainer
import com.example.ashavaani.ui.theme.Dimens

/** 72 dp (or 56 for minor actions), brand primary, white bold 22sp. */
@Composable
fun PrimaryButton(
    labelRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(Dimens.RadiusButton)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandPrimary,
            contentColor = Color.White,
            // Disabled: one flat blush shape, maroon content at 50%, never an inner rectangle.
            disabledContainerColor = BrandPrimaryContainer,
            disabledContentColor = BrandOnBackground.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            // Two-line labels (mr/hi title + English subtitle) may grow past 72dp.
            .heightIn(min = Dimens.MainButtonHeight)
            .then(if (enabled) Modifier.shadow(2.dp, shape) else Modifier)
    ) {
        ButtonLabel(labelRes = labelRes, icon = icon, iconPainter = iconPainter)
    }
}

/** Secondary action, blush background with maroon text. */
@Composable
fun SecondaryButton(
    labelRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    enabled: Boolean = true,
    minor: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.RadiusButton),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandPrimaryContainer,
            contentColor = BrandOnBackground,
            disabledContainerColor = BrandPrimaryContainer,
            disabledContentColor = BrandOnBackground.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (minor) Dimens.MinorButtonHeight else Dimens.MainButtonHeight)
    ) {
        ButtonLabel(labelRes = labelRes, icon = icon, iconPainter = iconPainter)
    }
}

@Composable
private fun ButtonLabel(labelRes: Int, icon: ImageVector?, iconPainter: Painter?) {
    val subtitle = secondaryLabel(labelRes)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
            } else if (iconPainter != null) {
                Icon(
                    painter = iconPainter,
                    contentDescription = null,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = stringResource(labelRes),
                style = AppText.button,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = AppText.buttonSubtitle,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
