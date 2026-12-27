package com.antigravity.metronome.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes crisp, zero-asset PCM audio clicks for each sound kit.
 */
object SoundSynthesizer {
    const val SAMPLE_RATE = 44100

    data class KitWaveforms(
        val accent: ShortArray,
        val normal: ShortArray,
        val subdivision: ShortArray
    )

    private val cache = mutableMapOf<SoundKit, KitWaveforms>()

    fun getKit(kit: SoundKit): KitWaveforms = cache.getOrPut(kit) {
        when (kit) {
            SoundKit.WOODBLOCK -> KitWaveforms(
                accent = woodblock(freq = 1280.0, durMs = 48, gain = 0.96),
                normal = woodblock(freq = 880.0, durMs = 42, gain = 0.72),
                subdivision = woodblock(freq = 640.0, durMs = 28, gain = 0.36)
            )
            SoundKit.CLICK -> KitWaveforms(
                accent = digitalClick(freq = 2400.0, durMs = 18, gain = 0.95),
                normal = digitalClick(freq = 1650.0, durMs = 15, gain = 0.70),
                subdivision = digitalClick(freq = 1150.0, durMs = 11, gain = 0.35)
            )
            SoundKit.BEEP -> KitWaveforms(
                accent = sineBeep(freq = 1046.5, durMs = 68, gain = 0.85),
                normal = sineBeep(freq = 698.46, durMs = 58, gain = 0.62),
                subdivision = sineBeep(freq = 523.25, durMs = 36, gain = 0.32)
            )
            SoundKit.RIMSHOT -> KitWaveforms(
                accent = rimshot(freq = 1120.0, durMs = 44, noiseAmt = 0.42, gain = 0.96),
                normal = rimshot(freq = 820.0, durMs = 36, noiseAmt = 0.32, gain = 0.70),
                subdivision = rimshot(freq = 600.0, durMs = 24, noiseAmt = 0.20, gain = 0.34)
            )
            SoundKit.COWBELL -> KitWaveforms(
                accent = cowbell(f1 = 587.0, f2 = 845.0, durMs = 92, gain = 0.88),
                normal = cowbell(f1 = 540.0, f2 = 800.0, durMs = 74, gain = 0.62),
                subdivision = cowbell(f1 = 480.0, f2 = 710.0, durMs = 44, gain = 0.30)
            )
        }
    }

    private fun woodblock(freq: Double, durMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (1.0 - exp(-t * 950.0)) * exp(-t * 110.0)
            val body = sin(2.0 * PI * freq * t)
            val overtone = 0.35 * sin(2.0 * PI * (freq * 2.42) * t) * exp(-t * 220.0)
            val sample = (body + overtone) * env * gain
            out[i] = toShort(sample)
        }
        return out
    }

    private fun digitalClick(freq: Double, durMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durMs) / 1000
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 320.0)
            val pitchSweep = freq + 900.0 * exp(-t * 480.0)
            val tone = sin(2.0 * PI * pitchSweep * t)
            val transient = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 900.0) * 0.45
            out[i] = toShort((tone + transient) * env * gain)
        }
        return out
    }

    private fun sineBeep(freq: Double, durMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durMs) / 1000
        val out = ShortArray(count)
        val attackSamples = (SAMPLE_RATE * 0.002).toInt().coerceAtLeast(1)
        val releaseStart = (count * 0.7).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val release = if (i > releaseStart) {
                1.0 - (i - releaseStart).toDouble() / (count - releaseStart)
            } else {
                1.0
            }
            val env = attack * release
            val sample = (sin(2.0 * PI * freq * t) + 0.12 * sin(4.0 * PI * freq * t)) * env * gain
            out[i] = toShort(sample)
        }
        return out
    }

    private fun rimshot(freq: Double, durMs: Int, noiseAmt: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durMs) / 1000
        val out = ShortArray(count)
        val rng = Random(17)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val envTone = exp(-t * 145.0)
            val envNoise = exp(-t * 260.0)
            val tone = sin(2.0 * PI * freq * t) + 0.45 * sin(2.0 * PI * (freq * 1.62) * t)
            val noise = (rng.nextDouble() * 2.0 - 1.0) * noiseAmt * envNoise
            val sample = (tone * 0.65 * envTone + noise) * gain
            out[i] = toShort(sample)
        }
        return out
    }

    private fun cowbell(f1: Double, f2: Double, durMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (1.0 - exp(-t * 1400.0)) * exp(-t * 48.0)
            // Soft-clipped dual oscillators for classic cowbell bark
            val s1 = sin(2.0 * PI * f1 * t)
            val s2 = sin(2.0 * PI * f2 * t)
            val raw = (s1 + s2) * 0.85
            val shaped = kotlin.math.tanh(raw * 1.4)
            out[i] = toShort(shaped * env * gain)
        }
        return out
    }

    private fun toShort(sample: Double): Short {
        val clamped = sample.coerceIn(-1.0, 1.0)
        return (clamped * Short.MAX_VALUE).toInt().toShort()
    }
}

/**
 * Sample-accurate streaming AudioTrack metronome engine.
 */
class MetronomeEngine(
    private val onPulse: (beatIndex: Int, subIndex: Int, accent: BeatAccent) -> Unit
) {
    @Volatile var bpm: Int = 120
    @Volatile var beatsPerBar: Int = 4
    @Volatile var noteValue: Int = 4
    @Volatile var soundKit: SoundKit = SoundKit.WOODBLOCK
    @Volatile var subdivision: Subdivision = Subdivision.QUARTER
    @Volatile var accents: List<BeatAccent> = listOf(
        BeatAccent.ACCENT,
        BeatAccent.NORMAL,
        BeatAccent.NORMAL,
        BeatAccent.NORMAL
    )
    @Volatile var volume: Float = 0.9f
    @Volatile var muted: Boolean = false

    @Volatile private var running = false
    private var workerThread: Thread? = null
    private var previewTrack: AudioTrack? = null

    fun isRunning(): Boolean = running

    @Synchronized
    fun start() {
        if (running) return
        running = true
        workerThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            runAudioLoop()
        }, "PulseMetronomeAudio").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        running = false
        workerThread?.interrupt()
        workerThread = null
    }

    fun previewSound(kit: SoundKit) {
        Thread({
            try {
                val wave = SoundSynthesizer.getKit(kit).accent
                val scaled = ShortArray(wave.size) { i ->
                    (wave[i] * volume).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    SoundSynthesizer.SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(scaled.size * 2)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SoundSynthesizer.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(scaled, 0, scaled.size)
                track.play()
                Thread.sleep(160)
                track.release()
            } catch (_: Exception) {
            }
        }, "PulsePreview").start()
    }

    private fun runAudioLoop() {
        val sampleRate = SoundSynthesizer.SAMPLE_RATE
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBufBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        val chunkSize = 512
        val buffer = ShortArray(chunkSize)

        var beatIndex = 0
        var subIndex = 0
        var samplesUntilNextPulse = 0.0
        var activeWave: ShortArray? = null
        var activeWavePos = 0
        var activeGain = 1.0f

        try {
            audioTrack.play()
            while (running) {
                val currentBpm = bpm.coerceIn(MIN_BPM, MAX_BPM)
                val currentBeats = beatsPerBar.coerceIn(1, 16)
                val currentSub = subdivision.pulsesPerBeat
                val samplesPerPulse = (sampleRate * 60.0) / (currentBpm * currentSub)
                val kit = SoundSynthesizer.getKit(soundKit)
                val currentAccents = accents
                val gain = if (muted) 0f else volume.coerceIn(0f, 1f)

                var offset = 0
                while (offset < chunkSize && running) {
                    if (samplesUntilNextPulse <= 0.0) {
                        val safeBeat = beatIndex % currentBeats
                        val accentLevel = currentAccents.getOrElse(safeBeat) { BeatAccent.NORMAL }
                        val isSub = subIndex > 0

                        activeWave = when {
                            accentLevel == BeatAccent.MUTED -> null
                            isSub -> kit.subdivision
                            accentLevel == BeatAccent.ACCENT -> kit.accent
                            else -> kit.normal
                        }
                        activeWavePos = 0
                        activeGain = gain

                        onPulse(safeBeat, subIndex, if (isSub) BeatAccent.NORMAL else accentLevel)

                        subIndex++
                        if (subIndex >= currentSub) {
                            subIndex = 0
                            beatIndex = (safeBeat + 1) % currentBeats
                        }

                        samplesUntilNextPulse += samplesPerPulse
                    }

                    val samplesToNextInt = kotlin.math.ceil(samplesUntilNextPulse).toInt().coerceAtLeast(1)
                    val toWrite = minOf(chunkSize - offset, samplesToNextInt)

                    val wave = activeWave
                    if (wave != null && activeWavePos < wave.size && activeGain > 0f) {
                        val copyLen = minOf(toWrite, wave.size - activeWavePos)
                        for (i in 0 until copyLen) {
                            val s = (wave[activeWavePos + i] * activeGain).toInt()
                            buffer[offset + i] = s.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }
                        for (i in copyLen until toWrite) {
                            buffer[offset + i] = 0
                        }
                        activeWavePos += copyLen
                    } else {
                        for (i in 0 until toWrite) {
                            buffer[offset + i] = 0
                        }
                    }

                    offset += toWrite
                    samplesUntilNextPulse -= toWrite
                }

                if (running) {
                    audioTrack.write(buffer, 0, chunkSize)
                }
            }
        } catch (_: InterruptedException) {
            // Normal stop
        } finally {
            try {
                audioTrack.stop()
            } catch (_: Exception) {
            }
            audioTrack.release()
        }
    }

    fun release() {
        stop()
        previewTrack?.release()
        previewTrack = null
    }
}
