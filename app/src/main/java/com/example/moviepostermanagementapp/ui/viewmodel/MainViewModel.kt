package com.example.moviepostermanagementapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.net.Uri
import com.example.moviepostermanagementapp.data.model.ContentItem
import com.example.moviepostermanagementapp.data.model.ContentStatus
import com.example.moviepostermanagementapp.data.model.ContentType
import com.example.moviepostermanagementapp.data.preferences.SettingsDataStore
import com.example.moviepostermanagementapp.data.repository.ContentItemRepository

import com.example.moviepostermanagementapp.util.ObsidianHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val allContentItems: List<ContentItem> = emptyList(),
    val watchedContentItems: List<ContentItem> = emptyList(),
    val watchlistContentItems: List<ContentItem> = emptyList(),
    val movies: List<ContentItem> = emptyList(),
    val shows: List<ContentItem> = emptyList(),
    val watchedMovies: List<ContentItem> = emptyList(),
    val watchedShows: List<ContentItem> = emptyList(),
    val watchlistMovies: List<ContentItem> = emptyList(),
    val watchlistShows: List<ContentItem> = emptyList(),
    val searchResults: List<ContentItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val shuffledItems: List<ContentItem> = emptyList(),
    val completedMovies: Int = 0,
    val completedShows: Int = 0
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val contentItemRepository: ContentItemRepository,
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadContentItems()
    }

    private fun loadContentItems() {
        viewModelScope.launch {
            try {
                contentItemRepository
                    .getAllContentItems()
                    .distinctUntilChanged()
                    .flowOn(Dispatchers.IO)
                    .onStart {
                        _uiState.update { currentState ->
                            currentState.copy(isLoading = true)
                        }
                    }
                    .collectLatest { allItems ->
                        val (watchedItems, watchlistItems) = allItems.partition { it.status == ContentStatus.WATCHED }
                        val (movies, shows) = allItems.partition { it.type == ContentType.MOVIE }

                        val watchedMovies = movies.filter { it.status == ContentStatus.WATCHED }
                        val watchedShows = shows.filter { it.status == ContentStatus.WATCHED }
                        val watchlistMovies = movies.filter { it.status == ContentStatus.WATCHLIST }
                        val watchlistShows = shows.filter { it.status == ContentStatus.WATCHLIST }

                        _uiState.update { currentState ->
                            currentState.copy(
                                allContentItems = allItems,
                                watchedContentItems = watchedItems,
                                watchlistContentItems = watchlistItems,
                                movies = movies,
                                shows = shows,
                                watchedMovies = watchedMovies,
                                watchedShows = watchedShows,
                                watchlistMovies = watchlistMovies,
                                watchlistShows = watchlistShows,
                                isLoading = false,
                                shuffledItems = if (currentState.shuffledItems.isEmpty()) allItems.shuffled() else currentState.shuffledItems,
                                completedMovies = watchedMovies.size,
                                completedShows = watchedShows.size
                            )
                        }
                    }
            } catch (throwable: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = throwable.message
                )
            }
        }
    }

    fun shuffleItems() {
        _uiState.value = _uiState.value.copy(shuffledItems = _uiState.value.allContentItems.shuffled())
    }


    fun toggleContentStatus(contentItem: ContentItem) {
        viewModelScope.launch {
            try {
                val newStatus = if (contentItem.status == ContentStatus.WATCHED) {
                    ContentStatus.WATCHLIST
                } else {
                    ContentStatus.WATCHED
                }

                val updatedItem = contentItem.copy(
                    status = newStatus,
                    dateWatched = if (newStatus == ContentStatus.WATCHED) System.currentTimeMillis() else null
                )

                contentItemRepository.updateContentItem(updatedItem)
                
                // Write to Obsidian if status changed to WATCHED
                if (newStatus == ContentStatus.WATCHED) {
                    writeToObsidian(contentItem)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }
    
    /**
     * Writes content to Obsidian note when marked as watched
     */
    private suspend fun writeToObsidian(contentItem: ContentItem) {
        try {
            android.util.Log.d("MainViewModel", "writeToObsidian called for: ${contentItem.title}")
            
            val vaultUriString = settingsDataStore.obsidianVaultUri.first()
            android.util.Log.d("MainViewModel", "Vault URI: $vaultUriString")
            
            if (vaultUriString != null) {
                val vaultUri = Uri.parse(vaultUriString)
                val contentType = if (contentItem.type == ContentType.MOVIE) "Movie" else "TV Show"
                
                android.util.Log.d("MainViewModel", "Writing to Obsidian: ${contentItem.title} ($contentType)")
                
                val success = ObsidianHelper.writeToObsidianNote(
                    context = context,
                    vaultFolderUri = vaultUri,
                    contentTitle = contentItem.title,
                    contentType = contentType
                )
                
                android.util.Log.d("MainViewModel", "Write result: $success")
            } else {
                android.util.Log.d("MainViewModel", "Vault URI is null - not configured")
            }
        } catch (e: Exception) {
            // Silently fail - don't interrupt the main flow
            android.util.Log.e("MainViewModel", "Error writing to Obsidian", e)
            e.printStackTrace()
        }
    }

    fun deleteContentItem(contentItem: ContentItem) {
        viewModelScope.launch {
            try {
                contentItemRepository.deleteContentItem(contentItem)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    private var searchJob: kotlinx.coroutines.Job? = null

    fun searchContent(query: String) {
        if (query.isBlank()) {
            clearSearch()
            return
        }

        // Cancel any previous search
        searchJob?.cancel()

        searchJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                // Use first() to get results once, not continuously collect
                val results = contentItemRepository.searchContentItems(query.trim()).first()
                _uiState.value = _uiState.value.copy(
                    searchResults = results,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message,
                    isLoading = false
                )
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(searchResults = emptyList(), isLoading = false)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
