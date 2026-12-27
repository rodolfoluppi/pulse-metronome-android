package com.antigravity.metronome.audio

import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SoundSynthesizerTest {

    @Test
    fun getKit_generatesValidNonEmptyWaveformsForAllKits() {
        val maxSamples = (SoundSynthesizer.SAMPLE_RATE * 150) / 1000 // 150 ms max

        SoundKit.entries.forEach { kit ->
            val waveforms = SoundSynthesizer.getKit(kit)

            listOf(
                "accent" to waveforms.accent,
                "normal" to waveforms.normal,
                "subdivision" to waveforms.subdivision
            ).forEach { (role, samples) ->
                assertTrue("$kit $role waveform should not be empty", samples.isNotEmpty())
                assertTrue("$kit $role waveform too long: ${samples.size}", samples.size <= maxSamples)
                val peak = samples.maxOf { abs(it.toInt()) }
                assertTrue("$kit $role waveform should be audible (peak=$peak)", peak > 1000)
                assertTrue("$kit $role waveform within Short bounds", peak <= Short.MAX_VALUE.toInt())
            }
        }
    }

    @Test
    fun getKit_accentIsLouderThanNormalAndSubdivision() {
        SoundKit.entries.forEach { kit ->
            val waveforms = SoundSynthesizer.getKit(kit)
            val accentPeak = waveforms.accent.maxOf { abs(it.toInt()) }
            val normalPeak = waveforms.normal.maxOf { abs(it.toInt()) }
            val subPeak = waveforms.subdivision.maxOf { abs(it.toInt()) }

            assertTrue(
                "$kit accent ($accentPeak) should be louder than normal ($normalPeak)",
                accentPeak > normalPeak
            )
            assertTrue(
                "$kit normal ($normalPeak) should be louder than subdivision ($subPeak)",
                normalPeak > subPeak
            )
        }
    }

    @Test
    fun getKit_cachesGeneratedWaveforms() {
        SoundKit.entries.forEach { kit ->
            val first = SoundSynthesizer.getKit(kit)
            val second = SoundSynthesizer.getKit(kit)
            assertSame("Expected cached waveforms for $kit", first, second)
        }
    }
}
