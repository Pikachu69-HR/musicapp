package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.service.PlaybackController

/**
 * Transparent frosted glass home screen widget dedicated strictly to AUDIO playback.
 * Video clips never appear here.
 */
class MusicWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.widget.PLAY_PAUSE"
        const val ACTION_WIDGET_PREV = "com.example.widget.PREV"
        const val ACTION_WIDGET_NEXT = "com.example.widget.NEXT"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, MusicWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val views = buildViews(context)
            ids.forEach { id -> manager.updateAppWidget(id, views) }
        }

        private fun buildViews(context: Context): RemoteViews {
            val snap = PlaybackController.snapshot
            val views = RemoteViews(context.packageName, R.layout.widget_music_player)

            views.setTextViewText(R.id.widget_title, snap.title)
            views.setTextViewText(R.id.widget_artist, snap.artist)
            views.setTextViewText(
                R.id.widget_badge,
                if (snap.isPlaying) "NOW PLAYING · AUDIO" else "AUDIO PLAYER",
            )
            views.setImageViewResource(
                R.id.widget_btn_play,
                if (snap.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )

            runCatching {
                val art = PlaybackController.loadAlbumArt(context, snap, sizePx = 144)
                views.setImageViewBitmap(R.id.widget_album_art, art)
            }

            // Open app on tap anywhere on the glass card
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                200,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                broadcastPi(context, 201, ACTION_WIDGET_PREV),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_play,
                broadcastPi(context, 202, ACTION_WIDGET_PLAY_PAUSE),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                broadcastPi(context, 203, ACTION_WIDGET_NEXT),
            )
            return views
        }

        private fun broadcastPi(context: Context, reqCode: Int, action: String): PendingIntent {
            val intent = Intent(context, MusicWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = buildViews(context)
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                if (PlaybackController.onTogglePlay != null) {
                    PlaybackController.dispatchAction(PlaybackController.ACTION_PLAY_PAUSE)
                } else {
                    launchApp(context)
                }
                updateAllWidgets(context)
            }

            ACTION_WIDGET_PREV -> {
                if (PlaybackController.onPrev != null) {
                    PlaybackController.dispatchAction(PlaybackController.ACTION_PREV)
                } else {
                    launchApp(context)
                }
                updateAllWidgets(context)
            }

            ACTION_WIDGET_NEXT -> {
                if (PlaybackController.onNext != null) {
                    PlaybackController.dispatchAction(PlaybackController.ACTION_NEXT)
                } else {
                    launchApp(context)
                }
                updateAllWidgets(context)
            }
        }
    }

    private fun launchApp(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(intent) }
    }
}
