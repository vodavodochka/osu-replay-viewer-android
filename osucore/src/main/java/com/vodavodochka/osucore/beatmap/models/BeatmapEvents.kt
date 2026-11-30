package com.vodavodochka.osucore.beatmap.models

data class BeatmapEvents(
    val backgroundFilename: String? = null,
    val videoFilename: String? = null,
    val videoOffset: Int = 0,
    val breaks: List<BreakPeriod> = emptyList()
)