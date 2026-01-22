package com.example.moviepostermanagementapp.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "content_items",
    indices = [
        Index(value = ["status"]),
        Index(value = ["type"]),
        // Optimize for common sorting: dateAdded DESC, title ASC
        Index(value = ["dateAdded", "title"], orders = [Index.Order.DESC, Index.Order.ASC]),
        // Optimize for release notifications
        Index(value = ["status", "releaseNotificationSent", "releaseDate"])
    ]
)
data class ContentItem(
    @PrimaryKey
    val id: String,
    val title: String,
    val posterPath: String? = null,
    val filePath: String? = null, // Path to local video file
    val logoUrl: String? = null, // TMDB logo image URL for stylized title display
    val type: ContentType,
    val status: ContentStatus,
    val imdbRating: Float? = null,
    val rottenTomatoesScore: Int? = null,
    val description: String? = null,
    val releaseYear: Int? = null,
    val endYear: Int? = null, // For series: end year (null if still ongoing)
    val director: String? = null,
    val cast: List<String> = emptyList(),
    val genre: List<String> = emptyList(),
    val runtime: Int? = null,
    val userRating: Float? = null,
    val userNotes: String? = null,
    val dateAdded: Long,
    val dateWatched: Long? = null,
    val imdbId: String? = null,
    val tmdbId: Int? = null, // TMDB ID for fetching logos later
    val lastPlaybackPosition: Long = 0, // Last playback position in milliseconds
    // Series-specific fields
    val numberOfSeasons: Int? = null,
    val episodesPerSeason: List<Int> = emptyList(), // List where index = season-1, value = episode count
    
    // Notification fields
    val releaseDate: String? = null, // Format: YYYY-MM-DD
    val releaseNotificationSent: Boolean = false,
    
    // Episode tracking fields (for TV shows)
    val showFolderPath: String? = null, // Root folder for show files
    val episodeFiles: Map<String, String> = emptyMap(), // Map of "S01E01" -> file path
    val watchedEpisodes: Map<Int, List<Int>> = emptyMap(), // Map of seasonNumber -> list of watched episode numbers
    val seasonWatchDates: Map<Int, Long> = emptyMap(), // Map of seasonNumber -> completion timestamp
    
    // Cached episode names for offline access
    // Map of seasonNumber -> (episodeNumber -> episodeName)
    val episodeNames: Map<Int, Map<Int, String>> = emptyMap()
)
