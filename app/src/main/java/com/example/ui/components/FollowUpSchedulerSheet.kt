package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.components.LiquidGlassSheetDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FollowUpTask
import com.example.data.Investor
import com.example.data.TaskPriority
import com.example.data.UnresponsiveInvestorInfo
import com.example.data.safeTaskPriority
import com.example.ui.defaultTomorrowNineAmMs
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSecondarySoft
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestSuccessSoft
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestSurface2
import com.example.ui.theme.ZestWarning
import com.example.ui.theme.ZestWarningSoft
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val taskDateTimeFormat = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.US)

fun formatDueLabel(epochMs: Long): String = taskDateTimeFormat.format(Date(epochMs))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleFollowUpSheet(
    title: String = "Schedule Follow-Up",
    initialTitle: String = "",
    initialNotes: String = "",
    initialDueMs: Long = defaultTomorrowNineAmMs(),
    initialPriority: TaskPriority = TaskPriority.MEDIUM,
    investors: List<Investor> = emptyList(),
    lockedInvestor: Investor? = null,
    notificationsEnabled: Boolean = true,
    onConfirm: (investor: Investor?, taskTitle: String, dueMs: Long, priority: TaskPriority, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var taskTitle by remember { mutableStateOf(initialTitle) }
    var taskNotes by remember { mutableStateOf(initialNotes) }
    var dueMs by remember { mutableLongStateOf(initialDueMs) }
    var priority by remember { mutableStateOf(initialPriority) }
    var selectedInvestor by remember { mutableStateOf(lockedInvestor) }

    val openDatePicker = {
        val cal = Calendar.getInstance().apply { timeInMillis = dueMs }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = dueMs
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                dueMs = updated.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val openTimePicker = {
        val cal = Calendar.getInstance().apply { timeInMillis = dueMs }
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = dueMs
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                dueMs = updated.timeInMillis
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LiquidGlassSheetDefaults.containerColor(),
        scrimColor = LiquidGlassSheetDefaults.scrimColor(),
        dragHandle = { LiquidGlassSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = ZestInk)

            // Investor selector (if not locked to a specific investor)
            if (lockedInvestor == null && investors.isNotEmpty()) {
                Text("Link Investor (optional)", style = MaterialTheme.typography.labelMedium, color = ZestInk2)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZestFilterPill("None", selectedInvestor == null, { selectedInvestor = null })
                    investors.take(15).forEach { inv ->
                        val label = inv.firmName.ifEmpty { inv.contactName }
                        ZestFilterPill(
                            label = label,
                            selected = selectedInvestor?.id == inv.id,
                            onClick = {
                                selectedInvestor = inv
                                if (taskTitle.isBlank()) {
                                    taskTitle = "Follow up with ${inv.contactName.ifEmpty { inv.firmName }}"
                                }
                            }
                        )
                    }
                }
            } else if (lockedInvestor != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZestPrimarySoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Linked to ${lockedInvestor.firmName}" +
                            if (lockedInvestor.contactName.isNotBlank()) " · ${lockedInvestor.contactName}" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZestPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = taskTitle,
                onValueChange = { taskTitle = it },
                label = { Text("Task Title") },
                placeholder = { Text("e.g. Send updated deck & nudge on decision") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("schedule_task_title_input")
            )

            // Quick Due Presets
            Text("When to Remind", style = MaterialTheme.typography.labelMedium, color = ZestInk2)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZestFilterPill("In 2h", false, { dueMs = System.currentTimeMillis() + 2 * 3_600_000L })
                ZestFilterPill("Tomorrow 9a", false, { dueMs = defaultTomorrowNineAmMs() })
                ZestFilterPill("+3 Days", false, {
                    dueMs = defaultTomorrowNineAmMs() + 2 * 86_400_000L
                })
                ZestFilterPill("+1 Week", false, {
                    dueMs = defaultTomorrowNineAmMs() + 6 * 86_400_000L
                })
            }

            // Custom Date & Time Picker Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZestOutlinedPillButton(
                    text = SimpleDateFormat("EEE, MMM d", Locale.US).format(Date(dueMs)),
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = openDatePicker,
                    modifier = Modifier.weight(1f)
                )
                ZestOutlinedPillButton(
                    text = SimpleDateFormat("h:mm a", Locale.US).format(Date(dueMs)),
                    icon = Icons.Rounded.AccessTime,
                    onClick = openTimePicker,
                    modifier = Modifier.weight(1f)
                )
            }

            // Priority Pills
            Text("Priority", style = MaterialTheme.typography.labelMedium, color = ZestInk2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { p ->
                    ZestFilterPill(p.name, priority == p, { priority = p })
                }
            }

            OutlinedTextField(
                value = taskNotes,
                onValueChange = { taskNotes = it },
                label = { Text("Notes / Context (optional)") },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Reminder Status Hint
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (notificationsEnabled) ZestSuccessSoft else ZestWarningSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (notificationsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (notificationsEnabled) ZestSuccess else ZestWarning,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (notificationsEnabled) "Local reminder scheduled for ${formatDueLabel(dueMs)}"
                        else "Notifications are off — enable in Studio Settings to get alerts.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (notificationsEnabled) ZestSuccess else ZestWarning
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            ZestPillButton(
                text = "Save & Schedule Reminder",
                icon = Icons.Rounded.Schedule,
                enabled = taskTitle.isNotBlank(),
                onClick = {
                    onConfirm(selectedInvestor, taskTitle.trim(), dueMs, priority, taskNotes.trim())
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "schedule_task_confirm_btn"
            )
        }
    }
}

@Composable
fun UnresponsiveInvestorCard(
    info: UnresponsiveInvestorInfo,
    onScheduleClick: () -> Unit,
    onOpenInvestor: (() -> Unit)? = null
) {
    val inv = info.investor
    val urgent = info.daysSinceContact >= info.slaDays * 2
    ZestCard(
        onClick = onOpenInvestor,
        borderColor = if (urgent) ZestDanger.copy(alpha = 0.45f) else ZestSecondary.copy(alpha = 0.55f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = if (urgent) ZestDanger else ZestSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        inv.firmName,
                        style = MaterialTheme.typography.titleSmall,
                        color = ZestInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    listOf(inv.contactName, info.projectName).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = ZestInk2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ZestStatusBadge(
                        label = "${info.daysSinceContact}d no reply",
                        bgColor = if (urgent) ZestDangerSoft else ZestSecondarySoft,
                        fgColor = if (urgent) ZestDanger else ZestWarning
                    )
                    ZestStatusBadge(
                        label = "SLA ${info.slaDays}d",
                        bgColor = ZestSurface2,
                        fgColor = ZestInk2
                    )
                    if (info.hasOpenTask) {
                        ZestStatusBadge("Scheduled", ZestSuccessSoft, ZestSuccess)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            if (!info.hasOpenTask) {
                ZestPillButton(
                    text = "Remind",
                    icon = Icons.Rounded.Schedule,
                    onClick = onScheduleClick,
                    containerColor = if (urgent) ZestDanger else ZestPrimary,
                    testTag = "remind_unresponsive_btn"
                )
            } else {
                ZestOutlinedPillButton(
                    text = "Add",
                    onClick = onScheduleClick
                )
            }
        }
    }
}

@Composable
fun FollowUpTaskRow(
    task: FollowUpTask,
    onToggle: () -> Unit,
    onSnooze: () -> Unit,
    onReschedule: () -> Unit,
    onDelete: () -> Unit
) {
    val now = System.currentTimeMillis()
    val isOverdue = !task.completed && task.dueAtEpochMs < now
    val isDueToday = !task.completed && task.dueAtEpochMs in now..(now + 86_400_000L)
    val priority = safeTaskPriority(task.priority)
    val (pBg, pFg) = when (priority) {
        TaskPriority.HIGH -> ZestDangerSoft to ZestDanger
        TaskPriority.MEDIUM -> ZestPrimarySoft to ZestPrimary
        TaskPriority.LOW -> ZestSurface2 to ZestInk2
    }

    ZestCard(
        borderColor = if (isOverdue) ZestDanger.copy(alpha = 0.45f) else ZestSurface2,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Checkbox(checked = task.completed, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.completed) ZestInk2 else ZestInk
                )
                if (task.notes.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestInk2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZestStatusBadge(
                        label = when {
                            isOverdue -> "Overdue · ${formatDueLabel(task.dueAtEpochMs)}"
                            isDueToday -> "Today · ${SimpleDateFormat("h:mm a", Locale.US).format(Date(task.dueAtEpochMs))}"
                            else -> formatDueLabel(task.dueAtEpochMs)
                        },
                        bgColor = when {
                            isOverdue -> ZestDangerSoft
                            isDueToday -> ZestWarningSoft
                            else -> ZestSurface2
                        },
                        fgColor = when {
                            isOverdue -> ZestDanger
                            isDueToday -> ZestWarning
                            else -> ZestInk2
                        }
                    )
                    ZestStatusBadge(priority.name, pBg, pFg)
                    if (task.investorName.isNotBlank()) {
                        ZestStatusBadge(task.investorName, ZestPrimarySoft, ZestPrimary)
                    }
                }
                if (!task.completed) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onReschedule) {
                            Icon(Icons.Rounded.AccessTime, contentDescription = "Reschedule", tint = ZestPrimary, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onSnooze) {
                            Icon(Icons.Rounded.Snooze, contentDescription = "Snooze 2 days", tint = ZestWarning, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = ZestDanger, modifier = Modifier.size(19.dp))
                        }
                    }
                } else {
                    Row {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = ZestInk2, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
