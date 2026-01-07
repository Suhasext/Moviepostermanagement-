package com.example.moviepostermanagementapp.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

interface OmdbApiService {

    @GET("/")
    suspend fun searchByTitle(
        @Query("apikey") apiKey: String,
        @Query("s") searchQuery: String,
        @Query("type") type: String? = null // "movie" or "series"
    ): OmdbSearchResponse

    @GET("/")
    suspend fun getDetails(
        @Query("apikey") apiKey: String,
        @Query("i") imdbId: String? = null,
        @Query("t") title: String? = null
    ): OmdbDetailsResponse

    @GET("/")
    suspend fun getSeasonDetails(
        @Query("apikey") apiKey: String,
        @Query("i") imdbId: String,
        @Query("Season") season: Int
    ): OmdbSeasonResponse
}

// Search Response
data class OmdbSearchResponse(
    @SerializedName("Search") val results: List<OmdbSearchResult>?,
    @SerializedName("Response") val response: String,
    @SerializedName("Error") val error: String?
)

data class OmdbSearchResult(
    @SerializedName("Title") val title: String,
    @SerializedName("Year") val year: String,
    @SerializedName("imdbID") val imdbId: String,
    @SerializedName("Type") val type: String, // "movie" or "series"
    @SerializedName("Poster") val poster: String
)

// Details Response
data class OmdbDetailsResponse(
    @SerializedName("Title") val title: String?,
    @SerializedName("Year") val year: String?,
    @SerializedName("Genre") val genre: String?,
    @SerializedName("Director") val director: String?,
    @SerializedName("Writer") val writer: String?, // For series, this contains creator info
    @SerializedName("Actors") val actors: String?,
    @SerializedName("Runtime") val runtime: String?,
    @SerializedName("Plot") val plot: String?,
    @SerializedName("Poster") val poster: String?,
    @SerializedName("imdbRating") val imdbRating: String?,
    @SerializedName("Ratings") val ratings: List<Rating>?,
    @SerializedName("Type") val type: String?,
    @SerializedName("totalSeasons") val totalSeasons: String?, // For series
    @SerializedName("Response") val response: String,
    @SerializedName("Error") val error: String?
)

data class Rating(
    @SerializedName("Source") val source: String,
    @SerializedName("Value") val value: String
)

// Season Response (for getting episode counts)
data class OmdbSeasonResponse(
    @SerializedName("Title") val title: String?,
    @SerializedName("Season") val season: String?,
    @SerializedName("totalSeasons") val totalSeasons: String?,
    @SerializedName("Episodes") val episodes: List<OmdbEpisode>?,
    @SerializedName("Response") val response: String,
    @SerializedName("Error") val error: String?
)

data class OmdbEpisode(
    @SerializedName("Title") val title: String?,
    @SerializedName("Episode") val episode: String?,
    @SerializedName("imdbID") val imdbId: String?
)

