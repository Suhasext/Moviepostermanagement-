package com.example.moviepostermanagementapp.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Helper class for Obsidian vault integration
 * Handles writing to markdown notes and opening them in Obsidian
 */
object ObsidianHelper {
    
    private const val OBSIDIAN_PACKAGE = "md.obsidian"
    private const val NOTE_FILENAME = "watched_content.md"
    private const val NOTE_HEADER = "# Watched Content\n\n"
    
    /**
     * Checks if Obsidian app is installed
     */
    fun isObsidianInstalled(context: Context): Boolean {
        return try {
            val packageManager = context.packageManager
            // Try to get package info - will throw exception if not found
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(OBSIDIAN_PACKAGE, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(OBSIDIAN_PACKAGE, 0)
            }
            android.util.Log.d("ObsidianHelper", "Obsidian app is installed")
            true
        } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
            android.util.Log.d("ObsidianHelper", "Obsidian app NOT found")
            false
        } catch (e: Exception) {
            android.util.Log.e("ObsidianHelper", "Error checking Obsidian installation", e)
            false
        }
    }
    
    /**
     * Opens a note in Obsidian
     * @param context Application context
     * @param vaultName Name of the Obsidian vault
     * @param noteName Name of the note file (without .md extension)
     * @return true if successfully opened, false otherwise
     */
    fun openObsidianNote(context: Context, vaultName: String?, noteName: String = "watched_content"): Boolean {
        if (vaultName.isNullOrBlank()) {
            android.util.Log.d("ObsidianHelper", "Vault name is null or blank")
            return false
        }
        
        return try {
            // Build Obsidian URI scheme: obsidian://open?vault=VaultName&file=noteName
            val normalizedNoteName = noteName
                .trim()
                .removePrefix("/")
                .removeSuffix(".md")
            val fileName = if (normalizedNoteName.isNotEmpty()) {
                "$normalizedNoteName.md"
            } else {
                "watched_content.md"
            }
            val obsidianUri = Uri.parse("obsidian://open")
                .buildUpon()
                .appendQueryParameter("vault", vaultName)
                .appendQueryParameter("file", fileName)
                .build()
            
            android.util.Log.d("ObsidianHelper", "Opening Obsidian URI: $obsidianUri")
            
            // Create intent WITHOUT any flags - let the system handle task management naturally
            // This is how Pinterest → WhatsApp works - no special flags
            val intent = Intent(Intent.ACTION_VIEW, obsidianUri)
            
            // Get the Activity from context (required for proper back stack)
            val activity = when (context) {
                is android.app.Activity -> context
                is android.content.ContextWrapper -> {
                    var ctx: Context? = context
                    while (ctx is android.content.ContextWrapper) {
                        if (ctx is android.app.Activity) break
                        ctx = ctx.baseContext
                    }
                    ctx as? android.app.Activity
                }
                else -> null
            }
            
            if (activity != null) {
                // Launch from Activity - this maintains proper back stack
                activity.startActivity(intent)
                android.util.Log.d("ObsidianHelper", "Launched from Activity context")
            } else {
                // Fallback: launch from context (may not maintain back stack)
                android.util.Log.w("ObsidianHelper", "Not an Activity context, back navigation may not work")
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
            
            android.util.Log.d("ObsidianHelper", "Successfully launched intent")
            true
        } catch (e: Exception) {
            android.util.Log.e("ObsidianHelper", "Failed to open Obsidian", e)
            e.printStackTrace()
            false
        }
    }
    
    /**
     * Opens the watchlist note in Obsidian
     * @param context Application context
     * @param vaultName Name of the Obsidian vault
     * @param noteName Name of the watchlist note file (without .md extension)
     * @return true if successfully opened, false otherwise
     */
    fun openObsidianWatchlistNote(context: Context, vaultName: String?, noteName: String = "watchlist"): Boolean {
        return openObsidianNote(context, vaultName, noteName)
    }
    
    /**
     * Opens note in any available text editor as fallback
     */
    fun openNoteInEditor(context: Context, noteUri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(noteUri, "text/markdown")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open note with"))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    /**
     * Writes a new watched content entry to the Obsidian note
     * @param context Application context
     * @param vaultFolderUri URI of the vault folder (from SAF)
     * @param contentTitle Title of the content to add
     * @param contentType "Movie" or "TV Show"
     * @return true if successfully written, false otherwise
     */
    suspend fun writeToObsidianNote(
        context: Context,
        vaultFolderUri: Uri,
        contentTitle: String,
        contentType: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("ObsidianHelper", "writeToObsidianNote called for: $contentTitle")
            android.util.Log.d("ObsidianHelper", "Vault URI: $vaultFolderUri")
            
            val vaultFolder = DocumentFile.fromTreeUri(context, vaultFolderUri)
            if (vaultFolder == null) {
                android.util.Log.e("ObsidianHelper", "Failed to get vault folder from URI")
                return@withContext false
            }
            
            android.util.Log.d("ObsidianHelper", "Vault folder found: ${vaultFolder.name}")
            
            // Find or create the note file
            var noteFile = vaultFolder.findFile(NOTE_FILENAME)
            
            if (noteFile == null) {
                android.util.Log.d("ObsidianHelper", "Note file doesn't exist, creating: $NOTE_FILENAME")
                // Create the note file if it doesn't exist
                noteFile = vaultFolder.createFile("text/markdown", NOTE_FILENAME)
                if (noteFile == null) {
                    android.util.Log.e("ObsidianHelper", "Failed to create note file")
                    return@withContext false
                }
                
                android.util.Log.d("ObsidianHelper", "Created note file, writing header")
                // Write header to new file
                writeToFile(context, noteFile.uri, NOTE_HEADER)
            } else {
                android.util.Log.d("ObsidianHelper", "Note file exists: ${noteFile.uri}")
            }
            
            // Read existing content to check for duplicates
            val existingContent = readFileContent(context, noteFile.uri)
            android.util.Log.d("ObsidianHelper", "Existing content length: ${existingContent.length}")
            
            // Create the entry with timestamp
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            val entry = "- $contentTitle ($contentType) - $timestamp\n"
            
            // Check if this content already exists (simple name check)
            if (existingContent.contains("- $contentTitle (")) {
                android.util.Log.d("ObsidianHelper", "Content already exists in note, skipping")
                // Already exists, don't add duplicate
                return@withContext false
            }
            
            android.util.Log.d("ObsidianHelper", "Appending entry: $entry")
            // Append the new entry
            appendToFile(context, noteFile.uri, entry)
            
            android.util.Log.d("ObsidianHelper", "Successfully wrote to Obsidian note")
            true
        } catch (e: Exception) {
            android.util.Log.e("ObsidianHelper", "Error writing to Obsidian note", e)
            e.printStackTrace()
            false
        }
    }
    
    /**
     * Reads the entire content of a file
     */
    private fun readFileContent(context: Context, fileUri: Uri): String {
        return try {
            context.contentResolver.openInputStream(fileUri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    reader.readText()
                }
            } ?: ""
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }
    
    /**
     * Writes content to a file (overwrites existing content)
     */
    private fun writeToFile(context: Context, fileUri: Uri, content: String) {
        try {
            context.contentResolver.openOutputStream(fileUri, "wt")?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    writer.write(content)
                    writer.flush()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * Appends content to a file
     */
    private fun appendToFile(context: Context, fileUri: Uri, content: String) {
        try {
            // Read existing content
            val existingContent = readFileContent(context, fileUri)
            
            // Append new content
            val newContent = existingContent + content
            
            // Write back
            writeToFile(context, fileUri, newContent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * Extracts vault name from folder URI
     * Returns the last path segment as vault name
     */
    fun extractVaultName(vaultFolderUri: Uri): String? {
        return try {
            val docId = DocumentsContract.getTreeDocumentId(vaultFolderUri)
            // Parse the document ID to get the vault name
            // Format can be: "primary:FolderName", "primary:Documents/Obsidian/VaultName", etc.
            val vaultName = docId.split(":").lastOrNull()?.split("/")?.lastOrNull()
            
            // Log for debugging
            android.util.Log.d("ObsidianHelper", "Extracted vault name: '$vaultName' from docId: '$docId'")
            
            vaultName
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
