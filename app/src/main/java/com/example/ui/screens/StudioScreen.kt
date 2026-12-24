package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AdvisorMessage
import com.example.data.AdvisorMode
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
import com.example.ui.theme.ZestInverse
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSecondarySoft
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestSuccessSoft
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestSurface2
import com.example.ui.theme.ZestTertiary
import com.example.ui.theme.ZestTertiarySoft
import com.example.ui.theme.ZestWarning
import com.example.ui.theme.ZestWarningSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StudioDestination(val title: String, val subtitle: String) {
    HUB("Studio", "Calm workspace tools"),
    TASKS("Follow-Up Tasks", "Stay ahead of every investor reply"),
    SCHEDULE("Call Schedule", "Upcoming intros & partner pitches"),
    MEMO("Investment Memo", "Tighten your problem, moat & ask"),
    BRIEFING("Daily Briefing", "60-second spoken executive recap"),
    CSV("CSV Tools", "Import spreadsheets or export metrics"),
    SETTINGS("Settings & DNC", "Theme, limits, alerts & security")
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
    var destination by remember { mutableStateOf(StudioDestination.HUB) }

    LaunchedEffect(openTasksSignal) {
        if (openTasksSignal > 0) destination = StudioDestination.TASKS
    }

    BackHandler(enabled = destination != StudioDestination.HUB) {
        destination = StudioDestination.HUB
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (destination != StudioDestination.HUB) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { destination = StudioDestination.HUB },
                    modifier = Modifier.testTag("studio_back_to_hub_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Studio",
                        tint = ZestInk
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = destination.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ZestInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = destination.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestInk2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AnimatedContent(
            targetState = destination,
            transitionSpec = {
                if (targetState == StudioDestination.HUB) {
                    (fadeIn() + slideInHorizontally { -it / 6 }) togetherWith (fadeOut() + slideOutHorizontally { it / 6 })
                } else {
                    (fadeIn() + slideInHorizontally { it / 6 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 6 })
                }
            },
            label = "studio_destination_anim",
            modifier = Modifier.fillMaxSize()
        ) { current ->
            when (current) {
                StudioDestination.HUB -> StudioBentoHub(
                    activeProject = activeProject,
                    openTaskCount = tasks.count { !it.completed },
                    unresponsiveCount = unresponsiveDetails.size,
                    upcomingMeetingCount = meetings.count { it.status == MeetingStatus.SCHEDULED.name },
                    investorCount = investors.size,
                    dncCount = dncEntries.size,
                    dailyLimit = preferences.dailySendLimit,
                    themeMode = preferences.themeMode,
                    briefingReady = briefingState is AsyncUiState.Success,
                    onOpen = { destination = it },
                    onOpenAiCoach = onOpenAiCoach
                )
                StudioDestination.TASKS -> TasksSection(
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
                StudioDestination.SCHEDULE -> ScheduleSection(
                    activeProject = activeProject,
                    meetings = meetings,
                    onScheduleMeeting = onScheduleMeeting,
                    onUpdateMeetingOutcome = onUpdateMeetingOutcome
                )
                StudioDestination.MEMO -> InvestmentMemoSection(
                    activeProject = activeProject,
                    onSaveMemo = onSaveMemo
                )
                StudioDestination.BRIEFING -> DailyBriefingSection(
                    briefingState = briefingState,
                    onGenerateBriefing = onGenerateBriefing
                )
                StudioDestination.CSV -> CsvSection(
                    activeProject = activeProject,
                    stages = stages,
                    investors = investors,
                    campaigns = campaigns,
                    recipients = recipients,
                    onImportCsvInvestors = onImportCsvInvestors,
                    onNotify = onNotify
                )
                StudioDestination.SETTINGS -> SettingsSection(
                    userEmail = userEmail,
                    preferences = preferences,
                    dncEntries = dncEntries,
                    onAddDnc = onAddDnc,
                    onRemoveDnc = onRemoveDnc,
                    onUpdateDailyLimit = onUpdateDailyLimit,
                    onUpdateOptOut = onUpdateOptOut,
                    onUpdateFollowUpDays = onUpdateFollowUpDays,
                    onUpdateNotifications = onUpdateNotifications,
                    onUpdateMeetingReminders = onUpdateMeetingReminders,
                    onUpdateQuietHours = onUpdateQuietHours,
                    onUpdateReminderCadence = onUpdateReminderCadence,
                    onUpdateAppLock = onUpdateAppLock,
                    onUpdateThemeMode = onUpdateThemeMode,
                    onSendTestReminder = onSendTestReminder,
                    onCheckUnresponsiveNow = onCheckUnresponsiveNow,
                    onNotify = onNotify,
                    onSignOut = onSignOut,
                    onDeleteAllData = onDeleteAllData
                )
            }
        }
    }
}

@Composable
private fun StudioBentoHub(
    activeProject: Project?,
    openTaskCount: Int,
    unresponsiveCount: Int,
    upcomingMeetingCount: Int,
    investorCount: Int,
    dncCount: Int,
    dailyLimit: Int,
    themeMode: String,
    briefingReady: Boolean,
    onOpen: (StudioDestination) -> Unit,
    onOpenAiCoach: () -> Unit
) {
    val memoWords = remember(activeProject?.investmentMemo) {
        val raw = activeProject?.investmentMemo.orEmpty().trim()
        if (raw.isEmpty()) 0 else raw.split(Regex("\\s+")).size
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) {
                Text(
                    text = "Studio",
                    style = MaterialTheme.typography.displayMedium,
                    color = ZestInk
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = activeProject?.let { "Calm, focused tools for ${it.name}" }
                        ?: "Pick any tool below to work distraction-free",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZestInk2
                )
            }
        }

        // Hero wide tile: Follow-Up Tasks (Sunny Mango)
        item {
            BentoWideTile(
                title = "Follow-Up Tasks",
                subtitle = when {
                    unresponsiveCount > 0 -> "$unresponsiveCount investor(s) waiting past SLA · $openTaskCount open"
                    openTaskCount > 0 -> "$openTaskCount scheduled follow-up reminder(s)"
                    else -> "All caught up — schedule your next nudge"
                },
                badgeText = if (unresponsiveCount > 0) "$unresponsiveCount urgent" else "$openTaskCount open",
                icon = Icons.Rounded.CheckCircle,
                containerColor = ZestSecondarySoft,
                accentColor = ZestWarning,
                badgeBg = ZestSecondary.copy(alpha = 0.25f),
                testTag = "studio_tile_tasks",
                onClick = { onOpen(StudioDestination.TASKS) }
            )
        }

        // 2-column row: Call Schedule (Sky Blue) + Investment Memo (Vibrant Violet)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BentoSquareTile(
                    title = "Calls",
                    metric = "$upcomingMeetingCount",
                    caption = "upcoming calls",
                    icon = Icons.Rounded.CalendarMonth,
                    containerColor = ZestTertiarySoft,
                    accentColor = ZestTertiary,
                    modifier = Modifier.weight(1f),
                    testTag = "studio_tile_schedule",
                    onClick = { onOpen(StudioDestination.SCHEDULE) }
                )
                BentoSquareTile(
                    title = "Memo",
                    metric = if (memoWords > 0) "${memoWords}w" else "Draft",
                    caption = if (memoWords > 0) "saved thesis" else "tap to write",
                    icon = Icons.Rounded.Description,
                    containerColor = ZestPrimarySoft,
                    accentColor = ZestPrimary,
                    modifier = Modifier.weight(1f),
                    testTag = "studio_tile_memo",
                    onClick = { onOpen(StudioDestination.MEMO) }
                )
            }
        }

        // Hero wide inverse tile: Daily Spoken Briefing (Deep Plum)
        item {
            ZestCard(
                onClick = { onOpen(StudioDestination.BRIEFING) },
                containerColor = ZestInverse,
                borderColor = ZestPrimary.copy(alpha = 0.4f),
                contentPadding = PaddingValues(22.dp),
                modifier = Modifier.testTag("studio_tile_briefing")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ZestSecondary, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Briefing", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (briefingReady) "60-second audio recap ready to play" else "Generate your 60s morning recap",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Daily Briefing",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2-column row: CSV Tools (Mint) + Settings & DNC (Neutral Surface)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BentoSquareTile(
                    title = "CSV Tools",
                    metric = "$investorCount",
                    caption = "rows portable",
                    icon = Icons.Rounded.TableChart,
                    containerColor = ZestSuccessSoft,
                    accentColor = ZestSuccess,
                    modifier = Modifier.weight(1f),
                    testTag = "studio_tile_csv",
                    onClick = { onOpen(StudioDestination.CSV) }
                )
                BentoSquareTile(
                    title = "Settings",
                    metric = "$dailyLimit/d",
                    caption = "${themeMode.lowercase().replaceFirstChar { it.uppercaseChar() }} · $dncCount DNC",
                    icon = Icons.Rounded.Tune,
                    containerColor = ZestSurface,
                    accentColor = ZestPrimary,
                    borderColor = ZestLine,
                    modifier = Modifier.weight(1f),
                    testTag = "studio_tile_settings",
                    onClick = { onOpen(StudioDestination.SETTINGS) }
                )
            }
        }

        // Subtle calm note pointing to the fixed AI Coach bubble (no inline scrollable chat clutter)
        item {
            Surface(
                onClick = onOpenAiCoach,
                shape = RoundedCornerShape(22.dp),
                color = ZestSurface2.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, ZestLine),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_coach_hint_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "AI Coach lives in the glowing bubble below — tap anytime for focused chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestInk2,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoWideTile(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    containerColor: Color,
    accentColor: Color,
    badgeBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    ZestCard(
        onClick = onClick,
        containerColor = containerColor,
        borderColor = accentColor.copy(alpha = 0.25f),
        contentPadding = PaddingValues(22.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(26.dp))
            }
            ZestStatusBadge(label = badgeText, bgColor = badgeBg, fgColor = accentColor)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = ZestInk)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZestInk2)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun BentoSquareTile(
    title: String,
    metric: String,
    caption: String,
    icon: ImageVector,
    containerColor: Color,
    accentColor: Color,
    borderColor: Color = accentColor.copy(alpha = 0.22f),
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    ZestCard(
        onClick = onClick,
        containerColor = containerColor,
        borderColor = borderColor,
        contentPadding = PaddingValues(20.dp),
        modifier = modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = metric,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = ZestInk,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = ZestInk,
            maxLines = 1
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = ZestInk2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!preferences.notificationsEnabled || !hasPerm) {
            item {
                ZestCard(
                    containerColor = ZestWarningSoft,
                    borderColor = ZestSecondary.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable reminder alerts", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                            Text("Get nudges when investors go quiet.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                        }
                        Spacer(Modifier.width(12.dp))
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

        if (activeProject != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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

        if (unresponsiveDetails.isNotEmpty()) {
            item {
                ZestSectionHeader(
                    title = "Unresponsive (${unresponsiveDetails.size})",
                    subtitle = "Past your follow-up SLA",
                    actionLabel = if (unscheduledUnresponsive.isNotEmpty()) "Schedule All" else null,
                    onAction = if (unscheduledUnresponsive.isNotEmpty()) {
                        { onAutoScheduleAllUnresponsive(unscheduledUnresponsive) }
                    } else null
                )
            }
            items(unresponsiveDetails, key = { "unresp_${it.investor.id}" }) { info ->
                UnresponsiveInvestorCard(info = info, onScheduleClick = { onScheduleUnresponsive(info) })
            }
        }

        if (tasks.isEmpty() && unresponsiveDetails.isEmpty()) {
            item {
                ZestEmptyState(
                    icon = Icons.Rounded.Event,
                    title = "All caught up",
                    description = "Schedule follow-up reminders here or directly from any investor record.",
                    actionText = if (activeProject != null) "Schedule Follow-Up" else null,
                    onAction = if (activeProject != null) { { showCreateSheet = true } } else null
                )
            }
        }

        if (overdueTasks.isNotEmpty()) {
            item { ZestSectionHeader(title = "Overdue (${overdueTasks.size})", subtitle = "Needs attention today") }
            items(overdueTasks, key = { "ov_${it.id}" }) { task ->
                FollowUpTaskRow(task, { onToggleTask(task) }, { onSnoozeTask(task, 2) }, { editingTask = task }, { onDeleteTask(task) })
            }
        }
        if (dueTodayTasks.isNotEmpty()) {
            item { ZestSectionHeader(title = "Due Today (${dueTodayTasks.size})") }
            items(dueTodayTasks, key = { "td_${it.id}" }) { task ->
                FollowUpTaskRow(task, { onToggleTask(task) }, { onSnoozeTask(task, 2) }, { editingTask = task }, { onDeleteTask(task) })
            }
        }
        if (upcomingTasks.isNotEmpty()) {
            item { ZestSectionHeader(title = "Upcoming (${upcomingTasks.size})") }
            items(upcomingTasks, key = { "up_${it.id}" }) { task ->
                FollowUpTaskRow(task, { onToggleTask(task) }, { onSnoozeTask(task, 2) }, { editingTask = task }, { onDeleteTask(task) })
            }
        }
        if (completedTasks.isNotEmpty()) {
            item { ZestSectionHeader(title = "Completed (${completedTasks.size})") }
            items(completedTasks.take(10), key = { "done_${it.id}" }) { task ->
                FollowUpTaskRow(task, { onToggleTask(task) }, { onSnoozeTask(task, 2) }, { editingTask = task }, { onDeleteTask(task) })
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
                    title, dueMs, prio, notes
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (activeProject != null) {
            item {
                ZestCard {
                    Text("New Investor Call", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(title, { title = it }, label = { Text("Meeting Title") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(attendees, { attendees = it }, label = { Text("Attendee Email(s)") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(meetUrl, { meetUrl = it }, label = { Text("Meet / Video Link (optional)") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    val startMs = System.currentTimeMillis() + 86_400_000L
                    val endMs = startMs + 30 * 60_000L
                    ZestPillButton(
                        text = "Save & Open Calendar",
                        icon = Icons.Rounded.CalendarMonth,
                        containerColor = ZestTertiary,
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
                ZestCard(contentPadding = PaddingValues(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.title, style = MaterialTheme.typography.titleSmall, color = ZestInk)
                            Text(fmt.format(Date(m.startAtEpochMs)) + if (m.attendees.isNotBlank()) " · ${m.attendees}" else "", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                        }
                        ZestStatusBadge(m.status, ZestTertiarySoft, ZestTertiary)
                    }
                    if (m.status == MeetingStatus.SCHEDULED.name) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ZestFilterPill("Interested", false, { onUpdateMeetingOutcome(m.id, MeetingStatus.COMPLETED, "Interested", m.notes) })
                            ZestFilterPill("Diligence", false, { onUpdateMeetingOutcome(m.id, MeetingStatus.COMPLETED, "Diligence", m.notes) })
                            ZestFilterPill("Pass", false, { onUpdateMeetingOutcome(m.id, MeetingStatus.COMPLETED, "Pass", m.notes) })
                        }
                    } else if (m.outcome.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Outcome: ${m.outcome}", style = MaterialTheme.typography.labelMedium, color = ZestSuccess)
                    }
                }
            }
        }
    }
}

@Composable
private fun InvestmentMemoSection(
    activeProject: Project?,
    onSaveMemo: (String, String) -> Unit
) {
    var memoText by remember(activeProject?.id) { mutableStateOf(activeProject?.investmentMemo ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (activeProject == null) {
            item {
                ZestEmptyState(
                    icon = Icons.Rounded.Description,
                    title = "Create a project first",
                    description = "Your investment memo saves straight to your active fundraising round."
                )
            }
            return@LazyColumn
        }
        item {
            ZestCard(containerColor = ZestPrimarySoft.copy(alpha = 0.45f), borderColor = ZestPrimary.copy(alpha = 0.25f)) {
                Text(
                    text = "Core narrative for ${activeProject.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ZestInk
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Keep your wedge, traction proof, moat, and use of funds crisp and ready to share.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZestInk2
                )
            }
        }
        item {
            ZestCard {
                OutlinedTextField(
                    value = memoText,
                    onValueChange = { memoText = it },
                    placeholder = { Text("Problem, wedge, traction, moat, and use of funds…") },
                    minLines = 10,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                ZestPillButton(
                    text = "Save Memo",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = { onSaveMemo(activeProject.id, memoText) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "studio_save_memo_btn"
                )
            }
        }
    }
}

@Composable
private fun DailyBriefingSection(
    briefingState: AsyncUiState<String>,
    onGenerateBriefing: () -> Unit
) {
    val context = LocalContext.current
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ZestInverseCard {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ZestSecondary, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(12.dp))
                Text("Spoken Daily Briefing", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text(
                    "60-second audio recap of capital raised, open/CTR/reply metrics, and stalled investor deals.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZestPillButton(
                        text = if (briefingState is AsyncUiState.Loading) "Writing…" else "Generate Briefing",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = briefingState !is AsyncUiState.Loading,
                        onClick = onGenerateBriefing,
                        testTag = "studio_generate_briefing_btn"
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
            }
        }
        if (briefingState is AsyncUiState.Success) {
            item {
                ZestCard {
                    Text("Script", style = MaterialTheme.typography.labelMedium, color = ZestPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(briefingState.data, style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                }
            }
        } else if (briefingState is AsyncUiState.Error) {
            item {
                ZestCard(containerColor = ZestSecondarySoft) {
                    Text(briefingState.message, style = MaterialTheme.typography.bodySmall, color = ZestDanger)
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                Spacer(Modifier.height(4.dp))
                Text("Zero-permission file picker — keep spreadsheets portable.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZestPillButton(
                        text = "Pipeline CSV",
                        icon = Icons.Rounded.Download,
                        containerColor = ZestSuccess,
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
                Spacer(Modifier.height(4.dp))
                Text("Auto-maps Firm, Contact, Email, Sector, Check Size & detects duplicates.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                Spacer(Modifier.height(14.dp))
                ZestPillButton(
                    text = "Choose CSV File",
                    icon = Icons.Rounded.Upload,
                    onClick = { importLauncher.launch(arrayOf("text/*", "application/csv", "text/comma-separated-values")) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (previewRows.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("${previewRows.size} ready to import:", style = MaterialTheme.typography.labelMedium, color = ZestPrimary)
                    Spacer(Modifier.height(6.dp))
                    previewRows.take(5).forEach { inv ->
                        Text("• ${inv.firmName} (${inv.email.ifEmpty { "no email" }})", style = MaterialTheme.typography.bodySmall, color = ZestInk)
                    }
                    Spacer(Modifier.height(12.dp))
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
        if (!granted) onNotify("Notification permission denied — reminders remain visible on Overview.")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ZestCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Daily Send Cap", style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZestFilterPill("-10", false, { onUpdateDailyLimit((preferences.dailySendLimit - 10).coerceAtLeast(10)) })
                        Text("${preferences.dailySendLimit}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ZestPrimary)
                        ZestFilterPill("+10", false, { onUpdateDailyLimit((preferences.dailySendLimit + 10).coerceAtMost(250)) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(optOutDraft, { optOutDraft = it }, label = { Text("Default Opt-out Line") }, singleLine = false, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                ZestOutlinedPillButton("Save Opt-out Footer", onClick = { onUpdateOptOut(optOutDraft); onNotify("Opt-out footer saved") })
            }
        }

        item {
            ZestCard {
                Text("Do-Not-Contact Blocklist (${dncEntries.size})", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(dncEmail, { dncEmail = it }, placeholder = { Text("investor@fund.vc") }, singleLine = true, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f))
                    ZestPillButton("Block", enabled = "@" in dncEmail, onClick = { onAddDnc(dncEmail, "Manual blocklist"); dncEmail = "" })
                }
                dncEntries.forEach { entry ->
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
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
                Text("Reminders & Security", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Follow-up SLA (days)", style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZestFilterPill("-1d", false, { onUpdateFollowUpDays((preferences.followUpReminderDays - 1).coerceAtLeast(1)) })
                        Text("${preferences.followUpReminderDays}d", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ZestPrimary)
                        ZestFilterPill("+1d", false, { onUpdateFollowUpDays((preferences.followUpReminderDays + 1).coerceAtMost(30)) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Unresponsive Check Cadence", style = MaterialTheme.typography.labelMedium, color = ZestInk2)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(6, 12, 24).forEach { hrs ->
                        ZestFilterPill("${hrs}h", preferences.reminderCadenceHours == hrs, { onUpdateReminderCadence(hrs) })
                    }
                }
                Spacer(Modifier.height(10.dp))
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
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZestOutlinedPillButton("Send Test Alert", icon = Icons.Rounded.NotificationsActive, onClick = onSendTestReminder, modifier = Modifier.weight(1f))
                    ZestOutlinedPillButton("Scan Now", onClick = onCheckUnresponsiveNow, modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            ZestCard {
                Text("Solo Founder Account", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(2.dp))
                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                Spacer(Modifier.height(14.dp))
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
