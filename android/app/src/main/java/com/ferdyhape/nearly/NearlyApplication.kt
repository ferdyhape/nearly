package com.ferdyhape.nearly

import android.app.Application
import com.ferdyhape.nearly.data.location.LastUsedTracker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class NearlyApplication : Application() {
    @Inject lateinit var lastUsed: LastUsedTracker

    override fun onCreate() {
        super.onCreate()
        lastUsed.start()
    }
}
