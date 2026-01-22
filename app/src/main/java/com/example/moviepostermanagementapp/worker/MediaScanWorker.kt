package com.example.moviepostermanagementapp.worker

import android.content.Context
import android.os.Environment
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.moviepostermanagementapp.data.repository.ContentItemRepository
import com.example.moviepostermanagementapp.util.MediaFileParser
import com.example.moviepostermanagementapp.util.MediaMatcher
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.moviepostermanagementapp.data.model.ParsedMediaFile
import java.io.File

/**
 * Worker that scans the Downloads folder for new media files
 * and automatically links them to matching content items
 */
@HiltWorker
class MediaScanWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: ContentItemRepository
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "MediaScanWorker"
        const val WORK_NAME = "media_scan_work"
        
        // Input data keys
        const val KEY_SCAN_PATH = "scan_path"
        const val KEY_SCAN_URI = "scan_uri"
        const val KEY_MIN_CONFIDENCE = "min_confidence"
        
        // Output data keys
        const val KEY_FILES_SCANNED = "files_scanned"
        const val KEY_FILES_MATCHED = "files_matched"
        const val KEY_FILES_LINKED = "files_linked"
    }

    override suspend fun doWork(): Result {
        return try {
            Log.d(TAG, "Starting media scan...")
            
            val minConfidence = inputData.getFloat(KEY_MIN_CONFIDENCE, 0.6f)
            val scanUriString = inputData.getString(KEY_SCAN_URI)
            val scanPath = inputData.getString(KEY_SCAN_PATH)
            
            val mediaFilesToProcess = mutableListOf<ParsedMediaFile>()
            
            // STRATEGY 1: Scan via URI (Configured Media Folder)
            var uriScanSuccess = false
            if (!scanUriString.isNullOrEmpty()) {
                try {
                    val uri = android.net.Uri.parse(scanUriString)
                    val docFile = androidx.documentfile.provider.DocumentFile.fromTreeUri(applicationContext, uri)
                    
                    if (docFile != null && docFile.exists()) {
                        Log.d(TAG, "Scanning configured media folder: ${docFile.name}")
                        val foundFiles = scanDocumentTree(docFile)
                        mediaFilesToProcess.addAll(foundFiles)
                        uriScanSuccess = true
                    } else {
                        Log.w(TAG, "Configured URI not accessible: $scanUriString")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error scanning URI: $scanUriString", e)
                }
            }
            
            // STRATEGY 2: Scan via File Path (Fallback or Downloads)
            // Only if URI scan yielded nothing, or just always do it as backup?
            // Let's do it if URI scan found nothing, to avoid duplicates if they point to same place?
            // Or just do it if URI was missing.
            if (!uriScanSuccess) {
                val pathStr = scanPath 
                    ?: Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
                
                Log.d(TAG, "Scanning filesystem path: $pathStr")
                val scanFolder = File(pathStr)
                
                if (scanFolder.exists() && scanFolder.isDirectory) {
                    val fileList = scanFolder.walkTopDown()
                        .filter { it.isFile }
                        .toList()
                    
                    val parsedFromFile = MediaFileParser.parseMediaFiles(fileList)
                    mediaFilesToProcess.addAll(parsedFromFile)
                } else {
                    Log.w(TAG, "Scan folder path does not exist: $pathStr")
                }
            }
            
            Log.d(TAG, "Found ${mediaFilesToProcess.size} candidates")
            
            if (mediaFilesToProcess.isEmpty()) {
                return Result.success()
            }
            
            // Get all content items from database
            val contentItems = repository.getAllContentItems().first()
            Log.d(TAG, "Comparing against ${contentItems.size} content items")
            
            // Match matches
            val matches = MediaMatcher.matchFiles(mediaFilesToProcess, contentItems, minConfidence)
            
            // Count successful matches
            val successfulMatches = matches.filter { it.matchedContentId != null }
            Log.d(TAG, "Found ${successfulMatches.size} successful matches")
            
            // Link matched files to content
            var linkedCount = 0
            for (match in successfulMatches) {
                val contentId = match.matchedContentId ?: continue
                val parsedFile = match.parsedFile
                
                try {
                    if (parsedFile.isMovie) {
                        // For movies, update the filePath
                        val contentItem = contentItems.find { it.id == contentId }
                        if (contentItem != null) {
                            val updatedItem = contentItem.copy(
                                filePath = parsedFile.filePath
                            )
                            repository.updateContentItem(updatedItem)
                            linkedCount++
                            Log.d(TAG, "Linked movie: ${parsedFile.title} -> ${parsedFile.fileName}")
                        }
                    } else {
                        // For TV shows, update the episode file mapping
                        if (parsedFile.seasonNumber != null && parsedFile.episodeNumber != null) {
                            val contentItem = contentItems.find { it.id == contentId }
                            if (contentItem != null) {
                                val episodeKey = MediaFileParser.generateEpisodeKey(
                                    parsedFile.seasonNumber,
                                    parsedFile.episodeNumber
                                )
                                val updatedEpisodeFiles = contentItem.episodeFiles.toMutableMap()
                                updatedEpisodeFiles[episodeKey] = parsedFile.filePath
                                
                                val updatedItem = contentItem.copy(
                                    episodeFiles = updatedEpisodeFiles
                                )
                                repository.updateContentItem(updatedItem)
                                linkedCount++
                                Log.d(TAG, "Linked episode: ${parsedFile.title} $episodeKey -> ${parsedFile.fileName}")
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error linking file: ${parsedFile.fileName}", e)
                }
            }
            
            Log.d(TAG, "Linking complete: $linkedCount files linked")
            
            // Return success with statistics
            val outputData = androidx.work.Data.Builder()
                .putInt(KEY_FILES_SCANNED, mediaFilesToProcess.size)
                .putInt(KEY_FILES_MATCHED, successfulMatches.size)
                .putInt(KEY_FILES_LINKED, linkedCount)
                .build()
            
            Result.success(outputData)
            
        } catch (e: Exception) {
            Log.e(TAG, "Media scan failed", e)
            Result.failure()
        }
    }

    private suspend fun scanDocumentTree(root: androidx.documentfile.provider.DocumentFile): List<ParsedMediaFile> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ParsedMediaFile>()
        try {
            val pending = java.util.ArrayDeque<androidx.documentfile.provider.DocumentFile>()
            pending.add(root)
            
            while (!pending.isEmpty()) {
                val dir = pending.removeFirst()
                val files = dir.listFiles()
                
                for (file in files) {
                    if (file.isDirectory) {
                        pending.add(file)
                    } else if (file.name != null) {
                        // Try to parse as media file
                        val parsed = MediaFileParser.parseMediaFile(file.name!!, file.uri.toString())
                        if (parsed != null) {
                            results.add(parsed)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error walking doc tree", e)
        }
        results
    }
}
