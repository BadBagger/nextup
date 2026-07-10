# NextUp

NextUp is a local-first Android media queue app for Smithware Studios.

Tagline: Save it now. Pick it later.

## What is included

- Kotlin + Jetpack Compose + Material 3 Android app
- Room database for local media queue storage
- DataStore preferences for default status, default priority, and archive visibility
- Home, Add Item, Queue, Continue, Finished, Lists, What's Next?, Stats, and Settings screens
- Manual-first add flow that only requires a title and media type
- Filters for media type, status, priority, mood, search, and multiple sort modes
- Local recommendation logic for choosing a Next Up item
- Smart What's Next picker with local scoring for mood, time, priority, age, status, and recent skips
- No login, no cloud requirement, no paid APIs, and no metadata lookup requirement

## Product stance

NextUp is personal organization software. It is not a social media app, review community, or clone of a media platform.

## Privacy stance

Your queue stays on this device. NextUp v1 does not upload watchlists, reading lists, notes, ratings, recommendations, or media history.

## Build

On this Windows machine:

```powershell
$env:JAVA_HOME='C:\Users\KyleB\Documents\Codex\2026-07-04\build-a-native-android-app-using\.local-jdk\jdk-17.0.19+10'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat :app:assembleDebug
```

The debug APK is generated at:

```text
app\build\outputs\apk\debug\app-debug.apk
```
