package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.audio.LyricsParser
import com.example.model.Track
import com.example.ui.theme.PastelBento
import kotlinx.coroutines.delay

private enum class VideoAspectMode(val label: String, val scale: Float) {
    FIT("FIT", 1.0f),
    ZOOM("ZOOM", 1.32f),
    CINEMA("WIDE", 1.52f),
}

private val VIDEO_SPEEDS = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)

/**
 * Cinema-grade custom gesture-driven Video Player (no stock Android MediaController!).
 * - Tap to toggle auto-hiding frosted glass controls
 * - Double-tap left/right to rewind or forward 10 seconds with animated feedback
 * - Vertical drag left for live screen brightness, right for live media volume
 * - Speed cycling (0.5x–2x), Loop toggle, Aspect ratio modes, Orientation rotate, Screen Lock
 * - Prev/Next video clip jumping + buffering spinner + friendly error retry
 */
@Composable
fun VideoModalPlayer(
    track: Track,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    hasMultipleVideos: Boolean = false,
    onPrevVideo: () -> Unit = {},
    onNextVideo: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var videoView by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(track.durationMs.coerceAtLeast(1000L)) }
    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var loopEnabled by remember { mutableStateOf(false) }
    var speedIdx by remember { mutableIntStateOf(1) } // 1.0x
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
    var isLandscape by remember { mutableStateOf(false) }

    // Gesture feedback overlays
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var showBrightnessHud by remember { mutableStateOf(false) }
    var brightnessLevel by remember { mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.55f) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var volumeLevel by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Reset orientation cleanly when exiting video player
    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoView?.stopPlayback() }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Reload cleanly when switching tracks via Prev/Next
    LaunchedEffect(track.id) {
        errorText = null
        isBuffering = true
        positionMs = 0L
        durationMs = track.durationMs.coerceAtLeast(1000L)
        videoView?.apply {
            stopPlayback()
            setVideoURI(Uri.parse(track.uri))
        }
    }

    // Poll playback position smoothly
    LaunchedEffect(isPlaying, track.id) {
        while (true) {
            val vv = videoView
            if (vv != null && vv.isPlaying) {
                positionMs = vv.currentPosition.toLong().coerceAtLeast(0L)
                val dur = vv.duration.toLong()
                if (dur > 0L) durationMs = dur
            }
            delay(200L)
        }
    }

    // Auto-hide controls after 3.2s of inactivity while playing
    LaunchedEffect(controlsVisible, isPlaying, interactionTick, locked) {
        if (controlsVisible && isPlaying && !locked) {
            delay(3200L)
            controlsVisible = false
        }
    }

    // Clear transient seek / brightness / volume badges
    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(750L)
            seekFeedback = null
        }
    }
    LaunchedEffect(showBrightnessHud) {
        if (showBrightnessHud) {
            delay(1000L)
            showBrightnessHud = false
        }
    }
    LaunchedEffect(showVolumeHud) {
        if (showVolumeHud) {
            delay(1000L)
            showVolumeHud = false
        }
    }

    fun applySpeed(speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mediaPlayerRef?.let { mp ->
                    val params = mp.playbackParams
                    params.speed = speed
                    mp.playbackParams = params
                }
            }
        }
    }

    fun seekBy(deltaMs: Long) {
        val vv = videoView ?: return
        val target = (vv.currentPosition.toLong() + deltaMs).coerceIn(0L, durationMs)
        vv.seekTo(target.toInt())
        positionMs = target
        seekFeedback = if (deltaMs > 0) "+10s" else "-10s"
        interactionTick++
    }

    fun togglePlay() {
        val vv = videoView ?: return
        if (vv.isPlaying) {
            vv.pause()
            isPlaying = false
        } else {
            vv.start()
            isPlaying = true
        }
        interactionTick++
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Video surface with smooth aspect zoom
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setOnPreparedListener { mp ->
                        mediaPlayerRef = mp
                        mp.isLooping = loopEnabled
                        durationMs = mp.duration.toLong().coerceAtLeast(1000L)
                        isBuffering = false
                        errorText = null
                        applySpeed(VIDEO_SPEEDS[speedIdx])
                        start()
                        isPlaying = true
                    }
                    setOnInfoListener { _, what, _ ->
                        when (what) {
                            MediaPlayer.MEDIA_INFO_BUFFERING_START -> isBuffering = true
                            MediaPlayer.MEDIA_INFO_BUFFERING_END,
                            MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> isBuffering = false
                        }
                        false
                    }
                    setOnCompletionListener {
                        if (!loopEnabled) {
                            isPlaying = false
                            controlsVisible = true
                            if (hasMultipleVideos) onNextVideo()
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        isBuffering = false
                        isPlaying = false
                        errorText = "Unable to play this video format."
                        true
                    }
                    setVideoURI(Uri.parse(track.uri))
                    videoView = this
                }
            },
            update = {
                mediaPlayerRef?.isLooping = loopEnabled
            },
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center)
                .graphicsLayer {
                    scaleX = aspectMode.scale
                    scaleY = aspectMode.scale
                },
        )

        // Gesture layer (tap to toggle HUD, double-tap ±10s, drag left=brightness / right=volume)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(locked) {
                    detectTapGestures(
                        onTap = {
                            if (locked) {
                                controlsVisible = true
                            } else {
                                controlsVisible = !controlsVisible
                                interactionTick++
                            }
                        },
                        onDoubleTap = { offset ->
                            if (!locked) {
                                if (offset.x < size.width / 2f) {
                                    seekBy(-10_000L)
                                } else {
                                    seekBy(10_000L)
                                }
                            }
                        },
                    )
                }
                .pointerInput(locked) {
                    if (!locked) {
                        var isLeftSide = true
                        detectVerticalDragGestures(
                            onDragStart = { start ->
                                isLeftSide = start.x < size.width / 2f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val delta = -dragAmount / size.height.coerceAtLeast(1) * 1.4f
                                if (isLeftSide) {
                                    brightnessLevel = (brightnessLevel + delta).coerceIn(0.05f, 1.0f)
                                    activity?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = brightnessLevel
                                        win.attributes = lp
                                    }
                                    showBrightnessHud = true
                                } else {
                                    volumeLevel = (volumeLevel + delta).coerceIn(0f, 1f)
                                    val targetVol = (volumeLevel * maxVolume).toInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                    showVolumeHud = true
                                }
                            },
                        )
                    }
                },
        )

        // Buffering spinner
        if (isBuffering && errorText == null) {
            CircularProgressIndicator(
                color = Color(0xFFFFA58D),
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(46.dp)
                    .align(Alignment.Center),
            )
        }

        // Error state with Retry
        if (errorText != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1A1722).copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(errorText.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleSmall)
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFFA58D))
                        .clickable {
                            errorText = null
                            isBuffering = true
                            videoView?.setVideoURI(Uri.parse(track.uri))
                        }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Retry", color = Color(0xFF16111B), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Double-tap Seek Feedback badge
        AnimatedVisibility(
            visible = seekFeedback != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (seekFeedback?.startsWith("-") == true) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 40.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = seekFeedback.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }

        // Vertical Brightness HUD (left) — Butter Gold
        AnimatedVisibility(
            visible = showBrightnessHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 26.dp),
        ) {
            VerticalGestureMeter(
                icon = Icons.Rounded.BrightnessHigh,
                level = brightnessLevel,
                accent = PastelBento.Gold,
            )
        }

        // Vertical Volume HUD (right) — Sage Teal
        AnimatedVisibility(
            visible = showVolumeHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 26.dp),
        ) {
            VerticalGestureMeter(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                level = volumeLevel,
                accent = PastelBento.Teal,
            )
        }

        // Screen-locked minimal unlock pill
        if (locked) {
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                        .clickable {
                            locked = false
                            interactionTick++
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = Color(0xFFFFA58D), modifier = Modifier.size(18.dp))
                    Text("Tap to Unlock", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Full Custom Frosted Glass Cinema Controls
        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top scrim + bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                            ),
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("video_close_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close video",
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${track.album} · CINEMA VIDEO",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                            color = Color(0xFFFFC0AE),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    VideoGlassChip(
                        icon = Icons.Rounded.AspectRatio,
                        label = aspectMode.label,
                        onClick = {
                            val entries = VideoAspectMode.entries
                            aspectMode = entries[(entries.indexOf(aspectMode) + 1) % entries.size]
                            interactionTick++
                        },
                    )
                    IconButton(
                        onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                            interactionTick++
                        },
                    ) {
                        Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate screen", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { locked = true }) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = "Lock controls", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                // Center cinema transport buttons
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    if (hasMultipleVideos) {
                        GlassCircleButton(
                            icon = Icons.Rounded.SkipPrevious,
                            desc = "Previous video",
                            sizeDp = 48,
                            onClick = { onPrevVideo(); interactionTick++ },
                        )
                    }
                    GlassCircleButton(
                        icon = Icons.Rounded.Replay10,
                        desc = "Rewind 10 seconds",
                        sizeDp = 50,
                        onClick = { seekBy(-10_000L) },
                    )
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(PastelBento.Coral, PastelBento.Peach, PastelBento.Gold),
                                ),
                            )
                            .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                            .clickable { togglePlay() }
                            .testTag("video_play_pause_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause video" else "Play video",
                            tint = PastelBento.EspressoInk,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    GlassCircleButton(
                        icon = Icons.Rounded.Forward10,
                        desc = "Forward 10 seconds",
                        sizeDp = 50,
                        onClick = { seekBy(10_000L) },
                    )
                    if (hasMultipleVideos) {
                        GlassCircleButton(
                            icon = Icons.Rounded.SkipNext,
                            desc = "Next video",
                            sizeDp = 48,
                            onClick = { onNextVideo(); interactionTick++ },
                        )
                    }
                }

                // Bottom frosted scrubber & controls bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f)),
                            ),
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Slider(
                        value = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            val target = (frac * durationMs).toLong()
                            positionMs = target
                            videoView?.seekTo(target.toInt())
                            interactionTick++
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFFA58D),
                            activeTrackColor = Color(0xFFFFA58D),
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${LyricsParser.formatDuration(positionMs)}  /  ${LyricsParser.formatDuration(durationMs)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White.copy(alpha = 0.9f),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VideoGlassChip(
                                icon = Icons.Rounded.Repeat,
                                label = if (loopEnabled) "Loop On" else "Loop",
                                active = loopEnabled,
                                onClick = {
                                    loopEnabled = !loopEnabled
                                    mediaPlayerRef?.isLooping = loopEnabled
                                    interactionTick++
                                },
                            )
                            val sp = VIDEO_SPEEDS[speedIdx]
                            VideoGlassChip(
                                icon = null,
                                label = "${if (sp % 1f == 0f) sp.toInt().toString() else sp.toString()}x",
                                active = sp != 1.0f,
                                onClick = {
                                    speedIdx = (speedIdx + 1) % VIDEO_SPEEDS.size
                                    applySpeed(VIDEO_SPEEDS[speedIdx])
                                    interactionTick++
                                },
                            )
                        }
                    }
                    Text(
                        text = "Double-tap sides ±10s · Swipe left for brightness · Swipe right for volume",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.48f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    sizeDp: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.48f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun VideoGlassChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (active) Color(0xFFFFA58D).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f))
            .border(0.8.dp, if (active) Color(0xFFFFA58D) else Color.White.copy(alpha = 0.25f), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (active) Color(0xFFFFC1AE) else Color.White, modifier = Modifier.size(15.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = if (active) Color(0xFFFFC1AE) else Color.White,
        )
    }
}

@Composable
private fun VerticalGestureMeter(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    level: Float,
    accent: Color,
) {
    Column(
        modifier = Modifier
            .width(46.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(Color.Black.copy(alpha = 0.68f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(23.dp))
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(110.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(level.coerceIn(0.02f, 1f))
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent),
            )
        }
        Text(
            text = "${(level * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
        )
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
