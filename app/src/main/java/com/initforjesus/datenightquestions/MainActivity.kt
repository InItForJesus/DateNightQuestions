package com.initforjesus.datenightquestions

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.initforjesus.datenightquestions.data.AppSettings
import com.initforjesus.datenightquestions.data.ThemeMode
import com.initforjesus.datenightquestions.ui.DateNightNavHost
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = (application as DateNightApplication).container.settingsRepository.settings
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val darkTheme = when (settings.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            DateNightTheme(darkTheme = darkTheme, dynamicColor = settings.wallpaperColors) {
                DateNightNavHost()
            }
        }
    }
}
