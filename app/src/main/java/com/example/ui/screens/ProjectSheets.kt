package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.AnalyticsEngine
import com.example.data.AsyncUiState
import com.example.data.Investor
import com.example.data.PipelineStage
import com.example.data.Project
import com.example.data.ProjectAttachmentDraft
import com.example.data.ProjectFileHelper
import com.example.data.ProjectFundsSummary
import com.example.data.ProjectSuggestion
import com.example.ui.theme.ZestSurface2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassDialogSurface
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassSheetDefaults
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestFilterPill
import com.example.ui.components.ZestOutlinedPillButton
import com.example.ui.components.ZestPillButton
import com.example.ui.components.ZestStatusBadge
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondarySoft
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestWarning

/**
 * Animated liquid glass popover anchored directly beneath the top bar project switcher pill.
 * Blooms smoothly with spring physics and a drawn glass hook while the workspace blurs behind it.
 */
@Composable
fun LiquidProjectSwitcherPopover(
    anchorBottomPx: Int,
    anchorCenterXPx: Int,
    summaries: List<ProjectFundsSummary>,
    selectedProjectId: String?,
    onSelect: (String?) -> Unit,
    onCreateProject: () -> Unit,
    onEditProject: (Project) -> Unit = {},
    onToggleArchiveProject: (Project, Boolean) -> Unit = { _, _ -> },
    onDeleteProject: (Project) -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    var showArchived by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Project?>(null) }
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val popScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.80f,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMediumLow),
        label = "project_popover_scale"
    )
    val popAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMedium),
        label = "project_popover_alpha"
    )
    val popOffsetY by animateFloatAsState(
        targetValue = if (revealed) 0f else -18f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
        label = "project_popover_offset_y"
    )

    val activeSummaries = remember(summaries) { summaries.filter { !it.project.archived } }
    val archivedSummaries = remember(summaries) { summaries.filter { it.project.archived } }
    val visibleSummaries = if (showArchived) summaries else activeSummaries

    val density = LocalDensity.current
    val horizontalMarginPx = with(density) { 14.dp.roundToPx() }
    val topGapPx = with(density) { 6.dp.roundToPx() }
    val hookHalfWidthDp = 12.dp
    val glassBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
    val glassRim = Color.White.copy(alpha = 0.34f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle scrim capturing taps outside the liquid popover
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.30f * popAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        val safeTopY = (anchorBottomPx + topGapPx).coerceAtLeast(with(density) { 80.dp.roundToPx() })
        val hookXInPopover = (anchorCenterXPx - horizontalMarginPx).coerceAtLeast(with(density) { 28.dp.roundToPx() })

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .widthIn(max = 440.dp)
                .offset {
                    IntOffset(
                        x = 0,
                        y = (safeTopY + with(density) { popOffsetY.dp.roundToPx() })
                    )
                }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.22f, 0f)
                    scaleX = popScale
                    scaleY = popScale
                    alpha = popAlpha
                }
                .testTag("liquid_project_popover")
        ) {
            // Curved liquid glass pointer hook linking straight up to the project pill
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
            ) {
                val cx = hookXInPopover.toFloat().coerceIn(28.dp.toPx(), size.width - 28.dp.toPx())
                val hw = hookHalfWidthDp.toPx()
                val path = Path().apply {
                    moveTo(cx - hw, size.height)
                    quadraticTo(cx - hw * 0.35f, size.height * 0.42f, cx, 0f)
                    quadraticTo(cx + hw * 0.35f, size.height * 0.42f, cx + hw, size.height)
                    close()
                }
                drawPath(path = path, color = glassBg)
                drawLine(
                    color = glassRim,
                    start = Offset(cx - hw, size.height),
                    end = Offset(cx, 0f),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = glassRim,
                    start = Offset(cx, 0f),
                    end = Offset(cx + hw, size.height),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        tint = MaterialTheme.colorScheme.surface,
                        accent = ZestPrimary,
                        alpha = 0.78f,
                        borderWidth = 1.25.dp,
                        strongRim = true,
                        animateSheen = true,
                        sheenAlpha = 0.14f,
                        elevation = 24.dp
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Switch & Manage Projects",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ZestInk
                        )
                        Text(
                            text = "Pick a round or manage active pipelines.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestInk2
                        )
                    }
                    LiquidGlassIconButton(
                        onClick = onDismiss,
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close project switcher",
                        visualSize = 34.dp,
                        iconSize = 18.dp,
                        testTag = "project_popover_close_btn"
                    )
                }

                if (archivedSummaries.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZestFilterPill("Active (${activeSummaries.size})", !showArchived, { showArchived = false })
                        ZestFilterPill("Archived (${archivedSummaries.size})", showArchived, { showArchived = true })
                    }
                }

                // All Active Projects rollup card (glass)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            tint = if (selectedProjectId == null) ZestPrimary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                            accent = ZestPrimary,
                            alpha = if (selectedProjectId == null) 0.74f else 0.50f,
                            strongRim = selectedProjectId == null,
                            animateSheen = selectedProjectId == null
                        )
                        .clickable { onSelect(null); onDismiss() }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("project_popover_all_option"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = ZestPrimary)
                        Column {
                            Text("All Active Projects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = ZestInk)
                            Text(
                                "${activeSummaries.size} active · ${AnalyticsEngine.formatCompactMoney(activeSummaries.sumOf { it.totalRaised })} raised",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk2
                            )
                        }
                    }
                    if (selectedProjectId == null) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = ZestPrimary)
                    }
                }

                visibleSummaries.forEach { s ->
                    val active = selectedProjectId == s.project.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                tint = if (active) ZestPrimary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                                accent = ZestPrimary,
                                alpha = if (active) 0.74f else 0.46f,
                                strongRim = active,
                                animateSheen = false
                            )
                            .clickable { onSelect(s.project.id); onDismiss() }
                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                            .testTag("project_popover_item_${s.project.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(s.project.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = ZestInk)
                                if (s.project.archived) {
                                    ZestStatusBadge("Archived", ZestSecondarySoft, ZestWarning)
                                }
                            }
                            Text(
                                "${s.project.roundType} · ${AnalyticsEngine.formatCompactMoney(s.totalRaised, s.project.currency)} / ${AnalyticsEngine.formatCompactMoney(s.project.targetRaise, s.project.currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk2
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LiquidGlassIconButton(
                                onClick = {
                                    onDismiss()
                                    onEditProject(s.project)
                                },
                                icon = Icons.Outlined.Edit,
                                contentDescription = "Edit project",
                                tint = ZestInk2,
                                visualSize = 32.dp,
                                iconSize = 16.dp,
                                testTag = "edit_project_btn_${s.project.id}"
                            )
                            LiquidGlassIconButton(
                                onClick = { onToggleArchiveProject(s.project, !s.project.archived) },
                                icon = if (s.project.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = if (s.project.archived) "Restore project" else "Archive project",
                                tint = ZestInk2,
                                visualSize = 32.dp,
                                iconSize = 16.dp,
                                testTag = "archive_project_btn_${s.project.id}"
                            )
                            LiquidGlassIconButton(
                                onClick = { pendingDelete = s.project },
                                icon = Icons.Outlined.Delete,
                                contentDescription = "Delete project",
                                tint = ZestDanger,
                                accent = ZestDanger,
                                visualSize = 32.dp,
                                iconSize = 16.dp,
                                testTag = "delete_project_btn_${s.project.id}"
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                LiquidGlassButton(
                    text = "New Fundraising Project",
                    icon = Icons.Rounded.Add,
                    onClick = { onDismiss(); onCreateProject() },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "sheet_new_project_button"
                )
            }
        }
    }

    pendingDelete?.let { proj ->
        Dialog(onDismissRequest = { pendingDelete = null }) {
            LiquidGlassDialogSurface {
                Text(
                    text = "Delete \"${proj.name}\"?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ZestInk
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "This permanently deletes the project along with its stages, investors, outreach records, meetings, and tasks. Consider archiving instead if you want to keep history.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZestInk2
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    LiquidGlassButton(
                        text = "Cancel",
                        onClick = { pendingDelete = null },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = ZestInk
                    )
                    LiquidGlassButton(
                        text = "Delete",
                        onClick = {
                            pendingDelete = null
                            onDeleteProject(proj)
                            onDismiss()
                        },
                        containerColor = ZestDanger,
                        contentColor = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSwitcherSheet(
    summaries: List<ProjectFundsSummary>,
    selectedProjectId: String?,
    onSelect: (String?) -> Unit,
    onCreateProject: () -> Unit,
    onEditProject: (Project) -> Unit = {},
    onToggleArchiveProject: (Project, Boolean) -> Unit = { _, _ -> },
    onDeleteProject: (Project) -> Unit = {},
    onDismiss: () -> Unit
) {
    var showArchived by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Project?>(null) }

    val activeSummaries = remember(summaries) { summaries.filter { !it.project.archived } }
    val archivedSummaries = remember(summaries) { summaries.filter { it.project.archived } }
    val visibleSummaries = if (showArchived) summaries else activeSummaries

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Switch & Manage Projects", style = MaterialTheme.typography.headlineSmall, color = ZestInk)
                    Text("View, edit, archive, or remove fundraising rounds.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                }
            }

            if (archivedSummaries.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZestFilterPill("Active (${activeSummaries.size})", !showArchived, { showArchived = false })
                    ZestFilterPill("Include Archived (${archivedSummaries.size})", showArchived, { showArchived = true })
                }
            }

            ZestCard(
                containerColor = if (selectedProjectId == null) ZestPrimarySoft else ZestSurface,
                borderColor = if (selectedProjectId == null) ZestPrimary else ZestLine,
                onClick = { onSelect(null); onDismiss() },
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = ZestPrimary)
                        Column {
                            Text("All Active Projects Rollup", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                            Text(
                                "${activeSummaries.size} active · ${AnalyticsEngine.formatCompactMoney(activeSummaries.sumOf { it.totalRaised })} raised",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk2
                            )
                        }
                    }
                    if (selectedProjectId == null) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = ZestPrimary)
                    }
                }
            }

            visibleSummaries.forEach { s ->
                val active = selectedProjectId == s.project.id
                ZestCard(
                    containerColor = if (active) ZestPrimarySoft else ZestSurface,
                    borderColor = if (active) ZestPrimary else ZestLine,
                    onClick = { onSelect(s.project.id); onDismiss() },
                    contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(s.project.name, style = MaterialTheme.typography.titleMedium, color = ZestInk)
                                if (s.project.archived) {
                                    ZestStatusBadge("Archived", ZestSecondarySoft, ZestWarning)
                                }
                            }
                            Text(
                                "${s.project.roundType} · ${AnalyticsEngine.formatCompactMoney(s.totalRaised, s.project.currency)} / ${AnalyticsEngine.formatCompactMoney(s.project.targetRaise, s.project.currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk2
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onEditProject(s.project)
                                },
                                modifier = Modifier.testTag("edit_project_btn_${s.project.id}")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit project", tint = ZestInk2, modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = { onToggleArchiveProject(s.project, !s.project.archived) },
                                modifier = Modifier.testTag("archive_project_btn_${s.project.id}")
                            ) {
                                Icon(
                                    imageVector = if (s.project.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = if (s.project.archived) "Restore project" else "Archive project",
                                    tint = ZestInk2,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = { pendingDelete = s.project },
                                modifier = Modifier.testTag("delete_project_btn_${s.project.id}")
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete project", tint = ZestDanger, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            ZestPillButton(
                text = "New Fundraising Project",
                icon = Icons.Rounded.Add,
                onClick = { onDismiss(); onCreateProject() },
                modifier = Modifier.fillMaxWidth(),
                testTag = "sheet_new_project_button"
            )
        }
    }

    pendingDelete?.let { proj ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete \"${proj.name}\"?") },
            text = {
                Text("This permanently deletes the project along with its stages, investors, outreach records, meetings, and tasks. Consider archiving instead if you want to keep history.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteProject(proj)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZestDangerSoft, contentColor = ZestDanger),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Delete Project")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectSheet(
    project: Project,
    onSave: (Project) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(project.id) { mutableStateOf(project.name) }
    var roundType by remember(project.id) { mutableStateOf(project.roundType) }
    var targetText by remember(project.id) { mutableStateOf(project.targetRaise.toLong().toString()) }
    var currency by remember(project.id) { mutableStateOf(project.currency) }
    var industry by remember(project.id) { mutableStateOf(project.industryFocus) }
    var geography by remember(project.id) { mutableStateOf(project.geography) }
    var thesis by remember(project.id) { mutableStateOf(project.thesisSummary) }
    var traction by remember(project.id) { mutableStateOf(project.tractionSummary) }
    var slaText by remember(project.id) { mutableStateOf(project.followUpSlaDays.toString()) }
    val rounds = listOf("Pre-Seed", "Seed", "Bridge", "Series A")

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
            Text("Edit Project", style = MaterialTheme.typography.headlineSmall, color = ZestInk)
            OutlinedTextField(name, { name = it }, label = { Text("Project Name") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rounds.forEach { r -> ZestFilterPill(label = r, selected = roundType == r, onClick = { roundType = r }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(targetText, { targetText = it }, label = { Text("Target Raise") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(2f))
                OutlinedTextField(currency, { currency = it.uppercase().take(3) }, label = { Text("Currency") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(industry, { industry = it }, label = { Text("Industry Focus") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(geography, { geography = it }, label = { Text("Geography") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(2f))
                OutlinedTextField(slaText, { slaText = it.filter(Char::isDigit).take(2) }, label = { Text("SLA Days") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(thesis, { thesis = it }, label = { Text("Thesis Summary") }, minLines = 2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(traction, { traction = it }, label = { Text("Traction Highlights") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZestOutlinedPillButton("Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                ZestPillButton(
                    text = "Save Changes",
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSave(
                            project.copy(
                                name = name.trim(),
                                roundType = roundType,
                                stage = roundType,
                                targetRaise = targetText.replace(",", "").toDoubleOrNull() ?: project.targetRaise,
                                currency = currency.ifBlank { "USD" },
                                industryFocus = industry.trim(),
                                geography = geography.trim().ifBlank { "Global" },
                                thesisSummary = thesis.trim(),
                                tractionSummary = traction.trim(),
                                followUpSlaDays = slaText.toLongOrNull()?.coerceIn(1L, 90L) ?: project.followUpSlaDays
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateProjectSheet(
    projectSuggestionState: AsyncUiState<ProjectSuggestion> = AsyncUiState.Idle,
    onSuggestProject: (String, List<ProjectAttachmentDraft>, List<Bitmap>) -> Unit = { _, _, _ -> },
    onClearSuggestion: () -> Unit = {},
    onCreate: (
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
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) } // 0: Files & Docs, 1: Name & Round, 2: Thesis & Launch

    var name by remember { mutableStateOf("") }
    var roundType by remember { mutableStateOf("Seed") }
    var targetText by remember { mutableStateOf("1500000") }
    var currency by remember { mutableStateOf("USD") }
    var industry by remember { mutableStateOf("") }
    var geography by remember { mutableStateOf("US & Europe") }
    var thesis by remember { mutableStateOf("") }
    var traction by remember { mutableStateOf("") }
    var docNotes by remember { mutableStateOf("") }
    var slaText by remember { mutableStateOf("5") }
    val rounds = listOf("Pre-Seed", "Seed", "Bridge", "Series A")

    val attachments = remember { mutableStateListOf<ProjectAttachmentDraft>() }
    val previewBitmaps = remember { mutableStateListOf<Bitmap>() }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    uris.map { ProjectFileHelper.inspectAttachment(context, it) }
                }
                attachments.addAll(loaded)
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val loadedMeta = withContext(Dispatchers.IO) {
                    uris.map { ProjectFileHelper.inspectAttachment(context, it) }
                }
                val loadedBmps = withContext(Dispatchers.IO) {
                    uris.take(3).mapNotNull { ProjectFileHelper.loadScaledBitmap(context, it.toString(), 640) }
                }
                attachments.addAll(loadedMeta)
                previewBitmaps.addAll(loadedBmps)
            }
        }
    }

    LaunchedEffect(projectSuggestionState) {
        if (projectSuggestionState is AsyncUiState.Success) {
            val s = projectSuggestionState.data
            if (s.suggestedName.isNotBlank()) name = s.suggestedName
            if (s.roundType.isNotBlank()) roundType = s.roundType
            if (s.industryFocus.isNotBlank()) industry = s.industryFocus
            if (s.thesisSummary.isNotBlank()) thesis = s.thesisSummary
            if (s.tractionSummary.isNotBlank()) traction = s.tractionSummary
            onClearSuggestion()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (step) {
                            0 -> "Add Project Files"
                            1 -> "Name & Target Round"
                            else -> "Story & Launch"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = ZestInk
                    )
                    Text(
                        text = "Step ${step + 1} of 3 · Powers convincing AI outreach",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZestInk2
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Close") }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                color = ZestPrimary,
                trackColor = ZestPrimarySoft,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            when (step) {
                0 -> {
                    Text(
                        text = "Upload pitch decks, PDFs, notes, or product images. AI can optionally read them to suggest a project name and tailor investor emails.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestInk2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { docPicker.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("create_project_add_files_btn")
                        ) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Documents")
                        }
                        OutlinedButton(
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("create_project_add_images_btn")
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Images")
                        }
                    }

                    if (attachments.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            attachments.forEachIndexed { idx, att ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ZestSurface2,
                                    border = BorderStroke(1.dp, ZestLine)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = att.fileName.take(26),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ZestInk
                                        )
                                        IconButton(
                                            onClick = { attachments.removeAt(idx) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove file", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = docNotes,
                        onValueChange = { docNotes = it },
                        label = { Text("Project documentation / key facts") },
                        placeholder = { Text("Describe the product, problem, metrics, or paste deck notes…") },
                        minLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { onSuggestProject(docNotes, attachments.toList(), previewBitmaps.toList()) },
                        enabled = projectSuggestionState !is AsyncUiState.Loading && (attachments.isNotEmpty() || docNotes.isNotBlank()),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, ZestPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("create_project_ai_suggest_btn")
                    ) {
                        if (projectSuggestionState is AsyncUiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ZestPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("AI analyzing files…", color = ZestPrimary)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("AI Suggest Name from Files", color = ZestPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (projectSuggestionState is AsyncUiState.Error) {
                        Text(
                            text = projectSuggestionState.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = ZestDanger
                        )
                    }
                }
                1 -> {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Project / Startup Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("create_project_name_input")
                    )
                    Text("Round Type", style = MaterialTheme.typography.labelMedium, color = ZestInk2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rounds.forEach { r -> ZestFilterPill(label = r, selected = roundType == r, onClick = { roundType = r }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(targetText, { targetText = it }, label = { Text("Target Raise") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(2f))
                        OutlinedTextField(currency, { currency = it.uppercase().take(3) }, label = { Text("Currency") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(industry, { industry = it }, label = { Text("Industry Focus (e.g., B2B AI, Climate, FinTech)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(geography, { geography = it }, label = { Text("Geography") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(2f))
                        OutlinedTextField(slaText, { slaText = it.filter(Char::isDigit).take(2) }, label = { Text("SLA Days") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                    }
                }
                else -> {
                    OutlinedTextField(thesis, { thesis = it }, label = { Text("Thesis & Product Summary") }, minLines = 3, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(traction, { traction = it }, label = { Text("Key Traction (MRR, users, growth)") }, minLines = 2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    if (attachments.isNotEmpty() || docNotes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ZestPrimarySoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Attaching ${attachments.size} file(s)/image(s) to power AI outreach emails and investor matching.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZestPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    ZestOutlinedPillButton("Back", onClick = { step-- }, modifier = Modifier.weight(1f))
                } else {
                    ZestOutlinedPillButton("Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                }
                if (step < 2) {
                    ZestPillButton(
                        text = if (step == 0) "Next: Name & Round" else "Next: Story",
                        onClick = { step++ },
                        modifier = Modifier.weight(1.4f),
                        testTag = "create_project_next_btn"
                    )
                } else {
                    ZestPillButton(
                        text = "Launch Project",
                        enabled = name.isNotBlank(),
                        onClick = {
                            val docsSummary = buildString {
                                if (docNotes.isNotBlank()) appendLine(docNotes.trim())
                                attachments.forEach { a ->
                                    if (a.extractedSnippet.isNotBlank()) {
                                        appendLine("[${a.fileName}] ${a.extractedSnippet.take(600)}")
                                    }
                                }
                            }.trim()
                            onCreate(
                                name.trim(),
                                roundType,
                                targetText.replace(",", "").toDoubleOrNull() ?: 0.0,
                                currency.ifBlank { "USD" },
                                industry.trim(),
                                roundType,
                                geography.trim().ifBlank { "Global" },
                                thesis.trim(),
                                traction.trim(),
                                slaText.toLongOrNull()?.coerceIn(1L, 90L) ?: 5L,
                                attachments.joinToString(", ") { it.fileName },
                                docsSummary.take(4000),
                                attachments.count { it.isImage }.toLong()
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1.4f),
                        testTag = "confirm_create_project_button"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddInvestorSheet(
    projectId: String,
    entryStage: PipelineStage?,
    onAdd: (Investor, String) -> Unit,
    onDismiss: () -> Unit
) {
    var firm by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var industry by remember { mutableStateOf("") }
    var checkSize by remember { mutableStateOf("") }
    var geography by remember { mutableStateOf("") }
    var pastInvestments by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }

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
            Text("Add Investor", style = MaterialTheme.typography.headlineSmall, color = ZestInk)
            OutlinedTextField(firm, { firm = it }, label = { Text("Firm Name *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(contact, { contact = it }, label = { Text("Contact Name") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(role, { role = it }, label = { Text("Role / Title") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(checkSize, { checkSize = it }, label = { Text("Check Size") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(geography, { geography = it }, label = { Text("Geography") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(industry, { industry = it }, label = { Text("Industry Focus") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pastInvestments, { pastInvestments = it }, label = { Text("Past Investments") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(website, { website = it }, label = { Text("Website URL") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZestOutlinedPillButton("Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                ZestPillButton(
                    text = "Save Investor",
                    enabled = firm.isNotBlank() && entryStage != null,
                    onClick = {
                        entryStage?.let { stage ->
                            onAdd(
                                Investor(
                                    projectId = projectId,
                                    firmName = firm.trim(),
                                    contactName = contact.trim(),
                                    email = email.trim(),
                                    role = role.trim(),
                                    industryFocus = industry.trim(),
                                    checkSizeRange = checkSize.trim(),
                                    geography = geography.trim(),
                                    pastInvestments = pastInvestments.trim(),
                                    websiteUrl = website.trim(),
                                    stageId = stage.id,
                                    sourceLabel = "Manual"
                                ),
                                stage.label
                            )
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1.3f),
                    testTag = "confirm_add_investor_button"
                )
            }
        }
    }
}
