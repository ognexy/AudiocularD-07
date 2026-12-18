# Replit Agent build instruction

You are preparing an existing Android Studio project. Do not rewrite the application or claim it supports system-wide audio interception.

1. Inspect the project and preserve its Java source and Android manifest.
2. Ensure JDK 17+ is available.
3. Install/configure Android SDK command-line tools if missing, including platform-tools, platforms;android-35, and build-tools;35.0.0. Set ANDROID_HOME or ANDROID_SDK_ROOT correctly and accept required SDK licences.
4. Run ./gradlew assembleDebug from the project root.
5. Fix only actual compilation/build-environment errors. Do not replace the Android audio implementation with placeholder buttons or fake status indicators.
6. Confirm that app/build/outputs/apk/debug/app-debug.apk exists and report the exact path.
7. State clearly that the app routes only its own WAV playback, and that bit-perfect mixer mode is conditional on Android's USB audio HAL. It does not intercept YouTube, Spotify, games, or system sounds.

The intended output is an installable debug APK. Do not add signing keys or secrets to the repository.
