package com.vodavodochka.osureplayviewer.data.repository

import android.content.Context
import android.net.Uri
import com.vodavodochka.osucore.beatmap.models.Beatmap
import com.vodavodochka.osucore.mods.DifficultyAdjuster
import com.vodavodochka.osucore.mods.models.Mod
import com.vodavodochka.osucore.osz.OszExtractor
import com.vodavodochka.osucore.osz.models.ExtractedOsz
import com.vodavodochka.osucore.osz.models.OszBeatmapEntry
import com.vodavodochka.osucore.processing.BeatmapProcessor
import com.vodavodochka.osucore.processing.models.PlayableBeatmap
import com.vodavodochka.osucore.replay.models.Replay
import com.vodavodochka.osucore.replay.models.ReplayTimeline
import com.vodavodochka.osucore.replay.osrParser
import com.vodavodochka.osureplayviewer.data.db.BeatmapDao
import com.vodavodochka.osureplayviewer.data.db.CachedBeatmapEntity
import com.vodavodochka.osureplayviewer.network.hinamizawa.HinamizawaApiService
import com.vodavodochka.osureplayviewer.network.hinamizawa.OsuDirectApiService
import com.vodavodochka.osureplayviewer.network.hinamizawa.models.ReversedBeatmap
import com.vodavodochka.osureplayviewer.network.hinamizawa.saveToFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class BeatmapRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val hinamizawaApiService: HinamizawaApiService,
    private val osuDirectApiService: OsuDirectApiService,
    private val beatmapDao: BeatmapDao,
) {
    data class LoadedReplay(
        val beatmap: Beatmap,
        val playableBeatmap: PlayableBeatmap,
        val replayTimeline: ReplayTimeline,
        val replay: Replay,
        val audioFile: File?,
        val videoFile: File?,
        val backgroundFile: File?,
        val extractedOsz: ExtractedOsz? = null,
        val matchedBeatmapEntry: OszBeatmapEntry? = null,
    )

    suspend fun loadReplayFromUri(
        uri: Uri,
        onStatusUpdate: (String) -> Unit = {}
    ): LoadedReplay = withContext(Dispatchers.IO) {
        onStatusUpdate("Reading .osr replay file...")
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IllegalArgumentException("Could not read .osr replay file")

        val replay = osrParser(bytes)
        val hash = replay.beatmapHash
        if (hash.isBlank()) {
            throw IllegalArgumentException("Replay file does not contain a valid beatmap hash")
        }

        onStatusUpdate("Calculated beatmap hash: ${hash.take(8)}...")

        val cachedEntity = beatmapDao.getByHash(hash)

        onStatusUpdate("Searching beatmap info on Hinamizava API...")
        val beatmapInfo = try {
            hinamizawaApiService.searchBeatmapByHash(hash)
        } catch (e: Exception) {
            null
        }

        val setId = cachedEntity?.beatmapsetId ?: beatmapInfo?.beatmapsetId ?: beatmapInfo?.beatmapset?.id
        ?: throw IllegalArgumentException("Beatmap ID not found for beatmap hash: $hash on mirror API")

        val oszFile: File = if (cachedEntity != null) {
            val file = File(cachedEntity.localPath)
            if (file.exists() && file.length() > 0) {
                onStatusUpdate("Found beatmap in Room database cache!")
                file
            }
            else {
                fetchAndCacheBeatmap(hash, setId, beatmapInfo, onStatusUpdate)
            }
        } else {
            fetchAndCacheBeatmap(hash, setId, beatmapInfo, onStatusUpdate)
        }

        onStatusUpdate("Extracting .osz archive")
        val extracted = OszExtractor().extract(oszFile)
        val targetVersion = beatmapInfo?.version ?: cachedEntity?.version

        val matchedEntry = extracted.findByHash(hash) ?: targetVersion?.let { v ->
            extracted.beatmaps.firstOrNull { entry ->
                entry.beatmap.metadata["Version"]?.equals(v, ignoreCase = true) == true
            }
        }
        ?: extracted.beatmaps.firstOrNull()
        ?: throw IllegalStateException("Beatmap matching hash $hash or version '$targetVersion' not found in .osz archive")

        onStatusUpdate("Processing beatmap difficulty and hit objects...")
        val mods = Mod.fromBits(replay.mods)

        val difficulty = DifficultyAdjuster.adjust(matchedEntry.beatmap.difficulty, mods)
        val playableBeatmap = BeatmapProcessor.process(matchedEntry.beatmap, difficulty)

        onStatusUpdate("Ready")

        return@withContext LoadedReplay(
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

    private suspend fun fetchAndCacheBeatmap(
        hash: String,
        setId: Long,
        beatmapInfo: ReversedBeatmap?,
        onStatusUpdate: (String) -> Unit,
    ): File {
        val setCacheFile = File(context.cacheDir, "beatmap_set_$setId.osz")
        if (!setCacheFile.exists() || setCacheFile.length() == 0L) {
            onStatusUpdate("Downloading .osz archive for set $setId from osu.direct")
            val responseBody = try {
                osuDirectApiService.downloadBeatmap(setId.toString())
            } catch (e: Exception) {
                throw IllegalArgumentException("Failed to download .osz archive from osu.direct for set $setId: ${e.message}", e)
            }
            responseBody.saveToFile(setCacheFile)
        } else {
            onStatusUpdate("Found cached .osz archive")
        }

        val entity = CachedBeatmapEntity(
            beatmapHash = hash,
            beatmapsetId = setId,
            title = beatmapInfo?.beatmapset?.title,
            artist = beatmapInfo?.beatmapset?.artist,
            version = beatmapInfo?.version,
            localPath = setCacheFile.absolutePath,
        )

        beatmapDao.insert(entity)

        return setCacheFile
    }
}
