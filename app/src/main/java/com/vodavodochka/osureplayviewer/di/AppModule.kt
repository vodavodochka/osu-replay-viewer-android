package com.vodavodochka.osureplayviewer.di

import android.content.Context
import androidx.room.Room
import com.vodavodochka.osureplayviewer.data.db.BeatmapDao
import com.vodavodochka.osureplayviewer.data.db.OsuDatabase
import com.vodavodochka.osureplayviewer.network.hinamizawa.HinamizawaApiService
import com.vodavodochka.osureplayviewer.network.hinamizawa.OsuDirectApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideHinamizawaApiService(): HinamizawaApiService {
        return Retrofit.Builder()
            .baseUrl("https://mirror.hinamizawa.ai/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(HinamizawaApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideOsuDirectApiService(): OsuDirectApiService {
        return Retrofit.Builder()
            .baseUrl("https://osu.direct/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OsuDirectApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideOsuDatabase(@ApplicationContext context: Context): OsuDatabase {
        return Room.databaseBuilder(
            context,
            OsuDatabase::class.java,
            OsuDatabase.DATABASE_NAME
        ).build()
    }

    @Provides
    @Singleton
    fun provideBeatmapDao(database: OsuDatabase): BeatmapDao {
        return database.beatmapDao()
    }
}
