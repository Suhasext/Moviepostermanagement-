package com.example.moviepostermanagementapp.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.moviepostermanagementapp.data.model.ContentItem
import com.example.moviepostermanagementapp.data.model.ContentStatus
import com.example.moviepostermanagementapp.data.model.ContentType
import com.example.moviepostermanagementapp.data.preferences.PosterSize
import com.example.moviepostermanagementapp.ui.theme.CardBackground
import com.example.moviepostermanagementapp.ui.theme.PrimaryPurple
import com.example.moviepostermanagementapp.ui.theme.SecondaryPink
import java.util.Locale

/**
 * Optimized content card with HERO TRANSITIONS support!
 * The poster image will smoothly morph from grid to detail screen when scopes are provided.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ContentItemCard(
    contentItem: ContentItem,
    onClick: () -> Unit,
    onStatusToggle: () -> Unit,
    posterSize: PosterSize = PosterSize.MEDIUM,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    ContentItemCardContent(
        contentId = contentItem.id,
        posterPath = contentItem.posterPath,
        title = contentItem.title,
        type = contentItem.type,
        status = contentItem.status,
        rating = contentItem.userRating ?: contentItem.imdbRating,
        posterSize = posterSize,
        onClick = onClick,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        modifier = modifier
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ContentItemCardContent(
    contentId: String,
    posterPath: String?,
    title: String,
    type: ContentType,
    status: ContentStatus,
    rating: Float?,
    posterSize: PosterSize,
    onClick: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier
) {
    // PERFORMANCE: Pre-calculate shared element modifier outside Card to avoid branching during composition
    val sharedElementModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                state = rememberSharedContentState(key = "poster-$contentId"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> tween(durationMillis = 400) }
            )
        }
    } else {
        Modifier
    }
    
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .then(sharedElementModifier),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), // Increased elevation for pop
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            val context = LocalContext.current

            if (posterPath != null) {
                val tmdbSize = when (posterSize) {
                    PosterSize.SMALL -> "w154"
                    PosterSize.MEDIUM -> "w154"
                    PosterSize.LARGE -> "w342"
                    PosterSize.EXTRA_LARGE -> "w500"
                }

                val imageUrl = remember(posterPath, posterSize) {
                    if (posterPath.contains("image.tmdb.org")) {
                        posterPath.replace(Regex("/p/w\\d+/"), "/p/$tmdbSize/")
                    } else {
                        posterPath
                    }
                }

                val imageSize = when (posterSize) {
                    PosterSize.SMALL -> 154
                    PosterSize.MEDIUM -> 154
                    PosterSize.LARGE -> 342
                    PosterSize.EXTRA_LARGE -> 500
                }

                val imageRequest = remember(imageUrl, imageSize) {
                    ImageRequest.Builder(context)
                        .data(imageUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .size(imageSize, (imageSize * 1.5).toInt())
                        .allowHardware(true)
                        .build()
                }

                AsyncImage(
                    model = imageRequest,
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(2f / 3f),
                    contentScale = ContentScale.Crop
                )

                // Improved gradient overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(80.dp) // Taller gradient for better visibility
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.8f)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(2f / 3f)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    PrimaryPurple.copy(alpha = 0.3f),
                                    SecondaryPink.copy(alpha = 0.3f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (type == ContentType.MOVIE) Icons.Default.Movie else Icons.Default.Tv,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp),
                            maxLines = 2
                        )
                    }
                }
            }

            // Rating Badge (Top Right)
            if (rating != null && rating > 0) {
                 Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = Color(0xFFF5C518) // Gold color
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f", rating),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Status Indicator (Top Left) if Watched
            if (status == ContentStatus.WATCHED) {
                 Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = CircleShape,
                    color = Color(0xFF4CAF50).copy(alpha = 0.9f) // Green
                ) {
                     Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Watched",
                        modifier = Modifier
                            .padding(4.dp)
                            .size(12.dp),
                        tint = Color.White
                    )
                }
            }

            TypeBadge(
                type = type,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            )
        }
    }
}


@Composable
private fun TypeBadge(
    type: ContentType,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (type == ContentType.MOVIE) Icons.Default.Movie else Icons.Default.Tv,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = if (type == ContentType.MOVIE) PrimaryPurple else SecondaryPink
            )
            Text(
                text = if (type == ContentType.MOVIE) "Movie" else "Series",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
