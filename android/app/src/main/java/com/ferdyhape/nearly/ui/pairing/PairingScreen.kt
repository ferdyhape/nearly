package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.Instant

private const val LINK_POLL_INTERVAL_MS = 3_000L

// Must match the backend's link code (6 characters, Crockford-style alphabet).
private const val LINK_CODE_LENGTH = 6
private const val LINK_CODE_ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

/**
 * The whole Pairing & Account module (F1–F5) as one state-driven screen.
 * It does not decide what the app shows once paired — that is Location &
 * Map's screen (PRD 02, not built yet); this screen only decides whether
 * the user needs to create an account, link, or is already paired.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairingScreen(viewModel: PairingViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    val waitingExpiry = (uiState as? PairingUiState.NotPaired)?.linkCodeExpiresAt
    val lifecycle = LocalLifecycleOwner.current.lifecycle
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

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (val state = uiState) {
                is PairingUiState.Loading -> Text("Loading…")
                is PairingUiState.NoAccount -> NoAccountContent(viewModel)
                is PairingUiState.ShowRecoveryKey -> ShowRecoveryKeyContent(state, viewModel)
                is PairingUiState.NotPaired -> NotPairedContent(state, viewModel)
                is PairingUiState.Paired -> PairedContent(state, viewModel)
            }
        }
    }
}

@Composable
private fun NoAccountContent(viewModel: PairingViewModel) {
    var recoveryKeyInput by remember { mutableStateOf("") }

    Text("Welcome to Nearly")
    Text("Create an account to get started, or restore one on a new phone.")
    Button(onClick = viewModel::createAccount, modifier = Modifier.fillMaxWidth()) {
        Text("Create account")
    }
    OutlinedTextField(
        value = recoveryKeyInput,
        onValueChange = { recoveryKeyInput = it },
        label = { Text("Recovery key") },
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedButton(
        onClick = { viewModel.recoverDevice(recoveryKeyInput) },
        enabled = recoveryKeyInput.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Restore with recovery key")
    }
}

@Composable
private fun ShowRecoveryKeyContent(
    state: PairingUiState.ShowRecoveryKey,
    viewModel: PairingViewModel,
) {
    Text("Save your recovery key")
    Text("This is shown only once. Write it down or save it somewhere safe —")
    Text("it is the only way to restore your account on a new phone.")
    Text(state.recoveryKey)
    Button(onClick = viewModel::confirmRecoveryKeySaved, modifier = Modifier.fillMaxWidth()) {
        Text("I've saved it")
    }
}

@Composable
private fun NotPairedContent(
    state: PairingUiState.NotPaired,
    viewModel: PairingViewModel,
) {
    var codeInput by remember { mutableStateOf("") }

    Text("Link with your partner")
    if (state.linkCode != null) {
        Text("Your code (valid 10 minutes): ${state.linkCode}")
        Text("Share it with your partner; they enter it below.")
    } else {
        Button(onClick = viewModel::createLinkCode, modifier = Modifier.fillMaxWidth()) {
            Text("Create a code for my partner")
        }
    }
    OutlinedTextField(
        value = codeInput,
        onValueChange = { codeInput = it.uppercase().filter { c -> c in LINK_CODE_ALPHABET }.take(LINK_CODE_LENGTH) },
        label = { Text("Partner's code") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = { viewModel.redeemLinkCode(codeInput) },
        enabled = codeInput.length == LINK_CODE_LENGTH,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Link")
    }
}

@Composable
private fun PairedContent(
    state: PairingUiState.Paired,
    viewModel: PairingViewModel,
) {
    Text("You're paired", modifier = Modifier.fillMaxWidth())
    Text("Pair: ${state.pairId}")
    OutlinedButton(onClick = viewModel::unlink, modifier = Modifier.fillMaxWidth()) {
        Text("Unlink")
    }
}
