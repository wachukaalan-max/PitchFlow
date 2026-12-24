package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsEngine
import com.example.data.DashboardAnalytics
import com.example.data.Project
import com.example.data.ResponseStatus
import com.example.data.UnresponsiveInvestorInfo
import com.example.ui.components.UnresponsiveInvestorCard
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestEmptyState
import com.example.ui.components.ZestInverseCard
import com.example.ui.components.ZestKpiCard
import com.example.ui.components.ZestPillButton
import com.example.ui.components.ZestSectionHeader
import com.example.ui.components.ZestStatusBadge
import com.example.ui.components.responseStatusVisuals
import com.example.ui.components.stageColor
import com.example.ui.widgets.M3DataWidgetsSection
import com.example.ui.theme.TabularStyle
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestSurface2
import com.example.ui.theme.ZestTertiary
import java.util.Locale

@Composable
fun OverviewScreen(
    analytics: DashboardAnalytics,
    activeProject: Project?,
    isAllProjects: Boolean,
    hasProjects: Boolean,
    onCreateProject: () -> Unit,
    onSelectProject: (String?) -> Unit,
    onScheduleUnresponsive: (UnresponsiveInvestorInfo) -> Unit,
    onAutoScheduleAllUnresponsive: (List<UnresponsiveInvestorInfo>) -> Unit,
    onOpenInvestor: (projectId: String, investorId: String) -> Unit,
    onGoToMatch: () -> Unit,
    onGoToOutreach: () -> Unit,
    onGoToPipeline: () -> Unit,
    onGoToStudio: () -> Unit,
    onGoToPerks: () -> Unit = {},
    onOpenAiCoach: () -> Unit = {},
    gmailTotal: Int = 0,
    gmailUnread: Int = 0,
    gmailPositive: Int = 0,
    top90Investors: Int = 0,
    avgSuccessRatePct: Int = 0,
    savedPerksCount: Int = 0,
    requestedPerksCount: Int = 0,
    autopilotActionsCount: Int = 0,
    autopilotEnabled: Boolean = true
) {
    if (!hasProjects) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            ZestEmptyState(
                icon = Icons.Rounded.RocketLaunch,
                title = "Launch your first fundraising project",
                description = "Create a Pre-Seed, Seed, or Bridge round to unlock AI investor matching, bulk email analytics, and capital progress tracking.",
                actionText = "Create Project",
                onAction = onCreateProject,
                modifier = Modifier.testTag("empty_create_project_card")
            )
        }
        return
    }

    val currency = activeProject?.currency ?: "USD"
    val progress = if (analytics.totalTargetRaise <= 0.0) 0f
    else (analytics.totalRaised / analytics.totalTargetRaise).toFloat().coerceIn(0f, 1f)
    val softProgress = if (analytics.totalTargetRaise <= 0.0) 0f
    else ((analytics.totalRaised + analytics.softCircled) / analytics.totalTargetRaise).toFloat().coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Hero Total Funds Raised Card (Deep Plum Zest Inverse)
        item {
            ZestInverseCard(contentPadding = PaddingValues(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAllProjects) "TOTAL FUNDS RAISED · ALL PROJECTS" else "TOTAL FUNDS RAISED · ${activeProject?.roundType?.uppercase(Locale.US) ?: ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ZestStatusBadge(
                        label = "${(progress * 100).toInt()}% of goal",
                        bgColor = ZestPrimary,
                        fgColor = Color.White
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = AnalyticsEngine.formatMoney(analytics.totalRaised, currency),
                    style = TabularStyle.copy(
                        fontSize = MaterialTheme.typography.displayLarge.fontSize,
                        lineHeight = MaterialTheme.typography.displayLarge.lineHeight,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White
                )
                Text(
                    text = "of ${AnalyticsEngine.formatMoney(analytics.totalTargetRaise, currency)} target raise",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )

                Spacer(Modifier.height(16.dp))
                // Stacked progress bar: Committed+Wired (violet/green) + Soft-circled (amber)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    if (softProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(softProgress)
                                .height(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ZestSecondary)
                        )
                    }
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ZestTertiary)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InverseBreakdownStat("Wired", AnalyticsEngine.formatCompactMoney(analytics.wired, currency), ZestSuccess, Modifier.weight(1f))
                    InverseBreakdownStat("Committed", AnalyticsEngine.formatCompactMoney(analytics.committed, currency), ZestTertiary, Modifier.weight(1f))
                    InverseBreakdownStat("Soft-Circled", AnalyticsEngine.formatCompactMoney(analytics.softCircled, currency), ZestSecondary, Modifier.weight(1f))
                }
            }
        }

        // Material 3 Live Data Widgets Bento Grid
        item(key = "m3_live_widgets") {
            M3DataWidgetsSection(
                accumulatedAmount = analytics.totalRaised,
                targetAmount = analytics.totalTargetRaise,
                currency = currency,
                gmailTotal = gmailTotal,
                gmailUnread = gmailUnread,
                gmailPositive = gmailPositive,
                top90Investors = top90Investors,
                avgSuccessRatePct = avgSuccessRatePct,
                savedPerksCount = savedPerksCount,
                requestedPerksCount = requestedPerksCount,
                autopilotActionsCount = autopilotActionsCount,
                autopilotEnabled = autopilotEnabled,
                onOpenCapital = onGoToPipeline,
                onOpenInbox = onGoToOutreach,
                onOpenEliteMatches = onGoToMatch,
                onOpenPerks = onGoToPerks,
                onOpenAutopilot = onOpenAiCoach
            )
        }

        // Today Digest Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TodayMiniCard(
                    icon = Icons.Rounded.WarningAmber,
                    label = "Overdue",
                    count = analytics.overdueTasks.size,
                    tint = if (analytics.overdueTasks.isNotEmpty()) ZestDanger else ZestInk2,
                    modifier = Modifier.weight(1f),
                    onClick = onGoToStudio
                )
                TodayMiniCard(
                    icon = Icons.Rounded.HourglassTop,
                    label = "Stalled",
                    count = analytics.stalledInvestors.size,
                    tint = if (analytics.stalledInvestors.isNotEmpty()) ZestSecondary else ZestInk2,
                    modifier = Modifier.weight(1f),
                    onClick = onGoToPipeline
                )
                TodayMiniCard(
                    icon = Icons.Rounded.Event,
                    label = "Meetings",
                    count = analytics.upcomingMeetings.size,
                    tint = ZestPrimary,
                    modifier = Modifier.weight(1f),
                    onClick = onGoToStudio
                )
            }
        }

        // Unresponsive Investors Strip (actionable follow-up reminders)
        if (analytics.unresponsiveDetails.isNotEmpty()) {
            val unscheduled = analytics.unresponsiveDetails.filter { !it.hasOpenTask }
            item {
                ZestSectionHeader(
                    title = "Follow-Up Needed (${analytics.unresponsiveDetails.size})",
                    subtitle = "Unresponsive investors past SLA",
                    actionLabel = if (unscheduled.isNotEmpty()) "Schedule All" else "View Tasks",
                    onAction = {
                        if (unscheduled.isNotEmpty()) onAutoScheduleAllUnresponsive(unscheduled)
                        else onGoToStudio()
                    }
                )
            }
            items(analytics.unresponsiveDetails.take(3), key = { "ov_unresp_${it.investor.id}" }) { info ->
                UnresponsiveInvestorCard(
                    info = info,
                    onScheduleClick = { onScheduleUnresponsive(info) },
                    onOpenInvestor = { onOpenInvestor(info.investor.projectId, info.investor.id) }
                )
            }
        }

        // Quick Action Pill Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZestPillButton(
                    text = "AI Match",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onGoToMatch,
                    modifier = Modifier.weight(1f),
                    testTag = "overview_ai_match_btn"
                )
                ZestPillButton(
                    text = "Bulk Email",
                    icon = Icons.Rounded.MarkEmailRead,
                    onClick = onGoToOutreach,
                    containerColor = ZestInk,
                    modifier = Modifier.weight(1f),
                    testTag = "overview_bulk_email_btn"
                )
            }
        }

        // Comprehensive Bulk Email Analytics Section
        item {
            ZestSectionHeader(
                title = "Bulk Email Performance",
                subtitle = "${analytics.sentCount} sent · ${analytics.deliveredCount} delivered · tracked events"
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZestKpiCard(
                        title = "Open Rate",
                        value = analytics.openRate.formattedPercent,
                        subtitle = "${analytics.openRate.fractionLabel} opened",
                        accentColor = ZestPrimary,
                        badgeLabel = if (analytics.openRate.isLowSample) "Low n" else null,
                        modifier = Modifier.weight(1f)
                    )
                    ZestKpiCard(
                        title = "Click-Through (CTR)",
                        value = analytics.clickRate.formattedPercent,
                        subtitle = "${analytics.clickRate.fractionLabel} clicked",
                        accentColor = ZestTertiary,
                        badgeLabel = if (analytics.clickRate.isLowSample) "Low n" else null,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZestKpiCard(
                        title = "Reply Rate",
                        value = analytics.replyRate.formattedPercent,
                        subtitle = "${analytics.replyRate.fractionLabel} replied",
                        accentColor = ZestSuccess,
                        badgeLabel = if (analytics.replyRate.isLowSample) "Low n" else null,
                        modifier = Modifier.weight(1f)
                    )
                    ZestKpiCard(
                        title = "Bounce Rate",
                        value = analytics.bounceRate.formattedPercent,
                        subtitle = "${analytics.bounceRate.fractionLabel} bounced",
                        accentColor = ZestDanger,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Response Status Distribution
        item {
            ZestCard {
                Text("Response Status Breakdown", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Live investor replies across tracked outreach waves.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZestInk2
                )
                Spacer(Modifier.height(14.dp))
                val statuses = listOf(
                    ResponseStatus.POSITIVE,
                    ResponseStatus.QUESTION,
                    ResponseStatus.AWAITING,
                    ResponseStatus.OOO,
                    ResponseStatus.PASS,
                    ResponseStatus.BOUNCED
                )
                val maxVal = statuses.maxOfOrNull { analytics.responseBreakdown[it] ?: 0 }?.coerceAtLeast(1) ?: 1
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    statuses.forEach { st ->
                        val count = analytics.responseBreakdown[st] ?: 0
                        val (label, bg, fg) = responseStatusVisuals(st)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ZestStatusBadge(label, bg, fg, modifier = Modifier.width(86.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ZestSurface2)
                            ) {
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((count.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f))
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(fg)
                                    )
                                }
                            }
                            Text(
                                text = count.toString(),
                                style = TabularStyle.copy(fontWeight = FontWeight.Bold, fontSize = MaterialTheme.typography.labelLarge.fontSize),
                                color = ZestInk,
                                modifier = Modifier.width(28.dp)
                            )
                        }
                    }
                }
            }
        }

        // Weekly Outreach Momentum Bar Chart (interactive Compose Canvas)
        item {
            var selectedWeekIndex by remember(analytics.weeklyMomentum) { mutableIntStateOf(-1) }
            ZestCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Weekly Outreach Momentum", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                        Text(
                            if (selectedWeekIndex in analytics.weeklyMomentum.indices) "Selected: ${analytics.weeklyMomentum[selectedWeekIndex].weekLabel}" else "Emails sent vs. replies logged · tap a week",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestInk2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(ZestPrimary, "Sent")
                        LegendDot(ZestSecondary, "Replied")
                    }
                }
                Spacer(Modifier.height(16.dp))
                val maxBar = analytics.weeklyMomentum.maxOfOrNull { maxOf(it.sentCount, it.replyCount) }?.coerceAtLeast(1) ?: 1
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .pointerInput(analytics.weeklyMomentum.size) {
                            detectTapGestures { tap ->
                                if (analytics.weeklyMomentum.isNotEmpty()) {
                                    val slot = size.width / analytics.weeklyMomentum.size
                                    selectedWeekIndex = (tap.x / slot).toInt().coerceIn(0, analytics.weeklyMomentum.lastIndex)
                                }
                            }
                        }
                ) {
                    val slotW = size.width / analytics.weeklyMomentum.size.coerceAtLeast(1)
                    val barW = (slotW * 0.28f).coerceAtLeast(8.dp.toPx())
                    val gap = 4.dp.toPx()
                    val baseY = size.height
                    if (selectedWeekIndex in analytics.weeklyMomentum.indices) {
                        drawRoundRect(
                            color = ZestPrimary.copy(alpha = 0.09f),
                            topLeft = Offset(selectedWeekIndex * slotW + 2.dp.toPx(), 0f),
                            size = Size(slotW - 4.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }
                    analytics.weeklyMomentum.forEachIndexed { idx, pt ->
                        val cx = idx * slotW + slotW / 2f
                        val sentH = (pt.sentCount.toFloat() / maxBar) * (size.height - 8.dp.toPx())
                        val repH = (pt.replyCount.toFloat() / maxBar) * (size.height - 8.dp.toPx())
                        drawRoundRect(
                            color = if (pt.sentCount > 0) ZestPrimary else ZestSurface2,
                            topLeft = Offset(cx - barW - gap / 2f, baseY - sentH.coerceAtLeast(6.dp.toPx())),
                            size = Size(barW, sentH.coerceAtLeast(6.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = if (pt.replyCount > 0) ZestSecondary else ZestSurface2,
                            topLeft = Offset(cx + gap / 2f, baseY - repH.coerceAtLeast(6.dp.toPx())),
                            size = Size(barW, repH.coerceAtLeast(6.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    analytics.weeklyMomentum.forEachIndexed { idx, pt ->
                        Text(
                            text = pt.weekLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedWeekIndex == idx) ZestPrimary else ZestInk2,
                            modifier = Modifier.weight(1f).clickable { selectedWeekIndex = idx }.padding(vertical = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontWeight = if (selectedWeekIndex == idx) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                if (selectedWeekIndex in analytics.weeklyMomentum.indices) {
                    val point = analytics.weeklyMomentum[selectedWeekIndex]
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = ZestPrimarySoft.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(point.weekLabel, color = ZestInk, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text("${point.sentCount} sent · ${point.replyCount} replies", color = ZestInk2, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Total Funds Raised Per Project Rollup
        item {
            ZestSectionHeader(
                title = "Funds Raised per Project",
                subtitle = "Tap any round to focus metrics",
                actionLabel = "New Round",
                onAction = onCreateProject
            )
        }
        items(analytics.projectSummaries, key = { it.project.id }) { summary ->
            ZestCard(onClick = { onSelectProject(summary.project.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(summary.project.name, style = MaterialTheme.typography.titleMedium, color = ZestInk)
                        Text(
                            "${summary.project.roundType} · ${summary.investorCount} investors",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestInk2
                        )
                    }
                    Text(
                        text = AnalyticsEngine.formatCompactMoney(summary.totalRaised, summary.project.currency),
                        style = TabularStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize, fontWeight = FontWeight.ExtraBold),
                        color = ZestPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ZestSurface2)
                ) {
                    if (summary.progressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(summary.progressFraction)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ZestPrimary)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Goal ${AnalyticsEngine.formatCompactMoney(summary.project.targetRaise, summary.project.currency)} · Soft ${AnalyticsEngine.formatCompactMoney(summary.softCircled, summary.project.currency)} · Open ${summary.openRate.formattedPercent} · CTR ${summary.clickRate.formattedPercent} · Reply ${summary.replyRate.formattedPercent}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZestInk2
                )
            }
        }

        // Pipeline Funnel Conversion & Velocity
        if (analytics.funnelRows.isNotEmpty()) {
            item {
                ZestCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Pipeline Funnel & Drop-off", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                            Text(
                                "Overall conversion ${analytics.overallConversion.formattedPercent} (${analytics.overallConversion.fractionLabel}) · ${String.format(Locale.US, "%.1f", analytics.meetingVelocityPerWeek)} calls/wk",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk2
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    val maxEntered = analytics.funnelRows.maxOfOrNull { it.enteredCount }?.coerceAtLeast(1) ?: 1
                    analytics.funnelRows.forEachIndexed { idx, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                row.stage.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = ZestInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(84.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ZestSurface2)
                            ) {
                                if (row.enteredCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((row.enteredCount.toFloat() / maxEntered.toFloat()).coerceIn(0.08f, 1f))
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(stageColor(row.stage.colorToken))
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(74.dp)) {
                                Text(
                                    "${row.currentCount} now",
                                    style = TabularStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize, fontWeight = FontWeight.Bold),
                                    color = ZestInk
                                )
                                Text(
                                    if (idx == 0) "Entry" else "${row.conversionFromPrevious.formattedPercent} · -${row.dropOffPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZestInk2
                                )
                            }
                        }
                        if (row.medianDaysInStage != null) {
                            Text(
                                "Median time in stage: ${String.format(Locale.US, "%.1f", row.medianDaysInStage)} days",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZestInk2,
                                modifier = Modifier.padding(start = 94.dp, top = 2.dp)
                            )
                        }
                        if (idx < analytics.funnelRows.lastIndex) {
                            HorizontalDivider(
                                color = ZestLine.copy(alpha = 0.6f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Recent Stage Activity
        if (analytics.recentStageEvents.isNotEmpty()) {
            item {
                ZestCard {
                    Text("Recent Stage Activity", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                    Spacer(Modifier.height(10.dp))
                    analytics.recentStageEvents.take(6).forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(16.dp))
                                Text("Moved to ${ev.toStageLabel}", style = MaterialTheme.typography.bodySmall, color = ZestInk)
                            }
                            ZestStatusBadge(ev.toStageLabel, ZestPrimarySoft, ZestPrimary)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Metrics reflect logged and synced campaign events with exact numerator/denominator counts. Open & click tracking can be updated per recipient or imported via campaign CSV.",
                style = MaterialTheme.typography.labelSmall,
                color = ZestInk2,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun InverseBreakdownStat(label: String, value: String, dotColor: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.10f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = TabularStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize, fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TodayMiniCard(
    icon: ImageVector,
    label: String,
    count: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ZestCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            text = count.toString(),
            style = TabularStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize, fontWeight = FontWeight.ExtraBold),
            color = ZestInk
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = ZestInk2, maxLines = 1)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ZestInk2)
    }
}
