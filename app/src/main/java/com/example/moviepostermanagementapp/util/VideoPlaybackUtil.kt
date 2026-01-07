package com.example.moviepostermanagementapp.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

object VideoPlaybackUtil {
    
    /**
     * Check if app has required permissions to read video files
     */
    fun hasVideoReadPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Get list of available video players on the device
     */
    fun getAvailableVideoPlayers(context: Context): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            type = "video/*"
        }
        return context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    }
    
    /**
     * Play video file using the specified player package name
     * @param context Context
     * @param filePath Path to the video file OR content URI string
     * @param packageName Package name of the player (null to use default)
     * @param startPosition Start position in milliseconds (0 to start from beginning)
     * @return true if playback was initiated successfully, false otherwise
     */
    fun playVideo(
        context: Context,
        filePath: String?,
        packageName: String? = null,
        startPosition: Long = 0
    ): Boolean {
        if (filePath.isNullOrBlank()) {
            Toast.makeText(context, "No video file path specified", Toast.LENGTH_SHORT).show()
            return false
        }
        
        try {
            val uri: Uri = when {
                // Handle content:// URIs (from document picker)
                filePath.startsWith("content://") -> {
                    val contentUri = Uri.parse(filePath)
                    
                    // Check if this is an old-style picker URI that won't work
                    val isOldPickerUri = filePath.contains("picker_get_content") || 
                                         filePath.contains("picker/")
                    
                    if (isOldPickerUri) {
                        // Old picker URIs don't persist - need to re-select
                        Toast.makeText(
                            context, 
                            "This video was linked using an old method. Please edit this item and re-select the video file to fix.", 
                            Toast.LENGTH_LONG
                        ).show()
                        return false
                    }
                    
                    // Try to verify access
                    var canAccess = false
                    try {
                        context.contentResolver.openInputStream(contentUri)?.close()
                        canAccess = true
                    } catch (e: SecurityException) {
                        android.util.Log.w("VideoPlayback", "Permission denied for URI: ${e.message}")
                    } catch (e: Exception) {
                        android.util.Log.w("VideoPlayback", "Cannot open URI: ${e.message}")
                    }
                    
                    if (!canAccess) {
                        Toast.makeText(
                            context, 
                            "Cannot access video file. Please edit this item and re-select the video.", 
                            Toast.LENGTH_LONG
                        ).show()
                        return false
                    }
                    
                    contentUri
                }
                // Handle file:// URIs
                filePath.startsWith("file://") -> {
                    val file = File(Uri.parse(filePath).path ?: filePath)
                    if (!file.exists()) {
                        Toast.makeText(context, "Video file not found", Toast.LENGTH_LONG).show()
                        return false
                    }
                    getUriForFile(context, file)
                }
                // Handle regular file paths
                else -> {
                    val file = File(filePath)
                    if (!file.exists()) {
                        Toast.makeText(context, "Video file not found: $filePath", Toast.LENGTH_LONG).show()
                        return false
                    }
                    if (!file.canRead()) {
                        Toast.makeText(context, "Cannot read video file. Check file permissions.", Toast.LENGTH_LONG).show()
                        return false
                    }
                    getUriForFile(context, file)
                }
            }
            
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/*")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                
                // Set specific player if provided
                if (!packageName.isNullOrBlank()) {
                    setPackage(packageName)
                }
                
                // Add start position if supported (some players support this via extras)
                if (startPosition > 0) {
                    putExtra("position", startPosition)
                    putExtra("android.intent.extra.START_PLAYBACK_POSITION", startPosition)
                }
            }
            
            // Check if there's an app that can handle this intent
            val resolveInfo = if (packageName != null) {
                context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            } else {
                intent.resolveActivity(context.packageManager)
            }
            
            if (resolveInfo != null) {
                context.startActivity(intent)
                return true
            } else {
                Toast.makeText(
                    context,
                    "No video player found. Please install a video player app.",
                    Toast.LENGTH_LONG
                ).show()
                return false
            }
        } catch (e: Exception) {
            android.util.Log.e("VideoPlayback", "Error playing video: ${e.message}", e)
            Toast.makeText(
                context,
                "Error playing video: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
    }
    
    /**
     * Get URI for a file, using FileProvider for Android 7.0+
     */
    private fun getUriForFile(context: Context, file: File): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } else {
            Uri.fromFile(file)
        }
    }
    
    /**
     * Check if a specific player package is still installed
     */
    fun isPlayerInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}

