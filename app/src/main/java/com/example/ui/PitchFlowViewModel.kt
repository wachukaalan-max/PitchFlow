package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.formatFriendlyAiError
import com.example.data.AdvisorMessage
import com.example.data.AdvisorMode
import com.example.data.AdvisorRole
import com.example.data.AiInvestorMatch
import com.example.data.SavedAccountSummary
import com.example.data.AiRepository
import com.example.data.AnalyticsEngine
import com.example.data.AsyncUiState
import com.example.data.AutopilotActionRecord
import com.example.data.AutopilotAuditResult
import com.example.data.AutopilotEmailDraft
import com.example.data.Campaign
import com.example.data.CampaignRecipient
import com.example.data.CommitmentStatus
import com.example.data.DashboardAnalytics
import com.example.data.DeliveryStatus
import com.example.data.DncEntry
import com.example.data.DuplicateDetector
import com.example.data.FollowUpTask
import com.example.data.FounderPreferences
import com.example.data.FounderProfile
import com.example.data.GmailMessageRecord
import com.example.data.GmailService
import com.example.data.Investor
import com.example.data.InvestorNote
import com.example.data.Meeting
import com.example.data.MeetingStatus
import com.example.data.PerkCategory
import com.example.data.PerkLead
import com.example.data.PerkLeadStatus
import com.example.data.PerkOutreachPack
import com.example.data.PipelineStage
import com.example.data.PitchFlowDataSource
import com.example.data.PreferencesManager
import com.example.data.Project
import com.example.data.ProjectAttachmentDraft
import com.example.data.ProjectSuggestion
import com.example.data.ResponseStatus
import com.example.data.ScannedContact
import com.example.data.StageEvent
import com.example.data.StageKind
import com.example.data.TaskPriority
import com.example.data.UnresponsiveInvestorInfo
import com.example.ui.screens.OnboardingRoundInput
import com.example.notifications.FollowUpScheduler
import com.example.notifications.NotificationHelper
import com.example.widgets.PitchFlowWidgetUpdater
import com.example.widgets.WidgetSnapshotData
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "PitchFlowVM"

enum class MainTab(val label: String) {
    OVERVIEW("Home"),
    PIPELINE("Deals"),
    MATCH("Match"),
    OUTREACH("Inbox"),
    PERKS("Gear"),
    STUDIO("Studio")
}

data class WorkspaceSnapshot(
    val projects: List<Project> = emptyList(),
    val stages: List<PipelineStage> = emptyList(),
    val investors: List<Investor> = emptyList(),
    val stageEvents: List<StageEvent> = emptyList(),
    val campaigns: List<Campaign> = emptyList(),
    val recipients: List<CampaignRecipient> = emptyList(),
    val meetings: List<Meeting> = emptyList(),
    val tasks: List<FollowUpTask> = emptyList(),
    val notes: List<InvestorNote> = emptyList(),
    val advisorMessages: List<AdvisorMessage> = emptyList(),
    val dncEntries: List<DncEntry> = emptyList(),
    val gmailMessages: List<GmailMessageRecord> = emptyList(),
    val autopilotActions: List<AutopilotActionRecord> = emptyList(),
    val perkLeads: List<PerkLead> = emptyList()
)

class PitchFlowViewModel(
    private val appContext: Context,
    private val repository: PitchFlowDataSource,
    private val aiRepository: AiRepository,
    private val prefsManager: PreferencesManager
) : ViewModel() {

    init {
        NotificationHelper.ensureChannels(appContext)
        viewModelScope.launch {
            prefsManager.purgeLegacyUnscopedKeys()
            prefsManager.preferences.collect { prefs ->
                FollowUpScheduler.syncPeriodicUnresponsiveScan(
                    context = appContext,
                    enabled = prefs.notificationsEnabled,
                    cadenceHours = prefs.reminderCadenceHours.toLong()
                )
            }
        }
    }

    private fun <T> Flow<List<T>>.safeListState(): StateFlow<List<T>> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.e(TAG, "Stream error", root)
            _errorMessage.value = root.message ?: "Unable to sync data right now."
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _snackMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackMessages: SharedFlow<String> = _snackMessages.asSharedFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    val preferences: StateFlow<FounderPreferences> = prefsManager.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FounderPreferences())

    private val projectsFlow = repository.observeProjects().safeListState()
    private val stagesFlow = repository.observeStages().safeListState()
    private val investorsFlow = repository.observeInvestors().safeListState()
    private val eventsFlow = repository.observeStageEvents().safeListState()
    private val campaignsFlow = repository.observeCampaigns().safeListState()
    private val recipientsFlow = repository.observeRecipients().safeListState()
    private val meetingsFlow = repository.observeMeetings().safeListState()
    private val tasksFlow = repository.observeTasks().safeListState()
    private val notesFlow = repository.observeNotes().safeListState()
    private val advisorFlow = repository.observeAdvisorMessages().safeListState()
    private val dncFlow = repository.observeDnc().safeListState()
    private val gmailFlow = repository.observeGmailMessages().safeListState()
    private val autopilotActionsFlow = repository.observeAutopilotActions().safeListState()
    private val perkLeadsFlow = repository.observePerkLeads().safeListState()

    private val _profileLoaded = MutableStateFlow(false)
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    val profile: StateFlow<FounderProfile?> = repository.observeProfile()
        .onEach { _profileLoaded.value = true }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.e(TAG, "Profile stream error", fsErr ?: error)
            _profileLoaded.value = true
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val workspace: StateFlow<WorkspaceSnapshot> = combine(
        combine(projectsFlow, stagesFlow, investorsFlow, eventsFlow, campaignsFlow) { p, s, i, e, c ->
            WorkspaceSnapshot(projects = p, stages = s, investors = i, stageEvents = e, campaigns = c)
        },
        combine(recipientsFlow, meetingsFlow, tasksFlow, notesFlow, advisorFlow) { r, m, t, n, a ->
            WorkspaceSnapshot(recipients = r, meetings = m, tasks = t, notes = n, advisorMessages = a)
        },
        combine(dncFlow, gmailFlow, autopilotActionsFlow, perkLeadsFlow) { dnc, gmail, actions, perks ->
            Pair(Pair(dnc, gmail), Pair(actions, perks))
        }
    ) { partA, partB, extras ->
        _isLoading.value = false
        partA.copy(
            recipients = partB.recipients,
            meetings = partB.meetings,
            tasks = partB.tasks,
            notes = partB.notes,
            advisorMessages = partB.advisorMessages,
            dncEntries = extras.first.first,
            gmailMessages = extras.first.second,
            autopilotActions = extras.second.first,
            perkLeads = extras.second.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WorkspaceSnapshot())

    val activeProject: StateFlow<Project?> = combine(workspace, selectedProjectId) { ws, selId ->
        if (selId != null) ws.projects.firstOrNull { it.id == selId }
        else ws.projects.firstOrNull { !it.archived } ?: ws.projects.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val analytics: StateFlow<DashboardAnalytics> = combine(workspace, selectedProjectId, preferences) { ws, selId, prefs ->
        AnalyticsEngine.compute(
            allProjects = ws.projects,
            selectedProjectId = selId,
            allStages = ws.stages,
            allInvestors = ws.investors,
            allEvents = ws.stageEvents,
            allRecipients = ws.recipients,
            allMeetings = ws.meetings,
            allTasks = ws.tasks,
            fallbackSlaDays = prefs.followUpReminderDays.toLong()
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        AnalyticsEngine.compute(null.orEmpty(), null, emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    )

    // AI States
    private val _matchState = MutableStateFlow<AsyncUiState<List<AiInvestorMatch>>>(AsyncUiState.Idle)
    val matchState: StateFlow<AsyncUiState<List<AiInvestorMatch>>> = _matchState.asStateFlow()

    private val _draftTemplateState = MutableStateFlow<AsyncUiState<Pair<String, String>>>(AsyncUiState.Idle)
    val draftTemplateState: StateFlow<AsyncUiState<Pair<String, String>>> = _draftTemplateState.asStateFlow()

    private val _briefingState = MutableStateFlow<AsyncUiState<String>>(AsyncUiState.Idle)
    val briefingState: StateFlow<AsyncUiState<String>> = _briefingState.asStateFlow()

    private val _chatStreamingState = MutableStateFlow<AsyncUiState<String>>(AsyncUiState.Idle)
    val chatStreamingState: StateFlow<AsyncUiState<String>> = _chatStreamingState.asStateFlow()

    private val _preCallBriefState = MutableStateFlow<AsyncUiState<String>>(AsyncUiState.Idle)
    val preCallBriefState: StateFlow<AsyncUiState<String>> = _preCallBriefState.asStateFlow()

    private val _projectSuggestionState = MutableStateFlow<AsyncUiState<ProjectSuggestion>>(AsyncUiState.Idle)
    val projectSuggestionState: StateFlow<AsyncUiState<ProjectSuggestion>> = _projectSuggestionState.asStateFlow()

    private val _autopilotAuditState = MutableStateFlow<AsyncUiState<AutopilotAuditResult>>(AsyncUiState.Idle)
    val autopilotAuditState: StateFlow<AsyncUiState<AutopilotAuditResult>> = _autopilotAuditState.asStateFlow()

    private val _autopilotDrafts = MutableStateFlow<List<AutopilotEmailDraft>>(emptyList())
    val autopilotDrafts: StateFlow<List<AutopilotEmailDraft>> = _autopilotDrafts.asStateFlow()

    private val _gmailSyncing = MutableStateFlow(false)
    val gmailSyncing: StateFlow<Boolean> = _gmailSyncing.asStateFlow()

    private val _gmailDraftReplyState = MutableStateFlow<AsyncUiState<Pair<String, String>>>(AsyncUiState.Idle)
    val gmailDraftReplyState: StateFlow<AsyncUiState<Pair<String, String>>> = _gmailDraftReplyState.asStateFlow()

    private val _perkSearchState = MutableStateFlow<AsyncUiState<List<PerkLead>>>(AsyncUiState.Idle)
    val perkSearchState: StateFlow<AsyncUiState<List<PerkLead>>> = _perkSearchState.asStateFlow()

    private val _perkOutreachState = MutableStateFlow<AsyncUiState<PerkOutreachPack>>(AsyncUiState.Idle)
    val perkOutreachState: StateFlow<AsyncUiState<PerkOutreachPack>> = _perkOutreachState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(analytics, workspace, activeProject) { an, ws, proj ->
                val currency = proj?.currency ?: "USD"
                val pct = if (an.totalTargetRaise <= 0.0) 0 else ((an.totalRaised / an.totalTargetRaise) * 100.0).toInt().coerceIn(0, 100)
                WidgetSnapshotData(
                    raisedLabel = AnalyticsEngine.formatCompactMoney(an.totalRaised, currency),
                    goalPctLabel = "$pct% goal",
                    targetSubLabel = "of ${AnalyticsEngine.formatCompactMoney(an.totalTargetRaise, currency)} target",
                    unreadInbox = ws.gmailMessages.count { it.unread },
                    elite90Count = ws.investors.count { it.fitScore >= 90L },
                    perksCount = ws.perkLeads.size
                )
            }.collect { data ->
                runCatching { PitchFlowWidgetUpdater.saveAndRefresh(appContext, data) }
            }
        }
    }

    fun selectProject(projectId: String?) {
        _selectedProjectId.value = projectId
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun notify(message: String) {
        _snackMessages.tryEmit(message)
    }

    fun clearProjectSuggestion() {
        _projectSuggestionState.value = AsyncUiState.Idle
    }

    fun clearGmailReplyState() {
        _gmailDraftReplyState.value = AsyncUiState.Idle
    }

    fun clearPerkOutreachState() {
        _perkOutreachState.value = AsyncUiState.Idle
    }

    fun searchFreePartsAndPerks(query: String, category: PerkCategory?) {
        viewModelScope.launch {
            _perkSearchState.value = AsyncUiState.Loading
            try {
                val results = aiRepository.searchFreePartsAndPerks(
                    query = query,
                    categoryFilter = category,
                    project = activeProject.value,
                    profile = profile.value
                )
                _perkSearchState.value = AsyncUiState.Success(results)
                notify("Found ${results.size} free tech leads")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Perk search failed", e)
                _perkSearchState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Couldn't search free tech."))
            }
        }
    }

    fun generatePerkOutreach(lead: PerkLead) {
        viewModelScope.launch {
            _perkOutreachState.value = AsyncUiState.Loading
            try {
                val pack = aiRepository.generatePerkOutreachPack(lead, activeProject.value, profile.value)
                _perkOutreachState.value = AsyncUiState.Success(pack)
                if (lead.id.isNotBlank()) {
                    repository.updatePerkLeadOutreach(lead.id, pack)
                }
                notify("Outreach drafted for ${lead.companyName}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Perk outreach failed", e)
                _perkOutreachState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Draft failed."))
            }
        }
    }

    fun savePerkLead(lead: PerkLead, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.savePerkLead(lead.copy(projectId = lead.projectId.ifBlank { activeProject.value?.id.orEmpty() }))
                .onSuccess { id ->
                    notify("Saved ${lead.companyName}")
                    onSaved(id)
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to save lead." }
        }
    }

    fun updatePerkLeadStatus(leadId: String, status: PerkLeadStatus) {
        viewModelScope.launch {
            repository.updatePerkLeadStatus(leadId, status)
                .onSuccess { notify("Marked ${status.label}") }
                .onFailure { _errorMessage.value = it.message ?: "Update failed." }
        }
    }

    fun deletePerkLead(leadId: String) {
        viewModelScope.launch {
            repository.deletePerkLead(leadId)
                .onSuccess { notify("Removed lead") }
                .onFailure { _errorMessage.value = it.message ?: "Delete failed." }
        }
    }

    // --- Projects ---
    fun createProject(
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
        attachedFileNames: String = "",
        attachedDocsSummary: String = "",
        attachedImageCount: Long = 0L,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.createProject(
                name, roundType, targetRaise, currency, industryFocus, stage,
                geography, thesisSummary, tractionSummary, followUpSlaDays,
                attachedFileNames, attachedDocsSummary, attachedImageCount
            )
            res.onSuccess { id ->
                _selectedProjectId.value = id
                notify("Created project \"$name\"")
                onCreated(id)
            }.onFailure { _errorMessage.value = it.message ?: "Failed to create project." }
        }
    }

    fun suggestProjectFromAttachments(
        notes: String,
        attachments: List<ProjectAttachmentDraft>,
        bitmaps: List<Bitmap>
    ) {
        viewModelScope.launch {
            _projectSuggestionState.value = AsyncUiState.Loading
            try {
                val suggestion = aiRepository.suggestProjectFromAttachments(notes, attachments, bitmaps)
                _projectSuggestionState.value = AsyncUiState.Success(suggestion)
                notify("AI suggested \"${suggestion.suggestedName}\"")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Project suggestion failed", e)
                _projectSuggestionState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Couldn't analyze project files."))
            }
        }
    }

    fun updateProjectDetails(project: Project) {
        viewModelScope.launch {
            repository.updateProjectDetails(project)
                .onSuccess { notify("Project details updated") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update project." }
        }
    }

    fun setProjectArchived(project: Project, archived: Boolean) {
        viewModelScope.launch {
            repository.setProjectArchived(project.id, archived)
                .onSuccess {
                    if (archived && _selectedProjectId.value == project.id) {
                        _selectedProjectId.value = null
                    }
                    notify(if (archived) "Archived \"${project.name}\"" else "Restored \"${project.name}\"")
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update project status." }
        }
    }

    fun deleteProjectCascade(project: Project) {
        viewModelScope.launch {
            repository.deleteProjectCascade(project.id)
                .onSuccess {
                    if (_selectedProjectId.value == project.id) {
                        _selectedProjectId.value = null
                    }
                    notify("Deleted \"${project.name}\"")
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to delete project." }
        }
    }

    fun saveProjectMemo(projectId: String, memo: String) {
        viewModelScope.launch {
            repository.updateProjectMemo(projectId, memo)
                .onSuccess { notify("Investment memo saved") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to save memo." }
        }
    }

    // --- Stages ---
    fun addStage(projectId: String, label: String, kind: StageKind, colorToken: String) {
        viewModelScope.launch {
            val pos = workspace.value.stages.count { it.projectId == projectId && !it.archived }.toLong()
            repository.addStage(projectId, label, pos, kind, colorToken)
                .onSuccess { notify("Added stage \"$label\"") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to add stage." }
        }
    }

    fun updateStage(stage: PipelineStage, newLabel: String, newKind: StageKind, archived: Boolean) {
        viewModelScope.launch {
            val activeInStage = workspace.value.investors.count { it.stageId == stage.id }
            if (archived && activeInStage > 0) {
                notify("Move $activeInStage investor(s) out of ${stage.label} before archiving.")
                return@launch
            }
            repository.updateStage(stage.id, newLabel, stage.position, newKind, archived)
                .onSuccess { notify(if (archived) "Archived ${stage.label}" else "Updated $newLabel") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update stage." }
        }
    }

    fun moveStageOrder(stage: PipelineStage, delta: Int) {
        val list = workspace.value.stages
            .filter { it.projectId == stage.projectId && !it.archived }
            .sortedBy { it.position }
            .toMutableList()
        val idx = list.indexOfFirst { it.id == stage.id }
        val target = idx + delta
        if (idx == -1 || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        viewModelScope.launch {
            repository.reorderStages(list)
                .onFailure { _errorMessage.value = it.message ?: "Failed to reorder stages." }
        }
    }

    // --- Investors ---
    fun addInvestor(investor: Investor, stageLabel: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val exists = workspace.value.investors.any {
                it.projectId == investor.projectId &&
                    it.firmName.trim().equals(investor.firmName.trim(), ignoreCase = true) &&
                    (investor.email.isBlank() || it.email.trim().equals(investor.email.trim(), ignoreCase = true))
            }
            if (exists) {
                notify("${investor.firmName} is already in this project pipeline.")
                return@launch
            }
            repository.addInvestor(investor, stageLabel)
                .onSuccess {
                    notify("Added ${investor.firmName} to $stageLabel")
                    onDone()
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to add investor." }
        }
    }

    fun moveInvestorStage(investor: Investor, toStage: PipelineStage) {
        viewModelScope.launch {
            repository.moveInvestorStage(investor, toStage)
                .onSuccess { notify("Moved ${investor.firmName} → ${toStage.label}") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to move investor." }
        }
    }

    fun updateCommitment(investorId: String, status: CommitmentStatus, amount: Double) {
        viewModelScope.launch {
            repository.updateInvestorCommitment(investorId, status, amount)
                .onSuccess { notify("Updated commitment to ${status.name}") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update commitment." }
        }
    }

    fun updateResponse(investorId: String, status: ResponseStatus) {
        viewModelScope.launch {
            repository.updateInvestorResponse(investorId, status)
                .onSuccess { notify("Response tagged ${status.name}") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update response." }
        }
    }

    fun toggleInvestorDnc(investor: Investor, dnc: Boolean) {
        viewModelScope.launch {
            repository.updateInvestorDnc(investor.id, investor.email, dnc)
                .onSuccess { notify(if (dnc) "${investor.firmName} added to DNC" else "${investor.firmName} removed from DNC") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update DNC." }
        }
    }

    fun deleteInvestor(investor: Investor, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteInvestor(investor.id)
                .onSuccess {
                    notify("Removed ${investor.firmName}")
                    onDeleted()
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to remove investor." }
        }
    }

    fun bulkMoveInvestors(investors: List<Investor>, toStage: PipelineStage) {
        if (investors.isEmpty()) return
        viewModelScope.launch {
            var moved = 0
            investors.forEach { inv ->
                if (inv.stageId != toStage.id) {
                    repository.moveInvestorStage(inv, toStage).onSuccess { moved++ }
                }
            }
            notify("Moved $moved investor(s) → ${toStage.label}")
        }
    }

    fun bulkMarkDnc(investors: List<Investor>) {
        if (investors.isEmpty()) return
        viewModelScope.launch {
            var updated = 0
            investors.forEach { inv ->
                if (!inv.doNotContact) {
                    repository.updateInvestorDnc(inv.id, inv.email, true).onSuccess { updated++ }
                }
            }
            notify("Marked $updated investor(s) as Do Not Contact")
        }
    }

    fun bulkDeleteInvestors(investors: List<Investor>) {
        if (investors.isEmpty()) return
        viewModelScope.launch {
            var deleted = 0
            investors.forEach { inv ->
                repository.deleteInvestor(inv.id).onSuccess { deleted++ }
            }
            notify("Deleted $deleted investor(s)")
        }
    }

    fun mergeDuplicateInvestors(primary: Investor, others: List<Investor>) {
        if (others.isEmpty()) return
        viewModelScope.launch {
            val merged = DuplicateDetector.buildMergedRecord(primary, others)
            repository.updateInvestor(merged)
                .onSuccess {
                    var removed = 0
                    others.forEach { dup ->
                        repository.deleteInvestor(dup.id).onSuccess { removed++ }
                    }
                    notify("Merged ${removed + 1} records into ${primary.firmName}")
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to merge duplicate records." }
        }
    }

    // --- Bulk Campaigns & Tracking ---
    fun launchCampaign(
        projectId: String,
        name: String,
        subjectTemplate: String,
        bodyTemplate: String,
        optOutLine: String,
        dailyCap: Long,
        targetInvestors: List<Investor>,
        markSent: Boolean,
        onComplete: () -> Unit = {}
    ) {
        val dncEmails = workspace.value.dncEntries.map { it.email.lowercase() }.toSet()
        val safeTargets = targetInvestors.filter { !it.doNotContact && it.email.lowercase() !in dncEmails }
            .take(dailyCap.toInt())
        if (safeTargets.isEmpty()) {
            notify("No eligible investors (check DNC list or select recipients).")
            return
        }
        val proj = workspace.value.projects.firstOrNull { it.id == projectId }
        val drafts = safeTargets.map { inv ->
            val firstName = inv.contactName.trim().substringBefore(" ").ifEmpty { "there" }
            val thesisHook = inv.pastInvestments.split(",").firstOrNull()?.trim()
                ?.takeIf { it.isNotEmpty() }?.let { "your backing of $it" }
                ?: "your focus on ${inv.industryFocus.ifEmpty { proj?.industryFocus ?: "our space" }}"
            val subj = subjectTemplate
                .replace("{{first_name}}", firstName)
                .replace("{{firm}}", inv.firmName)
                .replace("{{project_name}}", proj?.name ?: "our startup")
                .replace("{{thesis_hook}}", thesisHook)
            val bodyBase = bodyTemplate
                .replace("{{first_name}}", firstName)
                .replace("{{firm}}", inv.firmName)
                .replace("{{project_name}}", proj?.name ?: "our startup")
                .replace("{{thesis_hook}}", thesisHook)
            val fullBody = if (optOutLine.isNotBlank()) "$bodyBase\n\n—\n$optOutLine" else bodyBase
            inv to (subj to fullBody)
        }
        viewModelScope.launch {
            repository.createCampaignWithRecipients(
                projectId, name, subjectTemplate, bodyTemplate, optOutLine, dailyCap, drafts, markSent
            ).onSuccess {
                notify(
                    if (markSent) "Logged campaign \"$name\" to ${drafts.size} investor(s)"
                    else "Saved draft campaign \"$name\" (${drafts.size} recipients)"
                )
                onComplete()
            }.onFailure { _errorMessage.value = it.message ?: "Failed to save campaign." }
        }
    }

    fun updateRecipientEvent(
        recipient: CampaignRecipient,
        deliveryStatus: DeliveryStatus? = null,
        opened: Boolean? = null,
        clicked: Boolean? = null,
        responseStatus: ResponseStatus? = null
    ) {
        viewModelScope.launch {
            repository.updateRecipientTracking(recipient, deliveryStatus, opened, clicked, responseStatus)
                .onSuccess { notify("Updated tracking for ${recipient.firmName}") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update tracking." }
        }
    }

    // --- Meetings, Tasks, Notes, DNC ---
    fun scheduleMeeting(meeting: Meeting, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addMeeting(meeting)
                .onSuccess {
                    notify("Scheduled \"${meeting.title}\"")
                    onDone()
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to schedule meeting." }
        }
    }

    fun updateMeetingOutcome(meetingId: String, status: MeetingStatus, outcome: String, notes: String) {
        viewModelScope.launch {
            repository.updateMeetingOutcome(meetingId, status, outcome, notes)
                .onSuccess { notify("Meeting updated") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update meeting." }
        }
    }

    fun addTask(projectId: String, investorId: String, investorName: String, title: String, dueAtEpochMs: Long, priority: TaskPriority, notes: String = "") {
        viewModelScope.launch {
            val newTask = FollowUpTask(
                projectId = projectId,
                investorId = investorId,
                investorName = investorName,
                title = title,
                dueAtEpochMs = dueAtEpochMs,
                priority = priority.name,
                notes = notes
            )
            repository.addTask(newTask).onSuccess { taskId ->
                val prefs = preferences.value
                FollowUpScheduler.scheduleTaskReminder(
                    context = appContext,
                    task = newTask.copy(id = taskId),
                    notificationsEnabled = prefs.notificationsEnabled,
                    respectQuietHours = prefs.quietHoursEnabled
                )
                notify(
                    if (prefs.notificationsEnabled) "Follow-up scheduled with reminder"
                    else "Follow-up task added (notifications off)"
                )
            }.onFailure { _errorMessage.value = it.message ?: "Failed to add task." }
        }
    }

    fun toggleTask(task: FollowUpTask) {
        viewModelScope.launch {
            val nextCompleted = !task.completed
            repository.toggleTaskCompleted(task.id, nextCompleted)
                .onSuccess {
                    if (nextCompleted) {
                        FollowUpScheduler.cancelTaskReminder(appContext, task.id)
                    } else {
                        val prefs = preferences.value
                        FollowUpScheduler.scheduleTaskReminder(
                            context = appContext,
                            task = task.copy(completed = false),
                            notificationsEnabled = prefs.notificationsEnabled,
                            respectQuietHours = prefs.quietHoursEnabled
                        )
                    }
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to update task." }
        }
    }

    fun snoozeTaskByDays(task: FollowUpTask, days: Int) {
        viewModelScope.launch {
            val newDue = maxOf(System.currentTimeMillis(), task.dueAtEpochMs) + days * 86_400_000L
            repository.snoozeTask(task.id, newDue)
                .onSuccess {
                    val prefs = preferences.value
                    FollowUpScheduler.scheduleTaskReminder(
                        context = appContext,
                        task = task.copy(dueAtEpochMs = newDue),
                        notificationsEnabled = prefs.notificationsEnabled,
                        respectQuietHours = prefs.quietHoursEnabled
                    )
                    notify("Snoozed task +${days}d · reminder updated")
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to snooze task." }
        }
    }

    fun rescheduleTask(task: FollowUpTask, newDueAtEpochMs: Long, priority: TaskPriority, notes: String) {
        viewModelScope.launch {
            repository.updateTaskSchedule(task.id, newDueAtEpochMs, priority, notes)
                .onSuccess {
                    val prefs = preferences.value
                    FollowUpScheduler.scheduleTaskReminder(
                        context = appContext,
                        task = task.copy(dueAtEpochMs = newDueAtEpochMs, priority = priority.name, notes = notes),
                        notificationsEnabled = prefs.notificationsEnabled,
                        respectQuietHours = prefs.quietHoursEnabled
                    )
                    notify("Updated follow-up schedule & reminder")
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to reschedule task." }
        }
    }

    fun deleteTask(task: FollowUpTask) {
        viewModelScope.launch {
            repository.deleteTask(task.id)
                .onSuccess {
                    FollowUpScheduler.cancelTaskReminder(appContext, task.id)
                    notify("Follow-up task removed")
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to delete task." }
        }
    }

    fun scheduleUnresponsiveFollowUp(
        info: UnresponsiveInvestorInfo,
        dueAtEpochMs: Long = defaultTomorrowNineAmMs(),
        priority: TaskPriority = if (info.daysSinceContact >= info.slaDays * 2) TaskPriority.HIGH else TaskPriority.MEDIUM
    ) {
        val inv = info.investor
        val name = inv.contactName.ifEmpty { inv.firmName }
        val title = "Follow up with $name (${inv.firmName}) — ${info.daysSinceContact}d awaiting reply"
        val note = "Auto-scheduled after ${info.daysSinceContact} days without response (SLA: ${info.slaDays}d)."
        addTask(inv.projectId, inv.id, name, title, dueAtEpochMs, priority, note)
    }

    fun autoScheduleAllUnresponsive(
        items: List<UnresponsiveInvestorInfo>,
        dueAtEpochMs: Long = defaultTomorrowNineAmMs()
    ) {
        val missing = items.filter { !it.hasOpenTask }
        if (missing.isEmpty()) {
            notify("All unresponsive investors already have scheduled follow-ups.")
            return
        }
        viewModelScope.launch {
            var scheduled = 0
            val prefs = preferences.value
            missing.forEachIndexed { idx, info ->
                val inv = info.investor
                val name = inv.contactName.ifEmpty { inv.firmName }
                val staggeredDue = dueAtEpochMs + (idx * 30L * 60_000L)
                val priority = if (info.daysSinceContact >= info.slaDays * 2) TaskPriority.HIGH else TaskPriority.MEDIUM
                val newTask = FollowUpTask(
                    projectId = inv.projectId,
                    investorId = inv.id,
                    investorName = name,
                    title = "Follow up with $name (${inv.firmName}) — ${info.daysSinceContact}d awaiting reply",
                    dueAtEpochMs = staggeredDue,
                    priority = priority.name,
                    notes = "Auto-scheduled after ${info.daysSinceContact} days without response (SLA: ${info.slaDays}d)."
                )
                repository.addTask(newTask).onSuccess { id ->
                    FollowUpScheduler.scheduleTaskReminder(
                        context = appContext,
                        task = newTask.copy(id = id),
                        notificationsEnabled = prefs.notificationsEnabled,
                        respectQuietHours = prefs.quietHoursEnabled
                    )
                    scheduled++
                }
            }
            notify("Scheduled $scheduled follow-up task(s) with reminders")
        }
    }

    fun sendTestReminderNotification() {
        val unresponsive = analytics.value.unresponsiveDetails
        val posted = if (unresponsive.isNotEmpty()) {
            val preview = unresponsive.take(4).map { info ->
                val name = info.investor.contactName.ifEmpty { info.investor.firmName }
                "$name (${info.investor.firmName}) · ${info.daysSinceContact}d no reply"
            }
            NotificationHelper.showUnresponsiveDigest(
                context = appContext,
                count = unresponsive.size,
                previewLines = preview,
                singleInvestorId = unresponsive.singleOrNull()?.investor?.id,
                singleProjectId = unresponsive.singleOrNull()?.investor?.projectId
            )
        } else {
            NotificationHelper.showTaskReminder(
                context = appContext,
                taskId = "test_preview",
                title = "Your scheduled follow-up reminders will appear like this.",
                investorName = activeProject.value?.name ?: "Sample Investor",
                investorId = "",
                projectId = activeProject.value?.id.orEmpty(),
                priority = TaskPriority.HIGH.name
            )
        }
        notify(
            if (posted) "Reminder notification sent!"
            else "Enable notifications in Android settings to receive alerts."
        )
    }

    fun checkUnresponsiveNow() {
        FollowUpScheduler.triggerImmediateUnresponsiveScan(appContext)
        notify("Scanning pipeline for unresponsive investors…")
    }

    fun addNote(projectId: String, investorId: String, body: String) {
        viewModelScope.launch {
            repository.addNote(projectId, investorId, body)
                .onSuccess { notify("Note saved") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to save note." }
        }
    }

    fun addDnc(email: String, reason: String) {
        viewModelScope.launch {
            repository.addDncEntry(email, reason)
                .onSuccess { notify("Added $email to DNC blocklist") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to add DNC entry." }
        }
    }

    fun removeDnc(id: String) {
        viewModelScope.launch {
            repository.removeDncEntry(id)
                .onSuccess { notify("Removed from DNC blocklist") }
                .onFailure { _errorMessage.value = it.message ?: "Failed to remove DNC entry." }
        }
    }

    fun importCsvInvestors(investors: List<Investor>, projectId: String) {
        val entryStage = workspace.value.stages
            .filter { it.projectId == projectId && !it.archived }
            .minByOrNull { it.position }
        if (entryStage == null) {
            notify("Create a pipeline stage first before importing.")
            return
        }
        viewModelScope.launch {
            repository.bulkImportInvestors(investors, entryStage)
                .onSuccess { count -> notify("Imported $count investor(s) into ${entryStage.label}") }
                .onFailure { _errorMessage.value = it.message ?: "CSV import failed." }
        }
    }

    // --- Preferences ---
    fun updateDailySendLimit(limit: Int) = viewModelScope.launch { prefsManager.updateDailySendLimit(limit) }
    fun updateOptOutLine(line: String) = viewModelScope.launch { prefsManager.updateOptOutLine(line) }
    fun updateFollowUpDays(days: Int) = viewModelScope.launch {
        prefsManager.updateFollowUpDays(days)
        notify("Default follow-up SLA set to ${days}d")
    }
    fun updateNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsManager.updateNotificationsEnabled(enabled)
        FollowUpScheduler.syncPeriodicUnresponsiveScan(
            appContext,
            enabled = enabled,
            cadenceHours = preferences.value.reminderCadenceHours.toLong()
        )
    }
    fun updateMeetingReminders(enabled: Boolean) = viewModelScope.launch { prefsManager.updateMeetingReminders(enabled) }
    fun updateQuietHoursEnabled(enabled: Boolean) = viewModelScope.launch { prefsManager.updateQuietHoursEnabled(enabled) }
    fun updateReminderCadenceHours(hours: Int) = viewModelScope.launch {
        prefsManager.updateReminderCadenceHours(hours)
        FollowUpScheduler.syncPeriodicUnresponsiveScan(
            appContext,
            enabled = preferences.value.notificationsEnabled,
            cadenceHours = hours.toLong()
        )
        notify("Unresponsive alert check set to every ${hours}h")
    }
    fun updateAppLockEnabled(enabled: Boolean) = viewModelScope.launch { prefsManager.updateAppLockEnabled(enabled) }
    fun updateNfcAlwaysReady(enabled: Boolean) = viewModelScope.launch { prefsManager.updateNfcAlwaysReady(enabled) }
    fun markDevicePermissionsPrompted() = viewModelScope.launch { prefsManager.markDevicePermissionsPrompted() }
    fun saveAccountSummary(account: SavedAccountSummary) = viewModelScope.launch { prefsManager.upsertSavedAccount(account) }
    fun removeSavedAccount(uid: String) = viewModelScope.launch { prefsManager.removeSavedAccount(uid) }
    fun updateThemeMode(mode: String) = viewModelScope.launch { prefsManager.updateThemeMode(mode) }
    fun updateCardCustomAccentHex(hex: String) = viewModelScope.launch { prefsManager.updateCardCustomAccentHex(hex) }
    fun updateCardEventTag(tag: String) = viewModelScope.launch { prefsManager.updateCardEventTag(tag) }
    fun updateFounderAvatarPath(path: String) = viewModelScope.launch { prefsManager.updateFounderAvatarPath(path) }
    fun updateCompanyLogoPath(path: String) = viewModelScope.launch { prefsManager.updateCompanyLogoPath(path) }
    fun updateAutopilotEnabled(enabled: Boolean) = viewModelScope.launch { prefsManager.updateAutopilotEnabled(enabled) }

    fun updateFounderAvatarAsset(localPath: String, thumbBase64: String, currentProfile: FounderProfile) {
        viewModelScope.launch {
            prefsManager.updateFounderAvatarPath(localPath)
            if (thumbBase64.isNotBlank()) {
                repository.upsertProfile(currentProfile.copy(founderAvatarThumbB64 = thumbBase64))
            }
        }
    }

    fun updateCompanyLogoAsset(localPath: String, thumbBase64: String, currentProfile: FounderProfile) {
        viewModelScope.launch {
            prefsManager.updateCompanyLogoPath(localPath)
            if (thumbBase64.isNotBlank()) {
                repository.upsertProfile(currentProfile.copy(companyLogoThumbB64 = thumbBase64))
            }
        }
    }

    fun deleteAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllUserData()
                .onSuccess {
                    runCatching { prefsManager.clearAllScopedData() }
                    notify("All account data deleted")
                    onDone()
                }
                .onFailure { _errorMessage.value = it.message ?: "Failed to delete data." }
        }
    }

    // --- Founder Profile, Digital Card & Onboarding ---
    fun saveFounderProfile(updated: FounderProfile) {
        viewModelScope.launch {
            repository.upsertProfile(updated)
                .onFailure { _errorMessage.value = it.message ?: "Failed to save profile." }
        }
    }

    fun completeOnboarding(
        updatedProfile: FounderProfile,
        roundInput: OnboardingRoundInput?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = repository.upsertProfile(updatedProfile.copy(onboardingCompleted = true))
            saved.onFailure {
                _errorMessage.value = it.message ?: "Failed to save founder profile."
            }
            if (roundInput != null && roundInput.name.isNotBlank()) {
                repository.createProject(
                    name = roundInput.name,
                    roundType = roundInput.roundType,
                    targetRaise = roundInput.targetRaise,
                    currency = roundInput.currency,
                    industryFocus = roundInput.industryFocus,
                    stage = roundInput.roundType,
                    geography = roundInput.geography,
                    thesisSummary = roundInput.thesisSummary,
                    tractionSummary = roundInput.tractionSummary,
                    followUpSlaDays = roundInput.followUpSlaDays,
                    attachedFileNames = roundInput.attachedFileNames,
                    attachedDocsSummary = roundInput.attachedDocsSummary,
                    attachedImageCount = roundInput.attachedImageCount
                ).onSuccess { newId ->
                    _selectedProjectId.value = newId
                    notify("Welcome! Created \"${roundInput.name}\"")
                }.onFailure {
                    _errorMessage.value = it.message ?: "Profile saved, but couldn't create round."
                }
            } else {
                notify("Welcome to PitchFlow!")
            }
            onComplete()
        }
    }

    fun addScannedContactToPipeline(contact: ScannedContact) {
        val project = activeProject.value
        if (project == null) {
            notify("Create a fundraising project first to save scanned contacts.")
            return
        }
        val entryStage = workspace.value.stages
            .filter { it.projectId == project.id && !it.archived }
            .minByOrNull { it.position }
        if (entryStage == null) {
            notify("Add a pipeline stage first to save scanned contacts.")
            return
        }
        val eventTag = preferences.value.cardEventTag.trim()
        val inv = Investor(
            projectId = project.id,
            firmName = contact.firmName.ifBlank { contact.fullName },
            contactName = contact.fullName,
            email = contact.email,
            role = contact.role,
            websiteUrl = contact.websiteUrl,
            stageId = entryStage.id,
            notesSummary = buildString {
                if (eventTag.isNotBlank()) appendLine("Event: $eventTag")
                if (contact.phone.isNotBlank()) appendLine("Phone: ${contact.phone}")
                if (contact.note.isNotBlank()) append(contact.note)
            }.trim(),
            sourceLabel = if (eventTag.isNotBlank()) "NFC · $eventTag" else "NFC Scan"
        )
        addInvestor(inv, entryStage.label)
    }

    // --- Live Gmail OAuth Sync ---
    fun connectGmailWithAuthorizedToken(accessToken: String, expectedEmail: String) {
        val clean = accessToken.trim()
        if (clean.isBlank()) {
            notify("Google did not return a Gmail access token.")
            return
        }
        viewModelScope.launch {
            _gmailSyncing.value = true
            val resolvedEmail = GmailService.fetchProfileEmail(clean).getOrElse { expectedEmail.trim() }
            val finalEmail = resolvedEmail.ifBlank { expectedEmail.trim() }
            prefsManager.updateGmailSession(clean, finalEmail)
            profile.value?.let { prof ->
                repository.upsertProfile(prof.copy(gmailConnected = true, gmailEmail = finalEmail))
            }
            notify("Connected Gmail: ${finalEmail.ifBlank { "Google Account" }}")
            syncGmailInboxInternal(clean)
        }
    }

    fun connectGmailWithToken(accessToken: String) {
        val clean = accessToken.trim()
        if (clean.isBlank()) {
            notify("Paste a valid Gmail OAuth access token first.")
            return
        }
        viewModelScope.launch {
            _gmailSyncing.value = true
            GmailService.fetchProfileEmail(clean)
                .onSuccess { emailAddr ->
                    prefsManager.updateGmailSession(clean, emailAddr)
                    profile.value?.let { prof ->
                        repository.upsertProfile(prof.copy(gmailConnected = true, gmailEmail = emailAddr))
                    }
                    notify("Connected Gmail: $emailAddr")
                    syncGmailInboxInternal(clean)
                }
                .onFailure { err ->
                    _gmailSyncing.value = false
                    _errorMessage.value = err.message ?: "Could not verify Gmail OAuth token."
                }
        }
    }

    fun syncGmailInbox() {
        val token = preferences.value.gmailAccessToken
        if (token.isBlank()) {
            notify("Connect Gmail OAuth first to sync your live inbox.")
            return
        }
        viewModelScope.launch {
            syncGmailInboxInternal(token)
        }
    }

    private suspend fun syncGmailInboxInternal(accessToken: String) {
        _gmailSyncing.value = true
        val investors = workspace.value.investors
        GmailService.fetchRecentMessages(accessToken, investors, maxResults = 25)
            .onSuccess { messages ->
                repository.upsertGmailMessages(messages)
                // Auto-tag matching investors with detected reply status
                val byId = investors.associateBy { it.id }
                var tagged = 0
                messages.filter { it.direction == "INBOUND" && it.matchedInvestorId.isNotBlank() }
                    .forEach { msg ->
                        val inv = byId[msg.matchedInvestorId] ?: return@forEach
                        val newResp = when (msg.sentimentTag) {
                            "POSITIVE" -> ResponseStatus.POSITIVE
                            "QUESTION" -> ResponseStatus.QUESTION
                            "PASS" -> ResponseStatus.PASS
                            "OOO" -> ResponseStatus.OOO
                            else -> null
                        }
                        if (newResp != null && inv.responseStatus != newResp.name) {
                            repository.updateInvestorResponse(inv.id, newResp)
                            tagged++
                        }
                    }
                notify("Synced ${messages.size} Gmail messages" + if (tagged > 0) " · updated $tagged investor(s)" else "")
            }
            .onFailure { err ->
                _errorMessage.value = err.message ?: "Gmail inbox sync failed."
            }
        _gmailSyncing.value = false
    }

    fun disconnectGmail() {
        viewModelScope.launch {
            prefsManager.clearGmailSession()
            profile.value?.let { prof ->
                repository.upsertProfile(prof.copy(gmailConnected = false, gmailEmail = ""))
            }
            notify("Disconnected Gmail account")
        }
    }

    fun sendGmailEmail(
        toEmail: String,
        subject: String,
        body: String,
        threadId: String = "",
        onSent: () -> Unit = {}
    ) {
        val token = preferences.value.gmailAccessToken
        if (token.isBlank()) {
            notify("Connect Gmail OAuth first to send live emails.")
            return
        }
        viewModelScope.launch {
            _gmailSyncing.value = true
            GmailService.sendEmail(token, toEmail, subject, body, threadId)
                .onSuccess { msgId ->
                    val matched = workspace.value.investors.firstOrNull {
                        it.email.equals(toEmail.trim(), ignoreCase = true)
                    }
                    val outbound = GmailMessageRecord(
                        id = msgId.ifBlank { "sent_${System.currentTimeMillis()}" },
                        gmailMessageId = msgId,
                        gmailThreadId = threadId,
                        fromEmail = preferences.value.gmailConnectedEmail,
                        fromName = profile.value?.fullName.orEmpty(),
                        toEmail = toEmail.trim(),
                        subject = subject,
                        snippet = body.take(180),
                        bodyPreview = body.take(4000),
                        direction = "OUTBOUND",
                        matchedInvestorId = matched?.id.orEmpty(),
                        matchedInvestorName = matched?.let { it.contactName.ifBlank { it.firmName } }.orEmpty(),
                        unread = false,
                        receivedAtMs = System.currentTimeMillis(),
                        sentimentTag = "NEUTRAL"
                    )
                    repository.upsertGmailMessages(listOf(outbound))
                    _autopilotDrafts.value = _autopilotDrafts.value.filterNot {
                        it.toEmail.equals(toEmail, ignoreCase = true) && it.subject == subject
                    }
                    notify("Sent email to $toEmail")
                    onSent()
                }
                .onFailure { err ->
                    _errorMessage.value = err.message ?: "Failed to send email via Gmail."
                }
            _gmailSyncing.value = false
        }
    }

    fun draftGmailReply(message: GmailMessageRecord) {
        viewModelScope.launch {
            _gmailDraftReplyState.value = AsyncUiState.Loading
            try {
                val reply = aiRepository.draftReplyForGmailMessage(
                    message = message,
                    project = activeProject.value,
                    profile = profile.value
                )
                _gmailDraftReplyState.value = AsyncUiState.Success(reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gmail reply draft failed", e)
                _gmailDraftReplyState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Failed to draft reply."))
            }
        }
    }

    // --- Full-Autopilot AI Operating Controller ---
    fun runFullAutopilotAudit() {
        val ws = workspace.value
        val activeProj = activeProject.value
        viewModelScope.launch {
            _autopilotAuditState.value = AsyncUiState.Loading
            try {
                val result = aiRepository.runFullAppAutopilotAudit(ws, profile.value, activeProj)
                val investorsById = ws.investors.associateBy { it.id }
                val stagesByProject = ws.stages.filter { !it.archived }.groupBy { it.projectId }
                var appliedCount = 0

                result.appliedActions.forEach { act ->
                    when (act.type.uppercase()) {
                        "UPDATE_SCORE" -> {
                            val inv = investorsById[act.investorId] ?: return@forEach
                            val newFit = act.value.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 100) ?: return@forEach
                            val newSuccess = act.secondaryValue.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 100) ?: inv.successRatePct.toInt()
                            repository.updateInvestor(inv.copy(fitScore = newFit.toLong(), successRatePct = newSuccess.toLong()))
                                .onSuccess {
                                    appliedCount++
                                    repository.logAutopilotAction(
                                        AutopilotActionRecord(
                                            projectId = inv.projectId,
                                            actionType = "UPDATE_SCORE",
                                            targetLabel = inv.firmName,
                                            summary = "Updated ${inv.firmName}: Fit $newFit% · Success $newSuccess%",
                                            detail = act.reason
                                        )
                                    )
                                }
                        }
                        "UPDATE_STAGE" -> {
                            val inv = investorsById[act.investorId] ?: return@forEach
                            val stage = stagesByProject[inv.projectId]?.firstOrNull {
                                it.label.contains(act.value, ignoreCase = true) || act.value.contains(it.label, ignoreCase = true)
                            } ?: return@forEach
                            if (inv.stageId != stage.id) {
                                repository.moveInvestorStage(inv, stage).onSuccess {
                                    appliedCount++
                                    repository.logAutopilotAction(
                                        AutopilotActionRecord(
                                            projectId = inv.projectId,
                                            actionType = "UPDATE_STAGE",
                                            targetLabel = inv.firmName,
                                            summary = "Moved ${inv.firmName} → ${stage.label}",
                                            detail = act.reason
                                        )
                                    )
                                }
                            }
                        }
                        "UPDATE_CONTACT" -> {
                            val inv = investorsById[act.investorId] ?: return@forEach
                            val valText = act.value.trim()
                            if (valText.contains("@")) {
                                repository.updateInvestor(inv.copy(email = valText)).onSuccess {
                                    appliedCount++
                                    repository.logAutopilotAction(
                                        AutopilotActionRecord(
                                            projectId = inv.projectId,
                                            actionType = "UPDATE_CONTACT",
                                            targetLabel = inv.firmName,
                                            summary = "Updated contact email for ${inv.firmName}",
                                            detail = act.reason
                                        )
                                    )
                                }
                            }
                        }
                        "CREATE_TASK" -> {
                            val pid = act.projectId.ifBlank { activeProj?.id.orEmpty() }
                            if (pid.isBlank() || act.value.isBlank()) return@forEach
                            val prio = runCatching { TaskPriority.valueOf(act.secondaryValue.uppercase()) }.getOrDefault(TaskPriority.MEDIUM)
                            val task = FollowUpTask(
                                projectId = pid,
                                investorId = act.investorId,
                                investorName = act.investorName,
                                title = act.value.take(180),
                                dueAtEpochMs = defaultTomorrowNineAmMs(),
                                priority = prio.name,
                                notes = "Created by AI Autopilot: ${act.reason}"
                            )
                            repository.addTask(task).onSuccess {
                                appliedCount++
                                repository.logAutopilotAction(
                                    AutopilotActionRecord(
                                        projectId = pid,
                                        actionType = "CREATE_TASK",
                                        targetLabel = act.investorName,
                                        summary = "Task: ${act.value.take(80)}",
                                        detail = act.reason
                                    )
                                )
                            }
                        }
                        "ADD_NOTE" -> {
                            val pid = act.projectId.ifBlank { investorsById[act.investorId]?.projectId ?: activeProj?.id.orEmpty() }
                            if (pid.isBlank() || act.investorId.isBlank() || act.value.isBlank()) return@forEach
                            repository.addNote(pid, act.investorId, "[AI Autopilot] ${act.value}").onSuccess {
                                appliedCount++
                                repository.logAutopilotAction(
                                    AutopilotActionRecord(
                                        projectId = pid,
                                        actionType = "ADD_NOTE",
                                        targetLabel = act.investorName,
                                        summary = "Note added for ${act.investorName}",
                                        detail = act.reason
                                    )
                                )
                            }
                        }
                    }
                }
                _autopilotDrafts.value = result.draftEmails
                _autopilotAuditState.value = AsyncUiState.Success(result)
                notify("AI Autopilot applied $appliedCount update(s) & drafted ${result.draftEmails.size} email(s)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Autopilot audit failed", e)
                _autopilotAuditState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Autopilot audit failed."))
            }
        }
    }

    // --- AI Actions ---
    fun runInvestorMatcher(
        startupName: String,
        industry: String,
        roundStage: String,
        targetRaise: String,
        geography: String,
        traction: String,
        thesis: String
    ) {
        val activeProj = activeProject.value
        val projectId = activeProj?.id
        val prof = profile.value
        val existingFirms = workspace.value.investors
            .filter { projectId == null || it.projectId == projectId }
            .map { it.firmName }.toSet()
        viewModelScope.launch {
            _matchState.value = AsyncUiState.Loading
            try {
                val results = aiRepository.searchAndRankInvestors(
                    startupName = startupName,
                    industry = industry,
                    roundStage = roundStage,
                    targetRaise = targetRaise,
                    geography = geography,
                    traction = traction,
                    thesis = thesis,
                    founderBio = prof?.founderBio.orEmpty(),
                    founderGoals = prof?.goals.orEmpty(),
                    attachedDocsSummary = activeProj?.attachedDocsSummary.orEmpty(),
                    existingFirmNames = existingFirms
                )
                _matchState.value = AsyncUiState.Success(results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Investor matching failed", e)
                _matchState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Investor matching failed. Please try again."))
            }
        }
    }

    fun generateEmailTemplate(project: Project, tone: String) {
        viewModelScope.launch {
            _draftTemplateState.value = AsyncUiState.Loading
            try {
                val result = aiRepository.draftColdEmailTemplate(project, profile.value, tone)
                _draftTemplateState.value = AsyncUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Template draft failed", e)
                _draftTemplateState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Failed to draft email template."))
            }
        }
    }

    fun clearDraftTemplateState() {
        _draftTemplateState.value = AsyncUiState.Idle
    }

    fun generateBriefing() {
        val scopeName = activeProject.value?.takeIf { selectedProjectId.value != null }?.name ?: "All Fundraising Projects"
        val snap = analytics.value
        val unreadGmail = workspace.value.gmailMessages.count { it.unread && it.direction == "INBOUND" }
        viewModelScope.launch {
            _briefingState.value = AsyncUiState.Loading
            try {
                val script = aiRepository.generateDailyBriefingScript(scopeName, snap, unreadGmail)
                _briefingState.value = AsyncUiState.Success(script)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Briefing generation failed", e)
                _briefingState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Failed to generate daily briefing."))
            }
        }
    }

    fun generatePreCallBrief(investor: Investor, project: Project) {
        viewModelScope.launch {
            _preCallBriefState.value = AsyncUiState.Loading
            try {
                val prompt = """
                    Write a crisp pre-call brief (under 180 words) for a solo founder meeting ${investor.contactName.ifEmpty { investor.firmName }} (${investor.role}) at ${investor.firmName}.
                    Investor focus: ${investor.industryFocus}. Past investments: ${investor.pastInvestments}. Check size: ${investor.checkSizeRange}. Success rate: ${investor.successRatePct}%.
                    Warm angle: ${investor.warmIntroAngle}.
                    Startup: ${project.name} (${project.roundType}). Traction: ${project.tractionSummary}. Thesis: ${project.thesisSummary}.
                    Project files: ${project.attachedDocsSummary.take(600)}.
                    Include: 1) Key hook, 2) 3 likely tough questions, 3) Recommended ask at end of call.
                """.trimIndent()
                val text = aiRepository.generateMemoAndBrief(prompt)
                _preCallBriefState.value = AsyncUiState.Success(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pre-call brief failed", e)
                _preCallBriefState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "Failed to generate brief."))
            }
        }
    }

    fun sendAdvisorMessage(project: Project, mode: AdvisorMode, message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        val ws = workspace.value
        val history = ws.advisorMessages
            .filter { it.projectId == project.id && it.mode == mode.name }
            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        val fullContext = buildString {
            appendLine("Projects (${ws.projects.size}): " + ws.projects.take(5).joinToString { "${it.name} (${it.roundType})" })
            val top90 = ws.investors.count { it.fitScore >= 90 }
            appendLine("Investors: ${ws.investors.size} total, $top90 rated 90%+")
            ws.investors.take(12).forEach { inv ->
                appendLine("- ${inv.firmName}: fit=${inv.fitScore}%, success=${inv.successRatePct}%, resp=${inv.responseStatus}, commit=${inv.commitmentStatus}")
            }
            val unread = ws.gmailMessages.count { it.unread && it.direction == "INBOUND" }
            appendLine("Gmail Inbox (${ws.gmailMessages.size} synced, $unread unread):")
            ws.gmailMessages.sortedByDescending { it.receivedAtMs }.take(6).forEach { m ->
                appendLine("- ${m.direction} ${m.fromEmail}: \"${m.subject}\" [${m.sentimentTag}]")
            }
            val openTasks = ws.tasks.count { !it.completed }
            appendLine("Open tasks: $openTasks | Autopilot actions logged: ${ws.autopilotActions.size}")
        }
        viewModelScope.launch {
            _chatStreamingState.value = AsyncUiState.Loading
            repository.addAdvisorMessage(project.id, mode, AdvisorRole.USER, clean)
            try {
                val reply = aiRepository.sendChatMessageStreaming(
                    historyMessages = history,
                    userMessage = clean,
                    project = project,
                    mode = mode,
                    fullWorkspaceContext = fullContext,
                    onChunk = { partial -> _chatStreamingState.value = AsyncUiState.Streaming(partial) }
                )
                repository.addAdvisorMessage(project.id, mode, AdvisorRole.MODEL, reply)
                _chatStreamingState.value = AsyncUiState.Success(reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Advisor chat failed", e)
                _chatStreamingState.value = AsyncUiState.Error(formatFriendlyAiError(e.localizedMessage ?: "AI advisor failed to respond."))
            }
        }
    }
}

private fun <T> List<T>?.orEmpty(): List<T> = this ?: emptyList()

fun defaultTomorrowNineAmMs(): Long {
    val cal = java.util.Calendar.getInstance()
    cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
    cal.set(java.util.Calendar.HOUR_OF_DAY, 9)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
