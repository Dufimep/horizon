package com.dufimep.horizon.settings

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Returns a context whose resources follow the user's app-language choice.
 * Used by Compose (through LocalContext) and by home-screen widgets.
 */
fun Context.localizedFor(language: AppLanguage): Context {
    val tag = language.tag ?: return this
    val locale = Locale.forLanguageTag(tag)
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(locale)
    return createConfigurationContext(configuration)
}
