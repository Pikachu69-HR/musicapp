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
import com.example.model.CustomArtShape
import com.example.model.CustomPlayStyle
import com.example.model.CustomThemeConfig
import com.example.model.GlassTintMode
import com.example.model.MoodOverride
import com.example.model.PlayerSkin
import com.example.ui.theme.ClayThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.datastore.preferences.core.longPreferencesKey

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "moodclay_prefs")

data class PlayerSettings(
    val themeId: ClayThemeId = ClayThemeId.PASTEL_BENTO,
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
    val customTheme: CustomThemeConfig = CustomThemeConfig(),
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

        // User-built Custom Theme Builder keys
        val CT_ENABLED = booleanPreferencesKey("custom_theme_enabled")
        val CT_PHOTO_PATH = stringPreferencesKey("custom_theme_photo_path")
        val CT_BLUR_DP = floatPreferencesKey("custom_theme_blur_dp")
        val CT_DIM_ALPHA = floatPreferencesKey("custom_theme_dim_alpha")
        val CT_GLASS_ALPHA = floatPreferencesKey("custom_theme_glass_alpha")
        val CT_CORNER_DP = floatPreferencesKey("custom_theme_corner_dp")
        val CT_ACCENT_ARGB = longPreferencesKey("custom_theme_accent_argb")
        val CT_TINT_MODE = stringPreferencesKey("custom_theme_tint_mode")
        val CT_PLAY_STYLE = stringPreferencesKey("custom_theme_play_style")
        val CT_ART_SHAPE = stringPreferencesKey("custom_theme_art_shape")
    }

    val settingsFlow: Flow<PlayerSettings> = context.dataStore.data.map { prefs ->
        val customTheme = CustomThemeConfig(
            enabled = prefs[Keys.CT_ENABLED] ?: false,
            backgroundPhotoPath = prefs[Keys.CT_PHOTO_PATH]?.takeIf { it.isNotBlank() },
            blurDp = (prefs[Keys.CT_BLUR_DP] ?: 6f).coerceIn(0f, 24f),
            dimAlpha = (prefs[Keys.CT_DIM_ALPHA] ?: 0.22f).coerceIn(0f, 0.78f),
            glassAlpha = (prefs[Keys.CT_GLASS_ALPHA] ?: 0.34f).coerceIn(0.08f, 0.78f),
            cornerRadiusDp = (prefs[Keys.CT_CORNER_DP] ?: 28f).coerceIn(10f, 38f),
            accentArgb = prefs[Keys.CT_ACCENT_ARGB] ?: 0xFFF7BAC6L,
            tintMode = prefs[Keys.CT_TINT_MODE]?.let { runCatching { GlassTintMode.valueOf(it) }.getOrNull() }
                ?: GlassTintMode.FROST_LIGHT,
            playStyle = prefs[Keys.CT_PLAY_STYLE]?.let { runCatching { CustomPlayStyle.valueOf(it) }.getOrNull() }
                ?: CustomPlayStyle.GLASS,
            artShape = prefs[Keys.CT_ART_SHAPE]?.let { runCatching { CustomArtShape.valueOf(it) }.getOrNull() }
                ?: CustomArtShape.ROUNDED,
        )
        PlayerSettings(
            themeId = prefs[Keys.THEME]?.let { runCatching { ClayThemeId.valueOf(it) }.getOrNull() }
                ?: ClayThemeId.PASTEL_BENTO,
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
            customTheme = customTheme,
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

    suspend fun saveCustomTheme(cfg: CustomThemeConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CT_ENABLED] = cfg.enabled
            if (cfg.backgroundPhotoPath.isNullOrBlank()) {
                prefs.remove(Keys.CT_PHOTO_PATH)
            } else {
                prefs[Keys.CT_PHOTO_PATH] = cfg.backgroundPhotoPath
            }
            prefs[Keys.CT_BLUR_DP] = cfg.blurDp.coerceIn(0f, 24f)
            prefs[Keys.CT_DIM_ALPHA] = cfg.dimAlpha.coerceIn(0f, 0.78f)
            prefs[Keys.CT_GLASS_ALPHA] = cfg.glassAlpha.coerceIn(0.08f, 0.78f)
            prefs[Keys.CT_CORNER_DP] = cfg.cornerRadiusDp.coerceIn(10f, 38f)
            prefs[Keys.CT_ACCENT_ARGB] = cfg.accentArgb
            prefs[Keys.CT_TINT_MODE] = cfg.tintMode.name
            prefs[Keys.CT_PLAY_STYLE] = cfg.playStyle.name
            prefs[Keys.CT_ART_SHAPE] = cfg.artShape.name
        }
    }
}
