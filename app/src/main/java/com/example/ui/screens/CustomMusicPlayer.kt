package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LyricsParser
import com.example.model.CustomArtShape
import com.example.model.CustomPlayStyle
import com.example.model.CustomThemeConfig
import com.example.model.RepeatMode as TrackRepeatMode
import com.example.model.Track
import com.example.ui.components.TrackArtwork
import com.example.ui.components.WaveformScrubber
import com.example.ui.theme.PastelBento
import com.example.ui.theme.Studio
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lag-free iOS 26 Liquid Glass Music Player:
 * - Translucent frosted glass music card (Stage Art & Aura Vinyl) letting pastel ambient light shine through
 * - Translucent light-pink ("halka pink") frosted circular Play/Pause button with specular white rim
 * - Translucent glass Title & Artist capsule with favorite toggle
 * - Translucent glass in-player Song List showing upcoming tracks with instant tap-to-play
 * - Zero heavy Modifier.shadow() calls and zero idle infinite Canvas redraw loops = silky 60fps!
 */
@Composable
fun CustomMusicPlayerScreen(
    ui: MinimalUiState,
    tracks: List<Track>,
    nextTrack: Track?,
    onToggleDeckMode: (Boolean) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onOpenEq: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenLyrics: () -> Unit,
    onShare: () -> Unit,
    onExpandQueue: () -> Unit,
    modifier: Modifier = Modifier,
    customTheme: CustomThemeConfig = CustomThemeConfig(),
    onOpenThemeBuilder: () -> Unit = {},
) {
    val c = Studio.colors
    val ctActive = customTheme.enabled
    val isDark = if (ctActive) customTheme.isDarkGlass else c.id.isDark
    val track = ui.currentTrack
    val lightPink = if (ctActive) customTheme.accentColor else Color(0xFFF7BAC6)
    val softBlush = if (ctActive) customTheme.accentColor.copy(alpha = 0.72f) else Color(0xFFFCE2E7)
    val inkColor = if (ctActive) {
        if (isDark) Color(0xFFF7F5F2) else PastelBento.EspressoInk
    } else {
        c.ink
    }
    val inkSub = if (ctActive) {
        if (isDark) Color(0xFFD2CEC8) else PastelBento.EspressoInk.copy(alpha = 0.72f)
    } else {
        c.inkSecondary
    }
    val inkMute = if (ctActive) {
        if (isDark) Color(0xFFAFA9A1) else PastelBento.EspressoInk.copy(alpha = 0.56f)
    } else {
        c.inkMuted
    }
    val cardCorner = if (ctActive) customTheme.cornerRadiusDp.dp else 30.dp
    val queueCorner = if (ctActive) (customTheme.cornerRadiusDp - 2f).coerceAtLeast(10f).dp else 28.dp
    val showBackdropCircles = !(ctActive && customTheme.hasPhoto)

    val glassSurface = remember(isDark, ctActive, customTheme.glassBaseColor, customTheme.glassAlpha) {
        if (ctActive) {
            val topA = customTheme.glassAlpha
            val botA = (customTheme.glassAlpha * 0.62f).coerceAtLeast(0.06f)
            Brush.linearGradient(
                listOf(
                    customTheme.glassBaseColor.copy(alpha = topA),
                    customTheme.glassBaseColor.copy(alpha = botA),
                ),
            )
        } else if (isDark) {
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f)),
            )
        } else {
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.16f)),
            )
        }
    }
    val glassBorder = remember(isDark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.34f else 0.85f),
                Color.White.copy(alpha = if (isDark) 0.12f else 0.30f),
            ),
        )
    }

    val playInteraction = remember { MutableInteractionSource() }
    val playPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (playPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "play_squish",
    )

    // Ordered tracks starting right after the currently playing track for the in-player Explore arc
    val exploreQueue = remember(tracks, track?.id) {
        if (tracks.isEmpty()) {
            emptyList()
        } else {
            val curIdx = tracks.indexOfFirst { it.id == track?.id }.coerceAtLeast(0)
            List(tracks.size) { offset -> tracks[(curIdx + offset) % tracks.size] }
        }
    }
    val initialCarouselIndex = if (exploreQueue.size > 1) 1 else 0
    val carouselState = rememberLazyListState(initialFirstVisibleItemIndex = initialCarouselIndex)
    val carouselSnap = rememberSnapFlingBehavior(lazyListState = carouselState)
    val coroutineScope = rememberCoroutineScope()
    val focusedCarouselIndex by remember {
        derivedStateOf {
            val layout = carouselState.layoutInfo
            val vpCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - vpCenter) }
                ?.index ?: initialCarouselIndex
        }
    }

    val scrollState = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        // Lightweight one-shot pastel ambient backdrop (hidden when user's custom photo fills behind player)
        if (showBackdropCircles) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(lightPink.copy(alpha = if (isDark) 0.18f else 0.45f), Color.Transparent),
                        center = Offset(size.width * 0.20f, size.height * 0.18f),
                        radius = size.width * 0.78f,
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.20f, size.height * 0.18f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(PastelBento.Peach.copy(alpha = if (isDark) 0.12f else 0.44f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.28f),
                        radius = size.width * 0.72f,
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.85f, size.height * 0.28f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(PastelBento.Teal.copy(alpha = if (isDark) 0.10f else 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.76f),
                        radius = size.width * 0.68f,
                    ),
                    radius = size.width * 0.68f,
                    center = Offset(size.width * 0.22f, size.height * 0.76f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(PastelBento.Lavender.copy(alpha = if (isDark) 0.12f else 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.82f),
                        radius = size.width * 0.66f,
                    ),
                    radius = size.width * 0.66f,
                    center = Offset(size.width * 0.82f, size.height * 0.82f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Segmented Liquid Glass Deck Switcher + Custom Photo Theme Studio button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(glassSurface)
                        .border(1.dp, glassBorder, RoundedCornerShape(22.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GlassDeckTab(
                        selected = ui.useAlbumStyle,
                        icon = Icons.Rounded.Style,
                        label = "Glass Art",
                        accent = lightPink,
                        inkColor = inkColor,
                        inkSub = inkSub,
                        inkMute = inkMute,
                        onClick = { onToggleDeckMode(true) },
                        modifier = Modifier.testTag("deck_mode_stage"),
                    )
                    GlassDeckTab(
                        selected = !ui.useAlbumStyle,
                        icon = Icons.Rounded.Album,
                        label = "Glass Vinyl",
                        accent = lightPink,
                        inkColor = inkColor,
                        inkSub = inkSub,
                        inkMute = inkMute,
                        onClick = { onToggleDeckMode(false) },
                        modifier = Modifier.testTag("deck_mode_vinyl"),
                    )
                }

                // Custom Theme Builder button right in the player
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(42.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (ctActive) lightPink.copy(alpha = 0.62f) else Color.White.copy(alpha = if (isDark) 0.16f else 0.42f),
                        )
                        .border(1.dp, glassBorder, RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenThemeBuilder)
                        .padding(horizontal = 12.dp)
                        .testTag("open_custom_theme_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Custom player theme",
                            tint = inkColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Theme",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = inkColor,
                        )
                    }
                }
            }

            // TRANSPARENT iOS 26 LIQUID GLASS MUSIC CARD (Artwork + Title + Controls unified)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(cardCorner))
                    .background(glassSurface)
                    .border(1.2.dp, glassBorder, RoundedCornerShape(cardCorner))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Deck visual
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(238.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = ui.useAlbumStyle,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        label = "glass_deck_mode",
                    ) { stageMode ->
                        if (stageMode) {
                            GlassArtPreview(
                                track = track,
                                artShape = if (ctActive) customTheme.artShape else CustomArtShape.ROUNDED,
                                accent = lightPink,
                            )
                        } else {
                            SmoothGlassVinyl(track = track, isPlaying = ui.isPlaying)
                        }
                    }
                }

                // Transparent iOS 26 Title & Artist glass strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (ctActive) customTheme.glassBaseColor.copy(alpha = (customTheme.glassAlpha * 0.85f).coerceIn(0.10f, 0.72f))
                            else Color.White.copy(alpha = if (isDark) 0.10f else 0.34f),
                        )
                        .border(0.9.dp, glassBorder, RoundedCornerShape(20.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = track?.title ?: "Sunbeam Islands",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = inkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = track?.artist ?: "MoodClay Studio",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = inkSub,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(lightPink.copy(alpha = 0.48f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = (track?.moodHint?.label ?: "Calm").uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = PastelBento.EspressoInk,
                                )
                            }
                        }
                    }

                    // Translucent accent heart button
                    IconButton(
                        onClick = { track?.let(onToggleFavorite) },
                        modifier = Modifier.testTag("player_favorite_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (track?.isFavorite == true) {
                                        lightPink.copy(alpha = 0.68f)
                                    } else {
                                        Color.White.copy(alpha = if (isDark) 0.14f else 0.40f)
                                    },
                                )
                                .border(0.9.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (track?.isFavorite == true) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (track?.isFavorite == true) "Remove favorite" else "Favorite track",
                                tint = if (track?.isFavorite == true) Color(0xFFC94B69) else inkColor,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                // Waveform Scrubber (isolated lightweight Canvas)
                WaveformScrubber(
                    trackId = track?.id ?: "default",
                    positionMs = ui.positionMs,
                    durationMs = ui.durationMs,
                    isPlaying = ui.isPlaying,
                    activeColor = if (ctActive) lightPink else Color(0xFFE08095),
                    secondaryAccent = PastelBento.CoralDeep,
                    inactiveColor = if (isDark) Color.White.copy(alpha = 0.28f) else PastelBento.EspressoInk.copy(alpha = 0.18f),
                    textColor = inkSub,
                    onSeek = onSeek,
                )

                // Transport with customizable Play/Pause Button (default: halka-pink transparent glass)
                val playStyle = if (ctActive) customTheme.playStyle else CustomPlayStyle.GLASS
                val playHaloColor = when (playStyle) {
                    CustomPlayStyle.GLOW -> lightPink.copy(alpha = if (isDark) 0.36f else 0.50f)
                    CustomPlayStyle.OUTLINE -> Color.Transparent
                    else -> lightPink.copy(alpha = if (isDark) 0.20f else 0.34f)
                }
                val playInnerBrush = when (playStyle) {
                    CustomPlayStyle.GLASS -> Brush.linearGradient(
                        listOf(lightPink.copy(alpha = 0.64f), softBlush.copy(alpha = 0.44f)),
                    )
                    CustomPlayStyle.SOFT_FILL -> Brush.linearGradient(
                        listOf(lightPink.copy(alpha = 0.94f), lightPink.copy(alpha = 0.80f)),
                    )
                    CustomPlayStyle.OUTLINE -> Brush.linearGradient(
                        listOf(Color.Transparent, Color.Transparent),
                    )
                    CustomPlayStyle.GLOW -> Brush.linearGradient(
                        listOf(lightPink.copy(alpha = 0.88f), Color.White.copy(alpha = 0.42f)),
                    )
                }
                val playBorder = when (playStyle) {
                    CustomPlayStyle.OUTLINE -> lightPink
                    CustomPlayStyle.GLOW -> Color.White.copy(alpha = 0.96f)
                    else -> Color.White.copy(alpha = 0.88f)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onShuffle, modifier = Modifier.testTag("shuffle_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (ui.shuffle) lightPink else inkMute,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(onClick = onPrev, modifier = Modifier.testTag("prev_button")) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = inkColor,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    // Customizable Play/Pause Button
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(playHaloColor)
                            .border(
                                width = if (playStyle == CustomPlayStyle.OUTLINE) 0.dp else 0.9.dp,
                                color = if (playStyle == CustomPlayStyle.OUTLINE) Color.Transparent else Color.White.copy(alpha = if (isDark) 0.24f else 0.65f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .clip(CircleShape)
                                .background(playInnerBrush)
                                .border(
                                    width = if (playStyle == CustomPlayStyle.OUTLINE) 2.4.dp else 1.3.dp,
                                    color = playBorder,
                                    shape = CircleShape,
                                )
                                .clickable(
                                    interactionSource = playInteraction,
                                    indication = null,
                                    onClick = onTogglePlay,
                                )
                                .testTag("play_pause_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (ui.isPlaying) "Pause" else "Play",
                                tint = when {
                                    playStyle == CustomPlayStyle.OUTLINE && isDark -> Color.White
                                    playStyle == CustomPlayStyle.SOFT_FILL -> PastelBento.EspressoInk
                                    else -> inkColor
                                },
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }

                    IconButton(onClick = onNext, modifier = Modifier.testTag("next_button")) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = inkColor,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("repeat_button")) {
                        Icon(
                            imageVector = if (ui.repeatMode == TrackRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat mode",
                            tint = if (ui.repeatMode != TrackRepeatMode.OFF) lightPink else inkMute,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                // Translucent Glass Action Pills Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassActionPill(
                        icon = Icons.Rounded.Equalizer,
                        label = if (ui.eqEnabled) "EQ On" else "EQ",
                        active = ui.eqEnabled,
                        accent = lightPink,
                        inkColor = inkColor,
                        isDark = isDark,
                        onClick = onOpenEq,
                        modifier = Modifier.weight(1f),
                    )
                    GlassActionPill(
                        icon = Icons.Rounded.GraphicEq,
                        label = "${if (ui.speed % 1f == 0f) ui.speed.toInt().toString() else ui.speed.toString()}x",
                        active = ui.speed != 1.0f,
                        accent = lightPink,
                        inkColor = inkColor,
                        isDark = isDark,
                        onClick = onCycleSpeed,
                        modifier = Modifier.weight(1f),
                    )
                    GlassActionPill(
                        icon = Icons.Rounded.Lyrics,
                        label = "Lyrics",
                        active = false,
                        accent = lightPink,
                        inkColor = inkColor,
                        isDark = isDark,
                        onClick = onOpenLyrics,
                        modifier = Modifier.weight(1f),
                    )
                    GlassActionPill(
                        icon = Icons.Rounded.IosShare,
                        label = "Share",
                        active = false,
                        accent = lightPink,
                        inkColor = inkColor,
                        isDark = isDark,
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // TRANSPARENT iOS 26 LIQUID GLASS EXPLORE-STYLE ARC LIST INSIDE PLAYER
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(queueCorner))
                    .background(glassSurface)
                    .border(1.1.dp, glassBorder, RoundedCornerShape(queueCorner))
                    .padding(vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onExpandQueue)
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .testTag("expand_queue_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "EXPLORE QUEUE",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            ),
                            color = if (ctActive) lightPink else Color(0xFFD96E84),
                        )
                        Text(
                            text = exploreQueue.getOrNull(focusedCarouselIndex)?.title ?: nextTrack?.title ?: "Up Next",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = inkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = if (isDark) 0.14f else 0.46f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "All (${tracks.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = inkColor,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Expand full queue",
                            tint = inkColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (exploreQueue.isNotEmpty()) {
                    // Horizontal curved-arc disc carousel (zero nested vertical scroll conflicts, 60fps snap!)
                    LazyRow(
                        state = carouselState,
                        flingBehavior = carouselSnap,
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .testTag("player_explore_carousel"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        itemsIndexed(
                            items = exploreQueue,
                            key = { idx, item -> "${item.id}_$idx" },
                        ) { index, item ->
                            val isCurrent = item.id == track?.id
                            val isFocused = index == focusedCarouselIndex
                            val dist = abs(index - focusedCarouselIndex).toFloat()
                            val curveScale = (1f - (dist * 0.13f)).coerceIn(0.72f, 1f)
                            val curveAlpha = (1f - (dist * 0.24f)).coerceIn(0.45f, 1f)
                            val curveTilt = ((index - focusedCarouselIndex) * 4.5f).coerceIn(-12f, 12f)
                            val curveDrop = (dist * dist * 6f).coerceAtMost(20f)

                            Column(
                                modifier = Modifier
                                    .width(72.dp)
                                    .graphicsLayer {
                                        scaleX = curveScale
                                        scaleY = curveScale
                                        alpha = curveAlpha
                                        rotationZ = curveTilt
                                        translationY = curveDrop * density
                                    }
                                    .clickable {
                                        if (isFocused) {
                                            onPlayTrack(item)
                                        } else {
                                            coroutineScope.launch {
                                                carouselState.animateScrollToItem(index)
                                            }
                                        }
                                    }
                                    .testTag("player_arc_disc_$index"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = when {
                                                isCurrent -> 2.4.dp
                                                isFocused -> 1.8.dp
                                                else -> 1.dp
                                            },
                                            color = when {
                                                isCurrent -> lightPink.copy(alpha = 0.95f)
                                                isFocused -> Color.White.copy(alpha = 0.92f)
                                                else -> Color.White.copy(alpha = 0.55f)
                                            },
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TrackArtwork(
                                        track = item,
                                        modifier = Modifier.fillMaxSize(),
                                        shape = CircleShape,
                                    )
                                    // Subtle vinyl center pinhole
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.85f)),
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isFocused) inkColor else inkSub,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Focused Explore-style frosted capsule card with circular disc + light-pink Play/Watch pill
                    val focusedItem = exploreQueue.getOrNull(focusedCarouselIndex) ?: exploreQueue.first()
                    val isFocusedPlaying = focusedItem.id == track?.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color.White.copy(alpha = if (isDark) 0.14f else 0.52f))
                            .border(1.dp, Color.White.copy(alpha = if (isDark) 0.28f else 0.86f), RoundedCornerShape(32.dp))
                            .clickable { onPlayTrack(focusedItem) }
                            .padding(start = 8.dp, end = 10.dp, top = 7.dp, bottom = 7.dp)
                            .testTag("player_explore_focus_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, Color.White.copy(alpha = 0.88f), CircleShape),
                        ) {
                            TrackArtwork(
                                track = focusedItem,
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = focusedItem.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = inkColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(focusedItem.artist)
                                    append(" · ")
                                    append(
                                        if (focusedItem.isVideo) "Video" else LyricsParser.formatDuration(focusedItem.durationMs),
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = inkSub,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(
                                    when {
                                        focusedItem.isVideo -> PastelBento.Teal.copy(alpha = 0.78f)
                                        isFocusedPlaying -> lightPink.copy(alpha = 0.78f)
                                        else -> lightPink.copy(alpha = 0.56f)
                                    },
                                )
                                .border(0.9.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(17.dp))
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = when {
                                    focusedItem.isVideo -> "Watch"
                                    isFocusedPlaying && ui.isPlaying -> "Playing"
                                    else -> "Play"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = PastelBento.EspressoInk,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun GlassDeckTab(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    inkColor: Color,
    inkSub: Color,
    inkMute: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) accent.copy(alpha = 0.62f) else Color.Transparent)
            .border(
                width = if (selected) 0.9.dp else 0.dp,
                color = if (selected) Color.White.copy(alpha = 0.85f) else Color.Transparent,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) PastelBento.EspressoInk else inkMute, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) PastelBento.EspressoInk else inkSub,
        )
    }
}

@Composable
private fun GlassArtPreview(
    track: Track?,
    artShape: CustomArtShape = CustomArtShape.ROUNDED,
    accent: Color = Color(0xFFF7BAC6),
) {
    val clipShape = when (artShape) {
        CustomArtShape.ROUNDED -> RoundedCornerShape(22.dp)
        CustomArtShape.CIRCLE -> CircleShape
        CustomArtShape.ARCH -> RoundedCornerShape(topStart = 120.dp, topEnd = 120.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(clipShape)
            .border(1.1.dp, Color.White.copy(alpha = 0.72f), clipShape),
        contentAlignment = Alignment.Center,
    ) {
        TrackArtwork(
            track = track,
            modifier = Modifier.fillMaxSize(),
            shape = clipShape,
        )
        // Subtle floating glass BPM / HI-RES badges
        Row(
            modifier = Modifier
                .align(if (artShape == CustomArtShape.CIRCLE) Alignment.BottomCenter else Alignment.TopStart)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.56f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "${track?.bpm ?: 110} BPM",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = PastelBento.EspressoInk,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.64f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "HI-RES",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = PastelBento.EspressoInk,
                )
            }
        }
    }
}

@Composable
private fun SmoothGlassVinyl(track: Track?, isPlaying: Boolean) {
    // Only allocate the infinite spin transition WHILE actually playing (zero idle lag!)
    val spinDeg = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "vinyl_only")
        val deg by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(11_000, easing = LinearEasing)),
            label = "deg",
        )
        deg
    } else {
        0f
    }
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 22f else -2f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessLow),
        label = "tonearm",
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val discSize = (minOf(maxWidth, maxHeight) * 0.90f).coerceIn(170.dp, 224.dp)

        // Single rotating GPU layer (no shadow(), no per-frame Canvas allocations!)
        Box(
            modifier = Modifier
                .size(discSize)
                .clip(CircleShape)
                .graphicsLayer { rotationZ = spinDeg },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color(0xFF2B2623),
                            Color(0xFF4B423D),
                            Color(0xFF221E1C),
                            Color(0xFF463D38),
                            Color(0xFF2B2623),
                        ),
                        center = c,
                    ),
                    radius = r,
                    center = c,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = r * 0.84f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = r * 0.68f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = r - 1.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.8.dp.toPx()),
                )
            }
            Box(
                modifier = Modifier
                    .size(discSize * 0.48f)
                    .clip(CircleShape)
                    .border(2.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                TrackArtwork(track = track, modifier = Modifier.fillMaxSize(), shape = CircleShape)
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f)),
                )
            }
        }

        // Sleek light-pink & white pivoting tonearm
        Canvas(
            modifier = Modifier
                .size(discSize * 1.06f)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.92f, 0.14f)
                    rotationZ = armAngle
                },
        ) {
            val pivot = Offset(size.width * 0.92f, size.height * 0.14f)
            val elbow = Offset(size.width * 0.84f, size.height * 0.44f)
            val head = Offset(size.width * 0.72f, size.height * 0.58f)
            drawCircle(Color.White.copy(alpha = 0.75f), radius = 11.dp.toPx(), center = pivot)
            drawCircle(Color(0xFFF3A3B0), radius = 6.dp.toPx(), center = pivot)
            drawLine(Color.White.copy(alpha = 0.85f), start = pivot, end = elbow, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.85f), start = elbow, end = head, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Color(0xFFE08095), radius = 4.dp.toPx(), center = head)
        }
    }
}

@Composable
private fun GlassActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    inkColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (active) accent.copy(alpha = 0.62f) else Color.White.copy(alpha = if (isDark) 0.14f else 0.30f),
            )
            .border(0.9.dp, Color.White.copy(alpha = if (isDark) 0.35f else 0.72f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) PastelBento.EspressoInk else inkColor,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.size(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = if (active) PastelBento.EspressoInk else inkColor,
            maxLines = 1,
        )
    }
}
