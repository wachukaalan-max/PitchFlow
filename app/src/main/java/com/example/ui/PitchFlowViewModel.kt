package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdvisorMessage
import com.example.data.AdvisorMode
import com.example.data.AdvisorRole
import com.example.data.AiInvestorMatch
import com.example.data.AiRepository
import com.example.data.AnalyticsEngine
import com.example.data.AsyncUiState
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
import com.example.data.Investor
import com.example.data.InvestorNote
import com.example.data.Meeting
import com.example.data.MeetingStatus
import com.example.data.PipelineStage
import com.example.data.PitchFlowDataSource
import com.example.data.PreferencesManager
import com.example.data.Project
import com.example.data.ResponseStatus
import com.example.data.ScannedContact
import com.example.data.StageEvent
import com.example.data.StageKind
import com.example.data.TaskPriority
import com.example.data.UnresponsiveInvestorInfo
import com.example.ui.screens.OnboardingRoundInput
import com.example.notifications.FollowUpScheduler
import com.example.notifications.NotificationHelper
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
    OVERVIEW("Overview"),
    PIPELINE("Pipeline"),
    MATCH("Match"),
    OUTREACH("Outreach"),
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
    val dncEntries: List<DncEntry> = emptyList()
)

class PitchFlowViewModel(
    private val appContext: Context,
    private val repository: PitchFlowDataSource,
    private val aiRepository: AiRepository,
    private val prefsManager: PreferencesManager,
    val isDemoMode: Boolean = false
) : ViewModel() {

    init {
        NotificationHelper.ensureChannels(appContext)
        viewModelScope.launch {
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
        dncFlow
    ) { partA, partB, dnc ->
        _isLoading.value = false
        partA.copy(
            recipients = partB.recipients,
            meetings = partB.meetings,
            tasks = partB.tasks,
            notes = partB.notes,
            advisorMessages = partB.advisorMessages,
            dncEntries = dnc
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

    fun selectProject(projectId: String?) {
        _selectedProjectId.value = projectId
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun notify(message: String) {
        _snackMessages.tryEmit(message)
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
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.createProject(
                name, roundType, targetRaise, currency, industryFocus, stage,
                geography, thesisSummary, tractionSummary, followUpSlaDays
            )
            res.onSuccess { id ->
                _selectedProjectId.value = id
                notify("Created project \"$name\"")
                onCreated(id)
            }.onFailure { _errorMessage.value = it.message ?: "Failed to create project." }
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
    fun updateThemeMode(mode: String) = viewModelScope.launch { prefsManager.updateThemeMode(mode) }
    fun updateCardCustomAccentHex(hex: String) = viewModelScope.launch { prefsManager.updateCardCustomAccentHex(hex) }
    fun updateCardEventTag(tag: String) = viewModelScope.launch { prefsManager.updateCardEventTag(tag) }
    fun updateFounderAvatarPath(path: String) = viewModelScope.launch { prefsManager.updateFounderAvatarPath(path) }
    fun updateCompanyLogoPath(path: String) = viewModelScope.launch { prefsManager.updateCompanyLogoPath(path) }

    fun deleteAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllUserData()
                .onSuccess {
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
                    followUpSlaDays = roundInput.followUpSlaDays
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
        val projectId = activeProject.value?.id
        val existingFirms = workspace.value.investors
            .filter { projectId == null || it.projectId == projectId }
            .map { it.firmName }.toSet()
        viewModelScope.launch {
            _matchState.value = AsyncUiState.Loading
            try {
                val results = aiRepository.searchAndRankInvestors(
                    startupName, industry, roundStage, targetRaise, geography, traction, thesis, existingFirms
                )
                _matchState.value = AsyncUiState.Success(results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Investor matching failed", e)
                _matchState.value = AsyncUiState.Error(e.localizedMessage ?: "Investor matching failed. Please try again.")
            }
        }
    }

    fun generateEmailTemplate(project: Project, tone: String) {
        viewModelScope.launch {
            _draftTemplateState.value = AsyncUiState.Loading
            try {
                val result = aiRepository.draftColdEmailTemplate(project, tone)
                _draftTemplateState.value = AsyncUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Template draft failed", e)
                _draftTemplateState.value = AsyncUiState.Error(e.localizedMessage ?: "Failed to draft email template.")
            }
        }
    }

    fun clearDraftTemplateState() {
        _draftTemplateState.value = AsyncUiState.Idle
    }

    fun generateBriefing() {
        val scopeName = activeProject.value?.takeIf { selectedProjectId.value != null }?.name ?: "All Fundraising Projects"
        val snap = analytics.value
        viewModelScope.launch {
            _briefingState.value = AsyncUiState.Loading
            try {
                val script = aiRepository.generateDailyBriefingScript(scopeName, snap)
                _briefingState.value = AsyncUiState.Success(script)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Briefing generation failed", e)
                _briefingState.value = AsyncUiState.Error(e.localizedMessage ?: "Failed to generate daily briefing.")
            }
        }
    }

    fun generatePreCallBrief(investor: Investor, project: Project) {
        viewModelScope.launch {
            _preCallBriefState.value = AsyncUiState.Loading
            try {
                val prompt = """
                    Write a crisp pre-call brief (under 180 words) for a solo founder meeting ${investor.contactName.ifEmpty { investor.firmName }} (${investor.role}) at ${investor.firmName}.
                    Investor focus: ${investor.industryFocus}. Past investments: ${investor.pastInvestments}. Check size: ${investor.checkSizeRange}.
                    Startup: ${project.name} (${project.roundType}). Traction: ${project.tractionSummary}. Thesis: ${project.thesisSummary}.
                    Include: 1) Key hook, 2) 3 likely tough questions, 3) Recommended ask at end of call.
                """.trimIndent()
                val text = aiRepository.generateMemoAndBrief(prompt)
                _preCallBriefState.value = AsyncUiState.Success(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pre-call brief failed", e)
                _preCallBriefState.value = AsyncUiState.Error(e.localizedMessage ?: "Failed to generate brief.")
            }
        }
    }

    fun sendAdvisorMessage(project: Project, mode: AdvisorMode, message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        val history = workspace.value.advisorMessages
            .filter { it.projectId == project.id && it.mode == mode.name }
            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        viewModelScope.launch {
            _chatStreamingState.value = AsyncUiState.Loading
            repository.addAdvisorMessage(project.id, mode, AdvisorRole.USER, clean)
            try {
                val reply = aiRepository.sendChatMessageStreaming(
                    historyMessages = history,
                    userMessage = clean,
                    project = project,
                    mode = mode,
                    onChunk = { partial -> _chatStreamingState.value = AsyncUiState.Streaming(partial) }
                )
                repository.addAdvisorMessage(project.id, mode, AdvisorRole.MODEL, reply)
                _chatStreamingState.value = AsyncUiState.Success(reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Advisor chat failed", e)
                _chatStreamingState.value = AsyncUiState.Error(e.localizedMessage ?: "AI advisor failed to respond.")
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
