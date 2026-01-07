package com.example.moviepostermanagementapp.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// Extension to create DataStore
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

// Poster size options
enum class PosterSize(val columns: Int, val displayName: String) {
    SMALL(4, "Small"),
    MEDIUM(3, "Medium"),
    LARGE(2, "Large"),
    EXTRA_LARGE(1, "Extra Large")
}

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val POSTER_SIZE_KEY = intPreferencesKey("poster_size")
        private val ZOOM_ENABLED_KEY = booleanPreferencesKey("zoom_enabled")
    private val SHOW_WATCHLIST_FILTER_KEY = booleanPreferencesKey("show_watchlist_filter")
        private val DEFAULT_PLAYER_PACKAGE_KEY = stringPreferencesKey("default_player_package")
    }

    // Get poster size as Flow
    val posterSize: Flow<PosterSize> = context.dataStore.data.map { preferences ->
        val ordinal = preferences[POSTER_SIZE_KEY] ?: PosterSize.MEDIUM.ordinal
        PosterSize.entries.getOrElse(ordinal) { PosterSize.MEDIUM }
    }

    // Save poster size
    suspend fun setPosterSize(size: PosterSize) {
        context.dataStore.edit { preferences ->
            preferences[POSTER_SIZE_KEY] = size.ordinal
        }
    }

    // Get zoom enabled as Flow
    val zoomEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[ZOOM_ENABLED_KEY] ?: true // Default to true
    }

    // Flow for showing filter on watchlist/watched screens
    val showWatchlistFilter: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[SHOW_WATCHLIST_FILTER_KEY] ?: true // Default to true (show filter)
    }

    // Save zoom enabled
    suspend fun setZoomEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ZOOM_ENABLED_KEY] = enabled
        }
    }

    // Setter for filter visibility
    suspend fun setShowWatchlistFilter(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOW_WATCHLIST_FILTER_KEY] = enabled
        }
    }

    // Default Player Package
    val defaultPlayer: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[DEFAULT_PLAYER_PACKAGE_KEY]
    }

    suspend fun setDefaultPlayer(packageName: String) {
        context.dataStore.edit { preferences ->
            preferences[DEFAULT_PLAYER_PACKAGE_KEY] = packageName
        }
    }

    // Obsidian Vault URI
    private val OBSIDIAN_VAULT_URI_KEY = stringPreferencesKey("obsidian_vault_uri")
    private val OBSIDIAN_VAULT_NAME_KEY = stringPreferencesKey("obsidian_vault_name")

    val obsidianVaultUri: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[OBSIDIAN_VAULT_URI_KEY]
    }

    val obsidianVaultName: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[OBSIDIAN_VAULT_NAME_KEY]
    }

    suspend fun setObsidianVault(vaultUri: String, vaultName: String) {
        context.dataStore.edit { preferences ->
            preferences[OBSIDIAN_VAULT_URI_KEY] = vaultUri
            preferences[OBSIDIAN_VAULT_NAME_KEY] = vaultName
        }
    }

    suspend fun clearObsidianVault() {
        context.dataStore.edit { preferences ->
            preferences.remove(OBSIDIAN_VAULT_URI_KEY)
            preferences.remove(OBSIDIAN_VAULT_NAME_KEY)
        }
    }

    // Obsidian Note Filenames
    private val OBSIDIAN_WATCHED_NOTE_KEY = stringPreferencesKey("obsidian_watched_note")
    private val OBSIDIAN_WATCHLIST_NOTE_KEY = stringPreferencesKey("obsidian_watchlist_note")

    val obsidianWatchedNoteName: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[OBSIDIAN_WATCHED_NOTE_KEY] ?: "watched_content"
    }

    val obsidianWatchlistNoteName: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[OBSIDIAN_WATCHLIST_NOTE_KEY] ?: "watchlist"
    }

    suspend fun setObsidianWatchedNote(noteName: String) {
        context.dataStore.edit { preferences ->
            preferences[OBSIDIAN_WATCHED_NOTE_KEY] = noteName.removeSuffix(".md")
        }
    }

    suspend fun setObsidianWatchlistNote(noteName: String) {
        context.dataStore.edit { preferences ->
            preferences[OBSIDIAN_WATCHLIST_NOTE_KEY] = noteName.removeSuffix(".md")
        }
    }

    // Media Library Folder Settings
    private val MOVIES_FOLDER_URI_KEY = stringPreferencesKey("movies_folder_uri")
    private val MOVIES_FOLDER_NAME_KEY = stringPreferencesKey("movies_folder_name")
    private val SHOWS_FOLDER_URI_KEY = stringPreferencesKey("shows_folder_uri")
    private val SHOWS_FOLDER_NAME_KEY = stringPreferencesKey("shows_folder_name")

    val moviesFolderUri: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[MOVIES_FOLDER_URI_KEY]
    }

    val moviesFolderName: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[MOVIES_FOLDER_NAME_KEY]
    }

    val showsFolderUri: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[SHOWS_FOLDER_URI_KEY]
    }

    val showsFolderName: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[SHOWS_FOLDER_NAME_KEY]
    }

    suspend fun setMoviesFolder(folderUri: String, folderName: String) {
        context.dataStore.edit { preferences ->
            preferences[MOVIES_FOLDER_URI_KEY] = folderUri
            preferences[MOVIES_FOLDER_NAME_KEY] = folderName
        }
    }

    suspend fun setShowsFolder(folderUri: String, folderName: String) {
        context.dataStore.edit { preferences ->
            preferences[SHOWS_FOLDER_URI_KEY] = folderUri
            preferences[SHOWS_FOLDER_NAME_KEY] = folderName
        }
    }

    suspend fun clearMoviesFolder() {
        context.dataStore.edit { preferences ->
            preferences.remove(MOVIES_FOLDER_URI_KEY)
            preferences.remove(MOVIES_FOLDER_NAME_KEY)
        }
    }

    suspend fun clearShowsFolder() {
        context.dataStore.edit { preferences ->
            preferences.remove(SHOWS_FOLDER_URI_KEY)
            preferences.remove(SHOWS_FOLDER_NAME_KEY)
        }
    }
}
