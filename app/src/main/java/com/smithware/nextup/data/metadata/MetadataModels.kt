package com.smithware.nextup.data.metadata

import com.smithware.nextup.data.MediaType

data class MetadataSearchQuery(
    val title: String,
    val mediaType: MediaType
)

data class MediaMetadata(
    val title: String,
    val year: Int = 0,
    val creator: String = "",
    val description: String = "",
    val posterImage: String = "",
    val genre: String = "",
    val runtime: Int = 0,
    val externalIds: List<String> = emptyList(),
    val sourceProvider: String = "",
    val lastRefreshed: Long = System.currentTimeMillis()
)

interface MovieMetadataProvider {
    suspend fun searchMovies(query: MetadataSearchQuery): List<MediaMetadata>
}

interface BookMetadataProvider {
    suspend fun searchBooks(query: MetadataSearchQuery): List<MediaMetadata>
}

interface PodcastMetadataProvider {
    suspend fun searchPodcasts(query: MetadataSearchQuery): List<MediaMetadata>
}

interface MangaMetadataProvider {
    suspend fun searchManga(query: MetadataSearchQuery): List<MediaMetadata>
}

interface GameMetadataProvider {
    suspend fun searchGames(query: MetadataSearchQuery): List<MediaMetadata>
}

interface ArticleMetadataProvider {
    suspend fun searchArticles(query: MetadataSearchQuery): List<MediaMetadata>
}

interface MediaMetadataRepository {
    suspend fun search(query: MetadataSearchQuery): List<MediaMetadata>
}
