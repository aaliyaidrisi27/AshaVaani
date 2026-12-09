package com.example.ashavaani.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.ui.LocalAppLanguage
import com.example.ashavaani.ui.theme.BrandBackground
import com.example.ashavaani.ui.theme.Dimens

/** Common frame: brand top bar, 16 dp side padding, 16 dp top gap, safe bottom. */
@Composable
fun ScreenScaffold(
    @StringRes titleRes: Int? = null,
    showBack: Boolean = false,
    showLangSwitch: Boolean = false,
    language: AppLanguage = LocalAppLanguage.current,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onBack: () -> Unit = {},
    contentModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BrandBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AppTopBar(
                titleRes = titleRes,
                showBack = showBack,
                showLangSwitch = showLangSwitch,
                language = language,
                onBack = onBack,
                onLanguageChange = onLanguageChange
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .then(contentModifier)
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(top = Dimens.BlockGap)
        ) {
            content()
        }
    }
}
