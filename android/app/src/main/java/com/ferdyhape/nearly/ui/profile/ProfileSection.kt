package com.ferdyhape.nearly.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.StepBar
import com.ferdyhape.nearly.ui.components.nearlyFieldColors
import com.ferdyhape.nearly.ui.pairing.BusyButton
import com.ferdyhape.nearly.ui.pairing.SectionCard
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.nearly

/** Longest display name; the server enforces the same limit (PRD 01 US2). */
const val MAX_NAME_LENGTH = 30

/** Setup is the required step after creating an account; Edit is the section on the Connection page. */
enum class ProfileMode { Setup, Edit }

/**
 * The profile form: photo (optional) and name (required). The photo is sent
 * as soon as it is picked; the name is sent with the button. [onSaved] runs
 * after the server accepted the name.
 */
@Composable
fun ProfileSection(
    mode: ProfileMode,
    onSaved: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    when {
        state.loading -> ProfileSkeleton()
        state.loadFailed -> ProfileLoadFailed(onRetry = viewModel::load)
        else -> ProfileForm(mode, state, viewModel, onSaved)
    }
}

@Composable
private fun ProfileForm(
    mode: ProfileMode,
    state: ProfileUiState,
    viewModel: ProfileViewModel,
    onSaved: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(state.savedName) }
    val pickPhoto = rememberPhotoPicker(viewModel::pickPhoto)
    val titleRes = if (mode == ProfileMode.Setup) R.string.profile_setup_title else R.string.profile_title
    val buttonRes = if (mode == ProfileMode.Setup) R.string.profile_continue else R.string.profile_save
    val canSave = name.isNotBlank() && !state.photoBusy
    val save = { if (canSave) viewModel.saveName(name, onSaved) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        if (mode == ProfileMode.Setup) StepBar(2)
        Text(
            stringResource(titleRes),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        if (mode == ProfileMode.Setup) {
            Text(
                stringResource(R.string.profile_setup_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Avatar(name, state.photo, stringResource(R.string.profile_photo_description, name))
        PhotoActions(
            hasPhoto = state.photo != null,
            busy = state.photoBusy,
            onPick = pickPhoto,
            onRemove = viewModel::removePhoto,
        )
        SectionCard {
            NameField(
                name,
                {
                    name = it.take(MAX_NAME_LENGTH)
                    viewModel.dismissError()
                },
                state.error,
                save,
            )
            state.error?.takeIf { it != ProfileError.Name }?.let { ErrorLine(it) }
            BusyButton(
                text = stringResource(buttonRes),
                onClick = save,
                busy = state.saving,
                enabled = canSave && (mode == ProfileMode.Setup || name.trim() != state.savedName),
            )
        }
    }
}

@Composable
private fun PhotoActions(
    hasPhoto: Boolean,
    busy: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(onClick = onPick, enabled = !busy, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
            Text(
                stringResource(if (hasPhoto) R.string.profile_change_photo else R.string.profile_add_photo),
                modifier = Modifier.padding(start = Dimens.GapTight),
            )
        }
        if (hasPhoto) {
            TextButton(
                onClick = onRemove,
                enabled = !busy,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = Dimens.MinTouch),
            ) {
                Text(stringResource(R.string.profile_remove_photo))
            }
        }
    }
}

@Composable
private fun NameField(
    value: String,
    onValueChange: (String) -> Unit,
    error: ProfileError?,
    onDone: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.profile_name_label)) },
        singleLine = true,
        isError = error == ProfileError.Name,
        supportingText = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (error == ProfileError.Name) stringResource(R.string.profile_error_name) else "")
                Text(stringResource(R.string.profile_name_counter, value.length, MAX_NAME_LENGTH))
            }
        },
        shape = MaterialTheme.shapes.small,
        colors = nearlyFieldColors(),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ErrorLine(error: ProfileError) {
    val res =
        when (error) {
            ProfileError.Photo -> R.string.profile_error_photo
            ProfileError.Server -> R.string.pairing_error_server
            else -> R.string.pairing_error_network
        }
    Text(
        stringResource(res),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Mimics the form: circle, then a field and a button. */
@Composable
private fun ProfileSkeleton() {
    val label = stringResource(R.string.pairing_loading)
    val block = MaterialTheme.colorScheme.surfaceVariant
    Column(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        Box(Modifier.size(Dimens.Avatar96).background(block, CircleShape))
        Box(Modifier.fillMaxWidth().height(Dimens.ButtonHeight).background(block, MaterialTheme.shapes.small))
        Box(Modifier.fillMaxWidth().height(Dimens.SkeletonButton).background(block, CircleShape))
    }
}

@Composable
private fun ProfileLoadFailed(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        Text(stringResource(R.string.profile_load_failed), textAlign = TextAlign.Center)
        BusyButton(stringResource(R.string.pairing_retry), onRetry, busy = false)
    }
}
