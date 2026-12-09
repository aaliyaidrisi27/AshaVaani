package com.example.ashavaani.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.ui.LocalAppLanguage
import com.example.ashavaani.ui.labelRes
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.Dimens

/**
 * 56 dp bar on brand primary with white bold title. Extends under the status bar
 * so edge-to-edge looks right.
 */
@Composable
fun AppTopBar(
    @StringRes titleRes: Int? = null,
    showBack: Boolean = false,
    showLangSwitch: Boolean = false,
    language: AppLanguage = LocalAppLanguage.current,
    onBack: () -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BrandPrimary)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.TopBarHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBack) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            if (titleRes != null) {
                Text(
                    text = stringResource(titleRes),
                    style = AppText.topBarTitle,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (showLangSwitch) {
                LanguageSwitch(selected = language, onSelect = onLanguageChange)
            }
        }
    }
}

@Composable
private fun LanguageSwitch(selected: AppLanguage, onSelect: (AppLanguage) -> Unit) {
    val pill = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(pill)
            .border(1.dp, Color.White.copy(alpha = 0.8f), pill)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLanguage.entries.forEach { language ->
            val isSelected = language == selected
            Box(
                modifier = Modifier
                    .clip(pill)
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .clickable { onSelect(language) }
                    .padding(horizontal = 9.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(language.labelRes),
                    style = AppText.label,
                    color = if (isSelected) BrandOnBackground else Color.White
                )
            }
        }
    }
}
