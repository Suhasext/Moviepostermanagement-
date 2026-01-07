package com.example.moviepostermanagementapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Dialog for selecting and playing TV show episodes
 * Shows seasons on the left, episodes on the right with play buttons
 */
@Composable
fun EpisodeSelectionDialog(
    showTitle: String,
    numberOfSeasons: Int,
    episodesPerSeason: List<Int>,
    episodeFiles: Map<String, String>,
    watchedEpisodes: Map<Int, List<Int>>,
    episodeNames: Map<Int, Map<Int, String>>,
    onEpisodeSelected: (seasonNumber: Int, episodeNumber: Int, filePath: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSeason by remember { mutableStateOf(1) }
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.85f),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1A1B2E).copy(alpha = 0.98f),
                shadowElevation = 24.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF6366F1),
                                        Color(0xFF8B5CF6)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = showTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "$numberOfSeasons Season${if (numberOfSeasons > 1) "s" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                    
                    // Content: Seasons on left, Episodes on right
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Season selector (left side)
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.3f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(numberOfSeasons) { seasonIndex ->
                                val seasonNumber = seasonIndex + 1
                                SeasonCard(
                                    seasonNumber = seasonNumber,
                                    isSelected = seasonNumber == selectedSeason,
                                    episodeCount = episodesPerSeason.getOrNull(seasonIndex) ?: 0,
                                    watchedCount = watchedEpisodes[seasonNumber]?.size ?: 0,
                                    onClick = { selectedSeason = seasonNumber }
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.width(16.dp))
                        
                        // Episode list (right side)
                        val episodeCount = episodesPerSeason.getOrNull(selectedSeason - 1) ?: 0
                        EpisodeList(
                            modifier = Modifier
                                .weight(0.7f)
                                .fillMaxHeight(),
                            seasonNumber = selectedSeason,
                            episodeCount = episodeCount,
                            episodeFiles = episodeFiles,
                            watchedEpisodes = watchedEpisodes[selectedSeason] ?: emptyList(),
                            episodeNames = episodeNames[selectedSeason] ?: emptyMap(),
                            onEpisodePlay = { episodeNumber, filePath ->
                                onEpisodeSelected(selectedSeason, episodeNumber, filePath)
                            }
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
    isSelected: Boolean,
    episodeCount: Int,
    watchedCount: Int,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF2A2B3E), Color(0xFF2A2B3E))
        )
    }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Color(0xFF818CF8) else Color(0xFF3F4156),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = "Season $seasonNumber",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$watchedCount/$episodeCount watched",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun EpisodeList(
    modifier: Modifier = Modifier,
    seasonNumber: Int,
    episodeCount: Int,
    episodeFiles: Map<String, String>,
    watchedEpisodes: List<Int>,
    episodeNames: Map<Int, String>,
    onEpisodePlay: (episodeNumber: Int, filePath: String) -> Unit
) {
    val listState = rememberLazyListState()
    
    LazyColumn(
        modifier = modifier,
        state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(episodeCount) { episodeIndex ->
            val episodeNumber = episodeIndex + 1
            val episodeKey = "S%02dE%02d".format(seasonNumber, episodeNumber)
            val filePath = episodeFiles[episodeKey]
            val isWatched = episodeNumber in watchedEpisodes
            val episodeName = episodeNames[episodeNumber] ?: "Episode $episodeNumber"
            
            EpisodeCard(
                episodeNumber = episodeNumber,
                episodeName = episodeName,
                filePath = filePath,
                isWatched = isWatched,
                onPlay = { filePath?.let { onEpisodePlay(episodeNumber, it) } }
            )
        }
    }
}

@Composable
private fun EpisodeCard(
    episodeNumber: Int,
    episodeName: String,
    filePath: String?,
    isWatched: Boolean,
    onPlay: () -> Unit
) {
    val isAvailable = filePath != null
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isAvailable) Color(0xFF2A2B3E) else Color(0xFF1F2029)
            )
            .border(
                width = 1.dp,
                color = if (isAvailable) Color(0xFF3F4156) else Color(0xFF2A2B3E),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Episode number badge
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            if (isWatched) Color(0xFF10B981) else Color(0xFF6366F1),
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isWatched) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Watched",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = episodeNumber.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(
                        text = episodeName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = if (isAvailable) Color.White else Color.White.copy(alpha = 0.4f)
                    )
                    if (!isAvailable) {
                        Text(
                            text = "File not linked",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEF4444).copy(alpha = 0.8f)
                        )
                    }
                }
            }
            
            // Play button
            if (isAvailable) {
                IconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))
                            ),
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play episode",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
