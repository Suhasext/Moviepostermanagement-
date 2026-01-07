package com.example.moviepostermanagementapp.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Circle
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
import androidx.compose.ui.unit.sp

// Colors matching the app aesthetic
private val PurpleAccent = Color(0xFF6C5DD3)
private val CardDark = Color(0xFF1F2133)
private val GreenAccent = Color(0xFF4CAF50)

@Composable
fun EpisodeListSection(
    seasonNumber: Int,
    episodeCount: Int,
    watchedEpisodes: List<Int>,
    episodeNames: Map<Int, String> = emptyMap(), // Episode number -> name
    onEpisodeClick: (Int) -> Unit,
    onMarkAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val watchedCount = watchedEpisodes.size
    val progress = if (episodeCount > 0) watchedCount.toFloat() / episodeCount else 0f
    
    // Pre-compute watched set for O(1) lookups
    val watchedSet = remember(watchedEpisodes) { watchedEpisodes.toSet() }
    
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp)
    ) {
        // Header with progress
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Season $seasonNumber Episodes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "$watchedCount of $episodeCount watched",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            
            // Mark All Button
            Surface(
                onClick = onMarkAllClick,
                shape = RoundedCornerShape(12.dp),
                color = PurpleAccent.copy(alpha = 0.15f),
                modifier = Modifier.height(36.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = PurpleAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Mark All",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PurpleAccent
                    )
                }
            }
        }
        
        // Progress bar
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = PurpleAccent,
            trackColor = Color.Gray.copy(alpha = 0.2f)
        )
        
        Spacer(Modifier.height(16.dp))
        
        // Episode list - Using LazyColumn with height constraint for smooth scrolling
        // Height is limited to show ~5 episodes at a time for better UX
        val episodes = remember(episodeCount) { (1..episodeCount).toList() }
        
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp), // Limit height to prevent infinite scrolling issues
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = episodes,
                key = { it } // Use episode number as key for efficient updates
            ) { episodeNumber ->
                val isWatched = watchedSet.contains(episodeNumber)
                val isNextUp = !isWatched && (episodeNumber == 1 || watchedSet.contains(episodeNumber - 1))
                
                EpisodeCard(
                    episodeNumber = episodeNumber,
                    episodeName = episodeNames[episodeNumber],
                    isWatched = isWatched,
                    isNextUp = isNextUp,
                    onClick = { onEpisodeClick(episodeNumber) }
                )
            }
        }
    }
}

@Composable
private fun EpisodeCard(
    episodeNumber: Int,
    episodeName: String? = null,
    isWatched: Boolean,
    isNextUp: Boolean,
    onClick: () -> Unit
) {
    // Direct color computation without animation for smooth scrolling
    val backgroundColor = when {
        isWatched -> GreenAccent.copy(alpha = 0.1f)
        isNextUp -> PurpleAccent.copy(alpha = 0.15f)
        else -> CardDark
    }
    
    val borderColor = when {
        isWatched -> GreenAccent.copy(alpha = 0.3f)
        isNextUp -> PurpleAccent.copy(alpha = 0.4f)
        else -> Color.Gray.copy(alpha = 0.15f)
    }
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        onClick = onClick,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        shadowElevation = if (isNextUp) 4.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Episode number and identifier
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Status icon
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                isWatched -> GreenAccent.copy(alpha = 0.2f)
                                isNextUp -> PurpleAccent.copy(alpha = 0.2f)
                                else -> Color.Gray.copy(alpha = 0.1f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isWatched) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Watched",
                            tint = GreenAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    } else if (isNextUp) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Next up",
                            tint = PurpleAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Circle,
                            contentDescription = "Unwatched",
                            tint = Color.Gray.copy(alpha = 0.4f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                
                // Episode info
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "E${String.format("%02d", episodeNumber)}${if (episodeName != null) " • $episodeName" else ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isNextUp) FontWeight.Bold else FontWeight.Medium,
                        color = if (isNextUp) PurpleAccent else Color.White,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    if (isNextUp) {
                        Text(
                            text = "Next up",
                            style = MaterialTheme.typography.labelSmall,
                            color = PurpleAccent.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    } else if (isWatched) {
                        Text(
                            text = "Watched",
                            style = MaterialTheme.typography.labelSmall,
                            color = GreenAccent.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
            
            // Watch status indicator - simplified without animation for performance
            if (isWatched) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Watched",
                    tint = GreenAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

