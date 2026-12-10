package com.ferdyhape.nearly.data.location

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Reads the phone battery level (PRD 05); replaceable in tests. */
interface BatteryReader {
    /** Battery charge in percent, or null when the phone does not say. */
    fun percent(): Int?
}

class AndroidBatteryReader
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : BatteryReader {
        override fun percent(): Int? {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            return if (level >= 0 && scale > 0) level * PERCENT / scale else null
        }

        private companion object {
            const val PERCENT = 100
        }
    }
