package com.antigravity.metronome.ui

import androidx.lifecycle.ViewModel
import com.antigravity.metronome.tuner.DEFAULT_REFERENCE_HZ
import com.antigravity.metronome.tuner.DetectedNote
import com.antigravity.metronome.tuner.TunerEngine
import com.antigravity.metronome.tuner.TuningStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TunerUiState(
    val isListening: Boolean = false,
    val hasPermission: Boolean = false,
    val detectedNote: DetectedNote? = null,
    val status: TuningStatus = TuningStatus.LISTENING,
    val signalLevel: Float = 0f,
    val referenceHz: Double = DEFAULT_REFERENCE_HZ,
    val errorMessage: String? = null
)

class TunerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TunerUiState())
    val uiState: StateFlow<TunerUiState> = _uiState.asStateFlow()

    @Volatile private var lastNoteTimeMs: Long = 0L

    private val engine = TunerEngine(
        referenceA4Hz = DEFAULT_REFERENCE_HZ,
        onPitchDetected = { note, level ->
            val now = System.currentTimeMillis()
            if (note != null) {
                lastNoteTimeMs = now
                _uiState.update {
                    it.copy(
                        detectedNote = note,
                        status = note.status,
                        signalLevel = level,
                        errorMessage = null
                    )
                }
            } else {
                // Hold the last note briefly while decaying so the readout doesn't flicker
                val shouldClear = now - lastNoteTimeMs > 1200L
                _uiState.update { current ->
                    current.copy(
                        signalLevel = level,
                        detectedNote = if (shouldClear) null else current.detectedNote,
                        status = if (shouldClear) TuningStatus.LISTENING else current.status
                    )
                }
            }
        },
        onError = { message ->
            _uiState.update {
                it.copy(
                    isListening = false,
                    signalLevel = 0f,
                    errorMessage = message
                )
            }
        }
    )

    fun setPermissionGranted(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasPermission = granted,
                errorMessage = if (granted) null else it.errorMessage
            )
        }
    }

    fun startListening() {
        if (!_uiState.value.hasPermission || engine.isRunning()) return
        _uiState.update { it.copy(isListening = true, errorMessage = null) }
        engine.start()
    }

    fun stopListening() {
        engine.stop()
        _uiState.update {
            it.copy(
                isListening = false,
                signalLevel = 0f
            )
        }
    }

    fun toggleListening() {
        if (_uiState.value.isListening) stopListening() else startListening()
    }

    override fun onCleared() {
        super.onCleared()
        engine.stop()
    }
}
