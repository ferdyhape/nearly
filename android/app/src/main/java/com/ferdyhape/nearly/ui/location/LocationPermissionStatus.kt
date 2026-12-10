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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.ChipKind
import com.ferdyhape.nearly.ui.components.SettingRow
import com.ferdyhape.nearly.ui.components.StatusChip
import com.ferdyhape.nearly.ui.pairing.BusyButton
import com.ferdyhape.nearly.ui.pairing.HeroIcon
import com.ferdyhape.nearly.ui.pairing.HeroKind
import com.ferdyhape.nearly.ui.pairing.OnboardingHeading
import com.ferdyhape.nearly.ui.pairing.OnboardingPage
import com.ferdyhape.nearly.ui.theme.Dimens

private const val FIRST_LOCATION_STEP = 4
private const val SECOND_LOCATION_STEP = 5

enum class LocationAccess { None, WhileUsing, Always }

/** Current location access and the action that asks for the next missing step. */
class LocationPermission(
    val access: LocationAccess,
    val request: () -> Unit,
)

/**
 * Tracks location access in two steps (PRD 02, F5): first "while using the
 * app", then "all the time", which Android only grants after the first, and on
 * Android 11+ only from system settings. Re-read whenever the app resumes.
 */
@Composable
fun rememberLocationPermission(): LocationPermission {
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
    val request = {
        when (access) {
            LocationAccess.None ->
                foregroundLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                )
            LocationAccess.WhileUsing -> requestBackground()
            LocationAccess.Always -> Unit
        }
    }
    return LocationPermission(access, request)
}

/** The Connection page's status: what is shared and the next permission step, if any. */
@Composable
fun LocationPermissionStatus() {
    val permission = rememberLocationPermission()
    val always = permission.access == LocationAccess.Always
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        SettingRow(
            icon = Icons.Default.Place,
            title = stringResource(R.string.location_title),
            subtitle = stringResource(if (always) R.string.location_allowed_always else R.string.location_not_allowed),
            trailing = {
                StatusChip(
                    text = stringResource(if (always) R.string.state_on else R.string.state_off),
                    kind = if (always) ChipKind.Ok else ChipKind.Error,
                )
            },
        )
        when (permission.access) {
            LocationAccess.None ->
                BusyButton(stringResource(R.string.location_none_action), permission.request, busy = false)
            LocationAccess.WhileUsing ->
                BusyButton(stringResource(R.string.location_background_action), permission.request, busy = false)
            LocationAccess.Always -> Unit
        }
    }
}

/** Full page shown after the name step until location access is fully granted (all the time) (PRD 02, F5). */
@Composable
fun LocationRequiredContent(permission: LocationPermission) {
    val firstStep = permission.access == LocationAccess.None
    val action = if (firstStep) R.string.location_none_action else R.string.location_background_action
    // A new key replays the slide and pop when the second step replaces the first.
    key(firstStep) {
        OnboardingPage(
            step = if (firstStep) FIRST_LOCATION_STEP else SECOND_LOCATION_STEP,
            foot = { BusyButton(stringResource(action), permission.request, busy = false) },
        ) {
            HeroIcon(if (firstStep) HeroKind.Pin else HeroKind.Lock)
            OnboardingHeading(
                stringResource(if (firstStep) R.string.location_required_title else R.string.location_always_title),
                stringResource(if (firstStep) R.string.location_required_body else R.string.location_always_body),
            )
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
