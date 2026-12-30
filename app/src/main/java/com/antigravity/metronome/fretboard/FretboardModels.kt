package com.antigravity.metronome.fretboard

const val FRET_COUNT = 12

val CHROMATIC_NOTES = listOf(
    "C", "C#", "D", "D#", "E", "F",
    "F#", "G", "G#", "A", "A#", "B"
)

fun noteName(pitchClass: Int): String {
    val idx = ((pitchClass % 12) + 12) % 12
    return CHROMATIC_NOTES[idx]
}

enum class FretboardMode(val label: String) {
    SCALES("Scales"),
    CHORDS("Chords")
}

enum class ScaleType(
    val displayName: String,
    val intervals: List<Int>
) {
    MAJOR("Major", listOf(0, 2, 4, 5, 7, 9, 11)),
    NATURAL_MINOR("Minor", listOf(0, 2, 3, 5, 7, 8, 10)),
    MINOR_PENTATONIC("Min Pent", listOf(0, 3, 5, 7, 10)),
    MAJOR_PENTATONIC("Maj Pent", listOf(0, 2, 4, 7, 9)),
    BLUES("Blues", listOf(0, 3, 5, 6, 7, 10)),
    DORIAN("Dorian", listOf(0, 2, 3, 5, 7, 9, 10)),
    MIXOLYDIAN("Mixolydian", listOf(0, 2, 4, 5, 7, 9, 10)),
    HARMONIC_MINOR("Harm Minor", listOf(0, 2, 3, 5, 7, 8, 11));

    fun pitchClassesFor(rootPitchClass: Int): Set<Int> =
        intervals.map { (rootPitchClass + it) % 12 }.toSet()
}

enum class ChordType(
    val displayName: String,
    val symbol: String,
    val intervals: List<Int>
) {
    MAJOR("Major", "", listOf(0, 4, 7)),
    MINOR("Minor", "m", listOf(0, 3, 7)),
    DOM7("7", "7", listOf(0, 4, 7, 10)),
    MAJ7("Maj7", "maj7", listOf(0, 4, 7, 11)),
    MIN7("m7", "m7", listOf(0, 3, 7, 10)),
    SUS2("Sus2", "sus2", listOf(0, 2, 7)),
    SUS4("Sus4", "sus4", listOf(0, 5, 7)),
    DIM("Dim", "dim", listOf(0, 3, 6)),
    AUG("Aug", "aug", listOf(0, 4, 8)),
    POWER("5", "5", listOf(0, 7));

    fun pitchClassesFor(rootPitchClass: Int): Set<Int> =
        intervals.map { (rootPitchClass + it) % 12 }.toSet()
}

/**
 * Guitar tuning represented from lowest string (index 0, 6th string)
 * to highest string (index 5, 1st string) as pitch classes 0..11 (C=0 .. B=11).
 */
data class GuitarTuning(
    val name: String,
    val openPitchClasses: List<Int>
) {
    val label: String
        get() = openPitchClasses.joinToString(" ") { noteName(it) }

    fun pitchClassAt(stringIndex: Int, fret: Int): Int {
        val open = openPitchClasses[stringIndex]
        return ((open + fret) % 12 + 12) % 12
    }

    fun noteNameAt(stringIndex: Int, fret: Int): String =
        noteName(pitchClassAt(stringIndex, fret))

    fun shiftString(stringIndex: Int, semitones: Int): GuitarTuning {
        if (stringIndex !in openPitchClasses.indices) return this
        val updated = openPitchClasses.toMutableList()
        updated[stringIndex] = ((updated[stringIndex] + semitones) % 12 + 12) % 12
        val matchingPreset = presets.firstOrNull { it.openPitchClasses == updated }
        return GuitarTuning(
            name = matchingPreset?.name ?: "Custom",
            openPitchClasses = updated
        )
    }

    companion object {
        // C=0, C#=1, D=2, D#=3, E=4, F=5, F#=6, G=7, G#=8, A=9, A#=10, B=11
        val STANDARD = GuitarTuning("Standard", listOf(4, 9, 2, 7, 11, 4))
        val DROP_D = GuitarTuning("Drop D", listOf(2, 9, 2, 7, 11, 4))
        val HALF_STEP_DOWN = GuitarTuning("Eb Standard", listOf(3, 8, 1, 6, 10, 3))
        val FULL_STEP_DOWN = GuitarTuning("D Standard", listOf(2, 7, 0, 5, 9, 2))
        val DROP_C = GuitarTuning("Drop C", listOf(0, 7, 0, 5, 9, 2))
        val OPEN_G = GuitarTuning("Open G", listOf(2, 7, 2, 7, 11, 2))
        val OPEN_D = GuitarTuning("Open D", listOf(2, 9, 2, 6, 9, 2))
        val DADGAD = GuitarTuning("DADGAD", listOf(2, 9, 2, 7, 9, 2))

        val presets = listOf(
            STANDARD,
            DROP_D,
            HALF_STEP_DOWN,
            FULL_STEP_DOWN,
            DROP_C,
            OPEN_G,
            OPEN_D,
            DADGAD
        )
    }
}

/**
 * A highlighted note marker on the guitar fretboard.
 */
data class FretMarker(
    val stringIndex: Int, // 0 = low (6th), 5 = high (1st)
    val fret: Int,        // 0..12
    val pitchClass: Int,
    val noteLabel: String,
    val isRoot: Boolean
)

/**
 * A playable chord position across a fret range (e.g., Pos 1: Open–3, Pos 2: 3–6, etc.).
 */
data class ChordPosition(
    val index: Int,
    val label: String,
    val startFret: Int,
    val endFret: Int,
    val markers: List<FretMarker>
)

object FretboardCalculator {

    /**
     * Returns all matching scale or chord tones across frets 0..[FRET_COUNT]
     * for the given [tuning], [rootPitchClass], and [activePitchClasses].
     */
    fun computeAllMarkers(
        tuning: GuitarTuning,
        rootPitchClass: Int,
        activePitchClasses: Set<Int>
    ): List<FretMarker> {
        val result = mutableListOf<FretMarker>()
        for (s in tuning.openPitchClasses.indices) {
            for (fret in 0..FRET_COUNT) {
                val pc = tuning.pitchClassAt(s, fret)
                if (pc in activePitchClasses) {
                    result.add(
                        FretMarker(
                            stringIndex = s,
                            fret = fret,
                            pitchClass = pc,
                            noteLabel = noteName(pc),
                            isRoot = pc == ((rootPitchClass % 12) + 12) % 12
                        )
                    )
                }
            }
        }
        return result
    }

    /**
     * Dynamically generates distinct, playable chord positions across frets 0..12
     * for ANY guitar tuning by scanning compact 4-fret windows along the neck.
     */
    fun computeChordPositions(
        tuning: GuitarTuning,
        rootPitchClass: Int,
        chordType: ChordType
    ): List<ChordPosition> {
        val root = ((rootPitchClass % 12) + 12) % 12
        val chordPcs = chordType.pitchClassesFor(root)
        val candidates = mutableListOf<ChordPosition>()

        // Candidate windows across the 12-fret neck (open position + barre/box positions)
        val windows = listOf(
            0 to 3,
            2 to 5,
            4 to 7,
            6 to 9,
            8 to 11,
            9 to 12
        )

        var posCounter = 1
        for ((start, end) in windows) {
            val picked = mutableListOf<FretMarker>()
            for (s in tuning.openPitchClasses.indices) {
                // Allow open string (fret 0) in open position window, or fret inside [start..end]
                val validFrets = buildList {
                    if (start == 0) add(0)
                    for (f in start..end) {
                        if (f != 0) add(f)
                    }
                }
                val matching = validFrets.mapNotNull { f ->
                    val pc = tuning.pitchClassAt(s, f)
                    if (pc in chordPcs) {
                        FretMarker(
                            stringIndex = s,
                            fret = f,
                            pitchClass = pc,
                            noteLabel = noteName(pc),
                            isRoot = pc == root
                        )
                    } else null
                }
                if (matching.isNotEmpty()) {
                    // Prefer the root note on this string if available, otherwise lowest fret in the box
                    picked.add(matching.firstOrNull { it.isRoot } ?: matching.first())
                }
            }

            // Keep only positions that contain a root and at least 3 strings (2 for power chords)
            val minStrings = if (chordType == ChordType.POWER) 2 else 3
            val hasRoot = picked.any { it.isRoot }
            val distinctPcs = picked.map { it.pitchClass }.toSet()
            val minDistinct = if (chordType == ChordType.POWER) 2 else minOf(3, chordPcs.size)

            if (hasRoot && picked.size >= minStrings && distinctPcs.size >= minDistinct) {
                val fretRangeLabel = if (start == 0) "Open" else "Fr $start–$end"
                val key = picked.map { it.stringIndex to it.fret }
                // Avoid duplicate exact shapes
                if (candidates.none { it.markers.map { m -> m.stringIndex to m.fret } == key }) {
                    candidates.add(
                        ChordPosition(
                            index = posCounter,
                            label = "Pos $posCounter ($fretRangeLabel)",
                            startFret = start,
                            endFret = end,
                            markers = picked
                        )
                    )
                    posCounter++
                }
            }
        }

        return candidates
    }
}
