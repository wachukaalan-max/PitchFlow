package com.example.data

import android.content.Context
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import java.nio.charset.StandardCharsets

enum class NfcAvailability {
    AVAILABLE_ENABLED,
    AVAILABLE_DISABLED,
    NOT_SUPPORTED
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

    fun checkAvailability(context: Context): NfcAvailability {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return NfcAvailability.NOT_SUPPORTED
        return if (adapter.isEnabled) NfcAvailability.AVAILABLE_ENABLED else NfcAvailability.AVAILABLE_DISABLED
    }

    fun buildNdefMessage(profile: FounderProfile): NdefMessage {
        val vCard = CardExportHelper.buildVCard(profile)
        val vCardBytes = vCard.toByteArray(StandardCharsets.UTF_8)
        val records = mutableListOf<NdefRecord>(
            NdefRecord.createMime("text/vcard", vCardBytes)
        )
        val link = profile.pitchDeckUrl.trim().ifEmpty { profile.websiteUrl.trim() }
        if (link.isNotEmpty()) {
            records += NdefRecord.createUri(CardExportHelper.normalizeUrl(link))
        }
        return NdefMessage(records.toTypedArray())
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
