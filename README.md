# VoiceFX Studio

Android audio editor with a dark neon-purple interface.

## Features
- Pick an audio file using Android's document picker.
- Preview playback with pitch and speed controls.
- Export processed audio as MP3, WAV, or M4A.
- Audio processing is performed locally with FFmpegKit.

## Build
The GitHub Actions workflow builds a debug APK on every push to `main`, and can also be started manually from the Actions tab.

After a successful run:
1. Open **Actions** in this repository.
2. Open the latest **Build VoiceFX Studio APK** run.
3. Download the **VoiceFX-Studio-debug** artifact.
4. Extract the ZIP and install `app-debug.apk` on an Android device.

## Notes
- Requires Android 7.0 (API 24) or newer.
- The preview uses Android playback parameters. Export applies FFmpeg audio filters and encoders.
- The APK is a debug build and is not signed for Play Store release.
- FFmpegKit is a third-party dependency; verify its licensing and distribution terms before publishing.
