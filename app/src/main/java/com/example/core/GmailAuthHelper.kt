package com.example.core

import android.accounts.Account
import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

sealed interface GmailAuthOutcome {
    data class Authorized(val accessToken: String, val email: String) : GmailAuthOutcome
    data class ResolutionRequired(val pendingIntent: PendingIntent) : GmailAuthOutcome
    data class Failed(val message: String) : GmailAuthOutcome
}

object GmailAuthHelper {
    private val GMAIL_SCOPES = listOf(
        Scope("https://www.googleapis.com/auth/gmail.readonly"),
        Scope("https://www.googleapis.com/auth/gmail.send")
    )

    suspend fun authorizeForAccount(
        activity: Activity,
        accountEmail: String
    ): GmailAuthOutcome {
        return try {
            val builder = AuthorizationRequest.builder()
                .setRequestedScopes(GMAIL_SCOPES)
            val cleanEmail = accountEmail.trim()
            if (cleanEmail.contains("@")) {
                builder.setAccount(Account(cleanEmail, "com.google"))
            }
            val result = Identity.getAuthorizationClient(activity)
                .authorize(builder.build())
                .await()

            if (result.hasResolution()) {
                val pi = result.pendingIntent
                if (pi != null) {
                    GmailAuthOutcome.ResolutionRequired(pi)
                } else {
                    GmailAuthOutcome.Failed("Google returned an incomplete Gmail consent prompt.")
                }
            } else {
                val token = result.accessToken.orEmpty()
                if (token.isNotBlank()) {
                    GmailAuthOutcome.Authorized(
                        accessToken = token,
                        email = cleanEmail
                    )
                } else {
                    GmailAuthOutcome.Failed("No Gmail access token returned by Google. Verify Gmail API scopes are enabled in Google Cloud Console.")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            GmailAuthOutcome.Failed(
                e.localizedMessage
                    ?: "Couldn't authorize Gmail for your signed-in Google account."
            )
        }
    }

    fun parseAuthorizationResult(
        activity: Activity,
        data: Intent?,
        fallbackEmail: String
    ): GmailAuthOutcome {
        return try {
            val result = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken.orEmpty()
            if (token.isNotBlank()) {
                GmailAuthOutcome.Authorized(token, fallbackEmail)
            } else {
                GmailAuthOutcome.Failed("Gmail authorization completed without an access token.")
            }
        } catch (e: Exception) {
            GmailAuthOutcome.Failed(
                e.localizedMessage ?: "Gmail authorization was cancelled or denied."
            )
        }
    }
}
