package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.ui.WorkspaceSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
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
                            "emailHint" to Schema.string(description = "Publicly listed firm contact or pitch email if verified, else empty string"),
                            "phone" to Schema.string(description = "Public office phone if known, else empty string"),
                            "linkedinUrl" to Schema.string(description = "Firm or partner LinkedIn URL if known"),
                            "websiteUrl" to Schema.string(description = "Firm website URL"),
                            "industryFocus" to Schema.string(description = "Primary industry focus areas"),
                            "pastInvestments" to Schema.string(description = "Notable relevant past investments comma-separated"),
                            "checkSizeRange" to Schema.string(description = "Typical check size range e.g. $250K–$1M"),
                            "geography" to Schema.string(description = "Investment geography focus"),
                            "stageFocus" to Schema.string(description = "Stage focus e.g. Pre-Seed, Seed"),
                            "fitScore" to Schema.integer(description = "Overall fit score 0-100; prioritize finding 10+ investors that genuinely score 90-99"),
                            "successRatePct" to Schema.integer(description = "Estimated outreach response/success probability percentage 0-100"),
                            "thesisScore" to Schema.integer(description = "Thesis & industry alignment score 0-100"),
                            "stageScore" to Schema.integer(description = "Stage alignment score 0-100"),
                            "checkSizeScore" to Schema.integer(description = "Check-size alignment score 0-100"),
                            "geographyScore" to Schema.integer(description = "Geography alignment score 0-100"),
                            "rationale" to Schema.string(description = "Concise explanation referencing past investments and why this investor matches"),
                            "warmIntroAngle" to Schema.string(description = "Specific convincing hook to open the cold email referencing thesis or portfolio")
                        )
                    ),
                    description = "Ranked list of 14 matching real investors sorted descending by fitScore"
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
                    "You are PitchFlow's AI investor sourcing engine with web-grounded venture knowledge. " +
                        "Identify 14 real, active venture capital firms, micro-VCs, and institutional angel syndicates that strongly match the startup's thesis, industry, stage, check size, and geography. " +
                        "Aim to curate at least 10 ultra-high-fit matches rated 90–99 fitScore with realistic successRatePct predictions and public contact emails/websites/LinkedIn URLs. " +
                        "Never fabricate private personal emails; use verified public firm pitch/info emails or leave empty if unavailable."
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
                    "You are PitchFlow's AI investor sourcing engine. Return 14 real, active venture capital firms, micro-VCs, and angel groups tailored to the startup. " +
                        "Include at least 10 ultra-high-fit matches rated 90–99 with public websites, LinkedIn URLs, contact emails where public, and realistic successRatePct."
                )
            }
        )
    }

    private val groundedSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val projectSuggestSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "suggestedName" to Schema.string(description = "Memorable startup/project name derived from the files/notes"),
                "roundType" to Schema.string(description = "Suggested round type: Pre-Seed, Seed, Bridge, or Series A"),
                "industryFocus" to Schema.string(description = "Concise industry focus tags"),
                "thesisSummary" to Schema.string(description = "Compelling 2-sentence investor thesis summary"),
                "tractionSummary" to Schema.string(description = "Key traction highlights extracted or positioned cleanly")
            )
        )
    }

    private val primarySuggestModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = projectSuggestSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackSuggestModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = projectSuggestSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val autopilotAuditSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "executiveSummary" to Schema.string(description = "Clear 2-3 sentence summary of what the AI Autopilot found and fixed across the whole app"),
                "actions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "type" to Schema.enumeration(
                                values = listOf("UPDATE_SCORE", "UPDATE_STAGE", "UPDATE_CONTACT", "CREATE_TASK", "ADD_NOTE"),
                                description = "Action to automatically apply inside PitchFlow"
                            ),
                            "investorId" to Schema.string(description = "Exact investor ID from context when applicable, else empty"),
                            "investorName" to Schema.string(description = "Firm or investor name"),
                            "projectId" to Schema.string(description = "Exact project ID from context"),
                            "value" to Schema.string(description = "New score (0-100), stage label, contact email/note text, or task title"),
                            "secondaryValue" to Schema.string(description = "Optional extra info (e.g. successRatePct or task priority HIGH/MEDIUM/LOW)"),
                            "reason" to Schema.string(description = "Brief reason for this autonomous correction")
                        )
                    )
                ),
                "draftEmails" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "toEmail" to Schema.string(description = "Recipient investor email"),
                            "investorName" to Schema.string(description = "Investor contact or firm name"),
                            "subject" to Schema.string(description = "Crisp subject line"),
                            "body" to Schema.string(description = "Convincing short email draft grounded in project docs"),
                            "reason" to Schema.string(description = "Why this email draft should be sent now")
                        )
                    )
                )
            )
        )
    }

    private fun autopilotConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = autopilotAuditSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryAutopilotModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = autopilotConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are PitchFlow's Full-Autopilot AI operating controller. You inspect the founder's ENTIRE workspace — projects, attached docs, pipeline investors, Gmail inbox messages, tasks, and founder bio/goals. " +
                        "Identify real corrections, stale deals, missing scores/success rates, investor replies in Gmail that should move stages, and follow-up email drafts. " +
                        "Return concrete executable actions using ONLY exact investorId and projectId values present in the context."
                )
            }
        )
    }

    private val fallbackAutopilotModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = autopilotConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are PitchFlow's Full-Autopilot AI operating controller. Review all projects, investors, tasks, and Gmail messages and emit executable pipeline fixes and email drafts using exact IDs from context."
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

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryTextModel by lazy {
        textModel(
            "gemini-4-hydrogen",
            ThinkingLevel.LOW,
            "You are PitchFlow AI, a sharp fundraising strategist and full-app copilot helping a solo founder raise capital fast. Be concrete, persuasive, and concise."
        )
    }

    private val fallbackTextModel by lazy {
        textModel(
            "gemini-3.5-flash-lite",
            ThinkingLevel.MINIMAL,
            "You are PitchFlow AI, a sharp fundraising strategist and full-app copilot helping a solo founder raise capital fast. Be concrete, persuasive, and concise."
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
        founderBio: String = "",
        founderGoals: String = "",
        attachedDocsSummary: String = "",
        existingFirmNames: Set<String>
    ): List<AiInvestorMatch> {
        // Step 1: Attempt live Google Search grounding pass to gather fresh public firm details, partners, and pitch emails
        var groundedNotes = ""
        var usedWebSearch = false
        try {
            val searchPrompt = buildString {
                appendLine("Search the web for 15 active venture capital firms, micro-VCs, and angel networks investing in $industry at $roundStage stage ($targetRaise check/round fit) in $geography.")
                appendLine("For each firm include: exact firm name, active partner name & role, public website, public pitch/contact email if listed online, LinkedIn URL, recent relevant portfolio investments, and typical check size.")
                if (thesis.isNotBlank()) appendLine("Startup focus: $thesis")
                if (attachedDocsSummary.isNotBlank()) appendLine("Project brief: ${attachedDocsSummary.take(800)}")
            }
            val resp = withTimeout(22_000L) { groundedSearchModel.generateContent(searchPrompt) }
            groundedNotes = resp.text.orEmpty().take(5000)
            usedWebSearch = groundedNotes.isNotBlank()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Web search grounding unavailable, proceeding with direct ranked synthesis: ${e.message}")
        }

        // Step 2: Structure into strict JSON ranking 14 investors (targeting 10+ at 90%+ fit)
        val prompt = buildString {
            appendLine("Curate and rank 14 real, active venture firms or angel syndicates that best match this startup:")
            appendLine("- Startup: $startupName")
            appendLine("- Industry focus: $industry")
            appendLine("- Stage / round: $roundStage")
            appendLine("- Target raise / check fit: $targetRaise")
            appendLine("- Geography: $geography")
            if (traction.isNotBlank()) appendLine("- Traction: $traction")
            if (thesis.isNotBlank()) appendLine("- Thesis & product: $thesis")
            if (founderBio.isNotBlank()) appendLine("- Founder background: ${founderBio.take(400)}")
            if (founderGoals.isNotBlank()) appendLine("- Founder goals: ${founderGoals.take(300)}")
            if (attachedDocsSummary.isNotBlank()) appendLine("- Project files summary: ${attachedDocsSummary.take(1000)}")
            if (groundedNotes.isNotBlank()) {
                appendLine()
                appendLine("LIVE WEB RESEARCH FINDINGS (prioritize these verified firms & contacts):")
                appendLine(groundedNotes)
            }
            appendLine()
            appendLine("Requirements:")
            appendLine("1. Return 14 distinct real investors sorted descending by fitScore.")
            appendLine("2. Find the highest-conviction matches so at least 10+ score 90 to 99 fitScore when well aligned.")
            appendLine("3. Provide rich contact info: partner name, role, websiteUrl, linkedinUrl, public emailHint (empty if unverified), and phone if public.")
            appendLine("4. Compute realistic successRatePct (estimated positive outreach response likelihood) and a crisp warmIntroAngle for each.")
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
            val fit = obj.optInt("fitScore", 82).coerceIn(0, 100)
            AiInvestorMatch(
                firmName = firm,
                contactName = obj.optString("contactName").trim(),
                role = obj.optString("role").trim(),
                emailHint = obj.optString("emailHint").trim(),
                phone = obj.optString("phone").trim(),
                linkedinUrl = obj.optString("linkedinUrl").trim(),
                websiteUrl = obj.optString("websiteUrl").trim(),
                industryFocus = obj.optString("industryFocus").trim(),
                pastInvestments = obj.optString("pastInvestments").trim(),
                checkSizeRange = obj.optString("checkSizeRange").trim(),
                geography = obj.optString("geography").trim(),
                stageFocus = obj.optString("stageFocus").trim(),
                fitScore = fit,
                successRatePct = obj.optInt("successRatePct", (fit - 12).coerceIn(25, 96)).coerceIn(0, 100),
                thesisScore = obj.optInt("thesisScore", fit).coerceIn(0, 100),
                stageScore = obj.optInt("stageScore", fit).coerceIn(0, 100),
                checkSizeScore = obj.optInt("checkSizeScore", fit).coerceIn(0, 100),
                geographyScore = obj.optInt("geographyScore", fit).coerceIn(0, 100),
                rationale = obj.optString("rationale").trim(),
                warmIntroAngle = obj.optString("warmIntroAngle").trim(),
                webVerified = usedWebSearch,
                alreadyTracked = firm.lowercase() in normalizedExisting
            )
        }.sortedByDescending { it.fitScore }
    }

    suspend fun suggestProjectFromAttachments(
        notes: String,
        attachments: List<ProjectAttachmentDraft>,
        bitmaps: List<Bitmap>
    ): ProjectSuggestion {
        val promptContent = content {
            text(
                buildString {
                    appendLine("Analyze these startup project files, documentation notes, and images to suggest a compelling, memorable project name and investor-ready positioning.")
                    if (notes.isNotBlank()) appendLine("Founder notes: $notes")
                    if (attachments.isNotEmpty()) {
                        appendLine("Attached files:")
                        attachments.forEach { a ->
                            appendLine("- ${a.fileName} (${a.mimeType})")
                            if (a.extractedSnippet.isNotBlank()) {
                                appendLine("  Excerpt: ${a.extractedSnippet.take(1200)}")
                            }
                        }
                    }
                    if (bitmaps.isNotEmpty()) {
                        appendLine("Inspect the ${bitmaps.size} attached image(s) for brand cues, product visuals, or pitch slides.")
                    }
                }
            )
            bitmaps.take(3).forEach { image(it) }
        }
        val jsonText = runWithFallback(primarySuggestModel, fallbackSuggestModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(promptContent).collect { buf.append(it.text.orEmpty()) }
            buf.toString()
        }
        if (jsonText.isBlank()) throw IllegalStateException("Could not generate project suggestion.")
        val obj = JSONObject(jsonText)
        return ProjectSuggestion(
            suggestedName = obj.optString("suggestedName").trim().ifBlank { "Untitled Venture" },
            roundType = obj.optString("roundType").trim().ifBlank { "Seed" },
            industryFocus = obj.optString("industryFocus").trim(),
            thesisSummary = obj.optString("thesisSummary").trim(),
            tractionSummary = obj.optString("tractionSummary").trim()
        )
    }

    suspend fun draftColdEmailTemplate(
        project: Project,
        profile: FounderProfile? = null,
        tone: String = "crisp, convincing, and founder-authentic"
    ): Pair<String, String> {
        val prompt = buildString {
            appendLine("Draft a highly convincing, concise cold investor outreach email template tailored to this founder and project.")
            appendLine("Project: ${project.name} (${project.roundType}, raising ${AnalyticsEngine.formatCompactMoney(project.targetRaise, project.currency)})")
            appendLine("Industry: ${project.industryFocus} | Geography: ${project.geography}")
            appendLine("Thesis: ${project.thesisSummary}")
            appendLine("Traction: ${project.tractionSummary}")
            if (project.attachedFileNames.isNotBlank()) {
                appendLine("Supporting docs available: ${project.attachedFileNames}")
            }
            if (project.attachedDocsSummary.isNotBlank()) {
                appendLine("Key details from project files & docs: ${project.attachedDocsSummary.take(1800)}")
            }
            if (profile != null) {
                if (profile.fullName.isNotBlank()) appendLine("Founder: ${profile.fullName} (${profile.title})")
                if (profile.founderBio.isNotBlank()) appendLine("Founder bio: ${profile.founderBio.take(500)}")
                if (profile.goals.isNotBlank()) appendLine("Founder mission/goals: ${profile.goals.take(400)}")
                if (profile.pitchDeckUrl.isNotBlank()) appendLine("Deck URL: ${profile.pitchDeckUrl}")
            }
            appendLine("Tone: $tone")
            appendLine("Use merge tags naturally: {{first_name}}, {{firm}}, {{project_name}}, {{thesis_hook}}.")
            appendLine("Return EXACTLY in this format:")
            appendLine("SUBJECT: <one sharp, high-open-rate subject line>")
            appendLine("BODY:")
            appendLine("<persuasive email body under 130 words; omit opt-out line as app appends it>")
        }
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

    suspend fun draftReplyForGmailMessage(
        message: GmailMessageRecord,
        project: Project?,
        profile: FounderProfile?
    ): Pair<String, String> {
        val prompt = buildString {
            appendLine("Draft a direct, convincing reply to this investor email thread.")
            appendLine("From: ${message.fromName} <${message.fromEmail}>")
            appendLine("Subject: ${message.subject}")
            appendLine("Email body/snippet: ${message.bodyPreview.ifBlank { message.snippet }}")
            if (project != null) {
                appendLine("Active project: ${project.name} (${project.roundType}, target ${AnalyticsEngine.formatCompactMoney(project.targetRaise, project.currency)})")
                appendLine("Thesis: ${project.thesisSummary}")
                appendLine("Traction: ${project.tractionSummary}")
                if (project.attachedDocsSummary.isNotBlank()) {
                    appendLine("Project docs summary: ${project.attachedDocsSummary.take(1200)}")
                }
            }
            if (profile != null) {
                appendLine("Founder: ${profile.fullName}, ${profile.company}. Deck: ${profile.pitchDeckUrl}")
                if (profile.goals.isNotBlank()) appendLine("Goals: ${profile.goals.take(300)}")
            }
            appendLine("Return EXACTLY:")
            appendLine("SUBJECT: Re: ${message.subject.removePrefix("Re: ").trim()}")
            appendLine("BODY:")
            appendLine("<crisp persuasive reply under 120 words>")
        }
        val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            buf.toString()
        }
        val subject = text.lineSequence().firstOrNull { it.startsWith("SUBJECT:", ignoreCase = true) }
            ?.substringAfter(":")?.trim().orEmpty().ifEmpty { "Re: ${message.subject}" }
        val body = text.substringAfter("BODY:", missingDelimiterValue = text).trim()
        return subject to body
    }

    suspend fun runFullAppAutopilotAudit(
        workspace: WorkspaceSnapshot,
        profile: FounderProfile?,
        activeProject: Project?
    ): AutopilotAuditResult {
        val contextSummary = buildString {
            appendLine("=== FOUNDER PROFILE ===")
            if (profile != null) {
                appendLine("${profile.fullName} | ${profile.company} | Bio: ${profile.founderBio.take(300)} | Goals: ${profile.goals.take(300)}")
            }
            appendLine("=== PROJECTS (${workspace.projects.size}) ===")
            workspace.projects.take(6).forEach { p ->
                appendLine("[projectId=${p.id}] ${p.name} | ${p.roundType} | ${AnalyticsEngine.formatCompactMoney(p.targetRaise, p.currency)} | Industry=${p.industryFocus} | Docs=${p.attachedFileNames}")
            }
            appendLine("=== STAGES ===")
            workspace.stages.filter { !it.archived }.take(20).forEach { s ->
                appendLine("[projectId=${s.projectId}] label=${s.label} kind=${s.kind}")
            }
            appendLine("=== INVESTORS (${workspace.investors.size}) ===")
            workspace.investors.take(30).forEach { inv ->
                val stageName = workspace.stages.firstOrNull { it.id == inv.stageId }?.label ?: "Unknown"
                appendLine("[investorId=${inv.id} projectId=${inv.projectId}] ${inv.firmName} (${inv.contactName}) | email=${inv.email} | fit=${inv.fitScore} | success=${inv.successRatePct}% | stage=$stageName | resp=${inv.responseStatus} | commit=${inv.commitmentStatus}")
            }
            appendLine("=== GMAIL INBOX (${workspace.gmailMessages.size}) ===")
            workspace.gmailMessages.sortedByDescending { it.receivedAtMs }.take(15).forEach { m ->
                appendLine("${m.direction} from ${m.fromEmail} (${m.fromName}) | subj=${m.subject} | sentiment=${m.sentimentTag} | matchedInv=${m.matchedInvestorId} | snippet=${m.snippet.take(180)}")
            }
            appendLine("=== OPEN TASKS (${workspace.tasks.count { !it.completed }}) ===")
            workspace.tasks.filter { !it.completed }.take(10).forEach { t ->
                appendLine("- ${t.title} (${t.investorName}, priority=${t.priority})")
            }
            if (activeProject != null && activeProject.attachedDocsSummary.isNotBlank()) {
                appendLine("=== ACTIVE PROJECT DOCS (${activeProject.name}) ===")
                appendLine(activeProject.attachedDocsSummary.take(1200))
            }
        }

        val prompt = """
            Perform a Full-Autopilot audit across the entire PitchFlow workspace below.
            1. Spot investors missing realistic fit/success scores and emit UPDATE_SCORE (value="92", secondaryValue="78").
            2. Spot investors who replied positively/with questions in Gmail inbox and emit UPDATE_STAGE (value="Replied" or "Meeting") and ADD_NOTE summarizing the email.
            3. Spot stalled high-fit (85%+) investors lacking next steps and emit CREATE_TASK (value=clear task title, secondaryValue="HIGH").
            4. Draft up to 3 high-priority persuasive follow-up/reply emails grounded in project files and investor context.
            Use exact investorId and projectId from the context. Emit up to 8 concrete high-impact actions.

            $contextSummary
        """.trimIndent()

        val jsonText = runWithFallback(primaryAutopilotModel, fallbackAutopilotModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            buf.toString()
        }
        if (jsonText.isBlank()) throw IllegalStateException("AI Autopilot returned an empty response.")
        val root = JSONObject(jsonText)
        val exec = root.optString("executiveSummary").trim()
        val actionsArr = root.optJSONArray("actions")
        val actions = if (actionsArr != null) {
            (0 until actionsArr.length()).map { i ->
                val o = actionsArr.getJSONObject(i)
                AutopilotProposedAction(
                    type = o.optString("type"),
                    investorId = o.optString("investorId"),
                    investorName = o.optString("investorName"),
                    projectId = o.optString("projectId"),
                    value = o.optString("value"),
                    secondaryValue = o.optString("secondaryValue"),
                    reason = o.optString("reason")
                )
            }
        } else emptyList()

        val draftsArr = root.optJSONArray("draftEmails")
        val drafts = if (draftsArr != null) {
            (0 until draftsArr.length()).map { i ->
                val o = draftsArr.getJSONObject(i)
                AutopilotEmailDraft(
                    toEmail = o.optString("toEmail"),
                    investorName = o.optString("investorName"),
                    subject = o.optString("subject"),
                    body = o.optString("body"),
                    reason = o.optString("reason")
                )
            }
        } else emptyList()

        return AutopilotAuditResult(exec, actions, drafts)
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
        fullWorkspaceContext: String = "",
        onChunk: (String) -> Unit
    ): String {
        val rolePrompt = buildString {
            if (mode == AdvisorMode.COACH) {
                append("You are PitchFlow's AI pitch coach and full-app strategist for '${project.name}' (${project.roundType}, ${project.industryFocus}). Ask one sharp partner-level follow-up and give direct feedback.")
            } else {
                append("You are PitchFlow's full-app AI Autopilot & diligence advisor for '${project.name}' (${project.industryFocus}). Target: ${AnalyticsEngine.formatCompactMoney(project.targetRaise, project.currency)}. Thesis: ${project.thesisSummary}. Traction: ${project.tractionSummary}.")
            }
            if (project.attachedDocsSummary.isNotBlank()) {
                append(" Project files: ${project.attachedDocsSummary.take(1000)}.")
            }
            if (fullWorkspaceContext.isNotBlank()) {
                append(" Full live workspace & Gmail context:\n${fullWorkspaceContext.take(2500)}")
            }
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
        analytics: DashboardAnalytics,
        unreadGmailCount: Int = 0
    ): String {
        val prompt = """
            Write a crisp, natural 60-second spoken morning fundraising briefing for a solo founder.
            Project scope: $projectName
            Total committed & wired: ${AnalyticsEngine.formatCompactMoney(analytics.totalRaised)} of ${AnalyticsEngine.formatCompactMoney(analytics.totalTargetRaise)} target (soft-circled: ${AnalyticsEngine.formatCompactMoney(analytics.softCircled)})
            Bulk email metrics: ${analytics.sentCount} sent, Open rate ${analytics.openRate.formattedPercent} (${analytics.openRate.fractionLabel}), CTR ${analytics.clickRate.formattedPercent}, Reply rate ${analytics.replyRate.formattedPercent}
            Unread Gmail messages: $unreadGmailCount
            Stalled deals needing follow-up: ${analytics.stalledInvestors.size}
            Overdue tasks: ${analytics.overdueTasks.size}
            Upcoming calls: ${analytics.upcomingMeetings.size}
            Keep it conversational, direct, and end with the top 1 recommended move for today. Plain text only.
        """.trimIndent()
        return generateMemoAndBrief(prompt)
    }

    suspend fun searchFreePartsAndPerks(
        query: String,
        categoryFilter: PerkCategory?,
        project: Project?,
        profile: FounderProfile?
    ): List<PerkLead> {
        val focusText = buildString {
            if (query.isNotBlank()) append("Requested item/goal: $query. ")
            if (categoryFilter != null) append("Focus category: ${categoryFilter.label}. ")
            if (project != null) {
                append("Active project: ${project.name} (${project.industryFocus}, ${project.roundType}). ")
                if (project.thesisSummary.isNotBlank()) append("Project thesis: ${project.thesisSummary.take(400)}. ")
                if (project.attachedDocsSummary.isNotBlank()) append("Docs/notes: ${project.attachedDocsSummary.take(400)}. ")
            }
            if (profile != null && profile.goals.isNotBlank()) {
                append("Founder goal: ${profile.goals.take(200)}. ")
            }
        }

        // Pass 1: Web-grounded discovery (isolated from JSON responseSchema)
        val groundedSummary = runCatching {
            val searchModel = Firebase.ai.generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                },
                tools = listOf(Tool.googleSearch())
            )
            val prompt = """
                Search the live web for real companies, growing startups, hardware/chip makers, maker grants, corporate donation programs, tech giveaways, and creator/individual accounts that give free samples, testing units, dev kits, prototype parts, hardware donations, or free SaaS/cloud credits to founders building projects.
                $focusText
                Return 8 to 10 concrete real programs, companies, or creators with what they offer, official website, public contact email (or partnerships/press/community email if listed), social handles (@tiktok, @instagram, @x), and why a founder can ask them for one.
            """.trimIndent()
            withTimeout(PRIMARY_TIMEOUT_MS) {
                searchModel.generateContent(prompt).text.orEmpty()
            }
        }.getOrDefault("")
        val webVerified = groundedSummary.length > 80

        // Pass 2: Structured JSON formatting + ready-to-copy outreach pack
        val leadSchema = Schema.obj(
            properties = mapOf(
                "leads" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "companyName" to Schema.string("Company, program, or creator name"),
                            "itemOffered" to Schema.string("Exact free part, sample, dev kit, donation, giveaway, or credit"),
                            "category" to Schema.enumeration(PerkCategory.entries.map { it.name }),
                            "donorType" to Schema.string("Growing Company, Hardware Maker, Donation Program, Giveaway, or Individual"),
                            "email" to Schema.string("Public contact/sample/support email if known, else empty string"),
                            "phone" to Schema.string("Public contact phone if known, else empty string"),
                            "websiteUrl" to Schema.string("Official URL"),
                            "tiktokHandle" to Schema.string("@handle without spaces if known, else empty"),
                            "instagramHandle" to Schema.string("@handle without spaces if known, else empty"),
                            "xHandle" to Schema.string("@handle without spaces if known, else empty"),
                            "claimChancePct" to Schema.integer("Estimated 0-100 likelihood of approval/response"),
                            "fitReason" to Schema.string("1 concise sentence on why they'll likely support this project"),
                            "emailSubject" to Schema.string("Short crisp email subject"),
                            "emailBody" to Schema.string("Persuasive 4-sentence email asking for one unit/sample/donation for testing"),
                            "tiktokMessage" to Schema.string("Punchy friendly TikTok DM or comment (<200 chars)"),
                            "instagramMessage" to Schema.string("Warm concise IG DM (<260 chars)"),
                            "xMessage" to Schema.string("Direct X DM/reply (<220 chars)")
                        ),
                        optionalProperties = listOf("phone", "tiktokHandle", "instagramHandle", "xHandle")
                    )
                )
            )
        )

        val structPrimary = jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, leadSchema)
        val structFallback = jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, leadSchema)
        val formatPrompt = buildString {
            appendLine("Convert the following research (plus your knowledge of real free sample, hardware dev-kit, grant, giveaway, and startup perk programs) into 8 high-quality PerkLead JSON items.")
            appendLine("Prefer real programs where founders, students, and builders can legitimately request a free sample, testing unit, donation, giveaway entry, or startup credit.")
            appendLine("Never invent fake phone numbers or fake personal emails — leave empty string if unknown; use real public program/partnerships emails or official URLs when known.")
            appendLine("Context: $focusText")
            if (groundedSummary.isNotBlank()) {
                appendLine("\nLive Web Research:\n${groundedSummary.take(6000)}")
            }
        }

        val raw = runWithFallback(structPrimary, structFallback) { model ->
            model.generateContent(formatPrompt).text.orEmpty()
        }
        val json = JSONObject(raw.trim())
        val arr = json.optJSONArray("leads") ?: return emptyList()
        val list = mutableListOf<PerkLead>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("companyName").trim()
            if (name.isBlank()) continue
            list.add(
                PerkLead(
                    projectId = project?.id.orEmpty(),
                    companyName = name,
                    itemOffered = o.optString("itemOffered"),
                    category = safePerkCategory(o.optString("category")).name,
                    donorType = o.optString("donorType").ifBlank { "Growing Company" },
                    email = o.optString("email"),
                    phone = o.optString("phone"),
                    websiteUrl = o.optString("websiteUrl"),
                    tiktokHandle = o.optString("tiktokHandle"),
                    instagramHandle = o.optString("instagramHandle"),
                    xHandle = o.optString("xHandle"),
                    claimChancePct = o.optInt("claimChancePct", 75).coerceIn(0, 100).toLong(),
                    fitReason = o.optString("fitReason"),
                    emailSubject = o.optString("emailSubject"),
                    emailBody = o.optString("emailBody"),
                    tiktokMessage = o.optString("tiktokMessage"),
                    instagramMessage = o.optString("instagramMessage"),
                    xMessage = o.optString("xMessage"),
                    status = PerkLeadStatus.SAVED.name,
                    webVerified = webVerified
                )
            )
        }
        return list.sortedByDescending { it.claimChancePct }
    }

    suspend fun generatePerkOutreachPack(
        lead: PerkLead,
        project: Project?,
        profile: FounderProfile?
    ): PerkOutreachPack {
        val schema = Schema.obj(
            properties = mapOf(
                "emailSubject" to Schema.string("Short crisp email subject"),
                "emailBody" to Schema.string("Persuasive, honest 4-5 sentence email asking for a free testing unit, sample, donation, or perk"),
                "tiktokMessage" to Schema.string("Short friendly creator-style TikTok DM/comment under 200 chars"),
                "instagramMessage" to Schema.string("Warm authentic Instagram DM under 280 chars"),
                "xMessage" to Schema.string("Direct punchy X/Twitter DM under 220 chars")
            )
        )
        val pModel = jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema)
        val fModel = jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema)
        val prompt = buildString {
            appendLine("Write authentic, polite, high-conversion outreach messages asking ${lead.companyName} for: ${lead.itemOffered.ifBlank { "a free testing sample, part, or donation" }}.")
            appendLine("Donor type: ${lead.donorType}. Category: ${safePerkCategory(lead.category).label}.")
            if (profile != null) {
                appendLine("Sender: ${profile.fullName.ifBlank { "Founder" }}, ${profile.title.ifBlank { "Builder" }} at ${profile.company.ifBlank { project?.name.orEmpty() }}.")
                if (profile.founderBio.isNotBlank()) appendLine("Bio: ${profile.founderBio.take(300)}")
                if (profile.goals.isNotBlank()) appendLine("Goal: ${profile.goals.take(250)}")
            }
            if (project != null) {
                appendLine("Project: ${project.name} (${project.industryFocus}, ${project.roundType}).")
                if (project.thesisSummary.isNotBlank()) appendLine("What we're building: ${project.thesisSummary.take(400)}")
                if (project.tractionSummary.isNotBlank()) appendLine("Traction: ${project.tractionSummary.take(250)}")
                if (project.attachedDocsSummary.isNotBlank()) appendLine("Extra project details: ${project.attachedDocsSummary.take(400)}")
            }
            appendLine("Offer honest feedback, a short testing video/post tag, or a product review in return. Keep every channel native to its platform.")
        }
        val raw = runWithFallback(pModel, fModel) { model ->
            model.generateContent(prompt).text.orEmpty()
        }
        val o = JSONObject(raw.trim())
        return PerkOutreachPack(
            emailSubject = o.optString("emailSubject").ifBlank { "Testing request for ${project?.name ?: "our build"}" },
            emailBody = o.optString("emailBody"),
            tiktokMessage = o.optString("tiktokMessage"),
            instagramMessage = o.optString("instagramMessage"),
            xMessage = o.optString("xMessage")
        )
    }
}
