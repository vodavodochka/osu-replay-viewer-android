package com.vodavodochka.osucore.processing

import com.vodavodochka.osucore.beatmap.models.Beatmap
import com.vodavodochka.osucore.mods.models.AdjustedDifficulty
import com.vodavodochka.osucore.processing.models.PlayableBeatmap
import processing.StackCalculator

object BeatmapProcessor {

    fun process(beatmap: Beatmap, difficulty: AdjustedDifficulty): PlayableBeatmap {
        val timing = TimingLookup(beatmap.timingPoints)
        val objects = HitObjectFactory.create(beatmap.hitObjects, beatmap.difficulty.sliderMultiplier, timing)
        ComboAssigner.assignCombo(objects, beatmap.comboColors)
        StackCalculator.applyStacking(objects, difficulty, beatmap.stackLeniency, beatmap.formatVersion)
        return PlayableBeatmap(
            objects = objects,
            difficulty = difficulty,
            timing = timing,
            breaks = beatmap.events.breaks,
            audio = beatmap.audio,
            bg = beatmap.events.backgroundFilename,
            video = beatmap.events.videoFilename,
            videoOffset = beatmap.events.videoOffset,
        )
    }

}