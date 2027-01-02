package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.data.DeviceMediaScanner
import com.example.ui.components.HairlineScrubber
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TurntableDeck
import com.example.ui.screens.AccountStudioPanel
import com.example.ui.screens.AppOpenIntroScreen
import com.example.ui.screens.BottomSection
import com.example.ui.screens.CustomMusicPlayerScreen
import com.example.ui.screens.CustomThemeBuilderSheet
import com.example.ui.screens.EqualizerSheet
import com.example.ui.screens.ExploreArcScreen
import com.example.ui.screens.MinimalLyricsView
import com.example.ui.screens.MinimalUiState
import com.example.ui.screens.PlayerViewModel
import com.example.ui.screens.StreamUrlDialogMinimal
import com.example.ui.screens.StudioOptionsSheet
import com.example.ui.screens.UpNextQueuePanel
import com.example.ui.screens.VideoModalPlayer
import com.example.ui.theme.Studio
import com.example.ui.theme.StudioTheme
import java.io.File

@Composable
fun MinimalPlayerApp(viewModel: PlayerViewModel) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.statusMessage) {
        val msg = ui.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.dismissMessage()
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> viewModel.importMediaUris(uris, isVideo = false) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> viewModel.importMediaUris(uris, isVideo = true) }

    val lrcPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.importLyrics(uri) }

    // Zero-permission Android Photo Picker for custom player background photo
    val customPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) viewModel.importCustomThemePhoto(uri) }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val anyGranted = result.values.any { it }
        viewModel.onMediaPermissionResult(anyGranted)
    }

    var askedNotificationPermission by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.refreshPlaybackNotification()
        }
    }

    LaunchedEffect(ui.isPlaying) {
        if (ui.isPlaying && !askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val requestOrScanMedia: () -> Unit = {
        if (DeviceMediaScanner.hasAllMediaPermissions(context)) {
            viewModel.scanDeviceMedia(silentIfEmpty = false)
        } else {
            mediaPermissionLauncher.launch(DeviceMediaScanner.requiredMediaPermissions())
        }
    }

    BackHandler(
        enabled = ui.activeVideoTrack != null ||
            ui.queueExpanded ||
            (!ui.showIntro && ui.bottomSection != BottomSection.EXPLORE),
    ) {
        when {
            ui.activeVideoTrack != null -> viewModel.closeVideo()
            ui.queueExpanded -> viewModel.setQueueExpanded(false)
            else -> viewModel.setBottomSection(BottomSection.EXPLORE)
        }
    }

    StudioTheme(themeId = settings.themeId) {
        val c = Studio.colors
        val progress = (ui.positionMs.toFloat() / ui.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

        val bgBrush = if (ui.queueExpanded) {
            Brush.verticalGradient(
                0.0f to c.bgTop,
                0.30f to c.bgMid,
                0.42f to c.bgBottom,
                1.0f to c.bgBottom,
            )
        } else {
            Brush.verticalGradient(
                0.0f to c.bgTop,
                0.48f to c.bgMid,
                0.68f to c.bgBottom,
                1.0f to c.bgBottom,
            )
        }

        val ct = settings.customTheme
        val customPhotoActiveOnPlayer = ct.enabled &&
            ct.hasPhoto &&
            ui.bottomSection == BottomSection.DISCOVER &&
            !ui.queueExpanded
        val headerInk = if (customPhotoActiveOnPlayer && ct.isDarkGlass) Color(0xFFF7F5F2) else c.ink
        val headerSubInk = if (customPhotoActiveOnPlayer && ct.isDarkGlass) Color(0xFFD2CEC8) else c.inkSecondary.copy(alpha = 0.72f)

        Box(modifier = Modifier.fillMaxSize()) {
            // Main App Shell
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgBrush),
            ) {
                // Full-bleed user-uploaded custom photo behind the player
                if (customPhotoActiveOnPlayer && !ct.backgroundPhotoPath.isNullOrBlank()) {
                    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ct.blurDp > 0.5f) {
                        Modifier.blur(ct.blurDp.dp)
                    } else {
                        Modifier
                    }
                    AsyncImage(
                        model = File(ct.backgroundPhotoPath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(blurMod),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ct.scrimColor.copy(alpha = ct.dimAlpha)),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .widthIn(max = 540.dp)
                        .align(Alignment.TopCenter),
                ) {
                    // Header hidden on ExploreArcScreen because Explore has its own editorial header
                    if (ui.bottomSection != BottomSection.EXPLORE || ui.queueExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    when {
                                        ui.queueExpanded -> viewModel.setQueueExpanded(false)
                                        ui.bottomSection != BottomSection.EXPLORE -> viewModel.setBottomSection(BottomSection.EXPLORE)
                                    }
                                },
                                modifier = Modifier.testTag("header_back"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = headerInk,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = when {
                                        ui.bottomSection == BottomSection.ACCOUNT -> "STUDIO"
                                        ui.bottomSection == BottomSection.MUSIC -> "LYRICS"
                                        else -> "ALBUM"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 9.5.sp,
                                        letterSpacing = 1.6.sp,
                                    ),
                                    color = headerSubInk,
                                )
                                Text(
                                    text = when {
                                        ui.bottomSection == BottomSection.ACCOUNT -> "Account & Style"
                                        ui.bottomSection == BottomSection.MUSIC -> ui.currentTrack?.title ?: "Lyrics"
                                        else -> ui.currentTrack?.album ?: "Skyward Clay"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = headerInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(48.dp))
                        }
                    }

                    // Screen body
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AnimatedContent(
                            targetState = Pair(ui.bottomSection, ui.queueExpanded),
                            transitionSpec = {
                                if (targetState.second && !initialState.second) {
                                    (slideInVertically { it / 5 } + fadeIn(tween(220))) togetherWith fadeOut(tween(140))
                                } else {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                }
                            },
                            label = "screen_switch",
                        ) { (section, queueOpen) ->
                            when {
                                queueOpen -> {
                                    UpNextQueuePanel(
                                        tracks = tracks,
                                        currentTrack = ui.currentTrack,
                                        isPlaying = ui.isPlaying,
                                        progress = progress,
                                        onCollapse = { viewModel.setQueueExpanded(false) },
                                        onPlayTrack = { viewModel.playTrack(it) },
                                        onTogglePlay = viewModel::togglePlayPause,
                                        onPrev = viewModel::prevTrack,
                                        onNext = viewModel::nextTrack,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onDeleteTrack = viewModel::deleteTrack,
                                    )
                                }

                                section == BottomSection.EXPLORE -> {
                                    ExploreArcScreen(
                                        tracks = tracks,
                                        currentTrackId = ui.currentTrack?.id,
                                        onPlayTrack = { viewModel.playTrack(it, openPlayer = true) },
                                        onPlayVideo = { viewModel.openVideo(it) },
                                        onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                                        onImportVideo = { videoPicker.launch(arrayOf("video/*")) },
                                        onOpenUrlDialog = { viewModel.setShowUrlDialog(true) },
                                        mediaPermissionGranted = ui.mediaPermissionGranted,
                                        isScanningDevice = ui.isScanningDevice,
                                        onScanDeviceMedia = requestOrScanMedia,
                                    )
                                }

                                section == BottomSection.ACCOUNT -> {
                                    AccountStudioPanel(
                                        themeId = settings.themeId,
                                        useAlbumStyle = ui.useAlbumStyle,
                                        trackCount = tracks.size,
                                        onSelectTheme = viewModel::setTheme,
                                        onSetAlbumStyle = {
                                            viewModel.setAlbumStyle(it)
                                            viewModel.setBottomSection(BottomSection.DISCOVER)
                                        },
                                        onOpenEq = { viewModel.setShowEqSheet(true) },
                                        onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                                        onImportVideo = { videoPicker.launch(arrayOf("video/*")) },
                                        onImportLyrics = { lrcPicker.launch(arrayOf("*/*")) },
                                        onOpenUrl = { viewModel.setShowUrlDialog(true) },
                                        onReplayIntro = viewModel::replayIntro,
                                        onScanDeviceMedia = requestOrScanMedia,
                                        onOpenThemeBuilder = { viewModel.setShowThemeBuilder(true) },
                                    )
                                }

                                section == BottomSection.MUSIC -> {
                                    MinimalLyricsView(
                                        track = ui.currentTrack,
                                        positionMs = ui.positionMs,
                                        onSeekTo = viewModel::seekTo,
                                        onImportLrc = { lrcPicker.launch(arrayOf("*/*")) },
                                    )
                                }

                                else -> {
                                    CustomMusicPlayerScreen(
                                        ui = ui,
                                        tracks = tracks,
                                        nextTrack = nextPreview(tracks, ui.currentTrack),
                                        onToggleDeckMode = viewModel::setAlbumStyle,
                                        onPlayTrack = { viewModel.playTrack(it, openPlayer = false) },
                                        onTogglePlay = viewModel::togglePlayPause,
                                        onPrev = viewModel::prevTrack,
                                        onNext = viewModel::nextTrack,
                                        onSeek = viewModel::seekTo,
                                        onShuffle = viewModel::toggleShuffle,
                                        onCycleRepeat = viewModel::cycleRepeat,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onOpenEq = { viewModel.setShowEqSheet(true) },
                                        onCycleSpeed = viewModel::cycleSpeed,
                                        onOpenLyrics = { viewModel.setBottomSection(BottomSection.MUSIC) },
                                        onShare = {
                                            val title = ui.currentTrack?.title ?: "MoodClay"
                                            val artist = ui.currentTrack?.artist ?: "MoodClay Studio"
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, "Listening to $title — $artist on MoodClay")
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(share, "Share Track")) }
                                        },
                                        onExpandQueue = { viewModel.setQueueExpanded(true) },
                                        customTheme = settings.customTheme,
                                        onOpenThemeBuilder = { viewModel.setShowThemeBuilder(true) },
                                    )
                                }
                            }
                        }
                    }

                    // Bottom 4-tab bar: Player | Explore | Lyrics | Account
                    ReferenceBottomBar(
                        selected = ui.bottomSection,
                        onSelect = viewModel::setBottomSection,
                        customAccent = if (customPhotoActiveOnPlayer) ct.accentColor else null,
                        forceDarkGlass = customPhotoActiveOnPlayer && ct.isDarkGlass,
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 72.dp),
                )
            }

            // Flagship obsidian studio-stage App Open Intro
            AnimatedVisibility(
                visible = ui.showIntro,
                enter = fadeIn(tween(300)),
                exit = fadeOut(tween(420)),
            ) {
                val summary = if (ui.deviceAudioCount > 0 || ui.deviceVideoCount > 0) {
                    "${ui.deviceAudioCount} songs · ${ui.deviceVideoCount} videos"
                } else {
                    null
                }
                AppOpenIntroScreen(
                    onGetStarted = viewModel::dismissIntro,
                    mediaPermissionGranted = ui.mediaPermissionGranted,
                    isScanningDevice = ui.isScanningDevice,
                    mediaSummary = summary,
                    onScanDeviceMedia = requestOrScanMedia,
                    onOpenSection = { section ->
                        viewModel.dismissIntro()
                        viewModel.setBottomSection(section)
                    },
                    onOpenVinyl = {
                        viewModel.dismissIntro()
                        viewModel.setAlbumStyle(false)
                        viewModel.setBottomSection(BottomSection.DISCOVER)
                    },
                    onOpenEq = {
                        viewModel.dismissIntro()
                        viewModel.setBottomSection(BottomSection.DISCOVER)
                        viewModel.setShowEqSheet(true)
                    },
                )
            }

            // Full-screen custom gesture Cinema Video Player overlay
            val videoTrack = ui.activeVideoTrack
            if (videoTrack != null) {
                VideoModalPlayer(
                    track = videoTrack,
                    hasMultipleVideos = tracks.count { it.isVideo } > 1,
                    onPrevVideo = viewModel::prevVideo,
                    onNextVideo = viewModel::nextVideo,
                    onClose = viewModel::closeVideo,
                )
            }

            if (ui.showEqSheet) {
                EqualizerSheet(
                    eqBands = ui.eqBands,
                    selectedPreset = ui.selectedPreset,
                    bassBoost = ui.bassBoost,
                    speed = ui.speed,
                    sleepMinutesLeft = ui.sleepMinutesLeft,
                    onSelectPreset = viewModel::selectEqPreset,
                    onBandChange = viewModel::setEqBand,
                    onBassBoostChange = viewModel::setBassBoost,
                    onSpeedChange = viewModel::setSpeed,
                    onSleepTimer = viewModel::setSleepTimer,
                    onDismiss = { viewModel.setShowEqSheet(false) },
                )
            }

            if (ui.showStudioSheet) {
                StudioOptionsSheet(
                    themeId = settings.themeId,
                    isAlbumStyle = ui.useAlbumStyle,
                    onSelectTheme = viewModel::setTheme,
                    onToggleStyle = viewModel::setAlbumStyle,
                    onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                    onImportVideo = { videoPicker.launch(arrayOf("video/*")) },
                    onImportLyrics = { lrcPicker.launch(arrayOf("*/*")) },
                    onOpenUrlDialog = { viewModel.setShowUrlDialog(true) },
                    onDismiss = { viewModel.setShowStudioSheet(false) },
                )
            }

            if (ui.showThemeBuilder) {
                CustomThemeBuilderSheet(
                    config = settings.customTheme,
                    currentTrack = ui.currentTrack,
                    onPickPhoto = {
                        customPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onRemovePhoto = viewModel::removeCustomThemePhoto,
                    onUpdate = viewModel::updateCustomTheme,
                    onReset = viewModel::resetCustomTheme,
                    onDismiss = { viewModel.setShowThemeBuilder(false) },
                )
            }

            if (ui.showUrlDialog) {
                StreamUrlDialogMinimal(
                    onDismiss = { viewModel.setShowUrlDialog(false) },
                    onAdd = { title, url, mood ->
                        viewModel.addStreamUrl(title, url, mood)
                        viewModel.setShowUrlDialog(false)
                    },
                )
            }
        }
    }
}

@Composable
private fun ReferencePastelPlayerScreen(
    ui: MinimalUiState,
    nextTrack: Track?,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onRepeatOne: () -> Unit,
    onShare: () -> Unit,
    onExpandQueue: () -> Unit,
) {
    val c = Studio.colors
    val track = ui.currentTrack

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(4.dp)
                .clip(CircleShape)
                .background(c.surface.copy(alpha = 0.85f)),
        )

        TrackArtwork(
            track = track,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(4.dp),
                    ambientColor = c.accent.copy(alpha = 0.25f),
                    spotColor = Color(0xFFB57C76).copy(alpha = 0.22f),
                ),
            shape = RoundedCornerShape(4.dp),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(
                text = track?.title ?: "Sunbeam Islands",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track?.artist ?: "MoodClay Studio",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = c.inkSecondary,
                maxLines = 1,
            )
        }

        PlayerFooterControls(
            ui = ui,
            nextTrack = nextTrack,
            onTogglePlay = onTogglePlay,
            onPrev = onPrev,
            onNext = onNext,
            onSeek = onSeek,
            onShuffle = onShuffle,
            onRepeat = onRepeat,
            onRepeatOne = onRepeatOne,
            onShare = onShare,
            onExpandQueue = onExpandQueue,
        )
    }
}

@Composable
private fun PlayerFooterControls(
    ui: MinimalUiState,
    nextTrack: Track?,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onRepeatOne: () -> Unit,
    onShare: () -> Unit,
    onExpandQueue: () -> Unit,
) {
    val c = Studio.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HairlineScrubber(
            positionMs = ui.positionMs,
            durationMs = ui.durationMs,
            onSeek = onSeek,
            activeColor = c.accent,
            showTimestamps = true,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrev, modifier = Modifier.testTag("prev_button")) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = c.ink, modifier = Modifier.size(26.dp))
            }

            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(c.accentHalo),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(c.accentSoft)
                        .clickable(onClick = onTogglePlay)
                        .testTag("play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (ui.isPlaying) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = c.ink, modifier = Modifier.size(24.dp))
                    } else {
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val tri = Path().apply {
                                moveTo(size.width * 0.24f, size.height * 0.14f)
                                lineTo(size.width * 0.88f, size.height * 0.50f)
                                lineTo(size.width * 0.24f, size.height * 0.86f)
                                close()
                            }
                            drawPath(
                                tri,
                                color = c.ink,
                                style = Stroke(width = 1.9.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onNext, modifier = Modifier.testTag("next_button")) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = c.ink, modifier = Modifier.size(26.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onShuffle) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (ui.shuffle) c.accent else c.ink, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onRepeatOne) {
                Icon(Icons.Rounded.RepeatOne, contentDescription = "Repeat one", tint = if (ui.repeatMode == RepeatMode.ONE) c.accent else c.ink, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onRepeat) {
                Icon(Icons.Rounded.Repeat, contentDescription = "Repeat all", tint = if (ui.repeatMode == RepeatMode.ALL) c.ink else c.inkMuted, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.IosShare, contentDescription = "Share track", tint = c.ink, modifier = Modifier.size(19.dp))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onExpandQueue)
                .padding(top = 2.dp, bottom = 8.dp)
                .testTag("expand_queue_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Up Next",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = c.ink,
                )
                Text(
                    text = nextTrack?.title ?: "Lanterns Under Aurora",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = c.inkMuted,
                    maxLines = 1,
                )
            }
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Expand Up Next", tint = c.ink, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ReferenceBottomBar(
    selected: BottomSection,
    onSelect: (BottomSection) -> Unit,
    customAccent: Color? = null,
    forceDarkGlass: Boolean = false,
) {
    val c = Studio.colors
    val isDark = forceDarkGlass || c.id.isDark
    val barInk = if (forceDarkGlass) Color(0xFFF7F5F2) else c.ink
    val barMuted = if (forceDarkGlass) Color(0xFFC9C4BC) else c.inkMuted
    val pillAccent = customAccent ?: Color(0xFFF7BAC6)
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (forceDarkGlass) Color(0xFF1A1B22).copy(alpha = 0.42f)
                else Color.White.copy(alpha = if (isDark) 0.14f else 0.42f),
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (isDark) 0.28f else 0.80f),
                shape = RoundedCornerShape(28.dp),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            BottomSection.entries.forEach { sec ->
                val active = sec == selected
                val icon: ImageVector = when (sec) {
                    BottomSection.DISCOVER -> if (active) Icons.Rounded.Home else Icons.Outlined.Home
                    BottomSection.EXPLORE -> if (active) Icons.Rounded.Explore else Icons.Outlined.Explore
                    BottomSection.MUSIC -> if (active) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
                    BottomSection.ACCOUNT -> if (active) Icons.Rounded.Person else Icons.Outlined.Person
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (active) pillAccent.copy(alpha = 0.48f) else Color.Transparent,
                        )
                        .clickable { onSelect(sec) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = sec.label,
                        tint = if (active) barInk else barMuted,
                        modifier = Modifier.size(21.dp),
                    )
                    Text(
                        text = sec.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (active) barInk else barMuted,
                    )
                }
            }
        }
    }
}

private fun nextPreview(tracks: List<Track>, current: Track?): Track? {
    if (tracks.isEmpty()) return null
    val idx = tracks.indexOfFirst { it.id == current?.id }
    return tracks[(idx + 1) % tracks.size]
}
