package com.ferdyhape.nearly.ui.pairing

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.ferdyhape.nearly.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** The Google button only exists when a Web client ID is configured. */
val googleSignInAvailable: Boolean get() = BuildConfig.GOOGLE_CLIENT_ID.isNotBlank()

/** How the system account picker ended. */
sealed interface GoogleResult {
    data class Token(
        val idToken: String,
    ) : GoogleResult

    data object Cancelled : GoogleResult

    data object Failed : GoogleResult
}

/** Shows the system Google account picker and returns an ID token for the backend to verify. */
suspend fun requestGoogleIdToken(activityContext: Context): GoogleResult {
    val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_CLIENT_ID).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        val credential = CredentialManager.create(activityContext).getCredential(activityContext, request).credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleResult.Failed
        }
    } catch (_: GetCredentialCancellationException) {
        GoogleResult.Cancelled
    } catch (e: GetCredentialException) {
        Log.w("GoogleSignIn", "${e.type}: ${e.message}")
        GoogleResult.Failed
    }
}
