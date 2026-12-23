package com.bangxstream.app.data.repository

import com.bangxstream.app.data.model.AnimeDetails
import com.bangxstream.app.data.model.AnimeSearchCard
import com.bangxstream.app.data.model.DownloadFormat
import com.bangxstream.app.data.model.DownloadLink
import com.bangxstream.app.data.model.DownloadQuality
import com.bangxstream.app.data.model.EpisodeDetails
import com.bangxstream.app.data.model.EpisodeItem
import com.bangxstream.app.data.model.HomeData
import com.bangxstream.app.data.model.HomeEpisodeCard
import com.bangxstream.app.data.model.ScheduleAnimeCard
import com.bangxstream.app.data.model.ScheduleDay
import com.bangxstream.app.data.model.SourceId
import com.bangxstream.app.data.remote.RetrofitProvider
import com.bangxstream.app.data.remote.dto.cleanSeriesName
import com.bangxstream.app.data.remote.dto.extractSlug

class OploverzRepository(
    private val baseUrlProvider: suspend () -> String
) : AnimeSource {

    override val id: SourceId = SourceId.OPLOVERZ

    private suspend fun service() = RetrofitProvider.oploverzService(baseUrlProvider())

    override suspend fun getHome(): HomeData {
        val response = service().getHome()
        val data = response.data ?: throw IllegalStateException(
            response.message.ifEmpty { "Data halaman utama kosong" }
        )
        return HomeData(
            popularToday = data.popularToday.animeList.mapNotNull { card ->
                val epId = card.href.extractSlug()
                if (epId.isEmpty()) return@mapNotNull null
                HomeEpisodeCard(
                    title = card.title,
                    seriesName = card.seriesName.cleanSeriesName(card.title),
                    poster = card.poster,
                    type = card.type,
                    episode = card.episode,
                    episodeId = epId
                )
            },
            latestRelease = data.latestRelease.animeList.mapNotNull { card ->
                val epId = card.href.extractSlug()
                if (epId.isEmpty()) return@mapNotNull null
                HomeEpisodeCard(
                    title = card.title,
                    seriesName = card.seriesName.cleanSeriesName(card.title),
                    poster = card.poster,
                    type = card.type,
                    episode = card.episode,
                    episodeId = epId,
                    status = card.status,
                    score = card.score,
                    releaseTime = card.releaseTime,
                    genres = card.genres
                )
            }
        )
    }

    override suspend fun getSchedule(): List<ScheduleDay> {
        val response = service().getSchedule()
        val data = response.data ?: throw IllegalStateException(
            response.message.ifEmpty { "Data jadwal kosong" }
        )
        return data.scheduleList.map { day ->
            ScheduleDay(
                day = day.day,
                animeList = day.animeList.mapNotNull { item ->
                    val slug = item.slug.ifBlank { item.href.extractSlug() }
                    if (slug.isEmpty()) return@mapNotNull null
                    ScheduleAnimeCard(
                        title = item.title,
                        slug = slug,
                        poster = item.poster,
                        day = item.day,
                        status = item.status,
                        episode = item.episode
                    )
                }
            )
        }
    }

    override suspend fun search(query: String): List<AnimeSearchCard> {
        val response = service().search(query.trim())
        val data = response.data ?: throw IllegalStateException(
            response.message.ifEmpty { "Hasil pencarian kosong" }
        )
        return data.animeList.mapNotNull { item ->
            val slug = item.slug.ifBlank { item.href.extractSlug() }
            if (slug.isEmpty()) return@mapNotNull null
            AnimeSearchCard(
                title = item.title,
                slug = slug,
                poster = item.poster,
                type = item.type,
                status = item.status
            )
        }
    }

    override suspend fun getAnimeDetails(animeId: String): AnimeDetails {
        val response = service().getAnimeDetails(animeId)
        val details = response.data?.details ?: throw IllegalStateException(
            response.message.ifEmpty { "Detail anime tidak ditemukan" }
        )
        return AnimeDetails(
            slug = animeId,
            title = details.title,
            poster = details.poster,
            status = details.status,
            studio = details.studio,
            duration = details.duration,
            season = details.season,
            type = details.type,
            rating = details.rating,
            releasedOn = details.releasedOn,
            updatedOn = details.updatedOn,
            synopsis = details.synopsis.paragraphList
                .joinToString("\n\n") { it.replace('\u00A0', ' ').trim() }
                .trim(),
            genres = details.genres,
            episodeList = details.episodeList.mapNotNull { ep ->
                val epId = ep.href.extractSlug()
                if (epId.isEmpty()) return@mapNotNull null
                EpisodeItem(
                    episode = ep.episode,
                    title = ep.title,
                    date = ep.date,
                    episodeId = epId
                )
            }
        )
    }

    override suspend fun getEpisodeDetails(episodeId: String): EpisodeDetails {
        val response = service().getEpisodeDetails(episodeId)
        val details = response.data?.details ?: throw IllegalStateException(
            response.message.ifEmpty { "Detail episode tidak ditemukan" }
        )
        val seriesSlug = details.seriesSlug.ifBlank { details.seriesHref.extractSlug() }
        return EpisodeDetails(
            episodeId = episodeId,
            title = details.title,
            episodeNumber = details.episodeNumber,
            seriesName = details.seriesName,
            seriesSlug = seriesSlug,
            streamingUrl = details.streamingUrl,
            releasedOn = details.releasedOn,
            hasPrevEpisode = details.hasPrevEpisode && !details.prevEpisode?.href.isNullOrBlank(),
            prevEpisodeId = details.prevEpisode?.href?.extractSlug()?.ifEmpty { null },
            hasNextEpisode = details.hasNextEpisode && !details.nextEpisode?.href.isNullOrBlank(),
            nextEpisodeId = details.nextEpisode?.href?.extractSlug()?.ifEmpty { null },
            downloadFormats = details.download.map { format ->
                DownloadFormat(
                    title = format.title.uppercase(),
                    qualities = format.qualityList.map { q ->
                        DownloadQuality(
                            title = q.title,
                            size = q.size,
                            links = q.urlList.map { u ->
                                DownloadLink(title = u.title, url = u.url)
                            }
                        )
                    }
                )
            }
        )
    }
}
