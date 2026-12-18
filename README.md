# Audiocular D07 Audio Engine

Android USB-audio diagnostic app with local PCM WAV playback, intended for testing the Audiocular D07 when Android exposes it as a USB audio output.

## Download

Use **Code → Download ZIP** on GitHub to download the complete Android Studio project as a ZIP.

## Included

- USB audio output detection through Android's AudioManager.
- Per-app routing of this app's WAV player's AudioTrack to a selected USB output.
- PCM WAV test playback for mono/stereo 16-bit, 24-bit and 32-bit integer PCM (24/32-bit require Android 12 / API 31+).
- On Android 14 / API 34+, queries supported mixer modes and requests BIT_PERFECT only when Android reports an exact matching format.
- Honest status messages when bit-perfect mode is unavailable or rejected.
- No forced upsampling, EQ, loudness normalization or other DSP.

## Important limitations

This is **not** a raw libusb / UAC2 isochronous driver. It uses Android's public audio framework. Whether bit-perfect mixer mode works depends on the phone's USB audio HAL and firmware. The app reports whether Android accepts the request; it does not independently measure the electrical USB stream.

It cannot intercept or reroute YouTube, Spotify, BGMI, Instagram, notifications or other apps. An ordinary third-party APK does not have system-wide audio capture/rerouting access. The mixer preference applies only to this app's own playback.

## Build requirements

- JDK 17+
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Gradle 8.9 (the included gradlew bootstrap script downloads it if needed)

Run from the repository root:

```bash
./gradlew assembleDebug
```

The APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

Run `./build.sh` to build and verify that the APK exists. See `REPLIT_AGENT_PROMPT.md` for Replit Agent setup instructions.

## License

MIT. See `LICENSE`.
