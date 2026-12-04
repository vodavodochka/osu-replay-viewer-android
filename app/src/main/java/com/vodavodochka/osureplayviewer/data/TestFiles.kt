package com.vodavodochka.osureplayviewer.data

import android.content.Context
import com.vodavodochka.osucore.beatmap.OsuBeatmapParser
import com.vodavodochka.osucore.beatmap.models.Beatmap
import com.vodavodochka.osucore.mods.DifficultyAdjuster
import com.vodavodochka.osucore.mods.models.Mod
import com.vodavodochka.osucore.processing.BeatmapProcessor
import com.vodavodochka.osucore.processing.models.PlayableBeatmap
import com.vodavodochka.osucore.replay.models.Replay
import com.vodavodochka.osucore.replay.models.ReplayTimeline
import com.vodavodochka.osucore.replay.osrParser

object TestFiles {
    private const val BEATMAP_ASSET = "my_beatmap2.osu"
    private const val REPLAY_ASSET = "my_replay2.osr"
    private const val REPLAY_HR_ASSET = "my_replay2HR.osr"

    data class LoadedReplay(
        val beatmap: Beatmap,
        val playableBeatmap: PlayableBeatmap,
        val replayTimeline: ReplayTimeline,
        val replay: Replay,
    )

    fun loadBeatmap(context: Context): Beatmap {
        val text = context.assets.open(BEATMAP_ASSET).bufferedReader().readText()
        return OsuBeatmapParser().parse(text.lineSequence().toList())
    }

    fun loadReplay(context: Context, assetPath: String = REPLAY_ASSET): Replay {
        val bytes = context.assets.open(assetPath).use { it.readBytes() }
        return osrParser(bytes)
    }

    fun loadReplay(context: Context, assetPath: String, useHardRockMods: Boolean): LoadedReplay {
        val beatmap = loadBeatmap(context)
        val replay = loadReplay(context, assetPath)
        val mods = if (useHardRockMods || Mod.HardRock in Mod.fromBits(replay.mods)) {
            setOf(Mod.HardRock)
        } else {
            emptySet()
        }
        val difficulty = DifficultyAdjuster.adjust(beatmap.difficulty, mods)
        val playableBeatmap = BeatmapProcessor.process(beatmap, difficulty)
        return LoadedReplay(beatmap, playableBeatmap, ReplayTimeline(replay.frames), replay)
    }

    fun availableReplays(): List<Pair<String, String>> = listOf(
        "my_replay2.osr" to REPLAY_ASSET,
        "my_replay2HR.osr (HardRock)" to REPLAY_HR_ASSET,
    )
}
