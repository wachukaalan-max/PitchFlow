package com.example.data

import kotlinx.coroutines.flow.Flow

interface PitchFlowDataSource {
    fun observeProjects(): Flow<List<Project>>
    fun observeStages(): Flow<List<PipelineStage>>
    fun observeInvestors(): Flow<List<Investor>>
    fun observeStageEvents(): Flow<List<StageEvent>>
    fun observeCampaigns(): Flow<List<Campaign>>
    fun observeRecipients(): Flow<List<CampaignRecipient>>
    fun observeMeetings(): Flow<List<Meeting>>
    fun observeTasks(): Flow<List<FollowUpTask>>
    fun observeNotes(): Flow<List<InvestorNote>>
    fun observeAdvisorMessages(): Flow<List<AdvisorMessage>>
    fun observeDnc(): Flow<List<DncEntry>>
    fun observeProfile(): Flow<FounderProfile?>
    fun observeGmailMessages(): Flow<List<GmailMessageRecord>>
    fun observeAutopilotActions(): Flow<List<AutopilotActionRecord>>
    fun observePerkLeads(): Flow<List<PerkLead>>

    suspend fun createProject(
        name: String,
        roundType: String,
        targetRaise: Double,
        currency: String,
        industryFocus: String,
        stage: String,
        geography: String,
        thesisSummary: String,
        tractionSummary: String,
        followUpSlaDays: Long = 5L,
        attachedFileNames: String = "",
        attachedDocsSummary: String = "",
        attachedImageCount: Long = 0L
    ): Result<String>

    suspend fun updateProjectMemo(projectId: String, memo: String): Result<Unit>
    suspend fun updateProjectDetails(project: Project): Result<Unit>
    suspend fun setProjectArchived(projectId: String, archived: Boolean): Result<Unit>
    suspend fun deleteProjectCascade(projectId: String): Result<Unit>

    suspend fun addStage(projectId: String, label: String, position: Long, kind: StageKind, colorToken: String): Result<Unit>
    suspend fun updateStage(stageId: String, label: String, position: Long, kind: StageKind, archived: Boolean): Result<Unit>
    suspend fun reorderStages(ordered: List<PipelineStage>): Result<Unit>

    suspend fun addInvestor(investor: Investor, toStageLabel: String): Result<String>
    suspend fun moveInvestorStage(investor: Investor, toStage: PipelineStage): Result<Unit>
    suspend fun updateInvestorCommitment(investorId: String, status: CommitmentStatus, amount: Double): Result<Unit>
    suspend fun updateInvestorResponse(investorId: String, status: ResponseStatus): Result<Unit>
    suspend fun updateInvestorDnc(investorId: String, email: String, dnc: Boolean): Result<Unit>
    suspend fun deleteInvestor(investorId: String): Result<Unit>
    suspend fun updateInvestor(investor: Investor): Result<Unit>

    suspend fun createCampaignWithRecipients(
        projectId: String,
        name: String,
        subjectTemplate: String,
        bodyTemplate: String,
        optOutLine: String,
        dailyCap: Long,
        drafts: List<Pair<Investor, Pair<String, String>>>,
        markSent: Boolean
    ): Result<String>

    suspend fun updateRecipientTracking(
        recipient: CampaignRecipient,
        deliveryStatus: DeliveryStatus? = null,
        opened: Boolean? = null,
        clicked: Boolean? = null,
        responseStatus: ResponseStatus? = null
    ): Result<Unit>

    suspend fun addMeeting(meeting: Meeting): Result<String>
    suspend fun updateMeetingOutcome(meetingId: String, status: MeetingStatus, outcome: String, notes: String): Result<Unit>

    suspend fun addTask(task: FollowUpTask): Result<String>
    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit>
    suspend fun snoozeTask(taskId: String, newDueMs: Long): Result<Unit>
    suspend fun updateTaskSchedule(taskId: String, dueAtEpochMs: Long, priority: TaskPriority, notes: String): Result<Unit>
    suspend fun deleteTask(taskId: String): Result<Unit>

    suspend fun addNote(projectId: String, investorId: String, body: String): Result<Unit>
    suspend fun addAdvisorMessage(projectId: String, mode: AdvisorMode, role: AdvisorRole, content: String): Result<Unit>
    suspend fun addDncEntry(email: String, reason: String): Result<Unit>
    suspend fun removeDncEntry(dncId: String): Result<Unit>
    suspend fun bulkImportInvestors(investors: List<Investor>, entryStage: PipelineStage): Result<Int>
    suspend fun upsertProfile(profile: FounderProfile): Result<Unit>
    suspend fun upsertGmailMessages(messages: List<GmailMessageRecord>): Result<Int>
    suspend fun logAutopilotAction(action: AutopilotActionRecord): Result<Unit>
    suspend fun savePerkLead(lead: PerkLead): Result<String>
    suspend fun updatePerkLeadStatus(leadId: String, status: PerkLeadStatus): Result<Unit>
    suspend fun updatePerkLeadOutreach(leadId: String, pack: PerkOutreachPack): Result<Unit>
    suspend fun deletePerkLead(leadId: String): Result<Unit>
    suspend fun deleteAllUserData(): Result<Unit>
}
