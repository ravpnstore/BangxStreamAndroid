package com.bangxstream.app.data.remote.dto

import kotlinx.serialization.Serializable
import java.net.URI

/**
 * Mengambil slug terakhir dari URL penuh oploverz,
 * contoh: "https://oploverz.am/one-piece-episode-1180-subtitle-indonesia/"
 * -> "one-piece-episode-1180-subtitle-indonesia"
 */
fun String.extractSlug(): String {
    val cleaned = this.trim().trimEnd('/')
    if (cleaned.isEmpty()) return ""
    return runCatching {
        val path = URI(cleaned).path ?: cleaned
        path.trim('/').substringAfterLast('/')
    }.getOrElse {
        cleaned.substringAfterLast('/')
    }
}

/**
 * Membersihkan teks seriesName dari response /oploverz/home yang kadang
 * masih mengandung karakter tab & judul episode berulang.
 */
fun String.cleanSeriesName(fallback: String): String {
    val cleaned = this.substringBefore('\t').replace(Regex("\\s+"), " ").trim()
    return cleaned.ifEmpty { fallback.trim() }
}

@Serializable
data class OploverzHomeDto(
    val popularToday: OploverzPopularWrapperDto = OploverzPopularWrapperDto(),
    val latestRelease: OploverzLatestWrapperDto = OploverzLatestWrapperDto()
)

@Serializable
data class OploverzPopularWrapperDto(
    val animeList: List<OploverzPopularCardDto> = emptyList()
)

@Serializable
data class OploverzLatestWrapperDto(
    val animeList: List<OploverzLatestCardDto> = emptyList()
)

@Serializable
data class OploverzPopularCardDto(
    val title: String = "",
    val poster: String = "",
    val type: String = "",
    val episode: String = "",
    val seriesName: String = "",
    val href: String = ""
)

@Serializable
data class OploverzLatestCardDto(
    val title: String = "",
    val poster: String = "",
    val type: String = "",
    val episode: String = "",
    val status: String = "",
    val score: String = "",
    val genres: List<String> = emptyList(),
    val releaseTime: String = "",
    val seriesName: String = "",
    val href: String = ""
)

@Serializable
data class OploverzScheduleDto(
    val scheduleList: List<OploverzScheduleDayDto> = emptyList()
)

@Serializable
data class OploverzScheduleDayDto(
    val day: String = "",
    val animeList: List<OploverzScheduleCardDto> = emptyList()
)

@Serializable
data class OploverzScheduleCardDto(
    val title: String = "",
    val poster: String = "",
    val slug: String = "",
    val href: String = "",
    val day: String = "",
    val status: String = "",
    val episode: String = ""
)

@Serializable
data class OploverzSearchDto(
    val animeList: List<OploverzSearchCardDto> = emptyList()
)

@Serializable
data class OploverzSearchCardDto(
    val title: String = "",
    val poster: String = "",
    val type: String = "",
    val status: String = "",
    val slug: String = "",
    val href: String = ""
)

@Serializable
data class OploverzAnimeDetailsWrapperDto(
    val details: OploverzAnimeDetailsDto = OploverzAnimeDetailsDto()
)

@Serializable
data class OploverzAnimeDetailsDto(
    val title: String = "",
    val poster: String = "",
    val status: String = "",
    val studio: String = "",
    val duration: String = "",
    val season: String = "",
    val type: String = "",
    val rating: String = "",
    val releasedOn: String = "",
    val updatedOn: String = "",
    val synopsis: OploverzSynopsisDto = OploverzSynopsisDto(),
    val genres: List<String> = emptyList(),
    val episodeList: List<OploverzEpisodeItemDto> = emptyList()
)

@Serializable
data class OploverzSynopsisDto(
    val paragraphList: List<String> = emptyList()
)

@Serializable
data class OploverzEpisodeItemDto(
    val episode: String = "",
    val title: String = "",
    val date: String = "",
    val href: String = ""
)

@Serializable
data class OploverzEpisodeDetailsWrapperDto(
    val details: OploverzEpisodeDetailsDto = OploverzEpisodeDetailsDto()
)

@Serializable
data class OploverzEpisodeDetailsDto(
    val title: String = "",
    val episodeNumber: String = "",
    val seriesName: String = "",
    val seriesSlug: String = "",
    val seriesHref: String = "",
    val streamingUrl: String = "",
    val releasedOn: String = "",
    val hasPrevEpisode: Boolean = false,
    val prevEpisode: OploverzNavLinkDto? = null,
    val hasNextEpisode: Boolean = false,
    val nextEpisode: OploverzNavLinkDto? = null,
    val download: List<OploverzFormatDto> = emptyList()
)

@Serializable
data class OploverzNavLinkDto(
    val title: String = "",
    val href: String = ""
)

@Serializable
data class OploverzFormatDto(
    val title: String = "",
    val qualityList: List<OploverzQualityDto> = emptyList()
)

@Serializable
data class OploverzQualityDto(
    val title: String = "",
    val size: String = "",
    val urlList: List<OploverzUrlDto> = emptyList()
)

@Serializable
data class OploverzUrlDto(
    val title: String = "",
    val url: String = ""
)
