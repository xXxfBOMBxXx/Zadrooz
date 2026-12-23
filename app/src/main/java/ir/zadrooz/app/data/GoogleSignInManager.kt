package ir.zadrooz.app.data

import android.app.Activity
import android.content.Context
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import ir.zadrooz.app.BuildConfig
import org.json.JSONObject

sealed interface GoogleSignInResult {
    data class Success(val profile: GoogleAccountProfile) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data object NotConfigured : GoogleSignInResult
    data class Error(val messageFa: String) : GoogleSignInResult
}

/**
 * Handles Sign in with Google using AndroidX Credential Manager + Google Identity Services.
 * Requires `GOOGLE_WEB_CLIENT_ID` to be set via `local.properties` or CI secret.
 */
object GoogleSignInManager {

    fun isConfigured(): Boolean = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    suspend fun signIn(activity: Activity): GoogleSignInResult {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isEmpty()) {
            return GoogleSignInResult.NotConfigured
        }
        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val emailFromToken = extractEmailFromJwt(googleCred.idToken)
                val email = emailFromToken ?: googleCred.id
                val displayName = googleCred.displayName?.takeIf { it.isNotBlank() } ?: email
                val photoUrl = googleCred.profilePictureUri?.toString()
                GoogleSignInResult.Success(
                    GoogleAccountProfile(
                        email = email,
                        displayName = displayName,
                        photoUrl = photoUrl
                    )
                )
            } else {
                GoogleSignInResult.Error("نوع اعتبارنامه دریافتی از گوگل پشتیبانی نمی‌شود.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Error("هیچ حساب گوگلی روی این دستگاه یافت نشد. لطفاً ابتدا در تنظیمات گوشی وارد حساب گوگل شوید.")
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Error("خطا در ورود با گوگل: ${e.message ?: "لطفاً دوباره تلاش کنید."}")
        } catch (e: Exception) {
            GoogleSignInResult.Error("خطای غیرمنتظره در ورود با گوگل: ${e.message ?: ""}")
        }
    }

    suspend fun signOut(context: Context) {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private fun extractEmailFromJwt(idToken: String): String? = runCatching {
        val parts = idToken.split(".")
        if (parts.size < 2) return null
        val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        val json = JSONObject(String(payloadBytes, Charsets.UTF_8))
        json.optString("email").takeIf { it.isNotBlank() }
    }.getOrNull()
}
