package com.example.ashavaani.ui

import android.content.Context
import com.example.ashavaani.domain.SpokenText
import com.example.ashavaani.domain.TriageResult

/**
 * Spoken text for a result in the app language. [context] must be the localized context
 * from [ProvideAppLanguage] so mr/hi/en strings come from the selected language.
 */
fun spokenTextFor(context: Context, result: TriageResult.Risk): String =
    SpokenText.build(result) { key -> spokenKeyRes(key)?.let(context::getString) }
