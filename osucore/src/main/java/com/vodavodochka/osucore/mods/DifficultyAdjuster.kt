package com.vodavodochka.osucore.mods

import com.vodavodochka.osucore.beatmap.models.DifficultySettings
import com.vodavodochka.osucore.mods.models.AdjustedDifficulty
import com.vodavodochka.osucore.mods.models.Mod
import kotlin.math.min

object DifficultyAdjuster {
    fun adjust(base: DifficultySettings, mods: Set<Mod>): AdjustedDifficulty {
        var cs = base.circleSize
        var ar = base.approachRate
        var od = base.overallDifficulty
        var hp = base.hpDrainRate

        if (Mod.HardRock in mods) {
            cs = min(cs * 1.3f, 10f)
            ar = min(ar * 1.4f, 10f)
            od = min(od * 1.4f, 10f)
            hp = min(hp * 1.4f, 10f)
        }
        if (Mod.Easy in mods) {
            cs *= 0.5f
            ar *= 0.5f
            od *= 0.5f
            hp *= 0.5f
        }

        return AdjustedDifficulty(cs, ar, od, hp, Mod.HardRock in mods)
    }
}