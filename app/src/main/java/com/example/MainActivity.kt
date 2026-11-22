package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.DataStoreUserSettingsStore
import com.example.ui.AppNavigation
import com.example.ui.theme.AppThemeSettings
import com.example.ui.theme.FolioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val settingsStore = remember { DataStoreUserSettingsStore(applicationContext) }
            val themeSettings by settingsStore.observeThemeSettings().collectAsStateWithLifecycle(
                initialValue = AppThemeSettings()
            )
            FolioTheme(themeSettings = themeSettings) {
                AppNavigation(
                    settingsStore = settingsStore,
                    themeSettings = themeSettings,
                )
            }
        }
    }
}
