package com.antigravity.metronome.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PulseColors {
    val Background = Color(0xFF0B0D12)
    val Surface = Color(0xFF141821)
    val SurfaceElevated = Color(0xFF1B212E)
    val Border = Color(0xFF252C3B)
    val BorderStrong = Color(0xFF333D52)
    val Accent = Color(0xFFFF8A3D)
    val AccentSoft = Color(0x28FF8A3D)
    val AccentGlow = Color(0x66FF8A3D)
    val Teal = Color(0xFF2DD4BF)
    val TextPrimary = Color(0xFFF4F6FA)
    val TextSecondary = Color(0xFF8C96AA)
    val TextMuted = Color(0xFF535D73)
    val InactiveTrack = Color(0xFF1F2635)
    val TunedGreen = Color(0xFF22C55E)
    val TunedGreenSoft = Color(0x2622C55E)
    val OutOfTuneRed = Color(0xFFEF4444)
    val OutOfTuneRedSoft = Color(0x26EF4444)
}

private val PulseColorScheme = darkColorScheme(
    primary = PulseColors.Accent,
    onPrimary = Color(0xFF1A0D02),
    secondary = PulseColors.Teal,
    background = PulseColors.Background,
    onBackground = PulseColors.TextPrimary,
    surface = PulseColors.Surface,
    onSurface = PulseColors.TextPrimary,
    surfaceVariant = PulseColors.SurfaceElevated,
    onSurfaceVariant = PulseColors.TextSecondary,
    outline = PulseColors.Border
)

@Composable
fun PulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PulseColorScheme,
        content = content
    )
}
