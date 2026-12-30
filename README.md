# Pulse Metronome, Tuner & Fretboard

A sleek native Android **metronome, chromatic tuner, and guitar fretboard** app built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Features

### Metronome
- **Big Rotary Tempo Dial** — Drag smoothly around the dial (30–260 BPM) with relative angle tracking, perimeter tick marks, glowing amber arc, haptic ticks, and beat pulse feedback.
- **Sample-Accurate Audio Engine** — Continuous streaming 44.1 kHz mono PCM via `AudioTrack` on a high-priority audio thread.
- **5 Synthesized Sound Kits** — Woodblock, Click, Beep, Rimshot, and Cowbell (no external audio assets required), with live preview and volume control.
- **Time Signatures & Accents** — Presets (`2/4`, `3/4`, `4/4`, `5/4`, `6/8`, `7/8`, `9/8`, `12/8`) plus custom beats (`1–12`) and beat units (`1/2`, `1/4`, `1/8`, `1/16`). Tap any beat indicator bar to cycle **Accent → Normal → Muted**.
- **Practice Tools** — Tap Tempo, subdivisions (`1/4`, `1/8`, triplet, `1/16`), quick mute toggle, and automatic keep-screen-on while playing.

### Chromatic Tuner (`A4 = 440 Hz`)
- **Responsive YIN Pitch Detection** — Uses the YIN algorithm (cumulative mean normalized difference + parabolic interpolation) over an overlapping 44.1 kHz sliding window (`4096` samples / `1024` hop), with median filtering and adaptive smoothing for accurate, octave-error-resistant tracking (`55 Hz – 1400 Hz`).
- **Clear Visual Feedback** — Arc needle gauge (`-50` to `+50` cents) with a green center sweet spot (`±5 ct`) and **♭ FLAT** / **SHARP ♯** directional indicators.
- **Color-Coded Note Display** — Large note + octave readout turns **red** when out of pitch (`TOO LOW` / `TOO HIGH`) and **green** when tuned (`IN TUNE`), alongside live frequency, cents deviation, and target Hz readouts.
- **On-Device Microphone Capture** — Requests `RECORD_AUDIO` at runtime, processes audio strictly locally, shows a live input level bar, and automatically stops the mic when switching tabs or backgrounding the app.

### Guitar Fretboard (24 Frets)
- **White 24-Fret Scrollable Board** — Centered 2/3-width white fretboard displaying frets `0–24` across all 6 strings with graduated string thicknesses, dark nut bar, inlay dots (`3, 5, 7, 9, 15, 17, 19, 21`, double at `12` and `24`), and fret numbers. Only **12 frets are visible at a time** with smooth vertical scrolling and a pinned string-tuning header.
- **Scales & Audio Preview** — 8 scales (`Major`, `Minor`, `Min Pent`, `Maj Pent`, `Blues`, `Dorian`, `Mixolydian`, `Harm Minor`) across the entire 24-fret neck with **root notes highlighted in amber**, plus a compact **Play / Stop** button next to the scale name that plays all scale notes ascending through the octave with a synthesized plucked tone.
- **Dynamic Tunings** — 8 presets (`Standard`, `Drop D`, `Eb Standard`, `D Standard`, `Drop C`, `Open G`, `Open D`, `DADGAD`) plus custom per-string tuning steppers; scales recalculate automatically.

## Build & Test
Requires JDK 17+ and Android SDK (API 35).

```bash
# Run unit tests (29 tests covering models, synthesis, ViewModel, pitch detection, and fretboard logic)
gradle testDebugUnitTest

# Compile debug APK
gradle assembleDebug
```

The compiled APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
