package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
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

private fun sanitizePrefUserId(raw: String): String =
    raw.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")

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
    val themeMode: String = "SYSTEM", // SYSTEM | LIGHT | DARK (device-global)
    val cardCustomAccentHex: String = "", // empty = design default
    val cardEventTag: String = "", // e.g. "TechCrunch Disrupt 2026"
    val founderAvatarPath: String = "",
    val companyLogoPath: String = "",
    val gmailAccessToken: String = "",
    val gmailConnectedEmail: String = "",
    val autopilotEnabled: Boolean = true,
    val savedAccounts: List<SavedAccountSummary> = emptyList() // device-global switcher list
)

/**
 * Stores device-global UI theme / saved account labels separately from strictly UID-scoped
 * user preferences so data from one signed-in account can never leak into another account.
 */
class PreferencesManager(
    private val context: Context,
    userId: String = ""
) {
    private val scopedUid: String = sanitizePrefUserId(userId)
    private val hasScopedUser: Boolean get() = scopedUid.isNotEmpty()
    private fun k(name: String): String = "u_${scopedUid}_$name"

    private object GlobalKeys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAVED_ACCOUNTS_JSON = stringPreferencesKey("saved_accounts_json")
    }

    private object LegacyUnscopedKeys {
        val ALL = listOf<Preferences.Key<*>>(
            intPreferencesKey("daily_send_limit"),
            stringPreferencesKey("opt_out_line"),
            intPreferencesKey("follow_up_days"),
            booleanPreferencesKey("notifications_enabled"),
            booleanPreferencesKey("meeting_reminders"),
            booleanPreferencesKey("quiet_hours_enabled"),
            intPreferencesKey("reminder_cadence_hours"),
            booleanPreferencesKey("app_lock_enabled"),
            booleanPreferencesKey("nfc_always_ready"),
            booleanPreferencesKey("device_permissions_prompted_v212"),
            stringPreferencesKey("quiet_hours_label"),
            stringPreferencesKey("card_custom_accent_hex"),
            stringPreferencesKey("card_event_tag"),
            stringPreferencesKey("founder_avatar_path"),
            stringPreferencesKey("company_logo_path"),
            stringPreferencesKey("gmail_access_token"),
            stringPreferencesKey("gmail_connected_email"),
            booleanPreferencesKey("autopilot_enabled")
        )
    }

    private val dailySendLimitKey get() = intPreferencesKey(k("daily_send_limit"))
    private val optOutLineKey get() = stringPreferencesKey(k("opt_out_line"))
    private val followUpDaysKey get() = intPreferencesKey(k("follow_up_days"))
    private val notificationsEnabledKey get() = booleanPreferencesKey(k("notifications_enabled"))
    private val meetingRemindersKey get() = booleanPreferencesKey(k("meeting_reminders"))
    private val quietHoursEnabledKey get() = booleanPreferencesKey(k("quiet_hours_enabled"))
    private val reminderCadenceHoursKey get() = intPreferencesKey(k("reminder_cadence_hours"))
    private val appLockKey get() = booleanPreferencesKey(k("app_lock_enabled"))
    private val nfcAlwaysReadyKey get() = booleanPreferencesKey(k("nfc_always_ready"))
    private val devicePermsPromptedKey get() = booleanPreferencesKey(k("device_permissions_prompted_v212"))
    private val quietHoursLabelKey get() = stringPreferencesKey(k("quiet_hours_label"))
    private val cardAccentHexKey get() = stringPreferencesKey(k("card_custom_accent_hex"))
    private val cardEventTagKey get() = stringPreferencesKey(k("card_event_tag"))
    private val founderAvatarPathKey get() = stringPreferencesKey(k("founder_avatar_path"))
    private val companyLogoPathKey get() = stringPreferencesKey(k("company_logo_path"))
    private val gmailAccessTokenKey get() = stringPreferencesKey(k("gmail_access_token"))
    private val gmailConnectedEmailKey get() = stringPreferencesKey(k("gmail_connected_email"))
    private val autopilotEnabledKey get() = booleanPreferencesKey(k("autopilot_enabled"))

    val preferences: Flow<FounderPreferences> = context.pitchFlowDataStore.data.map { prefs ->
        val themeMode = prefs[GlobalKeys.THEME_MODE] ?: "SYSTEM"
        val savedAccounts = decodeSavedAccounts(prefs[GlobalKeys.SAVED_ACCOUNTS_JSON].orEmpty())
        if (!hasScopedUser) {
            FounderPreferences(
                themeMode = themeMode,
                savedAccounts = savedAccounts
            )
        } else {
            FounderPreferences(
                dailySendLimit = prefs[dailySendLimitKey] ?: 50,
                defaultOptOutLine = prefs[optOutLineKey]
                    ?: "Reply 'no thanks' anytime to opt out of future updates.",
                followUpReminderDays = prefs[followUpDaysKey] ?: 5,
                notificationsEnabled = prefs[notificationsEnabledKey] ?: true,
                meetingRemindersEnabled = prefs[meetingRemindersKey] ?: true,
                quietHoursEnabled = prefs[quietHoursEnabledKey] ?: true,
                reminderCadenceHours = prefs[reminderCadenceHoursKey] ?: 12,
                appLockEnabled = prefs[appLockKey] ?: false,
                nfcAlwaysReady = prefs[nfcAlwaysReadyKey] ?: false,
                devicePermissionsPromptedV212 = prefs[devicePermsPromptedKey] ?: false,
                quietHoursLabel = prefs[quietHoursLabelKey] ?: "21:00 – 08:00",
                themeMode = themeMode,
                cardCustomAccentHex = prefs[cardAccentHexKey] ?: "",
                cardEventTag = prefs[cardEventTagKey] ?: "",
                founderAvatarPath = prefs[founderAvatarPathKey] ?: "",
                companyLogoPath = prefs[companyLogoPathKey] ?: "",
                gmailAccessToken = prefs[gmailAccessTokenKey] ?: "",
                gmailConnectedEmail = prefs[gmailConnectedEmailKey] ?: "",
                autopilotEnabled = prefs[autopilotEnabledKey] ?: true,
                savedAccounts = savedAccounts
            )
        }
    }

    /**
     * Removes any legacy unscoped preference keys created by older app versions so previously
     * stored account tokens, avatars, or settings can never leak across accounts.
     */
    suspend fun purgeLegacyUnscopedKeys() {
        context.pitchFlowDataStore.edit { prefs ->
            LegacyUnscopedKeys.ALL.forEach { key -> prefs.remove(key) }
        }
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
            val current = decodeSavedAccounts(prefs[GlobalKeys.SAVED_ACCOUNTS_JSON].orEmpty()).toMutableList()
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
            prefs[GlobalKeys.SAVED_ACCOUNTS_JSON] = encodeSavedAccounts(current.take(MAX_SAVED_ACCOUNTS))
        }
    }

    suspend fun removeSavedAccount(uid: String) {
        context.pitchFlowDataStore.edit { prefs ->
            val filtered = decodeSavedAccounts(prefs[GlobalKeys.SAVED_ACCOUNTS_JSON].orEmpty())
                .filterNot { it.uid == uid }
            prefs[GlobalKeys.SAVED_ACCOUNTS_JSON] = encodeSavedAccounts(filtered)
        }
    }

    suspend fun updateDailySendLimit(limit: Int) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[dailySendLimitKey] = limit.coerceIn(5, 250) }
    }

    suspend fun updateOptOutLine(line: String) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[optOutLineKey] = line.take(300) }
    }

    suspend fun updateFollowUpDays(days: Int) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[followUpDaysKey] = days.coerceIn(1, 30) }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[notificationsEnabledKey] = enabled }
    }

    suspend fun updateMeetingReminders(enabled: Boolean) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[meetingRemindersKey] = enabled }
    }

    suspend fun updateQuietHoursEnabled(enabled: Boolean) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[quietHoursEnabledKey] = enabled }
    }

    suspend fun updateReminderCadenceHours(hours: Int) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[reminderCadenceHoursKey] = hours.coerceIn(6, 24) }
    }

    suspend fun updateAppLockEnabled(enabled: Boolean) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[appLockKey] = enabled }
    }

    suspend fun updateNfcAlwaysReady(enabled: Boolean) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[nfcAlwaysReadyKey] = enabled }
    }

    suspend fun markDevicePermissionsPrompted() {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[devicePermsPromptedKey] = true }
    }

    suspend fun updateThemeMode(mode: String) {
        val clean = when (mode.uppercase()) {
            "DARK", "LIGHT" -> mode.uppercase()
            else -> "SYSTEM"
        }
        context.pitchFlowDataStore.edit { it[GlobalKeys.THEME_MODE] = clean }
    }

    suspend fun updateCardCustomAccentHex(hex: String) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[cardAccentHexKey] = hex.trim().take(12) }
    }

    suspend fun updateCardEventTag(tag: String) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[cardEventTagKey] = tag.trim().take(80) }
    }

    suspend fun updateFounderAvatarPath(path: String) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[founderAvatarPathKey] = path }
    }

    suspend fun updateCompanyLogoPath(path: String) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[companyLogoPathKey] = path }
    }

    suspend fun updateGmailSession(accessToken: String, email: String) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit {
            it[gmailAccessTokenKey] = accessToken.trim()
            it[gmailConnectedEmailKey] = email.trim()
        }
    }

    suspend fun clearGmailSession() {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit {
            it[gmailAccessTokenKey] = ""
            it[gmailConnectedEmailKey] = ""
        }
    }

    suspend fun updateAutopilotEnabled(enabled: Boolean) {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { it[autopilotEnabledKey] = enabled }
    }

    suspend fun clearAllScopedData() {
        if (!hasScopedUser) return
        context.pitchFlowDataStore.edit { prefs ->
            listOf<Preferences.Key<*>>(
                dailySendLimitKey,
                optOutLineKey,
                followUpDaysKey,
                notificationsEnabledKey,
                meetingRemindersKey,
                quietHoursEnabledKey,
                reminderCadenceHoursKey,
                appLockKey,
                nfcAlwaysReadyKey,
                devicePermsPromptedKey,
                quietHoursLabelKey,
                cardAccentHexKey,
                cardEventTagKey,
                founderAvatarPathKey,
                companyLogoPathKey,
                gmailAccessTokenKey,
                gmailConnectedEmailKey,
                autopilotEnabledKey
            ).forEach { key -> prefs.remove(key) }
        }
    }

    companion object {
        const val MAX_SAVED_ACCOUNTS = 2
    }
}
