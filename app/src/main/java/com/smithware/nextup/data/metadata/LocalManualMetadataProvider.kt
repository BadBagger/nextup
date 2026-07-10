package com.smithware.nextup.data.metadata

import com.smithware.nextup.data.MediaType

class LocalManualMetadataProvider :
    MediaMetadataRepository,
    MovieMetadataProvider,
    BookMetadataProvider,
    PodcastMetadataProvider,
    MangaMetadataProvider,
    GameMetadataProvider,
    ArticleMetadataProvider {

    private val demoMetadata = listOf(
        MediaMetadata(
            title = "Cozy Mystery Night",
            year = 2024,
            creator = "Demo Studio",
            description = "A local demo movie entry for testing metadata correction without internet.",
            genre = "Cozy, Mystery",
            runtime = 104,
            externalIds = listOf("local-demo:movie-cozy-mystery-night"),
            sourceProvider = providerName
        ),
        MediaMetadata(
            title = "Readable Systems",
            year = 2023,
            creator = "A. Local Author",
            description = "A demo book metadata record with pages stored in runtime/pages.",
            genre = "Education, Technology",
            runtime = 320,
            externalIds = listOf("local-demo:book-readable-systems"),
            sourceProvider = providerName
        ),
        MediaMetadata(
            title = "Queue Craft Weekly",
            year = 2026,
            creator = "Local Podcast Network",
            description = "A demo podcast result for offline lookup testing.",
            genre = "Productivity",
            runtime = 48,
            externalIds = listOf("local-demo:podcast-queue-craft-weekly"),
            sourceProvider = providerName
        )
    )

    override suspend fun search(query: MetadataSearchQuery): List<MediaMetadata> =
        when (query.mediaType) {
            MediaType.Movie, MediaType.TvShow, MediaType.Anime, MediaType.Documentary, MediaType.YouTube -> searchMovies(query)
            MediaType.Book, MediaType.Audiobook -> searchBooks(query)
            MediaType.Podcast -> searchPodcasts(query)
            MediaType.Manga, MediaType.Comic -> searchManga(query)
            MediaType.Game -> searchGames(query)
            MediaType.Article -> searchArticles(query)
            MediaType.Other -> manualFallback(query)
        }

    override suspend fun searchMovies(query: MetadataSearchQuery): List<MediaMetadata> = findDemo(query)
    override suspend fun searchBooks(query: MetadataSearchQuery): List<MediaMetadata> = findDemo(query)
    override suspend fun searchPodcasts(query: MetadataSearchQuery): List<MediaMetadata> = findDemo(query)
    override suspend fun searchManga(query: MetadataSearchQuery): List<MediaMetadata> = manualFallback(query)
    override suspend fun searchGames(query: MetadataSearchQuery): List<MediaMetadata> = manualFallback(query)
    override suspend fun searchArticles(query: MetadataSearchQuery): List<MediaMetadata> = manualFallback(query)

    private fun findDemo(query: MetadataSearchQuery): List<MediaMetadata> {
        val search = query.title.trim().lowercase()
        return demoMetadata.filter { search.isNotBlank() && it.title.lowercase().contains(search) }
            .ifEmpty { manualFallback(query) }
    }

    private fun manualFallback(query: MetadataSearchQuery): List<MediaMetadata> =
        listOf(
            MediaMetadata(
                title = query.title.trim(),
                sourceProvider = providerName,
                description = "Manual local metadata shell. Edit these fields anytime.",
                externalIds = listOf("manual:${query.mediaType.name}:${query.title.trim().lowercase().replace(" ", "-")}")
            )
        ).filter { it.title.isNotBlank() }

    companion object {
        const val providerName = "LocalManualMetadataProvider"
    }
}
