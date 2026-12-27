package com.antigravity.metronome.audio

enum class BeatAccent {
    ACCENT,
    NORMAL,
    MUTED;

    fun next(): BeatAccent = when (this) {
        ACCENT -> NORMAL
        NORMAL -> MUTED
        MUTED -> ACCENT
    }
}

enum class SoundKit(
    val displayName: String,
    val description: String
) {
    WOODBLOCK("Woodblock", "Warm hollow click"),
    CLICK("Click", "Tight studio tick"),
    BEEP("Beep", "Clean sine tone"),
    RIMSHOT("Rimshot", "Snappy drum rim"),
    COWBELL("Cowbell", "Classic metallic")
}

enum class Subdivision(
    val label: String,
    val symbol: String,
    val pulsesPerBeat: Int
) {
    QUARTER("1/4", "♩", 1),
    EIGHTH("1/8", "♪", 2),
    TRIPLET("3plet", "3", 3),
    SIXTEENTH("1/16", "♬", 4)
}

data class TimeSignature(
    val beatsPerBar: Int,
    val noteValue: Int
) {
    override fun toString(): String = "$beatsPerBar/$noteValue"

    companion object {
        val presets = listOf(
            TimeSignature(2, 4),
            TimeSignature(3, 4),
            TimeSignature(4, 4),
            TimeSignature(5, 4),
            TimeSignature(6, 8),
            TimeSignature(7, 8),
            TimeSignature(9, 8),
            TimeSignature(12, 8)
        )
    }
}

fun tempoMarking(bpm: Int): String = when {
    bpm < 45 -> "Grave"
    bpm < 60 -> "Largo"
    bpm < 66 -> "Larghetto"
    bpm < 76 -> "Adagio"
    bpm < 108 -> "Andante"
    bpm < 120 -> "Moderato"
    bpm < 156 -> "Allegro"
    bpm < 176 -> "Vivace"
    bpm < 200 -> "Presto"
    else -> "Prestissimo"
}

const val MIN_BPM = 30
const val MAX_BPM = 260
