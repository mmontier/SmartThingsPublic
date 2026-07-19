# Classroom Picker — Android

Native Android version of the Classroom Picker web app: record each
student saying their name, then pick students at random (or build random
teams) by playing the clips back. Recordings live only in memory — a
fresh start every class, by design.

Built with Kotlin + Jetpack Compose. No network access, no analytics,
no storage: the only permission is the microphone.

## Features

- **Add participant** — beep cue, then exactly 1.5 s of recording;
  leading/trailing silence is trimmed automatically
- **Random** — plays a random participant's clip (repeats allowed)
- **Next** — random pick that skips the last 3 picks
- **Manage participants** — preview, re-record, delete, clear all
- **Build Teams** — shuffles everyone into up to 3 groups; tap a group
  to hear its members' names with a 1-second gap between clips

## Getting the APK

Every push that touches this folder runs the **Build Classroom Picker
APK** GitHub Actions workflow. Open the run, download the
`classroom-picker-apk` artifact, unzip it, and sideload `app-debug.apk`
onto your phone (you'll need to allow installs from your browser/files
app the first time).

The build is signed with the committed debug keystore, so newer builds
install directly over older ones.

## Building locally

Open `classroom-picker-android/` in Android Studio, or run:

```sh
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.
