package com.ferdyhape.nearly.data.live

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.ControlsRepository
import com.ferdyhape.nearly.data.location.LocationRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

/**
 * Sends a precise position every few seconds until the live session ends (at most five minutes),
 * then stops. This is the only place precise tracking runs (spec Decision #6).
 */
@AndroidEntryPoint
class LiveService : Service() {
    @Inject lateinit var controls: ControlsRepository

    @Inject lateinit var locations: LocationRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.live_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val notification: Notification =
            NotificationCompat
                .Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(this, R.color.notification_accent))
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.live_sharing))
                .setOngoing(true)
                .build()
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        if (job?.isActive != true) {
            job =
                scope.launch {
                    var end = controls.controls()?.liveUntil ?: Instant.now().plusSeconds(MAX_SECONDS)
                    var checkedAt = System.currentTimeMillis()
                    while (Instant.now().isBefore(end)) {
                        locations.collectAndSend(precise = true, onlyIfMoved = true)
                        delay(LIVE_SEND_INTERVAL_MS)
                        // The requester may stop early; if the lookup fails keep the original end.
                        if (System.currentTimeMillis() - checkedAt >= END_CHECK_MS) {
                            checkedAt = System.currentTimeMillis()
                            end = controls.controls()?.let { it.liveUntil ?: Instant.EPOCH } ?: end
                        }
                    }
                    stopSelf()
                }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "live_sharing"
        const val NOTIFICATION_ID = 4001
        const val LIVE_SEND_INTERVAL_MS = 2_000L
        const val END_CHECK_MS = 10_000L
        const val MAX_SECONDS = 300L
    }
}
