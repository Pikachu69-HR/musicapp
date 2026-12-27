package com.example.audio

import android.content.Context
import android.net.Uri
import com.example.model.MoodType
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates six original, musical, playable WAV demo tracks cached locally in app storage
 * so users immediately hear rich mood-matched soundscapes, lip-sync, beat bounce, and karaoke
 * lyrics without needing to import external files first.
 */
object DemoTrackSynthesizer {
    private const val SAMPLE_RATE = 22050
    private const val TRACK_SECONDS = 24

    private data class DemoSpec(
        val id: String,
        val title: String,
        val artist: String,
        val album: String,
        val bpm: Int,
        val keyMode: String,
        val mood: MoodType,
        val colorHex: Long,
        val chordFreqs: List<DoubleArray>,
        val melodyNotes: DoubleArray,
        val bassPulse: Boolean,
        val shimmer: Boolean,
        val lrc: String,
    )

    private val demoSpecs = listOf(
        DemoSpec(
            id = "demo_happy",
            title = "Sunbeam Islands",
            artist = "MoodClay Studio",
            album = "Skyward Clay",
            bpm = 122,
            keyMode = "major",
            mood = MoodType.HAPPY,
            colorHex = 0xFFFFB74D,
            chordFreqs = listOf(
                doubleArrayOf(261.63, 329.63, 392.00), // C
                doubleArrayOf(392.00, 493.88, 587.33), // G
                doubleArrayOf(220.00, 261.63, 329.63), // Am
                doubleArrayOf(349.23, 440.00, 523.25), // F
            ),
            melodyNotes = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 659.25, 587.33, 523.25, 659.25),
            bassPulse = true,
            shimmer = true,
            lrc = """
                [00:00.50]Floating up above the pastel clouds
                [00:04.20]Golden phoenix wings begin to glow
                [00:08.00]Every rainbow painted out of clay
                [00:11.80]Dancing to the sunshine melody
                [00:15.60]Bounce along the beat and sing out loud
                [00:19.50]Bright horizons calling us to play
            """.trimIndent(),
        ),
        DemoSpec(
            id = "demo_calm",
            title = "Lanterns Under Aurora",
            artist = "MoodClay Studio",
            album = "Quiet Horizons",
            bpm = 74,
            keyMode = "major",
            mood = MoodType.CALM,
            colorHex = 0xFF4ECDC4,
            chordFreqs = listOf(
                doubleArrayOf(220.00, 277.18, 329.63), // A
                doubleArrayOf(246.94, 293.66, 369.99), // Bm
                doubleArrayOf(293.66, 369.99, 440.00), // D
                doubleArrayOf(329.63, 415.30, 493.88), // E
            ),
            melodyNotes = doubleArrayOf(440.00, 493.88, 554.37, 493.88, 440.00, 369.99, 440.00, 329.63),
            bassPulse = false,
            shimmer = true,
            lrc = """
                [00:00.80]Teal and violet ribbons fill the night
                [00:04.80]Paper lanterns drift across the lake
                [00:08.80]Giant mossy turtle sleeps in peace
                [00:12.80]Breathe in slow and let the water gleam
                [00:16.80]Starlight hums a gentle lullaby
                [00:20.40]Everything is softly drifting home
            """.trimIndent(),
        ),
        DemoSpec(
            id = "demo_sad",
            title = "Moonlit Rain Cliff",
            artist = "MoodClay Studio",
            album = "Indigo Echoes",
            bpm = 68,
            keyMode = "minor",
            mood = MoodType.SAD,
            colorHex = 0xFF6C8EF5,
            chordFreqs = listOf(
                doubleArrayOf(220.00, 261.63, 329.63), // Am
                doubleArrayOf(174.61, 220.00, 261.63), // F
                doubleArrayOf(196.00, 246.94, 293.66), // G
                doubleArrayOf(164.81, 196.00, 246.94), // Em
            ),
            melodyNotes = doubleArrayOf(440.00, 392.00, 329.63, 349.23, 329.63, 293.66, 261.63, 293.66),
            bassPulse = false,
            shimmer = false,
            lrc = """
                [00:00.70]Silver rain descends upon the cliff
                [00:04.90]Crescent moon reflects inside the mist
                [00:09.00]Lonely dragon watches far below
                [00:13.20]Quiet raindrops echo every sigh
                [00:17.20]Hold the tender melody a while
                [00:20.80]Even rainy skies will fade to dawn
            """.trimIndent(),
        ),
        DemoSpec(
            id = "demo_energetic",
            title = "Volcano Pulse",
            artist = "MoodClay Studio",
            album = "Ember Rhythm",
            bpm = 138,
            keyMode = "minor",
            mood = MoodType.ENERGETIC,
            colorHex = 0xFFFF6E40,
            chordFreqs = listOf(
                doubleArrayOf(146.83, 174.61, 220.00), // Dm
                doubleArrayOf(116.54, 146.83, 174.61), // Bb
                doubleArrayOf(130.81, 164.81, 196.00), // C
                doubleArrayOf(110.00, 130.81, 164.81), // Am
            ),
            melodyNotes = doubleArrayOf(587.33, 659.25, 698.46, 587.33, 880.00, 783.99, 698.46, 659.25),
            bassPulse = true,
            shimmer = true,
            lrc = """
                [00:00.40]Glowing runes ignite across the ridge
                [00:03.90]Sparks erupt beneath the amber sky
                [00:07.40]Fire dragon soaring through the wind
                [00:10.90]Feel the thunder pounding in the bass
                [00:14.40]Faster now the rhythm climbs the peak
                [00:18.00]Turn it up and light the night alive
            """.trimIndent(),
        ),
        DemoSpec(
            id = "demo_romantic",
            title = "Blossom Fireflies",
            artist = "MoodClay Studio",
            album = "Velvet Pastel",
            bpm = 88,
            keyMode = "major",
            mood = MoodType.ROMANTIC,
            colorHex = 0xFFFF79B0,
            chordFreqs = listOf(
                doubleArrayOf(349.23, 440.00, 523.25), // Fmaj
                doubleArrayOf(293.66, 349.23, 440.00), // Dm
                doubleArrayOf(233.08, 293.66, 349.23), // Bb
                doubleArrayOf(261.63, 329.63, 392.00), // C
            ),
            melodyNotes = doubleArrayOf(523.25, 587.33, 659.25, 587.33, 523.25, 440.00, 523.25, 587.33),
            bassPulse = false,
            shimmer = true,
            lrc = """
                [00:00.60]Cherry blossoms drift beneath the stars
                [00:04.50]Tiny golden fireflies dance near
                [00:08.50]Every heartbeat warms a rosy glow
                [00:12.50]Singing softly underneath the trees
                [00:16.50]Hand in hand inside a pastel dream
                [00:20.20]Hold this quiet wonder close to me
            """.trimIndent(),
        ),
        DemoSpec(
            id = "demo_intense",
            title = "Crimson Tempest",
            artist = "MoodClay Studio",
            album = "Storm Clay",
            bpm = 148,
            keyMode = "minor",
            mood = MoodType.INTENSE,
            colorHex = 0xFFE53955,
            chordFreqs = listOf(
                doubleArrayOf(110.00, 130.81, 164.81), // Am
                doubleArrayOf(98.00, 123.47, 146.83),  // G
                doubleArrayOf(87.31, 110.00, 130.81),  // F
                doubleArrayOf(82.41, 103.83, 123.47),  // E
            ),
            melodyNotes = doubleArrayOf(440.00, 440.00, 493.88, 523.25, 659.25, 523.25, 493.88, 415.30),
            bassPulse = true,
            shimmer = false,
            lrc = """
                [00:00.40]Crimson clouds assemble on the ridge
                [00:03.70]Lightning splits the shadowed giant sky
                [00:07.00]Driving drums collide with every step
                [00:10.30]Stand your ground before the roaring storm
                [00:13.80]Echoes shake the canyon into dust
                [00:17.20]Ride the final crest of thunder now
            """.trimIndent(),
        ),
    )

    suspend fun ensureDemoTracks(context: Context): List<Track> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "demo_audio").apply { mkdirs() }
        demoSpecs.mapIndexed { idx, spec ->
            val file = File(dir, "${spec.id}.wav")
            if (!file.exists() || file.length() < 1024L) {
                writeWav(file, spec)
            }
            Track(
                id = spec.id,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                uri = Uri.fromFile(file).toString(),
                durationMs = TRACK_SECONDS * 1000L,
                isVideo = false,
                isDemo = true,
                isFavorite = idx == 0 || idx == 1,
                bpm = spec.bpm,
                keyMode = spec.keyMode,
                moodHint = spec.mood,
                lyricsLrc = spec.lrc,
                coverColorHex = spec.colorHex,
                addedAtMs = System.currentTimeMillis() - idx * 1000L,
            )
        }
    }

    private fun writeWav(file: File, spec: DemoSpec) {
        val totalSamples = SAMPLE_RATE * TRACK_SECONDS
        val pcmBytes = ByteArray(totalSamples * 2)
        val buffer = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)

        val beatDur = 60.0 / spec.bpm
        val chordDur = beatDur * 4.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val chordIdx = ((t / chordDur).toInt()) % spec.chordFreqs.size
            val chord = spec.chordFreqs[chordIdx]

            val beatPos = (t % beatDur) / beatDur
            val noteIdx = ((t / (beatDur * 0.5)).toInt()) % spec.melodyNotes.size
            val notePhase = (t % (beatDur * 0.5)) / (beatDur * 0.5)
            val melFreq = spec.melodyNotes[noteIdx]

            // Soft pad chord
            var pad = 0.0
            for (f in chord) {
                pad += sin(2.0 * PI * f * t)
                if (spec.shimmer) {
                    pad += 0.25 * sin(2.0 * PI * (f * 2.0) * t)
                }
            }
            pad /= chord.size.toDouble()
            val padEnv = 0.24 + 0.08 * sin(2.0 * PI * 0.25 * t)

            // Plucked bell/synth melody
            val melEnv = exp(-4.8 * notePhase)
            val melody = (sin(2.0 * PI * melFreq * t) +
                0.35 * sin(2.0 * PI * melFreq * 2.0 * t)) * melEnv * 0.24

            // Kick / warm bass pulse
            val bass = if (spec.bassPulse) {
                val kickFreq = 58.0 + 95.0 * exp(-24.0 * beatPos)
                val kickEnv = exp(-7.5 * beatPos)
                sin(2.0 * PI * kickFreq * t) * kickEnv * 0.42
            } else {
                val root = chord[0] * 0.5
                sin(2.0 * PI * root * t) * 0.22
            }

            // Soft master fade-in / fade-out
            val fadeIn = (t / 0.5).coerceIn(0.0, 1.0)
            val fadeOut = ((TRACK_SECONDS - t) / 1.2).coerceIn(0.0, 1.0)
            val sample = ((pad * padEnv + melody + bass) * fadeIn * fadeOut * 0.85)
                .coerceIn(-0.98, 0.98)

            buffer.putShort((sample * Short.MAX_VALUE).toInt().toShort())
        }

        val header = ByteArrayOutputStream().apply {
            val dataSize = pcmBytes.size
            val totalSize = 36 + dataSize
            val bb = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            bb.put("RIFF".toByteArray())
            bb.putInt(totalSize)
            bb.put("WAVE".toByteArray())
            bb.put("fmt ".toByteArray())
            bb.putInt(16) // PCM chunk size
            bb.putShort(1) // PCM format
            bb.putShort(1) // Mono
            bb.putInt(SAMPLE_RATE)
            bb.putInt(SAMPLE_RATE * 2) // Byte rate
            bb.putShort(2) // Block align
            bb.putShort(16) // Bits per sample
            bb.put("data".toByteArray())
            bb.putInt(dataSize)
            write(bb.array())
        }.toByteArray()

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBytes)
        }
    }
}
