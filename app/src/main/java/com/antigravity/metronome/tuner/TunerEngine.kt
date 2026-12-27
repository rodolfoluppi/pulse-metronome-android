package com.antigravity.metronome.tuner

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import kotlin.math.exp

/**
 * Low-latency microphone capture engine feeding overlapping sliding windows
 * into [YinPitchDetector] for responsive, rock-solid chromatic tuning.
 */
class TunerEngine(
    private val sampleRate: Int = 44100,
    private val windowSize: Int = 4096,
    private val hopSize: Int = 1024,
    private val referenceA4Hz: Double = DEFAULT_REFERENCE_HZ,
    private val onPitchDetected: (DetectedNote?, Float) -> Unit,
    private val onError: (String) -> Unit
) {
    @Volatile private var running = false
    private var workerThread: Thread? = null

    fun isRunning(): Boolean = running

    @SuppressLint("MissingPermission")
    @Synchronized
    fun start() {
        if (running) return
        running = true
        workerThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            runCaptureLoop()
        }, "PulseTunerAudio").apply {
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

    @SuppressLint("MissingPermission")
    private fun runCaptureLoop() {
        val minBufBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes <= 0) {
            running = false
            onError("Microphone audio format is not supported on this device.")
            return
        }

        val bufferSizeBytes = maxOf(minBufBytes * 2, windowSize * 2)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSizeBytes
            )
        } catch (e: SecurityException) {
            running = false
            onError("Microphone permission is required for the tuner.")
            return
        } catch (e: Exception) {
            running = false
            onError("Could not initialize microphone.")
            return
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            running = false
            onError("Microphone could not be started.")
            return
        }

        val detector = YinPitchDetector(sampleRate = sampleRate)
        val readBuf = ShortArray(hopSize)
        val windowBuf = FloatArray(windowSize)
        var filled = 0

        // Lightweight smoothing + median filter on recent frequencies to eliminate jitter
        var smoothedFreq = -1.0
        var lastMidi = -1
        var stableFrames = 0
        val recentFreqs = ArrayDeque<Double>(5)

        try {
            recorder.startRecording()
            while (running) {
                val read = recorder.read(readBuf, 0, hopSize)
                if (read <= 0) {
                    if (read == AudioRecord.ERROR_INVALID_OPERATION || read == AudioRecord.ERROR_BAD_VALUE) {
                        break
                    }
                    continue
                }

                // Shift sliding window left by `read` samples and append new normalized samples
                if (filled >= windowSize) {
                    System.arraycopy(windowBuf, read, windowBuf, 0, windowSize - read)
                    val dstStart = windowSize - read
                    for (i in 0 until read) {
                        windowBuf[dstStart + i] = readBuf[i] / 32768f
                    }
                } else {
                    val copyCount = minOf(read, windowSize - filled)
                    for (i in 0 until copyCount) {
                        windowBuf[filled + i] = readBuf[i] / 32768f
                    }
                    filled += copyCount
                    if (filled < windowSize) {
                        continue
                    }
                }

                val result = detector.detect(windowBuf, windowSize)
                if (result == null) {
                    onPitchDetected(null, 0f)
                    continue
                }

                val rmsNormalized = (result.rms / 0.25).coerceIn(0.0, 1.0).toFloat()

                // 3-sample median filter to reject single-frame octave glitches
                recentFreqs.addLast(result.frequencyHz)
                while (recentFreqs.size > 3) recentFreqs.removeFirst()
                val sorted = recentFreqs.sorted()
                val medianFreq = sorted[sorted.size / 2]

                // Adaptive exponential smoothing: quick on large jumps, silky smooth when locking in
                val candidateNote = NoteMath.frequencyToNote(medianFreq, referenceA4Hz, result.confidence)
                if (smoothedFreq < 0.0 || kotlin.math.abs(candidateNote.midiNote - lastMidi) >= 1) {
                    val ratio = if (smoothedFreq > 0.0) kotlin.math.abs(medianFreq - smoothedFreq) / smoothedFreq else 1.0
                    if (ratio > 0.04) {
                        smoothedFreq = medianFreq
                        stableFrames = 0
                    } else {
                        smoothedFreq += (medianFreq - smoothedFreq) * 0.45
                    }
                } else {
                    stableFrames++
                    val alpha = if (stableFrames > 6) 0.24 else 0.42
                    // Smooth in linear frequency space over small intervals
                    smoothedFreq = smoothedFreq * (1.0 - alpha) + medianFreq * alpha
                }

                val note = NoteMath.frequencyToNote(
                    frequencyHz = smoothedFreq,
                    referenceA4Hz = referenceA4Hz,
                    confidence = result.confidence
                )
                lastMidi = note.midiNote

                // Smooth signal meter envelope
                val level = (1f - exp(-rmsNormalized * 3.2f)).coerceIn(0f, 1f)
                onPitchDetected(note, level)
            }
        } catch (_: InterruptedException) {
            // Normal stop
        } finally {
            try {
                recorder.stop()
            } catch (_: Exception) {
            }
            recorder.release()
        }
    }
}
