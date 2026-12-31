package com.vodavodochka.osureplayviewer.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BeatmapDao {
    @Query("SELECT * FROM cached_beatmaps WHERE beatmapHash = :hash")
    fun getByHash(hash: String): CachedBeatmapEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(entity: CachedBeatmapEntity)
}
