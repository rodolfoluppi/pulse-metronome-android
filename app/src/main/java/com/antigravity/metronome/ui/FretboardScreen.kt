package com.antigravity.metronome.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.metronome.fretboard.CHROMATIC_NOTES
import com.antigravity.metronome.fretboard.ChordType
import com.antigravity.metronome.fretboard.FRET_COUNT
import com.antigravity.metronome.fretboard.FretMarker
import com.antigravity.metronome.fretboard.FretboardMode
import com.antigravity.metronome.fretboard.GuitarTuning
import com.antigravity.metronome.fretboard.ScaleType
import com.antigravity.metronome.fretboard.noteName
import com.antigravity.metronome.ui.components.TuningSheet
import com.antigravity.metronome.ui.theme.PulseColors

@Composable
fun FretboardScreen(
    state: FretboardUiState,
    onModeChange: (FretboardMode) -> Unit,
    onRootChange: (Int) -> Unit,
    onScaleChange: (ScaleType) -> Unit,
    onChordChange: (ChordType) -> Unit,
    onTuningPresetSelect: (GuitarTuning) -> Unit,
    onShiftTuningString: (Int, Int) -> Unit,
    onSelectChordPosition: (Int?) -> Unit
) {
    var showTuningSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF11151E),
                        PulseColors.Background,
                        Color(0xFF090B0F)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Minimal Studio Header + Tuning selector pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(PulseColors.Accent)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "FRETBOARD",
                        color = PulseColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PulseColors.Surface,
                    border = BorderStroke(1.dp, PulseColors.Border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showTuningSheet = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Change tuning",
                            tint = PulseColors.Accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = state.tuning.name,
                            color = PulseColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Mode Toggle (SCALES | CHORDS) + Root Note Strip + Scale/Chord Type Strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PulseColors.Surface,
                border = BorderStroke(1.dp, PulseColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Mode segmented toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PulseColors.Background)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FretboardMode.entries.forEach { mode ->
                            val selected = mode == state.mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) PulseColors.Accent else Color.Transparent)
                                    .clickable { onModeChange(mode) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label.uppercase(),
                                    color = if (selected) Color(0xFF1A0D02) else PulseColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp
                                )
                            }
                        }
                    }

                    // Chromatic root note row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CHROMATIC_NOTES.forEachIndexed { pitchClass, label ->
                            val selected = pitchClass == state.rootPitchClass
                            FilterChipPill(
                                text = label,
                                selected = selected,
                                onClick = { onRootChange(pitchClass) },
                                minWidth = 36
                            )
                        }
                    }

                    // Scale or Chord type row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (state.mode) {
                            FretboardMode.SCALES -> {
                                ScaleType.entries.forEach { scale ->
                                    FilterChipPill(
                                        text = scale.displayName,
                                        selected = scale == state.scaleType,
                                        onClick = { onScaleChange(scale) }
                                    )
                                }
                            }
                            FretboardMode.CHORDS -> {
                                ChordType.entries.forEach { chord ->
                                    FilterChipPill(
                                        text = chord.displayName,
                                        selected = chord == state.chordType,
                                        onClick = { onChordChange(chord) }
                                    )
                                }
                            }
                        }
                    }

                    // Chord position selector (All + Pos 1..N)
                    if (state.mode == FretboardMode.CHORDS && state.chordPositions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChipPill(
                                text = "All Frets",
                                selected = state.selectedChordPosition == null,
                                onClick = { onSelectChordPosition(null) },
                                compact = true
                            )
                            state.chordPositions.forEach { pos ->
                                FilterChipPill(
                                    text = pos.label,
                                    selected = state.selectedChordPosition == pos.index,
                                    onClick = { onSelectChordPosition(pos.index) },
                                    compact = true
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Summary & Legend Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.activeTitle,
                        color = PulseColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.activeNoteNames.joinToString(" · "),
                        color = PulseColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LegendDot(color = PulseColors.Accent, label = "Root")
                    LegendDot(color = Color(0xFF334155), label = "Note")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4. WHITE 12-Fret Guitar Fretboard (fits all 6 strings + frets 0..12 cleanly)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                WhiteGuitarFretboard(
                    tuning = state.tuning,
                    markers = state.visibleMarkers,
                    highlightedRange = state.highlightedFretRange,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }

    if (showTuningSheet) {
        TuningSheet(
            current = state.tuning,
            onSelectPreset = onTuningPresetSelect,
            onShiftString = onShiftTuningString,
            onDismiss = { showTuningSheet = false }
        )
    }
}

@Composable
private fun FilterChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    minWidth: Int = 0,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(if (compact) 9.dp else 10.dp),
        color = if (selected) PulseColors.AccentSoft else PulseColors.SurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (selected) PulseColors.Accent else PulseColors.Border
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(if (compact) 9.dp else 10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .let { if (minWidth > 0) it.width(minWidth.dp) else it }
                .padding(
                    horizontal = if (minWidth > 0) 4.dp else if (compact) 10.dp else 12.dp,
                    vertical = if (compact) 5.dp else 7.dp
                )
        ) {
            Text(
                text = text,
                color = if (selected) PulseColors.Accent else PulseColors.TextPrimary,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = PulseColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Crisp white vertical guitar fretboard displaying frets 0 (open) through 12
 * and all 6 strings left-to-right (low 6th string to high 1st string).
 */
@Composable
private fun WhiteGuitarFretboard(
    tuning: GuitarTuning,
    markers: List<FretMarker>,
    highlightedRange: IntRange?,
    modifier: Modifier = Modifier
) {
    val stringCount = tuning.openPitchClasses.size
    val amberColor = PulseColors.Accent
    val noteDarkColor = Color(0xFF1B212E)
    val nutColor = Color(0xFF0F172A)
    val fretWireColor = Color(0xFFCBD5E1)
    val inlayColor = Color(0xFFE2E8F0)
    val stringColor = Color(0xFF64748B)
    val highlightFill = Color(0x18FF8A3D)
    val highlightBorder = Color(0x66FF8A3D)

    Canvas(modifier = modifier) {
        val leftLabelWidth = 28.dp.toPx()
        val topHeaderHeight = 24.dp.toPx()
        val boardLeft = leftLabelWidth
        val boardRight = size.width - 8.dp.toPx()
        val boardWidth = (boardRight - boardLeft).coerceAtLeast(1f)
        val openRowHeight = 26.dp.toPx()
        val nutTop = topHeaderHeight + openRowHeight
        val boardBottom = size.height - 6.dp.toPx()
        val fretsHeight = (boardBottom - nutTop).coerceAtLeast(1f)
        val fretHeight = fretsHeight / FRET_COUNT
        val stringSpacing = boardWidth / (stringCount - 1).coerceAtLeast(1)

        // Subtle white fretboard background
        drawRect(
            color = Color.White,
            topLeft = Offset(boardLeft - 10.dp.toPx(), topHeaderHeight),
            size = Size(boardWidth + 20.dp.toPx(), boardBottom - topHeaderHeight)
        )

        // Optional highlight window for a specific chord position
        if (highlightedRange != null) {
            val startFret = highlightedRange.first
            val endFret = highlightedRange.last.coerceAtMost(FRET_COUNT)
            val boxTop = if (startFret == 0) nutTop else nutTop + (startFret - 1) * fretHeight
            val boxBottom = nutTop + endFret * fretHeight
            drawRect(
                color = highlightFill,
                topLeft = Offset(boardLeft - 12.dp.toPx(), boxTop),
                size = Size(boardWidth + 24.dp.toPx(), boxBottom - boxTop)
            )
            drawLine(
                color = highlightBorder,
                start = Offset(boardLeft - 12.dp.toPx(), boxTop),
                end = Offset(boardRight + 12.dp.toPx(), boxTop),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = highlightBorder,
                start = Offset(boardLeft - 12.dp.toPx(), boxBottom),
                end = Offset(boardRight + 12.dp.toPx(), boxBottom),
                strokeWidth = 1.5.dp.toPx()
            )
        }

        // Fret inlay dots (3, 5, 7, 9 single; 12 double)
        val inlayFrets = listOf(3, 5, 7, 9, 12)
        val midX = (boardLeft + boardRight) / 2f
        val inlayRadius = (minOf(fretHeight, stringSpacing) * 0.16f).coerceIn(3.5.dp.toPx(), 7.dp.toPx())
        inlayFrets.forEach { fret ->
            val cy = nutTop + (fret - 0.5f) * fretHeight
            if (fret == 12) {
                drawCircle(
                    color = inlayColor,
                    radius = inlayRadius,
                    center = Offset(midX - stringSpacing * 1.0f, cy)
                )
                drawCircle(
                    color = inlayColor,
                    radius = inlayRadius,
                    center = Offset(midX + stringSpacing * 1.0f, cy)
                )
            } else {
                drawCircle(
                    color = inlayColor,
                    radius = inlayRadius,
                    center = Offset(midX, cy)
                )
            }
        }

        // Horizontal fret wires (1..12)
        for (f in 1..FRET_COUNT) {
            val y = nutTop + f * fretHeight
            drawLine(
                color = fretWireColor,
                start = Offset(boardLeft - 6.dp.toPx(), y),
                end = Offset(boardRight + 6.dp.toPx(), y),
                strokeWidth = 1.6.dp.toPx()
            )
        }

        // Thick dark nut bar at fret 0
        drawLine(
            color = nutColor,
            start = Offset(boardLeft - 8.dp.toPx(), nutTop),
            end = Offset(boardRight + 8.dp.toPx(), nutTop),
            strokeWidth = 5.dp.toPx()
        )

        // Vertical guitar strings (thickest on left/6th string to thinnest on right/1st string)
        for (s in 0 until stringCount) {
            val x = boardLeft + s * stringSpacing
            val strokePx = (2.8f - s * 0.34f).coerceAtLeast(1.0f).dp.toPx()
            drawLine(
                color = stringColor.copy(alpha = 0.72f),
                start = Offset(x, nutTop),
                end = Offset(x, boardBottom),
                strokeWidth = strokePx
            )
        }

        val nativeCanvas = drawContext.canvas.nativeCanvas

        // Open string tuning labels across the top
        val headerPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 11.sp.toPx()
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            color = android.graphics.Color.parseColor("#475569")
        }
        for (s in 0 until stringCount) {
            val x = boardLeft + s * stringSpacing
            nativeCanvas.drawText(
                noteName(tuning.openPitchClasses[s]),
                x,
                topHeaderHeight * 0.65f,
                headerPaint
            )
        }

        // Fret number labels (0..12) along left edge
        val fretLabelPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 10.sp.toPx()
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            color = android.graphics.Color.parseColor("#64748B")
        }
        val fretCenterOffset = (fretLabelPaint.descent() + fretLabelPaint.ascent()) / 2f
        nativeCanvas.drawText(
            "0",
            leftLabelWidth * 0.38f,
            topHeaderHeight + openRowHeight / 2f - fretCenterOffset,
            fretLabelPaint
        )
        for (f in 1..FRET_COUNT) {
            val cy = nutTop + (f - 0.5f) * fretHeight
            fretLabelPaint.color = if (f in listOf(3, 5, 7, 9, 12)) {
                android.graphics.Color.parseColor("#0F172A")
            } else {
                android.graphics.Color.parseColor("#94A3B8")
            }
            nativeCanvas.drawText(
                f.toString(),
                leftLabelWidth * 0.38f,
                cy - fretCenterOffset,
                fretLabelPaint
            )
        }

        // Note marker badges (Roots highlighted in amber, others in dark charcoal)
        val badgeRadius = (minOf(fretHeight, stringSpacing) * 0.36f).coerceIn(9.dp.toPx(), 13.5.dp.toPx())
        val noteTextPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = (badgeRadius * 0.96f).coerceIn(8.5.sp.toPx(), 11.sp.toPx())
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val noteTextOffset = (noteTextPaint.descent() + noteTextPaint.ascent()) / 2f

        markers.forEach { marker ->
            val cx = boardLeft + marker.stringIndex * stringSpacing
            val cy = if (marker.fret == 0) {
                topHeaderHeight + openRowHeight / 2f
            } else {
                nutTop + (marker.fret - 0.5f) * fretHeight
            }

            if (marker.isRoot) {
                drawCircle(
                    color = Color(0x40FF8A3D),
                    radius = badgeRadius + 2.6.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = amberColor,
                    radius = badgeRadius,
                    center = Offset(cx, cy)
                )
                noteTextPaint.color = android.graphics.Color.parseColor("#1A0D02")
            } else {
                drawCircle(
                    color = noteDarkColor,
                    radius = badgeRadius * 0.92f,
                    center = Offset(cx, cy)
                )
                noteTextPaint.color = android.graphics.Color.WHITE
            }

            nativeCanvas.drawText(
                marker.noteLabel,
                cx,
                cy - noteTextOffset,
                noteTextPaint
            )
        }
    }
}
