package com.example.data

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.roundToInt

data class RateMetric(
    val numerator: Int,
    val denominator: Int
) {
    val percent: Double
        get() = if (denominator == 0) 0.0 else (numerator.toDouble() / denominator.toDouble()) * 100.0

    val formattedPercent: String
        get() = if (denominator == 0) "—" else "${percent.roundToInt()}%"

    val fractionLabel: String
        get() = "$numerator/$denominator"

    val isLowSample: Boolean
        get() = denominator in 1..4
}

data class StageFunnelRow(
    val stage: PipelineStage,
    val currentCount: Int,
    val enteredCount: Int,
    val conversionFromPrevious: RateMetric,
    val dropOffPercent: Int,
    val medianDaysInStage: Double?
)

data class ProjectFundsSummary(
    val project: Project,
    val softCircled: Double,
    val committed: Double,
    val wired: Double,
    val investorCount: Int,
    val replyRate: RateMetric,
    val openRate: RateMetric,
    val clickRate: RateMetric
) {
    val totalRaised: Double get() = committed + wired
    val totalPipelineCapital: Double get() = softCircled + committed + wired
    val progressFraction: Float
        get() = if (project.targetRaise <= 0.0) 0f else (totalRaised / project.targetRaise).toFloat().coerceIn(0f, 1f)
}

data class WeeklyPoint(
    val weekLabel: String,
    val sentCount: Int,
    val replyCount: Int
)

data class UnresponsiveInvestorInfo(
    val investor: Investor,
    val daysSinceContact: Int,
    val slaDays: Long,
    val projectName: String,
    val hasOpenTask: Boolean = false
)

data class DashboardAnalytics(
    val totalTargetRaise: Double,
    val softCircled: Double,
    val committed: Double,
    val wired: Double,
    val openRate: RateMetric,
    val clickRate: RateMetric,
    val replyRate: RateMetric,
    val bounceRate: RateMetric,
    val overallConversion: RateMetric,
    val meetingVelocityPerWeek: Double,
    val sentCount: Int,
    val deliveredCount: Int,
    val openedCount: Int,
    val clickedCount: Int,
    val repliedCount: Int,
    val bouncedCount: Int,
    val responseBreakdown: Map<ResponseStatus, Int>,
    val funnelRows: List<StageFunnelRow>,
    val projectSummaries: List<ProjectFundsSummary>,
    val weeklyMomentum: List<WeeklyPoint>,
    val stalledInvestors: List<Investor>,
    val unresponsiveDetails: List<UnresponsiveInvestorInfo>,
    val overdueTasks: List<FollowUpTask>,
    val dueTodayTasks: List<FollowUpTask>,
    val upcomingMeetings: List<Meeting>,
    val recentStageEvents: List<StageEvent>
) {
    val totalRaised: Double get() = committed + wired
}

object AnalyticsEngine {
    private const val DAY_MS = 86_400_000L
    private const val WEEK_MS = 7L * DAY_MS

    fun formatMoney(amount: Double, currencyCode: String = "USD"): String {
        return try {
            val fmt = NumberFormat.getCurrencyInstance(Locale.US)
            fmt.currency = Currency.getInstance(currencyCode.uppercase(Locale.US))
            fmt.maximumFractionDigits = 0
            fmt.format(amount)
        } catch (_: Exception) {
            "$${amount.roundToInt()}"
        }
    }

    fun formatCompactMoney(amount: Double, currencyCode: String = "USD"): String {
        val symbol = try {
            Currency.getInstance(currencyCode.uppercase(Locale.US)).getSymbol(Locale.US)
        } catch (_: Exception) {
            "$"
        }
        return when {
            amount >= 1_000_000 -> String.format(Locale.US, "%s%.2fM", symbol, amount / 1_000_000.0)
            amount >= 1_000 -> String.format(Locale.US, "%s%.0fK", symbol, amount / 1_000.0)
            else -> String.format(Locale.US, "%s%.0f", symbol, amount)
        }
    }

    fun findUnresponsiveInvestors(
        projects: List<Project>,
        investors: List<Investor>,
        openTasks: List<FollowUpTask> = emptyList(),
        fallbackSlaDays: Long = 5L,
        nowMs: Long = System.currentTimeMillis()
    ): List<UnresponsiveInvestorInfo> {
        val projectMap = projects.associateBy { it.id }
        val openTaskInvestorIds = openTasks.filter { !it.completed && it.investorId.isNotBlank() }
            .map { it.investorId }.toSet()
        return investors.mapNotNull { inv ->
            if (inv.doNotContact) return@mapNotNull null
            val status = safeResponseStatus(inv.responseStatus)
            if (status != ResponseStatus.AWAITING) return@mapNotNull null
            val contactedMs = inv.lastContactedAt?.toDate()?.time ?: return@mapNotNull null
            val project = projectMap[inv.projectId]
            val sla = (project?.followUpSlaDays ?: fallbackSlaDays).coerceAtLeast(1L)
            val elapsedMs = (nowMs - contactedMs).coerceAtLeast(0L)
            if (elapsedMs < sla * DAY_MS) return@mapNotNull null
            val days = (elapsedMs / DAY_MS).toInt().coerceAtLeast(sla.toInt())
            UnresponsiveInvestorInfo(
                investor = inv,
                daysSinceContact = days,
                slaDays = sla,
                projectName = project?.name ?: "Round",
                hasOpenTask = inv.id in openTaskInvestorIds
            )
        }.sortedByDescending { it.daysSinceContact }
    }

    fun compute(
        allProjects: List<Project>,
        selectedProjectId: String?,
        allStages: List<PipelineStage>,
        allInvestors: List<Investor>,
        allEvents: List<StageEvent>,
        allRecipients: List<CampaignRecipient>,
        allMeetings: List<Meeting>,
        allTasks: List<FollowUpTask>,
        nowMs: Long = System.currentTimeMillis(),
        fallbackSlaDays: Long = 5L
    ): DashboardAnalytics {
        val scopedProjects = if (selectedProjectId == null) allProjects else allProjects.filter { it.id == selectedProjectId }
        val projectIds = scopedProjects.map { it.id }.toSet()

        val investors = if (selectedProjectId == null) allInvestors else allInvestors.filter { it.projectId in projectIds }
        val stages = (if (selectedProjectId == null) allStages else allStages.filter { it.projectId in projectIds })
            .filter { !it.archived }
            .sortedBy { it.position }
        val events = if (selectedProjectId == null) allEvents else allEvents.filter { it.projectId in projectIds }
        val recipients = if (selectedProjectId == null) allRecipients else allRecipients.filter { it.projectId in projectIds }
        val meetings = if (selectedProjectId == null) allMeetings else allMeetings.filter { it.projectId in projectIds }
        val tasks = if (selectedProjectId == null) allTasks else allTasks.filter { it.projectId in projectIds }

        val targetRaise = scopedProjects.sumOf { it.targetRaise }
        val soft = investors.filter { safeCommitmentStatus(it.commitmentStatus) == CommitmentStatus.SOFT }.sumOf { it.commitmentAmount }
        val committed = investors.filter { safeCommitmentStatus(it.commitmentStatus) == CommitmentStatus.COMMITTED }.sumOf { it.commitmentAmount }
        val wired = investors.filter { safeCommitmentStatus(it.commitmentStatus) == CommitmentStatus.WIRED }.sumOf { it.commitmentAmount }

        val sentRecipients = recipients.filter {
            val status = safeDeliveryStatus(it.deliveryStatus)
            status == DeliveryStatus.SENT || status == DeliveryStatus.DELIVERED || status == DeliveryStatus.BOUNCED
        }
        val bouncedCount = sentRecipients.count { safeDeliveryStatus(it.deliveryStatus) == DeliveryStatus.BOUNCED }
        val deliveredRecipients = sentRecipients.filter { safeDeliveryStatus(it.deliveryStatus) != DeliveryStatus.BOUNCED }
        val sentCount = sentRecipients.size
        val deliveredCount = deliveredRecipients.size
        val openedCount = deliveredRecipients.count { it.opened }
        val clickedCount = deliveredRecipients.count { it.clicked }
        val repliedCount = deliveredRecipients.count { it.replied }

        val openRate = RateMetric(openedCount, deliveredCount)
        val clickRate = RateMetric(clickedCount, deliveredCount)
        val replyRate = RateMetric(repliedCount, deliveredCount)
        val bounceRate = RateMetric(bouncedCount, sentCount)

        val responseBreakdown = ResponseStatus.entries.associateWith { status ->
            investors.count { safeResponseStatus(it.responseStatus) == status }
        }

        // Funnel rows computed from immutable stageEvents + current stage snapshots
        val stageEntries = mutableMapOf<String, MutableSet<String>>()
        events.forEach { ev ->
            stageEntries.getOrPut(ev.toStageId) { mutableSetOf() }.add(ev.investorId)
        }
        investors.forEach { inv ->
            stageEntries.getOrPut(inv.stageId) { mutableSetOf() }.add(inv.id)
        }

        val sortedEventsByInvestor = events.groupBy { it.investorId }
            .mapValues { (_, list) -> list.sortedBy { it.occurredAt?.toDate()?.time ?: 0L } }

        val stageDurations = mutableMapOf<String, MutableList<Double>>()
        sortedEventsByInvestor.values.forEach { list ->
            for (i in list.indices) {
                val cur = list[i]
                val curTime = cur.occurredAt?.toDate()?.time ?: continue
                val nextTime = if (i + 1 < list.size) list[i + 1].occurredAt?.toDate()?.time ?: nowMs else nowMs
                val days = ((nextTime - curTime).coerceAtLeast(0L)).toDouble() / DAY_MS.toDouble()
                stageDurations.getOrPut(cur.toStageId) { mutableListOf() }.add(days)
            }
        }

        var prevEntered = 0
        val funnelRows = stages.mapIndexed { idx, st ->
            val currentCount = investors.count { it.stageId == st.id }
            val enteredCount = stageEntries[st.id]?.size ?: currentCount
            val conv = if (idx == 0) {
                RateMetric(enteredCount, enteredCount.coerceAtLeast(0))
            } else {
                RateMetric(enteredCount, prevEntered)
            }
            val dropOff = if (idx == 0 || prevEntered == 0) 0 else (((prevEntered - enteredCount).coerceAtLeast(0)).toDouble() / prevEntered.toDouble() * 100.0).roundToInt()
            prevEntered = enteredCount.coerceAtLeast(0)
            val durations = stageDurations[st.id].orEmpty().sorted()
            val medianDays = if (durations.isEmpty()) null else durations[durations.size / 2]
            StageFunnelRow(st, currentCount, enteredCount, conv, dropOff, medianDays)
        }

        val wonStageIds = stages.filter { safeStageKind(it.kind) == StageKind.WON }.map { it.id }.toSet()
        val wonCount = investors.count {
            it.stageId in wonStageIds ||
                safeCommitmentStatus(it.commitmentStatus) == CommitmentStatus.COMMITTED ||
                safeCommitmentStatus(it.commitmentStatus) == CommitmentStatus.WIRED
        }
        val overallConversion = RateMetric(wonCount, investors.size)

        val fourWeeksAgo = nowMs - 4L * WEEK_MS
        val recentMeetings = meetings.count {
            safeMeetingStatus(it.status) != MeetingStatus.CANCELLED && it.startAtEpochMs >= fourWeeksAgo
        }
        val meetingVelocity = recentMeetings.toDouble() / 4.0

        val projectSummaries = allProjects.map { proj ->
            val pInv = allInvestors.filter { it.projectId == proj.id }
            val pRec = allRecipients.filter { it.projectId == proj.id && safeDeliveryStatus(it.deliveryStatus) != DeliveryStatus.DRAFT && safeDeliveryStatus(it.deliveryStatus) != DeliveryStatus.BOUNCED }
            ProjectFundsSummary(
                project = proj,
                softCircled = pInv.filter { safeCommitmentStatus(it.commitmentStatus) == CommitmentStatus.SOFT }.sumOf { it.commitmentAmount },
                committed = pInv.filter { safeCommitmentStatus(it.commitmentStatus) == CommitmentStatus.COMMITTED }.sumOf { it.commitmentAmount },
                wired = pInv.filter { safeCommitmentStatus(it.commitmentStatus) == CommitmentStatus.WIRED }.sumOf { it.commitmentAmount },
                investorCount = pInv.size,
                replyRate = RateMetric(pRec.count { it.replied }, pRec.size),
                openRate = RateMetric(pRec.count { it.opened }, pRec.size),
                clickRate = RateMetric(pRec.count { it.clicked }, pRec.size)
            )
        }

        // Last 6 weeks outreach momentum
        val weeklyMomentum = (5 downTo 0).map { weeksBack ->
            val end = nowMs - weeksBack * WEEK_MS
            val start = end - WEEK_MS
            val sentW = sentRecipients.count {
                val t = it.sentAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L
                t in start..end
            }
            val replyW = sentRecipients.count {
                val t = it.repliedAt?.toDate()?.time ?: 0L
                it.replied && t in start..end
            }
            WeeklyPoint(weekLabel = if (weeksBack == 0) "Now" else "-${weeksBack}w", sentCount = sentW, replyCount = replyW)
        }

        val unresponsiveDetails = findUnresponsiveInvestors(
            projects = scopedProjects,
            investors = investors,
            openTasks = tasks,
            fallbackSlaDays = fallbackSlaDays,
            nowMs = nowMs
        )
        val stalledInvestors = unresponsiveDetails.map { it.investor }

        val endOfToday = nowMs + DAY_MS
        val openTasks = tasks.filter { !it.completed }.sortedBy { it.dueAtEpochMs }
        val overdueTasks = openTasks.filter { it.dueAtEpochMs < nowMs }
        val dueTodayTasks = openTasks.filter { it.dueAtEpochMs in nowMs..endOfToday }

        val upcomingMeetings = meetings
            .filter { safeMeetingStatus(it.status) == MeetingStatus.SCHEDULED && it.startAtEpochMs >= nowMs - 3_600_000L }
            .sortedBy { it.startAtEpochMs }

        return DashboardAnalytics(
            totalTargetRaise = targetRaise,
            softCircled = soft,
            committed = committed,
            wired = wired,
            openRate = openRate,
            clickRate = clickRate,
            replyRate = replyRate,
            bounceRate = bounceRate,
            overallConversion = overallConversion,
            meetingVelocityPerWeek = meetingVelocity,
            sentCount = sentCount,
            deliveredCount = deliveredCount,
            openedCount = openedCount,
            clickedCount = clickedCount,
            repliedCount = repliedCount,
            bouncedCount = bouncedCount,
            responseBreakdown = responseBreakdown,
            funnelRows = funnelRows,
            projectSummaries = projectSummaries,
            weeklyMomentum = weeklyMomentum,
            stalledInvestors = stalledInvestors,
            unresponsiveDetails = unresponsiveDetails,
            overdueTasks = overdueTasks,
            dueTodayTasks = dueTodayTasks,
            upcomingMeetings = upcomingMeetings,
            recentStageEvents = events.sortedByDescending { it.occurredAt?.toDate()?.time ?: 0L }.take(15)
        )
    }
}
