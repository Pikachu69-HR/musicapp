package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.model.Track
import kotlin.math.roundToInt

/**
 * Wraps Android MediaPlayer with hardware Equalizer (mapped cleanly from 10 UI bands),
 * BassBoost, playback speed (0.5x–2.0x), volume, and safe error handling for local files & URLs.
 */
class AudioEngine(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private var currentTrackId: String? = null
    private var currentSpeed = 1.0f
    private var currentVolume = 0.9f
    private var eqBands10: List<Float> = List(10) { 0f }
    private var bassBoostStrength: Float = 0.25f

    var onPrepared: ((durationMs: Long) -> Unit)? = null
    var onCompleted: (() -> Unit)? = null
    var onError: ((message: String) -> Unit)? = null

    val isPlaying: Boolean
        get() = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

    val currentPositionMs: Long
        get() = runCatching { (mediaPlayer?.currentPosition ?: 0).toLong().coerceAtLeast(0L) }.getOrDefault(0L)

    val durationMs: Long
        get() = runCatching { (mediaPlayer?.duration ?: 0).toLong().coerceAtLeast(0L) }.getOrDefault(0L)

    fun loadAndPlay(track: Track, startPlaying: Boolean = true) {
        release()
        currentTrackId = track.id

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setOnPreparedListener { player ->
                    attachEffects(player.audioSessionId)
                    applyVolume(currentVolume)
                    if (startPlaying) {
                        runCatching { player.start() }
                        applySpeed(currentSpeed)
                    }
                    onPrepared?.invoke(player.duration.toLong().coerceAtLeast(track.durationMs))
                }
                setOnCompletionListener {
                    onCompleted?.invoke()
                }
                setOnErrorListener { _, what, extra ->
                    Log.w("AudioEngine", "MediaPlayer error what=$what extra=$extra uri=${track.uri}")
                    onError?.invoke("Unable to play \"${track.title}\". The format or URL may be unsupported.")
                    true
                }

                val uri = Uri.parse(track.uri)
                when {
                    track.uri.startsWith("http://") || track.uri.startsWith("https://") -> {
                        setDataSource(track.uri)
                    }
                    track.uri.startsWith("file://") -> {
                        setDataSource(uri.path ?: track.uri)
                    }
                    else -> {
                        setDataSource(context, uri)
                    }
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.e("AudioEngine", "Failed to load track ${track.title}", e)
            onError?.invoke("Could not open \"${track.title}\": ${e.localizedMessage ?: "Unsupported file"}")
        }
    }

    fun play(): Boolean {
        return runCatching {
            mediaPlayer?.let { mp ->
                if (!mp.isPlaying) {
                    mp.start()
                    applySpeed(currentSpeed)
                }
                true
            } ?: false
        }.getOrDefault(false)
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
    }

    fun seekTo(positionMs: Long) {
        runCatching {
            mediaPlayer?.seekTo(positionMs.toInt().coerceAtLeast(0))
        }
    }

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
        applyVolume(currentVolume)
    }

    private fun applyVolume(volume: Float) {
        runCatching { mediaPlayer?.setVolume(volume, volume) }
    }

    fun setSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.5f, 2.0f)
        applySpeed(currentSpeed)
    }

    private fun applySpeed(speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mediaPlayer?.let { mp ->
                    val params: PlaybackParams = mp.playbackParams
                    params.speed = speed
                    if (mp.isPlaying) mp.playbackParams = params
                }
            }
        }
    }

    fun setEqBands(bands10: List<Float>) {
        if (bands10.size == 10) eqBands10 = bands10
        applyEqualizer()
    }

    fun setBassBoost(strength: Float) {
        bassBoostStrength = strength.coerceIn(0f, 1f)
        applyBassBoost()
    }

    private fun attachEffects(sessionId: Int) {
        runCatching {
            equalizer?.release()
            equalizer = Equalizer(0, sessionId).apply { enabled = true }
            applyEqualizer()
        }
        runCatching {
            bassBoost?.release()
            bassBoost = BassBoost(0, sessionId).apply { enabled = true }
            applyBassBoost()
        }
    }

    private fun applyEqualizer() {
        runCatching {
            val eq = equalizer ?: return
            val count = eq.numberOfBands.toInt()
            if (count <= 0) return
            val range = eq.bandLevelRange
            val minLevel = range[0].toFloat()
            val maxLevel = range[1].toFloat()

            for (i in 0 until count) {
                val srcIdx = if (count == 1) 0 else ((i.toFloat() / (count - 1)) * 9f).roundToInt().coerceIn(0, 9)
                val normalized = eqBands10[srcIdx].coerceIn(-1f, 1f)
                val target = if (normalized >= 0f) normalized * maxLevel else -normalized * minLevel
                eq.setBandLevel(i.toShort(), target.toInt().toShort())
            }
        }
    }

    private fun applyBassBoost() {
        runCatching {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength((bassBoostStrength * 1000f).toInt().coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
