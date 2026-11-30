package com.vodavodochka.osucore.beatmap.models


data class TimingPoint(
    val time: Double,
    val beatLength: Double,
    val meter: Int,
    val sampleSet: Int,
    val sampleIndex: Int,
    val volume: Int,
    val uninherited: Boolean,
    val effects: Int,
) {
    val isKiai: Boolean get() = (effects and 1) != 0
    val bpm: Double get() = 60000.0 / beatLength
    val sliderVelocity: Double get() = (-100.0 / beatLength).coerceIn(0.1, 10.0)
}
