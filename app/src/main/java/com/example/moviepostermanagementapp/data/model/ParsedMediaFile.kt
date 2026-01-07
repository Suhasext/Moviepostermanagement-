package com.example.moviepostermanagementapp.data.model

import java.io.File

/**
 * Represents a parsed media file with extracted metadata
 */
data class ParsedMediaFile(
    val file: File? = null,
    val filePath: String,
    val fileName: String,
    val title: String,
    val year: Int? = null,
    val isMovie: Boolean,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val quality: String? = null, // e.g., "1080p", "4K"
    val confidence: Float = 0f // 0-1, how confident we are in the parsing
)

/**
 * Result of attempting to match a parsed file to content in the database
 */
data class MediaMatchResult(
    val parsedFile: ParsedMediaFile,
    val matchedContentId: String? = null,
    val matchScore: Float = 0f, // 0-1, how well it matches
    val matchReason: String = ""
)
