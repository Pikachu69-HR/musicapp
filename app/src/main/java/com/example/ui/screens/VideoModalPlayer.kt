package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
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

private enum class VideoAspectMode(val label: String) {
    FIT("FIT"),
    FILL("FILL"),
    WIDE("WIDE"),
}

private val VIDEO_SPEEDS = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)

/**
 * Custom iOS 26 Liquid Glass Video Player backed by TextureView + MediaPlayer.
 * Using TextureView ensures video frames ALWAYS composite properly inside Jetpack Compose
 * (fixing audio-only / black-screen bugs seen with SurfaceView/VideoView overlays).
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

    val glassPink = Color(0xFFF7BAC6)
    val glassBlush = Color(0xFFFCE2E7)
    val glassBorderBrush = remember {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.16f)),
        )
    }
    val glassFillBrush = remember {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.10f)),
        )
    }

    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var activeSurface by remember { mutableStateOf<Surface?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }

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
    var retryToken by remember { mutableIntStateOf(0) }

    // Gesture HUD overlays
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var showBrightnessHud by remember { mutableStateOf(false) }
    var brightnessLevel by remember { mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.55f) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var volumeLevel by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var interactionTick by remember { mutableIntStateOf(0) }

    fun applyTransform(view: TextureView?, vw: Int, vh: Int, mode: VideoAspectMode) {
        if (view == null || vw <= 0 || vh <= 0) return
        val viewW = view.width.toFloat()
        val viewH = view.height.toFloat()
        if (viewW <= 0f || viewH <= 0f) return

        val videoRatio = vw.toFloat() / vh.toFloat()
        val viewRatio = viewW / viewH

        val (scaleX, scaleY) = when (mode) {
            VideoAspectMode.FIT -> {
                if (videoRatio > viewRatio) {
                    1f to (viewRatio / videoRatio)
                } else {
                    (videoRatio / viewRatio) to 1f
                }
            }
            VideoAspectMode.FILL -> {
                if (videoRatio > viewRatio) {
                    (videoRatio / viewRatio) to 1f
                } else {
                    1f to (viewRatio / videoRatio)
                }
            }
            VideoAspectMode.WIDE -> {
                val baseX = if (videoRatio > viewRatio) 1f else (videoRatio / viewRatio)
                val baseY = if (videoRatio > viewRatio) (viewRatio / videoRatio) else 1f
                (baseX * 1.24f) to (baseY * 1.24f)
            }
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        view.setTransform(matrix)
    }

    fun releasePlayer() {
        runCatching {
            mediaPlayerRef?.setSurface(null)
            mediaPlayerRef?.stop()
        }
        runCatching {
            mediaPlayerRef?.reset()
            mediaPlayerRef?.release()
        }
        mediaPlayerRef = null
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

    // Properly load & attach MediaPlayer whenever track or TextureView Surface is ready
    LaunchedEffect(track.id, activeSurface, retryToken) {
        val surface = activeSurface ?: return@LaunchedEffect
        releasePlayer()
        errorText = null
        isBuffering = true
        positionMs = 0L
        durationMs = track.durationMs.coerceAtLeast(1000L)
        videoWidth = 0
        videoHeight = 0

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build(),
                )
                setSurface(surface)
                isLooping = loopEnabled
                setOnVideoSizeChangedListener { _, w, h ->
                    if (w > 0 && h > 0) {
                        videoWidth = w
                        videoHeight = h
                        applyTransform(textureViewRef, w, h, aspectMode)
                    }
                }
                setOnPreparedListener { player ->
                    val vw = player.videoWidth
                    val vh = player.videoHeight
                    if (vw > 0 && vh > 0) {
                        videoWidth = vw
                        videoHeight = vh
                        applyTransform(textureViewRef, vw, vh, aspectMode)
                    }
                    durationMs = player.duration.toLong().coerceAtLeast(track.durationMs.coerceAtLeast(1000L))
                    isBuffering = false
                    errorText = null
                    player.start()
                    isPlaying = true
                    applySpeed(VIDEO_SPEEDS[speedIdx])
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

                val parsed = Uri.parse(track.uri)
                when {
                    track.uri.startsWith("http://") || track.uri.startsWith("https://") -> setDataSource(track.uri)
                    track.uri.startsWith("file://") -> setDataSource(parsed.path ?: track.uri)
                    else -> setDataSource(context, parsed)
                }
                prepareAsync()
            }
            mediaPlayerRef = mp
        } catch (e: Exception) {
            isBuffering = false
            isPlaying = false
            errorText = "Could not open video: ${e.localizedMessage ?: "Unsupported file"}"
        }
    }

    LaunchedEffect(aspectMode, videoWidth, videoHeight) {
        applyTransform(textureViewRef, videoWidth, videoHeight, aspectMode)
    }

    LaunchedEffect(loopEnabled) {
        runCatching { mediaPlayerRef?.isLooping = loopEnabled }
    }

    DisposableEffect(Unit) {
        onDispose {
            releasePlayer()
            runCatching { activeSurface?.release() }
            activeSurface = null
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Smooth playback position polling
    LaunchedEffect(isPlaying, track.id) {
        while (true) {
            val mp = mediaPlayerRef
            if (mp != null) {
                val playingNow = runCatching { mp.isPlaying }.getOrDefault(false)
                if (playingNow) {
                    positionMs = runCatching { mp.currentPosition.toLong() }.getOrDefault(positionMs).coerceAtLeast(0L)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                    if (dur > 0L) durationMs = dur
                }
            }
            delay(200L)
        }
    }

    // Auto-hide glass controls after 3.4s while playing
    LaunchedEffect(controlsVisible, isPlaying, interactionTick, locked) {
        if (controlsVisible && isPlaying && !locked) {
            delay(3400L)
            controlsVisible = false
        }
    }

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

    fun seekBy(deltaMs: Long) {
        val mp = mediaPlayerRef ?: return
        val cur = runCatching { mp.currentPosition.toLong() }.getOrDefault(positionMs)
        val target = (cur + deltaMs).coerceIn(0L, durationMs)
        runCatching { mp.seekTo(target.toInt()) }
        positionMs = target
        seekFeedback = if (deltaMs > 0) "+10s" else "-10s"
        interactionTick++
    }

    fun togglePlay() {
        val mp = mediaPlayerRef ?: return
        val currentlyPlaying = runCatching { mp.isPlaying }.getOrDefault(false)
        if (currentlyPlaying) {
            runCatching { mp.pause() }
            isPlaying = false
        } else {
            runCatching { mp.start() }
            isPlaying = true
            applySpeed(VIDEO_SPEEDS[speedIdx])
        }
        interactionTick++
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0F)),
    ) {
        // Hardware-composited TextureView (renders cleanly inside Compose — no black/audio-only surface!)
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = true
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            activeSurface = Surface(st)
                            applyTransform(this@apply, videoWidth, videoHeight, aspectMode)
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                            applyTransform(this@apply, videoWidth, videoHeight, aspectMode)
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            runCatching { mediaPlayerRef?.setSurface(null) }
                            runCatching { activeSurface?.release() }
                            activeSurface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                    textureViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Gesture Layer (tap HUD, double-tap ±10s, vertical drag left=brightness / right=volume)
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
                                if (offset.x < size.width / 2f) seekBy(-10_000L) else seekBy(10_000L)
                            }
                        },
                    )
                }
                .pointerInput(locked) {
                    if (!locked) {
                        var isLeftSide = true
                        detectVerticalDragGestures(
                            onDragStart = { start -> isLeftSide = start.x < size.width / 2f },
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

        // Buffering spinner inside subtle frosted halo
        if (isBuffering && errorText == null) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, glassBorderBrush, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = glassPink,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        // Translucent glass error card with Retry
        if (errorText != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF14151C).copy(alpha = 0.56f))
                    .border(1.1.dp, glassBorderBrush, RoundedCornerShape(26.dp))
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(errorText.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleSmall)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(glassPink.copy(alpha = 0.72f))
                        .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(21.dp))
                        .clickable { retryToken++ }
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Retry", color = PastelBento.EspressoInk, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Double-tap Seek Glass Badge
        AnimatedVisibility(
            visible = seekFeedback != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (seekFeedback?.startsWith("-") == true) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 36.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(glassFillBrush)
                    .border(1.2.dp, glassBorderBrush, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = seekFeedback.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }

        // Vertical Brightness Glass HUD (left)
        AnimatedVisibility(
            visible = showBrightnessHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 22.dp),
        ) {
            VerticalGestureMeter(
                icon = Icons.Rounded.BrightnessHigh,
                level = brightnessLevel,
                accent = PastelBento.Gold,
            )
        }

        // Vertical Volume Glass HUD (right)
        AnimatedVisibility(
            visible = showVolumeHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 22.dp),
        ) {
            VerticalGestureMeter(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                level = volumeLevel,
                accent = PastelBento.Teal,
            )
        }

        // Screen-locked minimal unlock glass pill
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
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(glassFillBrush)
                        .border(1.dp, glassBorderBrush, RoundedCornerShape(24.dp))
                        .clickable {
                            locked = false
                            interactionTick++
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = glassPink, modifier = Modifier.size(18.dp))
                    Text("Tap to Unlock", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // FULL iOS 26 LIQUID GLASS TRANSPARENT FLOATING CONTROLS
        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Floating translucent glass top capsule
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(glassFillBrush)
                        .border(1.dp, glassBorderBrush, RoundedCornerShape(26.dp))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("video_close_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close video",
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(glassPink.copy(alpha = 0.42f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "GLASS VIDEO",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = Color.White,
                                )
                            }
                            Text(
                                text = track.album,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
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
                        Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate screen", tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { locked = true }) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = "Lock controls", tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                }

                // Center iOS 26 Liquid Glass transport controls
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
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
                    // Translucent halka-pink frosted Liquid Glass Play/Pause Button
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(glassPink.copy(alpha = 0.24f))
                            .border(0.9.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            glassPink.copy(alpha = 0.56f),
                                            glassBlush.copy(alpha = 0.30f),
                                        ),
                                    ),
                                )
                                .border(1.4.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .clickable { togglePlay() }
                                .testTag("video_play_pause_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause video" else "Play video",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp),
                            )
                        }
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

                // Floating translucent glass bottom dock
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(glassFillBrush)
                        .border(1.1.dp, glassBorderBrush, RoundedCornerShape(28.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Slider(
                        value = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            val target = (frac * durationMs).toLong()
                            positionMs = target
                            runCatching { mediaPlayerRef?.seekTo(target.toInt()) }
                            interactionTick++
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = glassPink,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f),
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
                            color = Color.White.copy(alpha = 0.94f),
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
                                    runCatching { mediaPlayerRef?.isLooping = loopEnabled }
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
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Double-tap sides ±10s · Swipe left for brightness · Swipe right for volume",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.65f),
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
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.58f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(25.dp))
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
            .background(if (active) Color(0xFFF7BAC6).copy(alpha = 0.44f) else Color.White.copy(alpha = 0.18f))
            .border(0.9.dp, if (active) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.40f), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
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
            .width(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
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
                .background(Color.White.copy(alpha = 0.26f)),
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
