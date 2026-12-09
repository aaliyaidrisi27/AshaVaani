package com.example.ashavaani.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.domain.SavedCase
import com.example.ashavaani.ui.components.CaseCard
import com.example.ashavaani.ui.components.DisclaimerFooter
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.components.dashedBorder
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.Dimens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Screen 8: newest-first local case log (Room). */
@Composable
fun LogScreen(
    cases: List<SavedCase>,
    language: AppLanguage,
    onBack: () -> Unit,
    onHome: () -> Unit
) {
    ScreenScaffold(
        titleRes = R.string.case_log,
        showBack = true,
        onBack = onBack
    ) {
        if (cases.isEmpty()) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .dashedBorder(BrandPrimary, 1.5.dp, Dimens.RadiusCard)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.List,
                        contentDescription = null,
                        tint = BrandPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.log_empty),
                        style = AppText.body,
                        color = BrandOnBackground,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cases, key = { it.id }) { case ->
                    CaseCard(
                        date = formatDate(case.createdAt, language),
                        level = case.riskLevel,
                        summary = case.transcript
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SecondaryButton(labelRes = R.string.home, onClick = onHome)
        DisclaimerFooter()
    }
}

private fun formatDate(epochMs: Long, language: AppLanguage): String {
    val locale = Locale.forLanguageTag(language.code)
    return SimpleDateFormat("d MMM yyyy, HH:mm", locale).format(Date(epochMs))
}
