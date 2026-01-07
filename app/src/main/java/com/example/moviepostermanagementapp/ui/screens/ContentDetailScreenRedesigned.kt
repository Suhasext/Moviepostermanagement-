@file:OptIn(ExperimentalLayoutApi::class)

package com.example.moviepostermanagementapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.moviepostermanagementapp.data.model.ContentItem
import com.example.moviepostermanagementapp.data.model.ContentStatus
import com.example.moviepostermanagementapp.data.model.ContentType
import com.example.moviepostermanagementapp.ui.viewmodel.ContentDetailViewModel
import com.example.moviepostermanagementapp.ui.components.RatingDialDialog
import com.example.moviepostermanagementapp.ui.components.PlayerSelectionDialog
import com.example.moviepostermanagementapp.util.VideoPlaybackUtil
import com.example.moviepostermanagementapp.ui.theme.PrimaryPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import android.content.pm.ResolveInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope

// Color palette based on reference design
private val PurpleAccent = Color(0xFF6C5DD3)
private val YellowRating = Color(0xFFF5C518)
private val RedRT = Color(0xFFFA320A)
private val SurfaceDark = Color(0xFF151621)
private val CardDark = Color(0xFF1F2133)
private val BackgroundMain = Color(0xFF0A0E27) // Matches theme BackgroundDark for seamless transitions

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ContentDetailScreenRedesigned(
    contentId: String,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit = {},
    viewModel: ContentDetailViewModel = hiltViewModel(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showFullImage by remember { mutableStateOf(false) }

    var showNotesSheet by remember { mutableStateOf(false) }
    var showRatingDial by remember { mutableStateOf(false) }
    var showImdbRatingDial by remember { mutableStateOf(false) }
    var showRtRatingDial by remember { mutableStateOf(false) }
    var editNotes by remember { mutableStateOf("") }
    
    // Playback related state
    var showPlayerDialog by remember { mutableStateOf(false) }
    var showEpisodeDialog by remember { mutableStateOf(false) }
    var availablePlayers by remember { mutableStateOf<List<ResolveInfo>>(emptyList()) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Snackbar state
    val snackbarHostState = remember { SnackbarHostState() }

    // Animation states
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(contentId) {
        viewModel.loadContentItem(contentId)
        // Content is visible immediately - navigation transition handles the entrance animation
        visible = true
    }

    var showWatchedDatePicker by remember { mutableStateOf(false) }
    
    // Playback tracking state
    var playbackStartTime by remember { mutableStateOf(0L) }
    var previousPlaybackPosition by remember { mutableStateOf(0L) }
    var isPlaybackActive by remember { mutableStateOf(false) }
    
    // Track when user leaves to play video and returns - AUTO-SAVE position
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && isPlaybackActive) {
                // User returned from video player - AUTO-SAVE position
                isPlaybackActive = false
                val contentItem = uiState.contentItem
                if (contentItem != null && !contentItem.filePath.isNullOrBlank()) {
                    val elapsedMs = System.currentTimeMillis() - playbackStartTime
                    val newPositionMs = previousPlaybackPosition + elapsedMs
                    val runtimeMs = (contentItem.runtime ?: 0) * 60 * 1000L
                    
                    // Only update if watched for at least 30 seconds
                    if (elapsedMs > 30_000) {
                        // If watched more than 90% of runtime, mark as finished
                        if (runtimeMs > 0 && newPositionMs > (runtimeMs * 0.9)) {
                            viewModel.resetPlaybackPosition()
                            if (contentItem.status != ContentStatus.WATCHED) {
                                viewModel.markAsWatched(System.currentTimeMillis())
                            }
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "✓ Marked as watched",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        } else {
                            // Save the estimated position (capped at runtime)
                            val cappedPosition = if (runtimeMs > 0) newPositionMs.coerceAtMost(runtimeMs) else newPositionMs
                            viewModel.updatePlaybackPosition(cappedPosition)
                            
                            val minutes = (cappedPosition / 1000 / 60).toInt()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "Progress saved at ${minutes}m",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Show snackbar on refresh success
    LaunchedEffect(uiState.refreshSuccess) {
        if (uiState.refreshSuccess) {
            snackbarHostState.showSnackbar(
                message = "Content refreshed successfully!",
                duration = SnackbarDuration.Short
            )
            viewModel.clearRefreshSuccess()
        }
    }

    // Show snackbar on error
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(
                message = error,
                duration = SnackbarDuration.Short
            )
            viewModel.clearError()
        }
    }

    BackHandler(enabled = showDeleteDialog || showFullImage || showNotesSheet || showRatingDial || showImdbRatingDial || showRtRatingDial || showWatchedDatePicker || showPlayerDialog || showEpisodeDialog) {
        when {
            showFullImage -> showFullImage = false
            showNotesSheet -> showNotesSheet = false
            showRatingDial -> showRatingDial = false
            showImdbRatingDial -> showImdbRatingDial = false
            showRtRatingDial -> showRtRatingDial = false
            showWatchedDatePicker -> showWatchedDatePicker = false
            showDeleteDialog -> showDeleteDialog = false
            showPlayerDialog -> showPlayerDialog = false
            showEpisodeDialog -> showEpisodeDialog = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundMain)
    ) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PurpleAccent)
                }
            }
            uiState.contentItem == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Content not found",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }
            else -> {
                val contentItem = uiState.contentItem!!

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    // Poster Section
                    item {
                        PosterSection(
                            contentItem = contentItem,
                            visible = visible,
                            onImageClick = { if (contentItem.posterPath != null) showFullImage = true },
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    }

                    // Title Section (with edit, delete & refresh buttons)
                    item {
                        TitleSectionRedesigned(
                            title = contentItem.title,
                            type = contentItem.type,
                            genres = contentItem.genre,
                            year = contentItem.releaseYear,
                            endYear = contentItem.endYear,
                            visible = visible,
                            isRefreshing = uiState.isRefreshing,
                            onEditClick = { onNavigateToEdit(contentId) },
                            onDeleteClick = { showDeleteDialog = true },
                            onRefreshClick = { viewModel.refreshContent() }
                        )
                    }

                    // Ratings Section
                    item {
                        RatingsSectionRedesigned(
                            userRating = contentItem.userRating,
                            imdbRating = contentItem.imdbRating,
                            rottenTomatoesScore = contentItem.rottenTomatoesScore,
                            visible = visible,
                            // Only allow My Score rating if content is watched
                            onUserRatingClick = if (contentItem.status == ContentStatus.WATCHED) {
                                { showRatingDial = true }
                            } else null,
                            onImdbRatingClick = { showImdbRatingDial = true },
                            onRottenTomatoesClick = { showRtRatingDial = true }
                        )
                    }

                    // Play Button Section
                    // For movies: show if filePath exists
                    // For TV shows: show if any episode files exist
                    val hasPlayableContent = if (contentItem.type == ContentType.SERIES) {
                        contentItem.episodeFiles.isNotEmpty()
                    } else {
                        !contentItem.filePath.isNullOrBlank()
                    }
                    
                    if (hasPlayableContent) {
                        item {
                            PlayButtonSection(
                                contentItem = contentItem,
                                visible = visible,
                                onPlayClick = {
                                    // For TV shows, show episode selection dialog
                                    if (contentItem.type == ContentType.SERIES) {
                                        showEpisodeDialog = true
                                    } else {
                                        // For movies, play directly
                                        // Check permissions first
                                        if (!VideoPlaybackUtil.hasVideoReadPermission(context)) {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = "Storage permission required to play videos",
                                                    duration = SnackbarDuration.Long
                                                )
                                            }
                                            return@PlayButtonSection
                                        }
                                        
                                        // Check if default player is set and still installed
                                        val defaultPlayer = uiState.defaultPlayerPackage
                                        if (!defaultPlayer.isNullOrBlank() && 
                                            VideoPlaybackUtil.isPlayerInstalled(context, defaultPlayer)) {
                                            // Use default player
                                            val success = VideoPlaybackUtil.playVideo(
                                                context = context,
                                                filePath = contentItem.filePath,
                                                packageName = defaultPlayer,
                                                startPosition = contentItem.lastPlaybackPosition
                                            )
                                            if (success) {
                                                // Set playback active for auto-tracking
                                                previousPlaybackPosition = contentItem.lastPlaybackPosition
                                                playbackStartTime = System.currentTimeMillis()
                                                isPlaybackActive = true
                                                
                                                coroutineScope.launch {
                                                    try {
                                                        val appInfo = context.packageManager.getApplicationInfo(defaultPlayer, 0)
                                                        val playerName = context.packageManager.getApplicationLabel(appInfo).toString()
                                                        snackbarHostState.showSnackbar(
                                                            message = "Playing in $playerName",
                                                            duration = SnackbarDuration.Short
                                                        )
                                                    } catch (e: Exception) {
                                                        snackbarHostState.showSnackbar(
                                                            message = "Playing video",
                                                            duration = SnackbarDuration.Short
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            // Show player selection dialog
                                            availablePlayers = VideoPlaybackUtil.getAvailableVideoPlayers(context)
                                            if (availablePlayers.isEmpty()) {
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        message = "No video player found. Please install a video player app.",
                                                        duration = SnackbarDuration.Long
                                                    )
                                                }
                                            } else {
                                                showPlayerDialog = true
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Seasons Section (for series only)
                    if (contentItem.type == ContentType.SERIES &&
                        contentItem.numberOfSeasons != null &&
                        contentItem.numberOfSeasons > 0) {
                        item {
                            SeasonsSectionRedesigned(
                                numberOfSeasons = contentItem.numberOfSeasons,
                                episodesPerSeason = contentItem.episodesPerSeason,
                                watchedEpisodes = contentItem.watchedEpisodes,
                                seasonEpisodeNames = uiState.seasonEpisodeNames,
                                onEpisodeClick = { seasonNumber, episodeNumber ->
                                    viewModel.toggleEpisodeWatched(seasonNumber, episodeNumber)
                                },
                                onMarkAllClick = { seasonNumber, totalEpisodes ->
                                    viewModel.markSeasonWatched(seasonNumber, totalEpisodes)
                                },
                                onSeasonExpanded = { seasonNumber ->
                                    viewModel.fetchSeasonDetails(seasonNumber)
                                },
                                visible = visible
                            )
                        }
                    }


                    // Credits Section
                    if (!contentItem.director.isNullOrBlank() || contentItem.cast.isNotEmpty()) {
                        item {
                            CreditsSectionRedesigned(
                                director = contentItem.director,
                                cast = contentItem.cast,
                                isSeriesCreator = contentItem.type == ContentType.SERIES,
                                visible = visible
                            )
                        }
                    }


                    // Watchlist Status
                    item {
                        WatchlistStatusSection(
                            status = contentItem.status,
                            dateWatched = contentItem.dateWatched,
                            contentType = contentItem.type,
                            seasonWatchDates = contentItem.seasonWatchDates,
                            episodesPerSeason = contentItem.episodesPerSeason,
                            numberOfSeasons = contentItem.numberOfSeasons,
                            onToggle = {
                                if (contentItem.status == ContentStatus.WATCHLIST) {
                                    showWatchedDatePicker = true
                                } else {
                                    viewModel.toggleStatus()
                                }
                            },
                            onSeasonDateEdit = { seasonNumber, newDate ->
                                viewModel.updateSeasonWatchDate(seasonNumber, newDate)
                            },
                            visible = visible
                        )
                    }



                    // Personal Notes
                    item {
                        PersonalNotesSectionRedesigned(
                            notes = contentItem.userNotes,
                            onClick = {
                                editNotes = contentItem.userNotes.orEmpty()
                                showNotesSheet = true
                            },
                            visible = visible
                        )
                    }
                }
            }
        }

        // Snackbar Host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = SurfaceDark,
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp)
            )
        }
    }

    // Full Screen Image Viewer
    if (showFullImage && uiState.contentItem != null && uiState.contentItem!!.posterPath != null) {
        FullScreenImageViewerRedesigned(
            imagePath = uiState.contentItem!!.posterPath!!,
            title = uiState.contentItem!!.title,
            onDismiss = { showFullImage = false }
        )
    }

    // Notes Bottom Sheet
    if (showNotesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            NotesEditContent(
                initialNotes = editNotes,
                onSave = { notes ->
                    viewModel.updateUserRatingAndNotes(
                        rating = uiState.contentItem?.userRating ?: 0f,
                        notes = notes
                    )
                    showNotesSheet = false
                },
                onDismiss = { showNotesSheet = false }
            )
        }
    }

    // Delete Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = SurfaceDark,
            title = {
                Text(
                    "Delete content",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Are you sure you want to delete this content? This action cannot be undone.",
                    color = Color.White.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteContent()
                        showDeleteDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("Delete", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = PurpleAccent)
                }
            }
        )
    }

    // Watched Date Picker Dialog
    if (showWatchedDatePicker) {
        WatchedDatePickerDialog(
            initialDate = System.currentTimeMillis(),
            onDateSelected = { date ->
                viewModel.markAsWatched(date)
                showWatchedDatePicker = false
            },
            onDismiss = { showWatchedDatePicker = false }
        )
    }

    // Rating Dial Dialog (My Score - 0-100)
    if (showRatingDial) {
        RatingDialDialog(
            currentScore = uiState.contentItem?.userRating ?: 0f,
            maxScore = 100f,
            isDecimal = false,
            accentColor = PurpleAccent,
            onDismiss = { showRatingDial = false },
            onConfirm = { score ->
                viewModel.updateUserRatingAndNotes(
                    rating = score,
                    notes = uiState.contentItem?.userNotes ?: ""
                )
                showRatingDial = false
            }
        )
    }
    
    // IMDb Rating Dial Dialog (0-10 with decimals)
    if (showImdbRatingDial) {
        RatingDialDialog(
            currentScore = uiState.contentItem?.imdbRating ?: 0f,
            maxScore = 10f,
            isDecimal = true,
            accentColor = YellowRating,
            onDismiss = { showImdbRatingDial = false },
            onConfirm = { score ->
                viewModel.updateImdbRating(score)
                showImdbRatingDial = false
            }
        )
    }
    
    // Rotten Tomatoes Rating Dial Dialog (0-100%)
    if (showRtRatingDial) {
        RatingDialDialog(
            currentScore = (uiState.contentItem?.rottenTomatoesScore ?: 0).toFloat(),
            maxScore = 100f,
            isDecimal = false,
            accentColor = RedRT,
            onDismiss = { showRtRatingDial = false },
            onConfirm = { score ->
                viewModel.updateRottenTomatoesScore(score.toInt())
                showRtRatingDial = false
            }
        )
    }
    
    // Player Selection Dialog
    if (showPlayerDialog && availablePlayers.isNotEmpty()) {
        PlayerSelectionDialog(
            videoPlayers = availablePlayers,
            onDismiss = { showPlayerDialog = false },
            onPlayerSelected = { resolveInfo, setAsDefault ->
                val packageName = resolveInfo.activityInfo.packageName
                
                if (setAsDefault) {
                    viewModel.saveDefaultPlayer(packageName)
                }
                
                val contentItem = uiState.contentItem
                if (contentItem != null && !contentItem.filePath.isNullOrBlank()) {
                    val success = VideoPlaybackUtil.playVideo(
                        context = context,
                        filePath = contentItem.filePath,
                        packageName = packageName,
                        startPosition = contentItem.lastPlaybackPosition
                    )
                    
                    if (success) {
                        // Set playback active for auto-tracking
                        previousPlaybackPosition = contentItem.lastPlaybackPosition
                        playbackStartTime = System.currentTimeMillis()
                        isPlaybackActive = true
                        
                        coroutineScope.launch {
                            val playerName = resolveInfo.loadLabel(context.packageManager).toString()
                            snackbarHostState.showSnackbar(
                                message = if (setAsDefault) {
                                    "Playing in $playerName (set as default)"
                                } else {
                                    "Playing in $playerName"
                                },
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                }
                
                showPlayerDialog = false
            }
        )
    }
    
    // Episode Selection Dialog (for TV shows)
    if (showEpisodeDialog && uiState.contentItem != null && uiState.contentItem!!.type == ContentType.SERIES) {
        val contentItem = uiState.contentItem!!
        com.example.moviepostermanagementapp.ui.components.EpisodeSelectionDialog(
            showTitle = contentItem.title,
            numberOfSeasons = contentItem.numberOfSeasons ?: 0,
            episodesPerSeason = contentItem.episodesPerSeason,
            episodeFiles = contentItem.episodeFiles,
            watchedEpisodes = contentItem.watchedEpisodes,
            episodeNames = contentItem.episodeNames,
            onEpisodeSelected = { seasonNumber, episodeNumber, filePath ->
                // Close dialog
                showEpisodeDialog = false
                
                // Check permissions
                if (!VideoPlaybackUtil.hasVideoReadPermission(context)) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            message = "Storage permission required to play videos",
                            duration = SnackbarDuration.Long
                        )
                    }
                    return@EpisodeSelectionDialog
                }
                
                // Play the selected episode
                val defaultPlayer = uiState.defaultPlayerPackage
                if (!defaultPlayer.isNullOrBlank() && 
                    VideoPlaybackUtil.isPlayerInstalled(context, defaultPlayer)) {
                    // Use default player
                    val success = VideoPlaybackUtil.playVideo(
                        context = context,
                        filePath = filePath,
                        packageName = defaultPlayer,
                        startPosition = 0 // Episodes always start from beginning
                    )
                    if (success) {
                        coroutineScope.launch {
                            try {
                                val appInfo = context.packageManager.getApplicationInfo(defaultPlayer, 0)
                                val playerName = context.packageManager.getApplicationLabel(appInfo).toString()
                                snackbarHostState.showSnackbar(
                                    message = "Playing S%02dE%02d in $playerName".format(seasonNumber, episodeNumber),
                                    duration = SnackbarDuration.Short
                                )
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar(
                                    message = "Playing episode",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    }
                } else {
                    // Show player selection dialog for the episode
                    availablePlayers = VideoPlaybackUtil.getAvailableVideoPlayers(context)
                    if (availablePlayers.isEmpty()) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = "No video player found. Please install a video player app.",
                                duration = SnackbarDuration.Long
                            )
                        }
                    } else {
                        showPlayerDialog = true
                    }
                }
            },
            onDismiss = { showEpisodeDialog = false }
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PosterSection(
    contentItem: ContentItem,
    visible: Boolean,
    onImageClick: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val context = LocalContext.current
    
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600)) + scaleIn(
            initialScale = 0.9f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Glow effect behind poster
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .padding(16.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                PurpleAccent.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
            )

            // Poster card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = PurpleAccent.copy(alpha = 0.2f),
                        spotColor = PurpleAccent.copy(alpha = 0.3f)
                    )
                    .then(
                        // Apply hero transition if scopes are available
                        if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                            with(sharedTransitionScope) {
                                Modifier.sharedElement(
                                    state = rememberSharedContentState(key = "poster-${contentItem.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    boundsTransform = { _, _ ->
                                        tween(durationMillis = 400)
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onImageClick() },
                shape = RoundedCornerShape(24.dp),
                color = CardDark
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (contentItem.posterPath != null) {
                        // Optimized image loading with caching
                        val imageRequest = remember(contentItem.posterPath) {
                            coil.request.ImageRequest.Builder(context)
                                .data(contentItem.posterPath)
                                .crossfade(200)
                                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                                .size(800, 1200) // Optimal size for detail view
                                .build()
                        }
                        
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = contentItem.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            PurpleAccent.copy(alpha = 0.3f),
                                            CardDark
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (contentItem.type == ContentType.MOVIE)
                                    Icons.Default.Movie else Icons.Default.Tv,
                                contentDescription = null,
                                modifier = Modifier.size(80.dp),
                                tint = Color.White.copy(alpha = 0.4f)
                            )
                        }
                    }

                    // Gradient Overlay to blend with background
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        BackgroundMain.copy(alpha = 0.8f),
                                        BackgroundMain
                                    ),
                                    startY = 0f
                                )
                            )
                    )
                }
            }
        }
    }
}


@Composable
private fun TitleSectionRedesigned(
    title: String,
    type: ContentType,
    genres: List<String>,
    year: Int?,
    endYear: Int?,
    visible: Boolean,
    isRefreshing: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600, delayMillis = 100)) +
                slideInVertically(
                    initialOffsetY = { 40 },
                    animationSpec = tween(600, delayMillis = 100)
                )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp)
        ) {
            // Title row with edit/delete buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Title with italic style
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                // Action buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Refresh button
                    IconButton(
                        onClick = onRefreshClick,
                        modifier = Modifier.size(36.dp),
                        enabled = !isRefreshing
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = PurpleAccent,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = PurpleAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Edit button
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Delete button with background
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = RedRT.copy(alpha = 0.1f),
                        onClick = onDeleteClick
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete",
                                tint = RedRT,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Metadata row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Type badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PurpleAccent.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = if (type == ContentType.MOVIE) "Movie" else "Series",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = PurpleAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Genres
                if (genres.isNotEmpty()) {
                    Text(
                        text = genres.take(2).joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }

                // Separator
                if (year != null) {
                    Text(
                        text = "•",
                        color = Color.Gray.copy(alpha = 0.5f)
                    )

                    // Year
                    val yearText = when {
                        type == ContentType.MOVIE -> year.toString()
                        endYear != null && endYear != year -> "$year–$endYear"
                        else -> year.toString()
                    }
                    Text(
                        text = yearText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        ),
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingsSectionRedesigned(
    userRating: Float?,
    imdbRating: Float?,
    rottenTomatoesScore: Int?,
    visible: Boolean,
    onUserRatingClick: (() -> Unit)?,
    onImdbRatingClick: () -> Unit,
    onRottenTomatoesClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600, delayMillis = 200))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // User Rating
            RatingCard(
                value = userRating?.let { it.toInt().toString() } ?: "—",
                label = "MY SCORE",
                color = PurpleAccent,
                progress = (userRating ?: 0f) / 100f,
                icon = "★",
                modifier = Modifier.weight(1f),
                onClick = onUserRatingClick
            )

            // IMDB Rating
            RatingCard(
                value = imdbRating?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                label = "IMDB",
                color = YellowRating,
                progress = (imdbRating ?: 0f) / 10f,
                icon = "⭐",
                modifier = Modifier.weight(1f),
                onClick = onImdbRatingClick
            )

            // Rotten Tomatoes
            RatingCard(
                value = rottenTomatoesScore?.let { "$it%" } ?: "—",
                label = "RT",
                color = RedRT,
                progress = (rottenTomatoesScore ?: 0) / 100f,
                icon = "🍅",
                modifier = Modifier.weight(1f),
                onClick = onRottenTomatoesClick
            )
        }
    }
}

@Composable
private fun RatingCard(
    value: String,
    label: String,
    color: Color,
    progress: Float,
    icon: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray.copy(alpha = 0.1f)),
        onClick = { onClick?.invoke() },
        enabled = onClick != null
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Circular progress indicator
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background circle
                CircularProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.fillMaxSize(),
                    color = color.copy(alpha = 0.15f),
                    strokeWidth = 4.dp,
                    trackColor = Color.Transparent
                )
                // Progress circle
                CircularProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    color = color,
                    strokeWidth = 4.dp,
                    trackColor = Color.Transparent,
                    strokeCap = StrokeCap.Round
                )
                // Value
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }

            Spacer(Modifier.height(8.dp))

            // Label with icon
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = icon,
                    fontSize = 12.sp,
                    color = color
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun SeasonsSectionRedesigned(
    numberOfSeasons: Int,
    episodesPerSeason: List<Int>,
    watchedEpisodes: Map<Int, List<Int>>,
    seasonEpisodeNames: Map<Int, Map<Int, String>> = emptyMap(),
    onEpisodeClick: (Int, Int) -> Unit,
    onMarkAllClick: (Int, Int) -> Unit,
    onSeasonExpanded: (Int) -> Unit = {},
    visible: Boolean
) {
    val totalEpisodes = episodesPerSeason.sum()
    var selectedSeason by remember { mutableIntStateOf(-1) }
    
    // Trigger fetch when season is expanded
    LaunchedEffect(selectedSeason) {
        if (selectedSeason != -1) {
            onSeasonExpanded(selectedSeason + 1)
        }
    }
    
    // Handle back button to collapse episode list instead of navigating away
    BackHandler(enabled = selectedSeason >= 0) {
        selectedSeason = -1
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600, delayMillis = 300))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Seasons",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "$numberOfSeasons seasons · $totalEpisodes episodes",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }

            Spacer(Modifier.height(12.dp))

            // Season cards - horizontal scroll
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(episodesPerSeason.take(numberOfSeasons)) { index, episodes ->
                    val seasonNumber = index + 1
                    val watchedCount = watchedEpisodes[seasonNumber]?.size ?: 0
                    
                    SeasonCardWithProgress(
                        seasonNumber = seasonNumber,
                        episodeCount = episodes,
                        watchedCount = watchedCount,
                        isSelected = selectedSeason == index,
                        onClick = { 
                            selectedSeason = if (selectedSeason == index) -1 else index
                        }
                    )
                }
            }
            
            // Episode list expansion
            AnimatedVisibility(
                visible = selectedSeason >= 0 && selectedSeason < episodesPerSeason.size,
                enter = expandVertically(tween(400)) + fadeIn(tween(400)),
                exit = shrinkVertically(tween(400)) + fadeOut(tween(400))
            ) {
                if (selectedSeason >= 0 && selectedSeason < episodesPerSeason.size) {
                    val seasonNumber = selectedSeason + 1
                    val episodeCount = episodesPerSeason[selectedSeason]
                    val watchedEpisodesList = watchedEpisodes[seasonNumber] ?: emptyList()
                    val episodeNames = seasonEpisodeNames[seasonNumber] ?: emptyMap()
                    
                    com.example.moviepostermanagementapp.ui.components.EpisodeListSection(
                        seasonNumber = seasonNumber,
                        episodeCount = episodeCount,
                        watchedEpisodes = watchedEpisodesList,
                        episodeNames = episodeNames,
                        onEpisodeClick = { episodeNumber ->
                            onEpisodeClick(seasonNumber, episodeNumber)
                        },
                        onMarkAllClick = {
                            onMarkAllClick(seasonNumber, episodeCount)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonCardWithProgress(
    seasonNumber: Int,
    episodeCount: Int,
    watchedCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) PurpleAccent else CardDark,
        animationSpec = tween(300),
        label = "seasonBgColor"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.Gray,
        animationSpec = tween(300),
        label = "seasonTextColor"
    )
    
    val progress = if (episodeCount > 0) watchedCount.toFloat() / episodeCount else 0f
    val isFullyWatched = watchedCount == episodeCount && episodeCount > 0

    Surface(
        modifier = Modifier
            .width(80.dp)
            .height(100.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        shadowElevation = if (isSelected) 8.dp else 0.dp,
        border = if (!isSelected) {
            androidx.compose.foundation.BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f))
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "SEASON",
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.7f),
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = String.format(Locale.US, "%02d", seasonNumber),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )

            Spacer(Modifier.height(4.dp))

            // Progress indicator with episode count
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) Color.Black.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isFullyWatched) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = Color(0xFF4CAF50)
                        )
                    } else if (watchedCount > 0) {
                        // Progress circle
                        Box(
                            modifier = Modifier.size(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.size(12.dp),
                                color = PurpleAccent,
                                strokeWidth = 2.dp,
                                trackColor = Color.Gray.copy(alpha = 0.3f)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = textColor.copy(alpha = 0.8f)
                        )
                    }
                    
                    // Only show text for non-fully-watched seasons
                    if (!isFullyWatched) {
                        Text(
                            text = if (watchedCount > 0) "$watchedCount/$episodeCount" else "$episodeCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonCard(
    seasonNumber: Int,
    episodeCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) PurpleAccent else CardDark,
        animationSpec = tween(300),
        label = "seasonBgColor"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.Gray,
        animationSpec = tween(300),
        label = "seasonTextColor"
    )

    Surface(
        modifier = Modifier
            .width(80.dp)
            .height(100.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        shadowElevation = if (isSelected) 8.dp else 0.dp,
        border = if (!isSelected) {
            androidx.compose.foundation.BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f))
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "SEASON",
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.7f),
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = String.format(Locale.US, "%02d", seasonNumber),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )

            Spacer(Modifier.height(4.dp))

            // Play button with episode count
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) Color.Black.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = textColor.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "$episodeCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditsSectionRedesigned(
    director: String?,
    cast: List<String>,
    isSeriesCreator: Boolean,
    visible: Boolean
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600, delayMillis = 400))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Director/Creator
            if (!director.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isSeriesCreator) "Creator" else "Director",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.width(80.dp)
                    )
                    Text(
                        text = director,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }

            // Cast
            if (cast.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Cast",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.width(80.dp)
                    )
                    Text(
                        text = cast.take(4).joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}


@Composable
private fun WatchlistStatusSection(
    status: ContentStatus,
    dateWatched: Long?,
    contentType: ContentType,
    seasonWatchDates: Map<Int, Long>,
    episodesPerSeason: List<Int>,
    numberOfSeasons: Int?,
    onToggle: () -> Unit,
    onSeasonDateEdit: (Int, Long) -> Unit,
    visible: Boolean
) {
    val isWatched = status == ContentStatus.WATCHED
    val isSeries = contentType == ContentType.SERIES
    val hasSeasonDates = seasonWatchDates.isNotEmpty()

    // Format watched date if available
    val watchedDateText = if (isWatched && dateWatched != null) {
        if (dateWatched == 1L) {
            "2024-2025"
        } else {
            val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            dateFormat.format(java.util.Date(dateWatched))
        }
    } else {
        null
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600, delayMillis = 500))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Main status card - HIDE for TV shows (auto-calculated from seasons)
            if (!isSeries) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isWatched) Color(0xFF4CAF50).copy(alpha = 0.1f) else PurpleAccent.copy(alpha = 0.1f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isWatched) Color(0xFF4CAF50).copy(alpha = 0.2f) else PurpleAccent.copy(alpha = 0.2f)
                    ),
                    onClick = onToggle
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Icon container
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isWatched) Color(0xFF4CAF50) else PurpleAccent,
                            shadowElevation = 4.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isWatched) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(16.dp))

                        Column {
                            Text(
                                text = if (isWatched) "Watched" else "Watchlist",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "On your list",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }

                        if (isWatched && watchedDateText != null) {
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(
                                color = Color(0xFF4CAF50).copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = watchedDateText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF4CAF50),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
            
            // Per-season dates for TV shows - READ ONLY (edit in Edit page)
            if (isSeries && hasSeasonDates) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = CardDark,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray.copy(alpha = 0.1f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Season Completion Dates",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.Gray,
                            letterSpacing = 1.sp
                        )
                        
                        Spacer(Modifier.height(4.dp))
                        
                        // List each completed season - READ ONLY
                        seasonWatchDates.entries.sortedBy { it.key }.forEach { (season, timestamp) ->
                            val dateText = if (timestamp == 1L) {
                                "2024-2025"
                            } else {
                                val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                                dateFormat.format(java.util.Date(timestamp))
                            }
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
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
                                        tint = Color(0xFF4CAF50),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Season $season",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = dateText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Medium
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
private fun PersonalNotesSectionRedesigned(
    notes: String?,
    onClick: () -> Unit,
    visible: Boolean
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600, delayMillis = 600))
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp),
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray.copy(alpha = 0.1f)),
            onClick = onClick
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Purple accent bar
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(16.dp)
                            .background(
                                color = PurpleAccent,
                                shape = RoundedCornerShape(2.dp)
                            )
                    )

                    Spacer(Modifier.width(12.dp))

                    Text(
                        text = "Personal Notes",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }

                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "Open notes",
                    tint = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun PlayButtonSection(
    contentItem: ContentItem,
    visible: Boolean,
    onPlayClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600, delayMillis = 150)) +
                slideInVertically(
                    initialOffsetY = { 30 },
                    animationSpec = tween(600, delayMillis = 150)
                )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp)
        ) {
            // Show resume indicator if there's a saved playback position
            val hasResumePosition = contentItem.lastPlaybackPosition > 0
            val runtimeMinutes = contentItem.runtime ?: 0
            val resumeMinutes = (contentItem.lastPlaybackPosition / 1000 / 60).toInt()
            val progress = if (runtimeMinutes > 0) {
                (contentItem.lastPlaybackPosition / 1000 / 60).toFloat() / runtimeMinutes.toFloat()
            } else {
                0f
            }
            
            if (hasResumePosition && runtimeMinutes > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = PurpleAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Resume from ${resumeMinutes}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = PurpleAccent.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                }
                
                // Progress indicator
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = PurpleAccent,
                    trackColor = Color.Gray.copy(alpha = 0.2f)
                )
                
                Spacer(Modifier.height(12.dp))
            }
            
            // Premium Play Button with gradient and glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                // Glow effect behind button (simulated with offset shadow)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .graphicsLayer {
                            alpha = 0.5f
                        }
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    PurpleAccent.copy(alpha = 0.6f),
                                    Color(0xFF9B6DD3).copy(alpha = 0.5f)
                                )
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                )
                
                // Main button
                Surface(
                    onClick = onPlayClick,
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = PurpleAccent.copy(alpha = 0.3f),
                            spotColor = PurpleAccent.copy(alpha = 0.4f)
                        ),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        PurpleAccent,
                                        Color(0xFF8B6CD3),
                                        Color(0xFF9B7CF7)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Play icon with filled circle background
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(
                                        color = Color.White.copy(alpha = 0.2f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = if (hasResumePosition) "Resume" else "Play",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesEditContent(
    initialNotes: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var notes by remember { mutableStateOf(initialNotes) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp)
            .navigationBarsPadding()
    ) {
        Text(
            text = "Personal Notes",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = {
                Text(
                    "Add your thoughts about this content...",
                    color = Color.Gray
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = PurpleAccent,
                unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f),
                cursorColor = PurpleAccent,
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = { onSave(notes) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent)
        ) {
            Text(
                text = "Save Notes",
                modifier = Modifier.padding(vertical = 8.dp),
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun FullScreenImageViewerRedesigned(
    imagePath: String,
    title: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        if (scale > 1f) {
            val maxOffset = (scale - 1f) * 500f
            offsetX = (offsetX + panChange.x).coerceIn(-maxOffset, maxOffset)
            offsetY = (offsetY + panChange.y).coerceIn(-maxOffset, maxOffset)
        } else {
            offsetX = 0f
            offsetY = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (scale <= 1.1f) {
                    onDismiss()
                } else {
                    scale = 1f
                    offsetX = 0f
                    offsetY = 0f
                }
            }
            .transformable(state = transformableState),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imagePath,
            contentDescription = title,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                ),
            contentScale = ContentScale.Fit
        )

        // Zoom indicator
        if (scale > 1f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.6f)
            ) {
                Text(
                    text = "${(scale * 100).toInt()}%",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Close button
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
                .size(40.dp)
                .background(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = CircleShape
                )
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White
            )
        }
    }
}
