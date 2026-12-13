package com.ferdyhape.nearly.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.network.SettingsDto
import com.ferdyhape.nearly.data.settings.LocalSettings
import com.ferdyhape.nearly.data.settings.ThemeChoice
import com.ferdyhape.nearly.data.update.UpdateState
import com.ferdyhape.nearly.ui.update.UpdateViewModel
import com.ferdyhape.nearly.ui.components.Choice
import com.ferdyhape.nearly.ui.components.ChoiceChips
import com.ferdyhape.nearly.ui.components.InfoNote
import com.ferdyhape.nearly.ui.components.PageHeader
import com.ferdyhape.nearly.ui.components.SegmentedControl
import com.ferdyhape.nearly.ui.components.SettingRow
import com.ferdyhape.nearly.ui.profile.LanguageRow
import com.ferdyhape.nearly.ui.theme.Dimens
import kotlin.math.roundToInt

private val RADIUS_CHOICES = listOf(50, 100, 150, 200, 300, 500)
private const val OSM_COPYRIGHT = "https://www.openstreetmap.org/copyright"

/** All settings in one place (PRD 09): notifications, privacy, account, display, places, about. */
@Composable
fun SettingsPage(
    onOpenProfile: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenHistory: () -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val account by viewModel.account.collectAsState()
    val failed by viewModel.failed.collectAsState()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.GapField)) {
        PageHeader(Icons.Default.Settings, stringResource(R.string.settings_title))
        if (failed) InfoNote(stringResource(R.string.settings_load_failed), warn = true)
        account?.let { NotificationSection(it, viewModel) }
        PrivacySection(onOpenHistory)
        AccountSection(onOpenProfile, onOpenConnection) { viewModel.signOut(onSignedOut) }
        DisplaySection(viewModel)
        PlacesSection(viewModel)
        AboutSection()
    }
}

@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit,
) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Dimens.GapTight).semantics { heading() },
    )
    content()
}

@Composable
private fun NotificationSection(
    settings: SettingsDto,
    viewModel: SettingsViewModel,
) {
    Section(stringResource(R.string.settings_notifications)) {
        SwitchRow(Icons.Default.Login, R.string.settings_notify_arrive, settings.notifyArrive) {
            viewModel.change { s -> s.copy(notifyArrive = it) }
        }
        SwitchRow(Icons.Default.Logout, R.string.settings_notify_leave, settings.notifyLeave) {
            viewModel.change { s -> s.copy(notifyLeave = it) }
        }
        SwitchRow(Icons.Default.BatteryAlert, R.string.settings_notify_battery, settings.notifyBattery) {
            viewModel.change { s -> s.copy(notifyBattery = it) }
        }
        SwitchRow(Icons.Default.Sensors, R.string.settings_notify_live, settings.notifyLive) {
            viewModel.change { s -> s.copy(notifyLive = it) }
        }
        BatteryThreshold(settings.lowBatteryPct) { viewModel.change { s -> s.copy(lowBatteryPct = it) } }
    }
}

@Composable
private fun BatteryThreshold(
    percent: Int,
    onChange: (Int) -> Unit,
) {
    var draft by remember(percent) { mutableFloatStateOf(percent.toFloat()) }
    SettingRow(
        icon = Icons.Default.BatteryAlert,
        title = stringResource(R.string.settings_battery_threshold),
        subtitle = stringResource(R.string.settings_battery_threshold_value, draft.roundToInt()),
        below = {
            Slider(
                value = draft,
                onValueChange = { draft = it },
                onValueChangeFinished = { onChange(draft.roundToInt()) },
                valueRange = MIN_LOW_BATTERY.toFloat()..MAX_LOW_BATTERY.toFloat(),
                steps = (MAX_LOW_BATTERY - MIN_LOW_BATTERY) / 5 - 1,
            )
        },
    )
}

@Composable
private fun PrivacySection(onOpenHistory: () -> Unit) {
    Section(stringResource(R.string.settings_privacy)) {
        SettingRow(
            icon = Icons.Default.History,
            title = stringResource(R.string.settings_history),
            subtitle = stringResource(R.string.settings_history_hint),
            modifier = Modifier.clickable(role = Role.Button, onClick = onOpenHistory),
        )
    }
}

@Composable
private fun AccountSection(
    onOpenProfile: () -> Unit,
    onOpenConnection: () -> Unit,
    onSignOut: () -> Unit,
) {
    Section(stringResource(R.string.settings_account)) {
        SettingRow(
            icon = Icons.Default.Person,
            title = stringResource(R.string.map_profile),
            subtitle = stringResource(R.string.settings_profile_hint),
            modifier = Modifier.clickable(role = Role.Button, onClick = onOpenProfile),
        )
        SettingRow(
            icon = Icons.Default.Favorite,
            title = stringResource(R.string.map_connection),
            subtitle = stringResource(R.string.settings_connection_hint),
            modifier = Modifier.clickable(role = Role.Button, onClick = onOpenConnection),
        )
        SettingRow(
            icon = Icons.Default.Logout,
            title = stringResource(R.string.settings_sign_out),
            subtitle = stringResource(R.string.settings_sign_out_hint),
            modifier = Modifier.clickable(role = Role.Button, onClick = onSignOut),
        )
    }
}

@Composable
private fun DisplaySection(viewModel: SettingsViewModel) {
    val theme by viewModel.theme.collectAsState()
    Section(stringResource(R.string.settings_display)) {
        LanguageRow()
        SettingRow(
            icon = Icons.Default.Palette,
            title = stringResource(R.string.settings_theme),
            subtitle = stringResource(R.string.settings_theme_hint),
        )
        SegmentedControl(
            options =
                listOf(
                    ThemeChoice.Light to stringResource(R.string.settings_theme_light),
                    ThemeChoice.Dark to stringResource(R.string.settings_theme_dark),
                    ThemeChoice.System to stringResource(R.string.settings_theme_system),
                ),
            selected = theme,
            onSelect = viewModel::setTheme,
        )
    }
}

@Composable
private fun PlacesSection(viewModel: SettingsViewModel) {
    val radius by viewModel.radius.collectAsState()
    val reminder by viewModel.reminder.collectAsState()
    Section(stringResource(R.string.settings_on_this_phone)) {
        SettingRow(
            icon = Icons.Default.Map,
            title = stringResource(R.string.settings_default_radius),
            subtitle = stringResource(R.string.settings_default_radius_hint, LocalSettings.MIN_RADIUS_M, LocalSettings.MAX_RADIUS_M),
        )
        ChoiceChips(
            choices = (RADIUS_CHOICES + radius).distinct().sorted().map { Choice(it, "$it m") },
            selected = radius,
            onPick = viewModel::setRadius,
        )
        SwitchRow(Icons.Default.Backup, R.string.settings_backup_reminder, reminder, viewModel::setReminder)
    }
}

@Composable
private fun AboutSection(updates: UpdateViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val update by updates.state.collectAsState()
    Section(stringResource(R.string.settings_about)) {
        SettingRow(
            icon = Icons.Default.Info,
            title = stringResource(R.string.app_name),
            subtitle = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
        )
        val available = update as? UpdateState.Available
        SettingRow(
            icon = Icons.Default.SystemUpdate,
            title = stringResource(if (available != null) R.string.update_action else R.string.update_check),
            subtitle =
                stringResource(
                    when (update) {
                        is UpdateState.Checking -> R.string.update_checking
                        is UpdateState.UpToDate -> R.string.update_up_to_date
                        is UpdateState.Failed -> R.string.update_failed
                        is UpdateState.Available -> R.string.update_available
                        is UpdateState.Downloading -> R.string.update_downloading
                        else -> R.string.update_check_hint
                    },
                ),
            modifier =
                Modifier.clickable(role = Role.Button) {
                    if (available != null) updates.show() else updates.check()
                },
        )
        SettingRow(
            icon = Icons.Default.Map,
            title = stringResource(R.string.settings_map_license),
            subtitle = stringResource(R.string.settings_map_license_hint),
            modifier =
                Modifier.clickable(role = Role.Button) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(OSM_COPYRIGHT)))
                },
        )
    }
}

@Composable
private fun SwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingRow(
        icon = icon,
        title = stringResource(title),
        subtitle = stringResource(if (checked) R.string.settings_on else R.string.settings_off),
        modifier = Modifier.clickable(role = Role.Switch) { onChange(!checked) },
        trailing = { Switch(checked = checked, onCheckedChange = null) },
    )
}
