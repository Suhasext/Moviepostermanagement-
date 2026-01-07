package com.example.moviepostermanagementapp.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import java.util.Calendar
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.moviepostermanagementapp.data.model.ContentStatus
import com.example.moviepostermanagementapp.data.model.ContentType
import com.example.moviepostermanagementapp.ui.components.GlassmorphismCard
import com.example.moviepostermanagementapp.ui.components.SearchResultsDialog
import com.example.moviepostermanagementapp.ui.components.SegmentItem
import com.example.moviepostermanagementapp.ui.components.SegmentedControl
import com.example.moviepostermanagementapp.ui.theme.*
import com.example.moviepostermanagementapp.ui.viewmodel.AddContentViewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.launch

import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.database.Cursor
import android.provider.OpenableColumns

// Available genres list
val AVAILABLE_GENRES = listOf(
    "Action", "Adventure", "Animation", "Comedy", "Crime", "Documentary",
    "Drama", "Fantasy", "Horror", "Mystery", "Romance", "Sci-Fi",
    "Thriller", "War", "Western", "Family", "Musical", "Biography",
    "History", "Sport"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddContentScreenNew(
    initialContentType: ContentType = ContentType.MOVIE,
    editContentId: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: AddContentViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    // Track if we're in edit mode
    val isEditMode = editContentId != null
    var editingContentItem by remember { mutableStateOf<com.example.moviepostermanagementapp.data.model.ContentItem?>(null) }

    // Form states
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var posterUrl by remember { mutableStateOf<String?>(null) }
    var logoUrl by remember { mutableStateOf<String?>(null) }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoFilePath by remember { mutableStateOf<String?>(null) }
    var showFolderPath by remember { mutableStateOf<String?>(null) } // For TV shows folder
    var currentTmdbId by remember { mutableStateOf<Int?>(null) }
    var title by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var endYear by remember { mutableStateOf("") } // For series year range
    var selectedType by remember { mutableStateOf(initialContentType) }
    var selectedStatus by remember { mutableStateOf(ContentStatus.WATCHLIST) }
    var selectedGenres by remember { mutableStateOf<Set<String>>(emptySet()) }
    var runtimeMinutes by remember { mutableStateOf("") }
    var director by remember { mutableStateOf("") }
    var cast by remember { mutableStateOf("") }
    var userRating by remember { mutableStateOf("") }
    var imdbRating by remember { mutableStateOf("") }
    var rottenTomatoesScore by remember { mutableStateOf("") }
    var userNotes by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var releaseDate by remember { mutableStateOf<String?>(null) }

    // Series-specific states
    var numberOfSeasons by remember { mutableStateOf("") }
    var episodesPerSeason by remember { mutableStateOf<List<String>>(emptyList()) }
    var currentImdbId by remember { mutableStateOf<String?>(null) }
    var isFetchingEpisodes by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // Search states
    var searchQuery by remember { mutableStateOf("") }
    var showSearchResults by remember { mutableStateOf(false) }

    // Dialog states
    var showYearPicker by remember { mutableStateOf(false) }
    var showEndYearPicker by remember { mutableStateOf(false) }
    var showGenrePicker by remember { mutableStateOf(false) }
    var showWatchedDatePicker by remember { mutableStateOf(false) }
    var watchedDate by remember { mutableStateOf<Long?>(null) }
    
    // Season picker states for TV shows
    var showSeasonPicker by remember { mutableStateOf(false) }
    var selectedWatchedSeasons by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var seasonWatchDates by remember { mutableStateOf<Map<Int, Long>>(emptyMap()) }
    var currentSeasonForDatePicker by remember { mutableIntStateOf(-1) }
    var showSeasonDatePicker by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
        viewModel.setPosterUri(uri)
    }
    
    // Get context for video picker (must be outside the lambda)
    val context = LocalContext.current
    
    // Use OpenDocument instead of GetContent to get persistent URI permissions
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        selectedVideoUri = uri
        uri?.let { videoUri ->
            try {
                // Take persistent permission so we can access this URI later
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(videoUri, takeFlags)
                
                // Store the URI string
                videoFilePath = videoUri.toString()
            } catch (e: SecurityException) {
                // Some URIs don't support persistent permissions, try to use anyway
                android.util.Log.w("VideoPicker", "Could not take persistent permission: ${e.message}")
                videoFilePath = videoUri.toString()
            } catch (e: Exception) {
                android.util.Log.e("VideoPicker", "Error processing video URI: ${e.message}")
                videoFilePath = videoUri.toString()
            }
        } ?: run {
            videoFilePath = null
        }
    }
    
    // Folder picker for TV shows
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { folderUri ->
            try {
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(folderUri, takeFlags)
                showFolderPath = folderUri.toString()
            } catch (e: Exception) {
                android.util.Log.e("FolderPicker", "Error: ${e.message}")
                showFolderPath = folderUri.toString()
            }
        }
    }

    // Load existing content for editing
    LaunchedEffect(editContentId) {
        if (editContentId != null) {
            val contentItem = viewModel.loadContentForEditing(editContentId)
            if (contentItem != null) {
                editingContentItem = contentItem
                title = contentItem.title
                year = contentItem.releaseYear?.toString() ?: ""
                endYear = contentItem.endYear?.toString() ?: ""
                selectedType = contentItem.type
                selectedStatus = contentItem.status
                selectedGenres = contentItem.genre.toSet()
                runtimeMinutes = contentItem.runtime?.toString() ?: ""
                director = contentItem.director ?: ""
                cast = contentItem.cast.joinToString(", ")
                userRating = contentItem.userRating?.toInt()?.toString() ?: ""
                imdbRating = contentItem.imdbRating?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: ""
                rottenTomatoesScore = contentItem.rottenTomatoesScore?.toString() ?: ""
                userNotes = contentItem.userNotes ?: ""
                description = contentItem.description ?: ""
                releaseDate = contentItem.releaseDate

                numberOfSeasons = contentItem.numberOfSeasons?.toString() ?: ""
                episodesPerSeason = contentItem.episodesPerSeason.map { it.toString() }
                posterUrl = contentItem.posterPath
                videoFilePath = contentItem.filePath
                selectedVideoUri = contentItem.filePath?.let { Uri.parse(it) }
                showFolderPath = contentItem.showFolderPath
                
                // Load season watch dates for editing
                seasonWatchDates = contentItem.seasonWatchDates
                selectedWatchedSeasons = contentItem.seasonWatchDates.keys
                watchedDate = contentItem.dateWatched
            }
        }
    }

    LaunchedEffect(initialContentType) {
        if (!isEditMode) {
            selectedType = initialContentType
        }
    }

    // Navigate back when save is successful
    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            viewModel.resetSaveSuccess()
            onNavigateBack()
        }
    }

    // Background gradient
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(BackgroundDark, BackgroundSecondary)
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Surface(
                    color = Color.Transparent,
                    modifier = Modifier.height(60.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }
                        Text(
                            if (isEditMode) "Edit Content" else "Add Content",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Compact Search Section - Only show when adding new content, not when editing
                if (!isEditMode) {
                    // Debounced search for suggestions
                    var suggestionsJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                    
                    // Trigger search as user types (with debounce for suggestions)
                    LaunchedEffect(searchQuery) {
                        suggestionsJob?.cancel()
                        if (searchQuery.length >= 2) {
                            suggestionsJob = coroutineScope.launch {
                                kotlinx.coroutines.delay(500) // 500ms debounce
                                viewModel.searchContent(searchQuery)
                            }
                        } else {
                            viewModel.clearSearchResults()
                        }
                    }
                    
                    Column {
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(
                                topStart = 10.dp, 
                                topEnd = 10.dp,
                                bottomStart = if (searchResults.isNotEmpty() && searchQuery.length >= 2) 0.dp else 10.dp,
                                bottomEnd = if (searchResults.isNotEmpty() && searchQuery.length >= 2) 0.dp else 10.dp
                            ),
                            color = CardBackground.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                
                                // Use OutlinedTextField for proper keyboard actions
                                androidx.compose.foundation.text.BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.weight(1f),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                    singleLine = true,
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(PrimaryPurple),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Search
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            if (searchQuery.isNotEmpty()) {
                                                viewModel.searchContent(searchQuery)
                                                showSearchResults = true
                                            }
                                        }
                                    ),
                                    decorationBox = { innerTextField ->
                                        Box {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    "Search to auto-fill",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary.copy(alpha = 0.6f)
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )
                                
                                // Loading indicator
                                if (uiState.isSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = PrimaryPurple,
                                        strokeWidth = 2.dp
                                    )
                                } else if (searchQuery.isNotEmpty()) {
                                    // Clear button
                                    Surface(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clickable { 
                                                searchQuery = ""
                                                viewModel.clearSearchResults()
                                            },
                                        shape = CircleShape,
                                        color = TextSecondary.copy(alpha = 0.3f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Close,
                                                "Clear",
                                                tint = TextPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        
                        // Auto-suggestions dropdown (show inline below search bar)
                        if (searchResults.isNotEmpty() && searchQuery.length >= 2 && !showSearchResults) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(
                                    topStart = 0.dp,
                                    topEnd = 0.dp,
                                    bottomStart = 10.dp,
                                    bottomEnd = 10.dp
                                ),
                                color = CardBackground.copy(alpha = 0.9f)
                            ) {
                                Column {
                                    // Show up to 5 suggestions
                                    searchResults.take(5).forEach { result ->
                                        Surface(
                                            onClick = {
                                                // Fill in the form with selected result
                                                title = result.title
                                                year = result.year ?: ""
                                                posterUrl = result.posterUrl
                                                selectedType = if (result.type == "tv") ContentType.SERIES else ContentType.MOVIE
                                                currentTmdbId = result.id
                                                
                                                // Fetch additional details
                                                if (result.type == "tv") {
                                                    viewModel.fetchTvDetails(result.id) { details ->
                                                        description = details.overview ?: ""
                                                        numberOfSeasons = details.numberOfSeasons?.toString() ?: ""
                                                        endYear = if (details.status == "Returning Series") "" else details.lastAirDate?.take(4) ?: ""
                                                        releaseDate = details.firstAirDate
                                                        
                                                        // Get episode counts per season
                                                        details.seasons?.let { seasons ->
                                                            val filteredSeasons = seasons.filter { it.seasonNumber != null && it.seasonNumber > 0 }
                                                                .sortedBy { it.seasonNumber }
                                                            episodesPerSeason = filteredSeasons.map { (it.episodeCount ?: 0).toString() }
                                                        }
                                                        
                                                        // Get creator
                                                        director = viewModel.getCreatorFromDetails(details) ?: ""
                                                        
                                                        // Get cast
                                                        cast = viewModel.getCastFromCredits(details.credits) ?: ""
                                                        
                                                        // Fetch logo
                                                        coroutineScope.launch {
                                                            logoUrl = viewModel.fetchTvLogo(result.id)
                                                        }
                                                    }
                                                } else {
                                                    viewModel.fetchMovieDetails(result.id) { details ->
                                                        description = details.overview ?: ""
                                                        runtimeMinutes = details.runtime?.toString() ?: ""
                                                        releaseDate = details.releaseDate
                                                        
                                                        // Get director
                                                        director = viewModel.getDirectorFromCredits(details) ?: ""
                                                        
                                                        // Get cast
                                                        cast = viewModel.getCastFromCredits(details.credits) ?: ""
                                                        
                                                        // Fetch logo
                                                        coroutineScope.launch {
                                                            logoUrl = viewModel.fetchMovieLogo(result.id)
                                                        }
                                                    }
                                                }
                                                
                                                // Fetch ratings from OMDB
                                                result.imdbId?.let { imdbId ->
                                                    currentImdbId = imdbId
                                                    coroutineScope.launch {
                                                        viewModel.fetchOmdbRatingsByImdbId(imdbId)
                                                    }
                                                }
                                                
                                                // Clear search
                                                searchQuery = ""
                                                viewModel.clearSearchResults()
                                            },
                                            color = Color.Transparent
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Poster thumbnail
                                                AsyncImage(
                                                    model = result.posterUrl,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(6.dp)),
                                                    contentScale = ContentScale.Crop
                                                )
                                                
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = result.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = TextPrimary,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "${result.year ?: "N/A"} • ${if (result.type == "tv") "TV Show" else "Movie"}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                                
                                                Icon(
                                                    Icons.Default.ArrowForward,
                                                    contentDescription = null,
                                                    tint = PrimaryPurple,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        
                                        if (result != searchResults.take(5).last()) {
                                            HorizontalDivider(
                                                color = TextSecondary.copy(alpha = 0.1f),
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                        }
                                    }
                                    
                                    // "See all results" button if more than 5
                                    if (searchResults.size > 5) {
                                        Surface(
                                            onClick = { showSearchResults = true },
                                            color = Color.Transparent
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    "See all ${searchResults.size} results",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = PrimaryPurple,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Search Error Message
                    val searchError = uiState.searchError
                    if (searchError != null && !showSearchResults && searchResults.isEmpty()) {
                        Text(
                            text = searchError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                        )
                    }
                }

                // Poster Upload Section
                PosterUploadSection(
                    selectedImageUri = selectedImageUri,
                    posterUrl = posterUrl,
                    onSelectImage = { imagePickerLauncher.launch("image/*") }
                )
                
                // Video File Selection Section
                VideoFileSelectionSection(
                    contentType = selectedType,
                    videoFilePath = videoFilePath,
                    showFolderPath = showFolderPath,
                    onSelectVideo = { videoPickerLauncher.launch(arrayOf("video/*")) },
                    onSelectFolder = { folderPickerLauncher.launch(null) },
                    onClearVideo = { 
                        videoFilePath = null
                        selectedVideoUri = null
                    },
                    onClearFolder = {
                        showFolderPath = null
                    }
                )

                // 1. Movie Title (compact)
                CompactInputField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    icon = Icons.Default.Movie
                )

                // Type Selection (Compact)
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(
                        text = "Movie",
                        icon = Icons.Default.Movie,
                        isSelected = selectedType == ContentType.MOVIE,
                        onClick = { selectedType = ContentType.MOVIE },
                        modifier = Modifier.weight(1f)
                    )
                    StatusChip(
                        text = "TV Show",
                        icon = Icons.Default.Tv,
                        isSelected = selectedType == ContentType.SERIES,
                        onClick = { selectedType = ContentType.SERIES },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Year Row - different for Movie vs Series
                if (selectedType == ContentType.SERIES) {
                    // Year range for Series (Start Year - End Year)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Start Year
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showYearPicker = true }
                        ) {
                            CompactInputField(
                                value = year,
                                onValueChange = { },
                                label = "Start Year",
                                icon = Icons.Default.CalendarToday,
                                enabled = false
                            )
                        }

                        Text("–", color = TextSecondary, fontWeight = FontWeight.Bold)

                        // End Year
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showEndYearPicker = true }
                        ) {
                            CompactInputField(
                                value = if (endYear.isEmpty()) "Ongoing" else endYear,
                                onValueChange = { },
                                label = "End Year",
                                icon = Icons.Default.CalendarToday,
                                enabled = false
                            )
                        }
                    }
                } else {
                    // Single year for Movies
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showYearPicker = true }
                        ) {
                            CompactInputField(
                                value = year,
                                onValueChange = { },
                                label = "Year",
                                icon = Icons.Default.CalendarToday,
                                enabled = false
                            )
                        }

                        // Runtime
                        CompactInputField(
                            value = runtimeMinutes,
                            onValueChange = { if (it.all { char -> char.isDigit() } && it.length <= 4) runtimeMinutes = it },
                            label = "Runtime (min)",
                            icon = Icons.Default.Schedule,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Genre Selector (compact)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showGenrePicker = true }
                ) {
                    CompactInputField(
                        value = if (selectedGenres.isEmpty()) "" else selectedGenres.take(3).joinToString(", "),
                        onValueChange = { },
                        label = "Genre",
                        icon = Icons.Default.Category,
                        enabled = false,
                        trailingText = if (selectedGenres.size > 3) "+${selectedGenres.size - 3}" else null
                    )
                }

                // Series-specific fields (only show for Series type)
                if (selectedType == ContentType.SERIES) {
                    // Seasons input
                    CompactInputField(
                        value = numberOfSeasons,
                        onValueChange = { newValue ->
                            if (newValue.isEmpty() || (newValue.all { it.isDigit() } && newValue.length <= 2)) {
                                numberOfSeasons = newValue
                                // Update episodes list when seasons change
                                val seasons = newValue.toIntOrNull() ?: 0
                                if (seasons > 0) {
                                    episodesPerSeason = List(seasons) { index ->
                                        episodesPerSeason.getOrNull(index) ?: ""
                                    }
                                } else {
                                    episodesPerSeason = emptyList()
                                }
                            }
                        },
                        label = "Seasons",
                        icon = Icons.Default.Layers,
                        keyboardType = KeyboardType.Number
                    )

                    // Episodes per season (show when seasons > 0)
                    val seasonsCount = numberOfSeasons.toIntOrNull() ?: 0
                    if (seasonsCount > 0) {
                        Text(
                            "Episodes per Season",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        // Show episodes input in rows of 3
                        episodesPerSeason.chunked(3).forEachIndexed { rowIndex, chunk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                chunk.forEachIndexed { colIndex, episodes ->
                                    val seasonIndex = rowIndex * 3 + colIndex
                                    CompactInputField(
                                        value = episodes,
                                        onValueChange = { newValue ->
                                            if (newValue.isEmpty() || (newValue.all { it.isDigit() } && newValue.length <= 3)) {
                                                episodesPerSeason = episodesPerSeason.toMutableList().apply {
                                                    set(seasonIndex, newValue)
                                                }
                                            }
                                        },
                                        label = "S${seasonIndex + 1}",
                                        icon = Icons.Default.PlayCircle,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                // Fill remaining space if less than 3 items
                                repeat(3 - chunk.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Ratings Section Header
                Text(
                    "Ratings",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )

                // Ratings Row (compact)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // My Rating (0-100)
                    CompactInputField(
                        value = userRating,
                        onValueChange = { newValue ->
                            if (newValue.isEmpty()) {
                                userRating = newValue
                            } else {
                                val floatVal = newValue.toFloatOrNull()
                                if (floatVal != null) {
                                    if (floatVal in 0f..100f) {
                                        userRating = newValue
                                    }
                                } else if (newValue == ".") {
                                    userRating = newValue
                                }
                            }
                        },
                        label = "My (0-100)",
                        icon = Icons.Default.Star,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )

                    // IMDB Rating (0-10)
                    CompactInputField(
                        value = imdbRating,
                        onValueChange = {
                            if (it.isEmpty() || it.matches(Regex("^([0-9]|10)(\\.\\d{0,1})?$"))) {
                                imdbRating = it
                            }
                        },
                        label = "IMDB (0-10)",
                        icon = Icons.Default.Star,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )

                    // Rotten Tomatoes (0-100)
                    CompactInputField(
                        value = rottenTomatoesScore,
                        onValueChange = {
                            if (it.isEmpty() || (it.toIntOrNull() in 0..100)) {
                                rottenTomatoesScore = it
                            }
                        },
                        label = "RT (%)",
                        icon = Icons.Default.LocalMovies,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Director & Cast Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactInputField(
                        value = director,
                        onValueChange = { director = it },
                        label = "Director",
                        icon = Icons.Default.Person,
                        modifier = Modifier.weight(1f)
                    )

                    CompactInputField(
                        value = cast,
                        onValueChange = { cast = it },
                        label = "Cast",
                        icon = Icons.Default.People,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Status Toggle (compact)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusChip(
                        text = "Watchlist",
                        icon = Icons.Default.Queue,
                        isSelected = selectedStatus == ContentStatus.WATCHLIST,
                        onClick = {
                            selectedStatus = ContentStatus.WATCHLIST
                            watchedDate = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StatusChip(
                        text = if (selectedType == ContentType.SERIES && selectedWatchedSeasons.isNotEmpty()) {
                            "${selectedWatchedSeasons.size} seasons"
                        } else if (watchedDate != null) {
                            if (watchedDate == 1L) {
                                "Watched: 2024-2025"
                            } else {
                                val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                                "Watched: ${dateFormat.format(java.util.Date(watchedDate!!))}"
                            }
                        } else "Watched",
                        icon = Icons.Default.CheckCircle,
                        isSelected = selectedStatus == ContentStatus.WATCHED,
                        onClick = {
                            // For TV shows, show season picker; for movies, show date picker
                            if (selectedType == ContentType.SERIES && numberOfSeasons.isNotEmpty()) {
                                showSeasonPicker = true
                            } else {
                                showWatchedDatePicker = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Season Watch Dates Section (for TV shows in edit mode with existing dates)
                if (selectedType == ContentType.SERIES && seasonWatchDates.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = CardBackground.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Season Completion Dates",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                            
                            seasonWatchDates.entries.sortedBy { it.key }.forEach { (season, timestamp) ->
                                val dateText = if (timestamp == 1L) {
                                    "2024-2025"
                                } else {
                                    val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                                    dateFormat.format(java.util.Date(timestamp))
                                }
                                
                                Surface(
                                    onClick = {
                                        currentSeasonForDatePicker = season
                                        showSeasonDatePicker = true
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = PrimaryPurple.copy(alpha = 0.1f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = PrimaryPurple,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Season $season",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = dateText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = PrimaryPurple,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit date",
                                                tint = PrimaryPurple.copy(alpha = 0.6f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }


                // Save Button (compact)
                Button(
                    onClick = {
                        if (title.isNotEmpty()) {
                            if (isEditMode && editingContentItem != null) {
                                // Update existing content
                                viewModel.updateContent(
                                    existingItem = editingContentItem!!,
                                    title = title,
                                    year = year.toIntOrNull(),
                                    endYear = endYear.toIntOrNull(),
                                    type = selectedType,
                                    status = selectedStatus,
                                    posterUri = selectedImageUri,
                                    posterUrl = posterUrl,
                                    logoUrl = logoUrl,
                                    filePath = videoFilePath, // Use current UI state - null if cleared
                                    showFolderPath = showFolderPath,
                                    tmdbId = currentTmdbId,
                                    genres = selectedGenres.toList(),
                                    runtimeMinutes = runtimeMinutes.toIntOrNull(),
                                    director = director.ifEmpty { null },
                                    cast = cast.ifEmpty { null },
                                    userRating = userRating.toFloatOrNull(),
                                    imdbRating = imdbRating.toFloatOrNull(),
                                    rottenTomatoesScore = rottenTomatoesScore.toIntOrNull(),
                                    userNotes = userNotes.ifEmpty { null },
                                    description = description.ifEmpty { null },
                                    numberOfSeasons = numberOfSeasons.toIntOrNull(),
                                    episodesPerSeason = episodesPerSeason.mapNotNull { it.toIntOrNull() },
                                    watchedDate = watchedDate,
                                    releaseDate = releaseDate,
                                    seasonWatchDates = seasonWatchDates
                                )
                            } else {
                                // Save new content
                                viewModel.saveContent(
                                    title = title,
                                    year = year.toIntOrNull(),
                                    endYear = endYear.toIntOrNull(),
                                    type = selectedType,
                                    status = selectedStatus,
                                    posterUri = selectedImageUri,
                                    posterUrl = posterUrl,
                                    logoUrl = logoUrl,
                                    filePath = videoFilePath,
                                    showFolderPath = showFolderPath,
                                    tmdbId = currentTmdbId,
                                    genres = selectedGenres.toList(),
                                    runtimeMinutes = runtimeMinutes.toIntOrNull(),
                                    director = director.ifEmpty { null },
                                    cast = cast.ifEmpty { null },
                                    userRating = userRating.toFloatOrNull(),
                                    imdbRating = imdbRating.toFloatOrNull(),
                                    rottenTomatoesScore = rottenTomatoesScore.toIntOrNull(),
                                    numberOfSeasons = numberOfSeasons.toIntOrNull(),
                                    episodesPerSeason = episodesPerSeason.mapNotNull { it.toIntOrNull() },
                                    watchedDate = watchedDate,
                                    releaseDate = releaseDate,
                                    seasonWatchDates = seasonWatchDates
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    enabled = title.isNotEmpty() && !uiState.isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TextPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            if (isEditMode) "Update" else "Save",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }

                // Error Message
                val currentError = uiState.saveError
                if (currentError != null) {
                    Text(
                        text = currentError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Search Results Dialog
        if (showSearchResults) {
            SearchResultsDialog(
                results = searchResults,
                isLoading = uiState.isSearching,
                errorMessage = uiState.searchError,
                onResultSelected = { result ->
                    // Use TMDB for high quality images
                    if (result.type == "movie") {
                        viewModel.fetchMovieDetails(result.id) { details ->
                            // Auto-fill all fields from TMDB movie details
                            title = details.title
                            currentTmdbId = details.id
                            releaseDate = details.releaseDate

                            // Handle release year
                            year = details.releaseDate?.take(4) ?: result.year ?: ""
                            endYear = ""

                            selectedType = ContentType.MOVIE

                            // Get genres from details
                            selectedGenres = details.genres?.map { it.name }?.toSet() ?: emptySet()

                            // Runtime in minutes
                            runtimeMinutes = details.runtime?.toString() ?: ""

                            // Get director from credits
                            director = viewModel.getDirectorFromCredits(details) ?: ""

                            // Get cast from credits
                            cast = viewModel.getCastFromCredits(details.credits) ?: ""

                            // TMDB rating as fallback
                            imdbRating = details.voteAverage?.let {
                                String.format("%.1f", it)
                            } ?: ""

                            // Fetch ratings in background
                            coroutineScope.launch {

                                // Fetch Rotten Tomatoes and IMDb ratings from OMDb
                                val imdbId = details.externalIds?.imdbId
                                if (imdbId != null) {
                                    val ratings = viewModel.fetchOmdbRatingsByImdbId(imdbId)
                                    if (ratings.rottenTomatoesScore != null) {
                                        rottenTomatoesScore = ratings.rottenTomatoesScore.toString()
                                    }
                                    if (ratings.imdbRating != null) {
                                        imdbRating = String.format("%.1f", ratings.imdbRating)
                                    }
                                } else {
                                    val rtScore = viewModel.fetchRottenTomatoesScore(details.title)
                                    if (rtScore != null) {
                                        rottenTomatoesScore = rtScore.toString()
                                    }
                                    val omdbImdb = viewModel.fetchImdbRating(details.title)
                                    if (omdbImdb != null) {
                                        imdbRating = String.format("%.1f", omdbImdb)
                                    }
                                }
                            }

                            // Save poster URL from API (high quality)
                            val newPosterUrl = com.example.moviepostermanagementapp.data.api.TmdbImageUtils.getPosterUrl(details.posterPath)
                            if (newPosterUrl != null) {
                                posterUrl = newPosterUrl
                                selectedImageUri = null
                            }
                        }
                    } else {
                        // TV Show
                        viewModel.fetchTvDetails(result.id) { details ->
                            // Auto-fill all fields from TMDB TV details
                            title = details.name
                            currentTmdbId = details.id
                            releaseDate = details.firstAirDate

                            // Handle year range for series
                            val startYearStr = details.firstAirDate?.take(4) ?: result.year ?: ""
                            year = startYearStr

                            // Check if series is ended or still ongoing
                            val lastYearStr = details.lastAirDate?.take(4)
                            val isEnded = details.status == "Ended" || details.status == "Canceled"
                            endYear = if (isEnded && lastYearStr != null && lastYearStr != startYearStr) {
                                lastYearStr
                            } else {
                                "" // Empty means ongoing
                            }

                            selectedType = ContentType.SERIES

                            // Get genres from details
                            selectedGenres = details.genres?.map { it.name }?.toSet() ?: emptySet()

                            // Average episode runtime (for display purposes)
                            runtimeMinutes = details.episodeRunTime?.firstOrNull()?.toString() ?: ""

                            // Get creator(s) for series
                            director = viewModel.getCreatorFromDetails(details) ?: ""

                            // Get cast from credits
                            cast = viewModel.getCastFromCredits(details.credits) ?: ""

                            // TMDB rating as fallback
                            imdbRating = details.voteAverage?.let {
                                String.format("%.1f", it)
                            } ?: ""

                            // Fetch ratings in background
                            coroutineScope.launch {

                                // Fetch Rotten Tomatoes and IMDb ratings from OMDb
                                val imdbId = details.externalIds?.imdbId
                                if (imdbId != null) {
                                    val ratings = viewModel.fetchOmdbRatingsByImdbId(imdbId)
                                    if (ratings.rottenTomatoesScore != null) {
                                        rottenTomatoesScore = ratings.rottenTomatoesScore.toString()
                                    }
                                    if (ratings.imdbRating != null) {
                                        imdbRating = String.format("%.1f", ratings.imdbRating)
                                    }
                                } else {
                                    val rtScore = viewModel.fetchRottenTomatoesScore(details.name)
                                    if (rtScore != null) {
                                        rottenTomatoesScore = rtScore.toString()
                                    }
                                    val omdbImdb = viewModel.fetchImdbRating(details.name)
                                    if (omdbImdb != null) {
                                        imdbRating = String.format("%.1f", omdbImdb)
                                    }
                                }
                            }

                            // Save poster URL from API (high quality)
                            val newPosterUrl = com.example.moviepostermanagementapp.data.api.TmdbImageUtils.getPosterUrl(details.posterPath)
                            if (newPosterUrl != null) {
                                posterUrl = newPosterUrl
                                selectedImageUri = null
                            }

                            // For series, get season and episode data directly from details
                            val totalSeasonsInt = details.numberOfSeasons ?: 0
                            numberOfSeasons = if (totalSeasonsInt > 0) totalSeasonsInt.toString() else ""

                            // Get episode counts directly from seasons data (no extra API calls!)
                            if (totalSeasonsInt > 0) {
                                val episodeCounts = viewModel.getEpisodeCountsFromDetails(details)
                                episodesPerSeason = episodeCounts.map { it.toString() }
                            }
                        }
                    }
                    showSearchResults = false
                    viewModel.clearSearchResults()
                },
                onDismiss = {
                    showSearchResults = false
                    viewModel.clearSearchResults()
                }
            )
        }

        // Year Picker Dialog
        if (showYearPicker) {
            YearPickerDialogNew(
                currentYear = year.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR),
                onYearSelected = { selectedYear: Int ->
                    year = selectedYear.toString()
                    showYearPicker = false
                },
                onDismiss = { showYearPicker = false }
            )
        }

        // End Year Picker Dialog (for series)
        if (showEndYearPicker) {
            EndYearPickerDialog(
                currentYear = endYear.toIntOrNull(),
                startYear = year.toIntOrNull() ?: 1900,
                onYearSelected = { selectedYear: Int? ->
                    endYear = selectedYear?.toString() ?: ""
                    showEndYearPicker = false
                },
                onDismiss = { showEndYearPicker = false }
            )
        }

        // Genre Picker Dialog
        if (showGenrePicker) {
            GenrePickerDialog(
                selectedGenres = selectedGenres,
                onGenresSelected = { genres ->
                    selectedGenres = genres
                    showGenrePicker = false
                },
                onDismiss = { showGenrePicker = false }
            )
        }

        // Watched Date Picker Dialog
        if (showWatchedDatePicker) {
            WatchedDatePickerDialog(
                initialDate = watchedDate,
                onDateSelected = { selectedDate ->
                    watchedDate = selectedDate
                    selectedStatus = ContentStatus.WATCHED
                    showWatchedDatePicker = false
                },
                onDismiss = { showWatchedDatePicker = false }
            )
        }
        
        // Season Picker Dialog for TV Shows
        if (showSeasonPicker) {
            SeasonWatchedPickerDialog(
                numberOfSeasons = numberOfSeasons.toIntOrNull() ?: 0,
                selectedSeasons = selectedWatchedSeasons,
                seasonDates = seasonWatchDates,
                onSeasonToggle = { seasonNumber ->
                    selectedWatchedSeasons = if (selectedWatchedSeasons.contains(seasonNumber)) {
                        // Remove season and its date
                        seasonWatchDates = seasonWatchDates - seasonNumber
                        selectedWatchedSeasons - seasonNumber
                    } else {
                        selectedWatchedSeasons + seasonNumber
                    }
                },
                onSeasonDateRequest = { seasonNumber ->
                    currentSeasonForDatePicker = seasonNumber
                    showSeasonDatePicker = true
                },
                onConfirm = {
                    selectedStatus = ContentStatus.WATCHED
                    showSeasonPicker = false
                },
                onDismiss = { showSeasonPicker = false }
            )
        }
        
        // Individual Season Date Picker
        if (showSeasonDatePicker && currentSeasonForDatePicker > 0) {
            WatchedDatePickerDialog(
                initialDate = seasonWatchDates[currentSeasonForDatePicker],
                onDateSelected = { selectedDate ->
                    seasonWatchDates = seasonWatchDates + (currentSeasonForDatePicker to selectedDate)
                    showSeasonDatePicker = false
                    currentSeasonForDatePicker = -1
                },
                onDismiss = { 
                    showSeasonDatePicker = false
                    currentSeasonForDatePicker = -1
                }
            )
        }
    }
}

@Composable
fun PosterUploadSection(
    selectedImageUri: Uri?,
    posterUrl: String?,
    onSelectImage: () -> Unit
) {
    // Shimmer animation for empty state
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    
    val context = androidx.compose.ui.platform.LocalContext.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clickable { onSelectImage() },
        shape = RoundedCornerShape(14.dp),
        color = CardBackground.copy(alpha = 0.5f)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when {
                selectedImageUri != null -> {
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(context)
                            .data(selectedImageUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Selected poster",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                posterUrl != null && posterUrl != "N/A" -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = coil.request.ImageRequest.Builder(context)
                                .data(posterUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Movie poster from API",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        // Auto-loaded badge
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = PrimaryPurple.copy(alpha = 0.9f)
                        ) {
                            Text(
                                "Auto ✨",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.alpha(shimmerAlpha)
                    ) {
                        Icon(
                            Icons.Default.AddAPhoto,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = PrimaryPurple
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Select Poster",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Text(
                            "Or search to auto-load",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailingText: String? = null
) {
    Surface(
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(10.dp),
        color = CardBackground.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            if (enabled) {
                androidx.compose.foundation.text.BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(PrimaryPurple),
                    decorationBox = { innerTextField ->
                        Box {
                            if (value.isEmpty()) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            } else {
                Text(
                    text = value.ifEmpty { label },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (value.isEmpty()) TextSecondary.copy(alpha = 0.6f) else TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
            }
            if (trailingText != null) {
                Text(
                    trailingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryPurple
                )
            }
        }
    }
}

@Composable
fun StatusChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) PrimaryPurple else CardBackground.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isSelected) TextPrimary else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) TextPrimary else TextSecondary,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    supportingText: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text(label, color = TextSecondary.copy(alpha = 0.8f))
            },
            placeholder = {
                Text(placeholder, color = TextSecondary.copy(alpha = 0.6f))
            },
            leadingIcon = {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = TextSecondary
                )
            },
            enabled = enabled,
            readOnly = readOnly,
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                disabledTextColor = TextPrimary,
                focusedBorderColor = PrimaryPurple,
                unfocusedBorderColor = BorderColor,
                disabledBorderColor = BorderColor,
                focusedContainerColor = CardBackground,
                unfocusedContainerColor = CardBackground,
                disabledContainerColor = CardBackground,
                disabledLeadingIconColor = TextSecondary,
                disabledPlaceholderColor = TextSecondary.copy(alpha = 0.6f),
                disabledLabelColor = TextSecondary.copy(alpha = 0.8f)
            ),
            shape = RoundedCornerShape(12.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
        )
        if (supportingText != null) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = PrimaryPurple,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun YearPickerDialogNew(
    currentYear: Int,
    onYearSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val years = remember {
        val current = Calendar.getInstance().get(Calendar.YEAR)
        (1900..current + 5).toList().reversed()
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = years.indexOf(currentYear).coerceAtLeast(0)
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp),
            shape = RoundedCornerShape(16.dp),
            color = BackgroundDark.copy(alpha = 0.95f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Year",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { onDismiss() },
                        shape = RoundedCornerShape(8.dp),
                        color = CardBackground.copy(alpha = 0.5f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Year List
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(years) { year ->
                        val isSelected = year == currentYear

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onYearSelected(year) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) PrimaryPurple.copy(alpha = 0.3f) else Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = year.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) PrimaryPurple else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EndYearPickerDialog(
    currentYear: Int?,
    startYear: Int,
    onYearSelected: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val currentCalendarYear = Calendar.getInstance().get(Calendar.YEAR)
    val years = remember(startYear) {
        (startYear..currentCalendarYear + 5).toList().reversed()
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = if (currentYear != null) years.indexOf(currentYear).coerceAtLeast(0) else 0
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
            shape = RoundedCornerShape(16.dp),
            color = BackgroundDark.copy(alpha = 0.95f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "End Year",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { onDismiss() },
                        shape = RoundedCornerShape(8.dp),
                        color = CardBackground.copy(alpha = 0.5f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // "Ongoing" option
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onYearSelected(null) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (currentYear == null) AccentBlue.copy(alpha = 0.3f) else CardBackground.copy(alpha = 0.5f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Ongoing (Still Airing)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (currentYear == null) AccentBlue else TextPrimary,
                            fontWeight = if (currentYear == null) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Year List
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(years) { year ->
                        val isSelected = year == currentYear

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onYearSelected(year) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) PrimaryPurple.copy(alpha = 0.3f) else Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = year.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) PrimaryPurple else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GenrePickerDialog(
    selectedGenres: Set<String>,
    onGenresSelected: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var tempSelectedGenres by remember { mutableStateOf(selectedGenres) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
            shape = RoundedCornerShape(16.dp),
            color = BackgroundDark.copy(alpha = 0.95f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Genres",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { onDismiss() },
                        shape = RoundedCornerShape(8.dp),
                        color = CardBackground.copy(alpha = 0.5f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Genre Grid
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(AVAILABLE_GENRES.chunked(3)) { genreRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            genreRow.forEach { genre ->
                                val isSelected = tempSelectedGenres.contains(genre)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            tempSelectedGenres = if (isSelected) {
                                                tempSelectedGenres - genre
                                            } else {
                                                tempSelectedGenres + genre
                                            }
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) PrimaryPurple.copy(alpha = 0.3f) else CardBackground.copy(alpha = 0.5f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = genre,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) PrimaryPurple else TextPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                            // Fill remaining space
                            repeat(3 - genreRow.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Confirm Button
                Button(
                    onClick = { onGenresSelected(tempSelectedGenres) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text(
                        "Done (${tempSelectedGenres.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchedDatePickerDialog(
    initialDate: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val calendar = Calendar.getInstance()
    if (initialDate != null) {
        calendar.timeInMillis = initialDate
    }

    var selectedYear by remember { mutableIntStateOf(calendar.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(calendar.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(calendar.get(Calendar.DAY_OF_MONTH)) }

    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val years = (1950..currentYear + 1).toList().reversed()
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    // Calculate days in selected month
    val daysInMonth = remember(selectedYear, selectedMonth) {
        val cal = Calendar.getInstance()
        cal.set(selectedYear, selectedMonth, 1)
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // Adjust day if it exceeds days in month
    LaunchedEffect(daysInMonth) {
        if (selectedDay > daysInMonth) {
            selectedDay = daysInMonth
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = BackgroundDark.copy(alpha = 0.98f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "When did you watch?",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Select completion date",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { onDismiss() },
                        shape = CircleShape,
                        color = CardBackground.copy(alpha = 0.5f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Date Preview
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = PrimaryPurple.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${months[selectedMonth]} $selectedDay, $selectedYear",
                            style = MaterialTheme.typography.titleLarge,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Date Selectors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Month Selector
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Month",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CardBackground.copy(alpha = 0.5f)
                        ) {
                            LazyColumn(
                                modifier = Modifier.height(120.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                itemsIndexed(months) { index, month ->
                                    val isSelected = index == selectedMonth
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedMonth = index },
                                        color = if (isSelected) PrimaryPurple.copy(alpha = 0.3f) else Color.Transparent
                                    ) {
                                        Text(
                                            text = month,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) PrimaryPurple else TextPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Day Selector
                    Column(
                        modifier = Modifier.weight(0.7f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Day",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CardBackground.copy(alpha = 0.5f)
                        ) {
                            LazyColumn(
                                modifier = Modifier.height(120.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                items((1..daysInMonth).toList()) { day ->
                                    val isSelected = day == selectedDay
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedDay = day },
                                        color = if (isSelected) PrimaryPurple.copy(alpha = 0.3f) else Color.Transparent
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) PrimaryPurple else TextPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Year Selector
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Year",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CardBackground.copy(alpha = 0.5f)
                        ) {
                            LazyColumn(
                                modifier = Modifier.height(120.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                items(years) { year ->
                                    val isSelected = year == selectedYear
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedYear = year },
                                        color = if (isSelected) PrimaryPurple.copy(alpha = 0.3f) else Color.Transparent
                                    ) {
                                        Text(
                                            text = year.toString(),
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) PrimaryPurple else TextPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Quick Options
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val today = Calendar.getInstance()
                                selectedYear = today.get(Calendar.YEAR)
                                selectedMonth = today.get(Calendar.MONTH)
                                selectedDay = today.get(Calendar.DAY_OF_MONTH)
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = CardBackground.copy(alpha = 0.5f)
                    ) {
                        Text(
                            "Today",
                            modifier = Modifier.padding(vertical = 10.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val yesterday = Calendar.getInstance()
                                yesterday.add(Calendar.DAY_OF_MONTH, -1)
                                selectedYear = yesterday.get(Calendar.YEAR)
                                selectedMonth = yesterday.get(Calendar.MONTH)
                                selectedDay = yesterday.get(Calendar.DAY_OF_MONTH)
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = CardBackground.copy(alpha = 0.5f)
                    ) {
                        Text(
                            "Yesterday",
                            modifier = Modifier.padding(vertical = 10.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                
                // "Don't Remember" option for old content
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clickable {
                            // Use timestamp = 1 as a special marker for "Don't Remember (2024-2025)"
                            onDateSelected(1L)
                        },
                    shape = RoundedCornerShape(8.dp),
                    color = CardBackground.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        PrimaryPurple.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.HelpOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = PrimaryPurple
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Don't Remember (2024-2025)",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Confirm Button
                Button(
                    onClick = {
                        val cal = Calendar.getInstance()
                        cal.set(selectedYear, selectedMonth, selectedDay, 12, 0, 0)
                        cal.set(Calendar.MILLISECOND, 0)
                        onDateSelected(cal.timeInMillis)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Mark as Watched",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonWatchedPickerDialog(
    numberOfSeasons: Int,
    selectedSeasons: Set<Int>,
    seasonDates: Map<Int, Long>,
    onSeasonToggle: (Int) -> Unit,
    onSeasonDateRequest: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = BackgroundDark.copy(alpha = 0.98f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Which seasons did you watch?",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Select seasons and set dates",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { onDismiss() },
                        shape = CircleShape,
                        color = CardBackground.copy(alpha = 0.5f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Season List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(numberOfSeasons) { index ->
                        val seasonNumber = index + 1
                        val isSelected = selectedSeasons.contains(seasonNumber)
                        val hasDate = seasonDates.containsKey(seasonNumber)
                        val dateText = if (hasDate) {
                            val timestamp = seasonDates[seasonNumber]!!
                            if (timestamp == 1L) {
                                "2024-2025"
                            } else {
                                val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                                dateFormat.format(java.util.Date(timestamp))
                            }
                        } else null
                        
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!isSelected) {
                                        // Select season and immediately ask for date
                                        onSeasonToggle(seasonNumber)
                                        onSeasonDateRequest(seasonNumber)
                                    } else {
                                        // Deselect
                                        onSeasonToggle(seasonNumber)
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) PrimaryPurple.copy(alpha = 0.15f) else CardBackground.copy(alpha = 0.5f),
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.4f)) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) PrimaryPurple else TextSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "Season $seasonNumber",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                                
                                if (isSelected && dateText != null) {
                                    Surface(
                                        onClick = { onSeasonDateRequest(seasonNumber) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = PrimaryPurple.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = dateText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PrimaryPurple,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Confirm Button
                Button(
                    onClick = onConfirm,
                    enabled = selectedSeasons.all { seasonDates.containsKey(it) } && selectedSeasons.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (selectedSeasons.isEmpty()) "Select seasons" else "Confirm ${selectedSeasons.size} season(s)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoFileSelectionSection(
    contentType: ContentType,
    videoFilePath: String?,
    showFolderPath: String?,
    onSelectVideo: () -> Unit,
    onSelectFolder: () -> Unit,
    onClearVideo: () -> Unit,
    onClearFolder: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = if (contentType == ContentType.MOVIE) "Video File" else "Episodes Folder",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        if (contentType == ContentType.MOVIE) {
            // MOVIE: Single video file selection
            if (videoFilePath != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CardBackground,
                    onClick = onSelectVideo
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.PlayCircleFilled,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Video file linked",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = videoFilePath.substringAfterLast("/").substringAfterLast("%2F").take(40),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                        IconButton(onClick = onClearVideo) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove video",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onSelectVideo,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryPurple),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple)
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Select Video File", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            // TV SHOW: Folder selection for episodes
            if (showFolderPath != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CardBackground,
                    onClick = onSelectFolder
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Folder,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Episodes folder linked",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = showFolderPath.substringAfterLast("/").substringAfterLast("%2F").substringAfterLast(":").take(40),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                        IconButton(onClick = onClearFolder) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove folder",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "Episodes will be auto-detected when you play the show",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            } else {
                OutlinedButton(
                    onClick = onSelectFolder,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryPurple),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple)
                ) {
                    Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Select Episodes Folder", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "Select the folder containing episode files (e.g., S01E01.mp4)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

