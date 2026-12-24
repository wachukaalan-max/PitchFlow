package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.pitchFlowDataStore by preferencesDataStore(name = "pitchflow_prefs")

data class SavedAccountSummary(
    val uid: String,
    val displayName: String,
    val email: String,
    val avatarThumbB64: String = "",
    val lastActiveMs: Long = System.currentTimeMillis()
)

data class FounderPreferences(
    val dailySendLimit: Int = 50,
    val defaultOptOutLine: String = "Reply 'no thanks' anytime to opt out of future updates.",
    val followUpReminderDays: Int = 5,
    val notificationsEnabled: Boolean = true,
    val meetingRemindersEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val reminderCadenceHours: Int = 12,
    val appLockEnabled: Boolean = false,
    val nfcAlwaysReady: Boolean = false,
    val devicePermissionsPromptedV212: Boolean = false,
    val quietHoursLabel: String = "21:00 – 08:00",
    val themeMode: String = "SYSTEM", // SYSTEM | LIGHT | DARK
    val cardCustomAccentHex: String = "", // empty = design default
    val cardEventTag: String = "", // e.g. "TechCrunch Disrupt 2026"
    val founderAvatarPath: String = "",
    val companyLogoPath: String = "",
    val gmailAccessToken: String = "",
    val gmailConnectedEmail: String = "",
    val autopilotEnabled: Boolean = true,
    val savedAccounts: List<SavedAccountSummary> = emptyList()
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val DAILY_SEND_LIMIT = intPreferencesKey("daily_send_limit")
        val OPT_OUT_LINE = stringPreferencesKey("opt_out_line")
        val FOLLOW_UP_DAYS = intPreferencesKey("follow_up_days")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val MEETING_REMINDERS = booleanPreferencesKey("meeting_reminders")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val REMINDER_CADENCE_HOURS = intPreferencesKey("reminder_cadence_hours")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val NFC_ALWAYS_READY = booleanPreferencesKey("nfc_always_ready")
        val DEVICE_PERMISSIONS_PROMPTED_V212 = booleanPreferencesKey("device_permissions_prompted_v212")
        val QUIET_HOURS = stringPreferencesKey("quiet_hours_label")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CARD_ACCENT_HEX = stringPreferencesKey("card_custom_accent_hex")
        val CARD_EVENT_TAG = stringPreferencesKey("card_event_tag")
        val FOUNDER_AVATAR_PATH = stringPreferencesKey("founder_avatar_path")
        val COMPANY_LOGO_PATH = stringPreferencesKey("company_logo_path")
        val GMAIL_ACCESS_TOKEN = stringPreferencesKey("gmail_access_token")
        val GMAIL_CONNECTED_EMAIL = stringPreferencesKey("gmail_connected_email")
        val AUTOPILOT_ENABLED = booleanPreferencesKey("autopilot_enabled")
        val SAVED_ACCOUNTS_JSON = stringPreferencesKey("saved_accounts_json")
    }

    val preferences: Flow<FounderPreferences> = context.pitchFlowDataStore.data.map { prefs ->
        FounderPreferences(
            dailySendLimit = prefs[Keys.DAILY_SEND_LIMIT] ?: 50,
            defaultOptOutLine = prefs[Keys.OPT_OUT_LINE]
                ?: "Reply 'no thanks' anytime to opt out of future updates.",
            followUpReminderDays = prefs[Keys.FOLLOW_UP_DAYS] ?: 5,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            meetingRemindersEnabled = prefs[Keys.MEETING_REMINDERS] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            reminderCadenceHours = prefs[Keys.REMINDER_CADENCE_HOURS] ?: 12,
            appLockEnabled = prefs[Keys.APP_LOCK] ?: false,
            nfcAlwaysReady = prefs[Keys.NFC_ALWAYS_READY] ?: false,
            devicePermissionsPromptedV212 = prefs[Keys.DEVICE_PERMISSIONS_PROMPTED_V212] ?: false,
            quietHoursLabel = prefs[Keys.QUIET_HOURS] ?: "21:00 – 08:00",
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            cardCustomAccentHex = prefs[Keys.CARD_ACCENT_HEX] ?: "",
            cardEventTag = prefs[Keys.CARD_EVENT_TAG] ?: "",
            founderAvatarPath = prefs[Keys.FOUNDER_AVATAR_PATH] ?: "",
            companyLogoPath = prefs[Keys.COMPANY_LOGO_PATH] ?: "",
            gmailAccessToken = prefs[Keys.GMAIL_ACCESS_TOKEN] ?: "",
            gmailConnectedEmail = prefs[Keys.GMAIL_CONNECTED_EMAIL] ?: "",
            autopilotEnabled = prefs[Keys.AUTOPILOT_ENABLED] ?: true,
            savedAccounts = decodeSavedAccounts(prefs[Keys.SAVED_ACCOUNTS_JSON].orEmpty())
        )
    }

    private fun decodeSavedAccounts(raw: String): List<SavedAccountSummary> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val uid = obj.optString("uid").trim()
                val email = obj.optString("email").trim()
                if (uid.isEmpty() || email.isEmpty()) null
                else SavedAccountSummary(
                    uid = uid,
                    displayName = obj.optString("displayName").trim(),
                    email = email,
                    avatarThumbB64 = obj.optString("avatarThumbB64"),
                    lastActiveMs = obj.optLong("lastActiveMs", 0L)
                )
            }.sortedByDescending { it.lastActiveMs }.take(MAX_SAVED_ACCOUNTS)
        }.getOrDefault(emptyList())
    }

    private fun encodeSavedAccounts(list: List<SavedAccountSummary>): String {
        val arr = JSONArray()
        list.take(MAX_SAVED_ACCOUNTS).forEach { acct ->
            arr.put(
                JSONObject().apply {
                    put("uid", acct.uid)
                    put("displayName", acct.displayName)
                    put("email", acct.email)
                    put("avatarThumbB64", acct.avatarThumbB64.take(65_000))
                    put("lastActiveMs", acct.lastActiveMs)
                }
            )
        }
        return arr.toString()
    }

    suspend fun upsertSavedAccount(account: SavedAccountSummary) {
        if (account.uid.isBlank() || account.email.isBlank()) return
        context.pitchFlowDataStore.edit { prefs ->
            val current = decodeSavedAccounts(prefs[Keys.SAVED_ACCOUNTS_JSON].orEmpty()).toMutableList()
            val existingIdx = current.indexOfFirst { it.uid == account.uid || it.email.equals(account.email, ignoreCase = true) }
            val merged = if (existingIdx >= 0) {
                val prev = current.removeAt(existingIdx)
                account.copy(
                    displayName = account.displayName.ifBlank { prev.displayName },
                    avatarThumbB64 = account.avatarThumbB64.ifBlank { prev.avatarThumbB64 },
                    lastActiveMs = System.currentTimeMillis()
                )
            } else {
                account.copy(lastActiveMs = System.currentTimeMillis())
            }
            current.add(0, merged)
            prefs[Keys.SAVED_ACCOUNTS_JSON] = encodeSavedAccounts(current.take(MAX_SAVED_ACCOUNTS))
        }
    }

    suspend fun removeSavedAccount(uid: String) {
        context.pitchFlowDataStore.edit { prefs ->
            val filtered = decodeSavedAccounts(prefs[Keys.SAVED_ACCOUNTS_JSON].orEmpty())
                .filterNot { it.uid == uid }
            prefs[Keys.SAVED_ACCOUNTS_JSON] = encodeSavedAccounts(filtered)
        }
    }

    suspend fun updateDailySendLimit(limit: Int) {
        context.pitchFlowDataStore.edit { it[Keys.DAILY_SEND_LIMIT] = limit.coerceIn(5, 250) }
    }

    suspend fun updateOptOutLine(line: String) {
        context.pitchFlowDataStore.edit { it[Keys.OPT_OUT_LINE] = line.take(300) }
    }

    suspend fun updateFollowUpDays(days: Int) {
        context.pitchFlowDataStore.edit { it[Keys.FOLLOW_UP_DAYS] = days.coerceIn(1, 30) }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.pitchFlowDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun updateMeetingReminders(enabled: Boolean) {
        context.pitchFlowDataStore.edit { it[Keys.MEETING_REMINDERS] = enabled }
    }

    suspend fun updateQuietHoursEnabled(enabled: Boolean) {
        context.pitchFlowDataStore.edit { it[Keys.QUIET_HOURS_ENABLED] = enabled }
    }

    suspend fun updateReminderCadenceHours(hours: Int) {
        context.pitchFlowDataStore.edit { it[Keys.REMINDER_CADENCE_HOURS] = hours.coerceIn(6, 24) }
    }

    suspend fun updateAppLockEnabled(enabled: Boolean) {
        context.pitchFlowDataStore.edit { it[Keys.APP_LOCK] = enabled }
    }

    suspend fun updateNfcAlwaysReady(enabled: Boolean) {
        context.pitchFlowDataStore.edit { it[Keys.NFC_ALWAYS_READY] = enabled }
    }

    suspend fun markDevicePermissionsPrompted() {
        context.pitchFlowDataStore.edit { it[Keys.DEVICE_PERMISSIONS_PROMPTED_V212] = true }
    }

    suspend fun updateThemeMode(mode: String) {
        val clean = when (mode.uppercase()) {
            "DARK", "LIGHT" -> mode.uppercase()
            else -> "SYSTEM"
        }
        context.pitchFlowDataStore.edit { it[Keys.THEME_MODE] = clean }
    }

    suspend fun updateCardCustomAccentHex(hex: String) {
        context.pitchFlowDataStore.edit { it[Keys.CARD_ACCENT_HEX] = hex.trim().take(12) }
    }

    suspend fun updateCardEventTag(tag: String) {
        context.pitchFlowDataStore.edit { it[Keys.CARD_EVENT_TAG] = tag.trim().take(80) }
    }

    suspend fun updateFounderAvatarPath(path: String) {
        context.pitchFlowDataStore.edit { it[Keys.FOUNDER_AVATAR_PATH] = path }
    }

    suspend fun updateCompanyLogoPath(path: String) {
        context.pitchFlowDataStore.edit { it[Keys.COMPANY_LOGO_PATH] = path }
    }

    suspend fun updateGmailSession(accessToken: String, email: String) {
        context.pitchFlowDataStore.edit {
            it[Keys.GMAIL_ACCESS_TOKEN] = accessToken.trim()
            it[Keys.GMAIL_CONNECTED_EMAIL] = email.trim()
        }
    }

    suspend fun clearGmailSession() {
        context.pitchFlowDataStore.edit {
            it[Keys.GMAIL_ACCESS_TOKEN] = ""
            it[Keys.GMAIL_CONNECTED_EMAIL] = ""
        }
    }

    suspend fun updateAutopilotEnabled(enabled: Boolean) {
        context.pitchFlowDataStore.edit { it[Keys.AUTOPILOT_ENABLED] = enabled }
    }

    companion object {
        const val MAX_SAVED_ACCOUNTS = 2
    }
}
