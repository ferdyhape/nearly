package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.ToastViewModel
import com.ferdyhape.nearly.ui.components.nearlyFieldColors
import com.ferdyhape.nearly.ui.theme.Dimens
import kotlinx.coroutines.launch

private const val CODE_LENGTH = 6
private const val MIN_PASSWORD_LENGTH = 8

private enum class AuthStep { SignIn, SignUp, Code, Forgot, Reset }

/** Sign in, sign up with an emailed code, and password reset (Decision #62). One page, steps in place. */
@Composable
fun SignInPage(
    unrecognized: Boolean,
    onSignedIn: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableStateOf(AuthStep.SignIn) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toaster = hiltViewModel<ToastViewModel>().toaster
    LaunchedEffect(error) {
        error?.let {
            toaster.showError(it.messageRes)
            viewModel.clearError()
        }
    }

    fun goTo(next: AuthStep) {
        viewModel.clearError()
        code = ""
        step = next
    }

    val emailOk = email.contains('@') && email.length > 3
    val passwordOk = password.length >= MIN_PASSWORD_LENGTH
    val codeOk = code.length == CODE_LENGTH
    val submit: () -> Unit =
        when (step) {
            AuthStep.SignIn -> {
                { viewModel.login(email.trim(), password, onSignedIn) }
            }
            AuthStep.SignUp -> {
                { viewModel.register(email.trim(), password) { goTo(AuthStep.Code) } }
            }
            AuthStep.Code -> {
                { viewModel.verifyRegister(email.trim(), code, onSignedIn) }
            }
            AuthStep.Forgot -> {
                { viewModel.forgot(email.trim()) { goTo(AuthStep.Reset) } }
            }
            AuthStep.Reset -> {
                { viewModel.reset(email.trim(), code, password, onSignedIn) }
            }
        }
    val ready =
        when (step) {
            AuthStep.SignIn, AuthStep.SignUp -> emailOk && passwordOk
            AuthStep.Code -> codeOk
            AuthStep.Forgot -> emailOk
            AuthStep.Reset -> codeOk && passwordOk
        }
    val title =
        when (step) {
            AuthStep.SignIn -> if (unrecognized) R.string.pairing_error_unauthorized else R.string.auth_sign_in_title
            AuthStep.SignUp -> R.string.auth_sign_up_title
            AuthStep.Code -> R.string.auth_code_title
            AuthStep.Forgot -> R.string.auth_forgot_title
            AuthStep.Reset -> R.string.auth_reset_title
        }
    val lead =
        when (step) {
            AuthStep.SignIn -> if (unrecognized) R.string.auth_unauth_body else R.string.auth_sign_in_body
            AuthStep.SignUp -> R.string.auth_sign_up_body
            AuthStep.Code, AuthStep.Reset -> R.string.auth_code_body
            AuthStep.Forgot -> R.string.auth_forgot_body
        }
    val action =
        when (step) {
            AuthStep.SignIn -> R.string.auth_sign_in_action
            AuthStep.SignUp -> R.string.auth_sign_up_action
            AuthStep.Code -> R.string.auth_code_action
            AuthStep.Forgot -> R.string.auth_forgot_action
            AuthStep.Reset -> R.string.auth_reset_action
        }

    OnboardingPage(
        footInline = true,
        foot = {
            BusyButton(stringResource(action), submit, busy, enabled = ready)
            if (googleSignInAvailable && (step == AuthStep.SignIn || step == AuthStep.SignUp)) {
                BusyButton(
                    text = stringResource(R.string.auth_google),
                    onClick = {
                        viewModel.clearError()
                        scope.launch {
                            when (val result = requestGoogleIdToken(context)) {
                                is GoogleResult.Token -> viewModel.google(result.idToken, onSignedIn)
                                GoogleResult.Failed -> viewModel.googleFailed()
                                GoogleResult.Cancelled -> Unit
                            }
                        }
                    },
                    busy = false,
                    enabled = !busy,
                    outlined = true,
                )
            }
            when (step) {
                AuthStep.SignIn -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FootTextButton(stringResource(R.string.auth_to_sign_up), { goTo(AuthStep.SignUp) }, modifier = Modifier)
                        FootTextButton(stringResource(R.string.auth_to_forgot), { goTo(AuthStep.Forgot) }, modifier = Modifier)
                    }
                }
                AuthStep.SignUp -> FootTextButton(stringResource(R.string.auth_to_sign_in), { goTo(AuthStep.SignIn) })
                else -> FootTextButton(stringResource(R.string.auth_back), { goTo(AuthStep.SignIn) })
            }
        },
    ) {
        HeroIcon(if (unrecognized && step == AuthStep.SignIn) HeroKind.Unrecognized else HeroKind.Partners)
        OnboardingHeading(stringResource(title), stringResource(lead))
        if (step == AuthStep.Code || step == AuthStep.Reset) {
            Text(email, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            AuthField(
                value = code,
                onValueChange = {
                    code = it.filter(Char::isDigit).take(CODE_LENGTH)
                    viewModel.clearError()
                },
                label = R.string.auth_code_label,
                keyboardType = KeyboardType.NumberPassword,
                imeAction = if (step == AuthStep.Code) ImeAction.Go else ImeAction.Next,
                onGo = { if (ready) submit() },
            )
        } else {
            AuthField(
                value = email,
                onValueChange = {
                    email = it
                    viewModel.clearError()
                },
                label = R.string.auth_email_label,
                keyboardType = KeyboardType.Email,
                imeAction = if (step == AuthStep.Forgot) ImeAction.Go else ImeAction.Next,
                onGo = { if (ready) submit() },
            )
        }
        if (step != AuthStep.Forgot && step != AuthStep.Code) {
            AuthField(
                value = password,
                onValueChange = {
                    password = it
                    viewModel.clearError()
                },
                label = if (step == AuthStep.Reset) R.string.auth_new_password_label else R.string.auth_password_label,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Go,
                hidden = true,
                hint = if (step == AuthStep.SignIn) null else R.string.auth_password_hint,
                onGo = { if (ready) submit() },
            )
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: Int,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onGo: () -> Unit,
    hidden: Boolean = false,
    hint: Int? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(stringResource(label)) },
            singleLine = true,
            visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
            shape = MaterialTheme.shapes.small,
            colors = nearlyFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onGo = { onGo() }),
            modifier = Modifier.fillMaxWidth(),
        )
        hint?.let {
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Dimens.GapField, top = Dimens.Space4),
            )
        }
    }
}
