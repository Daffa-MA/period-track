package com.athaura.app.data.cloud

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.athaura.app.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

/**
 * Google sign-in for the cloud copy only. Local accounts stay local, so this never replaces the
 * password that unlocks the app on this phone.
 */
object GoogleSignIn {

    private const val TAG = "AthauraGoogle"

    /** Hidden unless the build actually carries a web client id from google-services.json. */
    fun isAvailable(context: Context): Boolean {
        if (!CloudSync.isConfigured(context)) return false
        val webClientId = runCatching { context.getString(R.string.default_web_client_id) }
            .getOrNull()
        return !webClientId.isNullOrBlank()
    }

    suspend fun signIn(context: Context): String? {
        val webClientId = runCatching { context.getString(R.string.default_web_client_id) }
            .getOrNull()
        if (webClientId.isNullOrBlank()) return "Google sign-in is not configured in this build."
        return try {
            val credentialManager = CredentialManager.create(context)
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(
                    GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .setAutoSelectEnabled(false)
                        .build()
                )
                .build()

            val result = credentialManager.getCredential(context, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                FirebaseAuth.getInstance()
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                CloudSync.refreshSignedIn()
                null
            } else {
                "Google returned a credential this app cannot use."
            }
        } catch (cancelled: GetCredentialCancellationException) {
            "Google sign-in was cancelled."
        } catch (error: GetCredentialException) {
            Log.e(TAG, "getCredential failed", error)
            // 10 = developer console mismatch: the app's SHA-1 is not registered in Firebase yet.
            val raw = error.message.orEmpty()
            if (raw.contains("No credentials available", true)) {
                // Correct outcome on a device with no Google account added yet.
                "No Google account on this device yet. Add one in Android Settings, then try again."
            } else if (raw.contains("10:") || raw.contains("DEVELOPER_ERROR", true)) {
                "Google is not accepting this app build yet. Add the debug SHA-1 in Firebase and try again."
            } else {
                "Google sign-in failed: ${raw.take(120)}"
            }
        } catch (error: Exception) {
            Log.e(TAG, "Google sign-in failed", error)
            "Google sign-in failed: ${error.message.orEmpty().take(120)}"
        }
    }
}
