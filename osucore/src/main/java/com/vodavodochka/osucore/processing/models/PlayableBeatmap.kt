package com.vodavodochka.osucore.processing.models

import com.vodavodochka.osucore.beatmap.models.BreakPeriod
import com.vodavodochka.osucore.beatmap.models.RgbColor
import com.vodavodochka.osucore.mods.models.AdjustedDifficulty
import com.vodavodochka.osucore.processing.TimingLookup

data class PlayableBeatmap(
    val objects: List<OsuObject>,
    val difficulty: AdjustedDifficulty,
    val timing: TimingLookup,
    val breaks: List<BreakPeriod>,
    val audio: String?,
    val bg: String?,
    val video: String?,
    val videoOffset: Int?,
    val colors: List<RgbColor>,
)
