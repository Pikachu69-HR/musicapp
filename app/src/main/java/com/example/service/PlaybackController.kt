package com.example.service

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.model.MoodType
import com.example.model.Track
import com.example.widget.MusicWidgetProvider
import kotlin.math.min

/**
 * Snapshot of the currently active AUDIO-only track for notifications, lock screen, and home widget.
 * Video clips never populate this snapshot so the phone widget remains strictly audio-only.
 */
data class AudioPlaybackSnapshot(
    val trackId: String = "",
    val title: String = "MoodClay Audio",
    val artist: String = "Tap Play to listen",
    val album: String = "MoodClay",
    val artUri: String? = null,
    val moodHint: MoodType = MoodType.HAPPY,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val speed: Float = 1.0f,
    val isPlaying: Boolean = false,
)

/**
 * Lightweight bridge linking PlayerViewModel, MusicPlaybackService (MediaStyle Notification +
 * MediaSession), and MusicWidgetProvider (transparent frosted glass home screen widget).
 */
object PlaybackController {
    const val ACTION_PLAY_PAUSE = "com.example.action.PLAY_PAUSE"
    const val ACTION_PREV = "com.example.action.PREV"
    const val ACTION_NEXT = "com.example.action.NEXT"
    const val ACTION_STOP = "com.example.action.STOP"

    @Volatile
    var snapshot: AudioPlaybackSnapshot = AudioPlaybackSnapshot()
        private set

    var onTogglePlay: (() -> Unit)? = null
    var onPrev: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onSeek: ((Long) -> Unit)? = null
    var onStop: (() -> Unit)? = null

    private var cachedArtTrackId: String? = null
    private var cachedArtBitmap: Bitmap? = null

    fun syncAudioState(
        context: Context,
        track: Track?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        speed: Float,
        startServiceIfActive: Boolean = true,
    ) {
        if (track == null || track.isVideo) {
            return
        }
        snapshot = AudioPlaybackSnapshot(
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            artUri = track.artUri,
            moodHint = track.moodHint,
            durationMs = durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1000L),
            positionMs = positionMs.coerceAtLeast(0L),
            speed = speed,
            isPlaying = isPlaying,
        )

        MusicWidgetProvider.updateAllWidgets(context.applicationContext)

        if (startServiceIfActive) {
            val intent = Intent(context.applicationContext, MusicPlaybackService::class.java).apply {
                action = MusicPlaybackService.ACTION_UPDATE
            }
            try {
                if (isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.applicationContext.startForegroundService(intent)
                } else {
                    context.applicationContext.startService(intent)
                }
            } catch (_: Exception) {
                // App may be background-restricted on newer Android versions
            }
        }
    }

    fun stopNotification(context: Context) {
        snapshot = snapshot.copy(isPlaying = false)
        MusicWidgetProvider.updateAllWidgets(context.applicationContext)
        runCatching {
            val intent = Intent(context.applicationContext, MusicPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            context.applicationContext.startService(intent)
        }
    }

    fun dispatchAction(action: String?) {
        when (action) {
            ACTION_PLAY_PAUSE -> onTogglePlay?.invoke()
            ACTION_PREV -> onPrev?.invoke()
            ACTION_NEXT -> onNext?.invoke()
            ACTION_STOP -> onStop?.invoke()
        }
    }

    fun loadAlbumArt(context: Context, snap: AudioPlaybackSnapshot, sizePx: Int = 220): Bitmap {
        val key = "${snap.trackId}_${snap.artUri.orEmpty()}"
        if (key == cachedArtTrackId && cachedArtBitmap != null && cachedArtBitmap?.isRecycled == false) {
            return cachedArtBitmap!!
        }

        val raw: Bitmap? = runCatching {
            val uriStr = snap.artUri
            if (!uriStr.isNullOrBlank()) {
                val uri = Uri.parse(uriStr)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } else {
                null
            }
        }.getOrNull() ?: runCatching {
            val resId = when (snap.moodHint) {
                MoodType.SAD -> R.drawable.img_bg_sad_1798386435131
                MoodType.ENERGETIC -> R.drawable.img_bg_energetic_1798386436955
                MoodType.CALM -> R.drawable.img_bg_calm_1798386437986
                MoodType.ROMANTIC -> R.drawable.img_bg_happy_1798386436525
                else -> null
            }
            if (resId != null) BitmapFactory.decodeResource(context.resources, resId) else null
        }.getOrNull()

        val result = if (raw != null) {
            cropAndRound(raw, sizePx, sizePx * 0.18f)
        } else {
            createPastelFallbackArt(sizePx, snap.moodHint)
        }
        cachedArtTrackId = key
        cachedArtBitmap = result
        return result
    }

    private fun cropAndRound(source: Bitmap, sizePx: Int, radius: Float): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        val square = Bitmap.createBitmap(source, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(square, sizePx, sizePx, true)
        if (square != source && square != scaled) square.recycle()

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        if (scaled != source) scaled.recycle()
        return out
    }

    private fun createPastelFallbackArt(sizePx: Int, mood: MoodType): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val radius = sizePx * 0.18f
        val c1 = when (mood) {
            MoodType.CALM -> Color.parseColor("#85BDBB")
            MoodType.ENERGETIC -> Color.parseColor("#F7DF8D")
            MoodType.SAD -> Color.parseColor("#CFC4DF")
            else -> Color.parseColor("#F7BAC6")
        }
        val c2 = Color.parseColor("#F7D2B8")
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Minimal matte headphone illustration
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.065f
            strokeCap = Paint.Cap.ROUND
        }
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        canvas.drawArc(
            RectF(cx - sizePx * 0.24f, cy - sizePx * 0.26f, cx + sizePx * 0.24f, cy + sizePx * 0.18f),
            180f,
            180f,
            false,
            arcPaint,
        )
        val cupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF8F4") }
        canvas.drawRoundRect(
            RectF(cx - sizePx * 0.28f, cy - sizePx * 0.03f, cx - sizePx * 0.14f, cy + sizePx * 0.20f),
            sizePx * 0.06f,
            sizePx * 0.06f,
            cupPaint,
        )
        canvas.drawRoundRect(
            RectF(cx + sizePx * 0.14f, cy - sizePx * 0.03f, cx + sizePx * 0.28f, cy + sizePx * 0.20f),
            sizePx * 0.06f,
            sizePx * 0.06f,
            cupPaint,
        )
        return out
    }
}
