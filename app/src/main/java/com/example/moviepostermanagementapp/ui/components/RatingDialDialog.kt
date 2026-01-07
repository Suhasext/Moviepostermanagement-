package com.example.moviepostermanagementapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.moviepostermanagementapp.ui.theme.*
import kotlin.math.*

@Composable
fun RatingDialDialog(
    currentScore: Float = 0f,
    maxScore: Float = 100f,
    isDecimal: Boolean = false,
    accentColor: Color = PrimaryPurple,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        // Modern glass-like card container
        Box(
            modifier = Modifier
                .width(320.dp)
                .background(CardBackground, RoundedCornerShape(24.dp))
                .border(1.dp, BorderColor, RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "RATE CONTENT",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(32.dp))

                var score by remember { mutableStateOf(currentScore.coerceIn(0f, maxScore)) }

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
                    // Circular dial using Canvas
                    Canvas(modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            val updateScore = { touch: Offset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val angle = atan2(touch.y - center.y, touch.x - center.x)
                                // Convert angle so that -PI/2 (Top) is 0, increasing clockwise
                                var adjusted = angle + (PI.toFloat() / 2f)
                                if (adjusted < 0) adjusted += (2 * PI.toFloat())
                                val normalized = adjusted / (2 * PI.toFloat())

                                val rawVal = (normalized * maxScore).coerceIn(0f, maxScore)
                                score = if (isDecimal) {
                                    (rawVal * 10).roundToInt() / 10f
                                } else {
                                    rawVal.roundToInt().toFloat()
                                }
                            }

                            detectTapGestures(
                                onTap = { offset -> updateScore(offset) }
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                val touch = change.position
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val angle = atan2(touch.y - center.y, touch.x - center.x)
                                
                                // Convert angle so that -PI/2 (Top) is 0, increasing clockwise
                                var adjusted = angle + (PI.toFloat() / 2f)
                                if (adjusted < 0) adjusted += (2 * PI.toFloat())
                                val normalized = adjusted / (2 * PI.toFloat())
                                val rawVal = (normalized * maxScore).coerceIn(0f, maxScore)

                                // Anti-wrap logic: prevent jumping from 100 -> 0 or 0 -> 100
                                val threshold = maxScore * 0.25f // 25% threshold
                                
                                if (score > (maxScore - threshold) && rawVal < threshold) {
                                    score = maxScore
                                } else if (score < threshold && rawVal > (maxScore - threshold)) {
                                    score = 0f
                                } else {
                                    score = if (isDecimal) {
                                        (rawVal * 10).roundToInt() / 10f
                                    } else {
                                        rawVal.roundToInt().toFloat()
                                    }
                                }
                                change.consume()
                            }
                        }) {
                        val stroke = 24f
                        val radius = size.minDimension / 2f
                        val center = this.center
                        
                        // 1. Tick marks background
                        val tickCount = 40
                        val tickLength = 10f
                        for (i in 0 until tickCount) {
                            val angle = (i.toFloat() / tickCount) * 2 * PI
                            val startX = center.x + cos(angle) * (radius - stroke - 15f)
                            val startY = center.y + sin(angle) * (radius - stroke - 15f)
                            val endX = center.x + cos(angle) * (radius - stroke - 15f - tickLength)
                            val endY = center.y + sin(angle) * (radius - stroke - 15f - tickLength)
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.2f),
                                start = Offset(startX.toFloat(), startY.toFloat()),
                                end = Offset(endX.toFloat(), endY.toFloat()),
                                strokeWidth = 2f,
                                cap = StrokeCap.Round
                            )
                        }

                        // 2. Background track
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.3f),
                            radius = radius - stroke / 2,
                            style = Stroke(width = stroke)
                        )

                        // 3. Foreground progress (Gradient)
                        val sweep = (score / maxScore) * 360f
                        
                        // We rotate the canvas to start from top (-90 deg)
                        // But since sweepGradient starts from 3 o'clock (0 deg), we need to adjust
                        // Actually easier to just drawArc with a brush
                        
                        val gradientBrush = Brush.sweepGradient(
                            colors = listOf(accentColor, accentColor.copy(alpha = 0.7f), accentColor),
                            center = center
                        )

                        // Draw background glow for progress
                        drawArc(
                            brush = gradientBrush,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = stroke + 4f, cap = StrokeCap.Round),
                            alpha = 0.3f
                        )

                        // Draw main progress
                        drawArc(
                            brush = gradientBrush,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )

                        // 4. Handle (Thumb)
                        val angleRad = Math.toRadians((sweep - 90.0)).toFloat()
                        val handleRadius = radius - stroke / 2
                        val handleX = center.x + cos(angleRad) * handleRadius
                        val handleY = center.y + sin(angleRad) * handleRadius

                        // Handle glow
                        drawCircle(
                            color = TextPrimary.copy(alpha = 0.5f),
                            radius = 16f,
                            center = Offset(handleX, handleY)
                        )
                        // Handle core
                        drawCircle(
                            color = TextPrimary,
                            radius = 8f,
                            center = Offset(handleX, handleY)
                        )
                    }

                    // Score Display in Center
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isDecimal) "%.1f".format(score) else score.toInt().toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    Button(
                        onClick = { onConfirm(score) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save", color = TextPrimary)
                    }
                }
            }
        }
    }
}
