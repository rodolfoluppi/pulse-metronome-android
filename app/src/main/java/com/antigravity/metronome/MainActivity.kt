package com.antigravity.metronome

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antigravity.metronome.ui.MetronomeScreen
import com.antigravity.metronome.ui.MetronomeViewModel
import com.antigravity.metronome.ui.theme.PulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            PulseTheme {
                val vm: MetronomeViewModel = viewModel()
                val state by vm.uiState.collectAsState()

                // Keep screen awake while metronome is playing
                LaunchedEffect(state.isPlaying) {
                    if (state.isPlaying) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                MetronomeScreen(
                    state = state,
                    onBpmChange = vm::setBpm,
                    onNudgeBpm = vm::nudgeBpm,
                    onTimeSignatureChange = vm::setTimeSignature,
                    onCycleBeatAccent = vm::cycleBeatAccent,
                    onSoundKitChange = vm::setSoundKit,
                    onVolumeChange = vm::setVolume,
                    onToggleMute = vm::toggleMute,
                    onCycleSubdivision = vm::cycleSubdivision,
                    onTapTempo = vm::tapTempo,
                    onTogglePlayback = vm::togglePlayback
                )
            }
        }
    }
}
