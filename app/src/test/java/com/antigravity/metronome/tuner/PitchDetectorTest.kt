package com.antigravity.metronome.tuner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class PitchDetectorTest {

    private val sampleRate = 44100
    private val windowSize = 4096

    @Test
    fun frequencyToNote_a4At440HzIsExactAndInTune() {
        val note = NoteMath.frequencyToNote(440.0)
        assertEquals("A", note.noteName)
        assertEquals(4, note.octave)
        assertEquals("A4", note.label)
        assertEquals(69, note.midiNote)
        assertEquals(0.0, note.cents, 0.01)
        assertEquals(440.0, note.targetFrequencyHz, 0.01)
        assertEquals(TuningStatus.IN_TUNE, note.status)
    }

    @Test
    fun frequencyToNote_identifiesStandardGuitarStrings() {
        val expected = listOf(
            82.41 to "E2",
            110.00 to "A2",
            146.83 to "D3",
            196.00 to "G3",
            246.94 to "B3",
            329.63 to "E4"
        )
        expected.forEach { (freq, label) ->
            val note = NoteMath.frequencyToNote(freq)
            assertEquals("Expected $label for $freq Hz", label, note.label)
            assertEquals("Expected IN_TUNE for $label", TuningStatus.IN_TUNE, note.status)
        }
    }

    @Test
    fun frequencyToNote_classifiesFlatInTuneAndSharpCorrectly() {
        // A4 = 440 Hz; +10 cents = 440 * 2^(10/1200) ≈ 442.55 Hz
        val flat = NoteMath.frequencyToNote(435.0)
        assertEquals("A4", flat.label)
        assertTrue(flat.cents < -IN_TUNE_TOLERANCE_CENTS)
        assertEquals(TuningStatus.FLAT, flat.status)

        val sharp = NoteMath.frequencyToNote(445.0)
        assertEquals("A4", sharp.label)
        assertTrue(sharp.cents > IN_TUNE_TOLERANCE_CENTS)
        assertEquals(TuningStatus.SHARP, sharp.status)

        val barelyInTune = NoteMath.frequencyToNote(441.0) // ~+3.9 cents
        assertEquals("A4", barelyInTune.label)
        assertEquals(TuningStatus.IN_TUNE, barelyInTune.status)
    }

    @Test
    fun yinDetector_detectsPureSineWavesAccurately() {
        val detector = YinPitchDetector(sampleRate = sampleRate)
        val freqs = listOf(82.41, 110.0, 261.63, 440.0, 659.25, 1046.5)

        freqs.forEach { target ->
            val signal = sineWave(target, amplitude = 0.5f)
            val result = detector.detect(signal)
            assertNotNull("Expected pitch detection for $target Hz", result)
            val errorHz = abs(result!!.frequencyHz - target)
            assertTrue(
                "Detected ${result.frequencyHz} Hz for target $target Hz (error=$errorHz Hz)",
                errorHz < 1.2
            )
        }
    }

    @Test
    fun yinDetector_detectsDetunedA4FlatAndSharp() {
        val detector = YinPitchDetector(sampleRate = sampleRate)

        val flatResult = detector.detect(sineWave(432.0, 0.5f))
        assertNotNull(flatResult)
        val flatNote = NoteMath.frequencyToNote(flatResult!!.frequencyHz)
        assertEquals("A4", flatNote.label)
        assertEquals(TuningStatus.FLAT, flatNote.status)

        val sharpResult = detector.detect(sineWave(448.0, 0.5f))
        assertNotNull(sharpResult)
        val sharpNote = NoteMath.frequencyToNote(sharpResult!!.frequencyHz)
        assertEquals("A4", sharpNote.label)
        assertEquals(TuningStatus.SHARP, sharpNote.status)
    }

    @Test
    fun yinDetector_handlesHarmonicRichGuitarToneWithoutOctaveError() {
        val detector = YinPitchDetector(sampleRate = sampleRate)
        val fundamental = 146.83 // D3
        val signal = FloatArray(windowSize) { i ->
            val t = i.toDouble() / sampleRate
            val s = 0.55 * sin(2.0 * PI * fundamental * t) +
                0.35 * sin(2.0 * PI * (fundamental * 2) * t) +
                0.20 * sin(2.0 * PI * (fundamental * 3) * t)
            (s * 0.6).toFloat()
        }

        val result = detector.detect(signal)
        assertNotNull(result)
        val note = NoteMath.frequencyToNote(result!!.frequencyHz)
        assertEquals("Expected fundamental D3, not a harmonic", "D3", note.label)
        assertEquals(TuningStatus.IN_TUNE, note.status)
    }

    @Test
    fun yinDetector_rejectsSilenceAndLowNoise() {
        val detector = YinPitchDetector(sampleRate = sampleRate)

        val silence = FloatArray(windowSize)
        assertNull(detector.detect(silence))

        val rng = Random(7)
        val quietNoise = FloatArray(windowSize) { (rng.nextFloat() * 2f - 1f) * 0.002f }
        assertNull(detector.detect(quietNoise))
    }

    private fun sineWave(frequencyHz: Double, amplitude: Float): FloatArray =
        FloatArray(windowSize) { i ->
            val t = i.toDouble() / sampleRate
            (sin(2.0 * PI * frequencyHz * t) * amplitude).toFloat()
        }
}
