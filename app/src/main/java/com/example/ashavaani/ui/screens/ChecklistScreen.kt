package com.example.ashavaani.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ashavaani.R
import com.example.ashavaani.domain.Symptom
import com.example.ashavaani.ui.components.DisclaimerFooter
import com.example.ashavaani.ui.components.PrimaryButton
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.signNameRes
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.BrandPrimary
import com.example.ashavaani.ui.theme.BrandSurface
import com.example.ashavaani.ui.theme.Dimens

/**
 * Screen 16: danger-sign checklist. One tile per sign from danger_signs.json;
 * the selected sign ids go straight to the RuleEngine (no text extraction).
 * No risk colors here: tiles use only brand colors.
 */
@Composable
fun ChecklistScreen(
    signs: List<Symptom>,
    onCheck: (signIds: List<String>, transcript: String) -> Unit,
    onNoDanger: () -> Unit,
    onBack: () -> Unit
) {
    var selectedIds by rememberSaveable(
        stateSaver = listSaver(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(emptySet<String>()) }

    val names = HashMap<String, String>(signs.size)
    signs.forEach { sign ->
        val nameRes = signNameRes(sign.id) ?: return@forEach
        names[sign.id] = stringResource(nameRes)
    }

    ScreenScaffold(
        titleRes = R.string.checklist_title,
        showBack = true,
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(signs, key = { it.id }) { sign ->
                val selected = sign.id in selectedIds
                SignTile(
                    name = names[sign.id] ?: sign.id,
                    selected = selected,
                    onClick = {
                        selectedIds = if (selected) {
                            selectedIds - sign.id
                        } else {
                            selectedIds + sign.id
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            labelRes = R.string.check,
            onClick = {
                val ordered = signs.map { it.id }.filter { it in selectedIds }
                val transcript = ordered.mapNotNull { names[it] }.joinToString(", ")
                onCheck(ordered, transcript)
            },
            enabled = selectedIds.isNotEmpty()
        )
        Spacer(Modifier.height(8.dp))
        SecondaryButton(labelRes = R.string.no_danger, onClick = onNoDanger)
        Spacer(Modifier.height(8.dp))
        DisclaimerFooter()
    }
}

@Composable
private fun SignTile(
    name: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(Dimens.RadiusCard)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (selected) BrandPrimary else BrandSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.BlockGap, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = AppText.button,
            color = if (selected) Color.White else BrandOnBackground,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
