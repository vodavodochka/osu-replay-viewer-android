package com.vodavodochka.osureplayviewer.network.hinamizawa

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Streaming
import java.io.File

interface OsuDirectApiService {

    //"download_url": "https://osu.direct/api/d/320118",
    @Streaming
    @GET("api/d/{beatmapID}")
    suspend fun downloadBeatmap(@Path("beatmapID") beatmapID: String): ResponseBody

}

suspend fun ResponseBody.saveToFile(destinationFile: File): File = withContext(Dispatchers.IO) {
    byteStream().use { inputStream ->
        destinationFile.outputStream().use { outputStream ->
            inputStream.copyTo(outputStream)
        }
    }
    destinationFile
}
