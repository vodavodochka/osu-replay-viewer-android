package com.vodavodochka.osucore.osz

import com.vodavodochka.osucore.beatmap.OsuBeatmapParser
import com.vodavodochka.osucore.beatmap.models.BeatmapEvents
import com.vodavodochka.osucore.beatmap.models.Beatmap
import com.vodavodochka.osucore.osz.models.OszBeatmapEntry
import com.vodavodochka.osucore.osz.models.ExtractedOsz
import java.nio.file.Path
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile


/**
 * Extracts .osz files (osu! beatmap archives) and parses all contained .osu files.
 * .osz files are zip archives containing:
 * - One or more .osu beatmap files (different difficulties)
 * - Audio file (referenced in [Beatmap.general] AudioFilename)
 * - Optional video file (referenced in [BeatmapEvents] as "Video")
 * - Optional background image (referenced in [BeatmapEvents] as "0,0,\"bg.jpg\"")
 * - Other assets (skin files, storyboard, etc.)
 */
class OszExtractor(private val parser: OsuBeatmapParser = OsuBeatmapParser()) {


    /**
     * Extracts an .osz file to a temporary directory and parses all beatmaps.
     *
     * @param oszFile The .osz file to extract
     * @return ExtractedOsz containing all parsed beatmaps with their MD5 hashes and references to extracted files
     * @throws IOException If extraction or parsing fails
     * @throws IllegalArgumentException If no .osu file is found in the archive
     */
    fun extract(oszFile: File): ExtractedOsz {
        if (!oszFile.exists()) {
            throw IllegalArgumentException("Osz file does not exist: ${oszFile.absolutePath}")
        }

        if (!oszFile.name.lowercase().endsWith(".osz")) {
            throw IllegalArgumentException("File is not an .osz archive: ${oszFile.name}")
        }

        val tempDir = Files.createTempDirectory("osz_extract_${oszFile.nameWithoutExtension}_")
        val canonicalTempDir = tempDir.toFile().canonicalPath + File.separator

        val zipFile = ZipFile(oszFile)

        try {
            zipFile.use { zipFile ->
                val entries = zipFile.entries()

                val osuEntries = mutableListOf<ZipEntry>()
                val allExtractedFiles = mutableListOf<File>()

                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val targetFile = File(tempDir.toFile(), entry.name)
                    val canonicalTargetFile = targetFile.canonicalPath

                    if (!canonicalTargetFile.startsWith(canonicalTempDir)) {
                        throw SecurityException("Zip Slip vulnerability detected: ${entry.name}")
                    }

                    if (entry.isDirectory) {
                        targetFile.mkdirs()
                        continue
                    }

                    targetFile.parentFile?.mkdirs()

                    zipFile.getInputStream(entry).use { inputStream ->
                        FileOutputStream(targetFile).use { outputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                    allExtractedFiles.add(targetFile)

                    if(entry.name.lowercase().endsWith(".osu")) {
                        osuEntries.add(entry)
                    }
                }

                if (osuEntries.isEmpty()) {
                    throw IllegalArgumentException("No .osu file found in the .osz archive")
                }

                val beatmapEntries = mutableListOf<OszBeatmapEntry>()

                for (osuEntry in osuEntries) {
                    val osuFile = File(tempDir.toFile(), osuEntry.name)
                    val beatmap: Beatmap

                    try {
                        beatmap = parseOsuFile(osuFile)
                    } catch (e: Exception) {
                        continue // skip corrupted beatmap
                    }


                    val md5Hash = calculateMD5(osuFile)

                    val audioFile = findFile(tempDir, beatmap.audio)

                    val videoFileName = beatmap.events.videoFilename
                    val videoFile = if (videoFileName.isNullOrEmpty()) null
                    else findFile(tempDir, videoFileName)

                    val backgroundFileName = beatmap.events.backgroundFilename
                    val backgroundFile = if (backgroundFileName.isNullOrEmpty()) null
                    else findFile(tempDir, backgroundFileName)

                    beatmapEntries.add(OszBeatmapEntry(
                        beatmap = beatmap,
                        osuFile = osuFile,
                        md5Hash = md5Hash,
                        audioFile = audioFile,
                        videoFile = videoFile,
                        backgroundFile = backgroundFile
                    ))
                }

                return ExtractedOsz(
                    tempDir = tempDir,
                    beatmaps = beatmapEntries,
                    //                allFiles = allExtractedFiles
                )
            }
        } catch (e: Exception) {
            tempDir.toFile().deleteRecursively()
            throw e
        }

    }

    private fun parseOsuFile(osuFile: File): Beatmap {
        val lines = osuFile.readLines()
        return parser.parse(lines)
    }

    /**
     * Calculates MD5 hash of a file (was taken from osu repo).
     */
    private fun calculateMD5(file: File): String {
        val digest = MessageDigest.getInstance("MD5")
        file.inputStream().use { inputStream ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun findFile(baseDir: Path, filename: String): File? {
        val exactFile = File(baseDir.toFile(), filename)
        if (exactFile.exists()) return exactFile

        val lowerName = filename.lowercase()
        return baseDir.toFile().walkTopDown().firstOrNull() {it.isFile && it.name.lowercase() == lowerName}
    }


}