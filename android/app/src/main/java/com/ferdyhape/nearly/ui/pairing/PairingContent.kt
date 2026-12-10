package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.ChipKind
import com.ferdyhape.nearly.ui.components.LINK_STEP
import com.ferdyhape.nearly.ui.components.LinkThread
import com.ferdyhape.nearly.ui.components.OrDivider
import com.ferdyhape.nearly.ui.components.StatusChip
import com.ferdyhape.nearly.ui.components.StepBar
import com.ferdyhape.nearly.ui.components.nearlyFieldColors
import com.ferdyhape.nearly.ui.location.LocationPermissionStatus
import com.ferdyhape.nearly.ui.profile.ProfileMode
import com.ferdyhape.nearly.ui.profile.ProfileSection
import com.ferdyhape.nearly.ui.theme.CodeTextStyle
import com.ferdyhape.nearly.ui.theme.Dimens

// Must match the backend's link code (6 characters, Crockford-style alphabet).
private const val LINK_CODE_LENGTH = 6
private const val LINK_CODE_ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
private const val SKELETON_TITLE_WIDTH = 0.6f
private const val SKELETON_LINE_WIDTH = 0.8f

@Composable
private fun SkeletonBar(
    height: Dp,
    widthFraction: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small),
    )
}

/** Mimics the screens' shape: hero circle, title, then a card with a field and a button. */
@Composable
fun PairingSkeleton() {
    val label = stringResource(R.string.pairing_loading)
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
    ) {
        val block = MaterialTheme.colorScheme.surfaceVariant
        Box(Modifier.size(Dimens.HeroIconSize).background(block, CircleShape))
        SkeletonBar(Dimens.SkeletonTitle, SKELETON_TITLE_WIDTH)
        SkeletonBar(Dimens.SkeletonLine, SKELETON_LINE_WIDTH)
        SectionCard {
            SkeletonBar(Dimens.SkeletonButton, 1f)
            SkeletonBar(Dimens.SkeletonButton, 1f)
        }
    }
}

/** Picks the content for the current state. */
@Composable
fun PairingStateContent(
    state: PairingUiState,
    viewModel: PairingViewModel,
    busy: Boolean,
    fieldError: FieldError?,
) {
    when (state) {
        is PairingUiState.Loading -> PairingSkeleton()
        is PairingUiState.LoadFailed -> LoadFailedContent(onRetry = viewModel::refresh)
        is PairingUiState.NoAccount -> NoAccountContent(viewModel, busy, fieldError)
        is PairingUiState.ShowRecoveryKey -> ShowRecoveryKeyContent(state, viewModel)
        is PairingUiState.NeedsProfile -> ProfileSection(ProfileMode.Setup, onSaved = viewModel::refresh)
        is PairingUiState.NotPaired -> NotPairedContent(state, viewModel, busy, fieldError)
        is PairingUiState.Paired -> PairedContent(viewModel, busy)
    }
}

@Composable
fun LoadFailedContent(onRetry: () -> Unit) {
    ScreenHeader(
        HeroKind.Alert,
        stringResource(R.string.pairing_load_failed_title),
        stringResource(R.string.pairing_load_failed_body),
    )
    BusyButton(stringResource(R.string.pairing_retry), onRetry, busy = false)
}

@Composable
fun NoAccountContent(
    viewModel: PairingViewModel,
    busy: Boolean,
    fieldError: FieldError?,
) {
    var recoveryKeyInput by rememberSaveable { mutableStateOf("") }
    val keyError = fieldError?.takeIf { it.field == PairingField.RecoveryKey }
    val restore = { viewModel.recoverDevice(recoveryKeyInput) }

    ScreenHeader(
        HeroKind.Partners,
        stringResource(R.string.pairing_welcome_title),
        stringResource(R.string.pairing_welcome_body),
    )
    SectionCard {
        BusyButton(stringResource(R.string.pairing_create_account), viewModel::createAccount, busy)
        OrDivider(stringResource(R.string.pairing_or))
        OutlinedTextField(
            value = recoveryKeyInput,
            onValueChange = {
                recoveryKeyInput = it
                viewModel.dismissError(PairingField.RecoveryKey)
            },
            label = { Text(stringResource(R.string.pairing_recovery_key_label)) },
            isError = keyError != null,
            supportingText = keyError?.let { { Text(stringResource(R.string.pairing_error_recovery_key)) } },
            shape = MaterialTheme.shapes.small,
            colors = nearlyFieldColors(),
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Go,
                ),
            keyboardActions = KeyboardActions(onGo = { if (recoveryKeyInput.isNotBlank()) restore() }),
            modifier = Modifier.fillMaxWidth(),
        )
        BusyButton(
            text = stringResource(R.string.pairing_restore),
            onClick = restore,
            busy = busy,
            enabled = recoveryKeyInput.isNotBlank(),
            outlined = true,
        )
    }
}

@Composable
fun ShowRecoveryKeyContent(
    state: PairingUiState.ShowRecoveryKey,
    viewModel: PairingViewModel,
) {
    StepBar(1)
    ScreenHeader(
        HeroKind.Key,
        stringResource(R.string.pairing_save_key_title),
        stringResource(R.string.pairing_save_key_body),
    )
    CodeCard(state.recoveryKey, sensitive = true)
    BusyButton(stringResource(R.string.pairing_saved_it), viewModel::confirmRecoveryKeySaved, busy = false)
}

@Composable
fun NotPairedContent(
    state: PairingUiState.NotPaired,
    viewModel: PairingViewModel,
    busy: Boolean,
    fieldError: FieldError?,
) {
    var codeInput by rememberSaveable { mutableStateOf("") }
    val codeError = fieldError?.takeIf { it.field == PairingField.LinkCode }
    val secondsLeft = rememberSecondsLeft(state.linkCodeExpiresAt)
    val expired = state.linkCode != null && secondsLeft == 0L
    val link = { viewModel.redeemLinkCode(codeInput) }

    StepBar(LINK_STEP)
    LinkHeader()
    SectionCard {
        if (state.linkCode != null && !expired) {
            Text(
                stringResource(R.string.pairing_link_your_code),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            CodeCard(state.linkCode, note = { secondsLeft?.let { CountdownChip(it) } })
            Text(
                stringResource(R.string.pairing_link_share_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            if (expired) {
                StatusChip(
                    stringResource(R.string.pairing_link_expired),
                    ChipKind.Error,
                    Modifier.align(Alignment.CenterHorizontally),
                )
            }
            val label = if (expired) R.string.pairing_link_new_code else R.string.pairing_link_create_code
            BusyButton(stringResource(label), viewModel::createLinkCode, busy, outlined = expired)
        }
    }
    OrDivider(stringResource(R.string.pairing_or))
    SectionCard {
        PartnerCodeField(
            value = codeInput,
            onValueChange = {
                codeInput = it.uppercase().filter { c -> c in LINK_CODE_ALPHABET }.take(LINK_CODE_LENGTH)
                viewModel.dismissError(PairingField.LinkCode)
            },
            error = codeError,
            onGo = { if (codeInput.length == LINK_CODE_LENGTH) link() },
        )
        BusyButton(
            text = stringResource(R.string.pairing_link_button),
            onClick = link,
            busy = busy,
            enabled = codeInput.length == LINK_CODE_LENGTH,
        )
    }
}

@Composable
private fun PartnerCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    error: FieldError?,
    onGo: () -> Unit,
) {
    val description = stringResource(R.string.pairing_partner_code_label)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                description,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        singleLine = true,
        textStyle = CodeTextStyle.copy(textAlign = TextAlign.Center),
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it.error.messageRes())) } },
        shape = MaterialTheme.shapes.small,
        colors = nearlyFieldColors(),
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Go,
            ),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairedContent(
    viewModel: PairingViewModel,
    busy: Boolean,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    // The line fills in when the page opens: the small "you are linked" moment.
    var joined by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { joined = true }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        LinkThread(linked = joined, description = stringResource(R.string.pairing_linked_description))
        Text(
            stringResource(R.string.pairing_paired_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        LocationPermissionStatus()
        if (BuildConfig.DEBUG) DebugSendLocation()
        val danger = MaterialTheme.colorScheme.error
        TextButton(
            onClick = { confirming = true },
            enabled = !busy,
            colors = ButtonDefaults.textButtonColors(contentColor = danger),
            modifier = Modifier.heightIn(min = Dimens.MinTouch),
        ) {
            Text(stringResource(R.string.pairing_unlink), style = MaterialTheme.typography.labelLarge)
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.pairing_unlink_title)) },
            text = { Text(stringResource(R.string.pairing_unlink_body)) },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.pairing_cancel)) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        viewModel.unlink()
                    },
                ) { Text(stringResource(R.string.pairing_unlink), color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}
