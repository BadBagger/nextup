# NextUp Project Context

## App

- Name: NextUp
- Studio: Smithware Studios
- Package: `com.smithware.nextup`
- Repo: `https://github.com/BadBagger/nextup`
- Current release target: `v0.1.9-premium-model`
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

## v0.1.2-progress-tracking

Adds structured progress tracking for long media. Items now support progress
type, current progress, total progress, progress label, and last-updated time.
The Continue screen shows progress bars, plus/minus controls, fast progress
editing, Continue, Mark finished, Pause, and Drop actions. Finishing an item
prompts for rating and notes before moving it to Finished.

## v0.1.3-custom-lists

Adds custom lists and collections for organizing media beyond type and status.
Users can create, rename, pin, archive, and annotate lists; add and remove
media items; filter a selected list by media type or status; reorder list items;
and see or change which lists an item belongs to from media cards. The free MVP
allows 12 active lists, with unlimited/shared/template lists deferred to a
future premium layer.

## v0.1.4-recommendation-source

Adds structured recommendation source tracking. Items can store who or what
recommended them, source type, optional source link, and source note. Add Item
includes "Who or what recommended this?", item cards show "Recommended by" or
"Found on" context, search includes recommendation text, and Queue filters can
show friend recommendations, online recommendations, or personal finds.

## v0.1.5-metadata-ready

Prepares NextUp for future metadata lookup without requiring internet. Adds
metadata provider interfaces for movies, books, podcasts, manga, games, and
articles, a `MediaMetadataRepository` abstraction, and a local manual/demo
provider for MVP. Media items now have editable metadata fields for title, year,
creator, description, poster/cover image, genre, runtime/pages/episodes,
external IDs, source provider, and last refreshed. Add Item can search local
demo metadata, and item cards include a correction editor so imported metadata
can always be changed manually later.

## v0.1.6-stats-insights

Adds a richer Stats screen with all-time, this-month, this-year, and media-type
filters. Stats include total backlog, in progress, finished this week/month/year,
finished by media type, most common media type, oldest backlog item, highest
priority backlog items, dropped count, average rating, and optional completion
streak. Insight cards use playful, low-pressure wording such as movie backlog
counts, oldest saved item age, monthly book finishes, and gentle "finish
something before adding more" nudges.

## v0.1.7-reminders-nudges

Adds optional local Android reminder notifications. Settings now includes
enable/disable controls, notification permission handling, reminder frequency,
max reminders per week, quiet hours, tone selection, reminder type toggles, and
a test notification button. Reminder checks are inexact and local-only; they
respect quiet hours and weekly caps, choose from the user's own queue, and keep
the new episode reminder as a manual placeholder with no background internet
metadata lookup.

## v0.1.8-notes-reviews

Adds personal notes and reviews without any public or social layer. Finished
items can store rating scale, rating, favorite state, personal review note,
spoiler flag, would-recommend flag, rewatch/reread-someday flag, and finished
date. Items now have a Notes panel with Notes and Review tabs. Notes support
private notes, quotes, thoughts, and where-I-left-off entries, and spoiler notes
are hidden by default until the user taps reveal.

## v0.1.9-premium-model

Adds a fair mock premium model without Google Play Billing. Free keeps unlimited
media entries, basic statuses, basic queue/search/filtering, basic progress,
12 active custom lists, and a basic What's Next picker. Premium mock unlocks
unlimited lists, advanced picker controls, advanced filters, full stats and
insights, advanced reminders, and placeholder power features such as widgets,
backup/export, theme packs, CSV import, shared lists, API-cost metadata lookup,
and future AI cleanup/recommendations. Settings now includes a Premium card
with feature comparison, monthly/yearly/lifetime placeholders, a restore
placeholder, and a local mock premium toggle.
