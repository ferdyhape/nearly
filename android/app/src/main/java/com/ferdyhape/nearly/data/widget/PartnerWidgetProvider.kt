package com.ferdyhape.nearly.data.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.ferdyhape.nearly.MainActivity
import com.ferdyhape.nearly.R
import java.text.DateFormat
import java.util.Date

private const val METERS_PER_KM = 1_000.0

/** The partner glance widget. It never refreshes on a timer; the app pushes changes (PRD 07, Decision #30). */
class PartnerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val views = render(context, WidgetStore(context).read())
        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    companion object {
        fun render(
            context: Context,
            snapshot: WidgetSnapshot,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_partner)
            val open =
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            when (snapshot.kind) {
                WidgetKind.Empty -> showOnly(views, context.getString(R.string.widget_hint_open))
                WidgetKind.Paused -> showOnly(views, context.getString(R.string.map_partner_paused))
                WidgetKind.Shown -> showDetail(context, views, snapshot)
            }
            return views
        }

        private fun showOnly(
            views: RemoteViews,
            text: String,
        ) {
            views.setTextViewText(R.id.widget_main, text)
            views.setViewVisibility(R.id.widget_battery, View.GONE)
            views.setViewVisibility(R.id.widget_as_of, View.GONE)
        }

        private fun showDetail(
            context: Context,
            views: RemoteViews,
            snapshot: WidgetSnapshot,
        ) {
            views.setTextViewText(R.id.widget_main, distanceText(context, snapshot.distanceM))
            val battery = snapshot.batteryPct
            views.setViewVisibility(R.id.widget_battery, if (battery == null) View.GONE else View.VISIBLE)
            if (battery != null) {
                views.setTextViewText(R.id.widget_battery, context.getString(R.string.map_battery, battery))
            }
            val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(snapshot.asOfMillis))
            views.setTextViewText(R.id.widget_as_of, context.getString(R.string.widget_as_of, time))
            views.setViewVisibility(R.id.widget_as_of, View.VISIBLE)
        }

        private fun distanceText(
            context: Context,
            meters: Double?,
        ): String =
            when {
                meters == null -> context.getString(R.string.map_distance_unknown)
                meters < METERS_PER_KM -> context.getString(R.string.map_distance_m, meters.toInt())
                else -> context.getString(R.string.map_distance_km, String.format("%.1f", meters / METERS_PER_KM))
            }
    }
}
