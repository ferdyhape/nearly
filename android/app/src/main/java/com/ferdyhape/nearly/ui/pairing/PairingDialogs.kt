package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.DialogButtons
import com.ferdyhape.nearly.ui.components.DialogTitle
import com.ferdyhape.nearly.ui.components.NearlyDialog
import com.ferdyhape.nearly.ui.components.nearlyFieldColors
import com.ferdyhape.nearly.ui.theme.Dimens

/** The mockup's centred modal: rounded surface over the aubergine scrim, title, content, right-aligned actions. */
@Composable
fun NearlyModal(
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    NearlyDialog(onDismiss = onDismiss) {
        DialogTitle(title)
        content()
        DialogButtons(actions)
    }
}

@Composable
private fun ModalBody(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Dimens.GapTight),
    )
}

@Composable
fun UnlinkDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    NearlyModal(
        title = stringResource(R.string.pairing_unlink_title),
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.pairing_cancel)) }
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.pairing_unlink)) }
        },
    ) { ModalBody(stringResource(R.string.pairing_unlink_body)) }
}

/** The mockup's `notifperm` dialog. The parent wires the system permission request and the toasts. */
@Composable
fun NotificationPermissionDialog(
    onAllow: () -> Unit,
    onDeny: () -> Unit,
) {
    NearlyModal(
        title = stringResource(R.string.notifperm_title),
        onDismiss = onDeny,
        actions = {
            TextButton(onClick = onDeny) { Text(stringResource(R.string.notifperm_deny)) }
            BusyButton(stringResource(R.string.notifperm_allow), onAllow, busy = false, compact = true)
        },
    ) { ModalBody(stringResource(R.string.notifperm_body)) }
}
