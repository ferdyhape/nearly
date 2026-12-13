package com.ferdyhape.nearly.ui.pairing

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.ToastViewModel
import com.ferdyhape.nearly.ui.theme.Motion
import kotlinx.coroutines.delay

private const val PREFS = "notification_prompt"
private const val KEY_ASKED = "asked"

/**
 * The mockup's `notifperm` flow: a short moment after the map opens, a dialog explains the notifications;
 * Allow then asks Android for POST_NOTIFICATIONS. Only on Android 13+, and only once (remembered on the device).
 */
@Composable
fun NotificationPermissionRequest() {
    val context = LocalContext.current
    val toaster = hiltViewModel<ToastViewModel>().toaster
    var showDialog by remember { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            toaster.show(if (granted) R.string.toast_notifications_on else R.string.toast_notifications_off)
        }
    LaunchedEffect(Unit) {
        if (shouldAsk(context)) {
            delay(Motion.GLIDE.toLong())
            showDialog = true
        }
    }
    if (showDialog) {
        NotificationPermissionDialog(
            onAllow = {
                showDialog = false
                markAsked(context)
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onDeny = {
                showDialog = false
                markAsked(context)
                toaster.show(R.string.toast_notifications_off)
            },
        )
    }
}

private fun shouldAsk(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED &&
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ASKED, false)

private fun markAsked(context: Context) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_ASKED, true) }
}
