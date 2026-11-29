package com.gamenight.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gamenight.mobile.ui.GameNightRoot
import com.gamenight.mobile.ui.GameNightTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GameNightTheme { GameNightRoot(application as GameNightApp) } }
    }
}
