package com.example.data

import android.nfc.cardemulation.HostApduService
import android.os.Bundle

/**
 * NFC Forum Type 4 Tag emulation. Exposes a user-approved NDEF vCard through ISO-DEP.
 * The payload is provisioned by NfcCardHelper before the user starts a tap-to-share session.
 */
class PitchFlowHostApduService : HostApduService() {
    private var selectedFile = FILE_NONE
    private var applicationSelected = false

    override fun processCommandApdu(commandApdu: ByteArray, extras: Bundle?): ByteArray {
        if (commandApdu.size < 4) return SW_WRONG_LENGTH
        val cla = commandApdu[0].toInt() and 0xFF
        val ins = commandApdu[1].toInt() and 0xFF
        val p1 = commandApdu[2].toInt() and 0xFF
        val p2 = commandApdu[3].toInt() and 0xFF
        if (cla != 0x00) return SW_CLA_NOT_SUPPORTED

        return when (ins) {
            INS_SELECT -> {
                val lc = if (commandApdu.size >= 5) commandApdu[4].toInt() and 0xFF else 0
                if (commandApdu.size < 5 + lc) return SW_WRONG_LENGTH
                val data = commandApdu.copyOfRange(5, 5 + lc)
                if (p1 == 0x04 && data.contentEquals(NDEF_APPLICATION_AID)) {
                    applicationSelected = true
                    selectedFile = FILE_NONE
                    SW_OK
                } else if (applicationSelected && p1 == 0x00 && data.size == 2) {
                    selectedFile = ((data[0].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
                    if (selectedFile == FILE_CC || selectedFile == FILE_NDEF) SW_OK else SW_FILE_NOT_FOUND
                } else SW_FILE_NOT_FOUND
            }
            INS_READ_BINARY -> {
                if (commandApdu.size < 5) return SW_WRONG_LENGTH
                if (!applicationSelected || selectedFile == FILE_NONE) return SW_CONDITIONS_NOT_SATISFIED
                val offset = (p1 shl 8) or p2
                val data = if (selectedFile == FILE_CC) CC_FILE else ndefFile()
                if (offset > data.size) return SW_WRONG_OFFSET
                val requested = if (commandApdu.size >= 5) commandApdu[4].toInt() and 0xFF else 0
                val length = (if (requested == 0) 256 else requested).coerceAtMost(data.size - offset)
                data.copyOfRange(offset, offset + length) + SW_OK
            }
            else -> SW_INS_NOT_SUPPORTED
        }
    }

    override fun onDeactivated(reason: Int) {
        selectedFile = FILE_NONE
        applicationSelected = false
    }

    private fun ndefFile(): ByteArray {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        if (expiresAt == 0L || System.currentTimeMillis() > expiresAt) {
            prefs.edit().remove(KEY_VCARD).remove(KEY_EXPIRES_AT).apply()
            return byteArrayOf(0, 0)
        }
        val vcard = prefs.getString(KEY_VCARD, null) ?: return byteArrayOf(0, 0)
        val ndef = android.nfc.NdefMessage(
            arrayOf(android.nfc.NdefRecord.createMime("text/vcard", vcard.toByteArray(Charsets.UTF_8)))
        ).toByteArray()
        val size = ndef.size.coerceAtMost(0xFFFF)
        return byteArrayOf((size shr 8).toByte(), size.toByte()) + ndef.copyOf(size)
    }

    companion object {
        const val PREFS = "pitchflow_nfc_hce"
        const val KEY_VCARD = "active_vcard"
        const val KEY_EXPIRES_AT = "active_vcard_expires_at"
        private const val FILE_NONE = -1
        private const val FILE_CC = 0xE103
        private const val FILE_NDEF = 0xE104
        private const val INS_SELECT = 0xA4
        private const val INS_READ_BINARY = 0xB0
        private val NDEF_APPLICATION_AID = byteArrayOf(0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01)
        private val CC_FILE = byteArrayOf(
            0x00, 0x0F, 0x20, 0x00, 0x3B, 0x00, 0x34, 0x04, 0x06,
            0xE1.toByte(), 0x04, 0xFF.toByte(), 0xFF.toByte(), 0x00, 0xFF.toByte()
        )
        private val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
        private val SW_WRONG_LENGTH = byteArrayOf(0x67, 0x00)
        private val SW_WRONG_OFFSET = byteArrayOf(0x6B, 0x00)
        private val SW_FILE_NOT_FOUND = byteArrayOf(0x6A, 0x82.toByte())
        private val SW_INS_NOT_SUPPORTED = byteArrayOf(0x6D, 0x00)
        private val SW_CLA_NOT_SUPPORTED = byteArrayOf(0x6E, 0x00)
        private val SW_CONDITIONS_NOT_SATISFIED = byteArrayOf(0x69, 0x85.toByte())
    }
}
