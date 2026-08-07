package com.example.cs_360assignmen_inv

import android.content.Context
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.json.JSONObject
import timber.log.Timber

/**
 * Wraps Credential Manager's Sign-In with Google flow. This app has no
 * backend, so the returned ID token is never sent anywhere for verification —
 * its claims (`sub`/`email`/`name`) are read locally, off-device tampering is
 * out of scope, and [UserRepository.findOrCreateSsoUser] treats [subject] as
 * a stable local account key rather than a verified server-side identity.
 */
class GoogleSignInHelper(private val context: Context) {

    data class GoogleAccount(val subject: String, val email: String?, val displayName: String?)

    sealed class Outcome {
        data class Success(val account: GoogleAccount) : Outcome()
        data object NotConfigured : Outcome()
        data object Cancelled : Outcome()
        data class Failure(val message: String) : Outcome()
    }

    /** True when a developer has supplied a Google OAuth web client id via local.properties. */
    fun isConfigured(): Boolean = BuildConfig.GOOGLE_OAUTH_WEB_CLIENT_ID.isNotBlank()

    suspend fun signIn(): Outcome {
        val clientId = BuildConfig.GOOGLE_OAUTH_WEB_CLIENT_ID
        if (clientId.isBlank()) return Outcome.NotConfigured

        val option = GetSignInWithGoogleOption.Builder(clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()

        return try {
            val response = CredentialManager.create(context).getCredential(context, request)
            val credential = response.credential
            if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                return Outcome.Failure("Unexpected credential type")
            }

            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val claims = decodeJwtPayload(idToken)
            val subject = claims.optString("sub").ifBlank { null }
                ?: return Outcome.Failure("Google account is missing a subject id")

            Outcome.Success(
                GoogleAccount(
                    subject = subject,
                    email = claims.optString("email").ifBlank { null },
                    displayName = claims.optString("name").ifBlank { null }
                )
            )
        } catch (e: GetCredentialCancellationException) {
            Outcome.Cancelled
        } catch (e: GetCredentialException) {
            Timber.w(e, "Google sign-in failed")
            Outcome.Failure(e.message ?: "Sign-in failed")
        } catch (e: Exception) {
            Timber.w(e, "Google sign-in returned an unreadable ID token")
            Outcome.Failure("Couldn't read the Google account details")
        }
    }

    /**
     * Decodes a JWT's payload segment without verifying its signature (see class doc).
     * Internal rather than private so [GoogleSignInHelperTest] can exercise it directly.
     */
    internal fun decodeJwtPayload(jwt: String): JSONObject {
        val parts = jwt.split(".")
        require(parts.size == 3) { "Malformed ID token" }
        val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        return JSONObject(String(payloadBytes, Charsets.UTF_8))
    }
}
