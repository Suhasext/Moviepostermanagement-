package com.example.moviepostermanagementapp.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moviepostermanagementapp.data.preferences.PosterSize
import com.example.moviepostermanagementapp.data.preferences.SettingsDataStore
import com.example.moviepostermanagementapp.util.ObsidianHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val posterSize: StateFlow<PosterSize> = settingsDataStore.posterSize
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PosterSize.MEDIUM
        )

    val zoomEnabled: StateFlow<Boolean> = settingsDataStore.zoomEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    // Flow for showing filter on watchlist/watched screens
    val showWatchlistFilter: StateFlow<Boolean> = settingsDataStore.showWatchlistFilter
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )
    
    val obsidianVaultName: StateFlow<String?> = settingsDataStore.obsidianVaultName
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun setPosterSize(size: PosterSize) {
        viewModelScope.launch {
            settingsDataStore.setPosterSize(size)
        }
    }

    fun setZoomEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setZoomEnabled(enabled)
        }
    }

    // Setter for filter visibility
    fun setShowWatchlistFilter(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowWatchlistFilter(enabled)
        }
    }
    
    fun setObsidianVault(vaultUri: Uri) {
        viewModelScope.launch {
            try {
                // Take persistent permission for the URI
                context.contentResolver.takePersistableUriPermission(
                    vaultUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or 
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                
                // Extract vault name from URI
                val vaultName = ObsidianHelper.extractVaultName(vaultUri)
                
                if (vaultName != null) {
                    settingsDataStore.setObsidianVault(vaultUri.toString(), vaultName)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    // Obsidian Note Names
    val obsidianWatchedNoteName: StateFlow<String> = settingsDataStore.obsidianWatchedNoteName
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "watched_content"
        )
    
    val obsidianWatchlistNoteName: StateFlow<String> = settingsDataStore.obsidianWatchlistNoteName
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "watchlist"
        )
    
    fun setWatchedNoteName(noteName: String) {
        viewModelScope.launch {
            settingsDataStore.setObsidianWatchedNote(noteName)
        }
    }
    
    fun setWatchlistNoteName(noteName: String) {
        viewModelScope.launch {
            settingsDataStore.setObsidianWatchlistNote(noteName)
        }
    }

    
    // Media Library Folder Settings
    val moviesFolderName: StateFlow<String?> = settingsDataStore.moviesFolderName
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    
    val moviesFolderUri: StateFlow<String?> = settingsDataStore.moviesFolderUri
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    
    val showsFolderName: StateFlow<String?> = settingsDataStore.showsFolderName
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    
    val showsFolderUri: StateFlow<String?> = settingsDataStore.showsFolderUri
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    
    fun setMoviesFolder(folderUri: Uri) {
        viewModelScope.launch {
            try {
                // Take persistent permission for the URI
                context.contentResolver.takePersistableUriPermission(
                    folderUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                
                // Extract folder name from URI
                val folderName = extractFolderName(folderUri)
                settingsDataStore.setMoviesFolder(folderUri.toString(), folderName)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    fun setShowsFolder(folderUri: Uri) {
        viewModelScope.launch {
            try {
                // Take persistent permission for the URI
                context.contentResolver.takePersistableUriPermission(
                    folderUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                
                // Extract folder name from URI
                val folderName = extractFolderName(folderUri)
                settingsDataStore.setShowsFolder(folderUri.toString(), folderName)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    private fun extractFolderName(uri: Uri): String {
        // Try to extract folder name from URI path
        val path = uri.lastPathSegment ?: uri.path ?: "Unknown"
        return path.substringAfterLast("/").substringAfterLast(":")
    }
}
