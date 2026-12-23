package com.bangxstream.app.data.repository

import com.bangxstream.app.data.model.AnimeDetails
import com.bangxstream.app.data.model.AnimeSearchCard
import com.bangxstream.app.data.model.EpisodeDetails
import com.bangxstream.app.data.model.HomeData
import com.bangxstream.app.data.model.ScheduleDay
import com.bangxstream.app.data.model.SourceId

/**
 * Kontrak sumber anime yang modular.
 * Untuk menambah sumber baru (mis. Otakudesu / Kuramanime), cukup buat
 * implementasi baru dari interface ini.
 */
interface AnimeSource {
    val id: SourceId
    suspend fun getHome(): HomeData
    suspend fun getSchedule(): List<ScheduleDay>
    suspend fun search(query: String): List<AnimeSearchCard>
    suspend fun getAnimeDetails(animeId: String): AnimeDetails
    suspend fun getEpisodeDetails(episodeId: String): EpisodeDetails
}
