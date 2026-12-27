package com.antigravity.metronome.tuner

import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

const val DEFAULT_REFERENCE_HZ = 440.0
const val IN_TUNE_TOLERANCE_CENTS = 5.0

enum class TuningStatus {
    LISTENING,
    FLAT,
    IN_TUNE,
    SHARP
}

data class DetectedNote(
    val noteName: String,
    val octave: Int,
    val midiNote: Int,
    val frequencyHz: Double,
    val targetFrequencyHz: Double,
    val cents: Double,
    val confidence: Float
) {
    val label: String get() = "$noteName$octave"

    val status: TuningStatus
        get() = when {
            abs(cents) <= IN_TUNE_TOLERANCE_CENTS -> TuningStatus.IN_TUNE
            cents < 0.0 -> TuningStatus.FLAT
            else -> TuningStatus.SHARP
        }
}

object NoteMath {
    private val NOTE_NAMES = arrayOf(
        "C", "C#", "D", "D#", "E", "F",
        "F#", "G", "G#", "A", "A#", "B"
    )

    /**
     * Converts a frequency in Hz to the nearest 12-tone equal-temperament note
     * relative to [referenceA4Hz] (default 440.0 Hz).
     */
    fun frequencyToNote(
        frequencyHz: Double,
        referenceA4Hz: Double = DEFAULT_REFERENCE_HZ,
        confidence: Float = 1f
    ): DetectedNote {
        val exactMidi = 69.0 + 12.0 * log2(frequencyHz / referenceA4Hz)
        val nearestMidi = exactMidi.roundToInt()
        val cents = ((exactMidi - nearestMidi) * 100.0).coerceIn(-50.0, 50.0)
        val noteIndex = ((nearestMidi % 12) + 12) % 12
        val octave = (nearestMidi / 12) - 1
        val targetFreq = referenceA4Hz * 2.0.pow((nearestMidi - 69) / 12.0)

        return DetectedNote(
            noteName = NOTE_NAMES[noteIndex],
            octave = octave,
            midiNote = nearestMidi,
            frequencyHz = frequencyHz,
            targetFrequencyHz = targetFreq,
            cents = cents,
            confidence = confidence
        )
    }
}

/**
 * Pure Kotlin YIN monophonic pitch detector tuned for musical instruments
 * (guitar, bass, voice, strings, wind). Uses a Cumulative Mean Normalized
 * Difference Function (CMNDF) with absolute thresholding and parabolic
 * interpolation for sub-sample frequency precision.
 */
class YinPitchDetector(
    private val sampleRate: Int = 44100,
    private val minFrequencyHz: Double = 55.0,   // A1 (covers guitar drop D & standard E2)
    private val maxFrequencyHz: Double = 1400.0, // ~F6
    private val yinThreshold: Double = 0.12,
    private val rmsGate: Double = 0.008
) {
    data class PitchResult(
        val frequencyHz: Double,
        val confidence: Float,
        val rms: Double
    )

    private var yinBuffer = DoubleArray(0)

    fun detect(samples: FloatArray, length: Int = samples.size): PitchResult? {
        if (length < 64) return null

        val rms = computeRms(samples, length)
        if (rms < rmsGate) return null

        val minLag = (sampleRate / maxFrequencyHz).toInt().coerceAtLeast(2)
        val maxLag = minOf((sampleRate / minFrequencyHz).toInt(), length / 2 - 2)
        if (maxLag <= minLag) return null

        val windowSize = length - maxLag - 1
        if (windowSize < minLag) return null

        val requiredSize = maxLag + 2
        if (yinBuffer.size < requiredSize) {
            yinBuffer = DoubleArray(requiredSize)
        }
        val cmndf = yinBuffer

        // Step 1: Squared difference function d(tau)
        cmndf[0] = 1.0
        var runningSum = 0.0
        for (tau in 1..maxLag + 1) {
            var diffSum = 0.0
            var i = 0
            while (i < windowSize) {
                val delta = samples[i] - samples[i + tau]
                diffSum += delta * delta
                i++
            }
            // Step 2: Cumulative mean normalized difference d'(tau)
            runningSum += diffSum
            cmndf[tau] = if (runningSum > 0.0) diffSum * tau / runningSum else 1.0
        }

        // Step 3: Absolute threshold — pick the first local minimum below yinThreshold
        var tauEstimate = -1
        var tau = minLag
        while (tau <= maxLag) {
            if (cmndf[tau] < yinThreshold) {
                while (tau + 1 <= maxLag && cmndf[tau + 1] < cmndf[tau]) {
                    tau++
                }
                tauEstimate = tau
                break
            }
            tau++
        }

        // Fallback: if nothing passed strict threshold, check global minimum if reasonably periodic
        if (tauEstimate == -1) {
            var bestTau = minLag
            var bestVal = cmndf[minLag]
            for (t in minLag + 1..maxLag) {
                if (cmndf[t] < bestVal) {
                    bestVal = cmndf[t]
                    bestTau = t
                }
            }
            if (bestVal < 0.25) {
                tauEstimate = bestTau
            } else {
                return null
            }
        }

        val confidence = (1.0 - cmndf[tauEstimate]).coerceIn(0.0, 1.0).toFloat()

        // Step 4: Parabolic interpolation around tauEstimate for sub-sample accuracy
        val betterTau = if (tauEstimate in 1..maxLag) {
            val s0 = cmndf[tauEstimate - 1]
            val s1 = cmndf[tauEstimate]
            val s2 = cmndf[tauEstimate + 1]
            val denom = 2.0 * (2.0 * s1 - s2 - s0)
            if (abs(denom) > 1e-12) {
                val shift = (s2 - s0) / denom
                if (abs(shift) <= 1.0) tauEstimate + shift else tauEstimate.toDouble()
            } else {
                tauEstimate.toDouble()
            }
        } else {
            tauEstimate.toDouble()
        }

        val frequency = sampleRate / betterTau
        if (frequency < minFrequencyHz || frequency > maxFrequencyHz) return null

        return PitchResult(
            frequencyHz = frequency,
            confidence = confidence,
            rms = rms
        )
    }

    private fun computeRms(samples: FloatArray, length: Int): Double {
        var sumSq = 0.0
        for (i in 0 until length) {
            val s = samples[i].toDouble()
            sumSq += s * s
        }
        return sqrt(sumSq / length)
    }
}
