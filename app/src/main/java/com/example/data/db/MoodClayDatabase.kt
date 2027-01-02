package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.MoodType
import com.example.model.Track
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val uri: String,
    val durationMs: Long,
    val isVideo: Boolean,
    val isDemo: Boolean,
    val isFavorite: Boolean,
    val bpm: Int,
    val keyMode: String,
    val moodHint: String,
    val lyricsLrc: String,
    val subtitlesText: String,
    val coverColorHex: Long,
    val artUri: String?,
    val addedAtMs: Long,
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        uri = uri,
        durationMs = durationMs,
        isVideo = isVideo,
        isDemo = isDemo,
        isFavorite = isFavorite,
        bpm = bpm,
        keyMode = keyMode,
        moodHint = runCatching { MoodType.valueOf(moodHint) }.getOrDefault(MoodType.HAPPY),
        lyricsLrc = lyricsLrc,
        subtitlesText = subtitlesText,
        coverColorHex = coverColorHex,
        artUri = artUri,
        addedAtMs = addedAtMs,
    )
}

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    uri = uri,
    durationMs = durationMs,
    isVideo = isVideo,
    isDemo = isDemo,
    isFavorite = isFavorite,
    bpm = bpm,
    keyMode = keyMode,
    moodHint = moodHint.name,
    lyricsLrc = lyricsLrc,
    subtitlesText = subtitlesText,
    coverColorHex = coverColorHex,
    artUri = artUri,
    addedAtMs = addedAtMs,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val trackIdsCsv: String,
    val createdAtMs: Long,
)

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY isDemo DESC, addedAtMs DESC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: TrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    @Query("UPDATE tracks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE tracks SET lyricsLrc = :lyrics WHERE id = :id")
    suspend fun updateLyrics(id: String, lyrics: String)

    @Query("UPDATE tracks SET subtitlesText = :subtitles WHERE id = :id")
    suspend fun updateSubtitles(id: String, subtitles: String)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun count(): Int

    @Query("SELECT uri FROM tracks")
    suspend fun getAllUris(): List<String>
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observeAllPlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [TrackEntity::class, PlaylistEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MoodClayDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        @Volatile
        private var INSTANCE: MoodClayDatabase? = null

        fun getInstance(context: Context): MoodClayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoodClayDatabase::class.java,
                    "moodclay_local.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
