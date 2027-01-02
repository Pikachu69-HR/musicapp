package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.CustomArtShape
import com.example.model.CustomPlayStyle
import com.example.model.CustomThemeConfig
import com.example.model.GlassTintMode
import com.example.model.Track
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.PastelBento
import com.example.ui.theme.Studio
import java.io.File
import kotlin.math.roundToInt

/**
 * Interactive Custom Player Theme Studio bottom sheet.
 * Lets the user upload any phone photo (via zero-permission Android Photo Picker)
 * and craft their own player design with live preview: blur, dim, glass opacity,
 * corner roundness, glass tint tone, accent swatches, play button style, and art shape.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomThemeBuilderSheet(
    config: CustomThemeConfig,
    currentTrack: Track?,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onUpdate: ((CustomThemeConfig) -> CustomThemeConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Studio.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = config.accentColor

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom Player Theme",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = c.ink,
                    )
                    Text(
                        text = "Upload your photo & design your own player",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSecondary,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("theme_builder_close"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = c.ink)
                }
            }

            // Live Mini Player Preview Card
            ThemeLivePreviewCard(
                config = config,
                track = currentTrack,
            )

            // Enable toggle + Reset row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.bgMid.copy(alpha = 0.65f))
                    .border(0.8.dp, c.divider, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Use Custom Theme",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.ink,
                    )
                    Text(
                        text = if (config.enabled) "Active inside your player" else "Off — showing default theme",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = c.inkSecondary,
                    )
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(enabled = checked) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PastelBento.EspressoInk,
                        checkedTrackColor = accent,
                    ),
                    modifier = Modifier.testTag("custom_theme_toggle"),
                )
            }

            // Upload / Change / Remove Phone Photo row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(accent.copy(alpha = 0.78f))
                        .border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                        .clickable(onClick = onPickPhoto)
                        .padding(horizontal = 16.dp)
                        .testTag("upload_theme_photo_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = PastelBento.EspressoInk,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (config.hasPhoto) "Change Photo" else "Upload Phone Photo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PastelBento.EspressoInk,
                        maxLines = 1,
                    )
                }

                if (config.hasPhoto) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PastelBento.Coral.copy(alpha = 0.35f))
                            .border(0.9.dp, c.divider, CircleShape)
                            .clickable(onClick = onRemovePhoto)
                            .testTag("remove_theme_photo_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove photo",
                            tint = c.ink,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            // Glass Tone Mode
            BuilderSection(title = "Glass Tone") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassTintMode.entries.forEach { mode ->
                        BuilderOptionPill(
                            label = mode.label,
                            selected = config.tintMode == mode,
                            accent = accent,
                            onClick = { onUpdate { it.copy(enabled = true, tintMode = mode) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Accent Color Swatches
            BuilderSection(title = "Accent Color") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                ) {
                    items(CustomThemeConfig.ACCENT_SWATCHES, key = { it.first }) { (name, argb) ->
                        val selected = config.accentArgb == argb
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onUpdate { it.copy(enabled = true, accentArgb = argb) } }
                                .testTag("accent_swatch_${name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) c.ink else Color.White.copy(alpha = 0.8f),
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "$name selected",
                                        tint = PastelBento.EspressoInk,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) c.ink else c.inkMuted,
                            )
                        }
                    }
                }
            }

            // Play Button Style
            BuilderSection(title = "Play Button Style") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CustomPlayStyle.entries.forEach { style ->
                        BuilderOptionPill(
                            label = style.label,
                            selected = config.playStyle == style,
                            accent = accent,
                            onClick = { onUpdate { it.copy(enabled = true, playStyle = style) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Artwork Frame Shape
            BuilderSection(title = "Artwork Frame") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CustomArtShape.entries.forEach { shape ->
                        BuilderOptionPill(
                            label = shape.label,
                            selected = config.artShape == shape,
                            accent = accent,
                            onClick = { onUpdate { it.copy(enabled = true, artShape = shape) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Sliders: Blur, Dim, Glass Transparency, Corner Roundness
            BuilderSlider(
                label = "Photo Blur",
                valueText = "${config.blurDp.roundToInt()} dp",
                value = config.blurDp,
                range = 0f..24f,
                accent = accent,
                onValueChange = { v -> onUpdate { it.copy(enabled = true, blurDp = v) } },
            )
            BuilderSlider(
                label = "Photo Dim",
                valueText = "${(config.dimAlpha * 100).roundToInt()}%",
                value = config.dimAlpha,
                range = 0f..0.75f,
                accent = accent,
                onValueChange = { v -> onUpdate { it.copy(enabled = true, dimAlpha = v) } },
            )
            BuilderSlider(
                label = "Glass Opacity",
                valueText = "${(config.glassAlpha * 100).roundToInt()}%",
                value = config.glassAlpha,
                range = 0.08f..0.78f,
                accent = accent,
                onValueChange = { v -> onUpdate { it.copy(enabled = true, glassAlpha = v) } },
            )
            BuilderSlider(
                label = "Card Roundness",
                valueText = "${config.cornerRadiusDp.roundToInt()} dp",
                value = config.cornerRadiusDp,
                range = 10f..38f,
                accent = accent,
                onValueChange = { v -> onUpdate { it.copy(enabled = true, cornerRadiusDp = v) } },
            )

            // Bottom Actions: Reset & Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.bgMid)
                        .border(0.9.dp, c.divider, RoundedCornerShape(24.dp))
                        .clickable(onClick = onReset)
                        .padding(horizontal = 18.dp)
                        .testTag("reset_custom_theme_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = c.ink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = c.ink)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(PastelBento.EspressoInk)
                        .clickable(onClick = onDismiss)
                        .testTag("done_custom_theme_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Apply & Close",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PastelBento.IvoryCard,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(
    config: CustomThemeConfig,
    track: Track?,
) {
    val accent = config.accentColor
    val isDark = config.isDarkGlass
    val previewInk = if (isDark) Color(0xFFF6F4F0) else PastelBento.EspressoInk
    val previewSub = if (isDark) Color(0xFFC9C5BF) else PastelBento.UmberText
    val corner = (config.cornerRadiusDp * 0.72f).dp
    val artClipShape = when (config.artShape) {
        CustomArtShape.ROUNDED -> RoundedCornerShape(14.dp)
        CustomArtShape.CIRCLE -> CircleShape
        CustomArtShape.ARCH -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(24.dp)),
    ) {
        // Preview background: uploaded photo or pastel ambient fallback
        if (config.hasPhoto && !config.backgroundPhotoPath.isNullOrBlank()) {
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurDp > 0.5f) {
                Modifier.blur(config.blurDp.dp)
            } else {
                Modifier
            }
            AsyncImage(
                model = File(config.backgroundPhotoPath),
                contentDescription = "Custom theme background preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurMod),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.55f),
                                PastelBento.Peach.copy(alpha = 0.65f),
                                PastelBento.Lavender.copy(alpha = 0.55f),
                            ),
                        ),
                    ),
            )
        }

        // Dim / Scrim overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(config.scrimColor.copy(alpha = config.dimAlpha)),
        )

        // Live glass card inside preview
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(corner))
                .background(config.glassBaseColor.copy(alpha = config.glassAlpha))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (isDark) 0.28f else 0.85f),
                    shape = RoundedCornerShape(corner),
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackArtwork(
                track = track,
                modifier = Modifier.size(62.dp),
                shape = artClipShape,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = track?.title ?: "Sunbeam Islands",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = previewInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track?.artist ?: "MoodClay Studio",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = previewSub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // Mini progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(previewInk.copy(alpha = 0.16f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
            }
            // Live Play button preview
            val playBg = when (config.playStyle) {
                CustomPlayStyle.GLASS -> accent.copy(alpha = 0.56f)
                CustomPlayStyle.SOFT_FILL -> accent.copy(alpha = 0.92f)
                CustomPlayStyle.OUTLINE -> Color.Transparent
                CustomPlayStyle.GLOW -> accent.copy(alpha = 0.78f)
            }
            val playBorderColor = when (config.playStyle) {
                CustomPlayStyle.OUTLINE -> accent
                CustomPlayStyle.GLOW -> Color.White.copy(alpha = 0.95f)
                else -> Color.White.copy(alpha = 0.85f)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(playBg)
                    .border(
                        width = if (config.playStyle == CustomPlayStyle.OUTLINE) 2.2.dp else 1.2.dp,
                        color = playBorderColor,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = if (config.playStyle == CustomPlayStyle.OUTLINE && isDark) Color.White else previewInk,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Tiny label badge
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.36f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                text = "LIVE PREVIEW",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
                color = Color.White,
            )
        }
    }
}

@Composable
private fun BuilderSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = Studio.colors.inkSecondary,
        )
        content()
    }
}

@Composable
private fun BuilderOptionPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Studio.colors
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (selected) accent.copy(alpha = 0.72f) else c.bgMid.copy(alpha = 0.7f))
            .border(
                width = if (selected) 1.2.dp else 0.8.dp,
                color = if (selected) Color.White.copy(alpha = 0.9f) else c.divider,
                shape = RoundedCornerShape(19.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) PastelBento.EspressoInk else c.ink,
            maxLines = 1,
        )
    }
}

@Composable
private fun BuilderSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    val c = Studio.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = c.ink,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = c.inkSecondary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = PastelBento.EspressoInk,
                activeTrackColor = accent,
                inactiveTrackColor = c.divider,
            ),
        )
    }
}
