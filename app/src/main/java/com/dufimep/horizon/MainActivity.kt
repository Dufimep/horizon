package com.dufimep.horizon

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dufimep.horizon.settings.AppAccent
import com.dufimep.horizon.settings.AppFont
import com.dufimep.horizon.settings.AppLanguage
import com.dufimep.horizon.settings.AppTextSize
import com.dufimep.horizon.settings.ThemeMode
import com.dufimep.horizon.ui.HorizonRoot
import com.dufimep.horizon.ui.theme.HorizonTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as HorizonApp).container

        setContent {
            val themeMode by container.settingsRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val appFont by container.settingsRepository.appFont
                .collectAsStateWithLifecycle(initialValue = AppFont.JAKARTA)
            val appTextSize by container.settingsRepository.appTextSize
                .collectAsStateWithLifecycle(initialValue = AppTextSize.NORMAL)
            val appAccent by container.settingsRepository.appAccent
                .collectAsStateWithLifecycle(initialValue = AppAccent.VIOLET)
            val appLanguage by container.settingsRepository.appLanguage
                .collectAsStateWithLifecycle(initialValue = AppLanguage.SYSTEM)

            val baseContext = LocalContext.current
            val contentContext = remember(appLanguage, baseContext) {
                baseContext.localizedFor(appLanguage)
            }

            CompositionLocalProvider(
                LocalContext provides contentContext,
                LocalConfiguration provides contentContext.resources.configuration,
            ) {
                HorizonTheme(
                    themeMode = themeMode,
                    appFont = appFont,
                    textSize = appTextSize,
                    accent = appAccent,
                ) {
                    HorizonRoot(container = container)
                }
            }
        }
    }
}

private fun Context.localizedFor(language: AppLanguage): Context {
    val tag = language.tag ?: return this
    val locale = Locale.forLanguageTag(tag)
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(locale)
    return createConfigurationContext(configuration)
}
