package com.vodavodochka.osucore.beatmap

import com.vodavodochka.osucore.beatmap.models.Beatmap
import com.vodavodochka.osucore.beatmap.models.BeatmapEvents
import com.vodavodochka.osucore.beatmap.models.BreakPeriod
import com.vodavodochka.osucore.beatmap.models.DifficultySettings
import com.vodavodochka.osucore.beatmap.models.HitObject
import com.vodavodochka.osucore.beatmap.models.RgbColor
import com.vodavodochka.osucore.beatmap.models.TimingPoint


class OsuBeatmapParser {
    fun parse(lines: List<String>): Beatmap {
        var formatVersion = 14
        var currentSection = ""

        val general = mutableMapOf<String, String>()
        val editor = mutableMapOf<String, String>()
        val metadata = mutableMapOf<String, String>()
        val diffMap = mutableMapOf<String, String>()
        val timingPoints = mutableListOf<TimingPoint>()
        val hitObjects = mutableListOf<HitObject>()

        var bgFilename: String? = null
        var videoFilename: String? = null
        var videoOffset = 0
        val breaks = mutableListOf<BreakPeriod>()

        val colorsMap = sortedMapOf<Int, RgbColor>()

        for (rawLine in lines) {
            val line = rawLine.removePrefix("\uFEFF").trim()
            if (line.isEmpty() || line.startsWith("//")) continue

            if (line.startsWith("osu file format v")) {
                formatVersion = line.removePrefix("osu file format v").trim().toIntOrNull() ?: 14
                continue
            }

            if (line.startsWith("[") && line.endsWith("]")) {
                currentSection = line.substring(1, line.length - 1)
                continue
            }

            when (currentSection) {
                "General" -> parseKeyValue(line, general)
                "Editor" -> parseKeyValue(line, editor)
                "Metadata" -> parseKeyValue(line, metadata)
                "Difficulty" -> parseKeyValue(line, diffMap)
                "Events" -> {
                    val parts = line.split(',').map { it.trim() }
                    when (parts.firstOrNull()) {
                        "0" -> if (parts.size >= 3) {
                            bgFilename = parts[2].removeSurrounding("\"")
                        }

                        "1", "Video" -> if (parts.size >= 3) {
                            videoOffset = parts[1].toIntOrNull() ?: 0
                            videoFilename = parts[2].removeSurrounding("\"")
                        }

                        "2", "Break" -> if (parts.size >= 3) {
                            val start = parts[1].toDoubleOrNull()
                            val end = parts[2].toDoubleOrNull()
                            if (start != null && end != null) {
                                breaks.add(BreakPeriod(start, end))
                            }
                        }
                    }
                }
                "Colours" -> {
                    val idx = line.indexOf(':')
                    if (idx != -1) {
                        val key = line.substring(0, idx).trim()
                        val rgbParts = line.substring(idx + 1).split(',').map { it.trim() }
                        if (key.startsWith("Combo") && rgbParts.size >= 3) {
                            val comboNum = key.removePrefix("Combo").toIntOrNull() ?: 0
                            val r = rgbParts[0].toIntOrNull() ?: 0
                            val g = rgbParts[1].toIntOrNull() ?: 0
                            val b = rgbParts[2].toIntOrNull() ?: 0
                            colorsMap[comboNum] = RgbColor(r, g, b)
                        }
                    }
                }
                "TimingPoints" -> parseTimingPoint(line)?.let { timingPoints.add(it) }
                "HitObjects" -> parseHitObject(line)?.let { hitObjects.add(it) }
            }
        }

        if (general["Mode"] != "0") throw Exception("Unsupported game mode")

        val difficulty = DifficultySettings(
            hpDrainRate = diffMap["HPDrainRate"]?.toFloatOrNull() ?: 5f,
            circleSize = diffMap["CircleSize"]?.toFloatOrNull() ?: 5f,
            overallDifficulty = diffMap["OverallDifficulty"]?.toFloatOrNull() ?: 5f,
            approachRate = diffMap["ApproachRate"]?.toFloatOrNull()
                ?: diffMap["OverallDifficulty"]?.toFloatOrNull() ?: 5f,
            sliderMultiplier = diffMap["SliderMultiplier"]?.toDoubleOrNull() ?: 1.4,
            sliderTickRate = diffMap["SliderTickRate"]?.toDoubleOrNull() ?: 1.0
        )

        val events = BeatmapEvents(bgFilename, videoFilename, videoOffset, breaks)

        return Beatmap(
            formatVersion = formatVersion,
            general = general,
            editor = editor,
            metadata = metadata,
            difficulty = difficulty,
            events = events,
            timingPoints = timingPoints.sortedBy { it.time },
            comboColors = colorsMap.values.toList(),
            hitObjects = hitObjects.sortedBy { it.time },
            stackLeniency = general["StackLeniency"]?.toDoubleOrNull() ?: 0.7,
            audio = general["AudioFilename"].orEmpty()
        )
    }

    private fun parseKeyValue(line: String, target: MutableMap<String, String>) {
        val idx = line.indexOf(':')
        if (idx != -1) {
            target[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
        }
    }

    private fun parseTimingPoint(line: String): TimingPoint? {
        val parts = line.split(',').map { it.trim() }
        if (parts.size < 2) return null

        val beatLength = parts[1].toDoubleOrNull() ?: return null
        return TimingPoint(
            time = parts[0].toDoubleOrNull() ?: return null,
            beatLength = beatLength,
            meter = parts.getOrNull(2)?.toIntOrNull() ?: 4,
            sampleSet = parts.getOrNull(3)?.toIntOrNull() ?: 0,
            sampleIndex = parts.getOrNull(4)?.toIntOrNull() ?: 0,
            volume = parts.getOrNull(5)?.toIntOrNull() ?: 100,
            uninherited = parts.getOrNull(6)?.toIntOrNull()?.let { it == 1 } ?: (beatLength > 0),
            effects = parts.getOrNull(7)?.toIntOrNull() ?: 0
        )
    }

    private fun parseHitObject(line: String): HitObject? {
        val parts = line.split(',').map { it.trim() }
        if (parts.size < 5) return null
        return HitObject(
            x = parts[0].toDoubleOrNull()?.toInt() ?: return null,
            y = parts[1].toDoubleOrNull()?.toInt() ?: return null,
            time = parts[2].toDoubleOrNull()?.toInt() ?: return null,
            type = parts[3].toIntOrNull() ?: return null,
            hitSound = parts[4].toIntOrNull() ?: 0,
            extraParams = parts.drop(5),
        )
    }
}
