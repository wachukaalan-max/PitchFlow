package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
var appCheckDebugTokenConfigured: Boolean = false
    private set

fun isRecaptchaSiteKeyConfigured(context: Context): Boolean {
    val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
    if (resId == 0) return false
    val siteKey = context.getString(resId)
    return siteKey.isNotBlank() && siteKey != "recaptcha-site-key-pending-publish"
}

/**
 * Formats an authentic, actionable message when Firebase App Check rejects an AI call
 * (especially common on sideloaded debug APKs launched outside the streaming emulator).
 */
fun formatFriendlyAiError(rawMessage: String?): String {
    val msg = rawMessage.orEmpty().trim()
    val lower = msg.lowercase()
    return when {
        "app check" in lower && ("token is invalid" in lower || "403" in lower || "attestation" in lower) -> {
            if (BuildConfig.DEBUG) {
                "Firebase App Check rejected this debug build's token. On a personal phone, either register this device's App Check debug token in Firebase or install the release build (which uses reCAPTCHA Enterprise)."
            } else {
                "Firebase App Check verification failed for this release build. Please ensure Google Play services are up to date and retry."
            }
        }
        "403" in lower && "permission" in lower ->
            "Access denied by Firebase AI Logic. Check that App Check is valid and retry."
        msg.isNotBlank() -> msg
        else -> "AI request failed. Please try again."
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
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

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank() && siteKey != "recaptcha-site-key-pending-publish") {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank or pending publish.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
