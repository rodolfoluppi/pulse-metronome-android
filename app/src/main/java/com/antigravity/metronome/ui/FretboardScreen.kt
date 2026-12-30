package com.antigravity.metronome.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.antigravity.metronome.fretboard.FRET_COUNT
import com.antigravity.metronome.fretboard.FretMarker
import com.antigravity.metronome.fretboard.GuitarTuning
import com.antigravity.metronome.fretboard.ScaleType
import com.antigravity.metronome.fretboard.noteName
import com.antigravity.metronome.ui.components.TuningSheet
import com.antigravity.metronome.ui.theme.PulseColors

private const val VISIBLE_FRETS = 12

@Composable
fun FretboardScreen(
    state: FretboardUiState,
    onRootChange: (Int) -> Unit,
    onScaleChange: (ScaleType) -> Unit,
    onTuningPresetSelect: (GuitarTuning) -> Unit,
    onShiftTuningString: (Int, Int) -> Unit,
    onToggleScalePlayback: () -> Unit,
    onStopScalePlayback: () -> Unit
) {
    var showTuningSheet by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            onStopScalePlayback()
        }
    }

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

            // 2. Root Note Strip + Scale Type Strip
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
                    // Chromatic root note row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CHROMATIC_NOTES.forEachIndexed { pitchClass, label ->
                            FilterChipPill(
                                text = label,
                                selected = pitchClass == state.rootPitchClass,
                                onClick = { onRootChange(pitchClass) },
                                minWidth = 36
                            )
                        }
                    }

                    // Scale type row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScaleType.entries.forEach { scale ->
                            FilterChipPill(
                                text = scale.displayName,
                                selected = scale == state.scaleType,
                                onClick = { onScaleChange(scale) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Summary, Scale Play Button & Legend Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = state.activeTitle,
                            color = PulseColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = state.activeNoteNames.joinToString(" · "),
                            color = PulseColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }

                    val playBg by animateColorAsState(
                        targetValue = if (state.isPlayingScale) PulseColors.TextPrimary else PulseColors.Accent,
                        animationSpec = tween(150),
                        label = "scalePlayBg"
                    )
                    val playTint by animateColorAsState(
                        targetValue = if (state.isPlayingScale) PulseColors.Background else Color(0xFF1A0D02),
                        animationSpec = tween(150),
                        label = "scalePlayTint"
                    )
                    Surface(
                        shape = CircleShape,
                        color = playBg,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleScalePlayback)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlayingScale) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlayingScale) "Stop scale" else "Play scale",
                                tint = playTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LegendDot(color = PulseColors.Accent, label = "Root")
                    LegendDot(color = Color(0xFF334155), label = "Note")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Centered WHITE 24-Fret Guitar Fretboard (2/3 width, 12 frets visible, smooth scroll)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth(0.667f)
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    // Pinned tuning label header so string names stay visible while scrolling
                    PinnedStringHeader(
                        tuning = state.tuning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                    )

                    // Scrollable 24-fret neck with exactly 12 frets visible at a time
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val openRowHeightDp = 26.dp
                        val bottomPadDp = 8.dp
                        val fretHeightDp = ((maxHeight - openRowHeightDp - bottomPadDp) / VISIBLE_FRETS)
                            .coerceAtLeast(24.dp)
                        val totalNeckHeightDp = openRowHeightDp + (fretHeightDp * FRET_COUNT) + bottomPadDp
                        val scrollState = rememberScrollState()

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                        ) {
                            WhiteGuitarFretboard(
                                tuning = state.tuning,
                                markers = state.visibleMarkers,
                                openRowHeightDp = openRowHeightDp.value,
                                fretHeightDp = fretHeightDp.value,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(totalNeckHeightDp)
                            )
                        }
                    }
                }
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
private fun PinnedStringHeader(
    tuning: GuitarTuning,
    modifier: Modifier = Modifier
) {
    val stringCount = tuning.openPitchClasses.size
    Canvas(modifier = modifier) {
        val leftLabelWidth = 24.dp.toPx()
        val boardLeft = leftLabelWidth + 4.dp.toPx()
        val boardRight = size.width - 10.dp.toPx()
        val boardWidth = (boardRight - boardLeft).coerceAtLeast(1f)
        val stringSpacing = boardWidth / (stringCount - 1).coerceAtLeast(1)

        val headerPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 10.sp.toPx()
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            color = android.graphics.Color.parseColor("#475569")
        }
        val textOffset = (headerPaint.descent() + headerPaint.ascent()) / 2f
        val cy = size.height / 2f - textOffset

        val nativeCanvas = drawContext.canvas.nativeCanvas
        for (s in 0 until stringCount) {
            val x = boardLeft + s * stringSpacing
            nativeCanvas.drawText(
                noteName(tuning.openPitchClasses[s]),
                x,
                cy,
                headerPaint
            )
        }

        // Subtle divider below pinned header
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(4.dp.toPx(), size.height - 1.dp.toPx()),
            end = Offset(size.width - 4.dp.toPx(), size.height - 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
private fun FilterChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    minWidth: Int = 0
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PulseColors.AccentSoft else PulseColors.SurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (selected) PulseColors.Accent else PulseColors.Border
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .let { if (minWidth > 0) it.width(minWidth.dp) else it }
                .padding(
                    horizontal = if (minWidth > 0) 4.dp else 12.dp,
                    vertical = 7.dp
                )
        ) {
            Text(
                text = text,
                color = if (selected) PulseColors.Accent else PulseColors.TextPrimary,
                fontSize = 12.sp,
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
 * Crisp white vertical 24-fret guitar fretboard displaying frets 0 (open) through 24
 * and all 6 strings left-to-right (low 6th string to high 1st string).
 */
@Composable
private fun WhiteGuitarFretboard(
    tuning: GuitarTuning,
    markers: List<FretMarker>,
    openRowHeightDp: Float,
    fretHeightDp: Float,
    modifier: Modifier = Modifier
) {
    val stringCount = tuning.openPitchClasses.size
    val amberColor = PulseColors.Accent
    val noteDarkColor = Color(0xFF1B212E)
    val nutColor = Color(0xFF0F172A)
    val fretWireColor = Color(0xFFCBD5E1)
    val inlayColor = Color(0xFFE2E8F0)
    val stringColor = Color(0xFF64748B)

    Canvas(modifier = modifier) {
        val leftLabelWidth = 24.dp.toPx()
        val boardLeft = leftLabelWidth + 4.dp.toPx()
        val boardRight = size.width - 10.dp.toPx()
        val boardWidth = (boardRight - boardLeft).coerceAtLeast(1f)
        val openRowHeight = openRowHeightDp.dp.toPx()
        val fretHeight = fretHeightDp.dp.toPx()
        val nutTop = openRowHeight
        val boardBottom = nutTop + fretHeight * FRET_COUNT
        val stringSpacing = boardWidth / (stringCount - 1).coerceAtLeast(1)

        // Subtle white fretboard background
        drawRect(
            color = Color.White,
            topLeft = Offset(boardLeft - 8.dp.toPx(), 0f),
            size = Size(boardWidth + 16.dp.toPx(), boardBottom)
        )

        // Fret inlay dots (3, 5, 7, 9, 15, 17, 19, 21 single; 12 & 24 double)
        val inlayFrets = listOf(3, 5, 7, 9, 12, 15, 17, 19, 21, 24)
        val midX = (boardLeft + boardRight) / 2f
        val inlayRadius = (minOf(fretHeight, stringSpacing) * 0.16f).coerceIn(3.dp.toPx(), 6.dp.toPx())
        inlayFrets.forEach { fret ->
            val cy = nutTop + (fret - 0.5f) * fretHeight
            if (fret == 12 || fret == 24) {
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

        // Horizontal fret wires (1..24)
        for (f in 1..FRET_COUNT) {
            val y = nutTop + f * fretHeight
            drawLine(
                color = if (f == 12 || f == 24) Color(0xFF94A3B8) else fretWireColor,
                start = Offset(boardLeft - 5.dp.toPx(), y),
                end = Offset(boardRight + 5.dp.toPx(), y),
                strokeWidth = if (f == 12 || f == 24) 2.2.dp.toPx() else 1.5.dp.toPx()
            )
        }

        // Thick dark nut bar at fret 0
        drawLine(
            color = nutColor,
            start = Offset(boardLeft - 6.dp.toPx(), nutTop),
            end = Offset(boardRight + 6.dp.toPx(), nutTop),
            strokeWidth = 4.5.dp.toPx()
        )

        // Vertical guitar strings (thickest on left/6th string to thinnest on right/1st string)
        for (s in 0 until stringCount) {
            val x = boardLeft + s * stringSpacing
            val strokePx = (2.5f - s * 0.30f).coerceAtLeast(1.0f).dp.toPx()
            drawLine(
                color = stringColor.copy(alpha = 0.72f),
                start = Offset(x, nutTop),
                end = Offset(x, boardBottom),
                strokeWidth = strokePx
            )
        }

        val nativeCanvas = drawContext.canvas.nativeCanvas

        // Fret number labels (0..24) along left edge
        val fretLabelPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 9.5.sp.toPx()
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            color = android.graphics.Color.parseColor("#64748B")
        }
        val fretCenterOffset = (fretLabelPaint.descent() + fretLabelPaint.ascent()) / 2f
        nativeCanvas.drawText(
            "0",
            leftLabelWidth * 0.42f,
            openRowHeight / 2f - fretCenterOffset,
            fretLabelPaint
        )
        val markerFrets = setOf(3, 5, 7, 9, 12, 15, 17, 19, 21, 24)
        for (f in 1..FRET_COUNT) {
            val cy = nutTop + (f - 0.5f) * fretHeight
            fretLabelPaint.color = if (f in markerFrets) {
                android.graphics.Color.parseColor("#0F172A")
            } else {
                android.graphics.Color.parseColor("#94A3B8")
            }
            nativeCanvas.drawText(
                f.toString(),
                leftLabelWidth * 0.42f,
                cy - fretCenterOffset,
                fretLabelPaint
            )
        }

        // Note marker badges (Roots highlighted in amber, others in dark charcoal)
        val badgeRadius = (minOf(fretHeight, stringSpacing) * 0.40f).coerceIn(8.dp.toPx(), 12.5.dp.toPx())
        val noteTextPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = (badgeRadius * 0.94f).coerceIn(7.5.sp.toPx(), 10.sp.toPx())
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val noteTextOffset = (noteTextPaint.descent() + noteTextPaint.ascent()) / 2f

        markers.forEach { marker ->
            val cx = boardLeft + marker.stringIndex * stringSpacing
            val cy = if (marker.fret == 0) {
                openRowHeight / 2f
            } else {
                nutTop + (marker.fret - 0.5f) * fretHeight
            }

            if (marker.isRoot) {
                drawCircle(
                    color = Color(0x40FF8A3D),
                    radius = badgeRadius + 2.2.dp.toPx(),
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
