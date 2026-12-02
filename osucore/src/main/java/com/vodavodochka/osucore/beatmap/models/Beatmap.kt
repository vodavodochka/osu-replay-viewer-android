package com.vodavodochka.osucore.beatmap.models

import com.vodavodochka.osucore.beatmap.models.BeatmapEvents

data class Beatmap(
    val formatVersion: Int,
    val general: Map<String, String>,
    val editor: Map<String, String>,
    val metadata: Map<String, String>,
    val difficulty: DifficultySettings,
    val events: BeatmapEvents,
    val timingPoints: List<TimingPoint>,
    val comboColors: List<RgbColor>,
    val hitObjects: List<HitObject>,
    val stackLeniency: Double,
    val audio: String
)