package com.antigravity.metronome.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.antigravity.metronome.tuner.TuningStatus
import com.antigravity.metronome.ui.theme.PulseColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TunerScreen(
    state: TunerUiState,
    onPermissionResult: (Boolean) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onToggleListening: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionResult(granted)
        if (granted) {
            onStartListening()
        }
    }

    // Check existing permission and auto-start listening when entering the Tuner tab
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        onPermissionResult(granted)
        if (granted) {
            onStartListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Stop the mic gracefully when backgrounding the app or leaving the Tuner tab
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> onStopListening()
                Lifecycle.Event.ON_RESUME -> {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    onPermissionResult(granted)
                    if (granted) onStartListening()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopListening()
        }
    }

    val statusColor by animateColorAsState(
        targetValue = when (state.status) {
            TuningStatus.IN_TUNE -> PulseColors.TunedGreen
            TuningStatus.FLAT, TuningStatus.SHARP -> PulseColors.OutOfTuneRed
            TuningStatus.LISTENING -> PulseColors.TextSecondary
        },
        animationSpec = tween(durationMillis = 160),
        label = "tunerStatusColor"
    )

    val noteColor by animateColorAsState(
        targetValue = when (state.status) {
            TuningStatus.IN_TUNE -> PulseColors.TunedGreen
            TuningStatus.FLAT, TuningStatus.SHARP -> PulseColors.OutOfTuneRed
            TuningStatus.LISTENING -> PulseColors.TextMuted
        },
        animationSpec = tween(durationMillis = 160),
        label = "tunerNoteColor"
    )

    val softBgColor by animateColorAsState(
        targetValue = when (state.status) {
            TuningStatus.IN_TUNE -> PulseColors.TunedGreenSoft
            TuningStatus.FLAT, TuningStatus.SHARP -> PulseColors.OutOfTuneRedSoft
            TuningStatus.LISTENING -> PulseColors.Surface
        },
        animationSpec = tween(durationMillis = 160),
        label = "tunerSoftBg"
    )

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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Minimal Studio Header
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
                            .background(
                                if (state.isListening) statusColor else PulseColors.BorderStrong
                            )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "TUNER",
                        color = PulseColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp
                    )
                }

                // Reference pitch pill (440 Hz)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PulseColors.Surface,
                    border = BorderStroke(1.dp, PulseColors.Border)
                ) {
                    Text(
                        text = "A4 = ${state.referenceHz.toInt()} Hz",
                        color = PulseColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            if (!state.hasPermission) {
                MicPermissionCard(
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                // 2. Hero Pitch Gauge Arc (-50 to +50 cents)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TunerGaugeArc(
                        cents = state.detectedNote?.cents?.toFloat() ?: 0f,
                        hasSignal = state.detectedNote != null,
                        status = state.status,
                        accentColor = statusColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                            .padding(horizontal = 4.dp)
                    )

                    // Flat / In-Tune / Sharp directional indicators
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DirectionIndicator(
                            label = "♭ FLAT",
                            isActive = state.status == TuningStatus.FLAT,
                            activeColor = PulseColors.OutOfTuneRed,
                            isLeft = true
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = softBgColor,
                            border = BorderStroke(
                                1.dp,
                                if (state.status == TuningStatus.LISTENING) PulseColors.Border else statusColor.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                if (state.status == TuningStatus.IN_TUNE) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "In tune",
                                        tint = PulseColors.TunedGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = when (state.status) {
                                        TuningStatus.IN_TUNE -> "IN TUNE"
                                        TuningStatus.FLAT -> "TOO LOW"
                                        TuningStatus.SHARP -> "TOO HIGH"
                                        TuningStatus.LISTENING -> if (state.isListening) "PLAY A NOTE" else "PAUSED"
                                    },
                                    color = statusColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp
                                )
                            }
                        }

                        DirectionIndicator(
                            label = "SHARP ♯",
                            isActive = state.status == TuningStatus.SHARP,
                            activeColor = PulseColors.OutOfTuneRed,
                            isLeft = false
                        )
                    }
                }

                // 3. Big Note Readout Card (RED if out of tune, GREEN when tuned)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = PulseColors.Surface,
                    border = BorderStroke(
                        width = if (state.detectedNote != null) 1.5.dp else 1.dp,
                        color = if (state.detectedNote != null) statusColor.copy(alpha = 0.55f) else PulseColors.Border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        if (state.detectedNote != null) statusColor.copy(alpha = 0.12f) else Color.Transparent,
                                        Color.Transparent
                                    ),
                                    radius = 520f
                                )
                            )
                            .padding(vertical = 26.dp, horizontal = 20.dp)
                    ) {
                        val note = state.detectedNote
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = note?.noteName ?: "--",
                                color = noteColor,
                                fontSize = 96.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 96.sp,
                                letterSpacing = (-3).sp
                            )
                            if (note != null) {
                                Text(
                                    text = note.octave.toString(),
                                    color = noteColor.copy(alpha = 0.78f),
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(bottom = 14.dp, start = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReadoutStat(
                                label = "FREQUENCY",
                                value = if (note != null) {
                                    String.format(Locale.US, "%.1f Hz", note.frequencyHz)
                                } else {
                                    "— Hz"
                                },
                                valueColor = PulseColors.TextPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(PulseColors.Border)
                            )
                            ReadoutStat(
                                label = "DEVIATION",
                                value = if (note != null) {
                                    val c = note.cents.roundToInt()
                                    if (c > 0) "+$c ct" else "$c ct"
                                } else {
                                    "0 ct"
                                },
                                valueColor = if (note != null) statusColor else PulseColors.TextSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(PulseColors.Border)
                            )
                            ReadoutStat(
                                label = "TARGET",
                                value = if (note != null) {
                                    String.format(Locale.US, "%.1f Hz", note.targetFrequencyHz)
                                } else {
                                    "— Hz"
                                },
                                valueColor = PulseColors.TextSecondary
                            )
                        }
                    }
                }

                // 4. Error message (if any) + Input level meter + Mic Toggle button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    if (state.errorMessage != null) {
                        Text(
                            text = state.errorMessage,
                            color = PulseColors.OutOfTuneRed,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    // Compact signal level bar
                    SignalLevelBar(
                        level = state.signalLevel,
                        color = if (state.detectedNote != null) statusColor else PulseColors.Accent,
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(6.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    val micBg by animateColorAsState(
                        targetValue = if (state.isListening) PulseColors.Accent else PulseColors.SurfaceElevated,
                        animationSpec = tween(180),
                        label = "micBg"
                    )
                    val micTint by animateColorAsState(
                        targetValue = if (state.isListening) Color(0xFF1A0D02) else PulseColors.TextPrimary,
                        animationSpec = tween(180),
                        label = "micTint"
                    )
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .shadow(
                                elevation = if (state.isListening) 16.dp else 4.dp,
                                shape = CircleShape,
                                ambientColor = PulseColors.Accent,
                                spotColor = PulseColors.Accent
                            )
                            .clip(CircleShape)
                            .background(micBg)
                            .clickable(onClick = onToggleListening),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = if (state.isListening) "Stop listening" else "Start listening",
                            tint = micTint,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.isListening) "LISTENING" else "MIC MUTED",
                        color = PulseColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TunerGaugeArc(
    cents: Float,
    hasSignal: Boolean,
    status: TuningStatus,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val clampedCents = cents.coerceIn(-50f, 50f)
    val animatedCents by animateFloatAsState(
        targetValue = if (hasSignal) clampedCents else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "needleCents"
    )

    Canvas(modifier = modifier) {
        val centerX = size.width / 2f
        val centerY = size.height * 0.94f
        val radius = minOf(size.width * 0.44f, size.height * 0.80f)
        val arcTopLeft = Offset(centerX - radius, centerY - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        val startAngle = 195f
        val totalSweep = 150f // -50 cents at 195°, 0 cents at 270°, +50 cents at 345°
        val zeroAngle = startAngle + totalSweep / 2f

        // Background track arc
        drawArc(
            color = PulseColors.InactiveTrack,
            startAngle = startAngle,
            sweepAngle = totalSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
        )

        // Green center in-tune sweet spot (±5 cents)
        val sweetSpotSweep = (10f / 100f) * totalSweep
        drawArc(
            color = PulseColors.TunedGreen.copy(alpha = if (status == TuningStatus.IN_TUNE) 0.95f else 0.35f),
            startAngle = zeroAngle - sweetSpotSweep / 2f,
            sweepAngle = sweetSpotSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
        )

        // Active deviation arc from center to current cents
        if (hasSignal && abs(animatedCents) > 0.5f) {
            val sweepFromCenter = (animatedCents / 100f) * totalSweep
            drawArc(
                color = accentColor.copy(alpha = 0.88f),
                startAngle = zeroAngle,
                sweepAngle = sweepFromCenter,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Precision tick marks every 5 cents
        val tickOuter = radius + 16.dp.toPx()
        for (c in -50..50 step 5) {
            val t = (c + 50f) / 100f
            val angleDeg = startAngle + t * totalSweep
            val rad = angleDeg * (PI / 180.0)
            val isCenter = c == 0
            val isMajor = c % 25 == 0
            val innerLen = when {
                isCenter -> 16.dp.toPx()
                isMajor -> 12.dp.toPx()
                else -> 7.dp.toPx()
            }
            val p1 = Offset(
                centerX + (cos(rad) * (tickOuter - innerLen)).toFloat(),
                centerY + (sin(rad) * (tickOuter - innerLen)).toFloat()
            )
            val p2 = Offset(
                centerX + (cos(rad) * tickOuter).toFloat(),
                centerY + (sin(rad) * tickOuter).toFloat()
            )
            drawLine(
                color = when {
                    isCenter -> PulseColors.TunedGreen
                    hasSignal && ((animatedCents < 0 && c in animatedCents.toInt()..0) ||
                        (animatedCents > 0 && c in 0..animatedCents.toInt())) -> accentColor
                    isMajor -> PulseColors.BorderStrong
                    else -> PulseColors.Border
                },
                start = p1,
                end = p2,
                strokeWidth = if (isCenter) 3.dp.toPx() else if (isMajor) 2.2.dp.toPx() else 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Animated Needle
        val needleAngleDeg = zeroAngle + (animatedCents / 100f) * totalSweep
        val needleRad = needleAngleDeg * (PI / 180.0)
        val needleLen = radius + 4.dp.toPx()
        val needleEnd = Offset(
            centerX + (cos(needleRad) * needleLen).toFloat(),
            centerY + (sin(needleRad) * needleLen).toFloat()
        )
        drawLine(
            color = if (hasSignal) accentColor else PulseColors.BorderStrong,
            start = Offset(centerX, centerY),
            end = needleEnd,
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Pivot hub
        drawCircle(
            color = PulseColors.SurfaceElevated,
            radius = 12.dp.toPx(),
            center = Offset(centerX, centerY)
        )
        drawCircle(
            color = if (hasSignal) accentColor else PulseColors.BorderStrong,
            radius = 6.dp.toPx(),
            center = Offset(centerX, centerY)
        )
    }
}

@Composable
private fun DirectionIndicator(
    label: String,
    isActive: Boolean,
    activeColor: Color,
    isLeft: Boolean
) {
    val color by animateColorAsState(
        targetValue = if (isActive) activeColor else PulseColors.TextMuted,
        animationSpec = tween(140),
        label = "dirColor"
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isLeft) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowLeft,
                contentDescription = "Flat",
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 1.sp
        )
        if (!isLeft) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowRight,
                contentDescription = "Sharp",
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ReadoutStat(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = PulseColors.TextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SignalLevelBar(
    level: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animatedLevel by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80),
        label = "signalLevel"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(PulseColors.InactiveTrack)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedLevel)
                .height(6.dp)
                .align(Alignment.CenterStart)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
    }
}

@Composable
private fun MicPermissionCard(
    onRequestPermission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = PulseColors.Surface,
        border = BorderStroke(1.dp, PulseColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(PulseColors.AccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Microphone",
                    tint = PulseColors.Accent,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Microphone Access Needed",
                color = PulseColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Pulse listens locally on your device to detect pitch in real time. Audio is never recorded or sent anywhere.",
                color = PulseColors.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PulseColors.Accent,
                    contentColor = Color(0xFF1A0D02)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Enable Microphone",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
