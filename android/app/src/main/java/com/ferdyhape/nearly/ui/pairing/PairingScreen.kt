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
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.NearlyNavigationBar
import com.ferdyhape.nearly.ui.components.NearlyTab
import com.ferdyhape.nearly.ui.history.HistoryPage
import com.ferdyhape.nearly.ui.location.InitialLocationSend
import com.ferdyhape.nearly.ui.location.LocationAccess
import com.ferdyhape.nearly.ui.location.LocationRequiredContent
import com.ferdyhape.nearly.ui.location.rememberLocationPermission
import com.ferdyhape.nearly.ui.map.PartnerMapScreen
import com.ferdyhape.nearly.ui.places.PlacesPage
import com.ferdyhape.nearly.ui.profile.ProfileMode
import com.ferdyhape.nearly.ui.profile.ProfileSection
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

    LinkPolling(uiState, viewModel)
    PairingBody(uiState, viewModel, busy, fieldError, snackbarHostState)
}

/** Light polling only while the screen is visible (Decisions #47–#49). */
@Composable
private fun LinkPolling(
    uiState: PairingUiState,
    viewModel: PairingViewModel,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val waitingExpiry = (uiState as? PairingUiState.NotPaired)?.linkCodeExpiresAt
    LaunchedEffect(waitingExpiry) {
        val expiresAt = waitingExpiry?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return@LaunchedEffect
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
        // Detects the partner's unlink (Decision #48).
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(LINK_POLL_INTERVAL_MS)
                viewModel.checkStillPaired()
            }
        }
    }
}

@Composable
private fun PairingBody(
    uiState: PairingUiState,
    viewModel: PairingViewModel,
    busy: Boolean,
    fieldError: FieldError?,
    snackbarHostState: SnackbarHostState,
) {
    val isPaired = uiState is PairingUiState.Paired
    var page by rememberSaveable { mutableStateOf(PairedPage.Map) }
    LaunchedEffect(isPaired) { if (!isPaired) page = PairedPage.Map }

    // Location access is required after the name step, before linking or the map.
    val location = rememberLocationPermission()
    val needsLocation =
        (uiState is PairingUiState.NotPaired || isPaired) && location.access != LocationAccess.Always
    InitialLocationSend(enabled = isPaired && location.access != LocationAccess.None)

    // The keyboard inset is applied to the snackbar and the content so neither is covered.
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.imePadding()) },
        bottomBar = { PairedTabBar(page, visible = isPaired && !needsLocation, onPage = { page = it }) },
    ) { innerPadding ->
        if (isPaired && !needsLocation && page == PairedPage.Map) {
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                PartnerMapScreen(
                    onOpenConnection = { page = PairedPage.Connection },
                    onOpenProfile = { page = PairedPage.Profile },
                )
            }
        } else {
            BackHandler(enabled = isPaired && page != PairedPage.Map) { page = PairedPage.Map }
            ScrollingContent(
                innerPadding = innerPadding,
                back = if (isPaired && !needsLocation && page.tab() == null) ({ page = PairedPage.Map }) else null,
                backLabel = R.string.map_back,
            ) {
                if (needsLocation) {
                    LocationRequiredContent(location)
                } else {
                    PageContent(uiState, viewModel, busy, fieldError, page) { page = it }
                }
            }
        }
    }
}

@Composable
private fun PageContent(
    uiState: PairingUiState,
    viewModel: PairingViewModel,
    busy: Boolean,
    fieldError: FieldError?,
    page: PairedPage,
    onPage: (PairedPage) -> Unit,
) {
    if (uiState is PairingUiState.Paired && page == PairedPage.Profile) {
        ProfileSection(ProfileMode.Edit, onSaved = { onPage(PairedPage.Map) })
    } else if (uiState is PairingUiState.Paired && page == PairedPage.Places) {
        PlacesPage()
    } else if (uiState is PairingUiState.Paired && page == PairedPage.History) {
        HistoryPage()
    } else {
        PairingStateContent(uiState, viewModel, busy, fieldError)
    }
}

private enum class PairedPage {
    Map,
    Connection,
    Profile,
    Places,
    History,
}

@Composable
private fun PairedTabBar(
    page: PairedPage,
    visible: Boolean,
    onPage: (PairedPage) -> Unit,
) {
    val current = page.tab()
    if (visible && current != null) {
        NearlyNavigationBar(selected = current, onSelect = { onPage(it.toPage()) })
    }
}

/** The bottom-bar tab a page belongs to; Profile and Connection are sub-pages with a Back button. */
private fun PairedPage.tab(): NearlyTab? =
    when (this) {
        PairedPage.Map -> NearlyTab.Map
        PairedPage.Places -> NearlyTab.Places
        PairedPage.History -> NearlyTab.History
        else -> null
    }

private fun NearlyTab.toPage(): PairedPage =
    when (this) {
        NearlyTab.Map -> PairedPage.Map
        NearlyTab.Places -> PairedPage.Places
        NearlyTab.History -> PairedPage.History
    }

@Composable
private fun ScrollingContent(
    innerPadding: PaddingValues,
    back: (() -> Unit)?,
    backLabel: Int,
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
        back?.let {
            TextButton(
                onClick = it,
                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = Dimens.MinTouch),
            ) { Text(stringResource(backLabel)) }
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
