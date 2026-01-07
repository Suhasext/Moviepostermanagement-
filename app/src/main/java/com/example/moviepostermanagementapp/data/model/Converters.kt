package com.example.moviepostermanagementapp.data.model

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>): String {
        return value.joinToString(",")
    }

    @TypeConverter
    fun toStringList(value: String): List<String> {
        return if (value.isEmpty()) emptyList() else value.split(",")
    }

    @TypeConverter
    fun fromIntList(value: List<Int>): String {
        return value.joinToString(",")
    }

    @TypeConverter
    fun toIntList(value: String): List<Int> {
        return if (value.isEmpty()) emptyList() else value.split(",").mapNotNull { it.toIntOrNull() }
    }

    @TypeConverter
    fun fromContentType(value: ContentType): String {
        return value.name
    }

    @TypeConverter
    fun toContentType(value: String): ContentType {
        return ContentType.valueOf(value)
    }

    @TypeConverter
    fun fromContentStatus(value: ContentStatus): String {
        return value.name
    }

    @TypeConverter
    fun toContentStatus(value: String): ContentStatus {
        return ContentStatus.valueOf(value)
    }
    
    // Episode files: Map<String, String> (e.g., "S01E01" -> "/path/to/file.mp4")
    @TypeConverter
    fun fromEpisodeFilesMap(value: Map<String, String>): String {
        return value.entries.joinToString(";") { "${it.key}:${it.value}" }
    }
    
    @TypeConverter
    fun toEpisodeFilesMap(value: String): Map<String, String> {
        if (value.isEmpty()) return emptyMap()
        return value.split(";")
            .mapNotNull { entry ->
                val parts = entry.split(":", limit = 2)
                if (parts.size == 2) parts[0] to parts[1] else null
            }
            .toMap()
    }
    
    // Watched episodes: Map<Int, List<Int>> (e.g., 1 -> [1, 2, 3])
    @TypeConverter
    fun fromWatchedEpisodesMap(value: Map<Int, List<Int>>): String {
        return value.entries.joinToString(";") { entry ->
            "${entry.key}:${entry.value.joinToString(",")}"
        }
    }
    
    @TypeConverter
    fun toWatchedEpisodesMap(value: String): Map<Int, List<Int>> {
        if (value.isEmpty()) return emptyMap()
        return value.split(";")
            .mapNotNull { entry ->
                val parts = entry.split(":", limit = 2)
                if (parts.size == 2) {
                    val season = parts[0].toIntOrNull()
                    val episodes = if (parts[1].isEmpty()) emptyList() 
                                  else parts[1].split(",").mapNotNull { it.toIntOrNull() }
                    if (season != null) season to episodes else null
                } else null
            }
            .toMap()
    }
    
    // Season watch dates: Map<Int, Long> (e.g., 1 -> 1735238400000)
    @TypeConverter
    fun fromSeasonWatchDatesMap(value: Map<Int, Long>): String {
        return value.entries.joinToString(";") { "${it.key}:${it.value}" }
    }
    
    @TypeConverter
    fun toSeasonWatchDatesMap(value: String): Map<Int, Long> {
        if (value.isEmpty()) return emptyMap()
        return value.split(";")
            .mapNotNull { entry ->
                val parts = entry.split(":", limit = 2)
                if (parts.size == 2) {
                    val season = parts[0].toIntOrNull()
                    val timestamp = parts[1].toLongOrNull()
                    if (season != null && timestamp != null) season to timestamp else null
                } else null
            }
            .toMap()
    }
    
    // Episode names: Map<Int, Map<Int, String>> (e.g., seasonNumber -> (episodeNumber -> episodeName))
    // Format: "season|episode~name|episode~name;season|episode~name|episode~name"
    // Using | as inner separator and ~ for episode-name pairs to avoid conflicts with names containing commas/colons
    @TypeConverter
    fun fromEpisodeNamesMap(value: Map<Int, Map<Int, String>>): String {
        return value.entries.joinToString(";") { seasonEntry ->
            val seasonNumber = seasonEntry.key
            val episodesStr = seasonEntry.value.entries.joinToString("|") { episodeEntry ->
                "${episodeEntry.key}~${episodeEntry.value.replace(";", "").replace("|", "").replace("~", "")}"
            }
            "$seasonNumber|$episodesStr"
        }
    }
    
    @TypeConverter
    fun toEpisodeNamesMap(value: String): Map<Int, Map<Int, String>> {
        if (value.isEmpty()) return emptyMap()
        
        val result = mutableMapOf<Int, Map<Int, String>>()
        
        value.split(";").forEach { seasonEntry ->
            if (seasonEntry.isNotEmpty()) {
                val parts = seasonEntry.split("|")
                if (parts.isNotEmpty()) {
                    val seasonNumber = parts[0].toIntOrNull()
                    if (seasonNumber != null && parts.size > 1) {
                        val episodesMap = mutableMapOf<Int, String>()
                        parts.drop(1).forEach { episodePart ->
                            val episodeParts = episodePart.split("~", limit = 2)
                            if (episodeParts.size == 2) {
                                val episodeNumber = episodeParts[0].toIntOrNull()
                                val episodeName = episodeParts[1]
                                if (episodeNumber != null) {
                                    episodesMap[episodeNumber] = episodeName
                                }
                            }
                        }
                        result[seasonNumber] = episodesMap
                    }
                }
            }
        }
        
        return result
    }
}

