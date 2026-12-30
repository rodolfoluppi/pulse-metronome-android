package com.antigravity.metronome.fretboard

import com.antigravity.metronome.ui.FretboardViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    fun scale_aMinorPentatonicCoversEntire12FretBoardWithRootsHighlighted() {
        val rootA = 9
        val scalePcs = ScaleType.MINOR_PENTATONIC.pitchClassesFor(rootA)
        val markers = FretboardCalculator.computeAllMarkers(
            tuning = GuitarTuning.STANDARD,
            rootPitchClass = rootA,
            activePitchClasses = scalePcs
        )

        assertTrue(markers.all { it.fret in 0..FRET_COUNT })
        assertTrue(markers.all { it.pitchClass in scalePcs })
        assertTrue(markers.all { it.isRoot == (it.pitchClass == rootA) })
        // Every string should have multiple notes across frets 0..12
        for (s in 0..5) {
            assertTrue(markers.count { it.stringIndex == s } >= 4)
        }
        // Open A string (index 1, fret 0) is a root
        assertTrue(markers.any { it.stringIndex == 1 && it.fret == 0 && it.isRoot })
        // 6th string fret 5 is A (root)
        assertTrue(markers.any { it.stringIndex == 0 && it.fret == 5 && it.isRoot })
    }

    @Test
    fun chords_positionsAdaptDynamicallyToTuning() {
        val rootD = 2
        val stdPositions = FretboardCalculator.computeChordPositions(
            tuning = GuitarTuning.STANDARD,
            rootPitchClass = rootD,
            chordType = ChordType.MAJOR
        )
        val dropDPositions = FretboardCalculator.computeChordPositions(
            tuning = GuitarTuning.DROP_D,
            rootPitchClass = rootD,
            chordType = ChordType.MAJOR
        )

        assertTrue("Expected multiple D major positions in Standard", stdPositions.size >= 3)
        assertTrue("Expected multiple D major positions in Drop D", dropDPositions.size >= 3)

        // In Drop D open position, low 6th string fret 0 (D) should be included as a root!
        val dropDOpen = dropDPositions.first()
        assertTrue(dropDOpen.markers.any { it.stringIndex == 0 && it.fret == 0 && it.isRoot })

        // In Standard open position, low 6th string fret 0 is E (not in D major!)
        val stdOpen = stdPositions.first()
        assertTrue(stdOpen.markers.none { it.stringIndex == 0 && it.fret == 0 })

        // Every position contains only D, F#, A and at least one root
        val dMajorPcs = ChordType.MAJOR.pitchClassesFor(rootD)
        dropDPositions.forEach { pos ->
            assertTrue(pos.markers.any { it.isRoot })
            assertTrue(pos.markers.all { it.pitchClass in dMajorPcs })
            assertTrue(pos.markers.all { it.fret in 0..FRET_COUNT })
        }
    }

    @Test
    fun viewModel_switchesModesTuningAndChordPositionsCleanly() {
        val vm = FretboardViewModel()
        assertEquals(FretboardMode.SCALES, vm.uiState.value.mode)
        assertEquals("A Min Pent", vm.uiState.value.activeTitle)
        assertNull(vm.uiState.value.highlightedFretRange)

        // Switch to Chords mode
        vm.setMode(FretboardMode.CHORDS)
        vm.setRootPitchClass(0) // C
        vm.setChordType(ChordType.MAJOR)
        assertEquals("C", vm.uiState.value.activeTitle)
        assertTrue(vm.uiState.value.chordPositions.isNotEmpty())

        val firstPos = vm.uiState.value.chordPositions.first()
        vm.selectChordPosition(firstPos.index)
        assertNotNull(vm.uiState.value.highlightedFretRange)
        assertEquals(firstPos.markers, vm.uiState.value.visibleMarkers)

        // Changing tuning clears selected position and recomputes cleanly
        vm.setTuning(GuitarTuning.OPEN_G)
        assertNull(vm.uiState.value.selectedChordPosition)
        assertEquals(GuitarTuning.OPEN_G, vm.uiState.value.tuning)
        assertTrue(vm.uiState.value.visibleMarkers.all { it.fret in 0..FRET_COUNT })
    }
}
