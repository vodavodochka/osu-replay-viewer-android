package com.vodavodochka.osucore.beatmap.models

data class HitObject(
    val x: Int,
    val y: Int,
    val time: Int,
    val type: Int,
    val hitSound: Int,
    val extraParams: List<String>,
) {
    val isCircle: Boolean get() = (type and 1) != 0
    val isSlider: Boolean get() = (type and 2) != 0
    val isNewCombo: Boolean get() = (type and 4) != 0
    val isSpinner: Boolean get() = (type and 8) != 0
    val comboSkip: Int get() = (type shr 4) and 7
}