package com.hueknew

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    private val game: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        scheduleRefresh(this, (application as HueKnewApp).store.sourceUrl)
        setContent {
            HueKnewTheme {
                val state = game.state
                val question = state.question.takeIf { state.screen == Screen.QUESTION }
                val darkIcons = question?.category?.usesDarkText ?: !isSystemInDarkTheme()
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = darkIcons
                        isAppearanceLightNavigationBars = darkIcons
                    }
                }
                BackHandler(enabled = state.screen != Screen.WHEEL, onBack = game::goHome)

                when (state.screen) {
                    Screen.WHEEL -> WheelScreen(state, game::roll, game::pick, game::openBank)
                    Screen.QUESTION -> question?.let {
                        QuestionScreen(it, state.revealed, game::reveal, game::answer, game::goHome)
                    }
                    Screen.BANK -> BankScreen(state, game::update, game::resetProgress, game::goHome)
                }
            }
        }
    }
}
