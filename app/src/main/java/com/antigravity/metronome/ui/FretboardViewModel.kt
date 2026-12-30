package com.antigravity.metronome.ui

import androidx.lifecycle.ViewModel
import com.antigravity.metronome.fretboard.ChordPosition
import com.antigravity.metronome.fretboard.ChordType
import com.antigravity.metronome.fretboard.FretMarker
import com.antigravity.metronome.fretboard.FretboardCalculator
import com.antigravity.metronome.fretboard.FretboardMode
import com.antigravity.metronome.fretboard.GuitarTuning
import com.antigravity.metronome.fretboard.ScaleType
import com.antigravity.metronome.fretboard.noteName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FretboardUiState(
    val mode: FretboardMode = FretboardMode.SCALES,
    val rootPitchClass: Int = 9, // A (super popular default for guitarists)
    val scaleType: ScaleType = ScaleType.MINOR_PENTATONIC,
    val chordType: ChordType = ChordType.MAJOR,
    val tuning: GuitarTuning = GuitarTuning.STANDARD,
    val selectedChordPosition: Int? = null, // null = show all chord tones across the fretboard
    val chordPositions: List<ChordPosition> = emptyList(),
    val visibleMarkers: List<FretMarker> = emptyList()
) {
    val activeTitle: String
        get() = when (mode) {
            FretboardMode.SCALES -> "${noteName(rootPitchClass)} ${scaleType.displayName}"
            FretboardMode.CHORDS -> "${noteName(rootPitchClass)}${chordType.symbol}"
        }

    val activeNoteNames: List<String>
        get() {
            val intervals = when (mode) {
                FretboardMode.SCALES -> scaleType.intervals
                FretboardMode.CHORDS -> chordType.intervals
            }
            return intervals.map { noteName(rootPitchClass + it) }
        }

    val highlightedFretRange: IntRange?
        get() {
            if (mode != FretboardMode.CHORDS || selectedChordPosition == null) return null
            val pos = chordPositions.firstOrNull { it.index == selectedChordPosition } ?: return null
            return pos.startFret..pos.endFret
        }
}

class FretboardViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(recompute(FretboardUiState()))
    val uiState: StateFlow<FretboardUiState> = _uiState.asStateFlow()

    fun setMode(mode: FretboardMode) {
        _uiState.update { recompute(it.copy(mode = mode, selectedChordPosition = null)) }
    }

    fun setRootPitchClass(pitchClass: Int) {
        val normalized = ((pitchClass % 12) + 12) % 12
        _uiState.update { recompute(it.copy(rootPitchClass = normalized, selectedChordPosition = null)) }
    }

    fun setScaleType(scaleType: ScaleType) {
        _uiState.update { recompute(it.copy(scaleType = scaleType)) }
    }

    fun setChordType(chordType: ChordType) {
        _uiState.update { recompute(it.copy(chordType = chordType, selectedChordPosition = null)) }
    }

    fun setTuning(tuning: GuitarTuning) {
        _uiState.update { recompute(it.copy(tuning = tuning, selectedChordPosition = null)) }
    }

    fun shiftTuningString(stringIndex: Int, semitones: Int) {
        _uiState.update {
            recompute(it.copy(tuning = it.tuning.shiftString(stringIndex, semitones), selectedChordPosition = null))
        }
    }

    fun selectChordPosition(positionIndex: Int?) {
        _uiState.update { recompute(it.copy(selectedChordPosition = positionIndex)) }
    }

    private fun recompute(state: FretboardUiState): FretboardUiState {
        return when (state.mode) {
            FretboardMode.SCALES -> {
                val scalePcs = state.scaleType.pitchClassesFor(state.rootPitchClass)
                val markers = FretboardCalculator.computeAllMarkers(
                    tuning = state.tuning,
                    rootPitchClass = state.rootPitchClass,
                    activePitchClasses = scalePcs
                )
                state.copy(
                    chordPositions = emptyList(),
                    visibleMarkers = markers
                )
            }
            FretboardMode.CHORDS -> {
                val positions = FretboardCalculator.computeChordPositions(
                    tuning = state.tuning,
                    rootPitchClass = state.rootPitchClass,
                    chordType = state.chordType
                )
                val selectedPos = positions.firstOrNull { it.index == state.selectedChordPosition }
                val markers = if (selectedPos != null) {
                    selectedPos.markers
                } else {
                    val chordPcs = state.chordType.pitchClassesFor(state.rootPitchClass)
                    FretboardCalculator.computeAllMarkers(
                        tuning = state.tuning,
                        rootPitchClass = state.rootPitchClass,
                        activePitchClasses = chordPcs
                    )
                }
                state.copy(
                    chordPositions = positions,
                    selectedChordPosition = selectedPos?.index,
                    visibleMarkers = markers
                )
            }
        }
    }
}
