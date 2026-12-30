package com.antigravity.metronome.ui

import androidx.lifecycle.ViewModel
import com.antigravity.metronome.fretboard.FretMarker
import com.antigravity.metronome.fretboard.FretboardCalculator
import com.antigravity.metronome.fretboard.GuitarTuning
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
    val visibleMarkers: List<FretMarker> = emptyList()
) {
    val activeTitle: String
        get() = "${noteName(rootPitchClass)} ${scaleType.displayName}"

    val activeNoteNames: List<String>
        get() = scaleType.intervals.map { noteName(rootPitchClass + it) }
}

class FretboardViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(recompute(FretboardUiState()))
    val uiState: StateFlow<FretboardUiState> = _uiState.asStateFlow()

    fun setRootPitchClass(pitchClass: Int) {
        val normalized = ((pitchClass % 12) + 12) % 12
        _uiState.update { recompute(it.copy(rootPitchClass = normalized)) }
    }

    fun setScaleType(scaleType: ScaleType) {
        _uiState.update { recompute(it.copy(scaleType = scaleType)) }
    }

    fun setTuning(tuning: GuitarTuning) {
        _uiState.update { recompute(it.copy(tuning = tuning)) }
    }

    fun shiftTuningString(stringIndex: Int, semitones: Int) {
        _uiState.update { recompute(it.copy(tuning = it.tuning.shiftString(stringIndex, semitones))) }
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
