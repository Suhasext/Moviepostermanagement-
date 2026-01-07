package com.example.moviepostermanagementapp.data.model

import androidx.compose.runtime.Immutable

/**
 * Immutable wrapper for ContentItem to ensure Compose treats it as stable.
 * This prevents unnecessary recompositions when the content hasn't actually changed.
 * 
 * Key optimizations:
 * 1. @Immutable annotation tells Compose this object won't change after creation
 * 2. Converts mutable collections (List, Map) to immutable versions
 * 3. Used in UI layer for rendering, while original ContentItem remains for Room operations
 */
@Immutable
data class ImmutableContentItem(
    val id: String,
    val title: String,
    val posterPath: String?,
    val type: ContentType,
    val status: ContentStatus,
    val imdbRating: Float?,
    val userRating: Float?,
    val releaseYear: Int?,
    val dateAdded: Long
) {
    companion object {
        /**
         * Converts a ContentItem to its immutable representation for UI rendering.
         * Only includes fields needed for the grid/list display to minimize memory footprint.
         */
        fun fromContentItem(item: ContentItem): ImmutableContentItem {
            return ImmutableContentItem(
                id = item.id,
                title = item.title,
                posterPath = item.posterPath,
                type = item.type,
                status = item.status,
                imdbRating = item.imdbRating,
                userRating = item.userRating,
                releaseYear = item.releaseYear,
                dateAdded = item.dateAdded
            )
        }
    }
}
