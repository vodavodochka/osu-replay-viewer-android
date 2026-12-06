package com.vodavodochka.osucore.osz.models

import com.vodavodochka.osucore.beatmap.models.Beatmap
import java.io.File


/**
 * Represents beatmap within an .osz archive, with its MD5
 */
data class OszBeatmapEntry(
    val beatmap: Beatmap,
    val osuFile: File,
    val md5Hash: String,
    val audioFile: File?,
    val videoFile: File?,
    val backgroundFile: File?,
)