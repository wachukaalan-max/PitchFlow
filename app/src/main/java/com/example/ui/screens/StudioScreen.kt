package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AdvisorMessage
import com.example.data.AdvisorMode
import com.example.data.AdvisorRole
import com.example.data.AsyncUiState
import com.example.data.Campaign
import com.example.data.CampaignRecipient
import com.example.data.CsvHelper
import com.example.data.DncEntry
import com.example.data.FollowUpTask
import com.example.data.FounderPreferences
import com.example.data.Investor
import com.example.data.Meeting
import com.example.data.MeetingStatus
import com.example.data.PipelineStage
import com.example.data.Project
import com.example.data.TaskPriority
import com.example.data.UnresponsiveInvestorInfo
import com.example.data.safeTaskPriority
import com.example.notifications.NotificationHelper
import com.example.ui.components.FollowUpTaskRow
import com.example.ui.components.ScheduleFollowUpSheet
import com.example.ui.components.UnresponsiveInvestorCard
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestEmptyState
import com.example.ui.components.ZestFilterPill
import com.example.ui.components.ZestInverseCard
import com.example.ui.components.ZestOutlinedPillButton
import com.example.ui.components.ZestPillButton
import com.example.ui.components.ZestSectionHeader
import com.example.ui.components.ZestStatusBadge
import com.example.ui.defaultTomorrowNineAmMs
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSecondarySoft
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestSuccessSoft
import com.example.ui.theme.ZestSurface2
import com.example.ui.theme.ZestWarning
import com.example.ui.theme.ZestWarningSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StudioSubTab(val label: String) {
    TASKS("Tasks"),
    SCHEDULE("Schedule"),
    COACH("AI Coach"),
    CSV("CSV"),
    SETTINGS("Settings")
}

@Composable
fun StudioScreen(
    activeProject: Project?,
    stages: List<PipelineStage>,
    investors: List<Investor>,
    campaigns: List<Campaign>,
    recipients: List<CampaignRecipient>,
    meetings: List<Meeting>,
    tasks: List<FollowUpTask>,
    unresponsiveDetails: List<UnresponsiveInvestorInfo>,
    advisorMessages: List<AdvisorMessage>,
    dncEntries: List<DncEntry>,
    preferences: FounderPreferences,
    briefingState: AsyncUiState<String>,
    chatStreamingState: AsyncUiState<String>,
    userEmail: String,
    openTasksSignal: Int = 0,
    onAddTask: (String, String, String, String, Long, TaskPriority, String) -> Unit,
    onToggleTask: (FollowUpTask) -> Unit,
    onSnoozeTask: (FollowUpTask, Int) -> Unit,
    onRescheduleTask: (FollowUpTask, Long, TaskPriority, String) -> Unit,
    onDeleteTask: (FollowUpTask) -> Unit,
    onScheduleUnresponsive: (UnresponsiveInvestorInfo) -> Unit,
    onAutoScheduleAllUnresponsive: (List<UnresponsiveInvestorInfo>) -> Unit,
    onScheduleMeeting: (Meeting) -> Unit,
    onUpdateMeetingOutcome: (String, MeetingStatus, String, String) -> Unit,
    onGenerateBriefing: () -> Unit,
    onSaveMemo: (String, String) -> Unit,
    onSendAdvisorMessage: (Project, AdvisorMode, String) -> Unit,
    onImportCsvInvestors: (List<Investor>, String) -> Unit,
    onAddDnc: (String, String) -> Unit,
    onRemoveDnc: (String) -> Unit,
    onUpdateDailyLimit: (Int) -> Unit,
    onUpdateOptOut: (String) -> Unit,
    onUpdateFollowUpDays: (Int) -> Unit,
    onUpdateNotifications: (Boolean) -> Unit,
    onUpdateMeetingReminders: (Boolean) -> Unit,
    onUpdateQuietHours: (Boolean) -> Unit,
    onUpdateReminderCadence: (Int) -> Unit,
    onUpdateAppLock: (Boolean) -> Unit,
    onUpdateThemeMode: (String) -> Unit = {},
    onSendTestReminder: () -> Unit,
    onCheckUnresponsiveNow: () -> Unit,
    onNotify: (String) -> Unit,
    onOpenAiCoach: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAllData: () -> Unit
) {
    var subTab by remember { mutableStateOf(StudioSubTab.TASKS) }

    LaunchedEffect(openTasksSignal) {
        if (openTasksSignal > 0) subTab = StudioSubTab.TASKS
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioSubTab.entries.forEach { tab ->
                val badge = if (tab == StudioSubTab.TASKS && unresponsiveDetails.isNotEmpty()) " (${unresponsiveDetails.size})" else ""
                ZestFilterPill("${tab.label}$badge", subTab == tab, { subTab = tab })
            }
        }

        when (subTab) {
            StudioSubTab.TASKS -> TasksSection(
                activeProject = activeProject,
                investors = investors,
                tasks = tasks,
                unresponsiveDetails = unresponsiveDetails,
                preferences = preferences,
                onAddTask = onAddTask,
                onToggleTask = onToggleTask,
                onSnoozeTask = onSnoozeTask,
                onRescheduleTask = onRescheduleTask,
                onDeleteTask = onDeleteTask,
                onScheduleUnresponsive = onScheduleUnresponsive,
                onAutoScheduleAllUnresponsive = onAutoScheduleAllUnresponsive,
                onSendTestReminder = onSendTestReminder,
                onUpdateNotifications = onUpdateNotifications,
                onNotify = onNotify
            )
            StudioSubTab.SCHEDULE -> ScheduleSection(activeProject, investors, meetings, onScheduleMeeting, onUpdateMeetingOutcome)
            StudioSubTab.COACH -> CoachAndMemoSection(
                activeProject, advisorMessages, briefingState, chatStreamingState,
                onGenerateBriefing, onSaveMemo, onSendAdvisorMessage, onOpenAiCoach, onNotify
            )
            StudioSubTab.CSV -> CsvSection(activeProject, stages, investors, campaigns, recipients, onImportCsvInvestors, onNotify)
            StudioSubTab.SETTINGS -> SettingsSection(
                userEmail, preferences, dncEntries,
                onAddDnc, onRemoveDnc, onUpdateDailyLimit, onUpdateOptOut,
                onUpdateFollowUpDays, onUpdateNotifications, onUpdateMeetingReminders,
                onUpdateQuietHours, onUpdateReminderCadence, onUpdateAppLock, onUpdateThemeMode,
                onSendTestReminder, onCheckUnresponsiveNow,
                onNotify, onSignOut, onDeleteAllData
            )
        }
    }
}

@Composable
private fun TasksSection(
    activeProject: Project?,
    investors: List<Investor>,
    tasks: List<FollowUpTask>,
    unresponsiveDetails: List<UnresponsiveInvestorInfo>,
    preferences: FounderPreferences,
    onAddTask: (String, String, String, String, Long, TaskPriority, String) -> Unit,
    onToggleTask: (FollowUpTask) -> Unit,
    onSnoozeTask: (FollowUpTask, Int) -> Unit,
    onRescheduleTask: (FollowUpTask, Long, TaskPriority, String) -> Unit,
    onDeleteTask: (FollowUpTask) -> Unit,
    onScheduleUnresponsive: (UnresponsiveInvestorInfo) -> Unit,
    onAutoScheduleAllUnresponsive: (List<UnresponsiveInvestorInfo>) -> Unit,
    onSendTestReminder: () -> Unit,
    onUpdateNotifications: (Boolean) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<FollowUpTask?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onUpdateNotifications(granted)
        if (granted) onSendTestReminder()
        else onNotify("Notification permission denied — reminders remain visible here and on Overview.")
    }

    val now = System.currentTimeMillis()
    val endOfToday = now + 86_400_000L
    val openTasks = remember(tasks) { tasks.filter { !it.completed }.sortedBy { it.dueAtEpochMs } }
    val overdueTasks = openTasks.filter { it.dueAtEpochMs < now }
    val dueTodayTasks = openTasks.filter { it.dueAtEpochMs in now..endOfToday }
    val upcomingTasks = openTasks.filter { it.dueAtEpochMs > endOfToday }
    val completedTasks = remember(tasks) { tasks.filter { it.completed }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L } }
    val unscheduledUnresponsive = unresponsiveDetails.filter { !it.hasOpenTask }

    val hasPerm = NotificationHelper.hasNotificationPermission(context)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Notification Permission / Status Strip
        if (!preferences.notificationsEnabled || !hasPerm) {
            item {
                ZestCard(
                    containerColor = ZestWarningSoft,
                    borderColor = ZestSecondary.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable reminder alerts", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                            Text("Receive scheduled notifications for unresponsive investors.", style = MaterialTheme.typography.labelSmall, color = ZestInk2)
                        }
                        ZestPillButton(
                            text = "Enable",
                            icon = Icons.Rounded.NotificationsActive,
                            containerColor = ZestWarning,
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPerm) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateNotifications(true)
                                    onNotify("Follow-up notifications enabled")
                                }
                            }
                        )
                    }
                }
            }
        }

        // Top Scheduler Bar
        if (activeProject != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZestPillButton(
                        text = "Schedule Follow-Up",
                        icon = Icons.Rounded.Schedule,
                        onClick = { showCreateSheet = true },
                        modifier = Modifier.weight(1f),
                        testTag = "studio_schedule_followup_btn"
                    )
                    ZestOutlinedPillButton(
                        text = "Test Alert",
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPerm) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestReminder()
                            }
                        }
                    )
                }
            }
        }

        // Unresponsive Investors Queue
        if (unresponsiveDetails.isNotEmpty()) {
            item {
                ZestSectionHeader(
                    title = "Unresponsive Investors (${unresponsiveDetails.size})",
                    subtitle = "Awaiting reply past follow-up SLA",
                    actionLabel = if (unscheduledUnresponsive.isNotEmpty()) "Schedule All (${unscheduledUnresponsive.size})" else null,
                    onAction = if (unscheduledUnresponsive.isNotEmpty()) {
                        { onAutoScheduleAllUnresponsive(unscheduledUnresponsive) }
                    } else null
                )
            }
            items(unresponsiveDetails, key = { "unresp_${it.investor.id}" }) { info ->
                UnresponsiveInvestorCard(
                    info = info,
                    onScheduleClick = { onScheduleUnresponsive(info) }
                )
            }
        }

        if (tasks.isEmpty() && unresponsiveDetails.isEmpty()) {
            item {
                ZestEmptyState(
                    icon = Icons.Rounded.Event,
                    title = "All caught up",
                    description = "Schedule follow-up reminders here or from any investor record. Unresponsive investors past your SLA will automatically appear here.",
                    actionText = if (activeProject != null) "Schedule Follow-Up" else null,
                    onAction = if (activeProject != null) { { showCreateSheet = true } } else null
                )
            }
        }

        if (overdueTasks.isNotEmpty()) {
            item {
                ZestSectionHeader(title = "Overdue (${overdueTasks.size})", subtitle = "Needs immediate follow-up")
            }
            items(overdueTasks, key = { "ov_${it.id}" }) { task ->
                FollowUpTaskRow(
                    task = task,
                    onToggle = { onToggleTask(task) },
                    onSnooze = { onSnoozeTask(task, 2) },
                    onReschedule = { editingTask = task },
                    onDelete = { onDeleteTask(task) }
                )
            }
        }

        if (dueTodayTasks.isNotEmpty()) {
            item {
                ZestSectionHeader(title = "Due Today (${dueTodayTasks.size})")
            }
            items(dueTodayTasks, key = { "td_${it.id}" }) { task ->
                FollowUpTaskRow(
                    task = task,
                    onToggle = { onToggleTask(task) },
                    onSnooze = { onSnoozeTask(task, 2) },
                    onReschedule = { editingTask = task },
                    onDelete = { onDeleteTask(task) }
                )
            }
        }

        if (upcomingTasks.isNotEmpty()) {
            item {
                ZestSectionHeader(title = "Upcoming (${upcomingTasks.size})")
            }
            items(upcomingTasks, key = { "up_${it.id}" }) { task ->
                FollowUpTaskRow(
                    task = task,
                    onToggle = { onToggleTask(task) },
                    onSnooze = { onSnoozeTask(task, 2) },
                    onReschedule = { editingTask = task },
                    onDelete = { onDeleteTask(task) }
                )
            }
        }

        if (completedTasks.isNotEmpty()) {
            item {
                ZestSectionHeader(title = "Completed (${completedTasks.size})")
            }
            items(completedTasks.take(10), key = { "done_${it.id}" }) { task ->
                FollowUpTaskRow(
                    task = task,
                    onToggle = { onToggleTask(task) },
                    onSnooze = { onSnoozeTask(task, 2) },
                    onReschedule = { editingTask = task },
                    onDelete = { onDeleteTask(task) }
                )
            }
        }
    }

    if (showCreateSheet && activeProject != null) {
        ScheduleFollowUpSheet(
            title = "Schedule Follow-Up",
            initialDueMs = defaultTomorrowNineAmMs(),
            investors = investors,
            notificationsEnabled = preferences.notificationsEnabled && hasPerm,
            onConfirm = { inv, title, dueMs, prio, notes ->
                onAddTask(
                    activeProject.id,
                    inv?.id.orEmpty(),
                    inv?.contactName?.ifEmpty { inv.firmName } ?: activeProject.name,
                    title,
                    dueMs,
                    prio,
                    notes
                )
            },
            onDismiss = { showCreateSheet = false }
        )
    }

    editingTask?.let { task ->
        ScheduleFollowUpSheet(
            title = "Reschedule Follow-Up",
            initialTitle = task.title,
            initialNotes = task.notes,
            initialDueMs = task.dueAtEpochMs,
            initialPriority = safeTaskPriority(task.priority),
            lockedInvestor = investors.firstOrNull { it.id == task.investorId },
            notificationsEnabled = preferences.notificationsEnabled && hasPerm,
            onConfirm = { _, _, dueMs, prio, notes -> onRescheduleTask(task, dueMs, prio, notes) },
            onDismiss = { editingTask = null }
        )
    }
}

@Composable
private fun ScheduleSection(
    activeProject: Project?,
    investors: List<Investor>,
    meetings: List<Meeting>,
    onScheduleMeeting: (Meeting) -> Unit,
    onUpdateMeetingOutcome: (String, MeetingStatus, String, String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var attendees by remember { mutableStateOf("") }
    var meetUrl by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (activeProject != null) {
            item {
                ZestCard {
                    Text("Schedule Investor Call", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(title, { title = it }, label = { Text("Meeting Title") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(attendees, { attendees = it }, label = { Text("Attendee Email(s)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(meetUrl, { meetUrl = it }, label = { Text("Meet / Video Link (optional)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    val startMs = System.currentTimeMillis() + 86_400_000L
                    val endMs = startMs + 30 * 60_000L
                    ZestPillButton(
                        text = "Save & Open Calendar",
                        icon = Icons.Rounded.CalendarMonth,
                        enabled = title.isNotBlank(),
                        onClick = {
                            onScheduleMeeting(
                                Meeting(
                                    projectId = activeProject.id,
                                    investorName = attendees.substringBefore("@"),
                                    firmName = activeProject.name,
                                    title = title.trim(),
                                    startAtEpochMs = startMs,
                                    endAtEpochMs = endMs,
                                    attendees = attendees.trim(),
                                    meetUrl = meetUrl.trim(),
                                    status = MeetingStatus.SCHEDULED.name
                                )
                            )
                            runCatching {
                                val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                    data = CalendarContract.Events.CONTENT_URI
                                    putExtra(CalendarContract.Events.TITLE, title.trim())
                                    putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                                    putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
                                    if (meetUrl.isNotBlank()) putExtra(CalendarContract.Events.DESCRIPTION, "Video link: $meetUrl")
                                }
                                context.startActivity(calIntent)
                            }
                            title = ""; attendees = ""; meetUrl = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        if (meetings.isEmpty()) {
            item {
                ZestEmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "No calls scheduled",
                    description = "Book intro calls or partner pitches here to track meeting velocity."
                )
            }
        } else {
            items(meetings.sortedByDescending { it.startAtEpochMs }, key = { it.id }) { m ->
                ZestCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.title, style = MaterialTheme.typography.titleSmall, color = ZestInk)
                            Text(fmt.format(Date(m.startAtEpochMs)) + if (m.attendees.isNotBlank()) " · ${m.attendees}" else "", style = MaterialTheme.typography.labelSmall, color = ZestInk2)
                        }
                        ZestStatusBadge(m.status, ZestPrimarySoft, ZestPrimary)
                    }
                    if (m.status == MeetingStatus.SCHEDULED.name) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ZestFilterPill("Interested", false, { onUpdateMeetingOutcome(m.id, MeetingStatus.COMPLETED, "Interested", m.notes) })
                            ZestFilterPill("Diligence", false, { onUpdateMeetingOutcome(m.id, MeetingStatus.COMPLETED, "Diligence", m.notes) })
                            ZestFilterPill("Pass", false, { onUpdateMeetingOutcome(m.id, MeetingStatus.COMPLETED, "Pass", m.notes) })
                        }
                    } else if (m.outcome.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Outcome: ${m.outcome}", style = MaterialTheme.typography.labelSmall, color = ZestSuccess)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachAndMemoSection(
    activeProject: Project?,
    advisorMessages: List<AdvisorMessage>,
    briefingState: AsyncUiState<String>,
    chatStreamingState: AsyncUiState<String>,
    onGenerateBriefing: () -> Unit,
    onSaveMemo: (String, String) -> Unit,
    onSendAdvisorMessage: (Project, AdvisorMode, String) -> Unit,
    onOpenAiCoach: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(AdvisorMode.DILIGENCE) }
    var prompt by remember { mutableStateOf("") }
    var memoText by remember(activeProject?.id) { mutableStateOf(activeProject?.investmentMemo ?: "") }
    var isSpeaking by remember { mutableStateOf(false) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) prompt = spoken
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            runCatching {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Deliver your pitch or ask your advisor")
                }
                speechLauncher.launch(i)
            }.onFailure { onNotify("Speech recognition is not available on this device.") }
        } else {
            onNotify("Microphone permission is required for voice pitch practice.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Spoken Daily Briefing Card
        item {
            ZestInverseCard {
                Text("Spoken Daily Briefing", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text("60-second audio recap of capital raised, open/CTR/reply metrics, and stalled deals.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZestPillButton(
                        text = if (briefingState is AsyncUiState.Loading) "Writing…" else "Generate Briefing",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = briefingState !is AsyncUiState.Loading,
                        onClick = onGenerateBriefing
                    )
                    if (briefingState is AsyncUiState.Success) {
                        ZestPillButton(
                            text = if (isSpeaking) "Stop" else "Play",
                            icon = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            containerColor = Color.White,
                            contentColor = ZestInk,
                            onClick = {
                                if (isSpeaking) {
                                    tts.stop(); isSpeaking = false
                                } else {
                                    tts.speak(briefingState.data, TextToSpeech.QUEUE_FLUSH, null, "pitchflow_brief")
                                    isSpeaking = true
                                }
                            }
                        )
                    }
                }
                if (briefingState is AsyncUiState.Success) {
                    Spacer(Modifier.height(10.dp))
                    Text(briefingState.data, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.92f))
                } else if (briefingState is AsyncUiState.Error) {
                    Spacer(Modifier.height(8.dp))
                    Text(briefingState.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB4B4))
                }
            }
        }

        if (activeProject == null) {
            item {
                ZestEmptyState(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Create a project to unlock AI Coach",
                    description = "Your memo editor, diligence chat, and pitch coach use your active project context."
                )
            }
            return@LazyColumn
        }

        // Investment Memo Editor
        item {
            ZestCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Investment Memo", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                    ZestOutlinedPillButton("Save", onClick = { onSaveMemo(activeProject.id, memoText) })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = memoText,
                    onValueChange = { memoText = it },
                    placeholder = { Text("Problem, wedge, traction, moat, use of funds…") },
                    minLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Focused Floating AI Coach Launcher Card
        item {
            ZestCard(
                onClick = onOpenAiCoach,
                containerColor = ZestPrimarySoft,
                borderColor = ZestPrimary.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Floating Liquid AI Coach",
                            style = MaterialTheme.typography.titleMedium,
                            color = ZestInk
                        )
                        Spacer(Modifier.height(2.dp))
                        val latest = advisorMessages
                            .filter { it.projectId == activeProject.id }
                            .maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
                        Text(
                            text = latest?.content?.take(72)?.let { if (latest.content.length > 72) "$it…" else it }
                                ?: "Open the hovering focus chat with blurred background and voice pitch coaching.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestInk2
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    ZestPillButton(
                        text = "Focus Chat",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onOpenAiCoach,
                        testTag = "studio_open_ai_coach_btn"
                    )
                }
            }
        }

        // Multi-Turn Diligence Chat & Voice Pitch Coach
        item {
            ZestCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZestFilterPill("Diligence Chat", mode == AdvisorMode.DILIGENCE, { mode = AdvisorMode.DILIGENCE })
                    ZestFilterPill("Pitch Coach", mode == AdvisorMode.COACH, { mode = AdvisorMode.COACH })
                }
                Spacer(Modifier.height(10.dp))
                val thread = advisorMessages
                    .filter { it.projectId == activeProject.id && it.mode == mode.name }
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                thread.takeLast(8).forEach { msg ->
                    val isUser = msg.role == AdvisorRole.USER.name
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUser) ZestPrimarySoft else ZestSurface2,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(if (isUser) "You" else "PitchFlow AI", style = MaterialTheme.typography.labelSmall, color = ZestPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(msg.content, style = MaterialTheme.typography.bodySmall, color = ZestInk)
                        }
                    }
                }
                if (chatStreamingState is AsyncUiState.Streaming) {
                    Surface(shape = RoundedCornerShape(16.dp), color = ZestSurface2, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(chatStreamingState.text, style = MaterialTheme.typography.bodySmall, color = ZestInk, modifier = Modifier.padding(12.dp))
                    }
                } else if (chatStreamingState is AsyncUiState.Loading) {
                    CircularProgressIndicator(color = ZestPrimary, modifier = Modifier.size(20.dp).padding(vertical = 4.dp))
                } else if (chatStreamingState is AsyncUiState.Error) {
                    Text(chatStreamingState.message, style = MaterialTheme.typography.bodySmall, color = ZestDanger)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            runCatching {
                                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                }
                                speechLauncher.launch(i)
                            }.onFailure { onNotify("Speech recognizer unavailable.") }
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice input", tint = ZestPrimary)
                    }
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text(if (mode == AdvisorMode.COACH) "Deliver your pitch…" else "Ask diligence question…") },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = prompt.isNotBlank() && chatStreamingState !is AsyncUiState.Loading,
                        onClick = {
                            onSendAdvisorMessage(activeProject, mode, prompt)
                            prompt = ""
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = ZestPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CsvSection(
    activeProject: Project?,
    stages: List<PipelineStage>,
    investors: List<Investor>,
    campaigns: List<Campaign>,
    recipients: List<CampaignRecipient>,
    onImportCsvInvestors: (List<Investor>, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var previewRows by remember { mutableStateOf<List<Investor>>(emptyList()) }
    var pendingCsvContent by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null && pendingCsvContent.isNotEmpty()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingCsvContent.toByteArray()) }
                onNotify("CSV exported successfully")
            }.onFailure { onNotify("Export failed: ${it.localizedMessage}") }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null && activeProject != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val (headers, dataRows) = CsvHelper.parseCsv(raw)
                val lower = headers.map { it.lowercase() }
                fun col(vararg names: String): Int = lower.indexOfFirst { h -> names.any { h.contains(it) } }
                val firmIdx = col("firm", "fund", "company", "organization").takeIf { it >= 0 } ?: 0
                val nameIdx = col("contact", "name", "partner")
                val emailIdx = col("email")
                val focusIdx = col("focus", "industry", "sector")
                val checkIdx = col("check", "ticket")
                val geoIdx = col("geo", "location", "city")
                val existingFirms = investors.map { it.firmName.lowercase() }.toSet()
                val parsed = dataRows.mapNotNull { row ->
                    val firm = row.getOrNull(firmIdx)?.trim().orEmpty()
                    if (firm.isEmpty() || firm.lowercase() in existingFirms) null
                    else Investor(
                        projectId = activeProject.id,
                        firmName = firm,
                        contactName = nameIdx.takeIf { it >= 0 }?.let { row.getOrNull(it) }.orEmpty(),
                        email = emailIdx.takeIf { it >= 0 }?.let { row.getOrNull(it) }.orEmpty(),
                        industryFocus = focusIdx.takeIf { it >= 0 }?.let { row.getOrNull(it) }.orEmpty(),
                        checkSizeRange = checkIdx.takeIf { it >= 0 }?.let { row.getOrNull(it) }.orEmpty(),
                        geography = geoIdx.takeIf { it >= 0 }?.let { row.getOrNull(it) }.orEmpty(),
                        sourceLabel = "CSV Import"
                    )
                }
                previewRows = parsed
                onNotify("Found ${parsed.size} new unique investor(s) in CSV")
            }.onFailure { onNotify("Failed to read CSV: ${it.localizedMessage}") }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeProject == null) {
            item {
                ZestEmptyState(icon = Icons.Rounded.Upload, title = "Select a project first", description = "CSV import & export are scoped to your active fundraising project.")
            }
            return@LazyColumn
        }
        item {
            ZestCard {
                Text("Export Project Data (CSV)", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Text("Zero-permission Android file picker — keep spreadsheets portable.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZestPillButton(
                        text = "Pipeline CSV",
                        icon = Icons.Rounded.Download,
                        onClick = {
                            val stageMap = stages.associate { it.id to it.label }
                            pendingCsvContent = CsvHelper.exportProjectCsv(activeProject, investors, stageMap)
                            exportLauncher.launch("${activeProject.name.replace(" ", "_")}_pipeline.csv")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ZestOutlinedPillButton(
                        text = "Metrics CSV",
                        icon = Icons.Rounded.Download,
                        onClick = {
                            pendingCsvContent = CsvHelper.exportCampaignMetricsCsv(activeProject, campaigns, recipients)
                            exportLauncher.launch("${activeProject.name.replace(" ", "_")}_email_metrics.csv")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            ZestCard {
                Text("Import Investor Spreadsheet", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Text("Auto-maps Firm, Contact, Email, Sector, Check Size & detects duplicates.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                Spacer(Modifier.height(12.dp))
                ZestPillButton(
                    text = "Choose CSV File",
                    icon = Icons.Rounded.Upload,
                    onClick = { importLauncher.launch(arrayOf("text/*", "application/csv", "text/comma-separated-values")) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (previewRows.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("${previewRows.size} ready to import (duplicates excluded):", style = MaterialTheme.typography.labelMedium, color = ZestPrimary)
                    previewRows.take(5).forEach { inv ->
                        Text("• ${inv.firmName} (${inv.email.ifEmpty { "no email" }})", style = MaterialTheme.typography.bodySmall, color = ZestInk)
                    }
                    Spacer(Modifier.height(10.dp))
                    ZestPillButton(
                        text = "Import ${previewRows.size} Investor(s)",
                        onClick = {
                            onImportCsvInvestors(previewRows, activeProject.id)
                            previewRows = emptyList()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    userEmail: String,
    preferences: FounderPreferences,
    dncEntries: List<DncEntry>,
    onAddDnc: (String, String) -> Unit,
    onRemoveDnc: (String) -> Unit,
    onUpdateDailyLimit: (Int) -> Unit,
    onUpdateOptOut: (String) -> Unit,
    onUpdateFollowUpDays: (Int) -> Unit,
    onUpdateNotifications: (Boolean) -> Unit,
    onUpdateMeetingReminders: (Boolean) -> Unit,
    onUpdateQuietHours: (Boolean) -> Unit,
    onUpdateReminderCadence: (Int) -> Unit,
    onUpdateAppLock: (Boolean) -> Unit,
    onUpdateThemeMode: (String) -> Unit,
    onSendTestReminder: () -> Unit,
    onCheckUnresponsiveNow: () -> Unit,
    onNotify: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAllData: () -> Unit
) {
    val context = LocalContext.current
    var dncEmail by remember { mutableStateOf("") }
    var optOutDraft by remember(preferences.defaultOptOutLine) { mutableStateOf(preferences.defaultOptOutLine) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onUpdateNotifications(granted)
        if (!granted) onNotify("Notification permission denied — reminders remain visible on the Today strip.")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ZestCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (key, label) ->
                        ZestFilterPill(
                            label = label,
                            selected = preferences.themeMode.equals(key, ignoreCase = true),
                            onClick = { onUpdateThemeMode(key) }
                        )
                    }
                }
            }
        }

        item {
            ZestCard {
                Text("Outreach Safeguards", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Daily Send Cap", style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZestFilterPill("-10", false, { onUpdateDailyLimit((preferences.dailySendLimit - 10).coerceAtLeast(10)) })
                        Text("${preferences.dailySendLimit}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ZestPrimary)
                        ZestFilterPill("+10", false, { onUpdateDailyLimit((preferences.dailySendLimit + 10).coerceAtMost(250)) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(optOutDraft, { optOutDraft = it }, label = { Text("Default Opt-out Line") }, singleLine = false, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                ZestOutlinedPillButton("Save Opt-out Footer", onClick = { onUpdateOptOut(optOutDraft); onNotify("Opt-out footer saved") })
            }
        }

        item {
            ZestCard {
                Text("Do-Not-Contact Blocklist (${dncEntries.size})", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(dncEmail, { dncEmail = it }, placeholder = { Text("investor@fund.vc") }, singleLine = true, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f))
                    ZestPillButton("Block", enabled = "@" in dncEmail, onClick = { onAddDnc(dncEmail, "Manual blocklist"); dncEmail = "" })
                }
                dncEntries.forEach { entry ->
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.email, style = MaterialTheme.typography.bodySmall, color = ZestInk)
                        IconButton(onClick = { onRemoveDnc(entry.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove DNC", tint = ZestDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            ZestCard {
                Text("Follow-Up Reminders & Security", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Follow-up SLA (days)", style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZestFilterPill("-1d", false, { onUpdateFollowUpDays((preferences.followUpReminderDays - 1).coerceAtLeast(1)) })
                        Text("${preferences.followUpReminderDays}d", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ZestPrimary)
                        ZestFilterPill("+1d", false, { onUpdateFollowUpDays((preferences.followUpReminderDays + 1).coerceAtMost(30)) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Unresponsive Check Cadence", style = MaterialTheme.typography.labelMedium, color = ZestInk2)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(6, 12, 24).forEach { hrs ->
                        ZestFilterPill("${hrs}h", preferences.reminderCadenceHours == hrs, { onUpdateReminderCadence(hrs) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Follow-up notifications", style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                    Switch(checked = preferences.notificationsEnabled, onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onUpdateNotifications(enable)
                        }
                    })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Respect quiet hours (${preferences.quietHoursLabel})", style = MaterialTheme.typography.bodyMedium, color = ZestInk, modifier = Modifier.weight(1f))
                    Switch(checked = preferences.quietHoursEnabled, onCheckedChange = onUpdateQuietHours)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Meeting reminders", style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                    Switch(checked = preferences.meetingRemindersEnabled, onCheckedChange = onUpdateMeetingReminders)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("App Lock (Biometric / PIN)", style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                    Switch(checked = preferences.appLockEnabled, onCheckedChange = onUpdateAppLock)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZestOutlinedPillButton("Send Test Alert", icon = Icons.Rounded.NotificationsActive, onClick = onSendTestReminder, modifier = Modifier.weight(1f))
                    ZestOutlinedPillButton("Scan Now", onClick = onCheckUnresponsiveNow, modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            ZestCard {
                Text("Solo Founder Account", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZestOutlinedPillButton("Sign Out", icon = Icons.AutoMirrored.Rounded.Logout, onClick = onSignOut, modifier = Modifier.weight(1f))
                    ZestPillButton("Delete Data", containerColor = ZestDanger, onClick = { confirmDeleteAll = true }, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("Delete all PitchFlow data?") },
            text = { Text("This permanently deletes all your projects, investors, campaigns, meetings, tasks, and notes.") },
            confirmButton = { TextButton(onClick = { confirmDeleteAll = false; onDeleteAllData() }) { Text("Delete Everything", color = ZestDanger) } },
            dismissButton = { TextButton(onClick = { confirmDeleteAll = false }) { Text("Cancel") } }
        )
    }
}
