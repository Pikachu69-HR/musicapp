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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EqPreset
import com.example.model.MoodType
import com.example.model.PlayerSkin
import com.example.ui.theme.ClayThemeId
import com.example.ui.theme.Studio
import com.example.ui.theme.palette

private val BAND_NAMES = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
private val SLEEP_MINS = listOf(0, 15, 30, 45, 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    eqBands: List<Float>,
    selectedPreset: EqPreset?,
    bassBoost: Float,
    speed: Float,
    sleepMinutesLeft: Int,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Studio.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.ink,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = c.accent)
                    Text("Sound Effect & EQ", style = MaterialTheme.typography.titleLarge, color = c.ink)
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EqPreset.entries) { preset ->
                        MinimalPillChip(
                            label = preset.displayName,
                            selected = selectedPreset == preset,
                            onClick = { onSelectPreset(preset) },
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bass Boost", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text("${(bassBoost * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                    }
                    Slider(
                        value = bassBoost,
                        onValueChange = onBassBoostChange,
                        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.divider),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Turntable Speed", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text("%.2fx".format(speed), style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                    }
                    Slider(
                        value = speed,
                        onValueChange = onSpeedChange,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.divider),
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(18.dp))
                        Text("Sleep Timer", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    }
                    Text(
                        if (sleepMinutesLeft > 0) "${sleepMinutesLeft}m left" else "Off",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.accent,
                    )
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SLEEP_MINS) { m ->
                        MinimalPillChip(
                            label = if (m == 0) "Off" else "${m}m",
                            selected = (m == 0 && sleepMinutesLeft == 0) || (m > 0 && sleepMinutesLeft in (m - 2)..m),
                            onClick = { onSleepTimer(m) },
                        )
                    }
                }
            }
            item {
                Text("10-Band Equalizer", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Spacer(Modifier.height(6.dp))
                eqBands.forEachIndexed { i, v ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(BAND_NAMES.getOrElse(i) { "$i" }, style = MaterialTheme.typography.labelSmall, color = c.inkMuted, modifier = Modifier.weight(0.14f))
                        Slider(
                            value = v,
                            onValueChange = { onBandChange(i, it) },
                            valueRange = -1f..1f,
                            modifier = Modifier.weight(0.70f),
                            colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.divider),
                        )
                        Text("%+.0f".format(v * 12f), style = MaterialTheme.typography.labelSmall, color = c.inkSecondary, modifier = Modifier.weight(0.16f))
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioOptionsSheet(
    themeId: ClayThemeId,
    isAlbumStyle: Boolean,
    onSelectTheme: (ClayThemeId) -> Unit,
    onToggleStyle: (Boolean) -> Unit,
    onImportAudio: () -> Unit,
    onImportVideo: () -> Unit,
    onImportLyrics: () -> Unit,
    onOpenUrlDialog: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Studio.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.ink,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Player Studio", style = MaterialTheme.typography.titleLarge, color = c.ink)

            // Switch between Reference 1 (Turntable) and Reference 2 (Pastel Album)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MinimalPillChip(
                    label = "Vinyl Deck",
                    selected = !isAlbumStyle,
                    onClick = { onToggleStyle(false) },
                    modifier = Modifier.weight(1f),
                )
                MinimalPillChip(
                    label = "Pastel Album",
                    selected = isAlbumStyle,
                    onClick = { onToggleStyle(true) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Clean Theme Swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Atmosphere Tint", style = MaterialTheme.typography.titleSmall, color = c.inkSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ClayThemeId.entries) { tid ->
                        val active = tid == themeId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onSelectTheme(tid) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(tid.palette().swatch)
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) c.accent else c.divider,
                                        shape = CircleShape,
                                    ),
                            )
                            Text(
                                text = tid.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.ink else c.inkMuted,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            // Quick Actions
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Media & Sources", style = MaterialTheme.typography.titleSmall, color = c.inkSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MinimalPillChip("Import Audio", false, { onDismiss(); onImportAudio() }, Modifier.weight(1f))
                    MinimalPillChip("Import Video", false, { onDismiss(); onImportVideo() }, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MinimalPillChip("Load .lrc", false, { onDismiss(); onImportLyrics() }, Modifier.weight(1f))
                    MinimalPillChip("Stream URL", false, { onDismiss(); onOpenUrlDialog() }, Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun MinimalPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Studio.colors
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (selected) c.accent else c.surfaceSubtle)
            .border(1.dp, if (selected) c.accent else c.divider, RoundedCornerShape(19.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) (if (c.id.isDark) c.bgBottom else Color.White) else c.inkSecondary,
            maxLines = 1,
        )
    }
}

@Composable
fun StreamUrlDialogMinimal(
    onDismiss: () -> Unit,
    onAdd: (title: String, url: String, mood: MoodType) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stream from URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("https:// audio or video URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.startsWith("http://") || url.startsWith("https://"),
                onClick = { onAdd(title.ifBlank { "Web Stream" }, url.trim(), MoodType.CALM) },
            ) {
                Text("Play")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
