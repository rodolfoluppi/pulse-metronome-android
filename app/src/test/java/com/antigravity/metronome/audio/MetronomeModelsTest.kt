package com.antigravity.metronome.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetronomeModelsTest {

    @Test
    fun beatAccent_cyclesThroughAllStates() {
        assertEquals(BeatAccent.NORMAL, BeatAccent.ACCENT.next())
        assertEquals(BeatAccent.MUTED, BeatAccent.NORMAL.next())
        assertEquals(BeatAccent.ACCENT, BeatAccent.MUTED.next())
    }

    @Test
    fun timeSignature_formatsAsFraction() {
        assertEquals("4/4", TimeSignature(4, 4).toString())
        assertEquals("7/8", TimeSignature(7, 8).toString())
        assertEquals("12/8", TimeSignature(12, 8).toString())
    }

    @Test
    fun timeSignature_presetsContainCommonSignatures() {
        val presets = TimeSignature.presets
        assertEquals(8, presets.size)
        assertTrue(presets.contains(TimeSignature(2, 4)))
        assertTrue(presets.contains(TimeSignature(3, 4)))
        assertTrue(presets.contains(TimeSignature(4, 4)))
        assertTrue(presets.contains(TimeSignature(6, 8)))
    }

    @Test
    fun soundKit_allEntriesHaveDisplayMetadata() {
        assertEquals(5, SoundKit.entries.size)
        SoundKit.entries.forEach { kit ->
            assertTrue("displayName blank for $kit", kit.displayName.isNotBlank())
            assertTrue("description blank for $kit", kit.description.isNotBlank())
        }
    }

    @Test
    fun subdivision_pulsesPerBeatMatchExpectedValues() {
        assertEquals(1, Subdivision.QUARTER.pulsesPerBeat)
        assertEquals(2, Subdivision.EIGHTH.pulsesPerBeat)
        assertEquals(3, Subdivision.TRIPLET.pulsesPerBeat)
        assertEquals(4, Subdivision.SIXTEENTH.pulsesPerBeat)
    }

    @Test
    fun tempoMarking_returnsExpectedLabelsAtBoundaries() {
        assertEquals("Grave", tempoMarking(30))
        assertEquals("Grave", tempoMarking(44))
        assertEquals("Largo", tempoMarking(45))
        assertEquals("Largo", tempoMarking(59))
        assertEquals("Larghetto", tempoMarking(60))
        assertEquals("Adagio", tempoMarking(66))
        assertEquals("Andante", tempoMarking(76))
        assertEquals("Moderato", tempoMarking(108))
        assertEquals("Allegro", tempoMarking(120))
        assertEquals("Vivace", tempoMarking(156))
        assertEquals("Presto", tempoMarking(176))
        assertEquals("Prestissimo", tempoMarking(200))
        assertEquals("Prestissimo", tempoMarking(260))
    }
}
