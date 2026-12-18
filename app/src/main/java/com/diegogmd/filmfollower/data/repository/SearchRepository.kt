package com.diegogmd.filmfollower.data.repository

import com.diegogmd.filmfollower.model.responses.MultiSearchResult
import com.diegogmd.filmfollower.model.Film
import com.diegogmd.filmfollower.data.local.remote.TmdbApiService
import com.diegogmd.filmfollower.model.Episode
import com.diegogmd.filmfollower.model.Season
import com.diegogmd.filmfollower.model.TvShow
import com.diegogmd.filmfollower.model.responses.CreditsResponse
import com.diegogmd.filmfollower.model.responses.EpisodeBriefResponse
import com.diegogmd.filmfollower.model.responses.bestTrailer
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class SearchRepository(private val api: TmdbApiService) {
    suspend fun search(query: String): List<MultiSearchResult> = coroutineScope {
        val q = query.trim()
        if (q.isEmpty()) return@coroutineScope emptyList()

        // "wall-e" / "wall e" -> "wall·e" (TMDB titles like WALL·E, BURN·E use a middle dot)
        val dotted = q.replace(Regex("(?<=\\p{L})[-.\\s](?=\\p{L}{1,2}$)"), "·")

        val original = async { api.searchMulti(q).results }
        val variant = if (dotted != q) async { api.searchMulti(dotted).results } else null

        (variant?.await().orEmpty() + original.await())
            .filter { it.media_type == "movie" || it.media_type == "tv" }
            .distinctBy { it.media_type to it.id }
    }

    /**
     * Top [limit] trending movies/TV shows (people excluded), then
     * re-sorted alphabetically by display title for the home screen.
     * The "top N" cut happens BEFORE the alphabetical sort, so you're
     * always getting the N most popular, just displayed A-Z.
     */
    suspend fun getTopTrending(limit: Int = 10): List<MultiSearchResult> {
        return api.getTrendingAll()
            .results
            .filter { it.media_type == "movie" || it.media_type == "tv" }
            .take(limit)
            .sortedBy { it.displayTitle }
    }

    suspend fun getFilm(id: Int): Film {
        return api.getFilm(filmId = id).toFilm()
    }

    suspend fun getTvShow(id: Int): TvShow {
        return api.getTvShow(showId = id).toTvShow()
    }

    suspend fun getSeasons(showId: Int): List<Season> {
        return api.getTvShow(showId = showId).seasons.orEmpty()
            // .filter { it.season_number > 0 }   // uncomment to hide "Specials" (season 0)
            .map { it.toSeason(showId) }
    }

    suspend fun getSeasonEpisodes(showId: Int, seasonNumber: Int): List<Episode> {
        return api.getTvShowSeason(showId = showId, seasonNumber = seasonNumber)
            .episodes.orEmpty()
            .map { it.toEpisode(showId, seasonNumber) }
    }

    suspend fun getFilmTrailerKey(filmId: Int): String? =
        api.getFilmVideos(filmId).results.bestTrailer()?.key

    suspend fun getTvShowTrailerKey(showId: Int): String? =
        api.getTvSeriesVideos(showId).results.bestTrailer()?.key

    suspend fun getFilmRecommendations(id: Int, limit: Int = 5): List<MultiSearchResult> {
        return api.getFilmRecommendations(filmId = id).results.take(limit)
    }

    suspend fun getTvShowRecommendations(id: Int, limit: Int = 5): List<MultiSearchResult> {
        return api.getTvShowRecommendations(showId = id).results.take(limit)
    }

    suspend fun getFilmCast(id: Int): CreditsResponse {
        return api.getFilmCast(id)
    }

    suspend fun getTvShowCast(id: Int): CreditsResponse {
        return api.getTvShowCast(id)
    }

    suspend fun getLastEpisodeToAir(id: Int): EpisodeBriefResponse? {
        return api.getTvShow(showId = id).last_episode_to_air
    }
}