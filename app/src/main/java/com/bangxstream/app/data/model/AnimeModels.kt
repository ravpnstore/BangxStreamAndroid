package com.bangxstream.app.data.model

import kotlinx.serialization.Serializable

enum class SourceId(val label: String) {
    OPLOVERZ("Oploverz")
    // Siap ditambahkan nanti: OTAKUDESU("Otakudesu"), KURAMANIME("Kuramanime")
}

@Serializable
data class ApiResponse<T>(
    val statusCode: Int = 200,
    val statusMessage: String = "",
    val message: String = "",
    val data: T? = null,
    val pagination: Pagination? = null
)

@Serializable
data class Pagination(
    val currentPage: Int? = null,
    val prevPage: Int? = null,
    val hasPrevPage: Boolean = false,
    val nextPage: Int? = null,
    val hasNextPage: Boolean = false,
    val totalPages: Int? = null
)

data class HomeData(
    val popularToday: List<HomeEpisodeCard>,
    val latestRelease: List<HomeEpisodeCard>
)

data class HomeEpisodeCard(
    val title: String,
    val seriesName: String,
    val poster: String,
    val type: String,
    val episode: String,
    val episodeId: String,
    val status: String = "",
    val score: String = "",
    val releaseTime: String = "",
    val genres: List<String> = emptyList()
)

data class AnimeSearchCard(
    val title: String,
    val slug: String,
    val poster: String,
    val type: String,
    val status: String
)

data class ScheduleDay(
    val day: String,
    val animeList: List<ScheduleAnimeCard>
)

data class ScheduleAnimeCard(
    val title: String,
    val slug: String,
    val poster: String,
    val day: String,
    val status: String,
    val episode: String
)

data class AnimeDetails(
    val slug: String,
    val title: String,
    val poster: String,
    val status: String,
    val studio: String,
    val duration: String,
    val season: String,
    val type: String,
    val rating: String,
    val releasedOn: String,
    val updatedOn: String,
    val synopsis: String,
    val genres: List<String>,
    val episodeList: List<EpisodeItem>
)

data class EpisodeItem(
    val episode: String,
    val title: String,
    val date: String,
    val episodeId: String
)

data class EpisodeDetails(
    val episodeId: String,
    val title: String,
    val episodeNumber: String,
    val seriesName: String,
    val seriesSlug: String,
    val streamingUrl: String,
    val releasedOn: String,
    val hasPrevEpisode: Boolean,
    val prevEpisodeId: String?,
    val hasNextEpisode: Boolean,
    val nextEpisodeId: String?,
    val downloadFormats: List<DownloadFormat>
)

data class DownloadFormat(
    val title: String,
    val qualities: List<DownloadQuality>
)

data class DownloadQuality(
    val title: String,
    val size: String = "",
    val links: List<DownloadLink>
)

data class DownloadLink(
    val title: String,
    val url: String
)

@Serializable
data class BookmarkItem(
    val slug: String,
    val title: String,
    val poster: String,
    val type: String = "",
    val status: String = "",
    val source: String = SourceId.OPLOVERZ.name,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
data class HistoryItem(
    val episodeId: String,
    val episodeTitle: String,
    val episodeNumber: String = "",
    val seriesSlug: String = "",
    val seriesName: String = "",
    val poster: String = "",
    val source: String = SourceId.OPLOVERZ.name,
    val watchedAt: Long = System.currentTimeMillis()
)
