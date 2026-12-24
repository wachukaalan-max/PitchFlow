package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AsyncUiState
import com.example.data.PerkCategory
import com.example.data.PerkLead
import com.example.data.PerkLeadStatus
import com.example.data.PerkOutreachPack
import com.example.data.Project
import com.example.data.safePerkCategory
import com.example.data.safePerkLeadStatus
import com.example.ui.components.LiquidGlassSheetDefaults
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestFilterPill
import com.example.ui.components.ZestInverseCard
import com.example.ui.components.ZestPillButton
import com.example.ui.components.ZestStatusBadge
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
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

private enum class PerksSubTab(val label: String) {
    DISCOVER("Discover"),
    SAVED("Saved")
}

private enum class SocialChannel(val label: String) {
    EMAIL("Email"),
    TIKTOK("TikTok"),
    INSTAGRAM("Instagram"),
    X("X")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerksScreen(
    activeProject: Project?,
    savedLeads: List<PerkLead>,
    searchState: AsyncUiState<List<PerkLead>>,
    outreachState: AsyncUiState<PerkOutreachPack>,
    gmailConnected: Boolean,
    onSearch: (query: String, category: PerkCategory?) -> Unit,
    onGenerateOutreach: (PerkLead) -> Unit,
    onClearOutreach: () -> Unit,
    onSaveLead: (PerkLead) -> Unit,
    onUpdateStatus: (leadId: String, PerkLeadStatus) -> Unit,
    onDeleteLead: (leadId: String) -> Unit,
    onSendGmail: (to: String, subject: String, body: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableStateOf(PerksSubTab.DISCOVER) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PerkCategory?>(null) }
    var activeLeadForSheet by remember { mutableStateOf<PerkLead?>(null) }
    var showCustomLeadDialog by remember { mutableStateOf(false) }

    val savedNames = remember(savedLeads) {
        savedLeads.map { it.companyName.lowercase() }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "perks_hero") {
            ZestInverseCard(contentPadding = PaddingValues(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ZestSecondary.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = ZestSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Free Parts & Tech",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Samples, donations, giveaways & dev kits",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                    ZestStatusBadge(
                        label = "${savedLeads.size} saved",
                        bgColor = ZestPrimary,
                        fgColor = Color.White
                    )
                }

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "e.g. ESP32 boards, camera sensors, GPU credits…",
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.85f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ZestTertiary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.30f),
                        focusedContainerColor = Color.White.copy(alpha = 0.12f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("perks_search_input")
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZestPillButton(
                        text = if (searchState is AsyncUiState.Loading) "Searching…" else "AI Find Leads",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = searchState !is AsyncUiState.Loading,
                        onClick = {
                            subTab = PerksSubTab.DISCOVER
                            onSearch(searchQuery.trim(), selectedCategory)
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "perks_ai_find_btn"
                    )
                    Surface(
                        onClick = { showCustomLeadDialog = true },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("perks_custom_add_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Ask a specific company", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Sub-tabs + category chips
        item(key = "perks_tabs_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PerksSubTab.entries.forEach { tab ->
                        val countLabel = if (tab == PerksSubTab.SAVED) " (${savedLeads.size})" else ""
                        ZestFilterPill(
                            label = "${tab.label}$countLabel",
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            testTag = "perks_subtab_${tab.name.lowercase()}"
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZestFilterPill(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        testTag = "perks_cat_all"
                    )
                    PerkCategory.entries.forEach { cat ->
                        ZestFilterPill(
                            label = cat.label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            testTag = "perks_cat_${cat.name.lowercase()}"
                        )
                    }
                }
            }
        }

        if (subTab == PerksSubTab.DISCOVER) {
            when (searchState) {
                is AsyncUiState.Loading -> {
                    item(key = "perks_loading") {
                        ZestCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp, color = ZestPrimary)
                                Column {
                                    Text("Searching web for free tech & parts…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZestInk)
                                    Text("Finding samples, donations, giveaways & handles.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                                }
                            }
                        }
                    }
                }
                is AsyncUiState.Error -> {
                    item(key = "perks_error") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ZestDangerSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = searchState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestDanger,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is AsyncUiState.Idle -> {
                    item(key = "perks_idle") {
                        ZestCard {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Ask AI to source free gear for ${activeProject?.name ?: "your build"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestInk
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Finds real hardware sample programs, growing companies, donations & giveaways — plus writes your Email, TikTok, IG & X messages.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZestInk2
                                )
                                Spacer(Modifier.height(14.dp))
                                ZestPillButton(
                                    text = "Search Free Gear Now",
                                    icon = Icons.Rounded.Search,
                                    onClick = { onSearch(searchQuery.trim(), selectedCategory) },
                                    testTag = "perks_empty_search_btn"
                                )
                            }
                        }
                    }
                }
                is AsyncUiState.Success -> {
                    val filtered = searchState.data.filter {
                        selectedCategory == null || it.category == selectedCategory!!.name
                    }
                    if (filtered.isEmpty()) {
                        item(key = "perks_filtered_empty") {
                            ZestCard {
                                Text("No matches in this category. Tap \"All\" or search again.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                            }
                        }
                    } else {
                        items(filtered, key = { "disc_${it.companyName}_${it.itemOffered.hashCode()}" }) { lead ->
                            PerkLeadCard(
                                lead = lead,
                                isSaved = lead.companyName.lowercase() in savedNames,
                                onSaveToggle = { onSaveLead(lead) },
                                onOpenOutreach = { activeLeadForSheet = lead },
                                onUpdateStatus = null,
                                onDelete = null
                            )
                        }
                    }
                }
                else -> Unit
            }
        } else {
            val filteredSaved = savedLeads
                .filter { selectedCategory == null || it.category == selectedCategory!!.name }
                .sortedByDescending { it.claimChancePct }
            if (filteredSaved.isEmpty()) {
                item(key = "perks_saved_empty") {
                    ZestCard {
                        Text(
                            text = "No saved free-tech leads yet. Search with AI or tap + to add a company or creator.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestInk2
                        )
                    }
                }
            } else {
                items(filteredSaved, key = { "saved_${it.id.ifBlank { it.companyName }}" }) { lead ->
                    PerkLeadCard(
                        lead = lead,
                        isSaved = true,
                        onSaveToggle = {},
                        onOpenOutreach = { activeLeadForSheet = lead },
                        onUpdateStatus = { status -> onUpdateStatus(lead.id, status) },
                        onDelete = { onDeleteLead(lead.id) }
                    )
                }
            }
        }
    }

    activeLeadForSheet?.let { lead ->
        var activeChannel by remember(lead.companyName) { mutableStateOf(SocialChannel.EMAIL) }
        var emailSubject by remember(lead.companyName) { mutableStateOf(lead.emailSubject.ifBlank { "Request for testing unit · ${activeProject?.name ?: "Builder"}" }) }
        var emailBody by remember(lead.companyName) { mutableStateOf(lead.emailBody) }
        var tiktokMsg by remember(lead.companyName) { mutableStateOf(lead.tiktokMessage) }
        var igMsg by remember(lead.companyName) { mutableStateOf(lead.instagramMessage) }
        var xMsg by remember(lead.companyName) { mutableStateOf(lead.xMessage) }

        LaunchedEffect(outreachState) {
            if (outreachState is AsyncUiState.Success) {
                val p = outreachState.data
                emailSubject = p.emailSubject
                emailBody = p.emailBody
                tiktokMsg = p.tiktokMessage
                igMsg = p.instagramMessage
                xMsg = p.xMessage
            }
        }

        ModalBottomSheet(
            onDismissRequest = {
                activeLeadForSheet = null
                onClearOutreach()
            },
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
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lead.companyName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ZestInk)
                        Text(lead.itemOffered.ifBlank { "Free sample / testing unit" }, style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                    }
                    ZestPillButton(
                        text = if (outreachState is AsyncUiState.Loading) "Writing…" else "AI Rewrite",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = outreachState !is AsyncUiState.Loading,
                        onClick = { onGenerateOutreach(lead) },
                        testTag = "perk_ai_rewrite_btn"
                    )
                }

                // Channel selector pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SocialChannel.entries.forEach { ch ->
                        ZestFilterPill(
                            label = ch.label,
                            selected = activeChannel == ch,
                            onClick = { activeChannel = ch },
                            testTag = "perk_channel_${ch.name.lowercase()}"
                        )
                    }
                }

                // Provided contact handles strip
                ContactHandlesRow(lead = lead, context = context, onNotify = onNotify)

                when (activeChannel) {
                    SocialChannel.EMAIL -> {
                        OutlinedTextField(
                            value = emailSubject,
                            onValueChange = { emailSubject = it },
                            label = { Text("Email Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = emailBody,
                            onValueChange = { emailBody = it },
                            label = { Text("Email Message") },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    copyToClipboard(context, "Email Pitch", "Subject: $emailSubject\n\n$emailBody")
                                    onNotify("Email copied")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                            Button(
                                onClick = {
                                    if (lead.email.isBlank()) {
                                        onNotify("No email listed — copy or use social")
                                    } else if (gmailConnected) {
                                        onSendGmail(lead.email, emailSubject, emailBody)
                                        if (lead.id.isNotBlank()) onUpdateStatus(lead.id, PerkLeadStatus.REQUESTED)
                                        activeLeadForSheet = null
                                    } else {
                                        openEmailChooser(context, lead.email, emailSubject, emailBody)
                                        if (lead.id.isNotBlank()) onUpdateStatus(lead.id, PerkLeadStatus.REQUESTED)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (gmailConnected) "Send Gmail" else "Open Mail")
                            }
                        }
                    }
                    SocialChannel.TIKTOK -> {
                        SocialDraftEditor(
                            channelLabel = "TikTok DM / Comment",
                            handle = lead.tiktokHandle,
                            text = tiktokMsg,
                            onTextChange = { tiktokMsg = it },
                            onCopy = {
                                copyToClipboard(context, "TikTok Message", tiktokMsg)
                                onNotify("TikTok text copied")
                            },
                            onOpenApp = {
                                copyToClipboard(context, "TikTok Message", tiktokMsg)
                                val h = lead.tiktokHandle.trimStart('@')
                                val url = if (h.isNotBlank()) "https://www.tiktok.com/@$h" else "https://www.tiktok.com/"
                                openExternalUrl(context, url, onNotify)
                            }
                        )
                    }
                    SocialChannel.INSTAGRAM -> {
                        SocialDraftEditor(
                            channelLabel = "Instagram DM",
                            handle = lead.instagramHandle,
                            text = igMsg,
                            onTextChange = { igMsg = it },
                            onCopy = {
                                copyToClipboard(context, "Instagram DM", igMsg)
                                onNotify("IG text copied")
                            },
                            onOpenApp = {
                                copyToClipboard(context, "Instagram DM", igMsg)
                                val h = lead.instagramHandle.trimStart('@')
                                val url = if (h.isNotBlank()) "https://www.instagram.com/$h/" else "https://www.instagram.com/"
                                openExternalUrl(context, url, onNotify)
                            }
                        )
                    }
                    SocialChannel.X -> {
                        SocialDraftEditor(
                            channelLabel = "X / Twitter DM or Reply",
                            handle = lead.xHandle,
                            text = xMsg,
                            onTextChange = { xMsg = it },
                            onCopy = {
                                copyToClipboard(context, "X Message", xMsg)
                                onNotify("X text copied")
                            },
                            onOpenApp = {
                                copyToClipboard(context, "X Message", xMsg)
                                val h = lead.xHandle.trimStart('@')
                                val url = if (h.isNotBlank()) "https://x.com/$h" else "https://x.com/"
                                openExternalUrl(context, url, onNotify)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCustomLeadDialog) {
        var customName by remember { mutableStateOf("") }
        var customItem by remember { mutableStateOf("") }
        var customEmail by remember { mutableStateOf("") }
        var customSocial by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCustomLeadDialog = false },
            title = { Text("Ask Any Company or Person") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Company or Creator Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customItem,
                        onValueChange = { customItem = it },
                        label = { Text("What are you asking for?") },
                        placeholder = { Text("e.g. 1 sample sensor or dev kit") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customEmail,
                        onValueChange = { customEmail = it },
                        label = { Text("Email (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customSocial,
                        onValueChange = { customSocial = it },
                        label = { Text("TikTok / IG / X @handle (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = customName.isNotBlank(),
                    onClick = {
                        val handle = customSocial.trim()
                        val lead = PerkLead(
                            projectId = activeProject?.id.orEmpty(),
                            companyName = customName.trim(),
                            itemOffered = customItem.trim().ifBlank { "Sample / testing unit" },
                            category = (selectedCategory ?: PerkCategory.SAMPLE).name,
                            donorType = "Custom Request",
                            email = customEmail.trim(),
                            tiktokHandle = handle,
                            instagramHandle = handle,
                            xHandle = handle,
                            claimChancePct = 70L
                        )
                        onSaveLead(lead)
                        showCustomLeadDialog = false
                        activeLeadForSheet = lead
                        onGenerateOutreach(lead)
                    }
                ) {
                    Text("Save & Draft AI Text")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomLeadDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PerkLeadCard(
    lead: PerkLead,
    isSaved: Boolean,
    onSaveToggle: () -> Unit,
    onOpenOutreach: () -> Unit,
    onUpdateStatus: ((PerkLeadStatus) -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val category = safePerkCategory(lead.category)
    val status = safePerkLeadStatus(lead.status)

    ZestCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = lead.companyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ZestInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (lead.webVerified) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Web verified",
                            tint = ZestTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "${category.label} · ${lead.donorType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZestPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            ZestStatusBadge(
                label = "${lead.claimChancePct}% odds",
                bgColor = if (lead.claimChancePct >= 80) ZestSuccessSoft else ZestSecondarySoft,
                fgColor = if (lead.claimChancePct >= 80) ZestSuccess else ZestSecondary
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = lead.itemOffered.ifBlank { "Free sample / testing gear" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = ZestInk
        )
        if (lead.fitReason.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = lead.fitReason,
                style = MaterialTheme.typography.bodySmall,
                color = ZestInk2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (lead.email.isNotBlank()) MiniTag("Email", ZestPrimarySoft, ZestPrimary)
            if (lead.tiktokHandle.isNotBlank()) MiniTag("TikTok ${lead.tiktokHandle}", ZestTertiarySoft, ZestTertiary)
            if (lead.instagramHandle.isNotBlank()) MiniTag("IG ${lead.instagramHandle}", ZestSecondarySoft, ZestSecondary)
            if (lead.xHandle.isNotBlank()) MiniTag("X ${lead.xHandle}", ZestSurface2, ZestInk)
            if (lead.phone.isNotBlank()) MiniTag(lead.phone, ZestSurface2, ZestInk)
        }

        if (onUpdateStatus != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PerkLeadStatus.entries.forEach { st ->
                    ZestFilterPill(
                        label = st.label,
                        selected = status == st,
                        onClick = { onUpdateStatus(st) },
                        testTag = "perk_status_${st.name.lowercase()}"
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZestPillButton(
                text = "Get Outreach Texts",
                icon = Icons.AutoMirrored.Rounded.Send,
                onClick = onOpenOutreach,
                modifier = Modifier.weight(1f),
                testTag = "perk_outreach_btn"
            )
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete lead", tint = ZestDanger)
                }
            } else {
                IconButton(onClick = onSaveToggle, enabled = !isSaved) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) "Saved" else "Save lead",
                        tint = if (isSaved) ZestPrimary else ZestInk2
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniTag(label: String, bg: Color, fg: Color) {
    Surface(shape = CircleShape, color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ContactHandlesRow(lead: PerkLead, context: Context, onNotify: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (lead.email.isNotBlank()) {
            Surface(
                onClick = {
                    copyToClipboard(context, "Email", lead.email)
                    onNotify("Email copied")
                },
                shape = CircleShape,
                color = ZestPrimarySoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(14.dp))
                    Text(lead.email, style = MaterialTheme.typography.labelSmall, color = ZestPrimary)
                }
            }
        }
        if (lead.websiteUrl.isNotBlank()) {
            Surface(
                onClick = { openExternalUrl(context, lead.websiteUrl, onNotify) },
                shape = CircleShape,
                color = ZestSurface2,
                border = BorderStroke(1.dp, ZestLine)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = ZestInk, modifier = Modifier.size(14.dp))
                    Text("Website", style = MaterialTheme.typography.labelSmall, color = ZestInk)
                }
            }
        }
    }
}

@Composable
private fun SocialDraftEditor(
    channelLabel: String,
    handle: String,
    text: String,
    onTextChange: (String) -> Unit,
    onCopy: () -> Unit,
    onOpenApp: () -> Unit
) {
    if (handle.isNotBlank()) {
        Text(
            text = "Target: $handle",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = ZestPrimary
        )
    }
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        label = { Text(channelLabel) },
        minLines = 4,
        modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Copy Text")
        }
        Button(onClick = onOpenApp, modifier = Modifier.weight(1f)) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Copy & Open")
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun openExternalUrl(context: Context, rawUrl: String, onNotify: (String) -> Unit) {
    val url = if (rawUrl.startsWith("http")) rawUrl else "https://$rawUrl"
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        onNotify("No app to open link")
    }
}

private fun openEmailChooser(context: Context, email: String, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:${Uri.encode(email)}")
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Send Request"))
    }
}
