package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsEngine
import com.example.data.Investor
import com.example.data.PipelineStage
import com.example.data.Project
import com.example.data.ProjectFundsSummary
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestFilterPill
import com.example.ui.components.ZestOutlinedPillButton
import com.example.ui.components.ZestPillButton
import com.example.ui.components.ZestStatusBadge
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
        containerColor = ZestSurface,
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
        containerColor = ZestSurface,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateProjectSheet(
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
        followUpSlaDays: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var roundType by remember { mutableStateOf("Seed") }
    var targetText by remember { mutableStateOf("1500000") }
    var currency by remember { mutableStateOf("USD") }
    var industry by remember { mutableStateOf("") }
    var geography by remember { mutableStateOf("US & Europe") }
    var thesis by remember { mutableStateOf("") }
    var traction by remember { mutableStateOf("") }
    var slaText by remember { mutableStateOf("5") }
    val rounds = listOf("Pre-Seed", "Seed", "Bridge", "Series A")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ZestSurface,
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
            Text("Create Fundraising Project", style = MaterialTheme.typography.headlineSmall, color = ZestInk)
            OutlinedTextField(name, { name = it }, label = { Text("Project / Startup Name") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Text("Round Type", style = MaterialTheme.typography.labelMedium, color = ZestInk2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rounds.forEach { r -> ZestFilterPill(label = r, selected = roundType == r, onClick = { roundType = r }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(targetText, { targetText = it }, label = { Text("Target Raise") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(2f))
                OutlinedTextField(currency, { currency = it.uppercase().take(3) }, label = { Text("Currency") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(industry, { industry = it }, label = { Text("Industry Focus (e.g., B2B AI, FinTech)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(geography, { geography = it }, label = { Text("Geography") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(2f))
                OutlinedTextField(slaText, { slaText = it.filter(Char::isDigit).take(2) }, label = { Text("SLA Days") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(thesis, { thesis = it }, label = { Text("Thesis & Product Summary") }, minLines = 2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(traction, { traction = it }, label = { Text("Key Traction (MRR, users, growth)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZestOutlinedPillButton("Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                ZestPillButton(
                    text = "Create Project",
                    enabled = name.isNotBlank(),
                    onClick = {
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
                            slaText.toLongOrNull()?.coerceIn(1L, 90L) ?: 5L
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
        containerColor = ZestSurface,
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
