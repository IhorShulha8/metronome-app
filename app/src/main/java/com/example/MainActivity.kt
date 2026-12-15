package com.example

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MetronomeScreen
import com.example.ui.MetronomeViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Route hardware volume keys directly to the media audio stream used by the metronome
        volumeControlStream = AudioManager.STREAM_MUSIC
        setContent {
            MyApplicationTheme {
                val viewModel: MetronomeViewModel = viewModel()
                MetronomeScreen(viewModel = viewModel)
            }
        }
    }
}
