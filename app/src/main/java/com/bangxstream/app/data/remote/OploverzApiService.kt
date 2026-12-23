package com.bangxstream.app.data.remote

import com.bangxstream.app.data.model.ApiResponse
import com.bangxstream.app.data.remote.dto.OploverzAnimeDetailsWrapperDto
import com.bangxstream.app.data.remote.dto.OploverzEpisodeDetailsWrapperDto
import com.bangxstream.app.data.remote.dto.OploverzHomeDto
import com.bangxstream.app.data.remote.dto.OploverzScheduleDto
import com.bangxstream.app.data.remote.dto.OploverzSearchDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OploverzApiService {

    @GET("oploverz/home")
    suspend fun getHome(): ApiResponse<OploverzHomeDto>

    @GET("oploverz/schedule")
    suspend fun getSchedule(): ApiResponse<OploverzScheduleDto>

    @GET("oploverz/search")
    suspend fun search(@Query("q") query: String): ApiResponse<OploverzSearchDto>

    @GET("oploverz/anime/{animeId}")
    suspend fun getAnimeDetails(
        @Path("animeId") animeId: String
    ): ApiResponse<OploverzAnimeDetailsWrapperDto>

    @GET("oploverz/episode/{episodeId}")
    suspend fun getEpisodeDetails(
        @Path("episodeId") episodeId: String
    ): ApiResponse<OploverzEpisodeDetailsWrapperDto>
}
