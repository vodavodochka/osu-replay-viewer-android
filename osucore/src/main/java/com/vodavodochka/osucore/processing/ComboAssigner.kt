package com.vodavodochka.osucore.processing

import com.vodavodochka.osucore.beatmap.models.RgbColor
import com.vodavodochka.osucore.processing.models.OsuObject
import com.vodavodochka.osucore.processing.models.Spinner

val DEFAULT_OSU_COLORS = listOf<RgbColor>(
    RgbColor(255, 192, 0),   // Combo1
    RgbColor(0, 202, 0),     // Combo2
    RgbColor(18, 124, 255),  // Combo3
    RgbColor(242, 24, 57)    // Combo4
)

object ComboAssigner {
    fun assignCombo(objects: List<OsuObject>, beatmapColors: List<RgbColor>) {
        if (objects.isEmpty()) return

        var indexInCombo = 0
        var comboIndex = 1
        var forceNewCombo = true
        val colors = beatmapColors.ifEmpty { DEFAULT_OSU_COLORS }

        for (obj in objects) {
            if (obj is Spinner) {
                obj.comboIndex = comboIndex
                obj.indexInCombo = 1
                forceNewCombo = true
                continue
            }
            if (obj.isNewCombo || forceNewCombo) {
                indexInCombo = 1
                val step = if (obj == objects.first()) obj.comboSkip else (obj.comboSkip + 1)
                comboIndex = (comboIndex + step) % colors.size
                forceNewCombo = false
            } else {
                indexInCombo++
            }
            obj.comboIndex = comboIndex
            obj.indexInCombo = indexInCombo
        }
    }
}
