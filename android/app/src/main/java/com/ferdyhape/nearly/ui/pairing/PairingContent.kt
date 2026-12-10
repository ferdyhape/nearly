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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.LinkThread
import com.ferdyhape.nearly.ui.components.slideIn
import com.ferdyhape.nearly.ui.location.LocationPermissionStatus
import com.ferdyhape.nearly.ui.theme.Dimens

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
        is PairingUiState.Paired -> PairedContent(viewModel, busy)
        else -> OnboardingContent(state, viewModel, busy, fieldError)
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
fun PairedContent(
    viewModel: PairingViewModel,
    busy: Boolean,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    // The line fills in when the page opens: the small "you are linked" moment.
    var joined by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { joined = true }

    Column(
        modifier = Modifier.fillMaxWidth().slideIn(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        val initials = rememberThreadInitials(withPartner = true)
        LinkThread(
            linked = joined,
            description = stringResource(R.string.pairing_linked_description),
            selfInitial = initials.self,
            partnerInitial = initials.partner,
        )
        Text(
            stringResource(R.string.pairing_paired_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        LocationPermissionStatus()
        if (BuildConfig.DEBUG) DebugSendLocation()
        TextButton(
            onClick = { confirming = true },
            enabled = !busy,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.heightIn(min = Dimens.MinTouch),
        ) {
            Text(stringResource(R.string.pairing_unlink), style = MaterialTheme.typography.labelLarge)
        }
    }

    if (confirming) {
        UnlinkDialog(
            onConfirm = {
                confirming = false
                viewModel.unlink()
            },
            onDismiss = { confirming = false },
        )
    }
}
