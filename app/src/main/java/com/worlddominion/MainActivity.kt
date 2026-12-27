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
                var showGame by remember { mutableStateOf(false) }
                var playerColor by remember { mutableStateOf(Color(0xFF2478F5)) }
                if (showGame) {
                    WorldScreen(playerColor = playerColor, onBack = { showGame = false })
                } else {
                    MainMenu(onPlay = { chosenColor ->
                        playerColor = chosenColor
                        showGame = true
                    })
                }
            }
        }
    }
}
