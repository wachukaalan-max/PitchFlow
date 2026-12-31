package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

@Volatile
var appCheckDebugTokenConfigured: Boolean = false
    private set

@Volatile
private var appCheckInstalled: Boolean = false

fun isRecaptchaSiteKeyConfigured(context: Context): Boolean {
    return runCatching {
        val siteKey = context.getString(R.string.recaptcha_site_key).trim()
        siteKey.isNotBlank() && siteKey != "recaptcha-site-key-pending-publish"
    }.getOrDefault(false)
}

/**
 * Formats an authentic, actionable message when Firebase App Check rejects an AI call
 * while preserving the concise underlying cause so release issues can be diagnosed quickly.
 */
fun formatFriendlyAiError(rawMessage: String?): String {
    val msg = rawMessage.orEmpty().trim()
    val lower = msg.lowercase()
    val isAppCheckFailure = "app check" in lower && (
        "token is invalid" in lower ||
            "403" in lower ||
            "attestation" in lower ||
            "placeholder" in lower ||
            "too many attempts" in lower ||
            "unauthenticated" in lower ||
            "permission" in lower
        )
    return when {
        isAppCheckFailure -> {
            val detail = msg.take(180)
            if (BuildConfig.DEBUG) {
                "Firebase App Check rejected this debug build's token. Register this device's debug token in Firebase or use a signed release build. ($detail)"
            } else {
                "Firebase App Check verification failed for this release build. Re-provision Firebase App Check for this release certificate and ensure Play services are updated. ($detail)"
            }
        }
        "403" in lower && "permission" in lower ->
            "Access denied by Firebase AI Logic. Check that App Check is valid and retry. (${msg.take(160)})"
        msg.isNotBlank() -> msg
        else -> "AI request failed. Please try again."
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appContext = context.applicationContext ?: context
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = appContext.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                // CRITICAL: Synchronous commit required before DebugAppCheckProviderFactory initializes
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                appCheckDebugTokenConfigured = true
                Log.d(TAG, "App Check debug secret configured from launch intent.")
            } else {
                val existingSecret = prefs.getString(DEBUG_SECRET_KEY, null)
                appCheckDebugTokenConfigured = !existingSecret.isNullOrBlank()
                if (!appCheckDebugTokenConfigured) {
                    Log.w(
                        TAG,
                        "No FIREBASE_APPCHECK_DEBUG_TOKEN found in launch intent or store; " +
                            "sideloaded debug APKs need their generated token registered or must use a release build."
                    )
                }
            }

            if (!appCheckInstalled) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else {
            if (!appCheckInstalled) {
                val siteKey = runCatching {
                    appContext.getString(R.string.recaptcha_site_key).trim()
                }.getOrDefault("")
                if (siteKey.isNotBlank() && siteKey != "recaptcha-site-key-pending-publish") {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckInstalled = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for ${appContext.packageName}.")
                } else {
                    Log.e(TAG, "recaptcha_site_key is blank or pending publish for ${appContext.packageName}.")
                }
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
