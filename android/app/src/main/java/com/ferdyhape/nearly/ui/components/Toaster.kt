package com.ferdyhape.nearly.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import javax.inject.Inject
import javax.inject.Singleton

/** A short confirmation for an action that changes nothing visible (the mockup's toast). */
data class Toast(
    @StringRes val text: Int,
    val arg: Int? = null,
    val isError: Boolean = false,
)

/** Fire-and-forget: a view model says what happened, the app shell shows it as a snackbar. */
@Singleton
class Toaster
    @Inject
    constructor() {
        private val _toasts =
            MutableSharedFlow<Toast>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        val toasts: SharedFlow<Toast> = _toasts.asSharedFlow()

        fun show(
            @StringRes text: Int,
            arg: Int? = null,
        ) {
            _toasts.tryEmit(Toast(text, arg))
        }

        fun showError(@StringRes text: Int) {
            _toasts.tryEmit(Toast(text, isError = true))
        }
    }

/** Lets a composable reach the shared [Toaster] without passing it down. */
@HiltViewModel
class ToastViewModel
    @Inject
    constructor(
        val toaster: Toaster,
    ) : ViewModel()

/** The mockup's toast: a dark bar that fades in with a small rise, stays [Motion.TOAST] ms, then fades out. */
@Composable
fun ToastHost(modifier: Modifier = Modifier) {
    val toaster = hiltViewModel<ToastViewModel>().toaster
    val context = LocalContext.current
    var text by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }
    LaunchedEffect(toaster) {
        toaster.toasts.collectLatest { toast ->
            text = toast.arg?.let { context.getString(toast.text, it) } ?: context.getString(toast.text)
            isError = toast.isError
            visible = true
            delay(Motion.TOAST)
            visible = false
        }
    }
    val rise = with(LocalDensity.current) { Dimens.GapTight.roundToPx() }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(Motion.BASE)) + slideInVertically(tween(Motion.BASE)) { rise },
        exit = fadeOut(tween(Motion.BASE)) + slideOutVertically(tween(Motion.BASE)) { rise },
        modifier = modifier,
    ) {
        Text(
            text.orEmpty(),
            style = MaterialTheme.typography.labelLarge,
            color = if (isError) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.background,
            modifier =
                Modifier
                    .padding(Dimens.GapField)
                    .fillMaxWidth()
                    .background(if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.small)
                    .padding(horizontal = Dimens.GapField, vertical = Dimens.GapField * 3 / 4)
                    .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
