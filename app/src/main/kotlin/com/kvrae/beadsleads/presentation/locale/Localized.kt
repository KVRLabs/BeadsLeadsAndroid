package com.kvrae.beadsleads.presentation.locale

import android.content.res.Configuration
import android.os.LocaleList
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import com.kvrae.beadsleads.domain.model.Language
import com.kvrae.beadsleads.presentation.theme.Fonts
import com.kvrae.beadsleads.presentation.theme.LocalFonts
import java.util.Locale

/** Shows [content] in the chosen language at once, without restarting the activity: strings, direction and font */
@Composable
fun Localized(language: Language, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val localized = remember(context, configuration, language) {
        val phone = configuration.locales
        val wanted = language.tag?.let { listOf(Locale.forLanguageTag(it)) } ?: List(phone.size()) { phone[it] }
        val locales = LocaleList(*wanted.map { it.withLatinDigits() }.toTypedArray())
        // Also sets the layout direction
        context.createConfigurationContext(Configuration(configuration).apply { setLocales(locales) })
    }
    val current = localized.resources.configuration
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides current,
        LocalResources provides localized.resources,
        LocalLayoutDirection provides if (current.layoutDirection == View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalFonts provides if (current.locales[0].language == ARABIC) Fonts.Arabic else Fonts.Latin,
        content = content,
    )
}

private const val ARABIC = "ar"

/** The counter and the scores are in 0–9 everywhere, so the numbers inside Arabic sentences are too */
private fun Locale.withLatinDigits() =
    if (language == ARABIC) Locale.Builder().setLocale(this).setUnicodeLocaleKeyword("nu", "latn").build() else this
