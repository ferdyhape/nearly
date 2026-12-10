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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.LabeledField
import com.ferdyhape.nearly.ui.components.NAME_STEP
import com.ferdyhape.nearly.ui.components.slideIn
import com.ferdyhape.nearly.ui.pairing.BusyButton
import com.ferdyhape.nearly.ui.pairing.OnboardingHeading
import com.ferdyhape.nearly.ui.pairing.OnboardingPage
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
    val setup = mode == ProfileMode.Setup
    val canSave = !state.photoBusy && (!setup || name.isNotBlank())
    val save = { if (canSave) viewModel.saveName(name, onSaved) }
    val parts =
        FormParts(
            name = name,
            state = state,
            viewModel = viewModel,
            onName = { name = it },
            save = save,
            button = { SaveButton(setup, state.saving, canSave, save) },
        )
    if (setup) {
        // The mockup's name step: avatar, photo buttons, title and lead, the field; Continue pinned at the foot.
        OnboardingPage(step = NAME_STEP, foot = { parts.button() }) {
            parts.Top()
            OnboardingHeading(stringResource(R.string.profile_setup_title), stringResource(R.string.profile_setup_body))
            parts.Field()
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth().slideIn(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
        ) {
            Avatar(name, state.photo, stringResource(R.string.profile_photo_description, name))
            Text(
                stringResource(R.string.profile_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            parts.Photo()
            parts.Field()
            parts.button()
            LanguageRow()
        }
    }
}

private class FormParts(
    val name: String,
    val state: ProfileUiState,
    val viewModel: ProfileViewModel,
    val onName: (String) -> Unit,
    val save: () -> Unit,
    val button: @Composable () -> Unit,
) {
    @Composable
    fun Top() {
        Avatar(name, state.photo, stringResource(R.string.profile_photo_description, name))
        Photo()
    }

    @Composable
    fun Photo() {
        PhotoActions(
            hasPhoto = state.photo != null,
            busy = state.photoBusy,
            onPick = rememberPhotoPicker(viewModel::pickPhoto),
            onRemove = viewModel::removePhoto,
        )
    }

    @Composable
    fun Field() {
        NameField(
            name = name,
            error = state.error,
            onChange = {
                onName(it)
                viewModel.dismissError()
            },
            onDone = save,
        )
    }
}

@Composable
private fun SaveButton(
    setup: Boolean,
    saving: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    BusyButton(
        text = stringResource(if (setup) R.string.profile_continue else R.string.profile_save),
        onClick = onClick,
        busy = saving,
        enabled = enabled,
    )
}

@Composable
private fun NameField(
    name: String,
    error: ProfileError?,
    onChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    LabeledField(
        label = stringResource(R.string.profile_name_label),
        value = name,
        onValueChange = onChange,
        max = MAX_NAME_LENGTH,
        error = if (error == ProfileError.Name) stringResource(R.string.profile_error_name) else null,
        onDone = onDone,
    )
    error?.takeIf { it != ProfileError.Name }?.let { ErrorLine(it) }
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
