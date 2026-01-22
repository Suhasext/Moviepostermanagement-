package com.example.moviepostermanagementapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moviepostermanagementapp.data.model.ContentItem
import com.example.moviepostermanagementapp.ui.components.ContentItemCard
import com.example.moviepostermanagementapp.ui.components.FilterDrawer
import com.example.moviepostermanagementapp.ui.components.SegmentItem
import com.example.moviepostermanagementapp.ui.components.SegmentedControl
import com.example.moviepostermanagementapp.ui.theme.BackgroundDark
import com.example.moviepostermanagementapp.ui.theme.BackgroundSecondary
import com.example.moviepostermanagementapp.ui.theme.CardBackground
import com.example.moviepostermanagementapp.ui.theme.PrimaryPurple
import com.example.moviepostermanagementapp.ui.theme.SecondaryPink
import com.example.moviepostermanagementapp.ui.theme.TextPrimary
import com.example.moviepostermanagementapp.ui.theme.TextSecondary
import com.example.moviepostermanagementapp.ui.viewmodel.MainViewModel
import com.example.moviepostermanagementapp.data.preferences.PosterSize
import com.example.moviepostermanagementapp.data.preferences.SettingsDataStore
import com.example.moviepostermanagementapp.util.ObsidianHelper
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest

// Sort options enum
enum class SortOption(val displayName: String) {
    DateAdded("Date Added"),
    Title("Title A-Z"),
    TitleDesc("Title Z-A"),
    Year("Year (Newest)"),
    YearAsc("Year (Oldest)"),
    Rating("Rating (High)")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun MainScreen(
    onNavigateToContentDetail: (String) -> Unit,
    onNavigateToAddContent: () -> Unit,
    onNavigateToSearch: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    settingsDataStore: SettingsDataStore,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val shuffledItems = uiState.shuffledItems
    val watchlistMovies = uiState.watchlistMovies
    val watchlistShows = uiState.watchlistShows
    val watchedMovies = uiState.watchedMovies
    val watchedShows = uiState.watchedShows
    val isLoading = uiState.isLoading
    val completedMovies = uiState.completedMovies
    val completedShows = uiState.completedShows
    
    var selectedTab by remember { mutableStateOf(Screen.Home) }
    var selectedWatchlistTab by remember { mutableStateOf(ContentTypeTab.All) }
    var selectedWatchedTab by remember { mutableStateOf(ContentTypeTab.All) }

    val context = LocalContext.current

    // Get poster size from settings
    val posterSize by settingsDataStore.posterSize.collectAsStateWithLifecycle(initialValue = PosterSize.MEDIUM)

    // Get zoom enabled from settings
    val zoomEnabled by settingsDataStore.zoomEnabled.collectAsStateWithLifecycle(initialValue = true)
    
    // Get Obsidian vault name for opening notes
    val obsidianVaultName by settingsDataStore.obsidianVaultName.collectAsStateWithLifecycle(initialValue = null)
    
    // Get Obsidian note names
    val obsidianWatchedNoteName by settingsDataStore.obsidianWatchedNoteName.collectAsStateWithLifecycle(initialValue = "watched_content")
    val obsidianWatchlistNoteName by settingsDataStore.obsidianWatchlistNoteName.collectAsStateWithLifecycle(initialValue = "watchlist")
    val showWatchlistFilter by settingsDataStore.showWatchlistFilter.collectAsStateWithLifecycle(initialValue = true)

    // Zoom state: use settings as base, pinch to zoom still works
    var gridColumns by remember { mutableFloatStateOf(posterSize.columns.toFloat()) }

    // Update grid columns when poster size setting changes
    LaunchedEffect(posterSize) {
        gridColumns = posterSize.columns.toFloat()
    }

    // Sort state
    var showSortMenu by remember { mutableStateOf(false) }
    var currentSortOption by remember { mutableStateOf(SortOption.DateAdded) }
    
    // Filter drawer state
    var isFilterDrawerExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        if (selectedTab == Screen.Home) {
            viewModel.shuffleItems()
        }
    }

    BackHandler(enabled = selectedTab != Screen.Home) {
        selectedTab = Screen.Home
    }

    Scaffold(
        bottomBar = {
            AppBottomNavigation(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                onAddClick = onNavigateToAddContent,
                onSearchClick = onNavigateToSearch,
                onSettingsClick = onNavigateToSettings,
                onShowFilterDrawer = { isFilterDrawerExpanded = true },
                vaultName = obsidianVaultName,
                watchedNoteName = obsidianWatchedNoteName,
                watchlistNoteName = obsidianWatchlistNoteName
            )
        },
        floatingActionButton = {
            // Display-only watched content counter with cool trophy icon
            if (selectedTab == Screen.Home && (completedMovies + completedShows) > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardBackground.copy(alpha = 0.9f),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents, // Trophy icon for achievements
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${completedMovies + completedShows}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }
            }
        },
        containerColor = Color.Transparent,
        modifier = Modifier.background(
            brush = remember { 
                Brush.verticalGradient(
                    colors = listOf(BackgroundDark, BackgroundSecondary)
                )
            }
        )
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            SearchTopBar(
                title = when(selectedTab) {
                    Screen.Home -> "Discover"
                    Screen.Watchlist -> "Watchlist"
                    Screen.Watched -> "History"
                },
                onSearchClick = onNavigateToSearch
            )

            if (showWatchlistFilter && (selectedTab == Screen.Watchlist || selectedTab == Screen.Watched)) {
                val selectedContentType = if (selectedTab == Screen.Watchlist) selectedWatchlistTab else selectedWatchedTab
                SegmentedControl(
                    items = listOf(
                        SegmentItem(ContentTypeTab.All, "All", Icons.AutoMirrored.Filled.List),
                        SegmentItem(ContentTypeTab.Movies, "Movies", Icons.Default.Movie),
                        SegmentItem(ContentTypeTab.Shows, "TV Shows", Icons.Default.Tv)
                    ),
                    selectedValue = selectedContentType,
                    onValueChange = { newTab ->
                        if (selectedTab == Screen.Watchlist) {
                            selectedWatchlistTab = newTab
                        } else {
                            selectedWatchedTab = newTab
                        }
                    },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp)
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                // PERFORMANCE: Use derivedStateOf to prevent unnecessary recompositions
                // during scroll events. This ensures filtering/sorting only runs when
                // the actual data or sort option changes, not during scroll.
                val itemsToShow by remember(selectedTab, selectedWatchlistTab, selectedWatchedTab, currentSortOption, shuffledItems, watchlistMovies, watchlistShows, watchedMovies, watchedShows) {
                    derivedStateOf {
                        val baseItems = when (selectedTab) {
                            Screen.Home -> shuffledItems
                            Screen.Watchlist -> when (selectedWatchlistTab) {
                                ContentTypeTab.Movies -> watchlistMovies
                                ContentTypeTab.Shows -> watchlistShows
                                ContentTypeTab.All -> watchlistMovies + watchlistShows
                            }
                            Screen.Watched -> when (selectedWatchedTab) {
                                ContentTypeTab.Movies -> watchedMovies
                                ContentTypeTab.Shows -> watchedShows
                                ContentTypeTab.All -> watchedMovies + watchedShows
                            }
                        }
                        
                        // Apply sorting
                        when (currentSortOption) {
                            SortOption.DateAdded -> baseItems.sortedWith(compareByDescending<ContentItem> { it.dateAdded }.thenBy { it.title })
                            SortOption.Title -> baseItems.sortedBy { it.title.lowercase() }
                            SortOption.TitleDesc -> baseItems.sortedByDescending { it.title.lowercase() }
                            SortOption.Year -> baseItems.sortedWith(compareByDescending<ContentItem> { it.releaseYear ?: 0 }.thenBy { it.title })
                            SortOption.YearAsc -> baseItems.sortedWith(compareBy<ContentItem> { it.releaseYear ?: Int.MAX_VALUE }.thenBy { it.title })
                            SortOption.Rating -> baseItems.sortedWith(compareByDescending<ContentItem> { it.userRating ?: it.imdbRating ?: 0f }.thenBy { it.title })
                        }
                    }
                }
                
                // PERFORMANCE: Stable lambda references - remembered once to prevent recreation
                val onStatusToggleCallback = remember<(ContentItem) -> Unit> {
                    { contentItem -> viewModel.toggleContentStatus(contentItem) }
                }

                LaunchedEffect(itemsToShow, posterSize) {
                    if (itemsToShow.isEmpty()) return@LaunchedEffect

                    val imageLoader = context.imageLoader
                    val tmdbSize = when (posterSize) {
                        PosterSize.SMALL -> "w154"
                        PosterSize.MEDIUM -> "w185"
                        PosterSize.LARGE -> "w342"
                        PosterSize.EXTRA_LARGE -> "w500"
                    }
                    val imageSize = when (posterSize) {
                        PosterSize.SMALL -> 154
                        PosterSize.MEDIUM -> 185
                        PosterSize.LARGE -> 342
                        PosterSize.EXTRA_LARGE -> 500
                    }

                    itemsToShow.take(24).forEach { item ->
                        val posterPath = item.posterPath ?: return@forEach
                        val imageUrl = if (posterPath.contains("image.tmdb.org")) {
                            posterPath.replace(Regex("/p/w\\d+/"), "/p/$tmdbSize/")
                        } else {
                            posterPath
                        }

                        val request = ImageRequest.Builder(context)
                            .data(imageUrl)
                            .size(imageSize, (imageSize * 1.5f).toInt())
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .allowHardware(true)
                            .build()

                        imageLoader.enqueue(request)
                    }
                }

                when {
                    isLoading -> {
                        LoadingIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    itemsToShow.isEmpty() -> {
                        EmptyStateView(
                            screen = selectedTab,
                            watchlistTab = selectedWatchlistTab,
                            watchedTab = selectedWatchedTab,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        ContentStaggeredGrid(
                            contentItems = itemsToShow,
                            onContentClick = onNavigateToContentDetail,
                            onStatusToggle = onStatusToggleCallback,
                            posterSize = posterSize,
                            gridColumns = gridColumns.toInt().coerceIn(1, 4),
                            onZoom = { zoomDelta ->
                                gridColumns = (gridColumns - (zoomDelta - 1f) * 2f).coerceIn(1f, 4f)
                            },
                            zoomEnabled = zoomEnabled,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    }
                }
                
                // Filter Drawer - RENDERED LAST SO IT'S ON TOP
                if (selectedTab == Screen.Watchlist || selectedTab == Screen.Watched) {
                    val selectedContentType = if (selectedTab == Screen.Watchlist) selectedWatchlistTab else selectedWatchedTab
                    val onContentTypeSelected: (com.example.moviepostermanagementapp.ui.components.ContentTypeTab) -> Unit = { tab ->
                        val mappedTab = when (tab) {
                            com.example.moviepostermanagementapp.ui.components.ContentTypeTab.Movies -> ContentTypeTab.Movies
                            com.example.moviepostermanagementapp.ui.components.ContentTypeTab.Shows -> ContentTypeTab.Shows
                            com.example.moviepostermanagementapp.ui.components.ContentTypeTab.All -> ContentTypeTab.All
                        }
                        if (selectedTab == Screen.Watchlist) {
                            selectedWatchlistTab = mappedTab
                        } else {
                            selectedWatchedTab = mappedTab
                        }
                    }
                    
                    val mappedSelectedType = when (selectedContentType) {
                        ContentTypeTab.Movies -> com.example.moviepostermanagementapp.ui.components.ContentTypeTab.Movies
                        ContentTypeTab.Shows -> com.example.moviepostermanagementapp.ui.components.ContentTypeTab.Shows
                        ContentTypeTab.All -> com.example.moviepostermanagementapp.ui.components.ContentTypeTab.All
                    }
                    
                    val mappedSortOption = when (currentSortOption) {
                        SortOption.DateAdded -> com.example.moviepostermanagementapp.ui.components.SortOption.DateAdded
                        SortOption.Title -> com.example.moviepostermanagementapp.ui.components.SortOption.Title
                        SortOption.TitleDesc -> com.example.moviepostermanagementapp.ui.components.SortOption.TitleDesc
                        SortOption.Year -> com.example.moviepostermanagementapp.ui.components.SortOption.Year
                        SortOption.YearAsc -> com.example.moviepostermanagementapp.ui.components.SortOption.YearAsc
                        SortOption.Rating -> com.example.moviepostermanagementapp.ui.components.SortOption.Rating
                    }
                    
                    val onSortOptionSelected: (com.example.moviepostermanagementapp.ui.components.SortOption) -> Unit = { option ->
                        currentSortOption = when (option) {
                            com.example.moviepostermanagementapp.ui.components.SortOption.DateAdded -> SortOption.DateAdded
                            com.example.moviepostermanagementapp.ui.components.SortOption.Title -> SortOption.Title
                            com.example.moviepostermanagementapp.ui.components.SortOption.TitleDesc -> SortOption.TitleDesc
                            com.example.moviepostermanagementapp.ui.components.SortOption.Year -> SortOption.Year
                            com.example.moviepostermanagementapp.ui.components.SortOption.YearAsc -> SortOption.YearAsc
                            com.example.moviepostermanagementapp.ui.components.SortOption.Rating -> SortOption.Rating
                        }
                    }
                    
                    FilterDrawer(
                        isExpanded = isFilterDrawerExpanded,
                        onExpandedChange = { isFilterDrawerExpanded = it },
                        selectedContentType = mappedSelectedType,
                        onContentTypeSelected = onContentTypeSelected,
                        selectedSortOption = mappedSortOption,
                        onSortOptionSelected = onSortOptionSelected,
                        showContentTypeFilter = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun ContentTypeFilter(
    tabs: Array<ContentTypeTab>,
    selectedTab: ContentTypeTab,
    onTabSelected: (ContentTypeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { tab ->
            val isSelected = tab == selectedTab
            val icon = when (tab) {
                ContentTypeTab.Movies -> Icons.Default.Movie
                ContentTypeTab.Shows -> Icons.Default.Tv
                ContentTypeTab.All -> Icons.AutoMirrored.Filled.List
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTabSelected(tab) },
                color = if (isSelected) PrimaryPurple.copy(alpha = 0.2f) else CardBackground.copy(alpha = 0.5f),
                border = if (isSelected) BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.5f)) else null,
                contentColor = if (isSelected) PrimaryPurple else TextSecondary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when (tab) {
                            ContentTypeTab.Movies -> "Movies"
                            ContentTypeTab.Shows -> "Shows"
                            ContentTypeTab.All -> "All"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingIndicator(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { index ->
                var scale by remember { mutableFloatStateOf(1f) }
                val animatedScale by animateFloatAsState(
                    targetValue = scale,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "dotScale"
                )

                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(index * 200L)
                    while (true) {
                        scale = 1.4f
                        kotlinx.coroutines.delay(400)
                        scale = 1f
                        kotlinx.coroutines.delay(400)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .scale(animatedScale)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(PrimaryPurple, SecondaryPink)
                            ),
                            shape = CircleShape
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Loading...",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
fun SearchTopBar(
    title: String,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Surface(
            onClick = onSearchClick,
            shape = CircleShape,
            color = CardBackground.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, TextSecondary.copy(alpha = 0.1f))
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                modifier = Modifier.padding(10.dp).size(24.dp),
                tint = TextPrimary
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ContentStaggeredGrid(
    contentItems: List<ContentItem>,
    onContentClick: (String) -> Unit,
    onStatusToggle: (ContentItem) -> Unit,
    posterSize: PosterSize,
    gridColumns: Int = 3,
    onZoom: (Float) -> Unit = {},
    zoomEnabled: Boolean = true,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()

    val gestureModifier = if (zoomEnabled) {
        Modifier.pointerInput(zoomEnabled) {
            detectTransformGestures { _, _, zoom, _ ->
                onZoom(zoom)
            }
        }
    } else {
        Modifier
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(gridColumns),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            bottom = 16.dp,
            top = 0.dp // Top padding handled by SearchTopBar
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .then(gestureModifier),
        state = gridState
    ) {
        items(
            items = contentItems,
            key = { it.id },
            contentType = { "content_card" }
        ) { contentItem ->
            val itemClickCallback = remember(contentItem.id) { 
                { onContentClick(contentItem.id) }
            }
            // Use contentItem.id as the key for stability, capture contentItem in the lambda
            val statusToggleCallback = remember(contentItem.id) {
                { onStatusToggle(contentItem) }
            }
            
            ContentItemCard(
                contentItem = contentItem,
                onClick = itemClickCallback,
                onStatusToggle = statusToggleCallback,
                posterSize = posterSize,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope
                // PERFORMANCE: Removed Modifier.animateItem() - it causes expensive animations on every scroll frame
            )
        }
    }
}

@Composable
private fun AppBottomNavigation(
    selectedTab: Screen,
    onTabSelected: (Screen) -> Unit,
    onAddClick: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onShowFilterDrawer: () -> Unit,
    vaultName: String?,
    watchedNoteName: String,
    watchlistNoteName: String
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Glassmorphism bottom bar
    Surface(
        color = CardBackground.copy(alpha = 0.7f),
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        BackgroundDark.copy(alpha = 0.3f)
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Home
            NavItem(
                icon = Icons.Default.Home,
                label = "Home",
                isSelected = selectedTab == Screen.Home,
                onClick = { onTabSelected(Screen.Home) }
            )

            // Watchlist
            NavItem(
                icon = Icons.Default.BookmarkBorder,
                selectedIcon = Icons.Default.Bookmark,
                label = "Watchlist",
                isSelected = selectedTab == Screen.Watchlist,
                onClick = { onTabSelected(Screen.Watchlist) }
            )

            // Add Button (Center) - Premium gradient with glow
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                // Glow effect
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    PrimaryPurple.copy(alpha = 0.4f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
                
                // Main button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(PrimaryPurple, SecondaryPink)
                            )
                        )
                        .clickable { onAddClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add Content",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Watched
            NavItem(
                icon = Icons.Default.CheckCircleOutline,
                selectedIcon = Icons.Default.CheckCircle,
                label = "Watched",
                isSelected = selectedTab == Screen.Watched,
                onClick = { onTabSelected(Screen.Watched) }
            )

            // More Menu (Three dots)
            Box {
                NavItem(
                    icon = Icons.Default.MoreVert,
                    label = "More",
                    isSelected = false,
                    onClick = { showMoreMenu = true }
                )

                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    containerColor = CardBackground
                ) {
                    // Filter option - ONLY SHOW ON WATCHLIST/WATCHED SCREENS
                    if (selectedTab == Screen.Watchlist || selectedTab == Screen.Watched) {
                        DropdownMenuItem(
                            text = {
                                Text("Filter Content", color = TextPrimary)
                            },
                            onClick = {
                                showMoreMenu = false
                                onShowFilterDrawer()
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.FilterList,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                        
                        // Divider
                        androidx.compose.material3.HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = TextSecondary.copy(alpha = 0.2f)
                        )
                    }

                    // Search option
                    DropdownMenuItem(
                        text = {
                            Text("Search", color = TextPrimary)
                        },
                        onClick = {
                            showMoreMenu = false
                            onSearchClick()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )

                    // Settings option
                    DropdownMenuItem(
                        text = {
                            Text("Settings", color = TextPrimary)
                        },
                        onClick = {
                            showMoreMenu = false
                            onSettingsClick()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    
                    // Divider
                    androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = TextSecondary.copy(alpha = 0.2f)
                    )
                    
                    // Watched Content - opens Obsidian
                    DropdownMenuItem(
                        text = {
                            Text("Watched Content", color = TextPrimary)
                        },
                        onClick = {
                            showMoreMenu = false
                            if (!vaultName.isNullOrBlank()) {
                                val success = ObsidianHelper.openObsidianNote(
                                    context = context,
                                    vaultName = vaultName,
                                    noteName = watchedNoteName
                                )
                                if (!success) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Failed to open Obsidian",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Configure Obsidian vault in Settings",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    
                    // Watchlist - opens Obsidian watchlist note
                    DropdownMenuItem(
                        text = {
                            Text("Watchlist Notes", color = TextPrimary)
                        },
                        onClick = {
                            showMoreMenu = false
                            if (!vaultName.isNullOrBlank()) {
                                val success = ObsidianHelper.openObsidianWatchlistNote(
                                    context = context,
                                    vaultName = vaultName,
                                    noteName = watchlistNoteName
                                )
                                if (!success) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Failed to open Obsidian",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Configure Obsidian vault in Settings",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = SecondaryPink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val iconToShow = if (isSelected && selectedIcon != null) selectedIcon else icon
    val color = if (isSelected) PrimaryPurple else TextSecondary

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            // Glow effect for selected state
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    PrimaryPurple.copy(alpha = 0.3f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
            }
            
            Icon(
                iconToShow,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
        }
        
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun EmptyStateView(
    screen: Screen,
    watchlistTab: ContentTypeTab,
    watchedTab: ContentTypeTab,
    modifier: Modifier = Modifier
) {
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val (icon, text, subtext) = when {
        screen == Screen.Home -> Triple(Icons.Default.Movie, "Your Collection Awaits", "Start adding movies and shows to build your personal library")
        screen == Screen.Watchlist && watchlistTab == ContentTypeTab.Movies -> Triple(Icons.Default.Movie, "No Movies Queued", "Save movies you want to watch later")
        screen == Screen.Watchlist && watchlistTab == ContentTypeTab.Shows -> Triple(Icons.Default.Tv, "No Shows Queued", "Save TV shows you want to binge")
        screen == Screen.Watchlist && watchlistTab == ContentTypeTab.All -> Triple(Icons.AutoMirrored.Filled.List, "No Content Queued", "Save movies and shows you want to watch later")
        screen == Screen.Watched && watchedTab == ContentTypeTab.Movies -> Triple(Icons.Default.Movie, "No Movies Completed", "Mark movies as watched to track your progress")
        screen == Screen.Watched && watchedTab == ContentTypeTab.Shows -> Triple(Icons.Default.Tv, "No Shows Completed", "Mark shows as watched to see them here")
        screen == Screen.Watched && watchedTab == ContentTypeTab.All -> Triple(Icons.AutoMirrored.Filled.List, "No Content Completed", "Mark movies and shows as watched to track your progress")
        else -> Triple(Icons.AutoMirrored.Filled.List, "Nothing Here Yet", "Add some content to get started!")
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(500)) + scaleIn(
            initialScale = 0.8f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    ) {
        Column(
            modifier = modifier.padding(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                PrimaryPurple.copy(alpha = 0.2f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            color = PrimaryPurple.copy(alpha = 0.1f),
                            shape = CircleShape
                        )
                        .border(
                            width = 1.dp,
                            color = PrimaryPurple.copy(alpha = 0.3f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = PrimaryPurple
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = subtext,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

private enum class Screen {
    Home,
    Watchlist,
    Watched
}

private enum class ContentTypeTab {
    Movies,
    Shows,
    All
}
