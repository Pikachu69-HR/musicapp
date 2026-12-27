package com.example.audio

import com.example.model.LyricLine

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

object LyricsParser {
    private val lrcLineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")
    private val srtTimeRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")

    fun parseLrc(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val parsed = mutableListOf<LyricLine>()
        var hasTimestamps = false

        raw.lineSequence().forEach { line ->
            val matches = lrcLineRegex.findAll(line).toList()
            if (matches.isNotEmpty()) {
                hasTimestamps = true
                val text = matches.last().groupValues[4].trim()
                if (text.isNotEmpty()) {
                    matches.forEach { m ->
                        val min = m.groupValues[1].toLongOrNull() ?: 0L
                        val sec = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = m.groupValues[3]
                        val ms = when (fracStr.length) {
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            3 -> fracStr.toLongOrNull() ?: 0L
                            else -> 0L
                        }
                        parsed += LyricLine(min * 60_000L + sec * 1000L + ms, text)
                    }
                }
            }
        }

        return if (hasTimestamps) {
            parsed.sortedBy { it.timeMs }
        } else {
            // Plain text fallback evenly spaced across 3-second beats
            raw.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapIndexed { idx, txt -> LyricLine(idx * 3500L, txt) }
                .toList()
        }
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var idx = -1
        for (i in lines.indices) {
            if (positionMs >= lines[i].timeMs) {
                idx = i
            } else {
                break
            }
        }
        return idx
    }

    fun parseSubtitles(raw: String): List<SubtitleCue> {
        if (raw.isBlank()) return emptyList()
        val cues = mutableListOf<SubtitleCue>()
        val blocks = raw.replace("\r\n", "\n").split(Regex("\n\n+"))
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("WEBVTT") }
            val timeIdx = lines.indexOfFirst { srtTimeRegex.containsMatchIn(it) }
            if (timeIdx >= 0) {
                val m = srtTimeRegex.find(lines[timeIdx]) ?: continue
                val startMs = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
                val endMs = toMs(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
                val text = lines.drop(timeIdx + 1).joinToString(" ")
                if (text.isNotBlank()) cues += SubtitleCue(startMs, endMs, text)
            }
        }
        return cues
    }

    private fun toMs(h: String, m: String, s: String, ms: String): Long {
        return (h.toLongOrNull() ?: 0L) * 3_600_000L +
            (m.toLongOrNull() ?: 0L) * 60_000L +
            (s.toLongOrNull() ?: 0L) * 1_000L +
            (ms.toLongOrNull() ?: 0L)
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return "%d:%02d".format(min, sec)
    }
}
