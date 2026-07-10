# NextUp Project Context

## App

- Name: NextUp
- Studio: Smithware Studios
- Package: `com.smithware.nextup`
- Repo: `https://github.com/BadBagger/nextup`
- Current release target: `v0.1.1-smart-picker`
- Release signing: local-only `keystore.properties`; release builds use the external JKS under `C:\Users\KyleB\.smithware\signing\com.smithware.nextup\`.

## v0.1.0-mvp

NextUp is a universal personal media queue app. It lets users track movies, TV
shows, anime, books, manga, comics, podcasts, audiobooks, YouTube series,
documentaries, articles, games, and other media in one organized place.

Core promise: "Save it now. Pick it later."

Secondary promise: "One queue for everything you want to watch, read, hear, or
play."

The MVP includes Home, Add Item, Queue, Continue, Finished, Lists, What's Next?,
Stats, and Settings screens. Storage is local-first with Room for media items
and DataStore for app settings. Add Item is manual-first and useful with only a
title and media type. No internet metadata lookup, account, cloud service, or
paid API is required.

## Boundaries

NextUp is not a social media app, review community, or clone of Letterboxd,
Goodreads, Trakt, MyAnimeList, or another platform. Future metadata APIs should
plug into the repository layer without replacing manual local entry.

## v0.1.1-smart-picker

Adds a rule-based What's Next picker. Users can filter by media type, time
available, mood, priority mode, and status mode. The picker shows one main
recommendation with a local explanation, tags, platform/source, and Start, Pick
another, and Save for later actions. Scoring considers priority, age in backlog,
mood match, time fit, media type, recent ignores, and in-progress state. No AI
or network metadata lookup is used.
