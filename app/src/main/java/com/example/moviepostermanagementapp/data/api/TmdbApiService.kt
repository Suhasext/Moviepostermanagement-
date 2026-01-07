package com.example.moviepostermanagementapp.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {

    // Search for movies
    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbSearchResponse<TmdbMovieResult>

    // Search for TV shows
    @GET("search/tv")
    suspend fun searchTvShows(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbSearchResponse<TmdbTvResult>

    // Search for both movies and TV shows
    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbSearchResponse<TmdbMultiResult>

    // Get movie details
    @GET("movie/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Int,
        @Query("append_to_response") appendToResponse: String = "credits,external_ids"
    ): TmdbMovieDetails

    // Get TV show details
    @GET("tv/{tv_id}")
    suspend fun getTvDetails(
        @Path("tv_id") tvId: Int,
        @Query("append_to_response") appendToResponse: String = "credits,external_ids"
    ): TmdbTvDetails

    // Get TV season details
    @GET("tv/{tv_id}/season/{season_number}")
    suspend fun getSeasonDetails(
        @Path("tv_id") tvId: Int,
        @Path("season_number") seasonNumber: Int
    ): TmdbSeasonDetails

    // Get movie images (including logos)
    @GET("movie/{movie_id}/images")
    suspend fun getMovieImages(
        @Path("movie_id") movieId: Int,
        @Query("include_image_language") includeImageLanguage: String = "en,null"
    ): TmdbImagesResponse

    // Get TV show images (including logos)
    @GET("tv/{tv_id}/images")
    suspend fun getTvImages(
        @Path("tv_id") tvId: Int,
        @Query("include_image_language") includeImageLanguage: String = "en,null"
    ): TmdbImagesResponse

    // Find by external ID (e.g. IMDB ID)
    @GET("find/{external_id}")
    suspend fun findByExternalId(
        @Path("external_id") externalId: String,
        @Query("external_source") externalSource: String = "imdb_id"
    ): TmdbFindResponse
}

data class TmdbFindResponse(
    @SerializedName("movie_results") val movieResults: List<TmdbMovieResult>,
    @SerializedName("tv_results") val tvResults: List<TmdbTvResult>
)

// Images response (for logos)
data class TmdbImagesResponse(
    @SerializedName("id") val id: Int,
    @SerializedName("logos") val logos: List<TmdbImageData>?,
    @SerializedName("backdrops") val backdrops: List<TmdbImageData>?,
    @SerializedName("posters") val posters: List<TmdbImageData>?
)

data class TmdbImageData(
    @SerializedName("file_path") val filePath: String,
    @SerializedName("iso_639_1") val language: String?,
    @SerializedName("aspect_ratio") val aspectRatio: Double?,
    @SerializedName("width") val width: Int?,
    @SerializedName("height") val height: Int?,
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("vote_count") val voteCount: Int?
)

// Generic search response
data class TmdbSearchResponse<T>(
    @SerializedName("page") val page: Int,
    @SerializedName("results") val results: List<T>,
    @SerializedName("total_pages") val totalPages: Int,
    @SerializedName("total_results") val totalResults: Int
)

// Movie search result
data class TmdbMovieResult(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("original_title") val originalTitle: String?,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("release_date") val releaseDate: String?,
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("vote_count") val voteCount: Int?,
    @SerializedName("genre_ids") val genreIds: List<Int>?,
    @SerializedName("popularity") val popularity: Double?
)

// TV show search result
data class TmdbTvResult(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("original_name") val originalName: String?,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("first_air_date") val firstAirDate: String?,
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("vote_count") val voteCount: Int?,
    @SerializedName("genre_ids") val genreIds: List<Int>?,
    @SerializedName("popularity") val popularity: Double?
)

// Multi search result (can be movie, tv, or person)
data class TmdbMultiResult(
    @SerializedName("id") val id: Int,
    @SerializedName("media_type") val mediaType: String, // "movie", "tv", or "person"
    @SerializedName("title") val title: String?, // For movies
    @SerializedName("name") val name: String?, // For TV shows and persons
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("release_date") val releaseDate: String?, // For movies
    @SerializedName("first_air_date") val firstAirDate: String?, // For TV shows
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("vote_count") val voteCount: Int?,
    @SerializedName("genre_ids") val genreIds: List<Int>?,
    @SerializedName("popularity") val popularity: Double?
) {
    // Helper to get display title regardless of type
    fun getDisplayTitle(): String = title ?: name ?: "Unknown"

    // Helper to get display date regardless of type
    fun getDisplayDate(): String? = releaseDate ?: firstAirDate
}

// Movie details
data class TmdbMovieDetails(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("original_title") val originalTitle: String?,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("release_date") val releaseDate: String?,
    @SerializedName("runtime") val runtime: Int?, // In minutes
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("vote_count") val voteCount: Int?,
    @SerializedName("genres") val genres: List<TmdbGenre>?,
    @SerializedName("credits") val credits: TmdbCredits?,
    @SerializedName("external_ids") val externalIds: TmdbExternalIds?,
    @SerializedName("status") val status: String?,
    @SerializedName("budget") val budget: Long?,
    @SerializedName("revenue") val revenue: Long?,
    @SerializedName("tagline") val tagline: String?,
    @SerializedName("production_companies") val productionCompanies: List<TmdbProductionCompany>?
)

// TV show details
data class TmdbTvDetails(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("original_name") val originalName: String?,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("first_air_date") val firstAirDate: String?,
    @SerializedName("last_air_date") val lastAirDate: String?,
    @SerializedName("episode_run_time") val episodeRunTime: List<Int>?,
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("vote_count") val voteCount: Int?,
    @SerializedName("genres") val genres: List<TmdbGenre>?,
    @SerializedName("credits") val credits: TmdbCredits?,
    @SerializedName("external_ids") val externalIds: TmdbExternalIds?,
    @SerializedName("status") val status: String?, // "Returning Series", "Ended", etc.
    @SerializedName("number_of_seasons") val numberOfSeasons: Int?,
    @SerializedName("number_of_episodes") val numberOfEpisodes: Int?,
    @SerializedName("seasons") val seasons: List<TmdbSeason>?,
    @SerializedName("created_by") val createdBy: List<TmdbCreator>?,
    @SerializedName("networks") val networks: List<TmdbNetwork>?,
    @SerializedName("type") val type: String? // "Scripted", "Documentary", "Miniseries", etc.
)

// Season details
data class TmdbSeasonDetails(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String?,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("season_number") val seasonNumber: Int?,
    @SerializedName("air_date") val airDate: String?,
    @SerializedName("episodes") val episodes: List<TmdbEpisode>?
)

// Episode details
data class TmdbEpisode(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String?,
    @SerializedName("overview") val overview: String?,
    @SerializedName("episode_number") val episodeNumber: Int?,
    @SerializedName("season_number") val seasonNumber: Int?,
    @SerializedName("air_date") val airDate: String?,
    @SerializedName("still_path") val stillPath: String?,
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("runtime") val runtime: Int?
)

// Genre
data class TmdbGenre(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String
)

// Credits (cast and crew)
data class TmdbCredits(
    @SerializedName("cast") val cast: List<TmdbCastMember>?,
    @SerializedName("crew") val crew: List<TmdbCrewMember>?
)

// Cast member
data class TmdbCastMember(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("character") val character: String?,
    @SerializedName("profile_path") val profilePath: String?,
    @SerializedName("order") val order: Int?,
    @SerializedName("known_for_department") val knownForDepartment: String?
)

// Crew member
data class TmdbCrewMember(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("job") val job: String?,
    @SerializedName("department") val department: String?,
    @SerializedName("profile_path") val profilePath: String?
)

// External IDs (IMDB, etc.)
data class TmdbExternalIds(
    @SerializedName("imdb_id") val imdbId: String?,
    @SerializedName("tvdb_id") val tvdbId: Int?,
    @SerializedName("facebook_id") val facebookId: String?,
    @SerializedName("instagram_id") val instagramId: String?,
    @SerializedName("twitter_id") val twitterId: String?
)

// Season info in TV details
data class TmdbSeason(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String?,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("season_number") val seasonNumber: Int?,
    @SerializedName("episode_count") val episodeCount: Int?,
    @SerializedName("air_date") val airDate: String?
)

// Creator (for TV shows)
data class TmdbCreator(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("profile_path") val profilePath: String?
)

// Production company
data class TmdbProductionCompany(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("logo_path") val logoPath: String?,
    @SerializedName("origin_country") val originCountry: String?
)

// Network (for TV shows)
data class TmdbNetwork(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("logo_path") val logoPath: String?,
    @SerializedName("origin_country") val originCountry: String?
)

// Helper object for building image URLs
object TmdbImageUtils {
    private const val BASE_URL = "https://image.tmdb.org/t/p/"

    // Poster sizes: w92, w154, w185, w342, w500, w780, original
    enum class PosterSize(val size: String) {
        TINY("w92"),
        SMALL("w154"),
        MEDIUM("w185"),
        LARGE("w342"),
        EXTRA_LARGE("w500"),
        HIGH_QUALITY("w780"),
        ORIGINAL("original")
    }

    // Backdrop sizes: w300, w780, w1280, original
    enum class BackdropSize(val size: String) {
        SMALL("w300"),
        MEDIUM("w780"),
        LARGE("w1280"),
        ORIGINAL("original")
    }

    // Profile sizes: w45, w185, h632, original
    enum class ProfileSize(val size: String) {
        TINY("w45"),
        MEDIUM("w185"),
        LARGE("h632"),
        ORIGINAL("original")
    }

    // Logo sizes: w45, w92, w154, w185, w300, w500, original
    enum class LogoSize(val size: String) {
        TINY("w45"),
        SMALL("w92"),
        MEDIUM("w154"),
        LARGE("w185"),
        EXTRA_LARGE("w300"),
        HIGH_QUALITY("w500"),
        ORIGINAL("original")
    }

    fun getPosterUrl(posterPath: String?, size: PosterSize = PosterSize.HIGH_QUALITY): String? {
        return posterPath?.let { "$BASE_URL${size.size}$it" }
    }

    fun getBackdropUrl(backdropPath: String?, size: BackdropSize = BackdropSize.LARGE): String? {
        return backdropPath?.let { "$BASE_URL${size.size}$it" }
    }

    fun getProfileUrl(profilePath: String?, size: ProfileSize = ProfileSize.MEDIUM): String? {
        return profilePath?.let { "$BASE_URL${size.size}$it" }
    }

    fun getLogoUrl(logoPath: String?, size: LogoSize = LogoSize.HIGH_QUALITY): String? {
        return logoPath?.let { "$BASE_URL${size.size}$it" }
    }

    // Get the best logo from a list (prefer English, then highest voted)
    fun getBestLogo(logos: List<TmdbImageData>?): String? {
        if (logos.isNullOrEmpty()) return null

        // First try to find English logo
        val englishLogo = logos.filter { it.language == "en" }
            .maxByOrNull { it.voteAverage ?: 0.0 }

        if (englishLogo != null) return getLogoUrl(englishLogo.filePath)

        // Then try null language (usually text-free logos)
        val nullLangLogo = logos.filter { it.language == null }
            .maxByOrNull { it.voteAverage ?: 0.0 }

        if (nullLangLogo != null) return getLogoUrl(nullLangLogo.filePath)

        // Finally, just get the highest voted logo
        val bestLogo = logos.maxByOrNull { it.voteAverage ?: 0.0 }
        return bestLogo?.let { getLogoUrl(it.filePath) }
    }
}

// Genre IDs mapping (useful for search results that only have IDs)
object TmdbGenres {
    val movieGenres = mapOf(
        28 to "Action",
        12 to "Adventure",
        16 to "Animation",
        35 to "Comedy",
        80 to "Crime",
        99 to "Documentary",
        18 to "Drama",
        10751 to "Family",
        14 to "Fantasy",
        36 to "History",
        27 to "Horror",
        10402 to "Music",
        9648 to "Mystery",
        10749 to "Romance",
        878 to "Science Fiction",
        10770 to "TV Movie",
        53 to "Thriller",
        10752 to "War",
        37 to "Western"
    )

    val tvGenres = mapOf(
        10759 to "Action & Adventure",
        16 to "Animation",
        35 to "Comedy",
        80 to "Crime",
        99 to "Documentary",
        18 to "Drama",
        10751 to "Family",
        10762 to "Kids",
        9648 to "Mystery",
        10763 to "News",
        10764 to "Reality",
        10765 to "Sci-Fi & Fantasy",
        10766 to "Soap",
        10767 to "Talk",
        10768 to "War & Politics",
        37 to "Western"
    )

    fun getGenreNames(genreIds: List<Int>?, isMovie: Boolean): List<String> {
        if (genreIds == null) return emptyList()
        val genreMap = if (isMovie) movieGenres else tvGenres
        return genreIds.mapNotNull { genreMap[it] }
    }
}

