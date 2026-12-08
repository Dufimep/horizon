package com.dufimep.horizon

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dufimep.horizon.settings.AppAccent
import com.dufimep.horizon.settings.AppFont
import com.dufimep.horizon.settings.AppLanguage
import com.dufimep.horizon.settings.AppTextSize
import com.dufimep.horizon.settings.ThemeMode
import com.dufimep.horizon.settings.localizedFor
import com.dufimep.horizon.ui.HorizonRoot
import com.dufimep.horizon.ui.theme.HorizonTheme

class MainActivity : ComponentActivity() {

    private var openPlayerRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra(EXTRA_OPEN_PLAYER, false) == true) {
            openPlayerRequest++
            intent.removeExtra(EXTRA_OPEN_PLAYER)
        }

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
                    HorizonRoot(
                        container = container,
                        openPlayerRequest = openPlayerRequest,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) {
            openPlayerRequest++
            intent.removeExtra(EXTRA_OPEN_PLAYER)
        }
    }

    companion object {
        const val EXTRA_OPEN_PLAYER = "com.dufimep.horizon.OPEN_PLAYER"
    }
}
