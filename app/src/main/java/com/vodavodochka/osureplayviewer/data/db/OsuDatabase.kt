package com.vodavodochka.osureplayviewer.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CachedBeatmapEntity::class], version = 1, exportSchema = false)
abstract class OsuDatabase : RoomDatabase() {
    abstract fun beatmapDao(): BeatmapDao

    companion object {
        const val DATABASE_NAME = "osu_replay_viewer.db"
    }
}
