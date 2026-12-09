package com.ferdyhape.nearly.ui.pairing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.map.PartnerMapScreen
import com.ferdyhape.nearly.ui.theme.Dimens
import kotlinx.coroutines.delay
import java.time.Instant

private const val LINK_POLL_INTERVAL_MS = 3_000L

/**
 * The whole Pairing & Account module (F1–F5) as one state-driven screen.
 * It does not decide what the app shows once paired — that is Location &
 * Map's screen (PRD 02, not built yet); this screen only decides whether
 * the user needs to create an account, link, or is already paired.
 */
@Composable
fun PairingScreen(viewModel: PairingViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val error by viewModel.error.collectAsState()
    val fieldError by viewModel.fieldError.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val errorText = error?.let { stringResource(it.messageRes()) }
    LaunchedEffect(errorText) {
        errorText?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val waitingExpiry = (uiState as? PairingUiState.NotPaired)?.linkCodeExpiresAt
    LaunchedEffect(waitingExpiry) {
        val expiresAt = waitingExpiry?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return@LaunchedEffect
        // Only while this screen is visible and the code is still valid (Decision #6/#30 exception).
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (Instant.now().isBefore(expiresAt)) {
                delay(LINK_POLL_INTERVAL_MS)
                viewModel.checkRedeemed()
            }
        }
    }

    val isPaired = uiState is PairingUiState.Paired
    var showConnection by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isPaired) {
        if (!isPaired) return@LaunchedEffect
        // Only while the paired screen is visible; detects the partner's unlink (Decision #48).
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(LINK_POLL_INTERVAL_MS)
                viewModel.checkStillPaired()
            }
        }
    }

    // The keyboard inset is applied to the snackbar and the content so neither is covered.
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.imePadding()) },
    ) { innerPadding ->
        if (isPaired && !showConnection) {
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                PartnerMapScreen(onOpenConnection = { showConnection = true })
            }
        } else {
            BackHandler(enabled = isPaired) { showConnection = false }
            ScrollingContent(
                innerPadding = innerPadding,
                backToMap = if (isPaired) ({ showConnection = false }) else null,
            ) { PairingStateContent(uiState, viewModel, busy, fieldError) }
        }
    }
}

@Composable
private fun ScrollingContent(
    innerPadding: PaddingValues,
    backToMap: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField, Alignment.CenterVertically),
    ) {
        content()
        backToMap?.let {
            TextButton(
                onClick = it,
                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = Dimens.MinTouch),
            ) { Text(stringResource(R.string.map_back)) }
        }
    }
}

internal fun PairingError.messageRes(): Int =
    when (this) {
        PairingError.InvalidOrUsedCode -> R.string.pairing_error_invalid_code
        PairingError.AlreadyPaired -> R.string.pairing_error_already_paired
        PairingError.Unauthorized -> R.string.pairing_error_unauthorized
        PairingError.Server -> R.string.pairing_error_server
        PairingError.Network -> R.string.pairing_error_network
    }
