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
    val selectedCardDesignId: String = "zest_signature",
    val showQrOnCard: Boolean = true,
    val nfcChipEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiInvestorMatch(
    val firmName: String,
    val contactName: String,
    val role: String,
    val emailHint: String,
    val websiteUrl: String,
    val industryFocus: String,
    val pastInvestments: String,
    val checkSizeRange: String,
    val geography: String,
    val fitScore: Int,
    val thesisScore: Int,
    val stageScore: Int,
    val checkSizeScore: Int,
    val geographyScore: Int,
    val rationale: String,
    val stageFocus: String,
    val alreadyTracked: Boolean = false
)

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Streaming(val text: String) : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}
