package com.antigravity.metronome.fretboard

import com.antigravity.metronome.ui.FretboardViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FretboardModelsTest {

    @Test
    fun tuning_standardPitchClassesAndFretCalculations() {
        val standard = GuitarTuning.STANDARD
        assertEquals("E A D G B E", standard.label)
        assertEquals("E", standard.noteNameAt(0, 0))
        assertEquals("F", standard.noteNameAt(0, 1))
        assertEquals("A", standard.noteNameAt(0, 5))
        assertEquals("E", standard.noteNameAt(0, 12))
        assertEquals("E", standard.noteNameAt(0, 24))
        assertEquals("C", standard.noteNameAt(4, 1))
    }

    @Test
    fun tuning_shiftStringUpdatesNameToPresetOrCustom() {
        val loweredLowE = GuitarTuning.STANDARD.shiftString(0, -2)
        assertEquals("Drop D", loweredLowE.name)
        assertEquals("D A D G B E", loweredLowE.label)

        val custom = GuitarTuning.STANDARD.shiftString(5, 1)
        assertEquals("Custom", custom.name)
        assertEquals("F", custom.noteNameAt(5, 0))
    }

    @Test
    fun scale_aMinorPentatonicCoversEntire24FretBoardWithRootsHighlighted() {
        assertEquals(24, FRET_COUNT)
        val rootA = 9
        val scalePcs = ScaleType.MINOR_PENTATONIC.pitchClassesFor(rootA)
        val markers = FretboardCalculator.computeAllMarkers(
            tuning = GuitarTuning.STANDARD,
            rootPitchClass = rootA,
            activePitchClasses = scalePcs
        )

        assertTrue(markers.all { it.fret in 0..24 })
        assertTrue(markers.all { it.pitchClass in scalePcs })
        assertTrue(markers.all { it.isRoot == (it.pitchClass == rootA) })
        // Every string across 2 full octaves (0..24) should have many notes
        for (s in 0..5) {
            assertTrue(markers.count { it.stringIndex == s } >= 9)
        }
        // Open A string (index 1, fret 0), 12th fret, and 24th fret are all roots
        assertTrue(markers.any { it.stringIndex == 1 && it.fret == 0 && it.isRoot })
        assertTrue(markers.any { it.stringIndex == 1 && it.fret == 12 && it.isRoot })
        assertTrue(markers.any { it.stringIndex == 1 && it.fret == 24 && it.isRoot })
        // 6th string frets 5 and 17 are A (root)
        assertTrue(markers.any { it.stringIndex == 0 && it.fret == 5 && it.isRoot })
        assertTrue(markers.any { it.stringIndex == 0 && it.fret == 17 && it.isRoot })
    }

    @Test
    fun scalePlayback_generatesAscendingNotesIncludingOctave() {
        // A Minor Pentatonic: intervals [0, 3, 5, 7, 10] + octave [12]
        val midi = scalePlaybackMidiNotes(rootPitchClass = 9, scaleType = ScaleType.MINOR_PENTATONIC)
        assertEquals(listOf(57, 60, 62, 64, 67, 69), midi)
        assertEquals(440.0, midiToFrequencyHz(69), 0.01)
        assertEquals(220.0, midiToFrequencyHz(57), 0.01)
    }

    @Test
    fun viewModel_updatesRootScaleAndTuningCleanly() {
        val vm = FretboardViewModel()
        assertEquals("A Min Pent", vm.uiState.value.activeTitle)
        assertTrue(vm.uiState.value.visibleMarkers.isNotEmpty())
        assertTrue(vm.uiState.value.visibleMarkers.any { it.fret == 24 })

        vm.setRootPitchClass(2) // D
        vm.setScaleType(ScaleType.MAJOR)
        assertEquals("D Major", vm.uiState.value.activeTitle)
        assertTrue(vm.uiState.value.visibleMarkers.all { it.fret in 0..24 })
        assertTrue(vm.uiState.value.visibleMarkers.all { it.isRoot == (it.pitchClass == 2) })

        vm.setTuning(GuitarTuning.DROP_D)
        assertEquals(GuitarTuning.DROP_D, vm.uiState.value.tuning)
        // Low 6th string open, 12th, and 24th frets are all D (root)
        assertTrue(vm.uiState.value.visibleMarkers.any { it.stringIndex == 0 && it.fret == 0 && it.isRoot })
        assertTrue(vm.uiState.value.visibleMarkers.any { it.stringIndex == 0 && it.fret == 12 && it.isRoot })
        assertTrue(vm.uiState.value.visibleMarkers.any { it.stringIndex == 0 && it.fret == 24 && it.isRoot })

        vm.shiftTuningString(5, -2)
        assertEquals("Custom", vm.uiState.value.tuning.name)
    }
}
