package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsEngine
import com.example.data.AsyncUiState
import com.example.data.CommitmentStatus
import com.example.data.DuplicateDetector
import com.example.data.FollowUpTask
import com.example.data.Investor
import com.example.data.InvestorNote
import com.example.data.PipelineStage
import com.example.data.Project
import com.example.data.ResponseStatus
import com.example.data.StageEvent
import com.example.data.StageKind
import com.example.data.TaskPriority
import com.example.data.UnresponsiveInvestorInfo
import com.example.data.safeCommitmentStatus
import com.example.data.safeResponseStatus
import com.example.data.safeTaskPriority
import com.example.ui.components.FollowUpTaskRow
import com.example.ui.components.LiquidGlassSheetDefaults
import com.example.ui.components.ScheduleFollowUpSheet
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestEmptyState
import com.example.ui.components.ZestFilterPill
import com.example.ui.components.ZestOutlinedPillButton
import com.example.ui.components.ZestPillButton
import com.example.ui.components.ZestStatusBadge
import com.example.ui.components.commitmentStatusVisuals
import com.example.ui.components.responseStatusVisuals
import com.example.ui.components.stageColor
import com.example.ui.defaultTomorrowNineAmMs
import com.example.ui.theme.TabularStyle
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSecondarySoft
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestSurface2
import com.example.ui.theme.ZestWarning

@Composable
fun PipelineScreen(
    activeProject: Project?,
    stages: List<PipelineStage>,
    investors: List<Investor>,
    notes: List<InvestorNote>,
    stageEvents: List<StageEvent>,
    tasks: List<FollowUpTask>,
    unresponsiveDetails: List<UnresponsiveInvestorInfo>,
    notificationsEnabled: Boolean,
    focusInvestorId: String? = null,
    onConsumeFocusInvestor: () -> Unit = {},
    preCallBriefState: AsyncUiState<String>,
    onCreateProject: () -> Unit,
    onAddInvestor: (Investor, String) -> Unit,
    onMoveInvestor: (Investor, PipelineStage) -> Unit,
    onUpdateCommitment: (String, CommitmentStatus, Double) -> Unit,
    onUpdateResponse: (String, ResponseStatus) -> Unit,
    onToggleDnc: (Investor, Boolean) -> Unit,
    onDeleteInvestor: (Investor, () -> Unit) -> Unit,
    onAddNote: (String, String, String) -> Unit,
    onAddTask: (String, String, String, String, Long, TaskPriority, String) -> Unit,
    onToggleTask: (FollowUpTask) -> Unit,
    onSnoozeTask: (FollowUpTask, Int) -> Unit,
    onRescheduleTask: (FollowUpTask, Long, TaskPriority, String) -> Unit,
    onDeleteTask: (FollowUpTask) -> Unit,
    onAutoScheduleAllUnresponsive: (List<UnresponsiveInvestorInfo>) -> Unit,
    onScheduleUnresponsive: (UnresponsiveInvestorInfo) -> Unit,
    onGeneratePreCallBrief: (Investor, Project) -> Unit,
    onAddStage: (String, String, StageKind, String) -> Unit,
    onUpdateStage: (PipelineStage, String, StageKind, Boolean) -> Unit,
    onMoveStageOrder: (PipelineStage, Int) -> Unit,
    onBulkMoveInvestors: (List<Investor>, PipelineStage) -> Unit = { _, _ -> },
    onBulkMarkDnc: (List<Investor>) -> Unit = {},
    onBulkDeleteInvestors: (List<Investor>) -> Unit = {},
    onBulkQueueEmail: (Set<String>) -> Unit = {},
    onMergeDuplicates: (Investor, List<Investor>) -> Unit = { _, _ -> }
) {
    var selectedInvestorId by remember { mutableStateOf<String?>(null) }
    var showAddInvestor by remember { mutableStateOf(false) }
    var showStageManager by remember { mutableStateOf(false) }
    var boardView by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var stageFilterId by remember { mutableStateOf<String?>(null) }
    var unresponsiveOnly by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkMoveDialog by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    var showMergeSheet by remember { mutableStateOf(false) }

    LaunchedEffect(focusInvestorId) {
        if (!focusInvestorId.isNullOrBlank()) {
            selectedInvestorId = focusInvestorId
            onConsumeFocusInvestor()
        }
    }

    LaunchedEffect(investors) {
        val valid = investors.map { it.id }.toSet()
        selectedIds = selectedIds.intersect(valid)
        if (selectedIds.isEmpty() && selectMode) {
            // Keep select mode active only if user explicitly toggled it; don't force exit here.
        }
    }

    val duplicateGroups = remember(investors) { DuplicateDetector.findDuplicateGroups(investors) }

    val activeStages = remember(stages) { stages.filter { !it.archived }.sortedBy { it.position } }
    val unresponsiveMap = remember(unresponsiveDetails) { unresponsiveDetails.associateBy { it.investor.id } }
    val selectedInvestor = remember(selectedInvestorId, investors) { investors.firstOrNull { it.id == selectedInvestorId } }

    if (selectedInvestor != null && activeProject != null) {
        BackHandler { selectedInvestorId = null }
        InvestorDetailView(
            investor = selectedInvestor,
            project = activeProject,
            stages = activeStages,
            notes = notes.filter { it.investorId == selectedInvestor.id },
            events = stageEvents.filter { it.investorId == selectedInvestor.id }.sortedByDescending { it.occurredAt?.toDate()?.time ?: 0L },
            investorTasks = tasks.filter { it.investorId == selectedInvestor.id }
                .sortedWith(compareBy<FollowUpTask> { it.completed }.thenBy { it.dueAtEpochMs }),
            unresponsiveInfo = unresponsiveMap[selectedInvestor.id],
            notificationsEnabled = notificationsEnabled,
            preCallBriefState = preCallBriefState,
            onBack = { selectedInvestorId = null },
            onMoveStage = { onMoveInvestor(selectedInvestor, it) },
            onUpdateCommitment = { st, amt -> onUpdateCommitment(selectedInvestor.id, st, amt) },
            onUpdateResponse = { onUpdateResponse(selectedInvestor.id, it) },
            onToggleDnc = { onToggleDnc(selectedInvestor, it) },
            onDelete = { onDeleteInvestor(selectedInvestor) { selectedInvestorId = null } },
            onAddNote = { body -> onAddNote(activeProject.id, selectedInvestor.id, body) },
            onScheduleTask = { title, dueMs, priority, notesStr ->
                onAddTask(
                    activeProject.id,
                    selectedInvestor.id,
                    selectedInvestor.contactName.ifEmpty { selectedInvestor.firmName },
                    title,
                    dueMs,
                    priority,
                    notesStr
                )
            },
            onToggleTask = onToggleTask,
            onSnoozeTask = onSnoozeTask,
            onRescheduleTask = onRescheduleTask,
            onDeleteTask = onDeleteTask,
            onGenerateBrief = { onGeneratePreCallBrief(selectedInvestor, activeProject) }
        )
        return
    }

    if (activeProject == null) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
            ZestEmptyState(
                icon = Icons.Rounded.Groups,
                title = "No project selected",
                description = "Create a fundraising project first to manage investor pipeline stages.",
                actionText = "Create Project",
                onAction = onCreateProject
            )
        }
        return
    }

    val filtered = investors.filter { inv ->
        val matchesStage = stageFilterId == null || inv.stageId == stageFilterId
        val matchesUnresponsive = !unresponsiveOnly || inv.id in unresponsiveMap
        val q = searchQuery.trim().lowercase()
        val matchesQ = q.isEmpty() ||
            inv.firmName.lowercase().contains(q) ||
            inv.contactName.lowercase().contains(q) ||
            inv.email.lowercase().contains(q) ||
            inv.industryFocus.lowercase().contains(q)
        matchesStage && matchesUnresponsive && matchesQ
    }.sortedByDescending { it.fitScore }

    val unscheduledUnresponsive = unresponsiveDetails.filter { !it.hasOpenTask }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (unscheduledUnresponsive.isNotEmpty()) {
                ZestCard(
                    containerColor = ZestSecondarySoft,
                    borderColor = ZestSecondary.copy(alpha = 0.6f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = ZestWarning, modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    "${unscheduledUnresponsive.size} unresponsive investor(s)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ZestInk
                                )
                                Text(
                                    "Past ${activeProject.followUpSlaDays}d SLA with no follow-up scheduled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZestInk2
                                )
                            }
                        }
                        ZestPillButton(
                            text = "Schedule All",
                            icon = Icons.Rounded.Schedule,
                            containerColor = ZestWarning,
                            onClick = { onAutoScheduleAllUnresponsive(unscheduledUnresponsive) }
                        )
                    }
                }
            }

            if (duplicateGroups.isNotEmpty() && !selectMode) {
                ZestCard(
                    containerColor = ZestPrimarySoft,
                    borderColor = ZestPrimary.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.MergeType, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    "${duplicateGroups.size} duplicate group${if (duplicateGroups.size > 1) "s" else ""} found",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ZestInk
                                )
                                Text(
                                    "Merge matching records to keep your pipeline clean",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZestInk2
                                )
                            }
                        }
                        ZestPillButton(
                            text = "Merge",
                            icon = Icons.Rounded.MergeType,
                            onClick = { showMergeSheet = true },
                            modifier = Modifier.testTag("pipeline_open_merge_button")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search investors, firms, sectors…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ZestFilterPill("List", !boardView, { boardView = false }, modifier = Modifier.testTag("pipeline_view_list_pill"))
                    ZestFilterPill("Board", boardView, { boardView = true; selectMode = false; selectedIds = emptySet() }, modifier = Modifier.testTag("pipeline_view_board_pill"))
                    if (!boardView) {
                        ZestFilterPill(
                            label = if (selectMode) "Done" else "Select",
                            selected = selectMode,
                            onClick = {
                                selectMode = !selectMode
                                if (!selectMode) selectedIds = emptySet()
                            },
                            modifier = Modifier.testTag("pipeline_select_mode_pill")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (selectMode) {
                        val allFilteredIds = filtered.map { it.id }.toSet()
                        val allSelected = allFilteredIds.isNotEmpty() && allFilteredIds.all { it in selectedIds }
                        TextButton(
                            onClick = {
                                selectedIds = if (allSelected) emptySet() else allFilteredIds
                            },
                            modifier = Modifier.testTag("pipeline_select_all_button")
                        ) {
                            Text(if (allSelected) "Clear" else "All (${allFilteredIds.size})")
                        }
                    } else {
                        ZestOutlinedPillButton("Stages", icon = Icons.Rounded.Tune, onClick = { showStageManager = true })
                        ZestPillButton("Add", icon = Icons.Rounded.Add, onClick = { showAddInvestor = true })
                    }
                }
            }
            if (!boardView) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZestFilterPill(
                        "All (${investors.size})",
                        stageFilterId == null && !unresponsiveOnly,
                        { stageFilterId = null; unresponsiveOnly = false }
                    )
                    if (unresponsiveDetails.isNotEmpty()) {
                        ZestFilterPill(
                            "Unresponsive (${unresponsiveDetails.size})",
                            unresponsiveOnly,
                            { unresponsiveOnly = !unresponsiveOnly; if (unresponsiveOnly) stageFilterId = null }
                        )
                    }
                    activeStages.forEach { st ->
                        val count = investors.count { it.stageId == st.id }
                        ZestFilterPill(
                            "${st.label} ($count)",
                            stageFilterId == st.id && !unresponsiveOnly,
                            { stageFilterId = st.id; unresponsiveOnly = false }
                        )
                    }
                }
            }
        }

        if (boardView) {
            LazyRow(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 148.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(activeStages, key = { it.id }) { st ->
                    val colInvestors = filtered.filter { it.stageId == st.id }
                    val colCommit = colInvestors.sumOf { it.commitmentAmount }
                    val stIdx = activeStages.indexOfFirst { it.id == st.id }
                    val prevStage = activeStages.getOrNull(stIdx - 1)
                    val nextStage = activeStages.getOrNull(stIdx + 1)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ZestSurface2,
                        modifier = Modifier.width(276.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(stageColor(st.colorToken)))
                                    Column {
                                        Text(st.label, style = MaterialTheme.typography.titleMedium, color = ZestInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (colCommit > 0) {
                                            Text(
                                                AnalyticsEngine.formatCompactMoney(colCommit, activeProject.currency),
                                                style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                                color = ZestInk2
                                            )
                                        }
                                    }
                                }
                                ZestStatusBadge("${colInvestors.size}", ZestSurface, ZestInk2)
                            }
                            if (colInvestors.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ZestSurface.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "No investors in this stage",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZestInk2,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(colInvestors, key = { it.id }) { inv ->
                                        val unresp = unresponsiveMap[inv.id]
                                        ZestCard(
                                            onClick = { selectedInvestorId = inv.id },
                                            borderColor = if (unresp != null) ZestSecondary.copy(alpha = 0.65f) else ZestLine,
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(inv.firmName, style = MaterialTheme.typography.titleSmall, color = ZestInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(inv.contactName.ifEmpty { inv.checkSizeRange }, style = MaterialTheme.typography.labelSmall, color = ZestInk2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                if (inv.fitScore > 0) {
                                                    ZestStatusBadge("${inv.fitScore}%", ZestPrimarySoft, ZestPrimary)
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    val (rLabel, rBg, rFg) = responseStatusVisuals(safeResponseStatus(inv.responseStatus))
                                                    ZestStatusBadge(rLabel, rBg, rFg)
                                                    if (inv.commitmentAmount > 0) {
                                                        ZestStatusBadge(
                                                            AnalyticsEngine.formatCompactMoney(inv.commitmentAmount, activeProject.currency),
                                                            ZestSurface2,
                                                            ZestInk
                                                        )
                                                    }
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (prevStage != null) {
                                                        IconButton(onClick = { onMoveInvestor(inv, prevStage) }) {
                                                            Icon(
                                                                Icons.AutoMirrored.Rounded.ArrowBack,
                                                                contentDescription = "Move back to ${prevStage.label}",
                                                                tint = ZestInk2,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                    if (nextStage != null) {
                                                        IconButton(onClick = { onMoveInvestor(inv, nextStage) }) {
                                                            Icon(
                                                                Icons.AutoMirrored.Rounded.ArrowForward,
                                                                contentDescription = "Move forward to ${nextStage.label}",
                                                                tint = ZestPrimary,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val stageMap = activeStages.associateBy { it.id }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = if (selectMode && selectedIds.isNotEmpty()) 216.dp else 148.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            ZestEmptyState(
                                icon = Icons.Rounded.Groups,
                                title = "No investors here yet",
                                description = "Add investors manually, import a CSV in Studio, or discover ranked matches in the Match tab.",
                                actionText = "Add Investor",
                                onAction = { showAddInvestor = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { inv ->
                            val st = stageMap[inv.stageId]
                            val (rLabel, rBg, rFg) = responseStatusVisuals(safeResponseStatus(inv.responseStatus))
                            val (cLabel, cBg, cFg) = commitmentStatusVisuals(safeCommitmentStatus(inv.commitmentStatus))
                            val unresp = unresponsiveMap[inv.id]
                            val isSelected = inv.id in selectedIds
                            ZestCard(
                                onClick = {
                                    if (selectMode) {
                                        selectedIds = if (isSelected) selectedIds - inv.id else selectedIds + inv.id
                                    } else {
                                        selectedInvestorId = inv.id
                                    }
                                },
                                borderColor = when {
                                    isSelected -> ZestPrimary
                                    unresp != null -> ZestSecondary.copy(alpha = 0.7f)
                                    else -> ZestLine
                                },
                                containerColor = if (isSelected) ZestPrimarySoft.copy(alpha = 0.5f) else ZestSurface,
                                contentPadding = PaddingValues(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    if (selectMode) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedIds = if (checked) selectedIds + inv.id else selectedIds - inv.id
                                            },
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inv.firmName, style = MaterialTheme.typography.titleMedium, color = ZestInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            listOf(inv.contactName, inv.role, inv.checkSizeRange).filter { it.isNotBlank() }.joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ZestInk2,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (inv.fitScore > 0) {
                                        ZestStatusBadge("${inv.fitScore}% Fit", ZestPrimarySoft, ZestPrimary)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    st?.let { ZestStatusBadge(it.label, stageColor(it.colorToken).copy(alpha = 0.14f), stageColor(it.colorToken)) }
                                    ZestStatusBadge(rLabel, rBg, rFg)
                                    if (unresp != null) {
                                        val urgent = unresp.daysSinceContact >= unresp.slaDays * 2
                                        ZestStatusBadge(
                                            "${unresp.daysSinceContact}d no reply",
                                            if (urgent) ZestDangerSoft else ZestSecondarySoft,
                                            if (urgent) ZestDanger else ZestWarning
                                        )
                                        if (!unresp.hasOpenTask && !selectMode) {
                                            Surface(
                                                onClick = { onScheduleUnresponsive(unresp) },
                                                shape = RoundedCornerShape(50),
                                                color = ZestPrimarySoft,
                                                contentColor = ZestPrimary
                                            ) {
                                                Text(
                                                    "Remind",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (inv.commitmentAmount > 0 || safeCommitmentStatus(inv.commitmentStatus) != CommitmentStatus.NONE) {
                                        ZestStatusBadge("$cLabel ${AnalyticsEngine.formatCompactMoney(inv.commitmentAmount, activeProject.currency)}", cBg, cFg)
                                    }
                                    if (inv.doNotContact) {
                                        ZestStatusBadge("DNC", ZestDangerSoft, ZestDanger)
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectMode && selectedIds.isNotEmpty()) {
                    val chosen = investors.filter { it.id in selectedIds }
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = ZestSurface,
                        tonalElevation = 6.dp,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 112.dp)
                            .testTag("pipeline_bulk_action_bar")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Checklist, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(18.dp))
                                    Text("${chosen.size} selected", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                                }
                                IconButton(onClick = { selectedIds = emptySet(); selectMode = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear selection", tint = ZestInk2)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ZestPillButton(
                                    text = "Move Stage",
                                    icon = Icons.Rounded.DriveFileMove,
                                    onClick = { showBulkMoveDialog = true },
                                    modifier = Modifier.testTag("bulk_move_stage_button")
                                )
                                ZestOutlinedPillButton(
                                    text = "Queue Email",
                                    icon = Icons.Rounded.Email,
                                    onClick = {
                                        onBulkQueueEmail(chosen.map { it.id }.toSet())
                                        selectedIds = emptySet()
                                        selectMode = false
                                    },
                                    modifier = Modifier.testTag("bulk_queue_email_button")
                                )
                                ZestOutlinedPillButton(
                                    text = "Mark DNC",
                                    icon = Icons.Rounded.Block,
                                    onClick = {
                                        onBulkMarkDnc(chosen)
                                        selectedIds = emptySet()
                                        selectMode = false
                                    },
                                    modifier = Modifier.testTag("bulk_mark_dnc_button")
                                )
                                ZestOutlinedPillButton(
                                    text = "Delete",
                                    icon = Icons.Rounded.DeleteOutline,
                                    onClick = { showBulkDeleteDialog = true },
                                    modifier = Modifier.testTag("bulk_delete_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBulkMoveDialog) {
        val chosen = investors.filter { it.id in selectedIds }
        AlertDialog(
            onDismissRequest = { showBulkMoveDialog = false },
            title = { Text("Move ${chosen.size} investor(s)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeStages.forEach { st ->
                        Surface(
                            onClick = {
                                onBulkMoveInvestors(chosen, st)
                                showBulkMoveDialog = false
                                selectedIds = emptySet()
                                selectMode = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = ZestSurface2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(stageColor(st.colorToken)))
                                Text(st.label, style = MaterialTheme.typography.titleSmall, color = ZestInk)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showBulkMoveDialog = false }) { Text("Cancel") } }
        )
    }

    if (showBulkDeleteDialog) {
        val chosen = investors.filter { it.id in selectedIds }
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            title = { Text("Delete ${chosen.size} investor(s)?") },
            text = { Text("This permanently removes the selected investors from ${activeProject.name}.") },
            confirmButton = {
                TextButton(onClick = {
                    onBulkDeleteInvestors(chosen)
                    showBulkDeleteDialog = false
                    selectedIds = emptySet()
                    selectMode = false
                }) {
                    Text("Delete", color = ZestDanger)
                }
            },
            dismissButton = { TextButton(onClick = { showBulkDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    if (showMergeSheet) {
        MergeDuplicatesSheet(
            duplicateGroups = duplicateGroups,
            currency = activeProject.currency,
            onMergeGroup = { primary, others -> onMergeDuplicates(primary, others) },
            onDismiss = { showMergeSheet = false }
        )
    }

    if (showAddInvestor) {
        AddInvestorSheet(
            projectId = activeProject.id,
            entryStage = activeStages.firstOrNull(),
            onAdd = onAddInvestor,
            onDismiss = { showAddInvestor = false }
        )
    }

    if (showStageManager) {
        StageManagerSheet(
            projectId = activeProject.id,
            stages = activeStages,
            investors = investors,
            onAddStage = onAddStage,
            onUpdateStage = onUpdateStage,
            onMoveOrder = onMoveStageOrder,
            onDismiss = { showStageManager = false }
        )
    }
}

@Composable
private fun InvestorDetailView(
    investor: Investor,
    project: Project,
    stages: List<PipelineStage>,
    notes: List<InvestorNote>,
    events: List<StageEvent>,
    investorTasks: List<FollowUpTask>,
    unresponsiveInfo: UnresponsiveInvestorInfo?,
    notificationsEnabled: Boolean,
    preCallBriefState: AsyncUiState<String>,
    onBack: () -> Unit,
    onMoveStage: (PipelineStage) -> Unit,
    onUpdateCommitment: (CommitmentStatus, Double) -> Unit,
    onUpdateResponse: (ResponseStatus) -> Unit,
    onToggleDnc: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onAddNote: (String) -> Unit,
    onScheduleTask: (String, Long, TaskPriority, String) -> Unit,
    onToggleTask: (FollowUpTask) -> Unit,
    onSnoozeTask: (FollowUpTask, Int) -> Unit,
    onRescheduleTask: (FollowUpTask, Long, TaskPriority, String) -> Unit,
    onDeleteTask: (FollowUpTask) -> Unit,
    onGenerateBrief: () -> Unit
) {
    val context = LocalContext.current
    var commitAmountText by remember(investor.id) { mutableStateOf(if (investor.commitmentAmount > 0) investor.commitmentAmount.toLong().toString() else "") }
    var newNoteText by remember { mutableStateOf("") }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<FollowUpTask?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to pipeline")
                }
                Column {
                    Text(investor.firmName, style = MaterialTheme.typography.headlineSmall, color = ZestInk)
                    Text(
                        listOf(investor.contactName, investor.role).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestInk2
                    )
                }
            }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete investor", tint = ZestDanger)
            }
        }

        if (unresponsiveInfo != null) {
            val urgent = unresponsiveInfo.daysSinceContact >= unresponsiveInfo.slaDays * 2
            ZestCard(
                containerColor = if (urgent) ZestDangerSoft else ZestSecondarySoft,
                borderColor = if (urgent) ZestDanger.copy(alpha = 0.45f) else ZestSecondary.copy(alpha = 0.6f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Awaiting reply · ${unresponsiveInfo.daysSinceContact} days",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (urgent) ZestDanger else ZestWarning
                        )
                        Text(
                            "Past your ${unresponsiveInfo.slaDays}-day follow-up SLA",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZestInk2
                        )
                    }
                    ZestPillButton(
                        text = "Remind Me",
                        icon = Icons.Rounded.Schedule,
                        containerColor = if (urgent) ZestDanger else ZestPrimary,
                        onClick = { showScheduleSheet = true }
                    )
                }
            }
        }

        // Quick Actions
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (investor.email.isNotBlank()) {
                ZestPillButton(
                    text = "Email",
                    icon = Icons.Rounded.Email,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${investor.email}")))
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            ZestOutlinedPillButton(
                text = if (investor.doNotContact) "Unblock DNC" else "Mark DNC",
                icon = Icons.Rounded.Block,
                onClick = { onToggleDnc(!investor.doNotContact) },
                modifier = Modifier.weight(1f)
            )
        }

        // Stage Mover
        ZestCard {
            Text("Pipeline Stage", style = MaterialTheme.typography.titleSmall, color = ZestInk)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stages.forEach { st ->
                    ZestFilterPill(
                        label = st.label,
                        selected = investor.stageId == st.id,
                        onClick = { onMoveStage(st) }
                    )
                }
            }
        }

        // Commitment / Funds Raised Logger
        ZestCard {
            Text("Commitment & Check Size", style = MaterialTheme.typography.titleSmall, color = ZestInk)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommitmentStatus.entries.forEach { st ->
                    ZestFilterPill(
                        label = commitmentStatusVisuals(st).first,
                        selected = safeCommitmentStatus(investor.commitmentStatus) == st,
                        onClick = {
                            onUpdateCommitment(st, commitAmountText.replace(",", "").toDoubleOrNull() ?: investor.commitmentAmount)
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = commitAmountText,
                    onValueChange = { commitAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (${project.currency})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                ZestPillButton(
                    text = "Save",
                    onClick = {
                        onUpdateCommitment(
                            safeCommitmentStatus(investor.commitmentStatus).let { if (it == CommitmentStatus.NONE) CommitmentStatus.SOFT else it },
                            commitAmountText.toDoubleOrNull() ?: 0.0
                        )
                    }
                )
            }
        }

        // Response Sentiment Tagging
        ZestCard {
            Text("Response Status", style = MaterialTheme.typography.titleSmall, color = ZestInk)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResponseStatus.entries.forEach { st ->
                    ZestFilterPill(
                        label = responseStatusVisuals(st).first,
                        selected = safeResponseStatus(investor.responseStatus) == st,
                        onClick = { onUpdateResponse(st) }
                    )
                }
            }
        }

        // AI Pre-Call Brief
        ZestCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("AI Pre-Call Brief", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                ZestPillButton("Generate", icon = Icons.Rounded.AutoAwesome, onClick = onGenerateBrief)
            }
            when (preCallBriefState) {
                is AsyncUiState.Loading -> {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator(color = ZestPrimary, modifier = Modifier.size(22.dp))
                }
                is AsyncUiState.Success -> {
                    Spacer(Modifier.height(8.dp))
                    Text(preCallBriefState.data, style = MaterialTheme.typography.bodySmall, color = ZestInk)
                }
                is AsyncUiState.Error -> {
                    Spacer(Modifier.height(8.dp))
                    Text(preCallBriefState.message, style = MaterialTheme.typography.bodySmall, color = ZestDanger)
                }
                else -> Unit
            }
        }

        // Scheduled Follow-Up Tasks for this investor
        ZestCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Follow-Up Reminders (${investorTasks.count { !it.completed }})", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                ZestPillButton(
                    text = "Schedule",
                    icon = Icons.Rounded.Schedule,
                    onClick = { showScheduleSheet = true }
                )
            }
            Spacer(Modifier.height(8.dp))
            if (investorTasks.isEmpty()) {
                Text(
                    "No follow-up tasks scheduled yet. Set a reminder date and time so this investor doesn't slip.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZestInk2
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    investorTasks.forEach { task ->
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
        }

        // Notes
        ZestCard {
            Text("Private Notes", style = MaterialTheme.typography.titleSmall, color = ZestInk)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newNoteText, { newNoteText = it }, placeholder = { Text("Add call note or context…") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                ZestPillButton("Post", enabled = newNoteText.isNotBlank(), onClick = { onAddNote(newNoteText); newNoteText = "" })
            }
            Spacer(Modifier.height(8.dp))
            notes.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.forEach { n ->
                Surface(shape = RoundedCornerShape(12.dp), color = ZestSurface2, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = ZestInk, modifier = Modifier.padding(10.dp))
                }
            }
        }

        // Timeline
        if (events.isNotEmpty()) {
            ZestCard {
                Text("Stage History (${events.size})", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                Spacer(Modifier.height(6.dp))
                events.forEach { ev ->
                    Text("• Moved to ${ev.toStageLabel}", style = MaterialTheme.typography.bodySmall, color = ZestInk2, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }
    }

    if (showScheduleSheet) {
        val defaultTitle = if (unresponsiveInfo != null) {
            "Follow up with ${investor.contactName.ifEmpty { investor.firmName }} (${unresponsiveInfo.daysSinceContact}d awaiting reply)"
        } else {
            "Follow up with ${investor.contactName.ifEmpty { investor.firmName }}"
        }
        ScheduleFollowUpSheet(
            title = "Schedule Follow-Up",
            initialTitle = defaultTitle,
            initialDueMs = defaultTomorrowNineAmMs(),
            initialPriority = if (unresponsiveInfo != null && unresponsiveInfo.daysSinceContact >= unresponsiveInfo.slaDays * 2) TaskPriority.HIGH else TaskPriority.MEDIUM,
            lockedInvestor = investor,
            notificationsEnabled = notificationsEnabled,
            onConfirm = { _, t, dueMs, prio, note -> onScheduleTask(t, dueMs, prio, note) },
            onDismiss = { showScheduleSheet = false }
        )
    }

    editingTask?.let { task ->
        ScheduleFollowUpSheet(
            title = "Reschedule Follow-Up",
            initialTitle = task.title,
            initialNotes = task.notes,
            initialDueMs = task.dueAtEpochMs,
            initialPriority = safeTaskPriority(task.priority),
            lockedInvestor = investor,
            notificationsEnabled = notificationsEnabled,
            onConfirm = { _, _, dueMs, prio, note -> onRescheduleTask(task, dueMs, prio, note) },
            onDismiss = { editingTask = null }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove ${investor.firmName}?") },
            text = { Text("This deletes the investor record from this project pipeline.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Remove", color = ZestDanger) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StageManagerSheet(
    projectId: String,
    stages: List<PipelineStage>,
    investors: List<Investor>,
    onAddStage: (String, String, StageKind, String) -> Unit,
    onUpdateStage: (PipelineStage, String, StageKind, Boolean) -> Unit,
    onMoveOrder: (PipelineStage, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var newLabel by remember { mutableStateOf("") }
    var newKind by remember { mutableStateOf(StageKind.OPEN) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Manage Pipeline Stages", style = MaterialTheme.typography.headlineSmall, color = ZestInk)
            Text("Reorder, add, or archive empty stages without losing historical conversion events.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)

            stages.forEachIndexed { idx, st ->
                val count = investors.count { it.stageId == st.id }
                ZestCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${idx + 1}. ${st.label}", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                            Text("${st.kind} · $count active", style = MaterialTheme.typography.labelSmall, color = ZestInk2)
                        }
                        Row {
                            IconButton(onClick = { onMoveOrder(st, -1) }, enabled = idx > 0) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(onClick = { onMoveOrder(st, 1) }, enabled = idx < stages.lastIndex) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                            }
                            IconButton(onClick = { onUpdateStage(st, st.label, StageKind.valueOf(st.kind), true) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Archive stage", tint = ZestDanger)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            OutlinedTextField(newLabel, { newLabel = it }, label = { Text("New Stage Label") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StageKind.entries.forEach { k ->
                    ZestFilterPill(k.name, newKind == k, { newKind = k })
                }
            }
            ZestPillButton(
                text = "Add Stage",
                enabled = newLabel.isNotBlank(),
                onClick = {
                    val color = when (newKind) {
                        StageKind.WON -> "green"
                        StageKind.LOST -> "red"
                        StageKind.OPEN -> "violet"
                    }
                    onAddStage(projectId, newLabel.trim(), newKind, color)
                    newLabel = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MergeDuplicatesSheet(
    duplicateGroups: List<List<Investor>>,
    currency: String,
    onMergeGroup: (Investor, List<Investor>) -> Unit,
    onDismiss: () -> Unit
) {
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
            Text("Merge Duplicate Investors", style = MaterialTheme.typography.headlineSmall, color = ZestInk)
            Text(
                "Pick the primary record to keep. Missing fields, highest fit score, largest commitment, and notes from the other records will be merged into it.",
                style = MaterialTheme.typography.bodySmall,
                color = ZestInk2
            )

            if (duplicateGroups.isEmpty()) {
                ZestEmptyState(
                    icon = Icons.Rounded.MergeType,
                    title = "Pipeline is clean",
                    description = "No duplicate investor records were found in this project.",
                    actionText = "Done",
                    onAction = onDismiss
                )
            } else {
                duplicateGroups.forEachIndexed { idx, group ->
                    var primaryId by remember(group) { mutableStateOf(group.first().id) }
                    ZestCard(contentPadding = PaddingValues(12.dp)) {
                        Text(
                            "Group ${idx + 1} · ${group.size} matches",
                            style = MaterialTheme.typography.titleSmall,
                            color = ZestInk
                        )
                        Spacer(Modifier.height(6.dp))
                        group.forEach { inv ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = inv.id == primaryId,
                                    onClick = { primaryId = inv.id }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.firmName, style = MaterialTheme.typography.bodyMedium, color = ZestInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        listOfNotNull(
                                            inv.contactName.takeIf { it.isNotBlank() },
                                            inv.email.takeIf { it.isNotBlank() },
                                            inv.commitmentAmount.takeIf { it > 0 }?.let { AnalyticsEngine.formatCompactMoney(it, currency) }
                                        ).joinToString(" · ").ifEmpty { "No contact details" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZestInk2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (inv.fitScore > 0) {
                                    ZestStatusBadge("${inv.fitScore}%", ZestPrimarySoft, ZestPrimary)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        ZestPillButton(
                            text = "Merge Group",
                            icon = Icons.Rounded.MergeType,
                            onClick = {
                                val primary = group.firstOrNull { it.id == primaryId } ?: group.first()
                                val others = group.filter { it.id != primary.id }
                                onMergeGroup(primary, others)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("merge_group_button_$idx")
                        )
                    }
                }
            }
        }
    }
}
