package com.vodavodochka.osucore.mods.models

import kotlin.math.floor

data class AdjustedDifficulty(
    val cs: Float,
    val ar: Float,
    val od: Float,
    val hp: Float,
    val flipY: Boolean,
) {
    val circleRadiusOsu get() = 54.4f - 4.48f * cs
    val preemptUn: Double  get() = (when {
        ar < 5f -> 1200.0 + 600 * (5 - ar) / 5
        else -> 1200.0 - 750 * (ar - 5) / 5
    })
    val preempt: Int get() = floor((preemptUn).toFloat()).toInt()
    val window300 get() = 80.0 - 6.0 * od
}
