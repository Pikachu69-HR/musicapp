package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BackgroundQuality
import com.example.model.CharacterAccessory
import com.example.model.CharacterColorPreset
import com.example.model.CharacterKind
import com.example.model.MoodOverride
import com.example.model.PlayerSkin
import com.example.ui.theme.ClayThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "moodclay_prefs")

data class PlayerSettings(
    val themeId: ClayThemeId = ClayThemeId.BLUSH_PASTEL,
    val skin: PlayerSkin = PlayerSkin.VINYL,
    val characterKind: CharacterKind = CharacterKind.CAT,
    val characterAccessory: CharacterAccessory = CharacterAccessory.HEADPHONES,
    val characterColor: CharacterColorPreset = CharacterColorPreset.CREAM,
    val duetEnabled: Boolean = false,
    val moodOverride: MoodOverride = MoodOverride.AUTO,
    val bgQuality: BackgroundQuality = BackgroundQuality.HIGH,
    val moodSensitivity: Float = 0.72f,
    val lipSyncIntensity: Float = 0.85f,
    val visualizerEnabled: Boolean = true,
    val showMoodDebug: Boolean = false,
    val audioOnlyForVideo: Boolean = false,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_id")
        val SKIN = stringPreferencesKey("player_skin")
        val CHARACTER = stringPreferencesKey("character_kind")
        val ACCESSORY = stringPreferencesKey("character_accessory")
        val CHAR_COLOR = stringPreferencesKey("character_color")
        val DUET = booleanPreferencesKey("duet_enabled")
        val MOOD_OVERRIDE = stringPreferencesKey("mood_override")
        val BG_QUALITY = stringPreferencesKey("bg_quality")
        val MOOD_SENS = floatPreferencesKey("mood_sensitivity")
        val LIP_SYNC = floatPreferencesKey("lip_sync_intensity")
        val VISUALIZER = booleanPreferencesKey("visualizer_enabled")
        val DEBUG_PANEL = booleanPreferencesKey("show_mood_debug")
        val VIDEO_AUDIO_ONLY = booleanPreferencesKey("video_audio_only")
    }

    val settingsFlow: Flow<PlayerSettings> = context.dataStore.data.map { prefs ->
        PlayerSettings(
            themeId = prefs[Keys.THEME]?.let { runCatching { ClayThemeId.valueOf(it) }.getOrNull() }
                ?: ClayThemeId.BLUSH_PASTEL,
            skin = prefs[Keys.SKIN]?.let { runCatching { PlayerSkin.valueOf(it) }.getOrNull() }
                ?: PlayerSkin.VINYL,
            characterKind = prefs[Keys.CHARACTER]?.let { runCatching { CharacterKind.valueOf(it) }.getOrNull() }
                ?: CharacterKind.CAT,
            characterAccessory = prefs[Keys.ACCESSORY]?.let { runCatching { CharacterAccessory.valueOf(it) }.getOrNull() }
                ?: CharacterAccessory.HEADPHONES,
            characterColor = prefs[Keys.CHAR_COLOR]?.let { runCatching { CharacterColorPreset.valueOf(it) }.getOrNull() }
                ?: CharacterColorPreset.CREAM,
            duetEnabled = prefs[Keys.DUET] ?: false,
            moodOverride = prefs[Keys.MOOD_OVERRIDE]?.let { runCatching { MoodOverride.valueOf(it) }.getOrNull() }
                ?: MoodOverride.AUTO,
            bgQuality = prefs[Keys.BG_QUALITY]?.let { runCatching { BackgroundQuality.valueOf(it) }.getOrNull() }
                ?: BackgroundQuality.HIGH,
            moodSensitivity = prefs[Keys.MOOD_SENS] ?: 0.72f,
            lipSyncIntensity = prefs[Keys.LIP_SYNC] ?: 0.85f,
            visualizerEnabled = prefs[Keys.VISUALIZER] ?: true,
            showMoodDebug = prefs[Keys.DEBUG_PANEL] ?: false,
            audioOnlyForVideo = prefs[Keys.VIDEO_AUDIO_ONLY] ?: false,
        )
    }

    suspend fun setTheme(theme: ClayThemeId) = context.dataStore.edit { it[Keys.THEME] = theme.name }
    suspend fun setSkin(skin: PlayerSkin) = context.dataStore.edit { it[Keys.SKIN] = skin.name }
    suspend fun setCharacter(kind: CharacterKind) = context.dataStore.edit { it[Keys.CHARACTER] = kind.name }
    suspend fun setAccessory(acc: CharacterAccessory) = context.dataStore.edit { it[Keys.ACCESSORY] = acc.name }
    suspend fun setCharColor(color: CharacterColorPreset) = context.dataStore.edit { it[Keys.CHAR_COLOR] = color.name }
    suspend fun setDuet(enabled: Boolean) = context.dataStore.edit { it[Keys.DUET] = enabled }
    suspend fun setMoodOverride(override: MoodOverride) = context.dataStore.edit { it[Keys.MOOD_OVERRIDE] = override.name }
    suspend fun setBgQuality(q: BackgroundQuality) = context.dataStore.edit { it[Keys.BG_QUALITY] = q.name }
    suspend fun setMoodSensitivity(v: Float) = context.dataStore.edit { it[Keys.MOOD_SENS] = v.coerceIn(0.2f, 1.5f) }
    suspend fun setLipSyncIntensity(v: Float) = context.dataStore.edit { it[Keys.LIP_SYNC] = v.coerceIn(0f, 1.5f) }
    suspend fun setVisualizer(enabled: Boolean) = context.dataStore.edit { it[Keys.VISUALIZER] = enabled }
    suspend fun setShowDebug(show: Boolean) = context.dataStore.edit { it[Keys.DEBUG_PANEL] = show }
    suspend fun setAudioOnlyForVideo(audioOnly: Boolean) = context.dataStore.edit { it[Keys.VIDEO_AUDIO_ONLY] = audioOnly }
}
