package com.ferdyhape.nearly.ui.location

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.pairing.BusyButton
import com.ferdyhape.nearly.ui.theme.Dimens

private enum class LocationAccess { None, WhileUsing, Always }

/**
 * Explains and requests location access in two steps (PRD 02, F5): first
 * "while using the app", then "all the time", which Android only grants
 * after the first, and on Android 11+ only from system settings.
 */
@Composable
fun LocationPermissionStatus() {
    val context = LocalContext.current
    var access by remember { mutableStateOf(context.locationAccess()) }
    LifecycleResumeEffect(Unit) {
        access = context.locationAccess()
        onPauseOrDispose {}
    }

    val backgroundLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            access = context.locationAccess()
        }
    val requestBackground = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.openAppSettings()
        } else {
            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }
    val foregroundLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            access = context.locationAccess()
            when {
                access == LocationAccess.WhileUsing -> requestBackground()
                access == LocationAccess.None && context.permanentlyDenied() -> context.openAppSettings()
            }
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        val bodyRes = if (access == LocationAccess.Always) R.string.location_sharing else R.string.location_none_body
        Text(
            stringResource(bodyRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        when (access) {
            LocationAccess.None ->
                BusyButton(stringResource(R.string.location_none_action), busy = false, onClick = {
                    foregroundLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                })
            LocationAccess.WhileUsing ->
                BusyButton(stringResource(R.string.location_background_action), requestBackground, busy = false)
            LocationAccess.Always -> Unit
        }
    }
}

private fun Context.has(permission: String): Boolean {
    val result = ContextCompat.checkSelfPermission(this, permission)
    return result == PackageManager.PERMISSION_GRANTED
}

private fun Context.locationAccess(): LocationAccess =
    when {
        !has(Manifest.permission.ACCESS_COARSE_LOCATION) -> LocationAccess.None
        !has(Manifest.permission.ACCESS_BACKGROUND_LOCATION) -> LocationAccess.WhileUsing
        else -> LocationAccess.Always
    }

private fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

// After a denial, no rationale means the system will not ask again.
private fun Context.permanentlyDenied(): Boolean {
    val activity = findActivity() ?: return false
    return !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
}

private fun Context.openAppSettings() {
    val intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
