package com.antigravity.metronome

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antigravity.metronome.ui.FretboardScreen
import com.antigravity.metronome.ui.FretboardViewModel
import com.antigravity.metronome.ui.MetronomeScreen
import com.antigravity.metronome.ui.MetronomeViewModel
import com.antigravity.metronome.ui.TunerScreen
import com.antigravity.metronome.ui.TunerViewModel
import com.antigravity.metronome.ui.theme.PulseColors
import com.antigravity.metronome.ui.theme.PulseTheme

private enum class PulseTab(val label: String, val icon: ImageVector) {
    METRONOME("Metronome", Icons.Rounded.Speed),
    TUNER("Tuner", Icons.Rounded.GraphicEq),
    FRETBOARD("Fretboard", Icons.Rounded.GridOn)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            PulseTheme {
                val metronomeVm: MetronomeViewModel = viewModel()
                val metronomeState by metronomeVm.uiState.collectAsState()

                val tunerVm: TunerViewModel = viewModel()
                val tunerState by tunerVm.uiState.collectAsState()

                val fretboardVm: FretboardViewModel = viewModel()
                val fretboardState by fretboardVm.uiState.collectAsState()

                var selectedTab by remember { mutableStateOf(PulseTab.METRONOME) }

                // Keep screen awake while metronome is playing or tuner is actively listening
                val keepAwake = metronomeState.isPlaying ||
                    (selectedTab == PulseTab.TUNER && tunerState.isListening)
                LaunchedEffect(keepAwake) {
                    if (keepAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                Scaffold(
                    containerColor = PulseColors.Background,
                    bottomBar = {
                        PulseBottomBar(
                            selectedTab = selectedTab,
                            onSelectTab = { tab ->
                                if (tab != PulseTab.TUNER && tunerState.isListening) {
                                    tunerVm.stopListening()
                                }
                                selectedTab = tab
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(PulseColors.Background)
                            .statusBarsPadding()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        when (selectedTab) {
                            PulseTab.METRONOME -> MetronomeScreen(
                                state = metronomeState,
                                onBpmChange = metronomeVm::setBpm,
                                onNudgeBpm = metronomeVm::nudgeBpm,
                                onTimeSignatureChange = metronomeVm::setTimeSignature,
                                onCycleBeatAccent = metronomeVm::cycleBeatAccent,
                                onSoundKitChange = metronomeVm::setSoundKit,
                                onVolumeChange = metronomeVm::setVolume,
                                onToggleMute = metronomeVm::toggleMute,
                                onCycleSubdivision = metronomeVm::cycleSubdivision,
                                onTapTempo = metronomeVm::tapTempo,
                                onTogglePlayback = metronomeVm::togglePlayback
                            )

                            PulseTab.TUNER -> TunerScreen(
                                state = tunerState,
                                onPermissionResult = tunerVm::setPermissionGranted,
                                onStartListening = tunerVm::startListening,
                                onStopListening = tunerVm::stopListening,
                                onToggleListening = tunerVm::toggleListening
                            )

                            PulseTab.FRETBOARD -> FretboardScreen(
                                state = fretboardState,
                                onModeChange = fretboardVm::setMode,
                                onRootChange = fretboardVm::setRootPitchClass,
                                onScaleChange = fretboardVm::setScaleType,
                                onChordChange = fretboardVm::setChordType,
                                onTuningPresetSelect = fretboardVm::setTuning,
                                onShiftTuningString = fretboardVm::shiftTuningString,
                                onSelectChordPosition = fretboardVm::selectChordPosition
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PulseBottomBar(
    selectedTab: PulseTab,
    onSelectTab: (PulseTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D1017))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = PulseColors.Border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PulseTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val contentColor = if (selected) PulseColors.Accent else PulseColors.TextMuted
                val pillBg = if (selected) PulseColors.AccentSoft else Color.Transparent

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = tab.label,
                        color = contentColor,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.2.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
