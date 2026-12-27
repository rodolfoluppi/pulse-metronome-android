package com.antigravity.metronome.ui

import com.antigravity.metronome.audio.BeatAccent
import com.antigravity.metronome.audio.MAX_BPM
import com.antigravity.metronome.audio.MIN_BPM
import com.antigravity.metronome.audio.Subdivision
import com.antigravity.metronome.audio.TimeSignature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetronomeViewModelTest {

    @Test
    fun initialState_hasExpectedDefaults() {
        val vm = MetronomeViewModel()
        val state = vm.uiState.value

        assertEquals(120, state.bpm)
        assertEquals(TimeSignature(4, 4), state.timeSignature)
        assertEquals(
            listOf(BeatAccent.ACCENT, BeatAccent.NORMAL, BeatAccent.NORMAL, BeatAccent.NORMAL),
            state.accents
        )
        assertEquals(Subdivision.QUARTER, state.subdivision)
        assertFalse(state.muted)
        assertFalse(state.isPlaying)
        assertEquals(-1, state.activeBeat)
    }

    @Test
    fun setBpm_clampsToAllowedRange() {
        val vm = MetronomeViewModel()

        vm.setBpm(10)
        assertEquals(MIN_BPM, vm.uiState.value.bpm)

        vm.setBpm(500)
        assertEquals(MAX_BPM, vm.uiState.value.bpm)

        vm.setBpm(142)
        assertEquals(142, vm.uiState.value.bpm)
    }

    @Test
    fun nudgeBpm_updatesAndClampsAtBoundaries() {
        val vm = MetronomeViewModel()

        vm.nudgeBpm(5)
        assertEquals(125, vm.uiState.value.bpm)

        vm.nudgeBpm(-1)
        assertEquals(124, vm.uiState.value.bpm)

        vm.setBpm(MIN_BPM + 2)
        vm.nudgeBpm(-5)
        assertEquals(MIN_BPM, vm.uiState.value.bpm)

        vm.setBpm(MAX_BPM - 2)
        vm.nudgeBpm(5)
        assertEquals(MAX_BPM, vm.uiState.value.bpm)
    }

    @Test
    fun setTimeSignature_resizesAccentsPreservingExistingAndClampingBounds() {
        val vm = MetronomeViewModel()
        vm.cycleBeatAccent(1) // index 1 becomes MUTED

        // Expand from 4/4 to 6/8
        vm.setTimeSignature(TimeSignature(6, 8))
        assertEquals(TimeSignature(6, 8), vm.uiState.value.timeSignature)
        assertEquals(
            listOf(
                BeatAccent.ACCENT,
                BeatAccent.MUTED,
                BeatAccent.NORMAL,
                BeatAccent.NORMAL,
                BeatAccent.NORMAL,
                BeatAccent.NORMAL
            ),
            vm.uiState.value.accents
        )

        // Shrink from 6/8 to 3/4
        vm.setTimeSignature(TimeSignature(3, 4))
        assertEquals(TimeSignature(3, 4), vm.uiState.value.timeSignature)
        assertEquals(
            listOf(BeatAccent.ACCENT, BeatAccent.MUTED, BeatAccent.NORMAL),
            vm.uiState.value.accents
        )

        // Clamp upper and lower bounds
        vm.setTimeSignature(TimeSignature(20, 4))
        assertEquals(12, vm.uiState.value.timeSignature.beatsPerBar)
        assertEquals(12, vm.uiState.value.accents.size)

        vm.setTimeSignature(TimeSignature(0, 4))
        assertEquals(1, vm.uiState.value.timeSignature.beatsPerBar)
        assertEquals(1, vm.uiState.value.accents.size)
    }

    @Test
    fun cycleBeatAccent_cyclesValidIndexAndIgnoresOutOfBounds() {
        val vm = MetronomeViewModel()

        vm.cycleBeatAccent(0)
        assertEquals(BeatAccent.NORMAL, vm.uiState.value.accents[0])

        vm.cycleBeatAccent(0)
        assertEquals(BeatAccent.MUTED, vm.uiState.value.accents[0])

        vm.cycleBeatAccent(0)
        assertEquals(BeatAccent.ACCENT, vm.uiState.value.accents[0])

        val snapshot = vm.uiState.value.accents
        vm.cycleBeatAccent(-1)
        vm.cycleBeatAccent(99)
        assertEquals(snapshot, vm.uiState.value.accents)
    }

    @Test
    fun setVolume_clampsAndUnmutes() {
        val vm = MetronomeViewModel()
        vm.toggleMute()
        assertTrue(vm.uiState.value.muted)

        vm.setVolume(0.5f)
        assertEquals(0.5f, vm.uiState.value.volume, 0.0001f)
        assertFalse(vm.uiState.value.muted)

        vm.setVolume(-1f)
        assertEquals(0f, vm.uiState.value.volume, 0.0001f)

        vm.setVolume(2f)
        assertEquals(1f, vm.uiState.value.volume, 0.0001f)
    }

    @Test
    fun cycleSubdivision_wrapsAroundAllValues() {
        val vm = MetronomeViewModel()
        assertEquals(Subdivision.QUARTER, vm.uiState.value.subdivision)

        vm.cycleSubdivision()
        assertEquals(Subdivision.EIGHTH, vm.uiState.value.subdivision)

        vm.cycleSubdivision()
        assertEquals(Subdivision.TRIPLET, vm.uiState.value.subdivision)

        vm.cycleSubdivision()
        assertEquals(Subdivision.SIXTEENTH, vm.uiState.value.subdivision)

        vm.cycleSubdivision()
        assertEquals(Subdivision.QUARTER, vm.uiState.value.subdivision)
    }

    @Test
    fun tapTempo_ignoresSingleTapAndUpdatesOnMultipleTaps() {
        val vm = MetronomeViewModel()
        vm.setBpm(100)

        vm.tapTempo()
        assertEquals(100, vm.uiState.value.bpm)

        // Two taps ~300ms apart should compute ~200 BPM
        Thread.sleep(300)
        vm.tapTempo()
        val updatedBpm = vm.uiState.value.bpm
        assertTrue("Expected tap BPM near 200 (got $updatedBpm)", updatedBpm in 150..230)
    }
}
