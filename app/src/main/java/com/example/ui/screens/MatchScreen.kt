package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiInvestorMatch
import com.example.data.AnalyticsEngine
import com.example.data.AsyncUiState
import com.example.data.Investor
import com.example.data.PipelineStage
import com.example.data.Project
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestEmptyState
import com.example.ui.components.ZestFilterPill
import com.example.ui.components.ZestInverseCard
import com.example.ui.components.ZestOutlinedPillButton
import com.example.ui.components.ZestPillButton
import com.example.ui.components.ZestStatusBadge
import com.example.ui.theme.TabularStyle
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestSuccessSoft
import com.example.ui.theme.ZestSurface2
import com.example.ui.theme.ZestTertiary

@Composable
fun MatchScreen(
    activeProject: Project?,
    entryStage: PipelineStage?,
    matchState: AsyncUiState<List<AiInvestorMatch>>,
    existingFirmNames: Set<String>,
    onRunMatch: (
        startupName: String,
        industry: String,
        roundStage: String,
        targetRaise: String,
        geography: String,
        traction: String,
        thesis: String
    ) -> Unit,
    onAddInvestor: (Investor, String) -> Unit,
    onCreateProject: () -> Unit
) {
    val context = LocalContext.current
    var startupName by remember(activeProject?.id) { mutableStateOf(activeProject?.name ?: "") }
    var industry by remember(activeProject?.id) { mutableStateOf(activeProject?.industryFocus ?: "") }
    var roundStage by remember(activeProject?.id) { mutableStateOf(activeProject?.roundType ?: "Seed") }
    var targetRaise by remember(activeProject?.id) {
        mutableStateOf(
            activeProject?.let { AnalyticsEngine.formatCompactMoney(it.targetRaise, it.currency) } ?: "$1.5M"
        )
    }
    var geography by remember(activeProject?.id) { mutableStateOf(activeProject?.geography ?: "US & Europe") }
    var traction by remember(activeProject?.id) { mutableStateOf(activeProject?.tractionSummary ?: "") }
    var thesis by remember(activeProject?.id) { mutableStateOf(activeProject?.thesisSummary ?: "") }
    var showFilters by remember { mutableStateOf(true) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    LaunchedEffect(matchState) {
        if (matchState is AsyncUiState.Success) {
            showFilters = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            ZestInverseCard(contentPadding = PaddingValues(0.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_match_banner),
                        contentDescription = "AI Investor Matching Radar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x882F2054))
                            .padding(18.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column {
                            ZestStatusBadge("AI MATCHING ENGINE", ZestPrimary, Color.White)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Find & rank best-fit investors",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        if (activeProject == null) {
            item {
                ZestEmptyState(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Create a project to match investors",
                    description = "Add your startup details once and PitchFlow will automatically search, filter, and rank aligned investors.",
                    actionText = "Create Project",
                    onAction = onCreateProject
                )
            }
            return@LazyColumn
        }

        item {
            ZestCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Startup Profile", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                        Text(
                            "Ranked by past investments, thesis, stage & check size",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestInk2
                        )
                    }
                    ZestOutlinedPillButton(
                        text = if (showFilters) "Hide" else "Edit",
                        icon = Icons.Rounded.Tune,
                        onClick = { showFilters = !showFilters }
                    )
                }

                AnimatedVisibility(visible = showFilters) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(startupName, { startupName = it }, label = { Text("Startup Name") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(industry, { industry = it }, label = { Text("Industry Focus (e.g. AI SaaS, FinTech, Health)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(roundStage, { roundStage = it }, label = { Text("Stage") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                            OutlinedTextField(targetRaise, { targetRaise = it }, label = { Text("Target Raise") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(geography, { geography = it }, label = { Text("Geography") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(traction, { traction = it }, label = { Text("Traction (MRR, growth, customers)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(thesis, { thesis = it }, label = { Text("Product & Thesis") }, minLines = 2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    }
                }

                Spacer(Modifier.height(14.dp))
                ZestPillButton(
                    text = if (matchState is AsyncUiState.Loading) "Searching & Ranking…" else "Search & Rank Investors",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = matchState !is AsyncUiState.Loading && startupName.isNotBlank(),
                    onClick = {
                        onRunMatch(
                            startupName.trim(),
                            industry.ifBlank { "Technology" },
                            roundStage.ifBlank { "Seed" },
                            targetRaise.ifBlank { "$1M" },
                            geography.ifBlank { "Global" },
                            traction.trim(),
                            thesis.trim()
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "run_ai_matcher_btn"
                )
            }
        }

        when (matchState) {
            is AsyncUiState.Idle -> {
                item {
                    ZestEmptyState(
                        icon = Icons.Rounded.Search,
                        title = "Ready to rank your investor shortlist",
                        description = "Tap Search & Rank Investors to discover aligned VCs and micro-funds scored by past investments and industry fit."
                    )
                }
            }
            is AsyncUiState.Loading, is AsyncUiState.Streaming -> {
                item {
                    ZestCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = ZestPrimary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("Scoring investors with Gemini…", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                                Text("Analyzing past investments, stage & check-size fit", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                            }
                        }
                    }
                }
            }
            is AsyncUiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ZestDangerSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("AI Matcher Error", style = MaterialTheme.typography.titleSmall, color = ZestDanger)
                            Spacer(Modifier.height(4.dp))
                            Text(matchState.message, style = MaterialTheme.typography.bodySmall, color = ZestDanger)
                        }
                    }
                }
            }
            is AsyncUiState.Success -> {
                val normExisting = existingFirmNames.map { it.trim().lowercase() }.toSet()
                val enriched = matchState.data.map { m ->
                    m.copy(alreadyTracked = m.firmName.trim().lowercase() in normExisting)
                }
                val top90Count = enriched.count { it.fitScore >= 90 }
                val webVerifiedAny = enriched.any { it.webVerified }
                val filtered = enriched.filter { m ->
                    val matchesFilter = when (selectedFilter) {
                        "90%+ Elite" -> m.fitScore >= 90
                        "Fit 85+" -> m.fitScore >= 85
                        "New Only" -> !m.alreadyTracked
                        else -> true
                    }
                    val q = searchQuery.trim().lowercase()
                    val matchesQuery = q.isEmpty() ||
                        m.firmName.lowercase().contains(q) ||
                        m.contactName.lowercase().contains(q) ||
                        m.industryFocus.lowercase().contains(q) ||
                        m.pastInvestments.lowercase().contains(q)
                    matchesFilter && matchesQuery
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (top90Count >= 10) ZestSuccessSoft else ZestPrimarySoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (webVerifiedAny) Icons.Rounded.Public else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (top90Count >= 10) ZestSuccess else ZestPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "$top90Count of ${enriched.size} rated 90%+ fit" +
                                            if (webVerifiedAny) " · Live web grounded" else "",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (top90Count >= 10) ZestSuccess else ZestPrimary
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Filter by firm, sector, or past investment…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "90%+ Elite", "Fit 85+", "New Only").forEach { chip ->
                                ZestFilterPill(
                                    label = chip,
                                    selected = selectedFilter == chip,
                                    onClick = { selectedFilter = chip }
                                )
                            }
                        }
                        Text(
                            "Showing ${filtered.size} ranked match(es) with success probabilities & contact info",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZestInk2
                        )
                    }
                }

                itemsIndexed(filtered, key = { idx, item -> "${item.firmName}_$idx" }) { idx, match ->
                    MatchResultCard(
                        rank = idx + 1,
                        match = match,
                        onOpenWebsite = {
                            if (match.websiteUrl.startsWith("http")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(match.websiteUrl)))
                                }
                            }
                        },
                        onOpenLinkedIn = {
                            if (match.linkedinUrl.startsWith("http")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(match.linkedinUrl)))
                                }
                            }
                        },
                        onAdd = {
                            entryStage?.let { stage ->
                                onAddInvestor(
                                    Investor(
                                        projectId = activeProject.id,
                                        firmName = match.firmName,
                                        contactName = match.contactName,
                                        email = match.emailHint,
                                        phone = match.phone,
                                        linkedinUrl = match.linkedinUrl,
                                        role = match.role,
                                        websiteUrl = match.websiteUrl,
                                        industryFocus = match.industryFocus,
                                        pastInvestments = match.pastInvestments,
                                        checkSizeRange = match.checkSizeRange,
                                        geography = match.geography,
                                        fitScore = match.fitScore.toLong(),
                                        successRatePct = match.successRatePct.toLong(),
                                        fitRationale = match.rationale,
                                        warmIntroAngle = match.warmIntroAngle,
                                        stageId = stage.id,
                                        sourceLabel = if (match.webVerified) "AI Web Match" else "AI Match"
                                    ),
                                    stage.label
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchResultCard(
    rank: Int,
    match: AiInvestorMatch,
    onOpenWebsite: () -> Unit,
    onOpenLinkedIn: () -> Unit,
    onAdd: () -> Unit
) {
    ZestCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (match.fitScore >= 90) ZestSuccessSoft else ZestPrimarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "#$rank",
                        style = TabularStyle.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (match.fitScore >= 90) ZestSuccess else ZestPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(match.firmName, style = MaterialTheme.typography.titleMedium, color = ZestInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(match.contactName, match.role).filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { match.stageFocus },
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestInk2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ZestStatusBadge(
                    label = "${match.fitScore}% Fit",
                    bgColor = if (match.fitScore >= 90) ZestSuccessSoft else ZestPrimarySoft,
                    fgColor = if (match.fitScore >= 90) ZestSuccess else ZestPrimary
                )
                ZestStatusBadge(
                    label = "${match.successRatePct}% Success",
                    bgColor = ZestSurface2,
                    fgColor = ZestInk
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(match.rationale, style = MaterialTheme.typography.bodySmall, color = ZestInk)

        if (match.warmIntroAngle.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Hook: ${match.warmIntroAngle}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = ZestPrimary
            )
        }

        if (match.emailHint.isNotBlank() || match.phone.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (match.emailHint.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = ZestInk2, modifier = Modifier.size(14.dp))
                        Text(match.emailHint, style = MaterialTheme.typography.labelSmall, color = ZestInk)
                    }
                }
                if (match.phone.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = ZestInk2, modifier = Modifier.size(14.dp))
                        Text(match.phone, style = MaterialTheme.typography.labelSmall, color = ZestInk)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "${match.industryFocus} · ${match.checkSizeRange} · ${match.geography}",
            style = MaterialTheme.typography.labelSmall,
            color = ZestInk2
        )
        if (match.pastInvestments.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Past bets: ${match.pastInvestments}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = ZestPrimary
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FactorBar("Thesis", match.thesisScore, ZestPrimary, Modifier.weight(1f))
            FactorBar("Stage", match.stageScore, ZestTertiary, Modifier.weight(1f))
            FactorBar("Check", match.checkSizeScore, ZestSecondary, Modifier.weight(1f))
            FactorBar("Geo", match.geographyScore, ZestSuccess, Modifier.weight(1f))
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (match.websiteUrl.startsWith("http")) {
                ZestOutlinedPillButton(
                    text = "Site",
                    icon = Icons.Rounded.OpenInNew,
                    onClick = onOpenWebsite,
                    modifier = Modifier.weight(0.8f)
                )
            }
            if (match.linkedinUrl.startsWith("http")) {
                ZestOutlinedPillButton(
                    text = "LinkedIn",
                    onClick = onOpenLinkedIn,
                    modifier = Modifier.weight(0.9f)
                )
            }
            if (match.alreadyTracked) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ZestSuccessSoft,
                    modifier = Modifier.weight(1.3f).height(48.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ZestSuccess, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("In Pipeline", style = MaterialTheme.typography.labelLarge, color = ZestSuccess)
                    }
                }
            } else {
                ZestPillButton(
                    text = "Add to Project",
                    icon = Icons.Rounded.Add,
                    onClick = onAdd,
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}

@Composable
private fun FactorBar(label: String, score: Int, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ZestInk2)
            Text("$score", style = TabularStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize, fontWeight = FontWeight.Bold), color = ZestInk)
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(ZestSurface2)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((score / 100f).coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}
