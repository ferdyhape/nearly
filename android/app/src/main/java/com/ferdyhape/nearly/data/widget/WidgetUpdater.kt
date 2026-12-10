package com.ferdyhape.nearly.data.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.ferdyhape.nearly.data.location.Fix
import com.ferdyhape.nearly.data.location.PartnerLookup
import com.ferdyhape.nearly.data.location.distanceMeters
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps the last shown snapshot app-private, so a redraw can be skipped when nothing meaningful changed. */
class WidgetStore(
    context: Context,
) {
    private val prefs = context.getSharedPreferences("partner_widget", Context.MODE_PRIVATE)

    fun read(): WidgetSnapshot =
        WidgetSnapshot(
            kind = WidgetKind.entries.getOrElse(prefs.getInt(KIND, 0)) { WidgetKind.Empty },
            distanceM = if (prefs.contains(DISTANCE)) prefs.getFloat(DISTANCE, 0f).toDouble() else null,
            batteryPct = if (prefs.contains(BATTERY)) prefs.getInt(BATTERY, 0) else null,
            asOfMillis = prefs.getLong(AS_OF, 0L),
        )

    fun write(snapshot: WidgetSnapshot) {
        prefs
            .edit()
            .putInt(KIND, snapshot.kind.ordinal)
            .putLong(AS_OF, snapshot.asOfMillis)
            .apply {
                snapshot.distanceM?.let { putFloat(DISTANCE, it.toFloat()) } ?: remove(DISTANCE)
                snapshot.batteryPct?.let { putInt(BATTERY, it) } ?: remove(BATTERY)
            }.apply()
    }

    private companion object {
        const val KIND = "kind"
        const val DISTANCE = "distance"
        const val BATTERY = "battery"
        const val AS_OF = "as_of"
    }
}

/** Pushes new partner data to the widget, only when it changed enough (spec Decision #30). */
@Singleton
class WidgetUpdater
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun update(
            lookup: PartnerLookup,
            own: Fix?,
        ) {
            val next =
                when (lookup) {
                    is PartnerLookup.Found -> snapshotOf(lookup, own)
                    PartnerLookup.Paused -> WidgetSnapshot(WidgetKind.Paused, asOfMillis = System.currentTimeMillis())
                    PartnerLookup.None -> WidgetSnapshot(WidgetKind.Empty)
                    PartnerLookup.Failed -> return
                }
            val store = WidgetStore(context)
            if (!next.needsRedrawFrom(store.read())) return
            store.write(next)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PartnerWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                manager.updateAppWidget(ids, PartnerWidgetProvider.render(context, next))
            }
        }

        private fun snapshotOf(
            found: PartnerLookup.Found,
            own: Fix?,
        ): WidgetSnapshot {
            val spot = found.spot
            return WidgetSnapshot(
                kind = WidgetKind.Shown,
                distanceM = own?.let { distanceMeters(it.latitude, it.longitude, spot.latitude, spot.longitude) },
                batteryPct = spot.batteryPct,
                asOfMillis = spot.recordedAt.toEpochMilli(),
            )
        }
    }
