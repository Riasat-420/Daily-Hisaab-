package com.example.core.firebase

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Observes Firebase Auth state reactively without leaking listeners.
 */
fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Silent startup credential check for returning Google users.
 * Uses GetGoogleIdOption as the single credential option and never blocks offline mode.
 */
suspend fun attemptAutoSignIn(activityContext: Context): FirebaseUser? {
    Firebase.auth.currentUser?.let { return it }
    val webClientId = activityContext.getString(R.string.default_web_client_id)
    if (webClientId.isBlank()) return null

    val credentialManager = CredentialManager.create(activityContext)
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return try {
        val result = credentialManager.getCredential(activityContext, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val tokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(tokenCredential.idToken, null)
            Firebase.auth.signInWithCredential(firebaseCred).await().user
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoCredentialException) {
        Log.d("Auth", "No previously authorized Google credential for auto sign-in")
        null
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Auto sign-in dismissed by user", e)
        null
    } catch (e: Exception) {
        Log.w("Auth", "Silent auto sign-in skipped", e)
        null
    }
}

/**
 * Interactive "Sign in with Google" button flow using GetSignInWithGoogleOption.
 */
suspend fun onGoogleSignInClicked(
    activityContext: Context,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthCancelled: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val webClientId = activityContext.getString(R.string.default_web_client_id)
    if (webClientId.isBlank()) {
        onAuthError("Google Sign-In is not configured for this build.")
        return
    }

    val credentialManager = CredentialManager.create(activityContext)
    val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    try {
        val result = credentialManager.getCredential(activityContext, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user
            if (user != null) {
                onAuthSuccess(user)
            } else {
                onAuthError("Sign-in completed without a Firebase user.")
            }
        } else {
            onAuthError("Unexpected credential type received.")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google Sign-In cancelled by user", e)
        onAuthCancelled()
    } catch (e: GetCredentialException) {
        Log.e("Auth", "Google Sign-In credential error", e)
        onAuthError(e.errorMessage?.toString() ?: e.message ?: "Google Sign-In failed.")
    } catch (e: Exception) {
        Log.e("Auth", "Google Sign-In failed", e)
        onAuthError(e.message ?: "Google Sign-In failed.")
    }
}

/**
 * Signs out of both Credential Manager and Firebase Auth safely inside NonCancellable.
 */
suspend fun signOutGoogle(activityContext: Context) {
    withContext(NonCancellable) {
        try {
            val credentialManager = CredentialManager.create(activityContext)
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w("Auth", "Failed to clear credential state on sign-out", e)
        } finally {
            Firebase.auth.signOut()
        }
    }
}
