# NextUp

NextUp is a local-first Android media queue app for Smithware Studios.

Tagline: Save it now. Pick it later.

## What is included

- Kotlin + Jetpack Compose + Material 3 Android app
- Room database for local media queue storage
- DataStore preferences for defaults, archive visibility, and optional reminder controls
- Home, Add Item, Queue, Continue, Finished, Lists, What's Next?, Stats, and Settings screens
- Manual-first add flow that only requires a title and media type
- Filters for media type, status, priority, mood, search, and multiple sort modes
- Local recommendation logic for choosing a Next Up item
- Smart What's Next picker with local scoring for mood, time, priority, age, status, and recent skips
- Progress tracking for long media with percent, episodes, season/episode, pages, chapters, volumes, hours/minutes, and custom labels
- Custom lists and collections with pinning, archiving, notes, item membership, filters, and manual reordering
- Recommendation source tracking for friends, family, coworkers, online sources, personal finds, links, and source notes
- Future metadata lookup architecture with provider interfaces, local manual/demo metadata, editable imported fields, and no internet requirement
- Personal stats and backlog insights with time/media filters, playful insight cards, finished-by-type breakdowns, priority backlog, ratings, and streaks
- Optional local Android reminder notifications with permission handling, quiet hours, frequency, weekly caps, tone, reminder types, and a Settings test notification
- Personal notes and reviews with private notes, quotes, thoughts, where-left-off notes, spoiler hiding, ratings, recommendations, favorites, and rewatch/reread flags
- Fair mock premium model with Settings feature comparison, placeholder monthly/yearly/lifetime plans, restore placeholder, and local-only premium flag
- No login, no cloud requirement, no paid APIs, and no metadata lookup requirement

## Product stance

NextUp is personal organization software. It is not a social media app, review community, or clone of a media platform.

Metadata lookup is optional architecture only in this MVP. Manual entry remains the primary path, and local demo/manual metadata is used until real providers are added behind the provider interfaces.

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
