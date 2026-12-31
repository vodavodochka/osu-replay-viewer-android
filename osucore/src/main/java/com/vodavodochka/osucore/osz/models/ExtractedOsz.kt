package com.vodavodochka.osucore.osz.models

import java.io.File
import java.io.IOException
import java.nio.file.Path
import java.nio.file.Files


/**
 * Represents an extracted .osz beatmap archive with all its beatmaps and files.
 */
data class ExtractedOsz(
    val tempDir: Path,
    val beatmaps: List<OszBeatmapEntry>,

) {

    /**
     * Finds the beatmap entry matching the given MD5 hash (from replay).
     * Returns null if no match found.
     */
    fun findByHash(hash: String): OszBeatmapEntry? {
        return beatmaps.firstOrNull { it.md5Hash.equals(hash, ignoreCase = true) }
    }

    /**
     * Cleans up the temporary extraction directory.
     * Call this when you're done with the extracted files.
     */
    fun cleanup() {
        try {
            Files.walk(tempDir).use { it->
                it
                    .sorted { a, b -> b.compareTo(a) }
                    .forEach { it.toFile().delete() }
            }
        } catch (e: IOException) {
            // Ignore cleanup errors
        }
    }

}
