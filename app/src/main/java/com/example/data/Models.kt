package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StageKind { OPEN, WON, LOST }
enum class CommitmentStatus { NONE, SOFT, COMMITTED, WIRED }
enum class ResponseStatus { NONE, AWAITING, POSITIVE, QUESTION, PASS, OOO, BOUNCED }
enum class CampaignStatus { DRAFT, READY, SENT }
enum class DeliveryStatus { DRAFT, SENT, DELIVERED, BOUNCED }
enum class MeetingStatus { SCHEDULED, COMPLETED, CANCELLED }
enum class TaskPriority { HIGH, MEDIUM, LOW }
enum class AdvisorMode { DILIGENCE, COACH }
enum class AdvisorRole { USER, MODEL }
enum class AutopilotActionType {
    UPDATE_STAGE,
    UPDATE_SCORE,
    UPDATE_CONTACT,
    CREATE_TASK,
    DRAFT_EMAIL,
    ADD_NOTE,
    FIX_PROJECT
}

fun safeStageKind(raw: String): StageKind = enumValues<StageKind>().firstOrNull { it.name == raw } ?: StageKind.OPEN
fun safeCommitmentStatus(raw: String): CommitmentStatus = enumValues<CommitmentStatus>().firstOrNull { it.name == raw } ?: CommitmentStatus.NONE
fun safeResponseStatus(raw: String): ResponseStatus = enumValues<ResponseStatus>().firstOrNull { it.name == raw } ?: ResponseStatus.NONE
fun safeCampaignStatus(raw: String): CampaignStatus = enumValues<CampaignStatus>().firstOrNull { it.name == raw } ?: CampaignStatus.DRAFT
fun safeDeliveryStatus(raw: String): DeliveryStatus = enumValues<DeliveryStatus>().firstOrNull { it.name == raw } ?: DeliveryStatus.DRAFT
fun safeMeetingStatus(raw: String): MeetingStatus = enumValues<MeetingStatus>().firstOrNull { it.name == raw } ?: MeetingStatus.SCHEDULED
fun safeTaskPriority(raw: String): TaskPriority = enumValues<TaskPriority>().firstOrNull { it.name == raw } ?: TaskPriority.MEDIUM

@Keep
@IgnoreExtraProperties
data class Project(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val roundType: String = "Seed",
    val targetRaise: Double = 0.0,
    val currency: String = "USD",
    val industryFocus: String = "",
    val stage: String = "Seed",
    val geography: String = "Global",
    val thesisSummary: String = "",
    val tractionSummary: String = "",
    val investmentMemo: String = "",
    val followUpSlaDays: Long = 5L,
    val archived: Boolean = false,
    val attachedFileNames: String = "",
    val attachedDocsSummary: String = "",
    val attachedImageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PipelineStage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val label: String = "",
    val position: Long = 0L,
    val kind: String = StageKind.OPEN.name,
    val colorToken: String = "violet",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Investor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val firmName: String = "",
    val contactName: String = "",
    val email: String = "",
    val role: String = "",
    val websiteUrl: String = "",
    val industryFocus: String = "",
    val pastInvestments: String = "",
    val checkSizeRange: String = "",
    val geography: String = "",
    val fitScore: Long = 0L,
    val fitRationale: String = "",
    val stageId: String = "",
    val commitmentStatus: String = CommitmentStatus.NONE.name,
    val commitmentAmount: Double = 0.0,
    val responseStatus: String = ResponseStatus.NONE.name,
    val doNotContact: Boolean = false,
    val notesSummary: String = "",
    val sourceLabel: String = "Manual",
    val phone: String = "",
    val linkedinUrl: String = "",
    val successRatePct: Long = 0L,
    val warmIntroAngle: String = "",
    val lastContactedAt: Timestamp? = null,
    val repliedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StageEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val investorId: String = "",
    val fromStageId: String = "",
    val toStageId: String = "",
    val toStageLabel: String = "",
    @ServerTimestamp val occurredAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val name: String = "",
    val subjectTemplate: String = "",
    val bodyTemplate: String = "",
    val optOutLine: String = "Reply 'no thanks' anytime to opt out of future updates.",
    val status: String = CampaignStatus.DRAFT.name,
    val dailyCap: Long = 50L,
    val recipientCount: Long = 0L,
    val sentAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CampaignRecipient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val campaignId: String = "",
    val investorId: String = "",
    val investorName: String = "",
    val firmName: String = "",
    val email: String = "",
    val renderedSubject: String = "",
    val renderedBody: String = "",
    val deliveryStatus: String = DeliveryStatus.DRAFT.name,
    val opened: Boolean = false,
    val clicked: Boolean = false,
    val replied: Boolean = false,
    val responseStatus: String = ResponseStatus.NONE.name,
    val sentAt: Timestamp? = null,
    val openedAt: Timestamp? = null,
    val clickedAt: Timestamp? = null,
    val repliedAt: Timestamp? = null,
    val gmailThreadId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Meeting(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val investorId: String = "",
    val investorName: String = "",
    val firmName: String = "",
    val title: String = "",
    val startAtEpochMs: Long = 0L,
    val endAtEpochMs: Long = 0L,
    val attendees: String = "",
    val meetUrl: String = "",
    val status: String = MeetingStatus.SCHEDULED.name,
    val outcome: String = "",
    val preCallBrief: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowUpTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val investorId: String = "",
    val investorName: String = "",
    val title: String = "",
    val dueAtEpochMs: Long = 0L,
    val priority: String = TaskPriority.MEDIUM.name,
    val completed: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvestorNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val investorId: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdvisorMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val mode: String = AdvisorMode.DILIGENCE.name,
    val role: String = AdvisorRole.USER.name,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DncEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GmailMessageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gmailMessageId: String = "",
    val gmailThreadId: String = "",
    val fromEmail: String = "",
    val fromName: String = "",
    val toEmail: String = "",
    val subject: String = "",
    val snippet: String = "",
    val bodyPreview: String = "",
    val direction: String = "INBOUND", // INBOUND | OUTBOUND
    val matchedInvestorId: String = "",
    val matchedInvestorName: String = "",
    val unread: Boolean = false,
    val receivedAtMs: Long = 0L,
    val sentimentTag: String = "NEUTRAL", // POSITIVE | QUESTION | PASS | OOO | NEUTRAL
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AutopilotActionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val actionType: String = AutopilotActionType.ADD_NOTE.name,
    val targetLabel: String = "",
    val summary: String = "",
    val detail: String = "",
    val applied: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FounderProfile(
    @DocumentId val id: String = "main",
    val userId: String = "",
    val fullName: String = "",
    val title: String = "",
    val company: String = "",
    val email: String = "",
    val phone: String = "",
    val websiteUrl: String = "",
    val pitchDeckUrl: String = "",
    val linkedinHandle: String = "",
    val xHandle: String = "",
    val location: String = "",
    val tagline: String = "",
    val founderBio: String = "",
    val goals: String = "",
    val companyTagline: String = "",
    val companyMission: String = "",
    val selectedCardDesignId: String = "safari_wildlife",
    val businessCardDesignId: String = "frosted_glass",
    val showQrOnCard: Boolean = true,
    val nfcChipEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val termsAccepted: Boolean = false,
    val termsAcceptedAtMs: Long = 0L,
    val gmailConnected: Boolean = false,
    val gmailEmail: String = "",
    val founderAvatarThumbB64: String = "",
    val companyLogoThumbB64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiInvestorMatch(
    val firmName: String,
    val contactName: String,
    val role: String,
    val emailHint: String,
    val phone: String = "",
    val linkedinUrl: String = "",
    val websiteUrl: String,
    val industryFocus: String,
    val pastInvestments: String,
    val checkSizeRange: String,
    val geography: String,
    val fitScore: Int,
    val successRatePct: Int = fitScore,
    val thesisScore: Int,
    val stageScore: Int,
    val checkSizeScore: Int,
    val geographyScore: Int,
    val rationale: String,
    val warmIntroAngle: String = "",
    val stageFocus: String,
    val webVerified: Boolean = false,
    val alreadyTracked: Boolean = false
)

data class ProjectAttachmentDraft(
    val fileName: String,
    val mimeType: String,
    val extractedSnippet: String,
    val uriString: String,
    val isImage: Boolean = false
)

data class ProjectSuggestion(
    val suggestedName: String,
    val industryFocus: String,
    val thesisSummary: String,
    val tractionSummary: String,
    val roundType: String = "Seed"
)

data class AutopilotAuditResult(
    val executiveSummary: String,
    val appliedActions: List<AutopilotProposedAction>,
    val draftEmails: List<AutopilotEmailDraft> = emptyList()
)

data class AutopilotProposedAction(
    val type: String,
    val investorId: String = "",
    val investorName: String = "",
    val projectId: String = "",
    val value: String = "",
    val secondaryValue: String = "",
    val reason: String = ""
)

data class AutopilotEmailDraft(
    val toEmail: String,
    val investorName: String,
    val subject: String,
    val body: String,
    val reason: String
)

enum class PerkCategory(val label: String) {
    SAMPLE("Free Samples"),
    HARDWARE_PART("Hardware Parts"),
    DEV_KIT("Dev Kits"),
    DONATION("Donations"),
    GIVEAWAY("Giveaways"),
    CLOUD_CREDITS("Credits & SaaS")
}

enum class PerkLeadStatus(val label: String) {
    SAVED("Saved"),
    REQUESTED("Requested"),
    REPLIED("Replied"),
    RECEIVED("Received")
}

fun safePerkCategory(raw: String): PerkCategory =
    enumValues<PerkCategory>().firstOrNull { it.name == raw } ?: PerkCategory.SAMPLE

fun safePerkLeadStatus(raw: String): PerkLeadStatus =
    enumValues<PerkLeadStatus>().firstOrNull { it.name == raw } ?: PerkLeadStatus.SAVED

@Keep
@IgnoreExtraProperties
data class PerkLead(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val companyName: String = "",
    val itemOffered: String = "",
    val category: String = PerkCategory.SAMPLE.name,
    val donorType: String = "Growing Company",
    val email: String = "",
    val phone: String = "",
    val websiteUrl: String = "",
    val tiktokHandle: String = "",
    val instagramHandle: String = "",
    val xHandle: String = "",
    val claimChancePct: Long = 75L,
    val fitReason: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    val tiktokMessage: String = "",
    val instagramMessage: String = "",
    val xMessage: String = "",
    val status: String = PerkLeadStatus.SAVED.name,
    val webVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PerkOutreachPack(
    val emailSubject: String,
    val emailBody: String,
    val tiktokMessage: String,
    val instagramMessage: String,
    val xMessage: String
)

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Streaming(val text: String) : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}
