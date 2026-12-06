package com.vodavodochka.osureplayviewer.data

import android.content.Context
import com.vodavodochka.osucore.beatmap.OsuBeatmapParser
import com.vodavodochka.osucore.beatmap.models.Beatmap
import com.vodavodochka.osucore.mods.DifficultyAdjuster
import com.vodavodochka.osucore.mods.models.Mod
import com.vodavodochka.osucore.osz.models.ExtractedOsz
import com.vodavodochka.osucore.osz.OszExtractor
import com.vodavodochka.osucore.osz.models.OszBeatmapEntry
import com.vodavodochka.osucore.processing.BeatmapProcessor
import com.vodavodochka.osucore.processing.models.PlayableBeatmap
import com.vodavodochka.osucore.replay.models.Replay
import com.vodavodochka.osucore.replay.models.ReplayTimeline
import com.vodavodochka.osucore.replay.osrParser
import java.io.File

object TestFiles {
    private const val BEATMAP_ASSET = "my_beatmap2.osu"
    private const val REPLAY_ASSET = "my_replay2.osr"
    private const val REPLAY_HR_ASSET = "my_replay2HR.osr"
    private const val OSZ_ASSET = "beatmap.osz"

    data class LoadedReplay(
        val beatmap: Beatmap,
        val playableBeatmap: PlayableBeatmap,
        val replayTimeline: ReplayTimeline,
        val replay: Replay,
        val audioFile: File?,
        val videoFile: File?,
        val backgroundFile: File?,
        val extractedOsz: ExtractedOsz? = null,
        val matchedBeatmapEntry: OszBeatmapEntry? = null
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
        return LoadedReplay(
            beatmap,
            playableBeatmap,
            ReplayTimeline(replay.frames),
            replay,
            null,
            null,
            null
        )
    }

    /**
     * Loads a beatmap and its assets from an .osz file, plus a replay from a separate .osr file.
     * Matches the correct difficulty using the replay's beatmapHash (MD5).
     *
     * @param context Android context for asset access
     * @param oszAssetPath Path to .osz file in assets (e.g., "beatmap.osz")
     * @param replayAssetPath Path to .osr replay file in assets
     * @param useHardRockMods Whether to apply HardRock mod
     * @return LoadedReplay with matched beatmap, playable beatmap, replay timeline, replay, and extracted audio/video/background files
     */

    fun loadFromOszAndReplay(
        context: Context,
        oszAssetPath: String,
        replayAssetPath: String,
        useHardRockMods: Boolean
    ): LoadedReplay {
        // Extract .osz to temp directory
        val oszFile = File(context.cacheDir, oszAssetPath)

        // Copy .osz from assets to cache if not exists
        if (!oszFile.exists()) {
            context.assets.open(oszAssetPath).use { input ->
                oszFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        val extracted = OszExtractor().extract(oszFile)

        // Load replay from separate .osr file
        val replay = loadReplay(context, replayAssetPath)

        // Find the beatmap matching the replay's hash
        val matchedEntry = extracted.findByHash(replay.beatmapHash)
        ?: throw IllegalStateException("No beatmaps found in .osz archive")

        val mods = if (useHardRockMods || Mod.HardRock in Mod.fromBits(replay.mods)) {
            setOf(Mod.HardRock)
        } else {
            emptySet()
        }
        val difficulty = DifficultyAdjuster.adjust(matchedEntry.beatmap.difficulty, mods)
        val playableBeatmap = BeatmapProcessor.process(matchedEntry.beatmap, difficulty)

        return LoadedReplay(
            beatmap = matchedEntry.beatmap,
            playableBeatmap = playableBeatmap,
            replayTimeline = ReplayTimeline(replay.frames),
            replay = replay,
            audioFile = matchedEntry.audioFile,
            videoFile = matchedEntry.videoFile,
            backgroundFile = matchedEntry.backgroundFile,
            extractedOsz = extracted,
            matchedBeatmapEntry = matchedEntry
        )
    }
}