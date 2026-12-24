package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PitchFlowRepository(private val db: FirebaseFirestore) : PitchFlowDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before accessing PitchFlow data.")
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(subcollection: String): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        emitAll(
            userRoot(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeProjects(): Flow<List<Project>> = observeSubcollection("projects")
    override fun observeStages(): Flow<List<PipelineStage>> = observeSubcollection("stages")
    override fun observeInvestors(): Flow<List<Investor>> = observeSubcollection("investors")
    override fun observeStageEvents(): Flow<List<StageEvent>> = observeSubcollection("stageEvents")
    override fun observeCampaigns(): Flow<List<Campaign>> = observeSubcollection("campaigns")
    override fun observeRecipients(): Flow<List<CampaignRecipient>> = observeSubcollection("recipients")
    override fun observeMeetings(): Flow<List<Meeting>> = observeSubcollection("meetings")
    override fun observeTasks(): Flow<List<FollowUpTask>> = observeSubcollection("tasks")
    override fun observeNotes(): Flow<List<InvestorNote>> = observeSubcollection("notes")
    override fun observeAdvisorMessages(): Flow<List<AdvisorMessage>> = observeSubcollection("advisorMessages")
    override fun observeDnc(): Flow<List<DncEntry>> = observeSubcollection("dnc")
    override fun observeGmailMessages(): Flow<List<GmailMessageRecord>> = observeSubcollection("gmailMessages")
    override fun observeAutopilotActions(): Flow<List<AutopilotActionRecord>> = observeSubcollection("autopilotActions")
    override fun observePerkLeads(): Flow<List<PerkLead>> = observeSubcollection("perkLeads")

    override fun observeProfile(): Flow<FounderProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/profile/main"
        emitAll(
            userRoot(uid).collection("profile").document("main")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(FounderProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    private suspend fun <T> runMutation(op: OperationType, pathHint: String, block: suspend (String) -> T): Result<T> {
        return try {
            val uid = requireUserId()
            Result.success(block(uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, pathHint)
            Result.failure(e)
        }
    }

    override suspend fun createProject(
        name: String,
        roundType: String,
        targetRaise: Double,
        currency: String,
        industryFocus: String,
        stage: String,
        geography: String,
        thesisSummary: String,
        tractionSummary: String,
        followUpSlaDays: Long,
        attachedFileNames: String,
        attachedDocsSummary: String,
        attachedImageCount: Long
    ): Result<String> = runMutation(OperationType.CREATE, "users/uid/projects") { uid ->
        val cleanName = name.trim().take(120)
        require(cleanName.isNotEmpty()) { "Project name is required" }
        val projRef = userRoot(uid).collection("projects").document()
        val batch = db.batch()
        batch.set(
            projRef,
            mapOf(
                "userId" to uid,
                "name" to cleanName,
                "roundType" to roundType.trim().ifEmpty { "Seed" }.take(40),
                "targetRaise" to targetRaise.coerceAtLeast(0.0),
                "currency" to currency.trim().ifEmpty { "USD" }.take(10),
                "industryFocus" to industryFocus.trim().take(200),
                "stage" to stage.trim().ifEmpty { roundType }.take(60),
                "geography" to geography.trim().ifEmpty { "Global" }.take(120),
                "thesisSummary" to thesisSummary.trim().take(2000),
                "tractionSummary" to tractionSummary.trim().take(2000),
                "investmentMemo" to "",
                "followUpSlaDays" to followUpSlaDays.coerceIn(1L, 90L),
                "attachedFileNames" to attachedFileNames.trim().take(1000),
                "attachedDocsSummary" to attachedDocsSummary.trim().take(6000),
                "attachedImageCount" to attachedImageCount.coerceIn(0L, 100L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        // Seed clean editable default pipeline stages
        val defaultStages = listOf(
            Triple("Target", StageKind.OPEN, "violet"),
            Triple("Contacted", StageKind.OPEN, "cyan"),
            Triple("Replied", StageKind.OPEN, "amber"),
            Triple("Meeting", StageKind.OPEN, "violet"),
            Triple("Diligence", StageKind.OPEN, "cyan"),
            Triple("Committed", StageKind.WON, "green"),
            Triple("Passed", StageKind.LOST, "red")
        )
        defaultStages.forEachIndexed { idx, (label, kind, color) ->
            val stRef = userRoot(uid).collection("stages").document()
            batch.set(
                stRef,
                mapOf(
                    "userId" to uid,
                    "projectId" to projRef.id,
                    "label" to label,
                    "position" to idx.toLong(),
                    "kind" to kind.name,
                    "colorToken" to color,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        projRef.id
    }

    override suspend fun updateProjectMemo(projectId: String, memo: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/projects/$projectId") { uid ->
            userRoot(uid).collection("projects").document(projectId).update(
                mapOf(
                    "investmentMemo" to memo.take(20000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun updateProjectDetails(project: Project): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/projects/${project.id}") { uid ->
            require(project.name.isNotBlank()) { "Project name is required" }
            userRoot(uid).collection("projects").document(project.id).update(
                mapOf(
                    "name" to project.name.trim().take(120),
                    "roundType" to project.roundType.trim().take(40),
                    "targetRaise" to project.targetRaise.coerceAtLeast(0.0),
                    "currency" to project.currency.trim().ifEmpty { "USD" }.take(10),
                    "industryFocus" to project.industryFocus.trim().take(200),
                    "stage" to project.stage.trim().take(60),
                    "geography" to project.geography.trim().take(120),
                    "thesisSummary" to project.thesisSummary.trim().take(2000),
                    "tractionSummary" to project.tractionSummary.trim().take(2000),
                    "followUpSlaDays" to project.followUpSlaDays.coerceIn(1L, 90L),
                    "attachedFileNames" to project.attachedFileNames.trim().take(1000),
                    "attachedDocsSummary" to project.attachedDocsSummary.trim().take(6000),
                    "attachedImageCount" to project.attachedImageCount.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun setProjectArchived(projectId: String, archived: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/projects/$projectId") { uid ->
            userRoot(uid).collection("projects").document(projectId).update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun deleteProjectCascade(projectId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/uid/projects/$projectId") { uid ->
            val scopedCollections = listOf(
                "stages", "investors", "stageEvents", "campaigns",
                "recipients", "meetings", "tasks", "notes", "advisorMessages"
            )
            for (col in scopedCollections) {
                val snap = userRoot(uid).collection(col)
                    .whereEqualTo("projectId", projectId)
                    .get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userRoot(uid).collection("projects").document(projectId).delete().await()
        }

    override suspend fun addStage(projectId: String, label: String, position: Long, kind: StageKind, colorToken: String): Result<Unit> =
        runMutation(OperationType.CREATE, "users/uid/stages") { uid ->
            require(label.isNotBlank()) { "Stage label is required" }
            userRoot(uid).collection("stages").document().set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "label" to label.trim().take(60),
                    "position" to position.coerceIn(0L, 100L),
                    "kind" to kind.name,
                    "colorToken" to colorToken.take(30),
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun updateStage(stageId: String, label: String, position: Long, kind: StageKind, archived: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/stages/$stageId") { uid ->
            require(label.isNotBlank()) { "Stage label is required" }
            userRoot(uid).collection("stages").document(stageId).update(
                mapOf(
                    "label" to label.trim().take(60),
                    "position" to position.coerceIn(0L, 100L),
                    "kind" to kind.name,
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun reorderStages(ordered: List<PipelineStage>): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/stages") { uid ->
            val batch = db.batch()
            ordered.forEachIndexed { idx, st ->
                val ref = userRoot(uid).collection("stages").document(st.id)
                batch.update(
                    ref,
                    mapOf("position" to idx.toLong(), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }

    override suspend fun addInvestor(investor: Investor, toStageLabel: String): Result<String> =
        runMutation(OperationType.CREATE, "users/uid/investors") { uid ->
            require(investor.firmName.isNotBlank()) { "Firm name is required" }
            require(investor.projectId.isNotBlank()) { "Project is required" }
            require(investor.stageId.isNotBlank()) { "Stage is required" }
            val invRef = userRoot(uid).collection("investors").document()
            val eventRef = userRoot(uid).collection("stageEvents").document()
            val batch = db.batch()
            val payload = mapOf(
                "userId" to uid,
                "projectId" to investor.projectId,
                "firmName" to investor.firmName.trim().take(120),
                "contactName" to investor.contactName.trim().take(120),
                "email" to investor.email.trim().take(200),
                "role" to investor.role.trim().take(120),
                "websiteUrl" to investor.websiteUrl.trim().take(500),
                "industryFocus" to investor.industryFocus.trim().take(300),
                "pastInvestments" to investor.pastInvestments.trim().take(600),
                "checkSizeRange" to investor.checkSizeRange.trim().take(80),
                "geography" to investor.geography.trim().take(120),
                "fitScore" to investor.fitScore.coerceIn(0L, 100L),
                "fitRationale" to investor.fitRationale.trim().take(1500),
                "stageId" to investor.stageId,
                "commitmentStatus" to safeCommitmentStatus(investor.commitmentStatus).name,
                "commitmentAmount" to investor.commitmentAmount.coerceAtLeast(0.0),
                "responseStatus" to safeResponseStatus(investor.responseStatus).name,
                "doNotContact" to investor.doNotContact,
                "notesSummary" to investor.notesSummary.trim().take(4000),
                "sourceLabel" to investor.sourceLabel.trim().ifEmpty { "Manual" }.take(200),
                "phone" to investor.phone.trim().take(60),
                "linkedinUrl" to investor.linkedinUrl.trim().take(300),
                "successRatePct" to investor.successRatePct.coerceIn(0L, 100L),
                "warmIntroAngle" to investor.warmIntroAngle.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(invRef, payload)
            batch.set(
                eventRef,
                mapOf(
                    "userId" to uid,
                    "projectId" to investor.projectId,
                    "investorId" to invRef.id,
                    "fromStageId" to "",
                    "toStageId" to investor.stageId,
                    "toStageLabel" to toStageLabel.ifEmpty { "Target" }.take(60),
                    "occurredAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            invRef.id
        }

    override suspend fun moveInvestorStage(investor: Investor, toStage: PipelineStage): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/investors/${investor.id}") { uid ->
            if (investor.stageId == toStage.id) return@runMutation
            val invRef = userRoot(uid).collection("investors").document(investor.id)
            val eventRef = userRoot(uid).collection("stageEvents").document()
            val batch = db.batch()
            batch.update(
                invRef,
                mapOf(
                    "stageId" to toStage.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                eventRef,
                mapOf(
                    "userId" to uid,
                    "projectId" to investor.projectId,
                    "investorId" to investor.id,
                    "fromStageId" to investor.stageId,
                    "toStageId" to toStage.id,
                    "toStageLabel" to toStage.label.take(60),
                    "occurredAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }

    override suspend fun updateInvestorCommitment(
        investorId: String,
        status: CommitmentStatus,
        amount: Double
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/uid/investors/$investorId") { uid ->
        userRoot(uid).collection("investors").document(investorId).update(
            mapOf(
                "commitmentStatus" to status.name,
                "commitmentAmount" to amount.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    override suspend fun updateInvestorResponse(
        investorId: String,
        status: ResponseStatus
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/uid/investors/$investorId") { uid ->
        val updates = mutableMapOf<String, Any>(
            "responseStatus" to status.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (status in listOf(ResponseStatus.POSITIVE, ResponseStatus.QUESTION, ResponseStatus.PASS, ResponseStatus.OOO)) {
            updates["repliedAt"] = FieldValue.serverTimestamp()
        }
        userRoot(uid).collection("investors").document(investorId).update(updates).await()
    }

    override suspend fun updateInvestorDnc(investorId: String, email: String, dnc: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/investors/$investorId") { uid ->
            val batch = db.batch()
            batch.update(
                userRoot(uid).collection("investors").document(investorId),
                mapOf("doNotContact" to dnc, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (dnc && email.isNotBlank() && email.length >= 3) {
                val dncRef = userRoot(uid).collection("dnc").document()
                batch.set(
                    dncRef,
                    mapOf(
                        "userId" to uid,
                        "email" to email.trim().lowercase().take(200),
                        "reason" to "Marked DNC from pipeline",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

    override suspend fun deleteInvestor(investorId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/uid/investors/$investorId") { uid ->
            userRoot(uid).collection("investors").document(investorId).delete().await()
        }

    override suspend fun updateInvestor(investor: Investor): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/investors/${investor.id}") { uid ->
            require(investor.firmName.isNotBlank()) { "Firm name is required" }
            userRoot(uid).collection("investors").document(investor.id).update(
                mapOf(
                    "firmName" to investor.firmName.trim().take(120),
                    "contactName" to investor.contactName.trim().take(120),
                    "email" to investor.email.trim().lowercase().take(200),
                    "role" to investor.role.trim().take(100),
                    "websiteUrl" to investor.websiteUrl.trim().take(300),
                    "industryFocus" to investor.industryFocus.trim().take(200),
                    "pastInvestments" to investor.pastInvestments.trim().take(500),
                    "checkSizeRange" to investor.checkSizeRange.trim().take(100),
                    "geography" to investor.geography.trim().take(120),
                    "fitScore" to investor.fitScore.coerceIn(0, 100),
                    "fitRationale" to investor.fitRationale.trim().take(1500),
                    "commitmentStatus" to investor.commitmentStatus,
                    "commitmentAmount" to investor.commitmentAmount.coerceAtLeast(0.0),
                    "doNotContact" to investor.doNotContact,
                    "notesSummary" to investor.notesSummary.take(4000),
                    "phone" to investor.phone.trim().take(60),
                    "linkedinUrl" to investor.linkedinUrl.trim().take(300),
                    "successRatePct" to investor.successRatePct.coerceIn(0L, 100L),
                    "warmIntroAngle" to investor.warmIntroAngle.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun createCampaignWithRecipients(
        projectId: String,
        name: String,
        subjectTemplate: String,
        bodyTemplate: String,
        optOutLine: String,
        dailyCap: Long,
        drafts: List<Pair<Investor, Pair<String, String>>>,
        markSent: Boolean
    ): Result<String> = runMutation(OperationType.CREATE, "users/uid/campaigns") { uid ->
        require(name.isNotBlank()) { "Campaign name is required" }
        val campRef = userRoot(uid).collection("campaigns").document()
        val batch = db.batch()
        val campData = mutableMapOf<String, Any>(
            "userId" to uid,
            "projectId" to projectId,
            "name" to name.trim().take(120),
            "subjectTemplate" to subjectTemplate.take(300),
            "bodyTemplate" to bodyTemplate.take(8000),
            "optOutLine" to optOutLine.take(400),
            "status" to if (markSent) CampaignStatus.SENT.name else CampaignStatus.DRAFT.name,
            "dailyCap" to dailyCap.coerceIn(1L, 500L),
            "recipientCount" to drafts.size.toLong(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (markSent) campData["sentAt"] = FieldValue.serverTimestamp()
        batch.set(campRef, campData)

        drafts.forEach { (inv, subjBody) ->
            val recRef = userRoot(uid).collection("recipients").document()
            val recData = mutableMapOf<String, Any>(
                "userId" to uid,
                "projectId" to projectId,
                "campaignId" to campRef.id,
                "investorId" to inv.id,
                "investorName" to inv.contactName.ifEmpty { inv.firmName }.take(120),
                "firmName" to inv.firmName.take(120),
                "email" to inv.email.take(200),
                "renderedSubject" to subjBody.first.take(400),
                "renderedBody" to subjBody.second.take(10000),
                "deliveryStatus" to if (markSent) DeliveryStatus.DELIVERED.name else DeliveryStatus.DRAFT.name,
                "opened" to false,
                "clicked" to false,
                "replied" to false,
                "responseStatus" to if (markSent) ResponseStatus.AWAITING.name else ResponseStatus.NONE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (markSent) {
                recData["sentAt"] = FieldValue.serverTimestamp()
                batch.update(
                    userRoot(uid).collection("investors").document(inv.id),
                    mapOf(
                        "responseStatus" to ResponseStatus.AWAITING.name,
                        "lastContactedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(recRef, recData)
        }
        batch.commit().await()
        campRef.id
    }

    override suspend fun updateRecipientTracking(
        recipient: CampaignRecipient,
        deliveryStatus: DeliveryStatus?,
        opened: Boolean?,
        clicked: Boolean?,
        responseStatus: ResponseStatus?
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/uid/recipients/${recipient.id}") { uid ->
        val updates = mutableMapOf<String, Any>(
            "updatedAt" to FieldValue.serverTimestamp()
        )
        deliveryStatus?.let { updates["deliveryStatus"] = it.name }
        opened?.let {
            updates["opened"] = it
            if (it) updates["openedAt"] = FieldValue.serverTimestamp()
        }
        clicked?.let {
            updates["clicked"] = it
            if (it) {
                updates["clickedAt"] = FieldValue.serverTimestamp()
                updates["opened"] = true
                if (recipient.openedAt == null) updates["openedAt"] = FieldValue.serverTimestamp()
            }
        }
        val batch = db.batch()
        responseStatus?.let { st ->
            updates["responseStatus"] = st.name
            val isReply = st in listOf(ResponseStatus.POSITIVE, ResponseStatus.QUESTION, ResponseStatus.PASS, ResponseStatus.OOO)
            if (isReply) {
                updates["replied"] = true
                updates["opened"] = true
                updates["repliedAt"] = FieldValue.serverTimestamp()
            } else if (st == ResponseStatus.BOUNCED) {
                updates["deliveryStatus"] = DeliveryStatus.BOUNCED.name
            }
            val invUpdates = mutableMapOf<String, Any>(
                "responseStatus" to st.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isReply) invUpdates["repliedAt"] = FieldValue.serverTimestamp()
            batch.update(userRoot(uid).collection("investors").document(recipient.investorId), invUpdates)
        }
        batch.update(userRoot(uid).collection("recipients").document(recipient.id), updates)
        batch.commit().await()
    }

    override suspend fun addMeeting(meeting: Meeting): Result<String> =
        runMutation(OperationType.CREATE, "users/uid/meetings") { uid ->
            require(meeting.title.isNotBlank()) { "Meeting title is required" }
            val ref = userRoot(uid).collection("meetings").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "projectId" to meeting.projectId,
                    "investorId" to meeting.investorId,
                    "investorName" to meeting.investorName.take(120),
                    "firmName" to meeting.firmName.take(120),
                    "title" to meeting.title.trim().take(160),
                    "startAtEpochMs" to meeting.startAtEpochMs,
                    "endAtEpochMs" to meeting.endAtEpochMs.coerceAtLeast(meeting.startAtEpochMs),
                    "attendees" to meeting.attendees.take(500),
                    "meetUrl" to meeting.meetUrl.take(500),
                    "status" to safeMeetingStatus(meeting.status).name,
                    "outcome" to meeting.outcome.take(200),
                    "preCallBrief" to meeting.preCallBrief.take(4000),
                    "notes" to meeting.notes.take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.id
        }

    override suspend fun updateMeetingOutcome(meetingId: String, status: MeetingStatus, outcome: String, notes: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/meetings/$meetingId") { uid ->
            userRoot(uid).collection("meetings").document(meetingId).update(
                mapOf(
                    "status" to status.name,
                    "outcome" to outcome.take(200),
                    "notes" to notes.take(4000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun addTask(task: FollowUpTask): Result<String> =
        runMutation(OperationType.CREATE, "users/uid/tasks") { uid ->
            require(task.title.isNotBlank()) { "Task title is required" }
            val ref = userRoot(uid).collection("tasks").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "projectId" to task.projectId,
                    "investorId" to task.investorId,
                    "investorName" to task.investorName.take(120),
                    "title" to task.title.trim().take(200),
                    "dueAtEpochMs" to task.dueAtEpochMs.coerceAtLeast(1L),
                    "priority" to safeTaskPriority(task.priority).name,
                    "completed" to false,
                    "notes" to task.notes.take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.id
        }

    override suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/tasks/$taskId") { uid ->
            userRoot(uid).collection("tasks").document(taskId).update(
                mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    override suspend fun snoozeTask(taskId: String, newDueMs: Long): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/tasks/$taskId") { uid ->
            userRoot(uid).collection("tasks").document(taskId).update(
                mapOf("dueAtEpochMs" to newDueMs, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    override suspend fun updateTaskSchedule(
        taskId: String,
        dueAtEpochMs: Long,
        priority: TaskPriority,
        notes: String
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/uid/tasks/$taskId") { uid ->
        userRoot(uid).collection("tasks").document(taskId).update(
            mapOf(
                "dueAtEpochMs" to dueAtEpochMs.coerceAtLeast(1L),
                "priority" to priority.name,
                "notes" to notes.trim().take(2000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    override suspend fun deleteTask(taskId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/uid/tasks/$taskId") { uid ->
            userRoot(uid).collection("tasks").document(taskId).delete().await()
        }

    override suspend fun addNote(projectId: String, investorId: String, body: String): Result<Unit> =
        runMutation(OperationType.CREATE, "users/uid/notes") { uid ->
            require(body.isNotBlank()) { "Note cannot be empty" }
            userRoot(uid).collection("notes").document().set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "investorId" to investorId,
                    "body" to body.trim().take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun addAdvisorMessage(projectId: String, mode: AdvisorMode, role: AdvisorRole, content: String): Result<Unit> =
        runMutation(OperationType.CREATE, "users/uid/advisorMessages") { uid ->
            if (content.isBlank()) return@runMutation
            userRoot(uid).collection("advisorMessages").document().set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "mode" to mode.name,
                    "role" to role.name,
                    "content" to content.trim().take(15000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun addDncEntry(email: String, reason: String): Result<Unit> =
        runMutation(OperationType.CREATE, "users/uid/dnc") { uid ->
            val clean = email.trim().lowercase().take(200)
            require(clean.length >= 3 && "@" in clean) { "Valid email required" }
            userRoot(uid).collection("dnc").document().set(
                mapOf(
                    "userId" to uid,
                    "email" to clean,
                    "reason" to reason.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun removeDncEntry(dncId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/uid/dnc/$dncId") { uid ->
            userRoot(uid).collection("dnc").document(dncId).delete().await()
        }

    override suspend fun bulkImportInvestors(investors: List<Investor>, entryStage: PipelineStage): Result<Int> =
        runMutation(OperationType.CREATE, "users/uid/investors") { uid ->
            var added = 0
            investors.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { inv ->
                    if (inv.firmName.isBlank()) return@forEach
                    val invRef = userRoot(uid).collection("investors").document()
                    val evRef = userRoot(uid).collection("stageEvents").document()
                    batch.set(
                        invRef,
                        mapOf(
                            "userId" to uid,
                            "projectId" to inv.projectId,
                            "firmName" to inv.firmName.trim().take(120),
                            "contactName" to inv.contactName.trim().take(120),
                            "email" to inv.email.trim().take(200),
                            "role" to inv.role.trim().take(120),
                            "websiteUrl" to inv.websiteUrl.trim().take(500),
                            "industryFocus" to inv.industryFocus.trim().take(300),
                            "pastInvestments" to inv.pastInvestments.trim().take(600),
                            "checkSizeRange" to inv.checkSizeRange.trim().take(80),
                            "geography" to inv.geography.trim().take(120),
                            "fitScore" to inv.fitScore.coerceIn(0L, 100L),
                            "fitRationale" to inv.fitRationale.trim().take(1500),
                            "stageId" to entryStage.id,
                            "commitmentStatus" to safeCommitmentStatus(inv.commitmentStatus).name,
                            "commitmentAmount" to inv.commitmentAmount.coerceAtLeast(0.0),
                            "responseStatus" to safeResponseStatus(inv.responseStatus).name,
                            "doNotContact" to inv.doNotContact,
                            "notesSummary" to inv.notesSummary.trim().take(4000),
                            "sourceLabel" to "CSV Import",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        evRef,
                        mapOf(
                            "userId" to uid,
                            "projectId" to inv.projectId,
                            "investorId" to invRef.id,
                            "fromStageId" to "",
                            "toStageId" to entryStage.id,
                            "toStageLabel" to entryStage.label.take(60),
                            "occurredAt" to FieldValue.serverTimestamp()
                        )
                    )
                    added++
                }
                batch.commit().await()
            }
            added
        }

    override suspend fun upsertProfile(profile: FounderProfile): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/profile/main") { uid ->
            val ref = userRoot(uid).collection("profile").document("main")
            val validPersonalDesign = safeCardDesignId(profile.selectedCardDesignId)
            val validBusinessDesign = safeCardDesignId(profile.businessCardDesignId.ifBlank { "frosted_glass" })
            val fields = mapOf(
                "fullName" to profile.fullName.trim().take(120),
                "title" to profile.title.trim().take(120),
                "company" to profile.company.trim().take(120),
                "email" to profile.email.trim().take(200),
                "phone" to profile.phone.trim().take(40),
                "websiteUrl" to profile.websiteUrl.trim().take(500),
                "pitchDeckUrl" to profile.pitchDeckUrl.trim().take(500),
                "linkedinHandle" to profile.linkedinHandle.trim().take(200),
                "xHandle" to profile.xHandle.trim().take(100),
                "location" to profile.location.trim().take(120),
                "tagline" to profile.tagline.trim().take(240),
                "founderBio" to profile.founderBio.trim().take(1500),
                "goals" to profile.goals.trim().take(1500),
                "companyTagline" to profile.companyTagline.trim().take(240),
                "companyMission" to profile.companyMission.trim().take(1000),
                "selectedCardDesignId" to validPersonalDesign,
                "businessCardDesignId" to validBusinessDesign,
                "showQrOnCard" to profile.showQrOnCard,
                "nfcChipEnabled" to profile.nfcChipEnabled,
                "onboardingCompleted" to profile.onboardingCompleted,
                "termsAccepted" to profile.termsAccepted,
                "termsAcceptedAtMs" to profile.termsAcceptedAtMs.coerceAtLeast(0L),
                "gmailConnected" to profile.gmailConnected,
                "gmailEmail" to profile.gmailEmail.trim().take(200),
                "founderAvatarThumbB64" to profile.founderAvatarThumbB64.take(85000),
                "companyLogoThumbB64" to profile.companyLogoThumbB64.take(85000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(fields).await()
            } else {
                val createPayload = fields.toMutableMap<String, Any>()
                createPayload["userId"] = uid
                createPayload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(createPayload).await()
            }
        }

    override suspend fun upsertGmailMessages(messages: List<GmailMessageRecord>): Result<Int> =
        runMutation(OperationType.CREATE, "users/uid/gmailMessages") { uid ->
            var saved = 0
            messages.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { msg ->
                    val safeDocId = msg.gmailMessageId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
                        .ifBlank { return@forEach }
                    val ref = userRoot(uid).collection("gmailMessages").document(safeDocId)
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "gmailMessageId" to msg.gmailMessageId.take(120),
                            "gmailThreadId" to msg.gmailThreadId.take(120),
                            "fromEmail" to msg.fromEmail.take(200),
                            "fromName" to msg.fromName.take(140),
                            "toEmail" to msg.toEmail.take(200),
                            "subject" to msg.subject.take(300),
                            "snippet" to msg.snippet.take(600),
                            "bodyPreview" to msg.bodyPreview.take(4000),
                            "direction" to if (msg.direction == "OUTBOUND") "OUTBOUND" else "INBOUND",
                            "matchedInvestorId" to msg.matchedInvestorId.take(128),
                            "matchedInvestorName" to msg.matchedInvestorName.take(140),
                            "unread" to msg.unread,
                            "receivedAtMs" to msg.receivedAtMs.coerceAtLeast(0L),
                            "sentimentTag" to msg.sentimentTag.take(24),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    saved++
                }
                batch.commit().await()
            }
            saved
        }

    override suspend fun logAutopilotAction(action: AutopilotActionRecord): Result<Unit> =
        runMutation(OperationType.CREATE, "users/uid/autopilotActions") { uid ->
            userRoot(uid).collection("autopilotActions").document().set(
                mapOf(
                    "userId" to uid,
                    "projectId" to action.projectId.take(128),
                    "actionType" to action.actionType.take(40),
                    "targetLabel" to action.targetLabel.take(140),
                    "summary" to action.summary.take(300),
                    "detail" to action.detail.take(2000),
                    "applied" to action.applied,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun savePerkLead(lead: PerkLead): Result<String> =
        runMutation(OperationType.CREATE, "users/uid/perkLeads") { uid ->
            require(lead.companyName.isNotBlank()) { "Company or donor name is required" }
            val ref = if (lead.id.isNotBlank()) {
                userRoot(uid).collection("perkLeads").document(lead.id)
            } else {
                userRoot(uid).collection("perkLeads").document()
            }
            val payload = mapOf(
                "userId" to uid,
                "projectId" to lead.projectId.take(128),
                "companyName" to lead.companyName.trim().take(140),
                "itemOffered" to lead.itemOffered.trim().take(240),
                "category" to safePerkCategory(lead.category).name,
                "donorType" to lead.donorType.trim().take(60),
                "email" to lead.email.trim().take(200),
                "phone" to lead.phone.trim().take(60),
                "websiteUrl" to lead.websiteUrl.trim().take(400),
                "tiktokHandle" to lead.tiktokHandle.trim().take(100),
                "instagramHandle" to lead.instagramHandle.trim().take(100),
                "xHandle" to lead.xHandle.trim().take(100),
                "claimChancePct" to lead.claimChancePct.coerceIn(0L, 100L),
                "fitReason" to lead.fitReason.trim().take(800),
                "emailSubject" to lead.emailSubject.trim().take(240),
                "emailBody" to lead.emailBody.trim().take(4000),
                "tiktokMessage" to lead.tiktokMessage.trim().take(1000),
                "instagramMessage" to lead.instagramMessage.trim().take(1000),
                "xMessage" to lead.xMessage.trim().take(500),
                "status" to safePerkLeadStatus(lead.status).name,
                "webVerified" to lead.webVerified,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            ref.id
        }

    override suspend fun updatePerkLeadStatus(leadId: String, status: PerkLeadStatus): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/perkLeads/$leadId") { uid ->
            userRoot(uid).collection("perkLeads").document(leadId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun updatePerkLeadOutreach(leadId: String, pack: PerkOutreachPack): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/uid/perkLeads/$leadId") { uid ->
            userRoot(uid).collection("perkLeads").document(leadId).update(
                mapOf(
                    "emailSubject" to pack.emailSubject.trim().take(240),
                    "emailBody" to pack.emailBody.trim().take(4000),
                    "tiktokMessage" to pack.tiktokMessage.trim().take(1000),
                    "instagramMessage" to pack.instagramMessage.trim().take(1000),
                    "xMessage" to pack.xMessage.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun deletePerkLead(leadId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/uid/perkLeads/$leadId") { uid ->
            userRoot(uid).collection("perkLeads").document(leadId).delete().await()
        }

    override suspend fun deleteAllUserData(): Result<Unit> =
        runMutation(OperationType.DELETE, "users/uid") { uid ->
            val collections = listOf(
                "projects", "stages", "investors", "stageEvents",
                "campaigns", "recipients", "meetings", "tasks",
                "notes", "advisorMessages", "dnc", "profile",
                "gmailMessages", "autopilotActions", "perkLeads"
            )
            for (col in collections) {
                val snap = userRoot(uid).collection(col).get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
        }
}
