package com.example.moviepostermanagementapp.util

import com.example.moviepostermanagementapp.data.model.ContentItem
import com.example.moviepostermanagementapp.data.model.ContentType
import com.example.moviepostermanagementapp.data.model.MediaMatchResult
import com.example.moviepostermanagementapp.data.model.ParsedMediaFile

/**
 * Utility to match parsed media files to content items in the database
 */
object MediaMatcher {
    
    /**
     * Match a parsed media file to a list of content items
     * Returns the best match or null if no good match found
     */
    fun findBestMatch(
        parsedFile: ParsedMediaFile,
        contentItems: List<ContentItem>,
        minConfidenceThreshold: Float = 0.6f
    ): MediaMatchResult {
        
        if (contentItems.isEmpty()) {
            return MediaMatchResult(
                parsedFile = parsedFile,
                matchedContentId = null,
                matchScore = 0f,
                matchReason = "No content items in database"
            )
        }
        
        // Filter by type first
        val candidateItems = if (parsedFile.isMovie) {
            contentItems.filter { it.type == ContentType.MOVIE }
        } else {
            contentItems.filter { it.type == ContentType.SERIES }
        }
        
        return findBestMatchInCandidates(parsedFile, candidateItems, minConfidenceThreshold)
    }

    /**
     * Internal helper to find best match within a pre-filtered list of candidates
     */
    private fun findBestMatchInCandidates(
        parsedFile: ParsedMediaFile,
        candidateItems: List<ContentItem>,
        minConfidenceThreshold: Float
    ): MediaMatchResult {
        if (candidateItems.isEmpty()) {
            return MediaMatchResult(
                parsedFile = parsedFile,
                matchedContentId = null,
                matchScore = 0f,
                matchReason = "No ${if (parsedFile.isMovie) "movies" else "TV shows"} in database"
            )
        }
        
        // Find best match
        var bestMatch: ContentItem? = null
        var bestScore = 0f
        var bestReason = ""
        
        for (item in candidateItems) {
            val (score, reason) = calculateMatchScore(parsedFile, item)
            if (score > bestScore) {
                bestScore = score
                bestMatch = item
                bestReason = reason
            }
        }
        
        // Check if match meets threshold
        return if (bestScore >= minConfidenceThreshold && bestMatch != null) {
            MediaMatchResult(
                parsedFile = parsedFile,
                matchedContentId = bestMatch.id,
                matchScore = bestScore,
                matchReason = bestReason
            )
        } else {
            MediaMatchResult(
                parsedFile = parsedFile,
                matchedContentId = null,
                matchScore = bestScore,
                matchReason = "No confident match found (best: ${bestScore.times(100).toInt()}%)"
            )
        }
    }
    
    /**
     * Calculate how well a parsed file matches a content item
     * Returns score (0-1) and reason
     */
    private fun calculateMatchScore(
        parsedFile: ParsedMediaFile,
        contentItem: ContentItem
    ): Pair<Float, String> {
        var score = 0f
        val reasons = mutableListOf<String>()
        
        // Title similarity (most important)
        val titleScore = calculateTitleSimilarity(parsedFile.title, contentItem.title)
        score += titleScore * 0.6f
        if (titleScore > 0.7f) {
            reasons.add("Title match: ${(titleScore * 100).toInt()}%")
        }
        
        // Year match (for movies)
        if (parsedFile.isMovie && parsedFile.year != null && contentItem.releaseYear != null) {
            if (parsedFile.year == contentItem.releaseYear) {
                score += 0.3f
                reasons.add("Year match: ${parsedFile.year}")
            } else if (Math.abs(parsedFile.year - contentItem.releaseYear) == 1) {
                // Allow 1 year difference (release dates can vary)
                score += 0.15f
                reasons.add("Year close: ${parsedFile.year} vs ${contentItem.releaseYear}")
            }
        }
        
        // For TV shows, check if season/episode makes sense
        if (!parsedFile.isMovie && contentItem.type == ContentType.SERIES) {
            if (parsedFile.seasonNumber != null && contentItem.numberOfSeasons != null) {
                if (parsedFile.seasonNumber <= contentItem.numberOfSeasons) {
                    score += 0.2f
                    reasons.add("Valid season: S${parsedFile.seasonNumber}")
                } else {
                    score -= 0.2f // Penalize if season doesn't exist
                }
            }
            
            // Check episode count if available
            if (parsedFile.seasonNumber != null && parsedFile.episodeNumber != null) {
                val seasonIndex = parsedFile.seasonNumber - 1
                if (seasonIndex >= 0 && seasonIndex < contentItem.episodesPerSeason.size) {
                    val maxEpisodes = contentItem.episodesPerSeason[seasonIndex]
                    if (parsedFile.episodeNumber <= maxEpisodes) {
                        score += 0.1f
                        reasons.add("Valid episode: E${parsedFile.episodeNumber}")
                    }
                }
            }
        }
        
        val reasonString = if (reasons.isNotEmpty()) reasons.joinToString(", ") else "No strong indicators"
        return Pair(score.coerceIn(0f, 1f), reasonString)
    }
    
    /**
     * Calculate similarity between two titles (0-1)
     * Uses a combination of techniques: exact match, normalized match, and fuzzy matching
     */
    private fun calculateTitleSimilarity(title1: String, title2: String): Float {
        val normalized1 = normalizeTitle(title1)
        val normalized2 = normalizeTitle(title2)
        
        // Exact match
        if (normalized1 == normalized2) {
            return 1.0f
        }
        
        // Contains match
        if (normalized1.contains(normalized2) || normalized2.contains(normalized1)) {
            return 0.9f
        }
        
        // Levenshtein distance based similarity
        val distance = levenshteinDistance(normalized1, normalized2)
        val maxLength = maxOf(normalized1.length, normalized2.length)
        
        if (maxLength == 0) return 0f
        
        return 1f - (distance.toFloat() / maxLength.toFloat())
    }
    
    /**
     * Normalize title for comparison
     */
    private fun normalizeTitle(title: String): String {
        return title.lowercase()
            .replace("&", "and")
            .replace("[^a-z0-9]+".toRegex(), "")
    }
    
    /**
     * Calculate Levenshtein distance between two strings
     */
    private fun levenshteinDistance(s1: String, s2: String): Int {
        val len1 = s1.length
        val len2 = s2.length
        
        val dp = Array(len1 + 1) { IntArray(len2 + 1) }
        
        for (i in 0..len1) {
            dp[i][0] = i
        }
        
        for (j in 0..len2) {
            dp[0][j] = j
        }
        
        for (i in 1..len1) {
            for (j in 1..len2) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,      // deletion
                    dp[i][j - 1] + 1,      // insertion
                    dp[i - 1][j - 1] + cost // substitution
                )
            }
        }
        
        return dp[len1][len2]
    }
    
    /**
     * Batch match multiple parsed files
     */
    fun matchFiles(
        parsedFiles: List<ParsedMediaFile>,
        contentItems: List<ContentItem>,
        minConfidenceThreshold: Float = 0.6f
    ): List<MediaMatchResult> {
        if (contentItems.isEmpty()) {
            return parsedFiles.map {
                MediaMatchResult(
                    parsedFile = it,
                    matchedContentId = null,
                    matchScore = 0f,
                    matchReason = "No content items in database"
                )
            }
        }

        // Optimization: Filter by type once, outside the loop
        val movies = contentItems.filter { it.type == ContentType.MOVIE }
        val series = contentItems.filter { it.type == ContentType.SERIES }

        return parsedFiles.map { parsedFile ->
            val candidates = if (parsedFile.isMovie) movies else series
            findBestMatchInCandidates(parsedFile, candidates, minConfidenceThreshold)
        }
    }
}
