package com.ferdyhape.nearly.data.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ferdyhape.nearly.MainActivity
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.settings.LocalSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Shows partner alerts (arrived, left, low battery, live request) as local notifications (PRD 03, 05). */
@Singleton
class AlertNotifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val settings: LocalSettings,
    ) {
        fun show(
            kind: String,
            body: String,
            id: Int,
        ) {
            val text = textFor(kind, body) ?: return
            val granted =
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            if (!granted) return
            ensureChannel()
            val open =
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setColor(ContextCompat.getColor(context, R.color.notification_accent))
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build()
            NotificationManagerCompat.from(context).notify(id, notification)
        }

        private fun textFor(
            kind: String,
            body: String,
        ): String? =
            when (kind) {
                "arrive" -> context.getString(R.string.alert_arrive, body)
                "leave" -> context.getString(R.string.alert_leave, body)
                "battery_low" -> context.getString(R.string.alert_battery_low, body)
                "live" -> if (settings.notifyLive) context.getString(R.string.alert_live) else null
                else -> null
            }

        private fun ensureChannel() {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL,
                        context.getString(R.string.alert_channel),
                        NotificationManager.IMPORTANCE_DEFAULT,
                    ),
                )
            }
        }

        private companion object {
            const val CHANNEL = "partner_alerts"
        }
    }
