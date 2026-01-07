package com.example.moviepostermanagementapp.util

import com.example.moviepostermanagementapp.data.model.ParsedMediaFile
import java.io.File
import java.util.regex.Pattern

/**
 * Utility class to parse media file names and extract metadata
 * Handles various naming conventions from popular sources
 */
object MediaFileParser {
    
    // Common video extensions
    private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v")
    
    // Patterns for extracting year (1900-2099)
    private val YEAR_PATTERN = Pattern.compile("[(\\[]?(19\\d{2}|20\\d{2})[)\\]]?")
    
    // Patterns for extracting season and episode
    private val SEASON_EPISODE_PATTERNS = listOf(
        Pattern.compile("[Ss](\\d{1,2})[Ee](\\d{1,2})"),  // S01E01, s1e1
        Pattern.compile("(\\d{1,2})x(\\d{1,2})"),  // 1x01
        Pattern.compile("[Ss]eason[\\s.]*(\\d{1,2})[\\s.]*[Ee]pisode[\\s.]*(\\d{1,2})", Pattern.CASE_INSENSITIVE),
        Pattern.compile("[Ss](\\d{1,2})\\s*-\\s*[Ee](\\d{1,2})"),  // S01 - E01
    )
    
    // Pattern for quality indicators
    private val QUALITY_PATTERN = Pattern.compile("(480p|720p|1080p|2160p|4K|UHD|HD|SD|BluRay|WEB-DL|WEBRip|HDRip)", Pattern.CASE_INSENSITIVE)
    
    // Common noise words to remove
    private val NOISE_WORDS = setOf(
        "bluray", "brrip", "webrip", "web-dl", "hdtv", "hdrip", "dvdrip",
        "x264", "x265", "h264", "h265", "aac", "ac3", "dts",
        "proper", "repack", "internal", "limited", "extended",
        "directors", "cut", "unrated", "yify", "rarbg", "etrg"
    )
    
    /**
     * Parse a media file and extract metadata
     */
    fun parseMediaFile(file: File): ParsedMediaFile? {
        return parseMediaData(file.nameWithoutExtension, file.extension.lowercase(), file.absolutePath, file.name, file)
    }

    /**
     * Parse a media file from name and path (e.g. URI)
     */
    fun parseMediaFile(fileName: String, filePath: String): ParsedMediaFile? {
        val extension = fileName.substringAfterLast('.', "")
        val nameWithoutExtension = fileName.substringBeforeLast('.')
        if (nameWithoutExtension.isEmpty() || extension.isEmpty()) return null
        return parseMediaData(nameWithoutExtension, extension.lowercase(), filePath, fileName, null)
    }

    private fun parseMediaData(
        nameWithoutExtension: String,
        extension: String,
        filePath: String,
        fullFileName: String,
        file: File?
    ): ParsedMediaFile? {
        // Check if it's a video file
        if (extension !in VIDEO_EXTENSIONS) {
            return null
        }
        
        // Extract year
        val yearMatcher = YEAR_PATTERN.matcher(nameWithoutExtension)
        val year = if (yearMatcher.find()) {
            yearMatcher.group(1)?.toIntOrNull()
        } else null
        
        // Try to extract season and episode
        var seasonNumber: Int? = null
        var episodeNumber: Int? = null
        var matchedPattern: String? = null
        
        for (pattern in SEASON_EPISODE_PATTERNS) {
            val matcher = pattern.matcher(nameWithoutExtension)
            if (matcher.find()) {
                seasonNumber = matcher.group(1)?.toIntOrNull()
                episodeNumber = matcher.group(2)?.toIntOrNull()
                matchedPattern = matcher.group(0)
                break
            }
        }
        
        val isMovie = seasonNumber == null && episodeNumber == null
        
        // Extract quality
        val qualityMatcher = QUALITY_PATTERN.matcher(nameWithoutExtension)
        val quality = if (qualityMatcher.find()) {
            qualityMatcher.group(1)
        } else null
        
        // Extract title by cleaning the filename
        val title = extractTitle(nameWithoutExtension, year, matchedPattern, quality)
        
        // Calculate confidence based on what we found
        val confidence = calculateConfidence(title, year, isMovie, seasonNumber, episodeNumber)
        
        return ParsedMediaFile(
            file = file,
            filePath = filePath,
            fileName = fullFileName,
            title = title,
            year = year,
            isMovie = isMovie,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            quality = quality,
            confidence = confidence
        )
    }
    
    /**
     * Extract clean title from filename
     */
    private fun extractTitle(
        fileName: String,
        year: Int?,
        episodePattern: String?,
        quality: String?
    ): String {
        var cleanTitle = fileName
        
        // Remove year
        if (year != null) {
            cleanTitle = cleanTitle.replace("($year)", "")
                .replace("[$year]", "")
                .replace(year.toString(), "")
        }
        
        // Remove episode pattern
        if (episodePattern != null) {
            cleanTitle = cleanTitle.replace(episodePattern, "")
        }
        
        // Remove quality
        if (quality != null) {
            cleanTitle = cleanTitle.replace(quality, "", ignoreCase = true)
        }
        
        // Remove noise words
        for (noise in NOISE_WORDS) {
            cleanTitle = cleanTitle.replace(noise, "", ignoreCase = true)
        }
        
        // Replace dots, underscores, and multiple spaces with single space
        cleanTitle = cleanTitle.replace("[._-]+".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
        
        // Remove common brackets and parentheses content
        cleanTitle = cleanTitle.replace("\\[.*?\\]".toRegex(), "")
            .replace("\\(.*?\\)".toRegex(), "")
            .trim()
        
        return cleanTitle
    }
    
    /**
     * Calculate confidence score (0-1)
     */
    private fun calculateConfidence(
        title: String,
        year: Int?,
        isMovie: Boolean,
        seasonNumber: Int?,
        episodeNumber: Int?
    ): Float {
        var score = 0.5f // Base score
        
        // Title is not empty and reasonable length
        if (title.length >= 2) {
            score += 0.2f
        }
        
        // Has year for movies
        if (isMovie && year != null) {
            score += 0.2f
        }
        
        // Has season/episode for TV shows
        if (!isMovie && seasonNumber != null && episodeNumber != null) {
            score += 0.2f
        }
        
        // Title has multiple words (more specific)
        if (title.split(" ").size > 1) {
            score += 0.1f
        }
        
        return score.coerceIn(0f, 1f)
    }
    
    /**
     * Batch parse multiple files
     */
    fun parseMediaFiles(files: List<File>): List<ParsedMediaFile> {
        return files.mapNotNull { parseMediaFile(it) }
    }
    
    /**
     * Generate episode key (e.g., "S01E01")
     */
    fun generateEpisodeKey(seasonNumber: Int, episodeNumber: Int): String {
        return "S%02dE%02d".format(seasonNumber, episodeNumber)
    }
}
