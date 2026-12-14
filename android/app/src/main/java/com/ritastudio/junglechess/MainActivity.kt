package com.ritastudio.junglechess

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.sound.JungleSoundManager
import com.ritastudio.junglechess.ui.JungleChessTheme
import com.ritastudio.junglechess.ui.JungleScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        JungleLanguageManager.shared.init(this)
        JungleSoundManager.init(this)
        enableEdgeToEdge()
        setContent {
            JungleChessTheme {
                JungleScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        JungleLanguageManager.shared.refreshSystemLocaleIfFollowing()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        JungleLanguageManager.shared.refreshSystemLocaleIfFollowing()
    }
}
