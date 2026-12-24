package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiRepository {

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private val investorMatchSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "matches" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "firmName" to Schema.string(description = "Venture firm or angel group name"),
                            "contactName" to Schema.string(description = "Relevant partner or angel investor name"),
                            "role" to Schema.string(description = "Partner title or role"),
                            "emailHint" to Schema.string(description = "Publicly listed firm contact email or empty string if unknown"),
                            "websiteUrl" to Schema.string(description = "Firm website URL"),
                            "industryFocus" to Schema.string(description = "Primary industry focus areas"),
                            "pastInvestments" to Schema.string(description = "Notable relevant past investments comma-separated"),
                            "checkSizeRange" to Schema.string(description = "Typical check size range e.g. $250K–$1M"),
                            "geography" to Schema.string(description = "Investment geography focus"),
                            "stageFocus" to Schema.string(description = "Stage focus e.g. Pre-Seed, Seed"),
                            "fitScore" to Schema.integer(description = "Overall match score 0-100"),
                            "thesisScore" to Schema.integer(description = "Thesis & industry alignment score 0-100"),
                            "stageScore" to Schema.integer(description = "Stage alignment score 0-100"),
                            "checkSizeScore" to Schema.integer(description = "Check-size alignment score 0-100"),
                            "geographyScore" to Schema.integer(description = "Geography alignment score 0-100"),
                            "rationale" to Schema.string(description = "Concise explanation referencing past investments and why this investor matches")
                        )
                    ),
                    description = "Ranked list of matching investors sorted from highest to lowest fitScore"
                )
            )
        )
    }

    private fun matchConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = investorMatchSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryMatchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = matchConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are PitchFlow's AI investor matching engine for solo founders. " +
                        "Return real, well-known venture firms, micro-VCs, or active angel funds matching the startup's thesis, industry focus, past investments, stage, check size, and geography. " +
                        "Score honestly based on real alignment. Never invent personal private emails; if unsure leave emailHint empty."
                )
            }
        )
    }

    private val fallbackMatchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = matchConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are PitchFlow's AI investor matching engine for solo founders. " +
                        "Return real, well-known venture firms, micro-VCs, or active angel funds matching the startup's thesis, industry focus, past investments, stage, check size, and geography. " +
                        "Score honestly based on real alignment. Never invent personal private emails; if unsure leave emailHint empty."
                )
            }
        )
    }

    private fun textModel(modelName: String, level: ThinkingLevel, systemPrompt: String) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private val primaryTextModel by lazy {
        textModel(
            "gemini-4-hydrogen",
            ThinkingLevel.LOW,
            "You are PitchFlow AI, a sharp, encouraging fundraising strategist helping a solo founder raise capital efficiently. Be concrete, concise, and practical."
        )
    }

    private val fallbackTextModel by lazy {
        textModel(
            "gemini-3.5-flash-lite",
            ThinkingLevel.MINIMAL,
            "You are PitchFlow AI, a sharp, encouraging fundraising strategist helping a solo founder raise capital efficiently. Be concrete, concise, and practical."
        )
    }

    suspend fun searchAndRankInvestors(
        startupName: String,
        industry: String,
        roundStage: String,
        targetRaise: String,
        geography: String,
        traction: String,
        thesis: String,
        existingFirmNames: Set<String>
    ): List<AiInvestorMatch> {
        val prompt = buildString {
            appendLine("Find and rank 8 real venture capital firms or active institutional micro-VCs that best match this startup:")
            appendLine("- Startup: $startupName")
            appendLine("- Industry focus: $industry")
            appendLine("- Stage / round: $roundStage")
            appendLine("- Target raise / check fit: $targetRaise")
            appendLine("- Geography: $geography")
            if (traction.isNotBlank()) appendLine("- Traction: $traction")
            if (thesis.isNotBlank()) appendLine("- Thesis & product: $thesis")
            appendLine("Sort descending by fitScore. Cite relevant real past investments in pastInvestments.")
        }

        val jsonText = runWithFallback(primaryMatchModel, fallbackMatchModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonText.isBlank()) throw IllegalStateException("AI matcher returned an empty response.")

        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("matches")
        val normalizedExisting = existingFirmNames.map { it.trim().lowercase() }.toSet()
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val firm = obj.optString("firmName").trim()
            AiInvestorMatch(
                firmName = firm,
                contactName = obj.optString("contactName").trim(),
                role = obj.optString("role").trim(),
                emailHint = obj.optString("emailHint").trim(),
                websiteUrl = obj.optString("websiteUrl").trim(),
                industryFocus = obj.optString("industryFocus").trim(),
                pastInvestments = obj.optString("pastInvestments").trim(),
                checkSizeRange = obj.optString("checkSizeRange").trim(),
                geography = obj.optString("geography").trim(),
                stageFocus = obj.optString("stageFocus").trim(),
                fitScore = obj.optInt("fitScore", 70).coerceIn(0, 100),
                thesisScore = obj.optInt("thesisScore", 70).coerceIn(0, 100),
                stageScore = obj.optInt("stageScore", 70).coerceIn(0, 100),
                checkSizeScore = obj.optInt("checkSizeScore", 70).coerceIn(0, 100),
                geographyScore = obj.optInt("geographyScore", 70).coerceIn(0, 100),
                rationale = obj.optString("rationale").trim(),
                alreadyTracked = firm.lowercase() in normalizedExisting
            )
        }.sortedByDescending { it.fitScore }
    }

    suspend fun draftColdEmailTemplate(
        project: Project,
        tone: String = "crisp and warm"
    ): Pair<String, String> {
        val prompt = """
            Draft a high-converting cold investor outreach email template for a solo founder.
            Project: ${project.name} (${project.roundType}, raising ${AnalyticsEngine.formatCompactMoney(project.targetRaise, project.currency)})
            Industry: ${project.industryFocus}
            Thesis: ${project.thesisSummary}
            Traction: ${project.tractionSummary}
            Tone: $tone
            Use these merge tags where helpful: {{first_name}}, {{firm}}, {{project_name}}, {{thesis_hook}}.
            Return EXACTLY in this format:
            SUBJECT: <one crisp subject line>
            BODY:
            <email body under 120 words, no opt-out line since app appends it>
        """.trimIndent()
        val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            buf.toString()
        }
        val subjectLine = text.lineSequence().firstOrNull { it.startsWith("SUBJECT:", ignoreCase = true) }
            ?.substringAfter(":")?.trim().orEmpty().ifEmpty { "${project.name} — ${project.roundType} intro" }
        val bodyText = text.substringAfter("BODY:", missingDelimiterValue = text).trim()
        return subjectLine to bodyText
    }

    suspend fun generateMemoAndBrief(prompt: String): String {
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            buf.toString().trim()
        }.also {
            if (it.isBlank()) throw IllegalStateException("AI returned an empty response.")
        }
    }

    suspend fun sendChatMessageStreaming(
        historyMessages: List<AdvisorMessage>,
        userMessage: String,
        project: Project,
        mode: AdvisorMode,
        onChunk: (String) -> Unit
    ): String {
        val rolePrompt = if (mode == AdvisorMode.COACH) {
            "You are a tough yet supportive VC partner running a live pitch coaching session for '${project.name}' (${project.roundType}, ${project.industryFocus}). Ask one crisp partner-level follow-up question and give 1-2 lines of direct pitch feedback."
        } else {
            "You are a senior fundraising diligence advisor helping a solo founder raise ${AnalyticsEngine.formatCompactMoney(project.targetRaise, project.currency)} for '${project.name}' (${project.industryFocus}). Thesis: ${project.thesisSummary}. Traction: ${project.tractionSummary}. Help sharpen memo arguments, valuation framing, and tough investor objections."
        }
        val chatPrimary = textModel("gemini-4-hydrogen", ThinkingLevel.LOW, rolePrompt)
        val chatFallback = textModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, rolePrompt)

        val history = historyMessages.takeLast(12).map { msg ->
            content(if (msg.role == AdvisorRole.USER.name) "user" else "model") { text(msg.content) }
        }
        return runWithFallback(chatPrimary, chatFallback) { model ->
            val chat = model.startChat(history = history)
            val buf = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onChunk(buf.toString())
                }
            }
            buf.toString().trim()
        }.also {
            if (it.isBlank()) throw IllegalStateException("Model returned an empty reply.")
        }
    }

    suspend fun generateDailyBriefingScript(
        projectName: String,
        analytics: DashboardAnalytics
    ): String {
        val prompt = """
            Write a crisp, natural 60-second spoken morning fundraising briefing for a solo founder.
            Project scope: $projectName
            Total committed & wired: ${AnalyticsEngine.formatCompactMoney(analytics.totalRaised)} of ${AnalyticsEngine.formatCompactMoney(analytics.totalTargetRaise)} target (soft-circled: ${AnalyticsEngine.formatCompactMoney(analytics.softCircled)})
            Bulk email metrics: ${analytics.sentCount} sent, Open rate ${analytics.openRate.formattedPercent} (${analytics.openRate.fractionLabel}), CTR ${analytics.clickRate.formattedPercent}, Reply rate ${analytics.replyRate.formattedPercent}
            Stalled deals needing follow-up: ${analytics.stalledInvestors.size}
            Overdue tasks: ${analytics.overdueTasks.size}
            Upcoming calls: ${analytics.upcomingMeetings.size}
            Keep it conversational, direct, and end with the top 1 recommended move for today. Plain text only.
        """.trimIndent()
        return generateMemoAndBrief(prompt)
    }
}
