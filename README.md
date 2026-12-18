# Audiocular D07 Audio Engine

Android starter project for USB DAC detection and high-quality local audio playback.

## Download the complete project

- [D07_Audio_Engine_Replit.zip](D07_Audio_Engine_Replit.zip)

## Build

Extract the ZIP, open the project in an Android-compatible build environment, and run:

```bash
./gradlew assembleDebug
```

The debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Current scope

This is a starter implementation. It includes USB DAC detection, local WAV playback and Android USB output routing. It does not implement a native exclusive USB Audio Class driver or system-wide interception of audio from other apps. Bit-perfect output depends on Android version and audio HAL support and must be verified on the target device.

See `REPLIT_AGENT_PROMPT.md` in the ZIP for the Replit Agent build instructions.
