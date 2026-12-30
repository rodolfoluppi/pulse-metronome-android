package com.antigravity.metronome.fretboard

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Pure Kotlin helper for generating ascending MIDI pitches of a scale
 * including its upper octave note (e.g. A3 -> C4 -> D4 -> E4 -> G4 -> A4).
 */
fun scalePlaybackMidiNotes(rootPitchClass: Int, scaleType: ScaleType): List<Int> {
    val root = ((rootPitchClass % 12) + 12) % 12
    // Place root comfortably in the guitar's mid register (C3..B3, MIDI 48..59)
    val baseMidi = 48 + root
    return scaleType.intervals.map { baseMidi + it } + (baseMidi + 12)
}

fun midiToFrequencyHz(midiNote: Int, referenceA4Hz: Double = 440.0): Double =
    referenceA4Hz * 2.0.pow((midiNote - 69) / 12.0)

/**
 * Zero-asset synthesized plucked-tone player for previewing scales sequentially.
 */
class ScalePlayer(
    private val sampleRate: Int = 44100,
    private val onStateChange: (isPlaying: Boolean) -> Unit
) {
    @Volatile private var playing = false
    private var workerThread: Thread? = null

    fun isPlaying(): Boolean = playing

    @Synchronized
    fun playScale(rootPitchClass: Int, scaleType: ScaleType) {
        stop()
        playing = true
        onStateChange(true)

        val midiNotes = scalePlaybackMidiNotes(rootPitchClass, scaleType)
        workerThread = Thread({
            val noteDurationSec = 0.34
            val gapDurationSec = 0.04
            val noteSamples = (sampleRate * noteDurationSec).toInt()
            val gapSamples = (sampleRate * gapDurationSec).toInt()
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                playing = false
                onStateChange(false)
                return@Thread
            }

            val noteBuf = ShortArray(noteSamples)
            val gapBuf = ShortArray(gapSamples)

            try {
                track.play()
                for ((idx, midi) in midiNotes.withIndex()) {
                    if (!playing) break
                    val freq = midiToFrequencyHz(midi)
                    val isLast = idx == midiNotes.lastIndex
                    val decayRate = if (isLast) 4.2 else 6.8
                    synthesizePluckedTone(noteBuf, freq, decayRate)
                    track.write(noteBuf, 0, noteBuf.size)
                    if (!isLast && playing) {
                        track.write(gapBuf, 0, gapBuf.size)
                    }
                }
                // Brief tail so final octave rings out smoothly
                if (playing) {
                    val tailBuf = ShortArray((sampleRate * 0.22).toInt())
                    track.write(tailBuf, 0, tailBuf.size)
                }
            } catch (_: InterruptedException) {
                // Normal cancellation
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                track.release()
                playing = false
                onStateChange(false)
            }
        }, "PulseScalePreview").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        playing = false
        workerThread?.interrupt()
        workerThread = null
    }

    private fun synthesizePluckedTone(out: ShortArray, freq: Double, decayRate: Double) {
        val len = out.size
        val attackSamples = (sampleRate * 0.004).toInt().coerceAtLeast(1)
        val releaseSamples = (sampleRate * 0.025).toInt().coerceAtLeast(1)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val release = if (i >= len - releaseSamples) {
                (len - i).toDouble() / releaseSamples
            } else {
                1.0
            }
            val env = attack * release * exp(-t * decayRate)
            // Warm guitar-like harmonic blend
            val s = 0.68 * sin(2.0 * PI * freq * t) +
                0.24 * sin(2.0 * PI * (freq * 2.0) * t) * exp(-t * 9.0) +
                0.10 * sin(2.0 * PI * (freq * 3.0) * t) * exp(-t * 14.0)
            val clamped = (s * env * 0.85).coerceIn(-1.0, 1.0)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
