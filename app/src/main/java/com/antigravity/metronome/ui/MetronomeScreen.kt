package com.antigravity.metronome.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.metronome.audio.BeatAccent
import com.antigravity.metronome.ui.components.SoundKitSheet
import com.antigravity.metronome.ui.components.TempoDial
import com.antigravity.metronome.ui.components.TimeSignatureSheet
import com.antigravity.metronome.ui.theme.PulseColors

@Composable
fun MetronomeScreen(
    state: MetronomeUiState,
    onBpmChange: (Int) -> Unit,
    onNudgeBpm: (Int) -> Unit,
    onTimeSignatureChange: (com.antigravity.metronome.audio.TimeSignature) -> Unit,
    onCycleBeatAccent: (Int) -> Unit,
    onSoundKitChange: (com.antigravity.metronome.audio.SoundKit) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onCycleSubdivision: () -> Unit,
    onTapTempo: () -> Unit,
    onTogglePlayback: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showTimeSigSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }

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
            .statusBarsPadding()
            .navigationBarsPadding()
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
                                if (state.isPlaying) PulseColors.Accent else PulseColors.BorderStrong
                            )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "PULSE",
                        color = PulseColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (state.muted) PulseColors.AccentSoft else PulseColors.Surface,
                    border = BorderStroke(
                        1.dp,
                        if (state.muted) PulseColors.Accent else PulseColors.Border
                    ),
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleMute()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (state.muted) "Unmute" else "Mute",
                            tint = if (state.muted) PulseColors.Accent else PulseColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Beat Indicator LED Strip (tap any beat to cycle Accent / Normal / Muted)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                BeatIndicatorStrip(
                    accents = state.accents,
                    activeBeat = state.activeBeat,
                    isPlaying = state.isPlaying,
                    onCycleBeat = { index ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleBeatAccent(index)
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap a beat to change accent",
                    color = PulseColors.TextMuted,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                )
            }

            // 3. Hero Big Rotary Tempo Dial + fine nudge buttons
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                TempoDial(
                    bpm = state.bpm,
                    onBpmChange = onBpmChange,
                    pulseToken = state.pulseToken,
                    isAccentPulse = state.lastPulseAccent,
                    isPlaying = state.isPlaying,
                    modifier = Modifier
                        .widthIn(max = 336.dp)
                        .padding(horizontal = 4.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NudgeButton(label = "-5") {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNudgeBpm(-5)
                    }
                    NudgeIconButton(icon = Icons.Rounded.Remove, contentDescription = "Decrease BPM") {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNudgeBpm(-1)
                    }
                    NudgeIconButton(icon = Icons.Rounded.Add, contentDescription = "Increase BPM") {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNudgeBpm(1)
                    }
                    NudgeButton(label = "+5") {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNudgeBpm(5)
                    }
                }
            }

            // 4. Time Signature & Sound Kit Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ControlCard(
                    title = "TIME SIG",
                    value = state.timeSignature.toString(),
                    icon = Icons.Rounded.MusicNote,
                    onClick = { showTimeSigSheet = true },
                    modifier = Modifier.weight(1f)
                )
                ControlCard(
                    title = "SOUND",
                    value = state.soundKit.displayName,
                    icon = Icons.Rounded.GraphicEq,
                    onClick = { showSoundSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }

            // 5. Bottom Transport Row: TAP | PLAY/STOP | SUBDIVISION
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Tap Tempo button
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PulseColors.Surface,
                    border = BorderStroke(1.dp, PulseColors.BorderStrong),
                    modifier = Modifier
                        .width(88.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTapTempo()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "TAP",
                            color = PulseColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                    }
                }

                // Primary Play / Stop Button
                val playBg by animateColorAsState(
                    targetValue = if (state.isPlaying) PulseColors.TextPrimary else PulseColors.Accent,
                    animationSpec = tween(180),
                    label = "playBg"
                )
                val playTint by animateColorAsState(
                    targetValue = if (state.isPlaying) PulseColors.Background else Color(0xFF1A0D02),
                    animationSpec = tween(180),
                    label = "playTint"
                )
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .shadow(
                            elevation = if (state.isPlaying) 22.dp else 14.dp,
                            shape = CircleShape,
                            ambientColor = PulseColors.Accent,
                            spotColor = PulseColors.Accent
                        )
                        .clip(CircleShape)
                        .background(playBg)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePlayback()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Stop" else "Start",
                        tint = playTint,
                        modifier = Modifier.size(40.dp)
                    )
                }

                // Subdivision cycle button
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (state.subdivision.pulsesPerBeat > 1) PulseColors.AccentSoft else PulseColors.Surface,
                    border = BorderStroke(
                        1.dp,
                        if (state.subdivision.pulsesPerBeat > 1) PulseColors.Accent else PulseColors.BorderStrong
                    ),
                    modifier = Modifier
                        .width(88.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleSubdivision()
                        }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = state.subdivision.symbol,
                            color = if (state.subdivision.pulsesPerBeat > 1) PulseColors.Accent else PulseColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.subdivision.label,
                            color = PulseColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showTimeSigSheet) {
        TimeSignatureSheet(
            current = state.timeSignature,
            onSelect = onTimeSignatureChange,
            onDismiss = { showTimeSigSheet = false }
        )
    }

    if (showSoundSheet) {
        SoundKitSheet(
            current = state.soundKit,
            volume = state.volume,
            onSelect = onSoundKitChange,
            onVolumeChange = onVolumeChange,
            onDismiss = { showSoundSheet = false }
        )
    }
}

@Composable
private fun BeatIndicatorStrip(
    accents: List<BeatAccent>,
    activeBeat: Int,
    isPlaying: Boolean,
    onCycleBeat: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val compact = accents.size > 7
        val spacing = if (compact) 6.dp else 10.dp
        accents.forEachIndexed { index, accent ->
            val isActive = isPlaying && activeBeat == index
            val baseHeight = when (accent) {
                BeatAccent.ACCENT -> 28.dp
                BeatAccent.NORMAL -> 20.dp
                BeatAccent.MUTED -> 10.dp
            }
            val height by animateDpAsState(
                targetValue = if (isActive) baseHeight + 10.dp else baseHeight,
                animationSpec = tween(durationMillis = 80),
                label = "beatHeight"
            )
            val width = if (compact) 18.dp else 28.dp
            val color by animateColorAsState(
                targetValue = when {
                    isActive && accent == BeatAccent.ACCENT -> PulseColors.Accent
                    isActive && accent == BeatAccent.NORMAL -> PulseColors.TextPrimary
                    isActive && accent == BeatAccent.MUTED -> PulseColors.BorderStrong
                    accent == BeatAccent.ACCENT -> PulseColors.Accent.copy(alpha = 0.45f)
                    accent == BeatAccent.NORMAL -> PulseColors.BorderStrong
                    else -> PulseColors.InactiveTrack
                },
                animationSpec = tween(durationMillis = 80),
                label = "beatColor"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = spacing / 2)
                    .width(width)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onCycleBeat(index) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(if (compact) 10.dp else 14.dp)
                        .height(height)
                        .clip(RoundedCornerShape(7.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun NudgeButton(label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = PulseColors.Surface,
        border = BorderStroke(1.dp, PulseColors.Border),
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = PulseColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun NudgeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = PulseColors.SurfaceElevated,
        border = BorderStroke(1.dp, PulseColors.BorderStrong),
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = PulseColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun ControlCard(
    title: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PulseColors.Surface,
        border = BorderStroke(1.dp, PulseColors.Border),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PulseColors.AccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = PulseColors.Accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    color = PulseColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    color = PulseColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
