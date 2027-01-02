package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.R

/**
 * Real Android MediaStyle Music Player Foreground Service backed by native MediaSession.
 * Displays album art, title, artist, live lock-screen scrub bar, Previous, Play/Pause, Next,
 * and Close actions right in the notification shade and lock screen.
 */
class MusicPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "moodclay_playback_channel"
        const val NOTIFICATION_ID = 2042
        const val ACTION_UPDATE = "com.example.action.UPDATE_NOTIFICATION"
    }

    private var mediaSession: MediaSession? = null
    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel()

        mediaSession = MediaSession(this, "MoodClayMediaSession").apply {
            setCallback(
                object : MediaSession.Callback() {
                    override fun onPlay() {
                        PlaybackController.onTogglePlay?.invoke()
                    }

                    override fun onPause() {
                        PlaybackController.onTogglePlay?.invoke()
                    }

                    override fun onSkipToNext() {
                        PlaybackController.onNext?.invoke()
                    }

                    override fun onSkipToPrevious() {
                        PlaybackController.onPrev?.invoke()
                    }

                    override fun onSeekTo(pos: Long) {
                        PlaybackController.onSeek?.invoke(pos)
                    }

                    override fun onStop() {
                        PlaybackController.onStop?.invoke()
                        stopPlaybackService()
                    }
                },
            )
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            PlaybackController.ACTION_PLAY_PAUSE,
            PlaybackController.ACTION_PREV,
            PlaybackController.ACTION_NEXT,
            -> {
                PlaybackController.dispatchAction(intent.action)
                updateNotificationAndSession()
            }

            PlaybackController.ACTION_STOP -> {
                PlaybackController.onStop?.invoke()
                stopPlaybackService()
                return START_NOT_STICKY
            }

            else -> {
                updateNotificationAndSession()
            }
        }
        return START_STICKY
    }

    private fun updateNotificationAndSession() {
        val snap = PlaybackController.snapshot
        if (snap.trackId.isBlank()) {
            stopPlaybackService()
            return
        }

        val artBitmap = PlaybackController.loadAlbumArt(this, snap, sizePx = 220)

        val session = mediaSession
        if (session != null) {
            val metadata = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, snap.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, snap.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, snap.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, snap.durationMs)
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artBitmap)
                .putBitmap(MediaMetadata.METADATA_KEY_ART, artBitmap)
                .build()
            session.setMetadata(metadata)

            val stateCode = if (snap.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
            val playbackState = PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SEEK_TO or
                        PlaybackState.ACTION_STOP,
                )
                .setState(stateCode, snap.positionMs, if (snap.isPlaying) snap.speed else 0f)
                .build()
            session.setPlaybackState(playbackState)
            session.isActive = true
        }

        val notification = buildMediaNotification(snap, artBitmap)

        try {
            if (snap.isPlaying) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_DETACH)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(false)
                }
                notificationManager.notify(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
        }
    }

    private fun buildMediaNotification(snap: AudioPlaybackSnapshot, artBitmap: android.graphics.Bitmap): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val prevPi = servicePendingIntent(101, PlaybackController.ACTION_PREV)
        val playPausePi = servicePendingIntent(102, PlaybackController.ACTION_PLAY_PAUSE)
        val nextPi = servicePendingIntent(103, PlaybackController.ACTION_NEXT)
        val stopPi = servicePendingIntent(104, PlaybackController.ACTION_STOP)

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setSmallIcon(R.drawable.ic_notif_music)
            .setContentTitle(snap.title)
            .setContentText(snap.artist)
            .setSubText(snap.album)
            .setLargeIcon(artBitmap)
            .setContentIntent(contentPi)
            .setDeleteIntent(stopPi)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .setColor(0xFFF7BAC6.toInt())
            .addAction(
                Notification.Action.Builder(
                    R.drawable.ic_widget_prev,
                    "Previous",
                    prevPi,
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    if (snap.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                    if (snap.isPlaying) "Pause" else "Play",
                    playPausePi,
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    R.drawable.ic_widget_next,
                    "Next",
                    nextPi,
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    R.drawable.ic_widget_close,
                    "Close",
                    stopPi,
                ).build(),
            )
            .setStyle(mediaStyle)
            .build()
    }

    private fun servicePendingIntent(reqCode: Int, action: String): PendingIntent {
        val intent = Intent(this, MusicPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Music Playback",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Shows currently playing song with lock-screen controls"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun stopPlaybackService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        notificationManager.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    override fun onDestroy() {
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
