package com.ferdyhape.nearly.data.controls

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.ferdyhape.nearly.data.settings.LocalSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Writes the GPX backup to the cache and remembers when it was last made (PRD 06 US3). */
@Singleton
class GpxExporter
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val settings: LocalSettings,
    ) {
        private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        suspend fun export(
            name: String,
            points: List<TrailPoint>,
        ): Uri =
            withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "nearly-trail.gpx")
                file.writeText(GpxWriter.write(name, points))
                prefs.edit().putLong(KEY_LAST, Instant.now().toEpochMilli()).apply()
                FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            }

        /** True when no backup was made in the last month (Decision #29: monthly reminder). */
        fun backupDue(now: Instant = Instant.now()): Boolean {
            if (!settings.backupReminder) return false
            val last = prefs.getLong(KEY_LAST, 0L)
            return last == 0L || Duration.between(Instant.ofEpochMilli(last), now).toDays() >= REMINDER_DAYS
        }

        private companion object {
            const val PREFS = "history"
            const val KEY_LAST = "last_backup"
            const val REMINDER_DAYS = 30
        }
    }
