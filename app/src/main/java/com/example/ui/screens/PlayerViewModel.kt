package com.example.ui.screens

import android.app.Application
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEngine
import com.example.audio.DemoTrackSynthesizer
import com.example.data.DeviceMediaScanner
import com.example.data.PlayerSettings
import com.example.data.SettingsRepository
import com.example.data.db.MoodClayDatabase
import com.example.data.db.toEntity
import com.example.model.CustomThemeConfig
import com.example.model.EqPreset
import com.example.model.MoodType
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.service.PlaybackController
import com.example.ui.theme.ClayThemeId
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class TopPage(val label: String) {
    DISCOVER("Discover"),
    SONG("Song"),
    LYRICS("Lyrics"),
}

enum class BottomSection(val label: String) {
    DISCOVER("Player"),
    EXPLORE("Explore"),
    MUSIC("Lyrics"),
    ACCOUNT("Account"),
}

data class MinimalUiState(
    val showIntro: Boolean = true,
    val activeVideoTrack: Track? = null,
    val topPage: TopPage = TopPage.SONG,
    val bottomSection: BottomSection = BottomSection.EXPLORE,
    val useAlbumStyle: Boolean = true,
    val queueExpanded: Boolean = false,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 24_000L,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val eqEnabled: Boolean = false,
    val eqBands: List<Float> = EqPreset.CLAY_POP.bandLevels,
    val selectedPreset: EqPreset? = EqPreset.CLAY_POP,
    val bassBoost: Float = 0.25f,
    val speed: Float = 1.0f,
    val sleepMinutesLeft: Int = 0,
    val searchQuery: String = "",
    val showEqSheet: Boolean = false,
    val showStudioSheet: Boolean = false,
    val showThemeBuilder: Boolean = false,
    val showUrlDialog: Boolean = false,
    val statusMessage: String? = null,
    val mediaPermissionGranted: Boolean = false,
    val isScanningDevice: Boolean = false,
    val deviceAudioCount: Int = 0,
    val deviceVideoCount: Int = 0,
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val db = MoodClayDatabase.getInstance(application)
    private val trackDao = db.trackDao()
    private val settingsRepo = SettingsRepository(application)
    private val audioEngine = AudioEngine(application)

    val settings: StateFlow<PlayerSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerSettings())

    val tracks: StateFlow<List<Track>> = trackDao.observeAllTracks()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(MinimalUiState())
    val uiState: StateFlow<MinimalUiState> = _uiState.asStateFlow()

    private var sleepDeadlineMs: Long = 0L

    init {
        audioEngine.setEqBands(EqPreset.FLAT.bandLevels)
        audioEngine.setBassBoost(0f)
        audioEngine.setVolume(0.95f)

        // Wire MediaSession Notification & Home Screen Glass Widget callbacks
        PlaybackController.onTogglePlay = { togglePlayPause() }
        PlaybackController.onPrev = { prevTrack() }
        PlaybackController.onNext = { nextTrack() }
        PlaybackController.onSeek = { pos -> seekTo(pos) }
        PlaybackController.onStop = {
            audioEngine.pause()
            _uiState.update { it.copy(isPlaying = false) }
        }

        audioEngine.onPrepared = { dur ->
            val safeDur = dur.coerceAtLeast(1000L)
            _uiState.update { it.copy(durationMs = safeDur) }
            val s = _uiState.value
            PlaybackController.syncAudioState(
                context = application,
                track = s.currentTrack,
                isPlaying = s.isPlaying,
                positionMs = s.positionMs,
                durationMs = safeDur,
                speed = s.speed,
                startServiceIfActive = s.isPlaying,
            )
        }
        audioEngine.onCompleted = { handleCompleted() }
        audioEngine.onError = { msg ->
            _uiState.update { it.copy(isPlaying = false, statusMessage = msg) }
            PlaybackController.syncAudioState(
                context = application,
                track = _uiState.value.currentTrack,
                isPlaying = false,
                positionMs = _uiState.value.positionMs,
                durationMs = _uiState.value.durationMs,
                speed = _uiState.value.speed,
                startServiceIfActive = false,
            )
        }

        // Seed 6 original musical mood tracks on first launch
        viewModelScope.launch {
            val demos = DemoTrackSynthesizer.ensureDemoTracks(application)
            if (trackDao.count() == 0) {
                trackDao.insertTracks(demos.map { it.toEntity() })
            }
            delay(80)
            val first = tracks.value.firstOrNull { !it.isVideo } ?: demos.firstOrNull()
            if (first != null && _uiState.value.currentTrack == null) {
                _uiState.update { it.copy(currentTrack = first, durationMs = first.durationMs) }
                PlaybackController.syncAudioState(
                    context = application,
                    track = first,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = first.durationMs,
                    speed = 1.0f,
                    startServiceIfActive = false,
                )
            }
            val hasPerm = DeviceMediaScanner.hasAnyMediaPermission(application)
            _uiState.update { it.copy(mediaPermissionGranted = hasPerm) }
            if (hasPerm) {
                scanDeviceMedia(silentIfEmpty = true)
            }
        }

        // Lag-free position poll: updates smoothly at 120ms ONLY while playing!
        viewModelScope.launch {
            while (true) {
                val s = _uiState.value
                if (s.isPlaying) {
                    val pos = audioEngine.currentPositionMs.coerceAtLeast(0L)
                    var minsLeft = s.sleepMinutesLeft
                    if (sleepDeadlineMs > 0L) {
                        val rem = sleepDeadlineMs - System.currentTimeMillis()
                        if (rem <= 0L) {
                            sleepDeadlineMs = 0L
                            minsLeft = 0
                            audioEngine.pause()
                            _uiState.update { it.copy(isPlaying = false, sleepMinutesLeft = 0, statusMessage = "Sleep timer paused playback") }
                            delay(250L)
                            continue
                        } else {
                            minsLeft = ((rem / 60_000L) + 1L).toInt()
                        }
                    }
                    if (pos != s.positionMs || minsLeft != s.sleepMinutesLeft) {
                        _uiState.update { it.copy(positionMs = pos, sleepMinutesLeft = minsLeft) }
                    }
                    delay(250L)
                } else {
                    delay(500L)
                }
            }
        }
    }

    fun setTopPage(page: TopPage) = _uiState.update {
        it.copy(
            topPage = page,
            bottomSection = if (page == TopPage.DISCOVER) BottomSection.DISCOVER else BottomSection.MUSIC,
            queueExpanded = false,
        )
    }

    fun setBottomSection(section: BottomSection) = _uiState.update {
        it.copy(
            bottomSection = section,
            topPage = when (section) {
                BottomSection.DISCOVER -> TopPage.SONG
                BottomSection.MUSIC -> TopPage.LYRICS
                else -> it.topPage
            },
            queueExpanded = false,
        )
    }

    fun dismissIntro() = _uiState.update { it.copy(showIntro = false, bottomSection = BottomSection.EXPLORE) }
    fun replayIntro() = _uiState.update { it.copy(showIntro = true) }
    fun openVideo(track: Track) {
        audioEngine.pause()
        PlaybackController.stopNotification(getApplication())
        _uiState.update { it.copy(isPlaying = false, activeVideoTrack = track) }
    }
    fun closeVideo() = _uiState.update { it.copy(activeVideoTrack = null) }

    fun nextVideo() {
        val videos = tracks.value.filter { it.isVideo }
        if (videos.size <= 1) return
        val curIdx = videos.indexOfFirst { it.id == _uiState.value.activeVideoTrack?.id }
        val next = videos[(curIdx + 1) % videos.size]
        _uiState.update { it.copy(activeVideoTrack = next, currentTrack = next) }
    }

    fun prevVideo() {
        val videos = tracks.value.filter { it.isVideo }
        if (videos.size <= 1) return
        val curIdx = videos.indexOfFirst { it.id == _uiState.value.activeVideoTrack?.id }.coerceAtLeast(0)
        val prev = videos[(curIdx - 1 + videos.size) % videos.size]
        _uiState.update { it.copy(activeVideoTrack = prev, currentTrack = prev) }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val cur = _uiState.value.speed
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - cur) < 0.05f }
        setSpeed(speeds[(idx + 1) % speeds.size])
    }

    fun onMediaPermissionResult(granted: Boolean) {
        val hasPerm = granted || DeviceMediaScanner.hasAnyMediaPermission(getApplication())
        _uiState.update { it.copy(mediaPermissionGranted = hasPerm) }
        if (hasPerm) {
            scanDeviceMedia(silentIfEmpty = false)
        } else {
            _uiState.update { it.copy(statusMessage = "Media permission denied — you can still import files manually") }
        }
    }

    fun scanDeviceMedia(silentIfEmpty: Boolean = false) {
        val app = getApplication<Application>()
        if (!DeviceMediaScanner.hasAnyMediaPermission(app)) {
            _uiState.update { it.copy(mediaPermissionGranted = false) }
            return
        }
        if (_uiState.value.isScanningDevice) return
        _uiState.update { it.copy(isScanningDevice = true, mediaPermissionGranted = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val scanned = DeviceMediaScanner.scanAllMedia(app)
                val existingUris = trackDao.getAllUris().toHashSet()
                val newItems = scanned.tracks.filter { it.uri !in existingUris }
                if (newItems.isNotEmpty()) {
                    trackDao.insertTracks(newItems.map { it.toEntity() })
                }
                Triple(scanned.audioCount, scanned.videoCount, newItems.size)
            }
            val (audioCount, videoCount, addedCount) = result
            val msg = when {
                addedCount > 0 -> "Loaded $audioCount songs & $videoCount videos ($addedCount new)"
                !silentIfEmpty -> "Library synced: $audioCount songs & $videoCount videos"
                else -> null
            }
            _uiState.update {
                it.copy(
                    isScanningDevice = false,
                    deviceAudioCount = audioCount,
                    deviceVideoCount = videoCount,
                    statusMessage = msg ?: it.statusMessage,
                )
            }
        }
    }

    fun setAlbumStyle(useAlbum: Boolean) = _uiState.update { it.copy(useAlbumStyle = useAlbum) }
    fun setQueueExpanded(expanded: Boolean) = _uiState.update {
        it.copy(queueExpanded = expanded)
    }
    fun setShowEqSheet(show: Boolean) = _uiState.update { it.copy(showEqSheet = show) }
    fun setShowStudioSheet(show: Boolean) = _uiState.update { it.copy(showStudioSheet = show) }
    fun setShowThemeBuilder(show: Boolean) = _uiState.update { it.copy(showThemeBuilder = show) }
    fun setShowUrlDialog(show: Boolean) = _uiState.update { it.copy(showUrlDialog = show) }
    fun setSearchQuery(q: String) = _uiState.update { it.copy(searchQuery = q) }
    fun dismissMessage() = _uiState.update { it.copy(statusMessage = null) }

    fun playTrack(track: Track, openPlayer: Boolean = true) {
        if (track.isVideo) {
            openVideo(track)
            return
        }
        val safeDur = track.durationMs.coerceAtLeast(1000L)
        _uiState.update {
            it.copy(
                currentTrack = track,
                isPlaying = true,
                positionMs = 0L,
                durationMs = safeDur,
                topPage = if (openPlayer) TopPage.SONG else it.topPage,
                bottomSection = if (openPlayer) BottomSection.DISCOVER else it.bottomSection,
                queueExpanded = if (openPlayer) false else it.queueExpanded,
            )
        }
        audioEngine.loadAndPlay(track, startPlaying = true)
        PlaybackController.syncAudioState(
            context = getApplication(),
            track = track,
            isPlaying = true,
            positionMs = 0L,
            durationMs = safeDur,
            speed = _uiState.value.speed,
            startServiceIfActive = true,
        )
    }

    fun togglePlayPause() {
        val s = _uiState.value
        val track = s.currentTrack?.takeIf { !it.isVideo }
            ?: tracks.value.firstOrNull { !it.isVideo }?.also { playTrack(it) }
            ?: return
        if (s.isPlaying) {
            audioEngine.pause()
            _uiState.update { it.copy(isPlaying = false) }
            PlaybackController.syncAudioState(
                context = getApplication(),
                track = track,
                isPlaying = false,
                positionMs = audioEngine.currentPositionMs,
                durationMs = s.durationMs,
                speed = s.speed,
                startServiceIfActive = true,
            )
        } else {
            val resumed = audioEngine.play()
            if (!resumed) audioEngine.loadAndPlay(track, startPlaying = true)
            _uiState.update { it.copy(isPlaying = true) }
            PlaybackController.syncAudioState(
                context = getApplication(),
                track = track,
                isPlaying = true,
                positionMs = audioEngine.currentPositionMs,
                durationMs = s.durationMs,
                speed = s.speed,
                startServiceIfActive = true,
            )
        }
    }

    fun seekTo(ms: Long) {
        val s = _uiState.value
        val clamped = ms.coerceIn(0L, s.durationMs.coerceAtLeast(1000L))
        audioEngine.seekTo(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
        PlaybackController.syncAudioState(
            context = getApplication(),
            track = s.currentTrack,
            isPlaying = s.isPlaying,
            positionMs = clamped,
            durationMs = s.durationMs,
            speed = s.speed,
            startServiceIfActive = s.isPlaying,
        )
    }

    fun nextTrack() {
        val list = tracks.value.filter { !it.isVideo }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == _uiState.value.currentTrack?.id }
        val next = if (_uiState.value.shuffle && list.size > 1) {
            list.filter { it.id != _uiState.value.currentTrack?.id }.random()
        } else {
            list[(idx + 1) % list.size]
        }
        playTrack(next, openPlayer = false)
    }

    fun prevTrack() {
        val s = _uiState.value
        if (s.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val list = tracks.value.filter { !it.isVideo }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == s.currentTrack?.id }.coerceAtLeast(0)
        playTrack(list[(idx - 1 + list.size) % list.size], openPlayer = false)
    }

    private fun handleCompleted() {
        when (_uiState.value.repeatMode) {
            RepeatMode.ONE -> _uiState.value.currentTrack?.let { playTrack(it, openPlayer = false) }
            RepeatMode.ALL -> nextTrack()
            RepeatMode.OFF -> _uiState.update { it.copy(isPlaying = false, positionMs = 0L) }
        }
    }

    fun toggleShuffle() = _uiState.update { it.copy(shuffle = !it.shuffle) }

    fun cycleRepeat() = _uiState.update {
        val next = when (it.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        it.copy(repeatMode = next)
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val fav = !track.isFavorite
            trackDao.setFavorite(track.id, fav)
            if (_uiState.value.currentTrack?.id == track.id) {
                _uiState.update { it.copy(currentTrack = track.copy(isFavorite = fav)) }
            }
        }
    }

    fun deleteTrack(track: Track) {
        viewModelScope.launch {
            trackDao.deleteById(track.id)
            if (_uiState.value.currentTrack?.id == track.id) {
                audioEngine.pause()
                _uiState.update { it.copy(currentTrack = null, isPlaying = false) }
            }
        }
    }

    fun toggleEqEnabled() {
        val next = !_uiState.value.eqEnabled
        if (next) {
            audioEngine.setEqBands(_uiState.value.eqBands)
            audioEngine.setBassBoost(_uiState.value.bassBoost)
        } else {
            audioEngine.setEqBands(EqPreset.FLAT.bandLevels)
            audioEngine.setBassBoost(0f)
        }
        _uiState.update { it.copy(eqEnabled = next) }
    }

    fun selectEqPreset(preset: EqPreset) {
        audioEngine.setEqBands(preset.bandLevels)
        _uiState.update { it.copy(eqEnabled = preset != EqPreset.FLAT, eqBands = preset.bandLevels, selectedPreset = preset) }
    }

    fun setEqBand(idx: Int, v: Float) {
        val updated = _uiState.value.eqBands.toMutableList()
        if (idx in updated.indices) {
            updated[idx] = v.coerceIn(-1f, 1f)
            audioEngine.setEqBands(updated)
            _uiState.update { it.copy(eqEnabled = true, eqBands = updated, selectedPreset = null) }
        }
    }

    fun setBassBoost(v: Float) {
        audioEngine.setBassBoost(v)
        _uiState.update { it.copy(eqEnabled = true, bassBoost = v) }
    }

    fun setSpeed(v: Float) {
        val clamped = v.coerceIn(0.5f, 2.0f)
        audioEngine.setSpeed(clamped)
        _uiState.update { it.copy(speed = clamped) }
        refreshPlaybackNotification()
    }

    fun refreshPlaybackNotification() {
        val s = _uiState.value
        PlaybackController.syncAudioState(
            context = getApplication(),
            track = s.currentTrack,
            isPlaying = s.isPlaying,
            positionMs = audioEngine.currentPositionMs.coerceAtLeast(s.positionMs),
            durationMs = s.durationMs,
            speed = s.speed,
            startServiceIfActive = s.isPlaying,
        )
    }

    fun setSleepTimer(minutes: Int) {
        sleepDeadlineMs = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        _uiState.update { it.copy(sleepMinutesLeft = minutes) }
    }

    fun setTheme(theme: ClayThemeId) {
        viewModelScope.launch { settingsRepo.setTheme(theme) }
    }

    fun updateCustomTheme(transform: (CustomThemeConfig) -> CustomThemeConfig) {
        val next = transform(settings.value.customTheme)
        viewModelScope.launch { settingsRepo.saveCustomTheme(next) }
    }

    fun resetCustomTheme() {
        val currentPath = settings.value.customTheme.backgroundPhotoPath
        viewModelScope.launch(Dispatchers.IO) {
            if (!currentPath.isNullOrBlank()) {
                runCatching { File(currentPath).delete() }
            }
            settingsRepo.saveCustomTheme(CustomThemeConfig())
            _uiState.update { it.copy(statusMessage = "Custom player theme reset") }
        }
    }

    fun removeCustomThemePhoto() {
        val current = settings.value.customTheme
        viewModelScope.launch(Dispatchers.IO) {
            if (!current.backgroundPhotoPath.isNullOrBlank()) {
                runCatching { File(current.backgroundPhotoPath).delete() }
            }
            settingsRepo.saveCustomTheme(current.copy(backgroundPhotoPath = null))
            _uiState.update { it.copy(statusMessage = "Background photo removed") }
        }
    }

    fun importCustomThemePhoto(uri: Uri) {
        val app = getApplication<Application>()
        val oldPath = settings.value.customTheme.backgroundPhotoPath
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = runCatching {
                val decoded: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(app.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val maxSide = maxOf(info.size.width, info.size.height)
                        if (maxSide > 1440) {
                            val scale = 1440f / maxSide.toFloat()
                            decoder.setTargetSize(
                                (info.size.width * scale).toInt().coerceAtLeast(1),
                                (info.size.height * scale).toInt().coerceAtLeast(1),
                            )
                        }
                    }
                } else {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    app.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }
                    var sample = 1
                    val maxSide = maxOf(opts.outWidth, opts.outHeight)
                    while (maxSide / sample > 1440) sample *= 2
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    app.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, decodeOpts)
                    }
                }
                if (decoded == null) return@runCatching null
                val outFile = File(app.filesDir, "custom_theme_bg_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { stream ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 86, stream)
                }
                decoded.recycle()
                outFile.absolutePath
            }.getOrNull()

            if (savedPath != null) {
                if (!oldPath.isNullOrBlank() && oldPath != savedPath) {
                    runCatching { File(oldPath).delete() }
                }
                val updated = settings.value.customTheme.copy(
                    enabled = true,
                    backgroundPhotoPath = savedPath,
                )
                settingsRepo.saveCustomTheme(updated)
                _uiState.update {
                    it.copy(
                        bottomSection = BottomSection.DISCOVER,
                        statusMessage = "Custom photo applied to player",
                    )
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Could not load selected photo") }
            }
        }
    }

    fun addStreamUrl(title: String, url: String, mood: MoodType) {
        val track = Track(
            id = "url_${UUID.randomUUID()}",
            title = title,
            artist = "URL Stream",
            album = "Live",
            uri = url,
            durationMs = 180_000L,
            isVideo = url.endsWith(".mp4", true) || url.endsWith(".webm", true),
            moodHint = mood,
            addedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            trackDao.insertTrack(track.toEntity())
            playTrack(track)
        }
    }

    fun importMediaUris(uris: List<Uri>, isVideo: Boolean) {
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val imported = uris.map { uri ->
                runCatching {
                    app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                extractMetadata(app, uri, isVideo)
            }
            if (imported.isNotEmpty()) {
                trackDao.insertTracks(imported.map { it.toEntity() })
                withContext(Dispatchers.Main) {
                    playTrack(imported.first())
                    _uiState.update { it.copy(statusMessage = "Imported ${imported.size} file(s)") }
                }
            }
        }
    }

    fun importLyrics(uri: Uri) {
        val current = _uiState.value.currentTrack ?: return
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val text = runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            if (text.isNotBlank()) {
                trackDao.updateLyrics(current.id, text)
                _uiState.update {
                    it.copy(currentTrack = current.copy(lyricsLrc = text), statusMessage = "Lyrics loaded")
                }
            }
        }
    }

    private fun extractMetadata(app: Application, uri: Uri, isVideo: Boolean): Track {
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var durationMs = 180_000L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(app, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(1000L) ?: 180_000L
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }
        if (title.isNullOrBlank()) {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) title = c.getString(0)?.substringBeforeLast('.')
            }
        }
        return Track(
            id = "local_${UUID.randomUUID()}",
            title = title ?: "Imported Track",
            artist = artist ?: "Local Library",
            album = album ?: if (isVideo) "Videos" else "Local",
            uri = uri.toString(),
            durationMs = durationMs,
            isVideo = isVideo,
            moodHint = MoodType.HAPPY,
            addedAtMs = System.currentTimeMillis(),
        )
    }

    override fun onCleared() {
        super.onCleared()
        PlaybackController.onTogglePlay = null
        PlaybackController.onPrev = null
        PlaybackController.onNext = null
        PlaybackController.onSeek = null
        PlaybackController.onStop = null
        audioEngine.release()
    }
}
