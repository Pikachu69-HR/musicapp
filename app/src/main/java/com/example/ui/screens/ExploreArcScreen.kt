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
import androidx.compose.runtime.LaunchedEffect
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
    mediaPermissionGranted: Boolean = false,
    isScanningDevice: Boolean = false,
    onScanDeviceMedia: () -> Unit = {},
) {
    val c = Studio.colors
    var filter by remember { mutableStateOf(ExploreMediaFilter.ALL) }
    var menuOpen by remember { mutableStateOf(false) }
    var autoScannedVideos by remember { mutableStateOf(false) }

    val filtered = remember(tracks, filter) {
        when (filter) {
            ExploreMediaFilter.ALL -> tracks
            ExploreMediaFilter.SONGS -> tracks.filter { !it.isVideo }
            ExploreMediaFilter.VIDEOS -> tracks.filter { it.isVideo }
        }
    }

    LaunchedEffect(filter, mediaPermissionGranted, filtered.isEmpty(), isScanningDevice) {
        if (filter == ExploreMediaFilter.VIDEOS && mediaPermissionGranted && filtered.isEmpty() && !isScanningDevice && !autoScannedVideos) {
            autoScannedVideos = true
            onScanDeviceMedia()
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
                    listOf(c.bgTop, c.bgMid, c.bgBottom),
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
                    targetValue = when {
                        selected && tab == ExploreMediaFilter.ALL -> com.example.ui.theme.PastelBento.Peach
                        selected && tab == ExploreMediaFilter.SONGS -> com.example.ui.theme.PastelBento.Coral
                        selected && tab == ExploreMediaFilter.VIDEOS -> com.example.ui.theme.PastelBento.Teal
                        else -> c.surface
                    },
                    label = "filter_bg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) com.example.ui.theme.PastelBento.EspressoInk else c.inkSecondary,
                    label = "filter_fg",
                )
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(bg)
                        .border(0.8.dp, if (selected) Color.White.copy(alpha = 0.65f) else c.divider, RoundedCornerShape(17.dp))
                        .clickable { filter = tab }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                        color = fg,
                    )
                }
            }
        }

        // Sleek Phone Media Permission / Rescan Strip
        val phoneAudio = remember(tracks) { tracks.count { !it.isVideo } }
        val phoneVideo = remember(tracks) { tracks.count { it.isVideo } }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (mediaPermissionGranted) com.example.ui.theme.PastelBento.Mint.copy(alpha = 0.68f) else com.example.ui.theme.PastelBento.Gold.copy(alpha = 0.68f))
                .border(
                    width = 0.8.dp,
                    color = Color.White.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(16.dp),
                )
                .clickable(enabled = !isScanningDevice, onClick = onScanDeviceMedia)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("explore_scan_phone_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = when {
                        isScanningDevice -> "Scanning phone music & videos…"
                        mediaPermissionGranted -> "$phoneAudio songs · $phoneVideo videos in library"
                        else -> "Load all music & videos from phone"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = com.example.ui.theme.PastelBento.EspressoInk,
                )
                Text(
                    text = if (mediaPermissionGranted) "Tap to rescan device storage" else "Grant media access to auto-load your collection",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = com.example.ui.theme.PastelBento.UmberText,
                )
            }
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(com.example.ui.theme.PastelBento.EspressoInk)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when {
                        isScanningDevice -> "Scanning"
                        mediaPermissionGranted -> "Rescan"
                        else -> "Allow"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = com.example.ui.theme.PastelBento.IvoryCard,
                )
            }
        }

        // Clean Video Tab Empty State: loads ALL phone videos automatically via permission instead of forcing manual import
        if (filtered.isEmpty()) {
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
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.56f))
                        .border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = com.example.ui.theme.PastelBento.EspressoInk,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = when {
                        isScanningDevice -> "Loading videos from your phone…"
                        filter == ExploreMediaFilter.VIDEOS && !mediaPermissionGranted -> "Load All Phone Videos"
                        filter == ExploreMediaFilter.VIDEOS -> "No videos found on phone"
                        else -> "No tracks found"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = com.example.ui.theme.PastelBento.EspressoInk,
                )
                Text(
                    text = if (!mediaPermissionGranted) {
                        "Allow media access once and every video on your phone loads automatically right here in Explore style."
                    } else {
                        "Tap rescan to refresh your phone videos, or pick a specific file."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = com.example.ui.theme.PastelBento.UmberText,
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(com.example.ui.theme.PastelBento.Teal)
                            .border(1.dp, Color.White.copy(alpha = 0.82f), RoundedCornerShape(22.dp))
                            .clickable(enabled = !isScanningDevice, onClick = onScanDeviceMedia)
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                isScanningDevice -> "Scanning…"
                                mediaPermissionGranted -> "Rescan Videos"
                                else -> "Allow & Load Videos"
                            },
                            color = com.example.ui.theme.PastelBento.EspressoInk,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    if (mediaPermissionGranted) {
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.45f))
                                .border(1.dp, Color.White.copy(alpha = 0.78f), RoundedCornerShape(22.dp))
                                .clickable(onClick = onImportVideo)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Pick File",
                                color = com.example.ui.theme.PastelBento.EspressoInk,
                                style = MaterialTheme.typography.labelLarge,
                            )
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
            // Clean lag-free iOS 26 translucent glass capsule for centered active item
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(41.dp))
                    .background(Color.White.copy(alpha = 0.72f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.90f), RoundedCornerShape(41.dp))
                    .padding(start = 6.dp, end = 14.dp),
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
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.58f))
                                .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = com.example.ui.theme.PastelBento.EspressoInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (track.isVideo) "Video · ${track.album}" else track.artist,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = com.example.ui.theme.PastelBento.UmberText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isPlayingCurrent) Color(0xFFF7BAC6).copy(alpha = 0.85f)
                            else if (track.isVideo) com.example.ui.theme.PastelBento.Teal.copy(alpha = 0.85f)
                            else Color.White.copy(alpha = 0.78f),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.90f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onPlay)
                        .padding(horizontal = 18.dp)
                        .testTag("explore_play_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (track.isVideo) "Watch" else "Play",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = com.example.ui.theme.PastelBento.EspressoInk,
                    )
                }
            }
        } else {
            // Unfocused clean lag-free circular disc + angled title & artist (zero heavy shadow())
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(start = 6.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    TrackArtwork(
                        track = track,
                        modifier = Modifier
                            .size(66.dp)
                            .border(1.2.dp, Color.White.copy(alpha = 0.78f), CircleShape),
                        shape = CircleShape,
                    )
                    if (track.isVideo) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f)),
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
