package com.example.moviepostermanagementapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Tv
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
import com.example.moviepostermanagementapp.ui.theme.*

/**
 * Compact filter drawer that slides in from the right
 * Now triggered from 3-dot menu instead of floating button
 * Shows content type filters (All, Movies, TV Shows) in a vertical pill layout
 */
@Composable
fun FilterDrawer(
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    selectedContentType: ContentTypeTab,
    onContentTypeSelected: (ContentTypeTab) -> Unit,
    selectedSortOption: SortOption,
    onSortOptionSelected: (SortOption) -> Unit,
    showContentTypeFilter: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Backdrop scrim - tap to close
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(animationSpec = tween(250)),
            exit = fadeOut(animationSpec = tween(250))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(
                        onClick = { onExpandedChange(false) },
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    )
            )
        }

        // Filter drawer - positioned at bottom-right
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 72.dp, end = 12.dp), // Above nav bar
            contentAlignment = Alignment.BottomEnd
        ) {
            // Expanded State: Compact pill drawer - ALWAYS VISIBLE WHEN EXPANDED
            AnimatedVisibility(
                visible = isExpanded,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(250)
                )
            ) {
                var showSortMenu by remember { mutableStateOf(false) }
                
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = CardBackground.copy(alpha = 0.98f),
                    shadowElevation = 12.dp,
                    modifier = Modifier.width(70.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        BackgroundDark.copy(alpha = 0.95f),
                                        BackgroundDark
                                    )
                                )
                            )
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showContentTypeFilter) {
                            PillFilterButton(
                                icon = Icons.AutoMirrored.Filled.List,
                                isSelected = selectedContentType == ContentTypeTab.All,
                                onClick = { 
                                    onContentTypeSelected(ContentTypeTab.All)
                                    onExpandedChange(false)
                                }
                            )

                            PillFilterButton(
                                icon = Icons.Filled.Movie,
                                isSelected = selectedContentType == ContentTypeTab.Movies,
                                onClick = { 
                                    onContentTypeSelected(ContentTypeTab.Movies)
                                    onExpandedChange(false)
                                }
                            )

                            PillFilterButton(
                                icon = Icons.Filled.Tv,
                                isSelected = selectedContentType == ContentTypeTab.Shows,
                                onClick = { 
                                    onContentTypeSelected(ContentTypeTab.Shows)
                                    onExpandedChange(false)
                                }
                            )

                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(1.dp)
                                    .background(TextSecondary.copy(alpha = 0.15f))
                                    .padding(vertical = 4.dp)
                            )
                        }

                        // Sort button
                        Box {
                            PillFilterButton(
                                icon = Icons.AutoMirrored.Filled.Sort,
                                isSelected = false,
                                onClick = { showSortMenu = true }
                            )

                            // Sort dropdown menu
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = CardBackground,
                                modifier = Modifier.width(180.dp)
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                option.displayName,
                                                color = if (option == selectedSortOption) PrimaryPurple else TextPrimary,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 13.sp
                                            )
                                        },
                                        onClick = {
                                            onSortOptionSelected(option)
                                            showSortMenu = false
                                            onExpandedChange(false)
                                        },
                                        leadingIcon = {
                                            if (option == selectedSortOption) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = PrimaryPurple,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        },
                                        modifier = Modifier.height(40.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillFilterButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            PrimaryPurple.copy(alpha = 0.9f) // Purple pill like your image
        } else {
            Color.Transparent
        },
        modifier = Modifier.size(54.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isSelected) {
                        Brush.linearGradient(
                            colors = listOf(
                                PrimaryPurple,
                                PrimaryPurple.copy(alpha = 0.85f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.Transparent)
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else TextSecondary,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

// Data classes for filters
enum class ContentTypeTab {
    Movies, Shows, All
}

enum class SortOption(val displayName: String) {
    DateAdded("Date Added"),
    Title("Title A-Z"),
    TitleDesc("Title Z-A"),
    Year("Year (Newest)"),
    YearAsc("Year (Oldest)"),
    Rating("Rating (High)")
}
