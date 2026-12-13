package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.LINK_STEP
import com.ferdyhape.nearly.ui.components.LinkThread
import com.ferdyhape.nearly.ui.components.OrDivider
import com.ferdyhape.nearly.ui.components.nearlyFieldColors
import com.ferdyhape.nearly.ui.components.riseIn
import com.ferdyhape.nearly.ui.location.LocationPermission
import com.ferdyhape.nearly.ui.location.LocationRequiredContent
import com.ferdyhape.nearly.ui.profile.ProfileMode
import com.ferdyhape.nearly.ui.profile.ProfileSection
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.CodeFieldTextStyle

// Must match the backend's link code (6 characters, Crockford-style alphabet).
private const val LINK_CODE_LENGTH = 6
private const val LINK_CODE_ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

internal fun PairingUiState.isOnboarding(): Boolean =
    this is PairingUiState.NoAccount ||
        this is PairingUiState.Unrecognized ||
        this is PairingUiState.NeedsProfile ||
        this is PairingUiState.NotPaired

/** The pinned-footer pages of the mockup's onboarding: sign-in, profile and link. */
@Composable
fun OnboardingContent(
    state: PairingUiState,
    viewModel: PairingViewModel,
    busy: Boolean,
    fieldError: FieldError?,
    location: LocationPermission? = null,
) {
    if (location != null) {
        LocationRequiredContent(location)
        return
    }
    when (state) {
        is PairingUiState.NeedsProfile -> ProfileSection(ProfileMode.Setup, onSaved = viewModel::refresh)
        is PairingUiState.NotPaired -> LinkPage(state, viewModel, busy, fieldError)
        else -> SignInPage(state is PairingUiState.Unrecognized, onSignedIn = viewModel::refresh)
    }
}

@Composable
private fun LinkPage(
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

    OnboardingPage(
        step = LINK_STEP,
        foot = {
            BusyButton(
                text = stringResource(R.string.pairing_link_button),
                onClick = link,
                busy = busy,
                enabled = codeInput.length == LINK_CODE_LENGTH,
            )
        },
    ) {
        val initials = rememberThreadInitials(withPartner = false)
        LinkThread(
            linked = false,
            description = stringResource(R.string.pairing_not_linked_description),
            selfInitial = initials.self,
        )
        OnboardingHeading(stringResource(R.string.pairing_link_title), stringResource(R.string.pairing_link_subtitle))
        if (state.linkCode != null) CodeBox(state.linkCode, secondsLeft, expired)
        if (state.linkCode == null || expired) {
            val label = if (expired) R.string.pairing_link_new_code else R.string.pairing_link_create_code
            BusyButton(stringResource(label), viewModel::createLinkCode, busy, outlined = expired, compact = expired)
        }
        OrDivider(stringResource(R.string.pairing_or))
        PartnerCodeField(
            value = codeInput,
            onValueChange = {
                codeInput = it.uppercase().filter { c -> c in LINK_CODE_ALPHABET }.take(LINK_CODE_LENGTH)
                viewModel.dismissError(PairingField.LinkCode)
            },
            error = codeError,
            onGo = { if (codeInput.length == LINK_CODE_LENGTH) link() },
        )
    }
}

/** The mockup's field: caption above, left-aligned mono text, error under it. */
@Composable
private fun PartnerCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    error: FieldError?,
    onGo: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        Text(
            stringResource(R.string.pairing_partner_code_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimens.GapTight),
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = CodeFieldTextStyle.copy(lineHeight = MaterialTheme.typography.bodyLarge.lineHeight),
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
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
