# ZeroCall

A native Android (Kotlin + Jetpack Compose) customizable fake-call app designed to help introverts gracefully step out of awkward or draining conversations.

## Features

- **Customizable Caller Presets**: Set a custom caller photo (or color initials avatar), caller name, subtitle/phone number, ringtone (system ringtone picker or custom audio file), vibration pattern (`Standard`, `Heartbeat`, `Rapid`, `None`), and optional in-call voice audio clip.
- **Switchable Call Screen Themes**: Choose between **iOS** and **Android / Pixel** incoming and active call screens globally or per caller preset.
- **Delayed Escape Timers & Stealth Mode**: Trigger immediately or schedule a `5s`, `15s`, `30s`, `1m`, or custom countdown with an optional stealth dim screen and discreet notification.
- **Realistic Call Behavior**:
  - Follows system ringer volume and mode (`Normal`, `Vibrate`, `Silent`) by default, with an optional volume override in Settings.
  - Lock-screen wake via Full-Screen Intent notification.
  - Hardware Volume Down/Up silences ringing without hanging up.
  - Active call UI with live timer, Mute, DTMF Keypad, Speaker/Earpiece audio routing, and ear-proximity screen-off support.

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3, Navigation 3
- **Persistence**: `kotlinx-serialization-json` + Jetpack DataStore Preferences
- **Media & Hardware**: `MediaPlayer`, `AudioManager`, `RingtoneManager`, `ToneGenerator`, `MediaRecorder`, `VibratorManager`, `PowerManager` proximity wake lock, Coil (`coil-compose`)

## Building

1. Open in Android Studio or build via Gradle:
   ```bash
   ./gradlew assembleDebug
   ```
2. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
3. Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
