# Pulse Metronome

A sleek native Android metronome app built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Features
- **Big Rotary Tempo Dial** — Drag smoothly around the dial (30–260 BPM) with relative angle tracking, perimeter tick marks, glowing amber arc, haptic ticks, and beat pulse feedback.
- **Sample-Accurate Audio Engine** — Continuous streaming 44.1 kHz mono PCM via `AudioTrack` on a high-priority audio thread.
- **5 Synthesized Sound Kits** — Woodblock, Click, Beep, Rimshot, and Cowbell (no external audio assets required), with live preview and volume control.
- **Time Signatures & Accents** — Presets (`2/4`, `3/4`, `4/4`, `5/4`, `6/8`, `7/8`, `9/8`, `12/8`) plus custom beats (`1–12`) and beat units (`1/2`, `1/4`, `1/8`, `1/16`). Tap any beat indicator bar to cycle **Accent → Normal → Muted**.
- **Practice Tools** — Tap Tempo, subdivisions (`1/4`, `1/8`, triplet, `1/16`), quick mute toggle, and automatic keep-screen-on while playing.

## Build
Requires JDK 17+ and Android SDK (API 35).

```bash
gradle assembleDebug
```

The compiled APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
