package com.antigravity.metronome.ui

import androidx.lifecycle.ViewModel
import com.antigravity.metronome.fretboard.FretMarker
import com.antigravity.metronome.fretboard.FretboardCalculator
import com.antigravity.metronome.fretboard.GuitarTuning
import com.antigravity.metronome.fretboard.ScalePlayer
import com.antigravity.metronome.fretboard.ScaleType
import com.antigravity.metronome.fretboard.noteName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FretboardUiState(
    val rootPitchClass: Int = 9, // A
    val scaleType: ScaleType = ScaleType.MINOR_PENTATONIC,
    val tuning: GuitarTuning = GuitarTuning.STANDARD,
    val visibleMarkers: List<FretMarker> = emptyList(),
    val isPlayingScale: Boolean = false
) {
    val activeTitle: String
        get() = "${noteName(rootPitchClass)} ${scaleType.displayName}"

    val activeNoteNames: List<String>
        get() = scaleType.intervals.map { noteName(rootPitchClass + it) }
}

class FretboardViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(recompute(FretboardUiState()))
    val uiState: StateFlow<FretboardUiState> = _uiState.asStateFlow()

    private val scalePlayer = ScalePlayer(
        onStateChange = { playing ->
            _uiState.update { it.copy(isPlayingScale = playing) }
        }
    )

    fun setRootPitchClass(pitchClass: Int) {
        scalePlayer.stop()
        val normalized = ((pitchClass % 12) + 12) % 12
        _uiState.update { recompute(it.copy(rootPitchClass = normalized, isPlayingScale = false)) }
    }

    fun setScaleType(scaleType: ScaleType) {
        scalePlayer.stop()
        _uiState.update { recompute(it.copy(scaleType = scaleType, isPlayingScale = false)) }
    }

    fun setTuning(tuning: GuitarTuning) {
        _uiState.update { recompute(it.copy(tuning = tuning)) }
    }

    fun shiftTuningString(stringIndex: Int, semitones: Int) {
        _uiState.update { recompute(it.copy(tuning = it.tuning.shiftString(stringIndex, semitones))) }
    }

    fun toggleScalePlayback() {
        val current = _uiState.value
        if (current.isPlayingScale) {
            scalePlayer.stop()
        } else {
            scalePlayer.playScale(current.rootPitchClass, current.scaleType)
        }
    }

    fun stopScalePlayback() {
        scalePlayer.stop()
    }

    override fun onCleared() {
        super.onCleared()
        scalePlayer.stop()
    }

    private fun recompute(state: FretboardUiState): FretboardUiState {
        val scalePcs = state.scaleType.pitchClassesFor(state.rootPitchClass)
        val markers = FretboardCalculator.computeAllMarkers(
            tuning = state.tuning,
            rootPitchClass = state.rootPitchClass,
            activePitchClasses = scalePcs
        )
        return state.copy(visibleMarkers = markers)
    }
}
