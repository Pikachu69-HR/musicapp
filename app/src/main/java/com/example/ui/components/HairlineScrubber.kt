package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LyricsParser
import com.example.ui.theme.Studio

/**
 * Exact hairline scrubber matching the reference screenshot:
 * tiny timestamps above the bar, ultra-thin soft blush rail, dusty-rose fill, zero bulky thumb.
 */
@Composable
fun HairlineScrubber(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color? = null,
    showTimestamps: Boolean = true,
) {
    val c = Studio.colors
    val lineAccent = activeColor ?: c.accent
    val safeDuration = durationMs.coerceAtLeast(1000L)
    val progress = (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    var widthPx by remember { mutableIntStateOf(1) }

    fun seekFromX(x: Float) {
        val norm = (x / widthPx.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
        onSeek((norm * safeDuration).toLong())
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showTimestamps) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = LyricsParser.formatDuration(positionMs),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = c.ink,
                )
                Text(
                    text = LyricsParser.formatDuration(safeDuration),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = c.inkSecondary,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .testTag("seek_slider")
                .onSizeChanged { widthPx = it.width }
                .pointerInput(safeDuration) {
                    detectTapGestures { offset -> seekFromX(offset.x) }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        seekFromX(change.position.x)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.8.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(c.divider),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceAtLeast(0.01f))
                    .height(2.0.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(lineAccent),
            )
        }
    }
}
