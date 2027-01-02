package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LyricsParser
import kotlin.math.abs
import kotlin.math.sin

/**
 * Interactive 44-bar sound-waveform scrubber with deterministic per-track bars,
 * smooth drag/tap seeking, glowing playhead line, and tabular timestamps.
 */
@Composable
fun WaveformScrubber(
    trackId: String,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    activeColor: Color,
    secondaryAccent: Color,
    inactiveColor: Color,
    textColor: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeDuration = durationMs.coerceAtLeast(1000L)
    val liveProgress = (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(liveProgress) }
    val displayFraction = if (dragging) dragFraction else liveProgress

    val barScaleY by animateFloatAsState(
        targetValue = if (dragging) 1.18f else if (isPlaying) 1.0f else 0.88f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "wave_scale",
    )

    val bars = remember(trackId) {
        val seed = trackId.hashCode()
        List(44) { idx ->
            val a = sin((idx * 0.42f) + (seed % 17) * 0.37f)
            val b = sin((idx * 0.91f) - (seed % 11) * 0.51f)
            val env = 1f - abs((idx - 21.5f) / 25f) * 0.38f
            ((0.30f + abs(a) * 0.45f + abs(b) * 0.25f) * env).coerceIn(0.18f, 0.98f)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeek((frac * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            dragFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSeek((dragFraction * safeDuration).toLong())
                            dragging = false
                        },
                        onDragCancel = { dragging = false },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = bars.size
                val slotW = size.width / count
                val barW = (slotW * 0.54f).coerceAtLeast(2.4.dp.toPx())
                val midY = size.height / 2f
                val maxH = size.height * 0.80f * barScaleY
                val playX = size.width * displayFraction

                for (i in 0 until count) {
                    val x = i * slotW + (slotW - barW) / 2f
                    val centerFrac = (i + 0.5f) / count
                    val isPlayed = centerFrac <= displayFraction
                    val barH = (maxH * bars[i]).coerceAtLeast(4.dp.toPx())
                    val color = if (isPlayed) {
                        Brush.verticalGradient(listOf(activeColor, secondaryAccent))
                    } else {
                        Brush.verticalGradient(listOf(inactiveColor, inactiveColor.copy(alpha = 0.72f)))
                    }
                    drawRoundRect(
                        brush = color,
                        topLeft = Offset(x, midY - barH / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }

                // Crisp vertical glowing playhead needle
                drawLine(
                    color = activeColor,
                    start = Offset(playX, midY - size.height * 0.44f),
                    end = Offset(playX, midY + size.height * 0.44f),
                    strokeWidth = if (dragging) 3.dp.toPx() else 2.dp.toPx(),
                )
                drawCircle(
                    color = Color.White,
                    radius = if (dragging) 5.dp.toPx() else 3.5.dp.toPx(),
                    center = Offset(playX, midY - size.height * 0.44f),
                )
                drawCircle(
                    color = activeColor,
                    radius = if (dragging) 3.dp.toPx() else 2.dp.toPx(),
                    center = Offset(playX, midY - size.height * 0.44f),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = LyricsParser.formatDuration((displayFraction * safeDuration).toLong()),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (dragging) FontWeight.Bold else FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = if (dragging) activeColor else textColor,
            )
            Text(
                text = LyricsParser.formatDuration(safeDuration),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = textColor,
            )
        }
    }
}
