# RopeFlow

A **Kinetic Dark** native Android jump rope interval timer (Kotlin + Jetpack Compose) built for OnePlus 15 and modern OLED Android devices.

## Features
- **Kinetic Dark OLED UI:** True black (`#070709`), Electric Lime / Safety Orange work accent, Recovery Cyan rest atmosphere, `48dp` minimum touch targets, concentric radii, and a safe-exit confirmation sheet.
- **3/4 Vector Move Loops (No Videos Needed):** 6 procedural Compose `Canvas` animations (*Boxer Step*, *Criss-Cross*, *High Knees*, *Double Under*, *Side Swing*, *Basic Bounce*) with depth-shaded back limbs, glowing rope trails, and floor beat pulses.
- **Rest "Up Next" Move Roulette:** Preview the next move during rest, swipe or tap to swap tricks, and mark moves *Too hard* or *Got it*.
- **Spotify Control + Voice Ducking:** Controls your active Spotify session (play/pause, next track) via Android `AudioManager` and uses `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` so Text-to-Speech cues lower Spotify smoothly without pausing it.
- **Screen Wake Lock + Haptics:** Keeps your screen awake during sessions and fires crisp haptic ticks on `3… 2… 1` and phase transitions.

## Install on Your OnePlus 15 (Fastest — No Android Studio Needed)
1. Open the **Actions** tab in this GitHub repository.
2. Click the latest **Build Android APK** workflow run.
3. Download the **`ropeflow-debug-apk`** artifact on your OnePlus 15, unzip it, and tap `app-debug.apk` to install.

## Local Build (Optional)
Open this folder in **Android Studio**, connect your OnePlus 15 via USB or Wireless Debugging, and click **Run**, or build from CLI with:
```bash
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
