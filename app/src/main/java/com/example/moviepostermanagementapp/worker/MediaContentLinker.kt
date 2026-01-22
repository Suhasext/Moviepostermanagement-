package com.example.moviepostermanagementapp.worker

import android.util.Log
import com.example.moviepostermanagementapp.data.model.ContentItem
import com.example.moviepostermanagementapp.data.model.MediaMatchResult
import com.example.moviepostermanagementapp.data.repository.ContentItemRepository
import com.example.moviepostermanagementapp.util.MediaFileParser
import javax.inject.Inject

class MediaContentLinker @Inject constructor(
    private val repository: ContentItemRepository
) {
    companion object {
        private const val TAG = "MediaContentLinker"
    }

    suspend fun linkMedia(
        matches: List<MediaMatchResult>,
        initialContentItems: List<ContentItem>
    ): Int {
        var linkedCount = 0
        val itemsToUpdate = mutableListOf<ContentItem>()

        // Group matches by content ID to ensure we apply all updates to a single item
        // before saving, preventing race conditions and reducing DB calls.
        val matchesByContentId = matches.groupBy { it.matchedContentId }

        for ((contentId, contentMatches) in matchesByContentId) {
            if (contentId == null) continue

            // Find the original content item
            var contentItem = initialContentItems.find { it.id == contentId } ?: continue
            var isModified = false

            for (match in contentMatches) {
                val parsedFile = match.parsedFile

                try {
                    if (parsedFile.isMovie) {
                        // For movies, update the filePath
                        contentItem = contentItem.copy(
                            filePath = parsedFile.filePath
                        )
                        isModified = true
                        linkedCount++
                        Log.d(TAG, "Linked movie: ${parsedFile.title} -> ${parsedFile.fileName}")
                    } else {
                        // For TV shows, update the episode file mapping
                        if (parsedFile.seasonNumber != null && parsedFile.episodeNumber != null) {
                            val episodeKey = MediaFileParser.generateEpisodeKey(
                                parsedFile.seasonNumber,
                                parsedFile.episodeNumber
                            )

                            // We must use the most current map from our accumulator
                            val updatedEpisodeFiles = contentItem.episodeFiles.toMutableMap()
                            updatedEpisodeFiles[episodeKey] = parsedFile.filePath

                            contentItem = contentItem.copy(
                                episodeFiles = updatedEpisodeFiles
                            )
                            isModified = true
                            linkedCount++
                            Log.d(TAG, "Linked episode: ${parsedFile.title} $episodeKey -> ${parsedFile.fileName}")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error linking file: ${parsedFile.fileName}", e)
                }
            }

            if (isModified) {
                itemsToUpdate.add(contentItem)
            }
        }

        if (itemsToUpdate.isNotEmpty()) {
            repository.updateContentItems(itemsToUpdate)
            Log.d(TAG, "Batch updated ${itemsToUpdate.size} content items")
        }

        return linkedCount
    }
}
