package com.worlddominion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var showGame by remember { mutableStateOf(false) }
                if (showGame) WorldScreen(onBack = { showGame = false })
                else MainMenu(onPlay = { showGame = true })
            }
        }
    }
}
