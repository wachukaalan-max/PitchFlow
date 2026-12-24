package com.example.data

import android.app.Activity
import android.content.Context
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.content.pm.PackageManager
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import java.nio.charset.StandardCharsets

enum class NfcAvailability {
    AVAILABLE_ENABLED,
    AVAILABLE_DISABLED,
    NOT_SUPPORTED
}

enum class ShareCardMode {
    PERSONAL,
    BUSINESS
}

data class ScannedContact(
    val fullName: String,
    val firmName: String,
    val role: String,
    val email: String,
    val phone: String,
    val websiteUrl: String,
    val note: String
)

object NfcCardHelper {

    /**
     * Makes the selected card available to Android Host Card Emulation. Call only after the
     * user explicitly chooses "Tap to share"; the HCE service also requires device unlock.
     */
    fun publishForHostCardEmulation(
        context: Context,
        profile: FounderProfile,
        cardMode: ShareCardMode
    ) {
        context.getSharedPreferences(PitchFlowHostApduService.PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(PitchFlowHostApduService.KEY_VCARD, buildCardVCard(profile, cardMode))
            .putLong(PitchFlowHostApduService.KEY_EXPIRES_AT, System.currentTimeMillis() + 5 * 60 * 1000L)
            .apply()
    }

    fun clearHostCardEmulationPayload(context: Context) {
        context.getSharedPreferences(PitchFlowHostApduService.PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(PitchFlowHostApduService.KEY_VCARD)
            .remove(PitchFlowHostApduService.KEY_EXPIRES_AT)
            .apply()
    }

    fun supportsHostCardEmulation(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC_HOST_CARD_EMULATION)

    fun checkAvailability(context: Context): NfcAvailability {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return NfcAvailability.NOT_SUPPORTED
        return if (adapter.isEnabled) NfcAvailability.AVAILABLE_ENABLED else NfcAvailability.AVAILABLE_DISABLED
    }

    /**
     * Activates hardware NFC reader mode cleanly when the NFC switch is ON so tapping tags/cards
     * connects immediately while this screen is visible.
     */
    fun enableReaderMode(activity: Activity, onTagDiscovered: (Tag) -> Unit): Boolean {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return false
        if (!adapter.isEnabled) return false
        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V
        return runCatching {
            adapter.enableReaderMode(activity, { tag -> onTagDiscovered(tag) }, flags, null)
            true
        }.getOrDefault(false)
    }

    fun disableReaderMode(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        runCatching { adapter.disableReaderMode(activity) }
    }

    /**
     * Builds a cross-brand universal NDEF message tailored to the active card (Personal or Business).
     * Includes:
     * 1) URI record first (opens cleanly on iPhone background NFC tap without any app!)
     * 2) MIME text/vcard record (imports rich contact card directly on Android & NFC readers!)
     */
    fun buildNdefMessage(
        profile: FounderProfile,
        cardMode: ShareCardMode = ShareCardMode.PERSONAL
    ): NdefMessage {
        val records = mutableListOf<NdefRecord>()
        val link = when (cardMode) {
            ShareCardMode.BUSINESS -> profile.websiteUrl.trim().ifEmpty { profile.pitchDeckUrl.trim() }
            ShareCardMode.PERSONAL -> profile.pitchDeckUrl.trim().ifEmpty { profile.websiteUrl.trim() }
        }
        val vCard = buildCardVCard(profile, cardMode)
        if (link.isNotEmpty()) {
            records += NdefRecord.createUri(CardExportHelper.normalizeUrl(link))
        }
        records += NdefRecord.createMime("text/vcard", vCard.toByteArray(StandardCharsets.UTF_8))
        return NdefMessage(records.toTypedArray())
    }

    fun buildCardVCard(profile: FounderProfile, cardMode: ShareCardMode): String {
        return when (cardMode) {
            ShareCardMode.PERSONAL -> CardExportHelper.buildVCard(profile)
            ShareCardMode.BUSINESS -> {
                val company = profile.company.trim().ifEmpty { "PitchFlow Venture" }
                val lines = mutableListOf(
                    "BEGIN:VCARD",
                    "VERSION:3.0",
                    "N:;$company;;;",
                    "FN:$company",
                    "ORG:$company",
                    "X-ABShowAs:COMPANY"
                )
                if (profile.email.isNotBlank()) lines += "EMAIL;TYPE=WORK:${profile.email.trim()}"
                if (profile.phone.isNotBlank()) lines += "TEL;TYPE=WORK:${profile.phone.trim()}"
                val site = CardExportHelper.normalizeUrl(profile.websiteUrl)
                if (site.isNotBlank()) lines += "URL:$site"
                val note = listOf(profile.companyTagline, profile.companyMission, profile.pitchDeckUrl.takeIf { it.isNotBlank() }?.let { "Deck: ${CardExportHelper.normalizeUrl(it)}" })
                    .filterNotNull()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("\\n")
                if (note.isNotEmpty()) lines += "NOTE:$note"
                if (profile.location.isNotBlank()) lines += "ADR;TYPE=WORK:;;${profile.location.trim()};;;;"
                lines += "END:VCARD"
                lines.joinToString("\r\n")
            }
        }
    }

    fun writeNdefToTag(tag: Tag, message: NdefMessage): Result<Unit> = runCatching {
        val size = message.toByteArray().size
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            ndef.use { tech ->
                tech.connect()
                check(tech.isWritable) { "This NFC tag is locked / read-only." }
                check(tech.maxSize >= size) {
                    "Tag storage too small (${tech.maxSize} B). Need at least $size B — shorten tagline or URLs."
                }
                tech.writeNdefMessage(message)
            }
            return@runCatching
        }
        val formatable = NdefFormatable.get(tag)
            ?: error("Tag does not support NDEF format.")
        formatable.use { tech ->
            tech.connect()
            tech.format(message)
        }
    }

    fun parseContactFromTag(tag: Tag): ScannedContact? {
        val ndef = Ndef.get(tag) ?: return null
        return runCatching {
            ndef.use { tech ->
                tech.connect()
                val msg = tech.cachedNdefMessage ?: tech.ndefMessage ?: return@use null
                parseNdefMessage(msg)
            }
        }.getOrNull()
    }

    private fun parseNdefMessage(message: NdefMessage): ScannedContact? {
        var vCardText: String? = null
        var uriFallback = ""
        for (record in message.records) {
            val mime = record.toMimeType()?.lowercase().orEmpty()
            if (mime == "text/vcard" || mime == "text/x-vcard") {
                vCardText = String(record.payload, StandardCharsets.UTF_8)
                break
            }
            record.toUri()?.let { uri ->
                if (uriFallback.isEmpty()) uriFallback = uri.toString()
            }
        }
        if (vCardText != null) {
            return parseVCard(vCardText, uriFallback)
        }
        return if (uriFallback.isNotBlank()) {
            ScannedContact(
                fullName = "Scanned Contact",
                firmName = uriFallback.removePrefix("https://").removePrefix("http://").substringBefore("/"),
                role = "",
                email = "",
                phone = "",
                websiteUrl = uriFallback,
                note = "Imported from NFC link"
            )
        } else null
    }

    private fun parseVCard(raw: String, fallbackUrl: String): ScannedContact {
        var fullName = ""
        var firm = ""
        var role = ""
        var email = ""
        var phone = ""
        var url = fallbackUrl
        var note = ""

        raw.lineSequence().forEach { line ->
            val idx = line.indexOf(':')
            if (idx <= 0) return@forEach
            val key = line.substring(0, idx).uppercase().substringBefore(';')
            val value = unescapeVCard(line.substring(idx + 1).trim())
            when (key) {
                "FN" -> if (fullName.isEmpty()) fullName = value
                "ORG" -> if (firm.isEmpty()) firm = value.substringBefore(';')
                "TITLE" -> if (role.isEmpty()) role = value
                "EMAIL" -> if (email.isEmpty()) email = value
                "TEL" -> if (phone.isEmpty()) phone = value
                "URL" -> if (url.isEmpty() || url == fallbackUrl) url = value
                "NOTE" -> if (note.isEmpty()) note = value
            }
        }
        return ScannedContact(
            fullName = fullName.ifBlank { "NFC Contact" },
            firmName = firm.ifBlank { fullName.ifBlank { "Scanned Firm" } },
            role = role,
            email = email,
            phone = phone,
            websiteUrl = url,
            note = note
        )
    }

    private fun unescapeVCard(raw: String): String = raw
        .replace("\\n", "\n")
        .replace("\\,", ",")
        .replace("\\;", ";")
        .replace("\\\\", "\\")
}
