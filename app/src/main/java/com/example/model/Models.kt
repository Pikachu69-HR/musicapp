package com.example.model

import androidx.compose.ui.graphics.Color

enum class AppMode(val label: String) {
    NORMAL("Player"),
    CHARACTER("Character"),
    VIDEO("Video"),
}

enum class MainTab(val label: String) {
    NOW_PLAYING("Play"),
    LIBRARY("Library"),
    LYRICS("Lyrics"),
    EQ("FX"),
}

enum class PlayerSkin(val displayName: String, val subtitle: String) {
    VINYL("Clay Vinyl", "Spinning disc & tonearm"),
    CASSETTE("Clay Cassette", "Retro reels & window"),
    BLOB("Blob Player", "Bass-reactive morph"),
    CAPSULE("Capsule Bar", "Floating sleek pill"),
    ORBIT("Orbit", "Planet ring controls"),
    EQUALIZER("Pixel Clay EQ", "Bouncing 3D bars"),
}

enum class MoodType(
    val label: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val description: String,
    val sceneTitle: String,
) {
    HAPPY(
        label = "Happy",
        primaryColor = Color(0xFFFFB74D),
        secondaryColor = Color(0xFFFF79B0),
        description = "High valence · Upbeat & joyful",
        sceneTitle = "Sky Islands & Golden Phoenix",
    ),
    CALM(
        label = "Calm",
        primaryColor = Color(0xFF4ECDC4),
        secondaryColor = Color(0xFF7B61FF),
        description = "High valence · Peaceful & dreamy",
        sceneTitle = "Aurora Lake & Giant Turtle",
    ),
    SAD(
        label = "Sad",
        primaryColor = Color(0xFF6C8EF5),
        secondaryColor = Color(0xFF9C7CE6),
        description = "Low valence · Rainy & tender",
        sceneTitle = "Moonlit Cliff & Dragon",
    ),
    ENERGETIC(
        label = "Energetic",
        primaryColor = Color(0xFFFF6E40),
        secondaryColor = Color(0xFFFFC107),
        description = "High arousal · Fiery & driving",
        sceneTitle = "Volcano Peak & Fire Dragon",
    ),
    ROMANTIC(
        label = "Romantic",
        primaryColor = Color(0xFFFF79B0),
        secondaryColor = Color(0xFFFFC1E3),
        description = "Warm glow · Soft & heartfelt",
        sceneTitle = "Cherry Blossoms & Fireflies",
    ),
    INTENSE(
        label = "Intense",
        primaryColor = Color(0xFFE53955),
        secondaryColor = Color(0xFF6A1B4D),
        description = "Low valence · Stormy & bold",
        sceneTitle = "Crimson Storm & Titan",
    ),
}

enum class MoodOverride(val label: String, val mood: MoodType?) {
    AUTO("Auto", null),
    HAPPY("Happy", MoodType.HAPPY),
    CALM("Calm", MoodType.CALM),
    SAD("Sad", MoodType.SAD),
    ENERGETIC("Energetic", MoodType.ENERGETIC),
    ROMANTIC("Romantic", MoodType.ROMANTIC),
    INTENSE("Intense", MoodType.INTENSE),
}

enum class CharacterKind(val displayName: String) {
    CAT("Mochi Cat"),
    ROBOT("Beep Bot"),
    BLOB("Puffy Blob"),
    DRAGON("Ember Dragon"),
}

enum class CharacterAccessory(val displayName: String) {
    NONE("None"),
    HEADPHONES("Phones"),
    CROWN("Crown"),
    BOW("Ribbon"),
    GLASSES("Shades"),
}

enum class CharacterColorPreset(val displayName: String, val color: Color, val accent: Color) {
    CREAM("Cream", Color(0xFFFFF3E0), Color(0xFFFF8A80)),
    LAVENDER("Lavender", Color(0xFFD8C9FF), Color(0xFFFF79B0)),
    MINT("Mint", Color(0xFFBDF2DF), Color(0xFF1EA896)),
    PEACH("Peach", Color(0xFFFFCCB8), Color(0xFFFF6E40)),
    SKY("Sky", Color(0xFFBCE0FF), Color(0xFF3E8EF7)),
    BERRY("Berry", Color(0xFFFFB5D0), Color(0xFFD81B60)),
}

enum class MouthShape { CLOSED, SMALL, MEDIUM, WIDE, ROUND_O }

enum class BackgroundQuality(val displayName: String, val particleScale: Float) {
    HIGH("High", 1.0f),
    MEDIUM("Medium", 0.55f),
    LOW("Low", 0.25f),
    OFF("Off", 0f),
}

enum class RepeatMode(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One"),
}

enum class LibrarySort(val label: String) {
    RECENT("Recent"),
    TITLE("Title"),
    ARTIST("Artist"),
    MOOD("Mood"),
    FAVORITES("Favorites"),
}

enum class EqPreset(val displayName: String, val bandLevels: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    CLAY_POP("Clay Pop", listOf(0.3f, 0.25f, 0.1f, -0.05f, 0.1f, 0.25f, 0.3f, 0.2f, 0.15f, 0.1f)),
    BASS_BOOST("Bass", listOf(0.75f, 0.65f, 0.45f, 0.15f, 0f, 0f, 0.05f, 0.1f, 0.1f, 0.05f)),
    VOCAL("Vocal", listOf(-0.2f, -0.15f, 0f, 0.25f, 0.5f, 0.55f, 0.35f, 0.1f, 0f, -0.1f)),
    DREAMY("Dreamy", listOf(0.2f, 0.1f, -0.1f, 0.05f, 0.2f, 0.35f, 0.4f, 0.5f, 0.45f, 0.35f)),
    ELECTRONIC("Electro", listOf(0.6f, 0.5f, 0.2f, -0.1f, -0.15f, 0.1f, 0.35f, 0.45f, 0.5f, 0.4f)),
    ROCK("Rock", listOf(0.45f, 0.3f, 0.15f, -0.15f, -0.1f, 0.15f, 0.35f, 0.4f, 0.35f, 0.25f)),
}

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val uri: String,
    val durationMs: Long,
    val isVideo: Boolean = false,
    val isDemo: Boolean = false,
    val isFavorite: Boolean = false,
    val bpm: Int = 110,
    val keyMode: String = "major",
    val moodHint: MoodType = MoodType.HAPPY,
    val lyricsLrc: String = "",
    val subtitlesText: String = "",
    val coverColorHex: Long = 0xFFFF9ECB,
    val artUri: String? = null,
    val addedAtMs: Long = 0L,
)

data class AudioAnalysisSnapshot(
    val rmsEnergy: Float = 0.2f,
    val spectralCentroid: Float = 0.45f,
    val spectralFlux: Float = 0.15f,
    val zcr: Float = 0.1f,
    val vocalEnergy: Float = 0.2f,
    val bassEnergy: Float = 0.25f,
    val trebleEnergy: Float = 0.2f,
    val beatPulse: Float = 0f,
    val estimatedBpm: Int = 110,
    val keyMode: String = "Major",
    val valence: Float = 0.65f,
    val arousal: Float = 0.55f,
    val detectedMood: MoodType = MoodType.HAPPY,
    val mouthOpen: Float = 0f,
    val mouthShape: MouthShape = MouthShape.CLOSED,
    val spectrumBars: List<Float> = List(16) { 0.15f },
)
