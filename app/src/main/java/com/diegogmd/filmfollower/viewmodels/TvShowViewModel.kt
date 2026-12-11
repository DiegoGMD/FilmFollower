package com.diegogmd.filmfollower.viewmodels

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.diegogmd.filmfollower.data.local.remote.tmdbApi
import com.diegogmd.filmfollower.data.repository.SearchRepository
import com.diegogmd.filmfollower.model.Episode
import com.diegogmd.filmfollower.model.Season
import com.diegogmd.filmfollower.model.responses.MultiSearchResult
import com.diegogmd.filmfollower.model.TvShow
import com.diegogmd.filmfollower.model.getAllSeasons
import com.diegogmd.filmfollower.model.getEpisodesOfSeason
import com.diegogmd.filmfollower.model.getSeason
import com.diegogmd.filmfollower.model.getTvShow
import com.diegogmd.filmfollower.model.getTvShowGenreNames
import com.diegogmd.filmfollower.model.insertSeasons
import com.diegogmd.filmfollower.model.responses.CastMember
import com.diegogmd.filmfollower.model.responses.toCastMember
import com.diegogmd.filmfollower.model.setEpisodeUnwatched
import com.diegogmd.filmfollower.model.setEpisodeWatched
import com.diegogmd.filmfollower.model.setTvShowStatus
import com.diegogmd.filmfollower.model.syncSeasonEpisodes
import com.diegogmd.filmfollower.model.syncSeasons
import com.diegogmd.filmfollower.model.syncTvShow
import com.diegogmd.filmfollower.util.isOnline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

class TvShowViewModel(private val repository: SearchRepository) : ViewModel() {
    private val _tvShow = MutableStateFlow<TvShow?>(null)
    val tvShow: StateFlow<TvShow?> = _tvShow.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _seasons = MutableStateFlow<List<Season>>(emptyList())
    val seasons: StateFlow<List<Season>> = _seasons.asStateFlow()

    private val _isLoadingSeasons = MutableStateFlow(false)
    val isLoadingSeasons: StateFlow<Boolean> = _isLoadingSeasons.asStateFlow()

    private val _loadingSeasons = MutableStateFlow<Set<Int>>(emptySet())
    val loadingSeasons: StateFlow<Set<Int>> = _loadingSeasons.asStateFlow()

    private val _episodesBySeason = MutableStateFlow<Map<Int, List<Episode>>>(emptyMap())
    val episodesBySeason: StateFlow<Map<Int, List<Episode>>> = _episodesBySeason.asStateFlow()

    private val _genres = MutableStateFlow<List<String>>(emptyList())
    val genres: StateFlow<List<String>> = _genres.asStateFlow()

    private val _trailerKey = MutableStateFlow<String?>(null)
    val trailerKey = _trailerKey.asStateFlow()

    private val _cast = MutableStateFlow<List<CastMember>>(emptyList())
    val cast: StateFlow<List<CastMember>> = _cast.asStateFlow()

    private val _recommendations = MutableStateFlow<List<MultiSearchResult>>(emptyList())
    val recommendations: StateFlow<List<MultiSearchResult>> = _recommendations.asStateFlow()

    fun loadTvShow(context: Context, id: Int, force: Boolean = false) {
        viewModelScope.launch {
            val appContext = context.applicationContext
            _isLoading.value = true
            try {
                _tvShow.value = if (isOnline(appContext)) {
                    syncTvShow(appContext, id, repository, force) // updates DB
                    getLocalTvShow(appContext, id) ?: repository.getTvShow(id).also { s ->
                        _genres.value = s.genres.map { it.name }
                    }
                } else {
                    _genres.value = getLocalGenres(appContext, id)
                    getLocalTvShow(appContext, id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _tvShow.value = null // or error state
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadSeasons(context: Context, showId: Int) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _isLoadingSeasons.value = true
            _seasons.value = emptyList()
            _episodesBySeason.value = emptyMap()

            try {
                if (isOnline(appContext)) {
                    val saved = withContext(Dispatchers.IO) { getTvShow(context, showId) } != null
                    if (saved) {
                        syncSeasons(context, showId, repository)
                        _seasons.value = getLocalSeasons(context, showId)
                    } else {
                        _seasons.value = repository.getSeasons(showId)
                    }
                } else {
                    _seasons.value = getLocalSeasons(appContext, showId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TvShowViewModel", "Error loading seasons", e)
            } finally {
                _isLoadingSeasons.value = false
            }
        }
    }

    fun loadEpisodes(context: Context, showId: Int, seasonNumber: Int) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _loadingSeasons.update { it + seasonNumber }
            try {
                val result = if (isOnline(appContext)) {
                    val saved = withContext(Dispatchers.IO) { getTvShow(appContext, showId) } != null
                    if (saved) {
                        val savedSeason = withContext(Dispatchers.IO) {
                            getSeason(appContext, showId, seasonNumber)
                        } != null
                        if (!savedSeason) syncSeasons(appContext, showId, repository)
                        syncSeasonEpisodes(appContext, showId, seasonNumber, repository)
                        getLocalEpisodes(appContext, showId, seasonNumber)
                    } else {
                        repository.getSeasonEpisodes(showId, seasonNumber)
                    }
                } else {
                    getLocalEpisodes(appContext, showId, seasonNumber)
                }
                _episodesBySeason.update { it + (seasonNumber to result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TvShowViewModel", "Error loading episodes", e)
            } finally {
                _loadingSeasons.update { it - seasonNumber }
            }
        }
    }

    private suspend fun getLocalTvShow(context: Context, id: Int): TvShow? =
        withContext(Dispatchers.IO) {
            _genres.value = getTvShowGenreNames(context, id)
            getTvShow(context, id)
        }

    private suspend fun getLocalSeasons(context: Context, showId: Int): List<Season> =
    withContext(Dispatchers.IO) { getAllSeasons(context, showId) }

    private suspend fun getLocalEpisodes(context: Context, showId: Int, seasonNumber: Int): List<Episode> =
    withContext(Dispatchers.IO) { getEpisodesOfSeason(context, showId, seasonNumber) }

    private suspend fun getLocalGenres(context: Context, id: Int): List<String> =
        withContext(Dispatchers.IO) { getTvShowGenreNames(context, id) }

    fun addTvShowToWatchlist(
        context: Context,
        id: Int,
        markAsSeen: Boolean = false,
        onResult: (Boolean) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val ok = try {
                val tvShow = repository.getTvShow(id)
                withContext(Dispatchers.IO) { tvShow.insertNewTvShow(appContext) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TvShowViewModel", "Error adding tv show to watchlist", e)
                false
            }

            onResult(ok)

            if (ok) try {
                val seasons = repository.getSeasons(id)
                withContext(Dispatchers.IO) { insertSeasons(appContext, seasons) }

                seasons.forEach { season ->
                    syncSeasonEpisodes(appContext, id, season.seasonNumber, repository)
                }

                if (markAsSeen) {
                    withContext(Dispatchers.IO) { setTvShowStatus(appContext, id, "completed") }
                    refreshEpisodes(appContext, id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TvShowViewModel", "Error saving seasons and episodes", e)
            }
        }
    }

    fun changeTvShowStatus(context: Context, showId: Int, status: String) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            withContext(Dispatchers.IO) { setTvShowStatus(appContext, showId, status) }
            refreshEpisodes(appContext, showId)
        }
    }

    private suspend fun refreshEpisodes(context: Context, showId: Int) {
        val all = withContext(Dispatchers.IO) {
            getAllSeasons(context, showId).associate {
                it.seasonNumber to getEpisodesOfSeason(context, showId, it.seasonNumber)
            }
        }
        _episodesBySeason.value = all
    }

    fun toggleEpisodeWatched(context: Context, showId: Int, episode: Episode) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                if (episode.isWatched) {
                    setEpisodeUnwatched(appContext, showId, episode.seasonNumber, episode.episodeNumber)
                } else {
                    setEpisodeWatched(appContext, showId, episode.seasonNumber, episode.episodeNumber)
                }
                getEpisodesOfSeason(appContext, showId, episode.seasonNumber)
            }
            _episodesBySeason.update { it + (episode.seasonNumber to updated) }
        }
    }

    fun loadTrailer(showId: Int) {
        viewModelScope.launch {
            _trailerKey.value = null // don't show the previous tv show's trailer
            _trailerKey.value = try {
                repository.getTvShowTrailerKey(showId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null // offline / API Error: button stays disabled
            }
        }
    }

    fun loadCast(showId: Int) {
        viewModelScope.launch {
            _cast.value = emptyList()
            _cast.value = try {
                repository.getTvShowCast(showId).cast
                    .sortedBy { it.order }
                    .distinctBy { it.id }
                    .take(30)
                    .map { it.toCastMember() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    fun loadRecommendations(filmId: Int) {
        viewModelScope.launch {
            _recommendations.value = emptyList() // don't show the previous tv show's recommendations
            _recommendations.value = try {
                repository.getTvShowRecommendations(filmId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList() // offline / API error: carousel stays disabled
            }
        }
    }
}

class TvShowViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return TvShowViewModel(SearchRepository(tmdbApi)) as T
    }
}