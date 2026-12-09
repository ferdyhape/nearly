package com.ferdyhape.nearly.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.ferdyhape.nearly.data.location.LocationWorker

/**
 * Debug builds only: runs one collect-and-send right away so the location flow can be tested
 * without waiting 15 minutes. `adb shell am broadcast -n com.ferdyhape.nearly/.debug.SyncNowReceiver`
 */
class SyncNowReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<LocationWorker>().build())
    }
}
