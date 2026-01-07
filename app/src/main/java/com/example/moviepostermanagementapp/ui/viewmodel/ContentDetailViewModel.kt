package com.example.moviepostermanagementapp.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moviepostermanagementapp.data.api.OmdbApiService
import com.example.moviepostermanagementapp.data.api.TmdbApiService
import com.example.moviepostermanagementapp.data.model.ContentItem
import com.example.moviepostermanagementapp.data.model.ContentStatus
import com.example.moviepostermanagementapp.data.model.ContentType
import com.example.moviepostermanagementapp.data.repository.ContentItemRepository
import com.example.moviepostermanagementapp.di.NetworkModule
import com.example.moviepostermanagementapp.util.NetworkUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import javax.inject.Inject

data class ContentDetailUiState(
    val contentItem: ContentItem? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val refreshSuccess: Boolean = false,
    val defaultPlayerPackage: String? = null,
    val seasonEpisodeNames: Map<Int, Map<Int, String>> = emptyMap() // Season -> (Episode -> Name)
)

@HiltViewModel
class ContentDetailViewModel @Inject constructor(
    private val contentItemRepository: ContentItemRepository,
    private val tmdbApiService: TmdbApiService,
    private val omdbApiService: OmdbApiService,
    private val settingsDataStore: com.example.moviepostermanagementapp.data.preferences.SettingsDataStore,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContentDetailUiState())
    val uiState: StateFlow<ContentDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsDataStore.defaultPlayer.collect { packageName ->
                _uiState.value = _uiState.value.copy(defaultPlayerPackage = packageName)
            }
        }
    }

    fun loadContentItem(contentId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                val contentItem = contentItemRepository.getContentItemById(contentId)
                
                // Load cached episode names from database for offline access
                val cachedEpisodeNames = contentItem?.episodeNames ?: emptyMap()
                
                _uiState.value = _uiState.value.copy(
                    contentItem = contentItem,
                    isLoading = false,
                    // Initialize with cached data from database (works offline)
                    seasonEpisodeNames = cachedEpisodeNames
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    fun toggleStatus() {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val newStatus = if (currentItem.status == ContentStatus.WATCHED) {
                    ContentStatus.WATCHLIST
                } else {
                    ContentStatus.WATCHED
                }
                
                val updatedItem = currentItem.copy(
                    status = newStatus,
                    dateWatched = if (newStatus == ContentStatus.WATCHED) System.currentTimeMillis() else null
                )
                
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun markAsWatched(watchedDate: Long) {
        val currentItem = _uiState.value.contentItem ?: return

        viewModelScope.launch {
            try {
                val updatedItem = currentItem.copy(
                    status = ContentStatus.WATCHED,
                    dateWatched = watchedDate
                )

                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun markAsWatchlist() {
        val currentItem = _uiState.value.contentItem ?: return

        viewModelScope.launch {
            try {
                val updatedItem = currentItem.copy(
                    status = ContentStatus.WATCHLIST,
                    dateWatched = null
                )

                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun deleteContent() {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                contentItemRepository.deleteContentItem(currentItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun updateUserRatingAndNotes(rating: Float, notes: String) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val updatedItem = currentItem.copy(
                    userRating = if (rating > 0f) rating else null,
                    userNotes = notes.ifBlank { null }
                )
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun updateContentItem(updatedItem: ContentItem) {
        viewModelScope.launch {
            try {
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearRefreshSuccess() {
        _uiState.value = _uiState.value.copy(refreshSuccess = false)
    }

    // Refresh content from TMDB API to get updated info (new seasons, episodes, etc.)
    fun refreshContent() {
        val currentItem = _uiState.value.contentItem ?: return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, error = null)

            // Check network connectivity first
            val isNetworkAvailable = NetworkUtils.isNetworkAvailable(context)
            val connectionType = NetworkUtils.getConnectionType(context)
            android.util.Log.d("ContentDetail", "Refresh - Network available: $isNetworkAvailable, Connection: $connectionType")

            if (!isNetworkAvailable) {
                _uiState.value = _uiState.value.copy(
                    isRefreshing = false,
                    error = "No internet connection. Please check your WiFi or mobile data and try again."
                )
                return@launch
            }

            try {
                // Use longer timeout for mobile data
                val timeoutMs = if (NetworkUtils.isMobileDataConnected(context)) 60000L else 30000L

                val (searchResults, match) = withTimeout(timeoutMs) {
                    // Search for the content by title to get TMDB ID
                    val results = if (currentItem.type == ContentType.SERIES) {
                        tmdbApiService.searchTvShows(query = currentItem.title)
                    } else {
                        tmdbApiService.searchMovies(query = currentItem.title)
                    }

                    // Find the best match (by title and year)
                    val bestMatch = if (currentItem.type == ContentType.SERIES) {
                        results.results.find { result ->
                            val tvResult = result as? com.example.moviepostermanagementapp.data.api.TmdbTvResult
                            tvResult?.name?.equals(currentItem.title, ignoreCase = true) == true ||
                            tvResult?.firstAirDate?.take(4) == currentItem.releaseYear?.toString()
                        } ?: results.results.firstOrNull()
                    } else {
                        results.results.find { result ->
                            val movieResult = result as? com.example.moviepostermanagementapp.data.api.TmdbMovieResult
                            movieResult?.title?.equals(currentItem.title, ignoreCase = true) == true ||
                            movieResult?.releaseDate?.take(4) == currentItem.releaseYear?.toString()
                        } ?: results.results.firstOrNull()
                    }
                    Pair(results, bestMatch)
                }


                if (match == null) {
                    _uiState.value = _uiState.value.copy(
                        isRefreshing = false,
                        error = "Could not find '${currentItem.title}' on TMDB"
                    )
                    return@launch
                }

                // Fetch detailed info based on type
                val updatedItem = if (currentItem.type == ContentType.SERIES) {
                    val tvResult = match as com.example.moviepostermanagementapp.data.api.TmdbTvResult
                    val details = tmdbApiService.getTvDetails(tvId = tvResult.id)

                    // Get episode counts from seasons
                    val episodeCounts = details.seasons
                        ?.filter { (it.seasonNumber ?: 0) > 0 }
                        ?.sortedBy { it.seasonNumber }
                        ?.map { it.episodeCount ?: 0 }
                        ?: emptyList()

                    // Get end year for completed series
                    val lastYearStr = details.lastAirDate?.take(4)?.toIntOrNull()
                    val isEnded = details.status == "Ended" || details.status == "Canceled"
                    val endYear = if (isEnded && lastYearStr != null && lastYearStr != currentItem.releaseYear) {
                        lastYearStr
                    } else {
                        null
                    }

                    // Fetch RT score from OMDb
                    var rtScore = currentItem.rottenTomatoesScore
                    var imdbRating = currentItem.imdbRating
                    val imdbId = details.externalIds?.imdbId
                    if (imdbId != null) {
                        try {
                            val omdbResponse = omdbApiService.getDetails(
                                apiKey = NetworkModule.OMDB_API_KEY,
                                imdbId = imdbId
                            )
                            if (omdbResponse.response == "True") {
                                omdbResponse.ratings?.find { it.source.contains("Rotten", ignoreCase = true) }
                                    ?.value?.replace("%", "")?.trim()?.toIntOrNull()
                                    ?.let { rtScore = it }
                                omdbResponse.imdbRating?.toFloatOrNull()?.let { imdbRating = it }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ContentDetail", "Failed to fetch OMDb data: ${e.message}")
                        }
                    }

                    currentItem.copy(
                        numberOfSeasons = details.numberOfSeasons,
                        episodesPerSeason = episodeCounts,
                        endYear = endYear,
                        genre = details.genres?.map { it.name } ?: currentItem.genre,
                        rottenTomatoesScore = rtScore,
                        imdbRating = imdbRating
                    )
                } else {
                    // Movie - just refresh ratings
                    val movieResult = match as com.example.moviepostermanagementapp.data.api.TmdbMovieResult
                    val details = tmdbApiService.getMovieDetails(movieId = movieResult.id)

                    var rtScore = currentItem.rottenTomatoesScore
                    var imdbRating = currentItem.imdbRating
                    val imdbId = details.externalIds?.imdbId
                    if (imdbId != null) {
                        try {
                            val omdbResponse = omdbApiService.getDetails(
                                apiKey = NetworkModule.OMDB_API_KEY,
                                imdbId = imdbId
                            )
                            if (omdbResponse.response == "True") {
                                omdbResponse.ratings?.find { it.source.contains("Rotten", ignoreCase = true) }
                                    ?.value?.replace("%", "")?.trim()?.toIntOrNull()
                                    ?.let { rtScore = it }
                                omdbResponse.imdbRating?.toFloatOrNull()?.let { imdbRating = it }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ContentDetail", "Failed to fetch OMDb data: ${e.message}")
                        }
                    }

                    currentItem.copy(
                        runtime = details.runtime ?: currentItem.runtime,
                        genre = details.genres?.map { it.name } ?: currentItem.genre,
                        rottenTomatoesScore = rtScore,
                        imdbRating = imdbRating
                    )
                }

                // Save updated item to database
                contentItemRepository.updateContentItem(updatedItem)

                _uiState.value = _uiState.value.copy(
                    contentItem = updatedItem,
                    isRefreshing = false,
                    refreshSuccess = true
                )

                android.util.Log.d("ContentDetail", "Successfully refreshed: ${updatedItem.title}, Seasons: ${updatedItem.numberOfSeasons}")

            } catch (e: Exception) {
                android.util.Log.e("ContentDetail", "Refresh failed: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isRefreshing = false,
                    error = "Failed to refresh: ${e.message}"
                )
            }
        }
    }

    fun saveDefaultPlayer(packageName: String) {
        viewModelScope.launch {
            settingsDataStore.setDefaultPlayer(packageName)
        }
    }
    
    fun updatePlaybackPosition(position: Long) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val updatedItem = currentItem.copy(lastPlaybackPosition = position)
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                android.util.Log.e("ContentDetail", "Failed to update playback position: ${e.message}")
            }
        }
    }
    
    fun updateImdbRating(rating: Float) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val updatedItem = currentItem.copy(
                    imdbRating = if (rating > 0f) rating else null
                )
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }
    
    fun updateRottenTomatoesScore(score: Int) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val updatedItem = currentItem.copy(
                    rottenTomatoesScore = if (score > 0) score else null
                )
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }
    
    // Episode tracking functions
    fun toggleEpisodeWatched(seasonNumber: Int, episodeNumber: Int) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val currentWatchedEpisodes = currentItem.watchedEpisodes.toMutableMap()
                val seasonEpisodes = currentWatchedEpisodes[seasonNumber]?.toMutableList() ?: mutableListOf()
                val totalEpisodesInSeason = currentItem.episodesPerSeason.getOrNull(seasonNumber - 1) ?: 0
                
                if (seasonEpisodes.contains(episodeNumber)) {
                    // Unmark episode
                    seasonEpisodes.remove(episodeNumber)
                } else {
                    // Mark episode as watched
                    seasonEpisodes.add(episodeNumber)
                    seasonEpisodes.sort()
                }
                
                if (seasonEpisodes.isEmpty()) {
                    currentWatchedEpisodes.remove(seasonNumber)
                } else {
                    currentWatchedEpisodes[seasonNumber] = seasonEpisodes
                }
                
                // Check if season just became complete and record date
                val currentSeasonDates = currentItem.seasonWatchDates.toMutableMap()
                val seasonJustCompleted = seasonEpisodes.size == totalEpisodesInSeason && 
                                         !currentItem.seasonWatchDates.containsKey(seasonNumber)
                
                if (seasonJustCompleted) {
                    currentSeasonDates[seasonNumber] = System.currentTimeMillis()
                } else if (seasonEpisodes.size < totalEpisodesInSeason) {
                    // If unmarking, remove completion date
                    currentSeasonDates.remove(seasonNumber)
                }
                
                val updatedItem = currentItem.copy(
                    watchedEpisodes = currentWatchedEpisodes,
                    seasonWatchDates = currentSeasonDates
                )
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }
    
    fun markSeasonWatched(seasonNumber: Int, totalEpisodes: Int) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val currentWatchedEpisodes = currentItem.watchedEpisodes.toMutableMap()
                val allEpisodes = (1..totalEpisodes).toList()
                currentWatchedEpisodes[seasonNumber] = allEpisodes
                
                // Record completion date for this season
                val currentSeasonDates = currentItem.seasonWatchDates.toMutableMap()
                currentSeasonDates[seasonNumber] = System.currentTimeMillis()
                
                // Check if all seasons are now complete
                val totalSeasons = currentItem.numberOfSeasons ?: 0
                val allSeasonsWatched = (1..totalSeasons).all { season ->
                    currentWatchedEpisodes[season]?.size == currentItem.episodesPerSeason.getOrNull(season - 1)
                }
                
                val updatedItem = currentItem.copy(
                    watchedEpisodes = currentWatchedEpisodes,
                    seasonWatchDates = currentSeasonDates,
                    // Auto-update to WATCHED if all seasons complete
                    status = if (allSeasonsWatched) ContentStatus.WATCHED else currentItem.status,
                    dateWatched = if (allSeasonsWatched && currentItem.dateWatched == null) System.currentTimeMillis() else currentItem.dateWatched
                )
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }
    
    fun markSeasonUnwatched(seasonNumber: Int) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val currentWatchedEpisodes = currentItem.watchedEpisodes.toMutableMap()
                currentWatchedEpisodes.remove(seasonNumber)
                
                val updatedItem = currentItem.copy(watchedEpisodes = currentWatchedEpisodes)
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }
    
    fun isEpisodeWatched(seasonNumber: Int, episodeNumber: Int): Boolean {
        val currentItem = _uiState.value.contentItem ?: return false
        return currentItem.watchedEpisodes[seasonNumber]?.contains(episodeNumber) == true
    }
    
    fun getSeasonProgress(seasonNumber: Int, totalEpisodes: Int): Pair<Int, Int> {
        val currentItem = _uiState.value.contentItem ?: return Pair(0, totalEpisodes)
        val watchedCount = currentItem.watchedEpisodes[seasonNumber]?.size ?: 0
        return Pair(watchedCount, totalEpisodes)
    }
    
    fun updateSeasonWatchDate(seasonNumber: Int, newDate: Long) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val currentSeasonDates = currentItem.seasonWatchDates.toMutableMap()
                currentSeasonDates[seasonNumber] = newDate
                
                val updatedItem = currentItem.copy(seasonWatchDates = currentSeasonDates)
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun fetchSeasonDetails(seasonNumber: Int) {
        val currentItem = _uiState.value.contentItem ?: return
        if (currentItem.type != ContentType.SERIES) return
        
        // Check if we already have data for this season in UI state
        if (_uiState.value.seasonEpisodeNames.containsKey(seasonNumber)) return
        
        // Check if we have cached data in the database (for offline access)
        val cachedNames = currentItem.episodeNames[seasonNumber]
        if (cachedNames != null && cachedNames.isNotEmpty()) {
            // Use cached data from database
            val currentMap = _uiState.value.seasonEpisodeNames.toMutableMap()
            currentMap[seasonNumber] = cachedNames
            _uiState.value = _uiState.value.copy(seasonEpisodeNames = currentMap)
            android.util.Log.d("TMDB", "Using cached episode names for season $seasonNumber (${cachedNames.size} episodes)")
            return
        }
        
        viewModelScope.launch {
            try {
                var tmdbId = currentItem.tmdbId
                
                // Fallback Stage 1: If no ID, try to find it via IMDB ID (Very Reliable)
                if (tmdbId == null && !currentItem.imdbId.isNullOrBlank()) {
                    try {
                        val findResponse = tmdbApiService.findByExternalId(currentItem.imdbId)
                        if (findResponse.tvResults.isNotEmpty()) {
                            tmdbId = findResponse.tvResults.first().id
                            android.util.Log.d("TMDB", "Found tmdbId via IMDB ID: $tmdbId")
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                // Fallback Stage 2: Try title search (Less reliable but works for common names)
                if (tmdbId == null) {
                    try {
                        val searchResponse = tmdbApiService.searchTvShows(query = currentItem.title)
                        if (searchResponse.results.isNotEmpty()) {
                            tmdbId = searchResponse.results.first().id
                            android.util.Log.d("TMDB", "Found tmdbId via title search: $tmdbId")
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                if (tmdbId != null) {
                    // Update item with found tmdbId if it was missing
                    var itemToUpdate = currentItem
                    if (currentItem.tmdbId == null) {
                        itemToUpdate = currentItem.copy(tmdbId = tmdbId)
                        contentItemRepository.updateContentItem(itemToUpdate)
                        _uiState.value = _uiState.value.copy(contentItem = itemToUpdate)
                    }

                    android.util.Log.d("TMDB", "Fetching episodes for show $tmdbId, season $seasonNumber")
                    val seasonDetails = tmdbApiService.getSeasonDetails(tmdbId, seasonNumber)
                    val episodes = seasonDetails.episodes
                    
                    if (episodes != null) {
                        val episodeNamesMap = episodes.associate { 
                            (it.episodeNumber ?: 0) to (it.name ?: "Episode ${it.episodeNumber}") 
                        }
                        
                        // Update UI state
                        val currentMap = _uiState.value.seasonEpisodeNames.toMutableMap()
                        currentMap[seasonNumber] = episodeNamesMap
                        _uiState.value = _uiState.value.copy(seasonEpisodeNames = currentMap)
                        
                        // SAVE TO DATABASE for offline access
                        val updatedEpisodeNames = itemToUpdate.episodeNames.toMutableMap()
                        updatedEpisodeNames[seasonNumber] = episodeNamesMap
                        val updatedItem = itemToUpdate.copy(episodeNames = updatedEpisodeNames)
                        contentItemRepository.updateContentItem(updatedItem)
                        _uiState.value = _uiState.value.copy(contentItem = updatedItem)
                        
                        android.util.Log.d("TMDB", "Successfully loaded and cached ${episodeNamesMap.size} episode names for season $seasonNumber")
                    } else {
                        android.util.Log.w("TMDB", "Season details returned null episodes")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("TMDB", "Failed to fetch season details: ${e.message}")
                // Don't show error to user - episode names are non-critical
                // They just won't see names when offline without cache
            }
        }
    }
    
    /**
     * Reset playback position (when user finishes watching)
     */
    fun resetPlaybackPosition() {
        updatePlaybackPosition(0L)
    }
    
    /**
     * Update or add an episode file path
     * @param episodeKey Format: "S01E01" 
     * @param filePath Path to the episode file
     */
    fun updateEpisodeFile(episodeKey: String, filePath: String) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val updatedFiles = currentItem.episodeFiles.toMutableMap()
                updatedFiles[episodeKey] = filePath
                
                val updatedItem = currentItem.copy(episodeFiles = updatedFiles)
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
                android.util.Log.d("Episodes", "Linked episode $episodeKey to $filePath")
            } catch (e: Exception) {
                android.util.Log.e("Episodes", "Failed to link episode: ${e.message}")
            }
        }
    }
    
    /**
     * Update the show folder path for a TV series
     */
    fun updateShowFolderPath(folderPath: String?) {
        val currentItem = _uiState.value.contentItem ?: return
        
        viewModelScope.launch {
            try {
                val updatedItem = currentItem.copy(showFolderPath = folderPath)
                contentItemRepository.updateContentItem(updatedItem)
                _uiState.value = _uiState.value.copy(contentItem = updatedItem)
                android.util.Log.d("Episodes", "Set show folder path: $folderPath")
            } catch (e: Exception) {
                android.util.Log.e("Episodes", "Failed to update show folder path: ${e.message}")
            }
        }
    }
    
    /**
     * Get the next unwatched episode for a show
     * Returns Pair of (seasonNumber, episodeNumber) or null if all watched
     */
    fun getNextUnwatchedEpisode(): Pair<Int, Int>? {
        val currentItem = _uiState.value.contentItem ?: return null
        if (currentItem.type != ContentType.SERIES) return null
        
        val numSeasons = currentItem.numberOfSeasons ?: return null
        
        for (season in 1..numSeasons) {
            val episodeCount = currentItem.episodesPerSeason.getOrNull(season - 1) ?: continue
            val watchedInSeason = currentItem.watchedEpisodes[season] ?: emptyList()
            
            for (episode in 1..episodeCount) {
                if (episode !in watchedInSeason) {
                    return Pair(season, episode)
                }
            }
        }
        return null // All watched
    }
    
    /**
     * Get the episode file path for a specific episode
     * Returns the file path if linked, null otherwise
     */
    fun getEpisodeFilePath(seasonNumber: Int, episodeNumber: Int): String? {
        val currentItem = _uiState.value.contentItem ?: return null
        val episodeKey = String.format("S%02dE%02d", seasonNumber, episodeNumber)
        return currentItem.episodeFiles[episodeKey]
    }
}
