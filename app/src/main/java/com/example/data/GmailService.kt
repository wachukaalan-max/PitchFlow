package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

object GmailService {
    private const val GMAIL_BASE = "https://gmail.googleapis.com/gmail/v1/users/me"
    const val GMAIL_SCOPES = "https://www.googleapis.com/auth/gmail.readonly https://www.googleapis.com/auth/gmail.send https://www.googleapis.com/auth/gmail.modify"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    data class PkcePair(val verifier: String, val challenge: String)

    fun generatePkce(): PkcePair {
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val verifier = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(StandardCharsets.US_ASCII))
        val challenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return PkcePair(verifier, challenge)
    }

    fun buildOAuthUrl(clientId: String, redirectUri: String, codeChallenge: String): String {
        val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
        return "https://accounts.google.com/o/oauth2/v2/auth" +
            "?client_id=${enc(clientId)}" +
            "&redirect_uri=${enc(redirectUri)}" +
            "&response_type=code" +
            "&scope=${enc(GMAIL_SCOPES)}" +
            "&access_type=offline" +
            "&prompt=consent" +
            "&code_challenge=${enc(codeChallenge)}" +
            "&code_challenge_method=S256"
    }

    suspend fun fetchProfileEmail(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$GMAIL_BASE/profile")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                check(resp.isSuccessful) { parseGoogleApiError(resp.code, body) }
                JSONObject(body).optString("emailAddress").ifBlank { error("No Gmail address returned") }
            }
        }
    }

    suspend fun fetchRecentMessages(
        accessToken: String,
        investors: List<Investor>,
        maxResults: Int = 25
    ): Result<List<GmailMessageRecord>> = withContext(Dispatchers.IO) {
        runCatching {
            val listReq = Request.Builder()
                .url("$GMAIL_BASE/messages?maxResults=$maxResults&includeSpamTrash=false")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            val messageIds = client.newCall(listReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                check(resp.isSuccessful) { parseGoogleApiError(resp.code, body) }
                val arr = JSONObject(body).optJSONArray("messages") ?: return@use emptyList<String>()
                (0 until arr.length()).map { arr.getJSONObject(it).optString("id") }.filter { it.isNotBlank() }
            }

            val byEmail = investors.filter { it.email.isNotBlank() }
                .associateBy { it.email.trim().lowercase() }
            val byDomain = investors.mapNotNull { inv ->
                val domain = inv.email.substringAfter("@", "").trim().lowercase()
                    .takeIf { it.isNotBlank() && it !in COMMON_DOMAINS }
                if (domain != null) domain to inv else null
            }.toMap()

            val records = mutableListOf<GmailMessageRecord>()
            for (msgId in messageIds.take(maxResults)) {
                val detailReq = Request.Builder()
                    .url("$GMAIL_BASE/messages/$msgId?format=full")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                runCatching {
                    client.newCall(detailReq).execute().use { resp ->
                        if (!resp.isSuccessful) return@use
                        val obj = JSONObject(resp.body?.string().orEmpty())
                        val threadId = obj.optString("threadId")
                        val snippet = obj.optString("snippet")
                        val internalDate = obj.optString("internalDate").toLongOrNull() ?: System.currentTimeMillis()
                        val labelIds = obj.optJSONArray("labelIds")
                        val labels = buildSet {
                            if (labelIds != null) {
                                for (i in 0 until labelIds.length()) add(labelIds.optString(i))
                            }
                        }
                        val payload = obj.optJSONObject("payload")
                        val headers = payload?.optJSONArray("headers")
                        var fromRaw = ""
                        var toRaw = ""
                        var subject = "(No subject)"
                        if (headers != null) {
                            for (i in 0 until headers.length()) {
                                val h = headers.getJSONObject(i)
                                when (h.optString("name").lowercase()) {
                                    "from" -> fromRaw = h.optString("value")
                                    "to" -> toRaw = h.optString("value")
                                    "subject" -> subject = h.optString("value").ifBlank { "(No subject)" }
                                }
                            }
                        }
                        val (fromName, fromEmail) = splitAddress(fromRaw)
                        val (_, toEmail) = splitAddress(toRaw)
                        val direction = if ("SENT" in labels) "OUTBOUND" else "INBOUND"
                        val partnerEmail = if (direction == "OUTBOUND") toEmail else fromEmail
                        val matchedInv = byEmail[partnerEmail.lowercase()]
                            ?: byDomain[partnerEmail.substringAfter("@", "").lowercase()]
                        val bodyPreview = extractPlainBody(payload).ifBlank { snippet }.take(4000)

                        records += GmailMessageRecord(
                            id = msgId,
                            gmailMessageId = msgId,
                            gmailThreadId = threadId,
                            fromEmail = fromEmail,
                            fromName = fromName.ifBlank { fromEmail.substringBefore("@") },
                            toEmail = toEmail,
                            subject = subject,
                            snippet = snippet,
                            bodyPreview = bodyPreview,
                            direction = direction,
                            matchedInvestorId = matchedInv?.id.orEmpty(),
                            matchedInvestorName = matchedInv?.let { it.contactName.ifBlank { it.firmName } }.orEmpty(),
                            unread = "UNREAD" in labels,
                            receivedAtMs = internalDate,
                            sentimentTag = classifySentiment(subject, snippet)
                        )
                    }
                }
            }
            records.sortedByDescending { it.receivedAtMs }
        }
    }

    suspend fun sendEmail(
        accessToken: String,
        toEmail: String,
        subject: String,
        body: String,
        threadId: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = buildString {
                append("To: $toEmail\r\n")
                append("Subject: $subject\r\n")
                append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
                append("\r\n")
                append(body)
            }
            val encoded = Base64.encodeToString(
                mime.toByteArray(StandardCharsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val payload = JSONObject().apply {
                put("raw", encoded)
                if (threadId.isNotBlank()) put("threadId", threadId)
            }
            val req = Request.Builder()
                .url("$GMAIL_BASE/messages/send")
                .addHeader("Authorization", "Bearer $accessToken")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                check(resp.isSuccessful) { parseGoogleApiError(resp.code, respBody) }
                JSONObject(respBody).optString("id")
            }
        }
    }

    private val COMMON_DOMAINS = setOf("gmail.com", "yahoo.com", "outlook.com", "hotmail.com", "icloud.com", "proton.me")

    private fun splitAddress(raw: String): Pair<String, String> {
        val emailRegex = Regex("<([^>]+)>")
        val match = emailRegex.find(raw)
        return if (match != null) {
            val name = raw.substringBefore("<").trim().trim('"')
            name to match.groupValues[1].trim()
        } else {
            val clean = raw.trim()
            "" to clean
        }
    }

    private fun extractPlainBody(payload: JSONObject?): String {
        if (payload == null) return ""
        val mimeType = payload.optString("mimeType")
        val bodyData = payload.optJSONObject("body")?.optString("data").orEmpty()
        if (mimeType == "text/plain" && bodyData.isNotBlank()) {
            return decodeBase64Url(bodyData)
        }
        val parts = payload.optJSONArray("parts")
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val res = extractPlainBody(parts.getJSONObject(i))
                if (res.isNotBlank()) return res
            }
        }
        return if (bodyData.isNotBlank()) decodeBase64Url(bodyData) else ""
    }

    private fun decodeBase64Url(encoded: String): String {
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            String(bytes, StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    fun classifySentiment(subject: String, snippet: String): String {
        val text = "$subject $snippet".lowercase()
        return when {
            listOf("out of office", "ooo", "vacation", "auto-reply", "away until").any { it in text } -> "OOO"
            listOf("not a fit", "passing", "we'll pass", "decline", "unfortunately", "too early for us").any { it in text } -> "PASS"
            listOf("love to chat", "interested", "let's meet", "intro call", "calendar", "send the deck", "schedule", "sounds great", "excited").any { it in text } -> "POSITIVE"
            listOf("?", "question", "can you share", "metrics", "arr", "valuation", "cap table", "data room").any { it in text } -> "QUESTION"
            else -> "NEUTRAL"
        }
    }

    private fun parseGoogleApiError(code: Int, body: String): String {
        val msg = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        return when (code) {
            401 -> "Gmail token expired or unauthorized. Reconnect Gmail OAuth."
            403 -> if (msg.isNotBlank()) "Gmail access denied: $msg" else "Gmail API permission required."
            else -> msg.ifBlank { "Gmail sync failed (HTTP $code)" }
        }
    }
}
