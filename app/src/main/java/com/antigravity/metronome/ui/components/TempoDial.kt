package com.antigravity.metronome.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.metronome.audio.MAX_BPM
import com.antigravity.metronome.audio.MIN_BPM
import com.antigravity.metronome.audio.tempoMarking
import com.antigravity.metronome.ui.theme.PulseColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val START_ANGLE_DEG = 135f
private const val SWEEP_ANGLE_DEG = 270f

/**
 * Big tactile rotary dial for dragging tempo smoothly between 30 and 260 BPM.
 * Uses relative angle deltas so dragging feels like a physical hardware knob
 * and never jumps across 12 o'clock.
 */
@Composable
fun TempoDial(
    bpm: Int,
    onBpmChange: (Int) -> Unit,
    pulseToken: Long,
    isAccentPulse: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentBpmState by rememberUpdatedState(bpm)
    val onBpmChangeState by rememberUpdatedState(onBpmChange)

    val pulseAnim = remember { Animatable(0f) }
    LaunchedEffect(pulseToken) {
        if (pulseToken > 0L) {
            pulseAnim.snapTo(if (isAccentPulse) 1f else 0.62f)
            pulseAnim.animateTo(0f, animationSpec = tween(durationMillis = 220))
        }
    }

    var isDragging by remember { mutableIntStateOf(0) }
    var lastAngleDeg by remember { mutableFloatStateOf(0f) }
    var fractionalBpm by remember { mutableFloatStateOf(bpm.toFloat()) }

    LaunchedEffect(bpm, isDragging) {
        if (isDragging == 0) {
            fractionalBpm = bpm.toFloat()
        }
    }

    val fraction = ((bpm - MIN_BPM).toFloat() / (MAX_BPM - MIN_BPM)).coerceIn(0f, 1f)
    val currentSweep = fraction * SWEEP_ANGLE_DEG

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDragging = 1
                            fractionalBpm = currentBpmState.toFloat()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            lastAngleDeg = atan2(offset.y - cy, offset.x - cx) * (180f / PI.toFloat())
                        },
                        onDragEnd = { isDragging = 0 },
                        onDragCancel = { isDragging = 0 },
                        onDrag = { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val angleDeg = atan2(change.position.y - cy, change.position.x - cx) * (180f / PI.toFloat())
                            var delta = angleDeg - lastAngleDeg
                            while (delta > 180f) delta -= 360f
                            while (delta < -180f) delta += 360f
                            lastAngleDeg = angleDeg

                            // 270 degrees of physical knob turn spans MIN_BPM..MAX_BPM
                            val bpmDelta = (delta / SWEEP_ANGLE_DEG) * (MAX_BPM - MIN_BPM)
                            fractionalBpm = (fractionalBpm + bpmDelta).coerceIn(MIN_BPM.toFloat(), MAX_BPM.toFloat())
                            val rounded = fractionalBpm.roundToInt()
                            if (rounded != currentBpmState) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBpmChangeState(rounded)
                            }
                        }
                    )
                }
        ) {
            val canvasSize = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = canvasSize * 0.47f
            val trackRadius = canvasSize * 0.40f
            val knobBodyRadius = canvasSize * 0.31f
            val pulseLevel = pulseAnim.value

            // Outer ambient glow on beat
            if (isPlaying || pulseLevel > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PulseColors.Accent.copy(alpha = 0.22f * pulseLevel),
                            Color.Transparent
                        ),
                        center = center,
                        radius = canvasSize * 0.50f
                    ),
                    radius = canvasSize * 0.50f,
                    center = center
                )
            }

            // Precision perimeter tick marks
            val tickCount = 46
            for (i in 0..tickCount) {
                val t = i.toFloat() / tickCount
                val angleDeg = START_ANGLE_DEG + t * SWEEP_ANGLE_DEG
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 5 == 0
                val innerR = if (isMajor) outerRadius - 11.dp.toPx() else outerRadius - 6.dp.toPx()
                val isLit = t <= fraction + 0.004f

                val p1 = Offset(
                    center.x + (cos(rad) * innerR).toFloat(),
                    center.y + (sin(rad) * innerR).toFloat()
                )
                val p2 = Offset(
                    center.x + (cos(rad) * outerRadius).toFloat(),
                    center.y + (sin(rad) * outerRadius).toFloat()
                )
                drawLine(
                    color = when {
                        isLit && isMajor -> PulseColors.Accent
                        isLit -> PulseColors.Accent.copy(alpha = 0.72f)
                        isMajor -> PulseColors.BorderStrong
                        else -> PulseColors.Border
                    },
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 2.4.dp.toPx() else 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Background track arc
            val arcTopLeft = Offset(center.x - trackRadius, center.y - trackRadius)
            val arcSize = Size(trackRadius * 2f, trackRadius * 2f)
            val strokeWidth = 10.dp.toPx()

            drawArc(
                color = PulseColors.InactiveTrack,
                startAngle = START_ANGLE_DEG,
                sweepAngle = SWEEP_ANGLE_DEG,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active glowing progress arc
            if (currentSweep > 0.5f) {
                drawArc(
                    color = PulseColors.Accent.copy(alpha = 0.25f),
                    startAngle = START_ANGLE_DEG,
                    sweepAngle = currentSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to PulseColors.Accent,
                        0.5f to Color(0xFFFFA55E),
                        1.0f to PulseColors.Accent,
                        center = center
                    ),
                    startAngle = START_ANGLE_DEG,
                    sweepAngle = currentSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Machined inner dial face
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1C2230),
                        Color(0xFF12161F),
                        Color(0xFF0E1118)
                    ),
                    center = Offset(center.x, center.y - knobBodyRadius * 0.22f),
                    radius = knobBodyRadius * 1.4f
                ),
                radius = knobBodyRadius,
                center = center
            )

            // Subtle rim highlight + beat pulse ring
            drawCircle(
                color = if (pulseLevel > 0.05f) {
                    PulseColors.Accent.copy(alpha = 0.35f + 0.55f * pulseLevel)
                } else if (isDragging == 1) {
                    PulseColors.Accent.copy(alpha = 0.55f)
                } else {
                    PulseColors.BorderStrong
                },
                radius = knobBodyRadius,
                center = center,
                style = Stroke(width = (1.5f + pulseLevel * 2.0f).dp.toPx())
            )

            // Thumb / pointer indicator on the active arc
            val knobAngleRad = (START_ANGLE_DEG + currentSweep) * (PI / 180.0)
            val thumbCenter = Offset(
                center.x + (cos(knobAngleRad) * trackRadius).toFloat(),
                center.y + (sin(knobAngleRad) * trackRadius).toFloat()
            )
            drawCircle(
                color = PulseColors.Background,
                radius = 12.dp.toPx(),
                center = thumbCenter
            )
            drawCircle(
                color = if (isDragging == 1) PulseColors.TextPrimary else PulseColors.Accent,
                radius = 8.dp.toPx(),
                center = thumbCenter
            )
            drawCircle(
                color = PulseColors.TextPrimary,
                radius = 3.2.dp.toPx(),
                center = thumbCenter
            )

            // Inner pointer notch on the dial face itself
            val notchInner = knobBodyRadius - 18.dp.toPx()
            val notchOuter = knobBodyRadius - 6.dp.toPx()
            drawLine(
                color = PulseColors.Accent,
                start = Offset(
                    center.x + (cos(knobAngleRad) * notchInner).toFloat(),
                    center.y + (sin(knobAngleRad) * notchInner).toFloat()
                ),
                end = Offset(
                    center.x + (cos(knobAngleRad) * notchOuter).toFloat(),
                    center.y + (sin(knobAngleRad) * notchOuter).toFloat()
                ),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Center BPM readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = "BPM",
                color = PulseColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp
            )
            Text(
                text = bpm.toString(),
                color = PulseColors.TextPrimary,
                fontSize = 74.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-2).sp,
                lineHeight = 76.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = tempoMarking(bpm).uppercase(),
                color = PulseColors.Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )
        }
    }
}
