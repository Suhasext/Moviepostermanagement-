package com.example.moviepostermanagementapp.ui.transitions

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.moviepostermanagementapp.R
import kotlinx.coroutines.delay

/**
 * State of the CineVault app transition
 */
enum class TransitionState {
    Splash,     // Logo is visible, doing the heartbeat
    Transitioning, // Logo is popping and grid is starting to reveal
    Home        // Grid is fully visible
}

/**
 * CineVault App Transition - Pinterest-style shared-scale transition
 * 
 * This composable manages the high-performance transition from splash to main content.
 * It implements:
 * - Heartbeat animation on the logo (scales from 1.0f to 1.08f)
 * - Pop animation when ready (logo scales to 4.0f and fades out)
 * - Simultaneous grid reveal (scales from 0.85f to 1.0f with fade in)
 * 
 * @param isDataReady Whether the app data is ready to show the main screen
 * @param splashDurationMs Minimum time to show splash (default 2000ms)
 * @param content The main app content to transition to
 */
@Composable
fun CineVaultAppTransition(
    isDataReady: Boolean,
    splashDurationMs: Long = 2000L,
    content: @Composable () -> Unit
) {
    // Directly render content, bypassing all animations
    if (isDataReady) {
        content()
    } else {
        // Optional: Show empty box or loading indicator while waiting for data, 
        // but since we want to skip "splash" logic, we ideally just want content as soon as ready.
        // If the caller expects a splash delay, we might ignore it or just wait for data.
        // Given "remove animation", we likely just want the content.
        // Use Box to fill size if needed
        Box(modifier = Modifier.fillMaxSize()) {
            // If data is not ready, we technically might show a static placeholder or nothing.
            // But to "remove transition", implies immediate jump to content when possible.
            // Let's assume we just show content if ready, or a black screen (minimal splash) if not.
        }
    }
    
    // Actually, to be safest and simplest:
    // If data is ready, show content. If not, show static splash or nothing.
    // But the user said "remove all animations".
    
    if (isDataReady) {
        content()
    } else {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
             Image(
                painter = painterResource(id = R.drawable.app_icon_new),
                contentDescription = "CineVault Logo",
                modifier = Modifier.size(108.dp)
            )
        }
    }
}

/**
 * Extension composable for staggered item animations in the grid
 * Now effectively a pass-through.
 */
@Composable
fun GridItemStaggeredEntry(
    index: Int,
    isVisible: Boolean,
    baseDelayMs: Int = 30,
    content: @Composable () -> Unit
) {
    // Render content immediately without animation
    content()
}
