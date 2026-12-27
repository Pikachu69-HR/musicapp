package com.example.ui.screens

import android.app.Application
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEngine
import com.example.audio.DemoTrackSynthesizer
import com.example.data.PlayerSettings
import com.example.data.SettingsRepository
import com.example.data.db.MoodClayDatabase
import com.example.data.db.toEntity
import com.example.model.EqPreset
import com.example.model.MoodType
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.ui.theme.ClayThemeId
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
    val showUrlDialog: Boolean = false,
    val statusMessage: String? = null,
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

        audioEngine.onPrepared = { dur ->
            _uiState.update { it.copy(durationMs = dur.coerceAtLeast(1000L)) }
        }
        audioEngine.onCompleted = { handleCompleted() }
        audioEngine.onError = { msg ->
            _uiState.update { it.copy(isPlaying = false, statusMessage = msg) }
        }

        // Seed 6 original musical mood tracks on first launch
        viewModelScope.launch {
            val demos = DemoTrackSynthesizer.ensureDemoTracks(application)
            if (trackDao.count() == 0) {
                trackDao.insertTracks(demos.map { it.toEntity() })
            }
            delay(80)
            val first = tracks.value.firstOrNull() ?: demos.firstOrNull()
            if (first != null && _uiState.value.currentTrack == null) {
                _uiState.update { it.copy(currentTrack = first, durationMs = first.durationMs) }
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
                    delay(120L)
                } else {
                    delay(350L)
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
        _uiState.update { it.copy(isPlaying = false, activeVideoTrack = track, currentTrack = track) }
    }
    fun closeVideo() = _uiState.update { it.copy(activeVideoTrack = null) }

    fun setAlbumStyle(useAlbum: Boolean) = _uiState.update { it.copy(useAlbumStyle = useAlbum) }
    fun setQueueExpanded(expanded: Boolean) = _uiState.update {
        it.copy(queueExpanded = expanded)
    }
    fun setShowEqSheet(show: Boolean) = _uiState.update { it.copy(showEqSheet = show) }
    fun setShowStudioSheet(show: Boolean) = _uiState.update { it.copy(showStudioSheet = show) }
    fun setShowUrlDialog(show: Boolean) = _uiState.update { it.copy(showUrlDialog = show) }
    fun setSearchQuery(q: String) = _uiState.update { it.copy(searchQuery = q) }
    fun dismissMessage() = _uiState.update { it.copy(statusMessage = null) }

    fun playTrack(track: Track, openPlayer: Boolean = true) {
        if (track.isVideo) {
            openVideo(track)
            return
        }
        _uiState.update {
            it.copy(
                currentTrack = track,
                isPlaying = true,
                positionMs = 0L,
                durationMs = track.durationMs.coerceAtLeast(1000L),
                topPage = if (openPlayer) TopPage.SONG else it.topPage,
                bottomSection = if (openPlayer) BottomSection.DISCOVER else it.bottomSection,
                queueExpanded = if (openPlayer) false else it.queueExpanded,
            )
        }
        audioEngine.loadAndPlay(track, startPlaying = true)
    }

    fun togglePlayPause() {
        val s = _uiState.value
        val track = s.currentTrack ?: tracks.value.firstOrNull()?.also { playTrack(it) } ?: return
        if (s.isPlaying) {
            audioEngine.pause()
            _uiState.update { it.copy(isPlaying = false) }
        } else {
            val resumed = audioEngine.play()
            if (!resumed) audioEngine.loadAndPlay(track, startPlaying = true)
            _uiState.update { it.copy(isPlaying = true) }
        }
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(1000L))
        audioEngine.seekTo(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
    }

    fun nextTrack() {
        val list = tracks.value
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
        val list = tracks.value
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
    }

    fun setSleepTimer(minutes: Int) {
        sleepDeadlineMs = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        _uiState.update { it.copy(sleepMinutesLeft = minutes) }
    }

    fun setTheme(theme: ClayThemeId) {
        viewModelScope.launch { settingsRepo.setTheme(theme) }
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
        audioEngine.release()
    }
}
