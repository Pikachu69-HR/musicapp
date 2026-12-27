package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Track
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.Studio
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class ExploreMediaFilter(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    VIDEOS("Videos"),
}

/**
 * Curved-arc "Explore" list matching the right reference phone:
 * items sweep gracefully along a circular curve with rotation and opacity fade,
 * while the centered focused item expands into a sleek white floating pill card
 * with a circular disc cover on the left and a crisp "Play" pill button on the right.
 */
@Composable
fun ExploreArcScreen(
    tracks: List<Track>,
    currentTrackId: String?,
    onPlayTrack: (Track) -> Unit,
    onPlayVideo: (Track) -> Unit,
    onImportAudio: () -> Unit,
    onImportVideo: () -> Unit,
    onOpenUrlDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Studio.colors
    var filter by remember { mutableStateOf(ExploreMediaFilter.ALL) }
    var menuOpen by remember { mutableStateOf(false) }

    val filtered = remember(tracks, filter) {
        when (filter) {
            ExploreMediaFilter.ALL -> tracks
            ExploreMediaFilter.SONGS -> tracks.filter { !it.isVideo }
            ExploreMediaFilter.VIDEOS -> tracks.filter { it.isVideo }
        }
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 0)
    val scope = rememberCoroutineScope()
    val fling = rememberSnapFlingBehavior(lazyListState = listState)

    // Determine centered focused item cleanly using derivedStateOf (zero unnecessary recompositions!)
    val centerIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val vpCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - vpCenter) }
                ?.index ?: 0
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(c.bgTop.copy(alpha = 0.55f), Color(0xFFF6F7F9), Color(0xFFFFFFFF)),
                ),
            ),
    ) {
        // Explore Header + "..." import menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Explore",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
                color = Color(0xFF141518),
            )
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("explore_menu_button")) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Import options", tint = Color(0xFF141518))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Import Audio") }, onClick = { menuOpen = false; onImportAudio() })
                    DropdownMenuItem(text = { Text("Import Video") }, onClick = { menuOpen = false; onImportVideo() })
                    DropdownMenuItem(text = { Text("Stream URL") }, onClick = { menuOpen = false; onOpenUrlDialog() })
                }
            }
        }

        // Clean All / Songs / Videos filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExploreMediaFilter.entries.forEach { tab ->
                val selected = tab == filter
                val bg by animateColorAsState(
                    targetValue = if (selected) Color(0xFF16181C) else Color(0xFFECEFF3),
                    label = "filter_bg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) Color.White else Color(0xFF5D636E),
                    label = "filter_fg",
                )
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(bg)
                        .clickable { filter = tab }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                        color = fg,
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            // Friendly prompt for Videos tab when no local videos are imported yet
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFECEFF3)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = Color(0xFF16181C),
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (filter == ExploreMediaFilter.VIDEOS) "No videos imported yet" else "No tracks found",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF141518),
                )
                Text(
                    text = "Add MP4, WebM, or MKV videos from your phone to watch them smoothly inside MoodClay.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF7B818C),
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(Color(0xFF16181C))
                            .clickable(onClick = onImportVideo)
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Import Video", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            // Curved Arc Carousel List (exact right-phone geometry!)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val verticalPad = (maxHeight / 2f - 52.dp).coerceAtLeast(80.dp)

                LazyColumn(
                    state = listState,
                    flingBehavior = fling,
                    contentPadding = PaddingValues(top = verticalPad, bottom = verticalPad),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(filtered, key = { _, t -> t.id }) { idx, track ->
                        val isFocused = idx == centerIndex
                        ArcTrackRow(
                            track = track,
                            itemIndex = idx,
                            isFocused = isFocused,
                            isPlayingCurrent = track.id == currentTrackId,
                            listState = listState,
                            onTapRow = {
                                if (isFocused) {
                                    if (track.isVideo) onPlayVideo(track) else onPlayTrack(track)
                                } else {
                                    scope.launch { listState.animateScrollToItem(idx) }
                                }
                            },
                            onPlay = {
                                if (track.isVideo) onPlayVideo(track) else onPlayTrack(track)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcTrackRow(
    track: Track,
    itemIndex: Int,
    isFocused: Boolean,
    isPlayingCurrent: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onTapRow: () -> Unit,
    onPlay: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                val info = listState.layoutInfo
                val vpCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                val itemInfo = info.visibleItemsInfo.firstOrNull { it.index == itemIndex }
                val rawNorm = if (itemInfo != null && info.viewportSize.height > 0) {
                    ((itemInfo.offset + itemInfo.size / 2f) - vpCenter) / (info.viewportSize.height * 0.45f)
                } else {
                    0f
                }
                val norm = rawNorm.coerceIn(-1.5f, 1.5f)
                val absNorm = abs(norm)

                // Graceful circular arc: centered item hugs left, outer items curve outward to the right
                translationX = (absNorm * absNorm) * 140f
                rotationZ = norm * 17f
                transformOrigin = TransformOrigin(0.25f, 0.5f)

                val sc = (1.0f - absNorm * 0.14f).coerceIn(0.76f, 1.0f)
                scaleX = sc
                scaleY = sc
                alpha = (1.0f - absNorm * 0.56f).coerceIn(0.18f, 1.0f)
            }
            .clickable(onClick = onTapRow),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (isFocused) {
            // Elevated white floating capsule card for centered active item (exact reference!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(41.dp),
                        ambientColor = Color(0xFF7B8494).copy(alpha = 0.20f),
                        spotColor = Color(0xFF7B8494).copy(alpha = 0.22f),
                    )
                    .clip(RoundedCornerShape(41.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFF0F2F5), RoundedCornerShape(41.dp))
                    .padding(start = 6.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    TrackArtwork(
                        track = track,
                        modifier = Modifier.size(70.dp),
                        shape = CircleShape,
                    )
                    if (track.isVideo) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFF141518),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (track.isVideo) "Video · ${track.artist}" else track.artist,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = Color(0xFF7D838E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(alpha = 0.12f))
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isPlayingCurrent) Color(0xFF141518) else Color(0xFFF6F7F9))
                        .border(1.dp, Color(0xFFE6E9ED), RoundedCornerShape(18.dp))
                        .clickable(onClick = onPlay)
                        .padding(horizontal = 20.dp)
                        .testTag("explore_play_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (track.isVideo) "Watch" else "Play",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = if (isPlayingCurrent) Color.White else Color(0xFF141518),
                    )
                }
            }
        } else {
            // Unfocused clean floating circular disc + angled title & artist
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(start = 6.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    TrackArtwork(
                        track = track,
                        modifier = Modifier
                            .size(68.dp)
                            .shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.14f)),
                        shape = CircleShape,
                    )
                    if (track.isVideo) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Column {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFF1F2228),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (track.isVideo) "Video · ${track.artist}" else track.artist,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = Color(0xFF838A96),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
