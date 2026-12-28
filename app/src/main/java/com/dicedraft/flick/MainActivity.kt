package com.dicedraft.flick

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.dicedraft.flick.feedback.Audio
import com.dicedraft.flick.ui.App
import com.dicedraft.flick.ui.theme.DiceDraftTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()
    private lateinit var audio: Audio

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_MUSIC
        audio = Audio(this)
        setContent {
            DiceDraftTheme { App(viewModel, audio) }
        }
    }

    override fun onResume() {
        super.onResume()
        audio.resume()
    }

    override fun onPause() {
        audio.pause()
        super.onPause()
    }

    override fun onDestroy() {
        audio.release()
        super.onDestroy()
    }
}
