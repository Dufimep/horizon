package com.dufimep.horizon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dufimep.horizon.settings.AppAccent
import com.dufimep.horizon.settings.AppFont
import com.dufimep.horizon.settings.AppTextSize
import com.dufimep.horizon.settings.ThemeMode
import com.dufimep.horizon.ui.HorizonRoot
import com.dufimep.horizon.ui.theme.HorizonTheme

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
