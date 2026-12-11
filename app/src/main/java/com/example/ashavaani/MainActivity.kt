package com.example.ashavaani

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ashavaani.ui.AshaVaaniRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Rose top bar under a transparent status bar -> light system icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val container = (application as ASHAVaaniApp).container
        setContent {
            AshaVaaniRoot(container)
        }
    }

    override fun onDestroy() {
        // Process is going away: release the system TTS engine.
        if (isFinishing) {
            (application as ASHAVaaniApp).container.shutdown()
        }
        super.onDestroy()
    }
}
