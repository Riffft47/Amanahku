package com.harian.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.harian.app.core.theme.HarianTheme
import com.harian.app.core.theme.ThemeMode
import com.harian.app.data.prefs.SettingsRepository
import com.harian.app.navigation.HarianNavGraph
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settings: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLink = intent?.getStringExtra("target_route")
        setContent {
            val themeMode by settings.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            HarianTheme(themeMode = themeMode) {
                HarianNavGraph(deepLink = deepLink)
            }
        }
    }
}
