package com.antigravity.metronome.ui

import androidx.lifecycle.ViewModel
import com.antigravity.metronome.audio.BeatAccent
import com.antigravity.metronome.audio.MAX_BPM
import com.antigravity.metronome.audio.MIN_BPM
import com.antigravity.metronome.audio.MetronomeEngine
import com.antigravity.metronome.audio.SoundKit
import com.antigravity.metronome.audio.Subdivision
import com.antigravity.metronome.audio.TimeSignature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

data class MetronomeUiState(
    val bpm: Int = 120,
    val timeSignature: TimeSignature = TimeSignature(4, 4),
    val accents: List<BeatAccent> = listOf(
        BeatAccent.ACCENT,
        BeatAccent.NORMAL,
        BeatAccent.NORMAL,
        BeatAccent.NORMAL
    ),
    val soundKit: SoundKit = SoundKit.WOODBLOCK,
    val subdivision: Subdivision = Subdivision.QUARTER,
    val volume: Float = 0.9f,
    val muted: Boolean = false,
    val isPlaying: Boolean = false,
    val activeBeat: Int = -1,
    val activeSub: Int = 0,
    val pulseToken: Long = 0L,
    val lastPulseAccent: Boolean = false
)

class MetronomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MetronomeUiState())
    val uiState: StateFlow<MetronomeUiState> = _uiState.asStateFlow()

    private val tapTimestamps = ArrayDeque<Long>()

    private val engine = MetronomeEngine { beatIndex, subIndex, accent ->
        _uiState.update { current ->
            current.copy(
                activeBeat = beatIndex,
                activeSub = subIndex,
                pulseToken = current.pulseToken + 1L,
                lastPulseAccent = accent == BeatAccent.ACCENT && subIndex == 0
            )
        }
    }

    fun setBpm(newBpm: Int) {
        val clamped = newBpm.coerceIn(MIN_BPM, MAX_BPM)
        engine.bpm = clamped
        _uiState.update { it.copy(bpm = clamped) }
    }

    fun nudgeBpm(delta: Int) {
        setBpm(_uiState.value.bpm + delta)
    }

    fun setTimeSignature(sig: TimeSignature) {
        val clampedBeats = sig.beatsPerBar.coerceIn(1, 12)
        val normalized = sig.copy(beatsPerBar = clampedBeats)
        val oldAccents = _uiState.value.accents
        val newAccents = List(clampedBeats) { index ->
            when {
                index < oldAccents.size -> oldAccents[index]
                index == 0 -> BeatAccent.ACCENT
                else -> BeatAccent.NORMAL
            }
        }
        engine.beatsPerBar = clampedBeats
        engine.noteValue = normalized.noteValue
        engine.accents = newAccents
        _uiState.update {
            it.copy(
                timeSignature = normalized,
                accents = newAccents,
                activeBeat = if (it.isPlaying) it.activeBeat % clampedBeats else -1
            )
        }
    }

    fun cycleBeatAccent(index: Int) {
        val current = _uiState.value.accents.toMutableList()
        if (index !in current.indices) return
        current[index] = current[index].next()
        engine.accents = current
        _uiState.update { it.copy(accents = current) }
    }

    fun setSoundKit(kit: SoundKit) {
        engine.soundKit = kit
        _uiState.update { it.copy(soundKit = kit) }
        if (!_uiState.value.isPlaying) {
            engine.previewSound(kit)
        }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        engine.volume = clamped
        engine.muted = false
        _uiState.update { it.copy(volume = clamped, muted = false) }
    }

    fun toggleMute() {
        val next = !_uiState.value.muted
        engine.muted = next
        _uiState.update { it.copy(muted = next) }
    }

    fun cycleSubdivision() {
        val values = Subdivision.entries
        val nextIdx = (values.indexOf(_uiState.value.subdivision) + 1) % values.size
        val next = values[nextIdx]
        engine.subdivision = next
        _uiState.update { it.copy(subdivision = next) }
    }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2200L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(now)
        while (tapTimestamps.size > 6) {
            tapTimestamps.removeFirst()
        }
        if (tapTimestamps.size >= 2) {
            val intervals = mutableListOf<Long>()
            val list = tapTimestamps.toList()
            for (i in 1 until list.size) {
                intervals.add(list[i] - list[i - 1])
            }
            val avgMs = intervals.average()
            if (avgMs > 0.0) {
                val computedBpm = (60000.0 / avgMs).roundToInt()
                setBpm(computedBpm)
            }
        }
    }

    fun togglePlayback() {
        if (_uiState.value.isPlaying) {
            engine.stop()
            _uiState.update { it.copy(isPlaying = false, activeBeat = -1, activeSub = 0) }
        } else {
            val s = _uiState.value
            engine.bpm = s.bpm
            engine.beatsPerBar = s.timeSignature.beatsPerBar
            engine.noteValue = s.timeSignature.noteValue
            engine.soundKit = s.soundKit
            engine.subdivision = s.subdivision
            engine.accents = s.accents
            engine.volume = s.volume
            engine.muted = s.muted
            engine.start()
            _uiState.update { it.copy(isPlaying = true) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        engine.release()
    }
}
