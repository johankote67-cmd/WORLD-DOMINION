package com.worlddominion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var screen by remember { mutableStateOf("menu") }
                var playerColor by remember { mutableStateOf(Color(0xFF2478F5)) }
                var selectedMode by remember { mutableStateOf("CONQUISTA INDIVIDUAL") }

                when (screen) {
                    "menu" -> MainMenu(onPlay = { chosenColor ->
                        playerColor = chosenColor
                        screen = "setup"
                    })
                    "setup" -> GameSetupScreen(
                        playerColor = playerColor,
                        onBack = { screen = "menu" },
                        onStart = { mode ->
                            selectedMode = mode
                            screen = "game"
                        }
                    )
                    else -> WorldScreen(
                        playerColor = playerColor,
                        gameMode = selectedMode,
                        onBack = { screen = "setup" }
                    )
                }
            }
        }
    }
}
