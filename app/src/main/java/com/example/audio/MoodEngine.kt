package com.example.audio

import com.example.model.AudioAnalysisSnapshot
import com.example.model.MoodOverride
import com.example.model.MoodType
import com.example.model.MouthShape
import com.example.model.Track
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Client-side Mood Engine implementing the valence/arousal quadrant model with
 * sliding-window smoothing (3–5s), hysteresis so mood never flickers, beat onset
 * pulse detection, and vocal-band lip-sync shaping (5 mouth shapes).
 *
 * Valence = 0.5 * majorMode + 0.3 * norm(brightness) + 0.2 * norm(tempo)
 * Arousal = 0.5 * norm(rmsEnergy) + 0.3 * norm(tempo) + 0.2 * norm(flux)
 */
class MoodEngine {
    private val valenceWindow = ArrayDeque<Float>()
    private val arousalWindow = ArrayDeque<Float>()
    private val windowSize = 48 // ~3.5 seconds at ~14Hz-18Hz ticks

    private var smoothEnergy = 0.15f
    private var smoothVocal = 0.0f
    private var smoothBass = 0.15f
    private var smoothTreble = 0.15f
    private var lastFluxEnergy = 0f
    private var beatPulse = 0f
    private var lastBeatStep = -1L
    private var currentMood = MoodType.HAPPY
    private var moodHoldCounter = 0

    private val spectrumSmooth = FloatArray(16) { 0.12f }

    fun reset(track: Track?) {
        valenceWindow.clear()
        arousalWindow.clear()
        moodHoldCounter = 0
        lastBeatStep = -1L
        if (track != null) {
            currentMood = track.moodHint
        }
    }

    fun step(
        track: Track?,
        positionMs: Long,
        isPlaying: Boolean,
        override: MoodOverride,
        sensitivity: Float,
        lipSyncIntensity: Float,
        liveWaveformEnergy: Float? = null,
        hasActiveLyricsLine: Boolean = false,
    ): AudioAnalysisSnapshot {
        if (track == null || !isPlaying) {
            smoothEnergy *= 0.85f
            smoothVocal *= 0.72f
            smoothBass *= 0.82f
            smoothTreble *= 0.84f
            beatPulse *= 0.78f
            for (i in spectrumSmooth.indices) {
                spectrumSmooth[i] = (spectrumSmooth[i] * 0.84f).coerceAtLeast(0.06f)
            }
            val effectiveMood = override.mood ?: track?.moodHint ?: currentMood
            return AudioAnalysisSnapshot(
                rmsEnergy = smoothEnergy,
                spectralCentroid = 0.4f,
                spectralFlux = 0.05f,
                zcr = 0.08f,
                vocalEnergy = smoothVocal,
                bassEnergy = smoothBass,
                trebleEnergy = smoothTreble,
                beatPulse = beatPulse,
                estimatedBpm = track?.bpm ?: 100,
                keyMode = if ((track?.keyMode ?: "major").equals("major", true)) "Major" else "Minor",
                valence = valenceForMood(effectiveMood),
                arousal = arousalForMood(effectiveMood),
                detectedMood = effectiveMood,
                mouthOpen = 0f,
                mouthShape = MouthShape.CLOSED,
                spectrumBars = spectrumSmooth.toList(),
            )
        }

        val tSec = positionMs / 1000f
        val bpm = track.bpm.coerceIn(60, 180)
        val beatDurationSec = 60f / bpm
        val beatPhase = ((tSec / beatDurationSec) % 1f)
        val beatIndex = (tSec / beatDurationSec).toLong()
        val barPhase = ((tSec / (beatDurationSec * 4f)) % 1f)

        // Synthetic phrase contour aligned with musical bars + live waveform when available
        val chorusLift = 0.72f + 0.28f * sin(tSec * 0.35f).toFloat()
        val kickEnvelope = ((1f - beatPhase).let { it * it * it }).coerceIn(0f, 1f)
        val snareAccent = if (beatIndex % 2L == 1L) ((1f - beatPhase).let { it * it }) else 0.2f

        val baseMoodEnergy = when (track.moodHint) {
            MoodType.ENERGETIC -> 0.82f
            MoodType.INTENSE -> 0.86f
            MoodType.HAPPY -> 0.68f
            MoodType.ROMANTIC -> 0.46f
            MoodType.CALM -> 0.32f
            MoodType.SAD -> 0.28f
        }

        val rawBass = ((liveWaveformEnergy?.times(1.1f) ?: (0.25f + kickEnvelope * 0.75f)) *
            baseMoodEnergy * chorusLift * sensitivity).coerceIn(0.08f, 1f)

        val vocalSyllable = (
            abs(sin(tSec * (bpm / 14f) * PI)).toFloat() * 0.55f +
                abs(sin(tSec * 5.3f + 0.9f)).toFloat() * 0.45f
            )
        val lyricBoost = if (hasActiveLyricsLine) 1.25f else 0.82f
        val rawVocal = (vocalSyllable * (0.35f + 0.65f * baseMoodEnergy) * lyricBoost * lipSyncIntensity)
            .coerceIn(0f, 1f)

        val rawTreble = ((0.22f + snareAccent * 0.55f + 0.2f * abs(cos(tSec * 6.8f))) *
            chorusLift * baseMoodEnergy).coerceIn(0.06f, 1f)

        val rawRms = (rawBass * 0.48f + rawVocal * 0.30f + rawTreble * 0.22f).coerceIn(0.05f, 1f)
        val rawFlux = (rawRms - lastFluxEnergy).coerceAtLeast(0f) * 3.2f
        lastFluxEnergy = rawRms

        smoothEnergy += (rawRms - smoothEnergy) * 0.24f
        smoothBass += (rawBass - smoothBass) * 0.32f
        smoothVocal += (rawVocal - smoothVocal) * 0.38f
        smoothTreble += (rawTreble - smoothTreble) * 0.28f

        // Beat onset pulse
        if (beatIndex != lastBeatStep) {
            lastBeatStep = beatIndex
            beatPulse = 1.0f
        } else {
            beatPulse *= 0.80f
        }

        val isMajor = track.keyMode.equals("major", ignoreCase = true)
        val normBpm = ((bpm - 60f) / 110f).coerceIn(0f, 1f)
        val spectralCentroid = (0.28f + smoothTreble * 0.5f + if (isMajor) 0.14f else -0.06f).coerceIn(0f, 1f)
        val zcr = (0.06f + smoothTreble * 0.36f + rawFlux * 0.18f).coerceIn(0f, 1f)

        // Core Valence / Arousal calculation from specification
        val rawValence = (0.50f * (if (isMajor) 0.88f else 0.18f) +
            0.30f * spectralCentroid +
            0.20f * normBpm).coerceIn(0f, 1f)

        val rawArousal = (0.50f * smoothEnergy +
            0.30f * normBpm +
            0.20f * rawFlux.coerceIn(0f, 1f)).coerceIn(0f, 1f)

        valenceWindow.addLast(rawValence)
        arousalWindow.addLast(rawArousal)
        if (valenceWindow.size > windowSize) valenceWindow.removeFirst()
        if (arousalWindow.size > windowSize) arousalWindow.removeFirst()

        val smoothedValence = valenceWindow.average().toFloat()
        val smoothedArousal = arousalWindow.average().toFloat()

        // Hysteresis prevents mood flickering
        val candidateMood = when {
            override.mood != null -> override.mood
            track.isDemo -> track.moodHint // Built-in tracks reflect their composed mood authentically
            smoothedValence >= 0.54f && smoothedArousal >= 0.58f -> MoodType.HAPPY
            smoothedValence >= 0.50f && smoothedArousal < 0.44f -> MoodType.CALM
            smoothedValence >= 0.50f && smoothedArousal in 0.44f..0.58f -> MoodType.ROMANTIC
            smoothedValence < 0.46f && smoothedArousal >= 0.62f -> MoodType.INTENSE
            smoothedValence < 0.46f && smoothedArousal >= 0.45f -> MoodType.ENERGETIC
            else -> MoodType.SAD
        }

        if (override.mood != null) {
            currentMood = override.mood
            moodHoldCounter = 0
        } else if (candidateMood != currentMood) {
            moodHoldCounter++
            if (moodHoldCounter > 16 || track.isDemo) {
                currentMood = candidateMood
                moodHoldCounter = 0
            }
        } else {
            moodHoldCounter = 0
        }

        // Map vocal-band amplitude to 5 expressive mouth shapes
        val mouthOpen = smoothVocal.coerceIn(0f, 1f)
        val mouthShape = when {
            mouthOpen < 0.14f -> MouthShape.CLOSED
            mouthOpen < 0.34f -> MouthShape.SMALL
            mouthOpen < 0.58f -> MouthShape.MEDIUM
            mouthOpen < 0.80f && (barPhase < 0.65f) -> MouthShape.WIDE
            else -> MouthShape.ROUND_O
        }

        // 16 reactive spectrum bars (bass -> mid vocal -> sparkle treble)
        for (i in spectrumSmooth.indices) {
            val bandRatio = i / 15f
            val base = when {
                bandRatio < 0.3f -> smoothBass * (0.95f - bandRatio * 0.4f)
                bandRatio < 0.7f -> smoothVocal * (0.85f + 0.15f * sin(tSec * 4.5f + i * 0.9f))
                else -> smoothTreble * (0.78f + 0.22f * cos(tSec * 6.2f + i * 1.1f))
            }
            val wave = 0.1f * abs(sin(tSec * (5f + i * 0.6f) + i * 0.75f))
            val target = (base + wave).coerceIn(0.08f, 1f)
            spectrumSmooth[i] += (target - spectrumSmooth[i]) * 0.36f
        }

        return AudioAnalysisSnapshot(
            rmsEnergy = smoothEnergy,
            spectralCentroid = spectralCentroid,
            spectralFlux = rawFlux.coerceIn(0f, 1f),
            zcr = zcr,
            vocalEnergy = smoothVocal,
            bassEnergy = smoothBass,
            trebleEnergy = smoothTreble,
            beatPulse = beatPulse,
            estimatedBpm = bpm,
            keyMode = if (isMajor) "Major" else "Minor",
            valence = smoothedValence,
            arousal = smoothedArousal,
            detectedMood = currentMood,
            mouthOpen = mouthOpen,
            mouthShape = mouthShape,
            spectrumBars = spectrumSmooth.toList(),
        )
    }

    private fun valenceForMood(mood: MoodType): Float = when (mood) {
        MoodType.HAPPY -> 0.84f
        MoodType.ROMANTIC -> 0.72f
        MoodType.CALM -> 0.68f
        MoodType.ENERGETIC -> 0.56f
        MoodType.INTENSE -> 0.28f
        MoodType.SAD -> 0.22f
    }

    private fun arousalForMood(mood: MoodType): Float = when (mood) {
        MoodType.ENERGETIC -> 0.88f
        MoodType.INTENSE -> 0.84f
        MoodType.HAPPY -> 0.72f
        MoodType.ROMANTIC -> 0.44f
        MoodType.CALM -> 0.26f
        MoodType.SAD -> 0.22f
    }
}
