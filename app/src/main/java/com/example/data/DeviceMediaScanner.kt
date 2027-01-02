package com.example.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.core.content.ContextCompat
import com.example.model.MoodType
import com.example.model.Track
import java.io.File
import java.io.FileOutputStream

data class DeviceMediaScanResult(
    val tracks: List<Track>,
    val audioCount: Int,
    val videoCount: Int,
)

/**
 * Handles runtime permission checks and MediaStore scanning for ALL music and videos on the device.
 * Supports Android 13+ granular media permissions (READ_MEDIA_AUDIO / READ_MEDIA_VIDEO)
 * and Android 12 and below (READ_EXTERNAL_STORAGE).
 */
object DeviceMediaScanner {

    fun requiredMediaPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasAudioPermission(context: Context): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    fun hasVideoPermission(context: Context): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAnyMediaPermission(context: Context): Boolean =
        hasAudioPermission(context) || hasVideoPermission(context)

    fun hasAllMediaPermissions(context: Context): Boolean =
        hasAudioPermission(context) && hasVideoPermission(context)

    fun scanAllMedia(context: Context): DeviceMediaScanResult {
        val collected = mutableListOf<Track>()
        var audioCount = 0
        var videoCount = 0
        val thumbDir = File(context.cacheDir, "media_thumbs").apply { mkdirs() }

        if (hasAudioPermission(context)) {
            val audios = queryAudio(context)
            audioCount = audios.size
            collected.addAll(audios)
        }
        if (hasVideoPermission(context)) {
            val videos = queryVideos(context, thumbDir)
            videoCount = videos.size
            collected.addAll(videos)
        }
        return DeviceMediaScanResult(
            tracks = collected,
            audioCount = audioCount,
            videoCount = videoCount,
        )
    }

    private fun queryAudio(context: Context): List<Track> {
        val result = mutableListOf<Track>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED,
        )
        val selection = "${MediaStore.Audio.Media.DURATION} >= 3000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        val moods = MoodType.entries
        val palette = listOf(0xFFF39F86L, 0xFF81C7B8L, 0xFF8EA7F7L, 0xFFF5A9C4L, 0xFFFFC178L, 0xFFB099F5L)

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                var idx = 0
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Audio Track"
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Device Music" else rawAlbum
                    val duration = cursor.getLong(durCol).coerceAtLeast(1000L)
                    val albumId = cursor.getLong(albumIdCol)
                    val addedSec = cursor.getLong(addedCol)

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val albumArtUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId,
                        ).toString()
                    } else {
                        null
                    }
                    result.add(
                        Track(
                            id = "ms_audio_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            uri = contentUri.toString(),
                            durationMs = duration,
                            isVideo = false,
                            isDemo = false,
                            moodHint = moods[idx % moods.size],
                            coverColorHex = palette[idx % palette.size],
                            artUri = albumArtUri,
                            addedAtMs = if (addedSec > 0L) addedSec * 1000L else System.currentTimeMillis(),
                        ),
                    )
                    idx++
                }
            }
        }
        return result
    }

    private fun queryVideos(context: Context, thumbDir: File): List<Track> {
        val result = mutableListOf<Track>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.ARTIST,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_ADDED,
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val palette = listOf(0xFF475569L, 0xFF6366F1L, 0xFF0EA5E9L, 0xFFEC4899L, 0xFFF97316L)

        runCatching {
            context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.ARTIST)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)

                var idx = 0
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol)?.substringBeforeLast('.')
                    val rawTitle = cursor.getString(titleCol)
                    val title = rawTitle?.takeIf { it.isNotBlank() }
                        ?: displayName?.takeIf { it.isNotBlank() }
                        ?: "Video Clip"
                    val rawArtist = cursor.getString(artistCol)
                    val folder = cursor.getString(bucketCol)?.takeIf { it.isNotBlank() } ?: "Device Videos"
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") folder else rawArtist
                    val duration = cursor.getLong(durCol).coerceAtLeast(1000L)
                    val addedSec = cursor.getLong(addedCol)

                    val contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                    // Cache lightweight thumbnails for first 80 videos so loading stays instantaneous
                    val thumbUri = if (idx < 80) {
                        cacheVideoThumbnail(context, contentUri, id, thumbDir)
                    } else {
                        null
                    }

                    result.add(
                        Track(
                            id = "ms_video_$id",
                            title = title,
                            artist = artist,
                            album = folder,
                            uri = contentUri.toString(),
                            durationMs = duration,
                            isVideo = true,
                            isDemo = false,
                            moodHint = MoodType.ENERGETIC,
                            coverColorHex = palette[idx % palette.size],
                            artUri = thumbUri,
                            addedAtMs = if (addedSec > 0L) addedSec * 1000L else System.currentTimeMillis(),
                        ),
                    )
                    idx++
                }
            }
        }
        return result
    }

    @Suppress("DEPRECATION")
    private fun cacheVideoThumbnail(
        context: Context,
        contentUri: Uri,
        videoId: Long,
        thumbDir: File,
    ): String? {
        val outFile = File(thumbDir, "ms_vid_$videoId.jpg")
        if (outFile.exists() && outFile.length() > 0L) {
            return Uri.fromFile(outFile).toString()
        }
        return runCatching {
            val bmp: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(contentUri, Size(420, 240), null)
            } else {
                MediaStore.Video.Thumbnails.getThumbnail(
                    context.contentResolver,
                    videoId,
                    MediaStore.Video.Thumbnails.MINI_KIND,
                    null,
                )
            }
            if (bmp != null) {
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 76, fos)
                }
                bmp.recycle()
                Uri.fromFile(outFile).toString()
            } else {
                null
            }
        }.getOrNull()
    }
}
