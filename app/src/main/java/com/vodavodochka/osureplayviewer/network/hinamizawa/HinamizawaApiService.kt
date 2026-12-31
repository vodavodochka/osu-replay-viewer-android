package com.vodavodochka.osureplayviewer.network.hinamizawa

import com.vodavodochka.osureplayviewer.network.hinamizawa.models.BeatmapDownloadLink
import com.vodavodochka.osureplayviewer.network.hinamizawa.models.BeatmapUrl
import com.vodavodochka.osureplayviewer.network.hinamizawa.models.ReversedBeatmap
import retrofit2.http.GET
import retrofit2.http.Path

interface HinamizawaApiService {

    @GET("/v3/osu/beatmaps/md5/{hash}")
    suspend fun searchBeatmapByHash(@Path("hash") hash: String): ReversedBeatmap
}
