package com.example.ashavaani.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.example.ashavaani.R
import com.example.ashavaani.domain.AppLanguage
import java.util.Locale

/** Currently displayed UI language. */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }

/**
 * Makes every `stringResource` resolve against [language]. Missing mr/hi keys
 * fall back to the English default resources automatically.
 *
 * The localized context is not a [ContextWrapper] around the Activity, so activity-compose
 * cannot discover its activity-backed owners from `LocalContext`. Capture the real
 * [ComponentActivity] before overriding `LocalContext` and provide those owners explicitly,
 * otherwise `rememberLauncherForActivityResult` throws "No ActivityResultRegistryOwner ..."
 * and back handling loses its dispatcher.
 */
@Composable
fun ProvideAppLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val baseContext = LocalContext.current
    val activity = remember(baseContext) { baseContext.findActivity() }
    val localized = remember(baseContext, language) { baseContext.withLocale(language) }
    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalContext provides localized,
        LocalResources provides localized.resources,
        LocalActivity provides activity,
    ) {
        if (activity == null) {
            content()
        } else {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides activity,
                LocalOnBackPressedDispatcherOwner provides activity,
                content = content
            )
        }
    }
}

private fun Context.findActivity(): ComponentActivity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return current as? ComponentActivity
}

/** Second line for buttons in mr/hi modes: the same label in English. */
@Composable
fun secondaryLabel(@StringRes id: Int): String? =
    if (LocalAppLanguage.current == AppLanguage.EN) null else englishString(id)

@Composable
fun englishString(@StringRes id: Int): String {
    val context = LocalContext.current
    return remember(context, id) { context.withLocale(AppLanguage.EN).getString(id) }
}

@get:StringRes
val AppLanguage.labelRes: Int
    get() = when (this) {
        AppLanguage.MR -> R.string.lang_mr
        AppLanguage.HI -> R.string.lang_hi
        AppLanguage.EN -> R.string.lang_en
    }

fun Context.withLocale(language: AppLanguage): Context {
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(Locale.forLanguageTag(language.code))
    return createConfigurationContext(configuration)
}
