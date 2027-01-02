package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Track
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.ClayThemeId
import com.example.ui.theme.Studio
import com.example.ui.theme.palette

/**
 * Exact right-side "Up Next" Queue view from the reference screenshot:
 * compact bold title + artist on left, inline Prev / blush-halo Play / Next on right,
 * hairline rose progress line, right-aligned chevron down, and clean numbered tracklist.
 */
@Composable
fun UpNextQueuePanel(
    tracks: List<Track>,
    currentTrack: Track?,
    isPlaying: Boolean,
    progress: Float,
    onCollapse: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDeleteTrack: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Studio.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(10.dp))

        // Compact inline current-track header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentTrack?.title ?: "On My Mind",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = currentTrack?.artist ?: "MoodClay Studio",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = c.inkSecondary,
                    maxLines = 1,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(onClick = onPrev) {
                    Icon(
                        Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = c.ink,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(c.accentSoft.copy(alpha = 0.72f))
                        .clickable(onClick = onTogglePlay)
                        .testTag("mini_play_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = c.ink,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = c.ink,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Hairline rose progress bar
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.8.dp)
                .background(c.divider),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                    .height(2.0.dp)
                    .background(c.accent),
            )
        }

        // Right-aligned chevron down to collapse back to big cover
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            IconButton(onClick = onCollapse, modifier = Modifier.testTag("collapse_queue_button")) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Collapse queue",
                    tint = c.ink,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Clean numbered tracklist on pure white fading canvas
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                NumberedTrackRow(
                    index = idx + 1,
                    track = track,
                    isCurrent = track.id == currentTrack?.id,
                    onClick = { onPlayTrack(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onDelete = if (!track.isDemo) ({ onDeleteTrack(track) }) else null,
                )
            }
        }
    }
}

@Composable
fun NumberedTrackRow(
    index: Int,
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val c = Studio.colors
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "%02d".format(index),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = if (isCurrent) c.accent else c.inkMuted,
            modifier = Modifier.width(30.dp),
        )
        TrackArtwork(
            track = track,
            modifier = Modifier
                .size(44.dp)
                .shadow(3.dp, RoundedCornerShape(6.dp), ambientColor = c.ink.copy(alpha = 0.14f)),
            shape = RoundedCornerShape(6.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.5.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (isCurrent) c.accent else c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (track.isFavorite) c.accent else c.inkSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    Icons.Rounded.MoreHoriz,
                    contentDescription = "More",
                    tint = c.inkSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(19.dp),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("Play Now") }, onClick = { menuOpen = false; onClick() })
                DropdownMenuItem(
                    text = { Text(if (track.isFavorite) "Remove Favorite" else "Add to Favorites") },
                    onClick = { menuOpen = false; onToggleFavorite() },
                )
                if (onDelete != null) {
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }
    }
}

@Composable
fun DiscoverGridPanel(
    tracks: List<Track>,
    currentTrackId: String?,
    onPlayTrack: (Track) -> Unit,
    onImportAudio: () -> Unit,
    onImportVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Studio.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Albums", style = MaterialTheme.typography.headlineSmall, color = c.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MinimalPillChip("+ Audio", false, onImportAudio)
                MinimalPillChip("+ Video", false, onImportVideo)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(tracks, key = { it.id }) { track ->
                val active = track.id == currentTrackId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTrack(track) },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TrackArtwork(
                        track = track,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .shadow(
                                elevation = if (active) 10.dp else 5.dp,
                                shape = RoundedCornerShape(8.dp),
                                ambientColor = c.accent.copy(alpha = 0.24f),
                            ),
                        shape = RoundedCornerShape(8.dp),
                    )
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (active) c.accent else c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun SearchTracksPanel(
    tracks: List<Track>,
    query: String,
    currentTrackId: String?,
    onQueryChange: (String) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDeleteTrack: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Studio.colors
    val filtered = remember(tracks, query) {
        tracks.filter {
            query.isBlank() ||
                it.title.contains(query, true) ||
                it.artist.contains(query, true) ||
                it.moodHint.label.contains(query, true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Search", style = MaterialTheme.typography.headlineSmall, color = c.ink)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surfaceSubtle)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = c.inkMuted)
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Search songs, artists...", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.ink),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.fillMaxWidth().testTag("search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = c.inkMuted)
                }
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            itemsIndexed(filtered, key = { _, t -> t.id }) { idx, track ->
                NumberedTrackRow(
                    index = idx + 1,
                    track = track,
                    isCurrent = track.id == currentTrackId,
                    onClick = { onPlayTrack(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onDelete = if (!track.isDemo) ({ onDeleteTrack(track) }) else null,
                )
            }
        }
    }
}

@Composable
fun AccountStudioPanel(
    themeId: ClayThemeId,
    useAlbumStyle: Boolean,
    trackCount: Int,
    onSelectTheme: (ClayThemeId) -> Unit,
    onSetAlbumStyle: (Boolean) -> Unit,
    onOpenEq: () -> Unit,
    onImportAudio: () -> Unit,
    onImportVideo: () -> Unit,
    onImportLyrics: () -> Unit,
    onOpenUrl: () -> Unit,
    onReplayIntro: () -> Unit = {},
    onScanDeviceMedia: () -> Unit = {},
    onOpenThemeBuilder: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = Studio.colors
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Account & Studio", style = MaterialTheme.typography.headlineSmall, color = c.ink)
                Text("$trackCount tracks saved locally on device", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Player Style", style = MaterialTheme.typography.titleSmall, color = c.inkSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MinimalPillChip("Stage Art", useAlbumStyle, { onSetAlbumStyle(true) }, Modifier.weight(1f))
                    MinimalPillChip("Aura Vinyl", !useAlbumStyle, { onSetAlbumStyle(false) }, Modifier.weight(1f))
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Background Gradient", style = MaterialTheme.typography.titleSmall, color = c.inkSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ClayThemeId.entries) { tid ->
                        val active = tid == themeId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onSelectTheme(tid) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(tid.palette().swatch)
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) c.accent else c.divider,
                                        shape = CircleShape,
                                    ),
                            )
                            Text(
                                tid.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.ink else c.inkMuted,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Library & Sound Tools", style = MaterialTheme.typography.titleSmall, color = c.inkSecondary)
                AccountActionRow("Custom Photo Theme Studio", "Upload your photo, blur, glass opacity, colors & play style", onOpenThemeBuilder)
                HorizontalDivider(color = c.divider)
                AccountActionRow("Equalizer & Sleep Timer", "10-band EQ, bass boost, playback speed", onOpenEq)
                HorizontalDivider(color = c.divider)
                AccountActionRow("Scan Phone Music & Video", "Grant access and load all songs & clips automatically", onScanDeviceMedia)
                HorizontalDivider(color = c.divider)
                AccountActionRow("Import Local Audio", "MP3, WAV, M4A, OGG, FLAC", onImportAudio)
                HorizontalDivider(color = c.divider)
                AccountActionRow("Import Local Video", "MP4, WebM, MKV", onImportVideo)
                HorizontalDivider(color = c.divider)
                AccountActionRow("Load Synced Lyrics (.lrc)", "Attach karaoke timestamps to current track", onImportLyrics)
                HorizontalDivider(color = c.divider)
                AccountActionRow("Stream from URL", "Play any direct https:// audio or video link", onOpenUrl)
                HorizontalDivider(color = c.divider)
                AccountActionRow("Replay App Intro", "Show the musical buddy opening screen", onReplayIntro)
            }
        }
    }
}

@Composable
private fun AccountActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    val c = Studio.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
    }
}
