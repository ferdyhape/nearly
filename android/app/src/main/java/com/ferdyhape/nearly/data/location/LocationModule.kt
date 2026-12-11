package com.ferdyhape.nearly.data.location

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LocationModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): NearlyDatabase =
        Room
            .databaseBuilder(context, NearlyDatabase::class.java, "nearly.db")
            // Queued points are short-lived; dropping them on a schema change is harmless.
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    fun providePendingPointDao(db: NearlyDatabase): PendingPointDao = db.pendingPointDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class LocationBindings {
    @Binds
    abstract fun bindLocationSource(impl: FusedLocationSource): LocationSource

    @Binds
    abstract fun bindLastUsed(impl: LastUsedTracker): LastUsedSource

    @Binds
    abstract fun bindBatteryReader(impl: AndroidBatteryReader): BatteryReader
}
