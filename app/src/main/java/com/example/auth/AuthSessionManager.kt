package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Unwraps nested ContextWrappers (such as Compose dialogs) to locate the hosting Activity.
 */
tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Coordinates Google Sign-In via Jetpack Credential Manager and Firebase Authentication.
 */
object AuthSessionManager {
    private const val TAG = "Auth"

    fun trySilentSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignedIn: () -> Unit,
        onNoSession: () -> Unit
    ) {
        if (Firebase.auth.currentUser != null) {
            onSignedIn()
            return
        }
        val host = context.findHostActivity() ?: run {
            onNoSession()
            return
        }
        val webClientId = resolveWebClientId(context) ?: run {
            onNoSession()
            return
        }
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(host, request).credential
                exchangeToken(result, onSignedIn, onFailure = { onNoSession() })
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onNoSession()
            }
        }
    }

    fun launchInteractiveSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignedIn: () -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit
    ) {
        val host = context.findHostActivity() ?: run {
            onError("No active screen context available for Google Sign-In.")
            return
        }
        val webClientId = resolveWebClientId(context) ?: run {
            onError("Sign-in configuration is unavailable right now.")
            return
        }
        val option = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(host, request).credential
                exchangeToken(result, onSignedIn, onFailure = onError)
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Interactive Google Sign-In dismissed: ${e.message}", e)
                onCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Interactive Google Sign-In failed", e)
                onError(e.localizedMessage ?: "Unable to complete Google Sign-In.")
            }
        }
    }

    fun signOutUser(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onComplete: () -> Unit
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Credential state clear skipped: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onComplete()
                }
            }
        }
    }

    private suspend fun exchangeToken(
        credential: androidx.credentials.Credential,
        onSignedIn: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val isGoogleToken = credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        if (!isGoogleToken) {
            onFailure("Unsupported sign-in credential received.")
            return
        }
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val firebaseCred = GoogleAuthProvider.getCredential(token, null)
        Firebase.auth.signInWithCredential(firebaseCred).await()
        onSignedIn()
    }

    private fun resolveWebClientId(context: Context): String? = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        null
    }
}
