package com.vodavodochka.osureplayviewer.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_beatmaps")
data class CachedBeatmapEntity(
    @PrimaryKey
    val beatmapHash: String,
    val beatmapsetId: Long,
    val title: String?,
    val artist: String?,
    val version: String?,
    val localPath: String,
    val cachedAt: Long = System.currentTimeMillis()
)