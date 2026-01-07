package com.example.moviepostermanagementapp.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moviepostermanagementapp.data.api.OmdbApiService
import com.example.moviepostermanagementapp.data.api.TmdbApiService
import com.example.moviepostermanagementapp.data.api.TmdbImageUtils
import com.example.moviepostermanagementapp.data.api.TmdbMovieDetails
import com.example.moviepostermanagementapp.data.api.TmdbTvDetails
import com.example.moviepostermanagementapp.data.api.TmdbGenres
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
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import javax.inject.Inject

// Unified search result for UI
data class TmdbSearchResultUi(
    val id: Int,
    val title: String,
    val year: String?,
    val posterUrl: String?,
    val type: String, // "movie" or "tv"
    val voteAverage: Double?,
    val imdbId: String? = null
)

// OMDB content details
data class OmdbContentDetails(
    val title: String,
    val year: String,
    val endYear: String?,
    val type: String,
    val genre: String,
    val director: String,
    val writer: String,
    val actors: String,
    val runtime: String,
    val plot: String,
    val posterUrl: String?,
    val imdbRating: Double?,
    val rottenTomatoesScore: Int?,
    val totalSeasons: Int?,
    val imdbId: String
)

data class AddContentUiState(
    val posterUri: Uri? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
    val saveSuccess: Boolean = false,
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val isFetchingDetails: Boolean = false
)

@HiltViewModel
class AddContentViewModel @Inject constructor(
    private val contentItemRepository: ContentItemRepository,
    private val tmdbApiService: TmdbApiService,
    private val omdbApiService: OmdbApiService,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddContentUiState())
    val uiState: StateFlow<AddContentUiState> = _uiState.asStateFlow()

    private val _searchResults = MutableStateFlow<List<TmdbSearchResultUi>>(emptyList())
    val searchResults: StateFlow<List<TmdbSearchResultUi>> = _searchResults.asStateFlow()

    // Load content for editing
    suspend fun loadContentForEditing(contentId: String): ContentItem? {
        return try {
            contentItemRepository.getContentItemById(contentId)
        } catch (e: Exception) {
            android.util.Log.e("AddContentViewModel", "Failed to load content for editing: ${e.message}")
            null
        }
    }

    fun setPosterUri(uri: Uri?) {
        _uiState.value = _uiState.value.copy(posterUri = uri)
    }

    fun resetSaveSuccess() {
        _uiState.value = _uiState.value.copy(saveSuccess = false)
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
        _uiState.value = _uiState.value.copy(searchError = null)
    }

    fun searchContent(query: String, type: String? = null) {
        if (query.isBlank()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSearching = true,
                searchError = null
            )

            val connectionType = NetworkUtils.getConnectionType(context)
            android.util.Log.d("Search", "Starting TMDB search on $connectionType for: $query, type: $type")

            var results: List<TmdbSearchResultUi> = emptyList()
            var lastError: Exception? = null

            // Try TMDB with multiple retry attempts for mobile data
            val maxRetries = 3
            for (attempt in 1..maxRetries) {
                try {
                    android.util.Log.d("Search", "TMDB attempt $attempt of $maxRetries")

                    // Use progressively longer timeouts
                    val timeoutMs = (20000L * attempt)

                    results = withTimeout(timeoutMs) {
                        searchWithTmdb(query.trim(), type)
                    }

                    if (results.isNotEmpty()) {
                        android.util.Log.d("Search", "TMDB returned ${results.size} results on attempt $attempt")
                        break
                    }
                } catch (e: Exception) {
                    android.util.Log.e("Search", "TMDB attempt $attempt failed: ${e.message}")
                    lastError = e

                    // Small delay before retry
                    if (attempt < maxRetries) {
                        kotlinx.coroutines.delay(1000L * attempt)
                    }
                }
            }

            // Process results
            if (results.isNotEmpty()) {
                _searchResults.value = results
                _uiState.value = _uiState.value.copy(
                    isSearching = false,
                    searchError = null
                )
            } else {
                _searchResults.value = emptyList()
                val errorMsg = when {
                    connectionType == "Mobile Data" && lastError != null ->
                        "Cannot connect to TMDB on mobile data. Your carrier may be blocking this service.\n\nPlease switch to WiFi to search, or add content manually."
                    lastError?.message?.contains("timeout", ignoreCase = true) == true ->
                        "Search timed out after multiple attempts. Please try again or switch to WiFi."
                    lastError?.message?.contains("Unable to resolve", ignoreCase = true) == true ->
                        "Cannot reach TMDB servers. Check your internet connection or try WiFi."
                    lastError != null ->
                        "Search failed: ${lastError.message?.take(80) ?: "Unknown error"}"
                    else ->
                        "No results found for '$query'"
                }
                _uiState.value = _uiState.value.copy(
                    isSearching = false,
                    searchError = errorMsg
                )
            }
        }
    }

    // Search using TMDB API - high quality posters
    private suspend fun searchWithTmdb(query: String, type: String?): List<TmdbSearchResultUi> {
        return when (type) {
            "movie" -> {
                val response = tmdbApiService.searchMovies(query = query)
                response.results.map { movie ->
                    TmdbSearchResultUi(
                        id = movie.id,
                        title = movie.title,
                        year = movie.releaseDate?.take(4),
                        posterUrl = TmdbImageUtils.getPosterUrl(movie.posterPath),
                        type = "movie",
                        voteAverage = movie.voteAverage
                    )
                }
            }
            "series", "tv" -> {
                val response = tmdbApiService.searchTvShows(query = query)
                response.results.map { tv ->
                    TmdbSearchResultUi(
                        id = tv.id,
                        title = tv.name,
                        year = tv.firstAirDate?.take(4),
                        posterUrl = TmdbImageUtils.getPosterUrl(tv.posterPath),
                        type = "tv",
                        voteAverage = tv.voteAverage
                    )
                }
            }
            else -> {
                val response = tmdbApiService.searchMulti(query = query)
                response.results
                    .filter { it.mediaType == "movie" || it.mediaType == "tv" }
                    .map { item ->
                        TmdbSearchResultUi(
                            id = item.id,
                            title = item.getDisplayTitle(),
                            year = item.getDisplayDate()?.take(4),
                            posterUrl = TmdbImageUtils.getPosterUrl(item.posterPath),
                            type = item.mediaType,
                            voteAverage = item.voteAverage
                        )
                    }
            }
        }
    }

    // Fetch details from OMDB using IMDB ID - works on mobile data when TMDB is blocked
    fun fetchDetailsFromOmdb(imdbId: String, onSuccess: (OmdbContentDetails) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isFetchingDetails = true,
                searchError = null
            )

            try {
                val details = omdbApiService.getDetails(
                    apiKey = NetworkModule.OMDB_API_KEY,
                    imdbId = imdbId
                )

                if (details.response == "True") {
                    android.util.Log.d("OMDB", "Details fetched: ${details.title}")
                    _uiState.value = _uiState.value.copy(isFetchingDetails = false)

                    val omdbDetails = OmdbContentDetails(
                        title = details.title ?: "",
                        year = details.year?.take(4) ?: "",
                        endYear = if (details.year?.contains("–") == true) {
                            details.year.substringAfter("–").trim().takeIf { it.isNotEmpty() }
                        } else null,
                        type = if (details.type == "series") "tv" else "movie",
                        genre = details.genre ?: "",
                        director = details.director ?: "",
                        writer = details.writer ?: "",
                        actors = details.actors ?: "",
                        runtime = details.runtime?.replace(" min", "")?.trim() ?: "",
                        plot = details.plot ?: "",
                        posterUrl = if (details.poster != "N/A") details.poster else null,
                        imdbRating = details.imdbRating?.toDoubleOrNull(),
                        rottenTomatoesScore = details.ratings?.find {
                            it.source == "Rotten Tomatoes"
                        }?.value?.replace("%", "")?.toIntOrNull(),
                        totalSeasons = details.totalSeasons?.toIntOrNull(),
                        imdbId = imdbId
                    )
                    onSuccess(omdbDetails)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isFetchingDetails = false,
                        searchError = "Content not found: ${details.error}"
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("OMDB", "Failed to fetch details", e)
                _uiState.value = _uiState.value.copy(
                    isFetchingDetails = false,
                    searchError = "Failed to load details: ${e.message}"
                )
            }
        }
    }

    // Fetch movie logo URL from TMDB
    suspend fun fetchMovieLogo(tmdbId: Int): String? {
        return try {
            val imagesResponse = tmdbApiService.getMovieImages(movieId = tmdbId)
            val logoUrl = TmdbImageUtils.getBestLogo(imagesResponse.logos)
            android.util.Log.d("TMDB", "Movie logo fetched: $logoUrl")
            logoUrl
        } catch (e: Exception) {
            android.util.Log.e("TMDB", "Failed to fetch movie logo: ${e.message}")
            null
        }
    }

    // Fetch TV show logo URL from TMDB
    suspend fun fetchTvLogo(tmdbId: Int): String? {
        return try {
            val imagesResponse = tmdbApiService.getTvImages(tvId = tmdbId)
            val logoUrl = TmdbImageUtils.getBestLogo(imagesResponse.logos)
            android.util.Log.d("TMDB", "TV logo fetched: $logoUrl")
            logoUrl
        } catch (e: Exception) {
            android.util.Log.e("TMDB", "Failed to fetch TV logo: ${e.message}")
            null
        }
    }

    fun fetchMovieDetails(tmdbId: Int, onSuccess: (TmdbMovieDetails) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isFetchingDetails = true,
                searchError = null
            )

            try {
                val details = tmdbApiService.getMovieDetails(movieId = tmdbId)
                android.util.Log.d("TMDB", "Movie details fetched: ${details.title}")
                _uiState.value = _uiState.value.copy(isFetchingDetails = false)
                onSuccess(details)
            } catch (e: Exception) {
                android.util.Log.e("TMDB", "Failed to fetch movie details", e)
                _uiState.value = _uiState.value.copy(
                    isFetchingDetails = false,
                    searchError = "Failed to load details: ${e.message}"
                )
            }
        }
    }

    fun fetchTvDetails(tmdbId: Int, onSuccess: (TmdbTvDetails) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isFetchingDetails = true,
                searchError = null
            )

            try {
                val details = tmdbApiService.getTvDetails(tvId = tmdbId)
                android.util.Log.d("TMDB", "TV details fetched: ${details.name}")
                _uiState.value = _uiState.value.copy(isFetchingDetails = false)
                onSuccess(details)
            } catch (e: Exception) {
                android.util.Log.e("TMDB", "Failed to fetch TV details", e)
                _uiState.value = _uiState.value.copy(
                    isFetchingDetails = false,
                    searchError = "Failed to load details: ${e.message}"
                )
            }
        }
    }

    // Fetch episode counts for all seasons of a series from TMDB
    // Note: TMDB includes this in TV details, but we can also fetch detailed season info
    suspend fun fetchEpisodeCountsForSeries(tmdbId: Int, totalSeasons: Int): List<Int> {
        val episodeCounts = mutableListOf<Int>()
        try {
            for (season in 1..totalSeasons) {
                val seasonResponse = tmdbApiService.getSeasonDetails(
                    tvId = tmdbId,
                    seasonNumber = season
                )
                episodeCounts.add(seasonResponse.episodes?.size ?: 0)
            }
        } catch (e: Exception) {
            android.util.Log.e("TMDB", "Failed to fetch episode counts: ${e.message}")
        }
        return episodeCounts
    }

    // Get episode counts from TV details (faster, no additional API calls)
    fun getEpisodeCountsFromDetails(details: TmdbTvDetails): List<Int> {
        return details.seasons
            ?.filter { (it.seasonNumber ?: 0) > 0 } // Exclude season 0 (specials)
            ?.sortedBy { it.seasonNumber }
            ?.map { it.episodeCount ?: 0 }
            ?: emptyList()
    }

    // Get director from movie credits
    fun getDirectorFromCredits(details: TmdbMovieDetails): String? {
        return details.credits?.crew
            ?.filter { it.job == "Director" }
            ?.joinToString(", ") { it.name }
            ?.takeIf { it.isNotEmpty() }
    }

    // Get creator(s) from TV details
    fun getCreatorFromDetails(details: TmdbTvDetails): String? {
        return details.createdBy
            ?.joinToString(", ") { it.name }
            ?.takeIf { it.isNotEmpty() }
    }

    // Get cast from credits (top billed actors)
    fun getCastFromCredits(credits: com.example.moviepostermanagementapp.data.api.TmdbCredits?, limit: Int = 10): String? {
        return credits?.cast
            ?.take(limit)
            ?.joinToString(", ") { it.name }
            ?.takeIf { it.isNotEmpty() }
    }

    // Data class to hold both RT and IMDb ratings
    data class OmdbRatings(
        val rottenTomatoesScore: Int?,
        val imdbRating: Float?
    )

    // Fetch ratings from OMDb API by IMDb ID (more reliable than title search)
    suspend fun fetchOmdbRatingsByImdbId(imdbId: String): OmdbRatings {
        return try {
            android.util.Log.d("OMDB", "Fetching ratings for IMDb ID: $imdbId")
            val response = omdbApiService.getDetails(
                apiKey = NetworkModule.OMDB_API_KEY,
                imdbId = imdbId
            )
            android.util.Log.d("OMDB", "OMDb Response: ${response.response}, Title: ${response.title}")

            if (response.response == "True") {
                // Log all ratings for debugging
                response.ratings?.forEach { rating ->
                    android.util.Log.d("OMDB", "Rating source: '${rating.source}', value: '${rating.value}'")
                }

                // Find Rotten Tomatoes rating
                val rtRating = response.ratings?.find { rating ->
                    rating.source.contains("Rotten", ignoreCase = true)
                }

                val rtScore = rtRating?.value?.replace("%", "")?.trim()?.toIntOrNull()
                val imdbRating = response.imdbRating?.toFloatOrNull()

                android.util.Log.d("OMDB", "Parsed RT score: $rtScore, IMDb: $imdbRating")

                OmdbRatings(rtScore, imdbRating)
            } else {
                android.util.Log.d("OMDB", "OMDb response failed: ${response.error}")
                OmdbRatings(null, null)
            }
        } catch (e: Exception) {
            android.util.Log.e("OMDB", "Failed to fetch OMDb ratings: ${e.message}", e)
            OmdbRatings(null, null)
        }
    }

    // Fetch Rotten Tomatoes score from OMDb API by title (fallback)
    suspend fun fetchRottenTomatoesScore(title: String): Int? {
        return try {
            android.util.Log.d("OMDB", "Fetching RT score for: $title")
            val response = omdbApiService.getDetails(
                apiKey = NetworkModule.OMDB_API_KEY,
                title = title
            )
            android.util.Log.d("OMDB", "Response: ${response.response}, Ratings: ${response.ratings}")

            if (response.response == "True" && response.ratings != null) {
                // Log all ratings for debugging
                response.ratings.forEach { rating ->
                    android.util.Log.d("OMDB", "Rating source: '${rating.source}', value: '${rating.value}'")
                }

                // Find Rotten Tomatoes rating in the ratings list (handle different possible source names)
                val rtRating = response.ratings.find { rating ->
                    rating.source.contains("Rotten", ignoreCase = true) ||
                    rating.source.contains("RT", ignoreCase = true)
                }

                if (rtRating != null) {
                    android.util.Log.d("OMDB", "Found RT rating: ${rtRating.value}")
                    // Parse "85%" to 85
                    val score = rtRating.value.replace("%", "").trim().toIntOrNull()
                    android.util.Log.d("OMDB", "Parsed RT score: $score")
                    score
                } else {
                    android.util.Log.d("OMDB", "No RT rating found in response")
                    null
                }
            } else {
                android.util.Log.d("OMDB", "OMDb response failed or no ratings: ${response.error}")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("OMDB", "Failed to fetch RT score: ${e.message}", e)
            null
        }
    }

    // Fetch IMDb rating from OMDb API (more accurate than TMDB)
    suspend fun fetchImdbRating(title: String): Float? {
        return try {
            android.util.Log.d("OMDB", "Fetching IMDb rating for: $title")
            val response = omdbApiService.getDetails(
                apiKey = NetworkModule.OMDB_API_KEY,
                title = title
            )
            if (response.response == "True") {
                val rating = response.imdbRating?.toFloatOrNull()
                android.util.Log.d("OMDB", "IMDb rating: $rating")
                rating
            } else {
                android.util.Log.d("OMDB", "OMDb response failed: ${response.error}")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("OMDB", "Failed to fetch IMDb rating: ${e.message}", e)
            null
        }
    }

    fun saveContent(
        title: String,
        year: Int?,
        endYear: Int? = null,
        type: ContentType,
        status: ContentStatus,
        posterUri: Uri?,
        posterUrl: String? = null,
        logoUrl: String? = null,
        filePath: String? = null, // Path to local video file
        showFolderPath: String? = null, // Path to TV show episodes folder
        tmdbId: Int? = null,
        genres: List<String>,
        runtimeMinutes: Int?,
        director: String?,
        cast: String?,
        userRating: Float?,
        imdbRating: Float?,
        rottenTomatoesScore: Int?,
        numberOfSeasons: Int? = null,
        episodesPerSeason: List<Int> = emptyList(),
        watchedDate: Long? = null,
        releaseDate: String? = null, // YYYY-MM-DD
        seasonWatchDates: Map<Int, Long> = emptyMap() // Season -> completion timestamp
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                saveError = null
            )

            try {
                // Get poster path - either from URI or download from URL
                val posterPath = when {
                    posterUri != null -> {
                        android.util.Log.d("TMDB", "Saving poster from manual selection")
                        saveImageToInternalStorage(posterUri)
                    }
                    posterUrl != null && posterUrl != "N/A" -> {
                        android.util.Log.d("TMDB", "Downloading poster from API: $posterUrl")
                        downloadAndSavePoster(posterUrl)
                    }
                    else -> {
                        android.util.Log.d("TMDB", "No poster source provided - saving without poster")
                        null
                    }
                }

                // Log if poster failed to save but continue anyway
                if (posterPath == null && (posterUri != null || posterUrl != null)) {
                    android.util.Log.w("TMDB", "Poster could not be saved, continuing without poster")
                }

                // Check for duplicate entry
                val existingItem = contentItemRepository.getContentItemByTitleAndType(title, type)
                if (existingItem != null) {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        saveError = "\"$title\" already exists in your collection"
                    )
                    return@launch
                }

                // Parse cast string into list
                val castList = cast?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
                
                // For TV shows with watched seasons, create watchedEpisodes map
                val watchedEpisodes: Map<Int, List<Int>> = if (type == ContentType.SERIES && seasonWatchDates.isNotEmpty()) {
                    seasonWatchDates.keys.associateWith { seasonNumber ->
                        val episodeCount = episodesPerSeason.getOrNull(seasonNumber - 1) ?: 0
                        (1..episodeCount).toList()
                    }
                } else emptyMap()

                val contentItem = ContentItem(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    posterPath = posterPath,
                    filePath = filePath,
                    logoUrl = logoUrl,
                    type = type,
                    status = status,
                    releaseYear = year,
                    endYear = if (type == ContentType.SERIES) endYear else null,
                    genre = genres,
                    runtime = runtimeMinutes,
                    director = director,
                    cast = castList,
                    userRating = userRating,
                    imdbRating = imdbRating,
                    rottenTomatoesScore = rottenTomatoesScore,
                    dateAdded = System.currentTimeMillis(),
                    dateWatched = if (status == ContentStatus.WATCHED) watchedDate ?: System.currentTimeMillis() else null,
                    tmdbId = tmdbId,
                    numberOfSeasons = if (type == ContentType.SERIES) numberOfSeasons else null,
                    episodesPerSeason = if (type == ContentType.SERIES) episodesPerSeason else emptyList(),
                    releaseDate = releaseDate,
                    watchedEpisodes = watchedEpisodes,
                    seasonWatchDates = seasonWatchDates,
                    showFolderPath = if (type == ContentType.SERIES) showFolderPath else null
                )

                contentItemRepository.insertContentItem(contentItem)
                
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    saveSuccess = true
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    saveError = e.message ?: "Save failed"
                )
            }
        }
    }

    fun updateContent(
        existingItem: ContentItem,
        title: String,
        year: Int?,
        endYear: Int? = null,
        type: ContentType,
        status: ContentStatus,
        posterUri: Uri?,
        posterUrl: String? = null,
        logoUrl: String? = null,
        filePath: String? = null, // Path to local video file
        showFolderPath: String? = null, // Path to TV show episodes folder
        tmdbId: Int? = null,
        genres: List<String>,
        runtimeMinutes: Int?,
        director: String?,
        cast: String?,
        userRating: Float?,
        imdbRating: Float?,
        rottenTomatoesScore: Int?,
        userNotes: String?,
        description: String?,
        numberOfSeasons: Int? = null,
        episodesPerSeason: List<Int> = emptyList(),
        watchedDate: Long? = null,
        releaseDate: String? = null,
        seasonWatchDates: Map<Int, Long>? = null // Season -> completion timestamp (null = keep existing)
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                saveError = null
            )

            try {
                // Determine poster path
                val posterPath = when {
                    posterUri != null -> {
                        // New poster selected from device
                        saveImageToInternalStorage(posterUri)
                    }
                    posterUrl != null && posterUrl != existingItem.posterPath && posterUrl != "N/A" -> {
                        // New poster URL from API
                        downloadAndSavePoster(posterUrl)
                    }
                    else -> {
                        // Keep existing poster
                        existingItem.posterPath
                    }
                }

                // Parse cast string into list
                val castList = cast?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
                
                // Calculate watchedEpisodes based on seasonWatchDates if provided
                val finalSeasonDates = seasonWatchDates ?: existingItem.seasonWatchDates
                val watchedEpisodes: Map<Int, List<Int>> = if (type == ContentType.SERIES && finalSeasonDates.isNotEmpty()) {
                    finalSeasonDates.keys.associateWith { seasonNumber ->
                        val episodeCount = episodesPerSeason.getOrNull(seasonNumber - 1) 
                            ?: existingItem.episodesPerSeason.getOrNull(seasonNumber - 1) ?: 0
                        (1..episodeCount).toList()
                    }
                } else existingItem.watchedEpisodes

                val updatedItem = existingItem.copy(
                    title = title,
                    posterPath = posterPath ?: existingItem.posterPath,
                    filePath = filePath, // Use passed value directly - null clears the video
                    logoUrl = logoUrl ?: existingItem.logoUrl,
                    type = type,
                    status = status,
                    releaseYear = year,
                    endYear = if (type == ContentType.SERIES) endYear else null,
                    genre = genres,
                    runtime = runtimeMinutes,
                    director = director,
                    cast = castList,
                    userRating = userRating,
                    imdbRating = imdbRating,
                    rottenTomatoesScore = rottenTomatoesScore,
                    userNotes = userNotes,
                    description = description,
                    tmdbId = tmdbId ?: existingItem.tmdbId,
                    dateWatched = if (status == ContentStatus.WATCHED) {
                        watchedDate ?: existingItem.dateWatched ?: System.currentTimeMillis()
                    } else {
                        null
                    },
                    numberOfSeasons = if (type == ContentType.SERIES) numberOfSeasons else null,
                    episodesPerSeason = if (type == ContentType.SERIES) episodesPerSeason else emptyList(),
                    releaseDate = releaseDate ?: existingItem.releaseDate,
                    watchedEpisodes = watchedEpisodes,
                    seasonWatchDates = finalSeasonDates,
                    showFolderPath = if (type == ContentType.SERIES) (showFolderPath ?: existingItem.showFolderPath) else null
                )

                contentItemRepository.updateContentItem(updatedItem)

                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    saveSuccess = true
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    saveError = e.message ?: "Update failed"
                )
            }
        }
    }

    private fun saveImageToInternalStorage(uri: Uri): String? {
        return try {
            val inputStream: InputStream = context.contentResolver.openInputStream(uri) ?: return null
            val fileName = "poster_${UUID.randomUUID()}.jpg"
            val file = File(context.filesDir, fileName)
            val outputStream = FileOutputStream(file)
            
            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private suspend fun downloadAndSavePoster(url: String): String? {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                android.util.Log.d("TMDB", "Downloading poster from: $url")

                // Download the image using OkHttp (since we already have it for Retrofit)
                val client = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .build()

                val request = okhttp3.Request.Builder()
                    .url(url)
                    .build()

                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    android.util.Log.e("TMDB", "Failed to download poster: ${response.code} - ${response.message}")
                    return@withContext null
                }

                val inputStream = response.body?.byteStream()
                if (inputStream == null) {
                    android.util.Log.e("TMDB", "Response body is null")
                    return@withContext null
                }

                val fileName = "poster_${UUID.randomUUID()}.jpg"
                val file = File(context.filesDir, fileName)
                val outputStream = FileOutputStream(file)

                inputStream.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }

                android.util.Log.d("TMDB", "Poster saved successfully to: ${file.absolutePath}")
                file.absolutePath
            } catch (e: java.net.UnknownHostException) {
                android.util.Log.e("TMDB", "No internet connection - Cannot download poster", e)
                null
            } catch (e: java.net.SocketTimeoutException) {
                android.util.Log.e("TMDB", "Download timeout - Poster too large or slow connection", e)
                null
            } catch (e: Exception) {
                android.util.Log.e("TMDB", "Error downloading poster: ${e.message}", e)
                e.printStackTrace()
                null
            }
        }
    }
}
