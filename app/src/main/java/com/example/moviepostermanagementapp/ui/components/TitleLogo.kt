package com.example.moviepostermanagementapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.moviepostermanagementapp.ui.theme.TextPrimary

/**
 * Displays a movie/TV show title as either:
 * 1. An official logo image from TMDB (if available)
 * 2. A stylized text fallback (if no logo)
 */
@Composable
fun TitleLogo(
    title: String,
    logoUrl: String?,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 80.dp,
    fallbackFontSize: TextUnit = 28.sp,
    fallbackColor: Color = TextPrimary
) {
    if (logoUrl != null) {
        // Display the actual logo image
        SubcomposeAsyncImage(
            model = logoUrl,
            contentDescription = title,
            modifier = modifier
                .heightIn(max = maxHeight)
                .fillMaxWidth(),
            contentScale = ContentScale.Fit,
            loading = {
                // Show styled text while loading
                StyledTitleText(
                    title = title,
                    fontSize = fallbackFontSize,
                    color = fallbackColor
                )
            },
            error = {
                // Show styled text if logo fails to load
                StyledTitleText(
                    title = title,
                    fontSize = fallbackFontSize,
                    color = fallbackColor
                )
            }
        )
    } else {
        // No logo available, show styled text
        StyledTitleText(
            title = title,
            fontSize = fallbackFontSize,
            color = fallbackColor,
            modifier = modifier
        )
    }
}

/**
 * Stylized text fallback for when logo is not available
 * Creates a cinematic look with shadows and bold typography
 */
@Composable
fun StyledTitleText(
    title: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 28.sp,
    color: Color = TextPrimary,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        text = title,
        modifier = modifier,
        style = TextStyle(
            fontWeight = FontWeight.Black,
            fontSize = fontSize,
            letterSpacing = 1.sp,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.8f),
                offset = Offset(2f, 4f),
                blurRadius = 6f
            )
        ),
        color = color,
        textAlign = textAlign
    )
}

/**
 * Compact version of TitleLogo for smaller spaces
 */
@Composable
fun TitleLogoCompact(
    title: String,
    logoUrl: String?,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 48.dp
) {
    TitleLogo(
        title = title,
        logoUrl = logoUrl,
        modifier = modifier,
        maxHeight = maxHeight,
        fallbackFontSize = 20.sp
    )
}

