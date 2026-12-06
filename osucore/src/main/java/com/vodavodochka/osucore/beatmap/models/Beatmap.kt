package com.vodavodochka.osucore.beatmap.models

import com.vodavodochka.osucore.beatmap.models.BeatmapEvents

data class Beatmap(
    /**
     * file format version
     */
    val formatVersion: Int,

    /**
     * General information about the beatmap
     *
     * Check [osu! client docs](https://osu.ppy.sh/wiki/en/Client/File_formats/osu_%28file_format%29#general) for more information
     */
    val general: Map<String, String>,

    /**
     * Saved settings for the beatmap editor
     *
     * Check [osu! client docs](https://osu.ppy.sh/wiki/en/Client/File_formats/osu_%28file_format%29#editor) for more information
     */
    val editor: Map<String, String>,

    /**
     * Information used to identify the beatmap
     *
     * Check [osu! client docs](https://osu.ppy.sh/wiki/en/Client/File_formats/osu_%28file_format%29#metadata) for more information
     */
    val metadata: Map<String, String>,

    /**
     * Difficulty settings
     *
     * Check [osu! client docs](https://osu.ppy.sh/wiki/en/Client/File_formats/osu_%28file_format%29#difficulty) for more information
     */
    val difficulty: DifficultySettings,

    /**
     * Beatmap and storyboard graphic events
     *
     * Check [osu! client docs](https://osu.ppy.sh/wiki/en/Client/File_formats/osu_%28file_format%29#events) for more information
     */
    val events: BeatmapEvents,

    /**
     * Timing and control points
     *
     * Check [osu! client docs](https://osu.ppy.sh/wiki/en/Client/File_formats/osu_%28file_format%29#timing-points) for more information
     */
    val timingPoints: List<TimingPoint>,

    /**
     * Combo and skin colours
     *
     * Check [osu! client docs](https://osu.ppy.sh/wiki/en/Client/File_formats/osu_%28file_format%29#colours) for more information
     */
    val comboColors: List<RgbColor>,

    /**
     * 	Hit objects
     *
     * Check [osu! client docs](https://osu.ppy.sh/wiki/en/Client/File_formats/osu_%28file_format%29#hit-objects) for more information
     */
    val hitObjects: List<HitObject>,

    /**
     * Extracted general param for hit objects stacking logic
     */
    val stackLeniency: Double,

    /**
     * Audio file path
     */
    val audio: String
)