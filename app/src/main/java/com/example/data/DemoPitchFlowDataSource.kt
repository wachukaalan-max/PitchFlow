package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Date
import java.util.UUID

/**
 * Fully interactive in-memory demo account seeded with realistic fundraising projects,
 * investors, outreach metrics, unresponsive alerts, tasks, meetings, and a founder card.
 * Changes stay local to this demo session and never write to Firestore.
 */
class DemoPitchFlowDataSource : PitchFlowDataSource {

    companion object {
        const val DEMO_USER_ID = "demo_founder_local"
        const val DEMO_EMAIL = "maya@lumenops.ai"
        const val DEMO_DISPLAY_NAME = "Maya Chen"
    }

    private val now = System.currentTimeMillis()
    private fun tsDaysAgo(days: Int, extraHours: Int = 0): Timestamp =
        Timestamp(Date(now - days * 86_400_000L - extraHours * 3_600_000L))

    private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

    private val seedStages = buildList {
        val defs = listOf(
            Triple("Target", StageKind.OPEN, "violet"),
            Triple("Contacted", StageKind.OPEN, "cyan"),
            Triple("Replied", StageKind.OPEN, "amber"),
            Triple("Meeting", StageKind.OPEN, "violet"),
            Triple("Diligence", StageKind.OPEN, "cyan"),
            Triple("Committed", StageKind.WON, "green"),
            Triple("Passed", StageKind.LOST, "red")
        )
        defs.forEachIndexed { i, (label, kind, color) ->
            add(
                PipelineStage(
                    id = "demo_st_seed_$i",
                    userId = DEMO_USER_ID,
                    projectId = "demo_proj_seed",
                    label = label,
                    position = i.toLong(),
                    kind = kind.name,
                    colorToken = color,
                    createdAt = tsDaysAgo(40),
                    updatedAt = tsDaysAgo(40)
                )
            )
            add(
                PipelineStage(
                    id = "demo_st_bridge_$i",
                    userId = DEMO_USER_ID,
                    projectId = "demo_proj_bridge",
                    label = label,
                    position = i.toLong(),
                    kind = kind.name,
                    colorToken = color,
                    createdAt = tsDaysAgo(60),
                    updatedAt = tsDaysAgo(60)
                )
            )
        }
    }

    private val projectsState = MutableStateFlow(
        listOf(
            Project(
                id = "demo_proj_seed",
                userId = DEMO_USER_ID,
                name = "LumenOps Seed",
                roundType = "Seed",
                targetRaise = 2_500_000.0,
                currency = "USD",
                industryFocus = "AI DevTools",
                stage = "Seed",
                geography = "US & EU",
                thesisSummary = "Autonomous CI triage and deploy guardrails for lean engineering teams.",
                tractionSummary = "$68K MRR · 142% NRR · 38 paying startup teams",
                investmentMemo = "LumenOps cuts CI flake triage time by 78% and blocks risky releases before merge. Growing 18% MoM organically via developer word-of-mouth.",
                followUpSlaDays = 5L,
                createdAt = tsDaysAgo(40),
                updatedAt = tsDaysAgo(1)
            ),
            Project(
                id = "demo_proj_bridge",
                userId = DEMO_USER_ID,
                name = "LumenOps Pre-Seed",
                roundType = "Pre-Seed",
                targetRaise = 750_000.0,
                currency = "USD",
                industryFocus = "Developer Infrastructure",
                stage = "Pre-Seed",
                geography = "North America",
                thesisSummary = "First institutional round focused on GitHub Actions diagnostics.",
                tractionSummary = "$42K MRR at close · 22 design partners",
                investmentMemo = "Early round closed fast with operator angels and two micro-VCs.",
                followUpSlaDays = 4L,
                createdAt = tsDaysAgo(90),
                updatedAt = tsDaysAgo(12)
            )
        )
    )

    private val stagesState = MutableStateFlow(seedStages)

    private val investorsState = MutableStateFlow(
        listOf(
            Investor(
                id = "demo_inv_1", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Northstar Ventures", contactName = "Dana Lee", email = "dana@northstar.vc",
                role = "General Partner", websiteUrl = "https://northstar.vc",
                industryFocus = "AI DevTools, Cloud Infra", pastInvestments = "Linear, Vercel, Raycast",
                checkSizeRange = "$500K–$1.5M", geography = "US",
                fitScore = 96, fitRationale = "Leads technical developer-tool seeds across SF & NYC.",
                stageId = "demo_st_seed_5", commitmentStatus = CommitmentStatus.WIRED.name,
                commitmentAmount = 500_000.0, responseStatus = ResponseStatus.POSITIVE.name,
                notesSummary = "Lead check wired. Introducing 2 co-investors next week.",
                sourceLabel = "AI Match", lastContactedAt = tsDaysAgo(12), repliedAt = tsDaysAgo(10),
                createdAt = tsDaysAgo(35), updatedAt = tsDaysAgo(2)
            ),
            Investor(
                id = "demo_inv_2", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Signal Foundry", contactName = "Marcus Patel", email = "marcus@signalfoundry.io",
                role = "Partner", websiteUrl = "https://signalfoundry.io",
                industryFocus = "B2B SaaS, DevOps", pastInvestments = "Buildkite, PlanetScale",
                checkSizeRange = "$250K–$750K", geography = "US & EU",
                fitScore = 92, fitRationale = "Strong CI/CD domain operator network.",
                stageId = "demo_st_seed_5", commitmentStatus = CommitmentStatus.COMMITTED.name,
                commitmentAmount = 400_000.0, responseStatus = ResponseStatus.POSITIVE.name,
                notesSummary = "Signed allocation confirmation; docs with counsel.",
                sourceLabel = "AI Match", lastContactedAt = tsDaysAgo(9), repliedAt = tsDaysAgo(8),
                createdAt = tsDaysAgo(32), updatedAt = tsDaysAgo(3)
            ),
            Investor(
                id = "demo_inv_3", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Relay Capital", contactName = "Elena Novak", email = "elena@relaycap.com",
                role = "Principal", websiteUrl = "https://relaycap.com",
                industryFocus = "AI Automation, SaaS", pastInvestments = "Retool, Loom",
                checkSizeRange = "$200K–$500K", geography = "EU & US",
                fitScore = 88, fitRationale = "Active co-investor in technical B2B seeds.",
                stageId = "demo_st_seed_4", commitmentStatus = CommitmentStatus.SOFT.name,
                commitmentAmount = 250_000.0, responseStatus = ResponseStatus.QUESTION.name,
                notesSummary = "Requested Q3 cohort retention CSV and SOC2 timeline.",
                sourceLabel = "Warm Intro", lastContactedAt = tsDaysAgo(3), repliedAt = tsDaysAgo(2),
                createdAt = tsDaysAgo(28), updatedAt = tsDaysAgo(2)
            ),
            Investor(
                id = "demo_inv_4", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Meridian Seed", contactName = "Jordan Brooks", email = "jordan@meridianseed.vc",
                role = "Managing Partner", websiteUrl = "https://meridianseed.vc",
                industryFocus = "Developer Tools", pastInvestments = "Supabase, Fly.io",
                checkSizeRange = "$150K–$400K", geography = "US",
                fitScore = 91, fitRationale = "Invests exclusively in bottom-up developer tools.",
                stageId = "demo_st_seed_3", commitmentStatus = CommitmentStatus.SOFT.name,
                commitmentAmount = 200_000.0, responseStatus = ResponseStatus.POSITIVE.name,
                notesSummary = "Loved live CI triage demo. Partner call scheduled tomorrow.",
                sourceLabel = "AI Match", lastContactedAt = tsDaysAgo(4), repliedAt = tsDaysAgo(3),
                createdAt = tsDaysAgo(24), updatedAt = tsDaysAgo(1)
            ),
            Investor(
                id = "demo_inv_5", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Helix Ventures", contactName = "Priya Rao", email = "priya@helixvc.com",
                role = "Partner", websiteUrl = "https://helixvc.com",
                industryFocus = "AI Infrastructure", pastInvestments = "Weights & Biases, Modal",
                checkSizeRange = "$300K–$1M", geography = "US",
                fitScore = 89, fitRationale = "Deep infra conviction with hands-on GTM support.",
                stageId = "demo_st_seed_1", commitmentStatus = CommitmentStatus.NONE.name,
                commitmentAmount = 0.0, responseStatus = ResponseStatus.AWAITING.name,
                notesSummary = "Sent personalized Wave 1 deck note; awaiting reply.",
                sourceLabel = "AI Match", lastContactedAt = tsDaysAgo(8),
                createdAt = tsDaysAgo(18), updatedAt = tsDaysAgo(8)
            ),
            Investor(
                id = "demo_inv_6", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Cascade Partners", contactName = "Liam O'Connor", email = "liam@cascadepartners.vc",
                role = "Vice President", websiteUrl = "https://cascadepartners.vc",
                industryFocus = "Cloud, Security", pastInvestments = "Snyk, Tailscale",
                checkSizeRange = "$250K–$750K", geography = "US & EU",
                fitScore = 85, fitRationale = "Security + DevOps overlap fits deploy guardrails.",
                stageId = "demo_st_seed_1", commitmentStatus = CommitmentStatus.NONE.name,
                commitmentAmount = 0.0, responseStatus = ResponseStatus.AWAITING.name,
                notesSummary = "Opened deck twice after outreach; no reply yet.",
                sourceLabel = "CSV Import", lastContactedAt = tsDaysAgo(11),
                createdAt = tsDaysAgo(20), updatedAt = tsDaysAgo(11)
            ),
            Investor(
                id = "demo_inv_7", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Harbor Angel Group", contactName = "Sophia Kim", email = "sophia@harborangels.co",
                role = "Syndicate Lead", websiteUrl = "https://harborangels.co",
                industryFocus = "SaaS, AI", pastInvestments = "Notion, Figma",
                checkSizeRange = "$100K–$300K", geography = "US",
                fitScore = 82, fitRationale = "Fast-moving syndicate of ex-Staff engineers.",
                stageId = "demo_st_seed_1", commitmentStatus = CommitmentStatus.NONE.name,
                commitmentAmount = 0.0, responseStatus = ResponseStatus.OOO.name,
                notesSummary = "Out of office until Monday.",
                sourceLabel = "NFC Scan", lastContactedAt = tsDaysAgo(7), repliedAt = tsDaysAgo(6),
                createdAt = tsDaysAgo(15), updatedAt = tsDaysAgo(6)
            ),
            Investor(
                id = "demo_inv_8", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Kestrel Capital", contactName = "Noah Fischer", email = "noah@kestrel.vc",
                role = "Partner", websiteUrl = "https://kestrel.vc",
                industryFocus = "Enterprise AI", pastInvestments = "Datadog, Grafana",
                checkSizeRange = "$500K–$2M", geography = "EU",
                fitScore = 84, fitRationale = "Strong European enterprise distribution.",
                stageId = "demo_st_seed_0", commitmentStatus = CommitmentStatus.NONE.name,
                commitmentAmount = 0.0, responseStatus = ResponseStatus.NONE.name,
                notesSummary = "Queued for Wave 2 outreach campaign.",
                sourceLabel = "AI Match",
                createdAt = tsDaysAgo(6), updatedAt = tsDaysAgo(6)
            ),
            Investor(
                id = "demo_inv_9", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                firmName = "Summit Peak VC", contactName = "Owen Grant", email = "owen@summitpeak.vc",
                role = "Partner", websiteUrl = "https://summitpeak.vc",
                industryFocus = "Consumer, Fintech", pastInvestments = "Robinhood, Chime",
                checkSizeRange = "$500K–$1M", geography = "US",
                fitScore = 54, fitRationale = "Mostly consumer fintech; outside core DevTools thesis.",
                stageId = "demo_st_seed_6", commitmentStatus = CommitmentStatus.NONE.name,
                commitmentAmount = 0.0, responseStatus = ResponseStatus.PASS.name,
                notesSummary = "Polite pass — doesn't invest in developer tools.",
                sourceLabel = "Manual", lastContactedAt = tsDaysAgo(14), repliedAt = tsDaysAgo(12),
                createdAt = tsDaysAgo(22), updatedAt = tsDaysAgo(12)
            ),
            Investor(
                id = "demo_inv_10", userId = DEMO_USER_ID, projectId = "demo_proj_bridge",
                firmName = "Operator Guild", contactName = "Amara Okafor", email = "amara@operatorguild.co",
                role = "Lead Angel", websiteUrl = "https://operatorguild.co",
                industryFocus = "DevTools, Infra", pastInvestments = "Railway, Neon",
                checkSizeRange = "$100K–$250K", geography = "Global",
                fitScore = 94, fitRationale = "Former VP Eng bringing instant design partner intros.",
                stageId = "demo_st_bridge_5", commitmentStatus = CommitmentStatus.WIRED.name,
                commitmentAmount = 250_000.0, responseStatus = ResponseStatus.POSITIVE.name,
                notesSummary = "Closed early and led pre-seed.",
                sourceLabel = "Warm Intro", lastContactedAt = tsDaysAgo(60), repliedAt = tsDaysAgo(58),
                createdAt = tsDaysAgo(80), updatedAt = tsDaysAgo(40)
            ),
            Investor(
                id = "demo_inv_11", userId = DEMO_USER_ID, projectId = "demo_proj_bridge",
                firmName = "FirstSpark Micro", contactName = "Lucas Meyer", email = "lucas@firstspark.vc",
                role = "Managing Director", websiteUrl = "https://firstspark.vc",
                industryFocus = "AI SaaS", pastInvestments = "PostHog, Resend",
                checkSizeRange = "$150K–$400K", geography = "EU & US",
                fitScore = 90, fitRationale = "Writes first checks into high-velocity solo founders.",
                stageId = "demo_st_bridge_5", commitmentStatus = CommitmentStatus.COMMITTED.name,
                commitmentAmount = 350_000.0, responseStatus = ResponseStatus.POSITIVE.name,
                notesSummary = "Pro-rata reserved for Seed.",
                sourceLabel = "AI Match", lastContactedAt = tsDaysAgo(55), repliedAt = tsDaysAgo(53),
                createdAt = tsDaysAgo(76), updatedAt = tsDaysAgo(35)
            ),
            Investor(
                id = "demo_inv_12", userId = DEMO_USER_ID, projectId = "demo_proj_bridge",
                firmName = "Vertex Angels", contactName = "Chloe Tan", email = "chloe@vertexangels.io",
                role = "Angel", websiteUrl = "https://vertexangels.io",
                industryFocus = "AI DevTools", pastInvestments = "Cursor, LangChain",
                checkSizeRange = "$50K–$150K", geography = "US",
                fitScore = 87, fitRationale = "Helpful advising on developer PLG motion.",
                stageId = "demo_st_bridge_4", commitmentStatus = CommitmentStatus.SOFT.name,
                commitmentAmount = 100_000.0, responseStatus = ResponseStatus.AWAITING.name,
                notesSummary = "Reviewing final SAFE paperwork.",
                sourceLabel = "Warm Intro", lastContactedAt = tsDaysAgo(6),
                createdAt = tsDaysAgo(65), updatedAt = tsDaysAgo(6)
            )
        )
    )

    private val stageEventsState = MutableStateFlow(
        listOf(
            StageEvent("demo_ev_1", DEMO_USER_ID, "demo_proj_seed", "demo_inv_1", "demo_st_seed_0", "demo_st_seed_1", "Contacted", tsDaysAgo(30)),
            StageEvent("demo_ev_2", DEMO_USER_ID, "demo_proj_seed", "demo_inv_1", "demo_st_seed_1", "demo_st_seed_2", "Replied", tsDaysAgo(27)),
            StageEvent("demo_ev_3", DEMO_USER_ID, "demo_proj_seed", "demo_inv_1", "demo_st_seed_2", "demo_st_seed_3", "Meeting", tsDaysAgo(22)),
            StageEvent("demo_ev_4", DEMO_USER_ID, "demo_proj_seed", "demo_inv_1", "demo_st_seed_3", "demo_st_seed_4", "Diligence", tsDaysAgo(16)),
            StageEvent("demo_ev_5", DEMO_USER_ID, "demo_proj_seed", "demo_inv_1", "demo_st_seed_4", "demo_st_seed_5", "Committed", tsDaysAgo(9)),
            StageEvent("demo_ev_6", DEMO_USER_ID, "demo_proj_seed", "demo_inv_2", "demo_st_seed_4", "demo_st_seed_5", "Committed", tsDaysAgo(7)),
            StageEvent("demo_ev_7", DEMO_USER_ID, "demo_proj_seed", "demo_inv_3", "demo_st_seed_3", "demo_st_seed_4", "Diligence", tsDaysAgo(4)),
            StageEvent("demo_ev_8", DEMO_USER_ID, "demo_proj_seed", "demo_inv_4", "demo_st_seed_2", "demo_st_seed_3", "Meeting", tsDaysAgo(3)),
            StageEvent("demo_ev_9", DEMO_USER_ID, "demo_proj_seed", "demo_inv_5", "demo_st_seed_0", "demo_st_seed_1", "Contacted", tsDaysAgo(8)),
            StageEvent("demo_ev_10", DEMO_USER_ID, "demo_proj_seed", "demo_inv_6", "demo_st_seed_0", "demo_st_seed_1", "Contacted", tsDaysAgo(11))
        )
    )

    private val campaignsState = MutableStateFlow(
        listOf(
            Campaign(
                id = "demo_camp_1", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                name = "Wave 1 · DevTools Seed Leads",
                subjectTemplate = "LumenOps ($68K MRR) × {{firm}}",
                bodyTemplate = "Hi {{first_name}}, loved {{thesis_hook}}. We're automating CI triage for 38 paying teams and raising our $2.5M Seed.",
                optOutLine = "Reply 'no thanks' anytime to opt out of future updates.",
                status = CampaignStatus.SENT.name, dailyCap = 50L, recipientCount = 7L,
                sentAt = tsDaysAgo(11), createdAt = tsDaysAgo(12), updatedAt = tsDaysAgo(11)
            ),
            Campaign(
                id = "demo_camp_2", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                name = "Wave 2 · EU & Infra Follow-On",
                subjectTemplate = "Autonomous CI guardrails — quick look?",
                bodyTemplate = "Hi {{first_name}}, sharing our seed memo ahead of closing the last $1.1M allocation.",
                optOutLine = "Reply 'no thanks' anytime to opt out of future updates.",
                status = CampaignStatus.DRAFT.name, dailyCap = 30L, recipientCount = 1L,
                createdAt = tsDaysAgo(2), updatedAt = tsDaysAgo(2)
            )
        )
    )

    private val recipientsState = MutableStateFlow(
        listOf(
            CampaignRecipient("demo_rec_1", DEMO_USER_ID, "demo_proj_seed", "demo_camp_1", "demo_inv_1", "Dana Lee", "Northstar Ventures", "dana@northstar.vc", "LumenOps ($68K MRR) × Northstar Ventures", "Hi Dana...", DeliveryStatus.DELIVERED.name, true, true, true, ResponseStatus.POSITIVE.name, tsDaysAgo(11), tsDaysAgo(11), tsDaysAgo(10), tsDaysAgo(10), "", tsDaysAgo(11), tsDaysAgo(10)),
            CampaignRecipient("demo_rec_2", DEMO_USER_ID, "demo_proj_seed", "demo_camp_1", "demo_inv_2", "Marcus Patel", "Signal Foundry", "marcus@signalfoundry.io", "LumenOps ($68K MRR) × Signal Foundry", "Hi Marcus...", DeliveryStatus.DELIVERED.name, true, true, true, ResponseStatus.POSITIVE.name, tsDaysAgo(11), tsDaysAgo(11), tsDaysAgo(10), tsDaysAgo(9), "", tsDaysAgo(11), tsDaysAgo(9)),
            CampaignRecipient("demo_rec_3", DEMO_USER_ID, "demo_proj_seed", "demo_camp_1", "demo_inv_3", "Elena Novak", "Relay Capital", "elena@relaycap.com", "LumenOps ($68K MRR) × Relay Capital", "Hi Elena...", DeliveryStatus.DELIVERED.name, true, true, true, ResponseStatus.QUESTION.name, tsDaysAgo(11), tsDaysAgo(10), tsDaysAgo(9), tsDaysAgo(8), "", tsDaysAgo(11), tsDaysAgo(8)),
            CampaignRecipient("demo_rec_4", DEMO_USER_ID, "demo_proj_seed", "demo_camp_1", "demo_inv_4", "Jordan Brooks", "Meridian Seed", "jordan@meridianseed.vc", "LumenOps ($68K MRR) × Meridian Seed", "Hi Jordan...", DeliveryStatus.DELIVERED.name, true, true, true, ResponseStatus.POSITIVE.name, tsDaysAgo(10), tsDaysAgo(9), tsDaysAgo(8), tsDaysAgo(7), "", tsDaysAgo(10), tsDaysAgo(7)),
            CampaignRecipient("demo_rec_5", DEMO_USER_ID, "demo_proj_seed", "demo_camp_1", "demo_inv_5", "Priya Rao", "Helix Ventures", "priya@helixvc.com", "LumenOps ($68K MRR) × Helix Ventures", "Hi Priya...", DeliveryStatus.DELIVERED.name, true, false, false, ResponseStatus.AWAITING.name, tsDaysAgo(8), tsDaysAgo(7), null, null, "", tsDaysAgo(8), tsDaysAgo(7)),
            CampaignRecipient("demo_rec_6", DEMO_USER_ID, "demo_proj_seed", "demo_camp_1", "demo_inv_6", "Liam O'Connor", "Cascade Partners", "liam@cascadepartners.vc", "LumenOps ($68K MRR) × Cascade Partners", "Hi Liam...", DeliveryStatus.DELIVERED.name, true, true, false, ResponseStatus.AWAITING.name, tsDaysAgo(11), tsDaysAgo(10), tsDaysAgo(9), null, "", tsDaysAgo(11), tsDaysAgo(9)),
            CampaignRecipient("demo_rec_7", DEMO_USER_ID, "demo_proj_seed", "demo_camp_1", "demo_inv_9", "Owen Grant", "Summit Peak VC", "owen@summitpeak.vc", "LumenOps ($68K MRR) × Summit Peak VC", "Hi Owen...", DeliveryStatus.DELIVERED.name, true, false, true, ResponseStatus.PASS.name, tsDaysAgo(14), tsDaysAgo(13), null, tsDaysAgo(12), "", tsDaysAgo(14), tsDaysAgo(12))
        )
    )

    private val meetingsState = MutableStateFlow(
        listOf(
            Meeting(
                id = "demo_mtg_1", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                investorId = "demo_inv_4", investorName = "Jordan Brooks", firmName = "Meridian Seed",
                title = "Partner Deep-Dive & Live Demo",
                startAtEpochMs = now + 22 * 3_600_000L, endAtEpochMs = now + 23 * 3_600_000L,
                attendees = "maya@lumenops.ai, jordan@meridianseed.vc",
                meetUrl = "https://meet.google.com/demo-lumen",
                status = MeetingStatus.SCHEDULED.name, outcome = "",
                preCallBrief = "Highlight 78% faster flake triage and NRR of 142%. Ask for lead/co-lead timeline.",
                notes = "Share live GitHub Actions replay repo.",
                createdAt = tsDaysAgo(3), updatedAt = tsDaysAgo(1)
            ),
            Meeting(
                id = "demo_mtg_2", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                investorId = "demo_inv_3", investorName = "Elena Novak", firmName = "Relay Capital",
                title = "Cohort Retention Review",
                startAtEpochMs = now + 52 * 3_600_000L, endAtEpochMs = now + 53 * 3_600_000L,
                attendees = "maya@lumenops.ai, elena@relaycap.com",
                meetUrl = "https://meet.google.com/demo-relay",
                status = MeetingStatus.SCHEDULED.name, outcome = "",
                preCallBrief = "Walk through Q3 retention curves and enterprise pipeline.",
                notes = "Prepare SOC2 readiness memo.",
                createdAt = tsDaysAgo(2), updatedAt = tsDaysAgo(1)
            ),
            Meeting(
                id = "demo_mtg_3", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                investorId = "demo_inv_1", investorName = "Dana Lee", firmName = "Northstar Ventures",
                title = "Closing & Wire Coordination",
                startAtEpochMs = now - 72 * 3_600_000L, endAtEpochMs = now - 71 * 3_600_000L,
                attendees = "maya@lumenops.ai, dana@northstar.vc",
                meetUrl = "",
                status = MeetingStatus.COMPLETED.name, outcome = "Committed $500K lead check (wired)",
                preCallBrief = "Confirm final SAFE cap and pro-rata terms.",
                notes = "Dana offered warm intros to 3 enterprise design partners.",
                createdAt = tsDaysAgo(10), updatedAt = tsDaysAgo(3)
            )
        )
    )

    private val tasksState = MutableStateFlow(
        listOf(
            FollowUpTask(
                id = "demo_task_1", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                investorId = "demo_inv_3", investorName = "Elena Novak",
                title = "Send Q3 cohort retention CSV to Relay Capital",
                dueAtEpochMs = now - 4 * 3_600_000L, priority = TaskPriority.HIGH.name,
                completed = false, notes = "Export anonymized team churn metrics.",
                createdAt = tsDaysAgo(2), updatedAt = tsDaysAgo(1)
            ),
            FollowUpTask(
                id = "demo_task_2", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                investorId = "demo_inv_5", investorName = "Priya Rao",
                title = "Follow up with Priya Rao (Helix Ventures) — 8d awaiting reply",
                dueAtEpochMs = now + 5 * 3_600_000L, priority = TaskPriority.HIGH.name,
                completed = false, notes = "Mention Northstar lead momentum.",
                createdAt = tsDaysAgo(1), updatedAt = tsDaysAgo(1)
            ),
            FollowUpTask(
                id = "demo_task_3", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                investorId = "demo_inv_4", investorName = "Jordan Brooks",
                title = "Rehearse CI triage demo before Meridian partner call",
                dueAtEpochMs = now + 18 * 3_600_000L, priority = TaskPriority.MEDIUM.name,
                completed = false, notes = "Keep product walkthrough under 7 minutes.",
                createdAt = tsDaysAgo(1), updatedAt = tsDaysAgo(1)
            ),
            FollowUpTask(
                id = "demo_task_4", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                investorId = "demo_inv_8", investorName = "Noah Fischer",
                title = "Draft personalized intro hook for Kestrel Capital",
                dueAtEpochMs = now + 72 * 3_600_000L, priority = TaskPriority.LOW.name,
                completed = false, notes = "Reference Grafana investment thesis.",
                createdAt = tsDaysAgo(1), updatedAt = tsDaysAgo(1)
            ),
            FollowUpTask(
                id = "demo_task_5", userId = DEMO_USER_ID, projectId = "demo_proj_seed",
                investorId = "demo_inv_1", investorName = "Dana Lee",
                title = "Confirm wire receipt with counsel",
                dueAtEpochMs = now - 48 * 3_600_000L, priority = TaskPriority.HIGH.name,
                completed = true, notes = "Verified $500K wire cleared.",
                createdAt = tsDaysAgo(5), updatedAt = tsDaysAgo(2)
            )
        )
    )

    private val notesState = MutableStateFlow(
        listOf(
            InvestorNote("demo_note_1", DEMO_USER_ID, "demo_proj_seed", "demo_inv_1", "Dana loved our 142% NRR and asked to join first board observer sync.", tsDaysAgo(10), tsDaysAgo(10)),
            InvestorNote("demo_note_2", DEMO_USER_ID, "demo_proj_seed", "demo_inv_3", "Focus diligence review on mid-market expansion motion and SOC2 roadmap.", tsDaysAgo(2), tsDaysAgo(2)),
            InvestorNote("demo_note_3", DEMO_USER_ID, "demo_proj_seed", "demo_inv_6", "Deck viewed twice from London IP — worth a crisp follow-up nudge.", tsDaysAgo(4), tsDaysAgo(4))
        )
    )

    private val advisorMessagesState = MutableStateFlow(
        listOf(
            AdvisorMessage("demo_msg_1", DEMO_USER_ID, "demo_proj_seed", AdvisorMode.DILIGENCE.name, AdvisorRole.USER.name, "How should I frame our 142% NRR on a Seed partner call?", tsDaysAgo(2)),
            AdvisorMessage("demo_msg_2", DEMO_USER_ID, "demo_proj_seed", AdvisorMode.DILIGENCE.name, AdvisorRole.MODEL.name, "Lead with the proof behind expansion: teams start on one flaky repo and expand to every CI workflow within 60 days. Pair 142% NRR with your 78% reduction in triage hours so partners see both durability and urgency.", tsDaysAgo(2))
        )
    )

    private val dncState = MutableStateFlow(
        listOf(
            DncEntry("demo_dnc_1", DEMO_USER_ID, "noreply@coldfund.example", "Out-of-thesis automated list", tsDaysAgo(15))
        )
    )

    private val profileState = MutableStateFlow<FounderProfile?>(
        FounderProfile(
            id = "main",
            userId = DEMO_USER_ID,
            fullName = DEMO_DISPLAY_NAME,
            title = "Founder & CEO",
            company = "LumenOps AI",
            email = DEMO_EMAIL,
            phone = "+1 415 555 0148",
            websiteUrl = "https://lumenops.ai",
            pitchDeckUrl = "https://lumenops.ai/seed-deck",
            linkedinHandle = "in/mayachen-ai",
            xHandle = "@mayachen_ai",
            location = "San Francisco, CA",
            tagline = "Autonomous CI triage & deploy guardrails for lean eng teams",
            selectedCardDesignId = "zest_signature",
            showQrOnCard = true,
            nfcChipEnabled = true,
            onboardingCompleted = false,
            createdAt = tsDaysAgo(40),
            updatedAt = tsDaysAgo(1)
        )
    )

    override fun observeProjects(): Flow<List<Project>> = projectsState.asStateFlow()
    override fun observeStages(): Flow<List<PipelineStage>> = stagesState.asStateFlow()
    override fun observeInvestors(): Flow<List<Investor>> = investorsState.asStateFlow()
    override fun observeStageEvents(): Flow<List<StageEvent>> = stageEventsState.asStateFlow()
    override fun observeCampaigns(): Flow<List<Campaign>> = campaignsState.asStateFlow()
    override fun observeRecipients(): Flow<List<CampaignRecipient>> = recipientsState.asStateFlow()
    override fun observeMeetings(): Flow<List<Meeting>> = meetingsState.asStateFlow()
    override fun observeTasks(): Flow<List<FollowUpTask>> = tasksState.asStateFlow()
    override fun observeNotes(): Flow<List<InvestorNote>> = notesState.asStateFlow()
    override fun observeAdvisorMessages(): Flow<List<AdvisorMessage>> = advisorMessagesState.asStateFlow()
    override fun observeDnc(): Flow<List<DncEntry>> = dncState.asStateFlow()
    override fun observeProfile(): Flow<FounderProfile?> = profileState.asStateFlow()

    override suspend fun createProject(
        name: String, roundType: String, targetRaise: Double, currency: String,
        industryFocus: String, stage: String, geography: String,
        thesisSummary: String, tractionSummary: String, followUpSlaDays: Long
    ): Result<String> {
        val projId = newId("demo_proj")
        val ts = Timestamp.now()
        projectsState.update {
            it + Project(
                id = projId, userId = DEMO_USER_ID, name = name.trim(),
                roundType = roundType.trim().ifEmpty { "Seed" }, targetRaise = targetRaise.coerceAtLeast(0.0),
                currency = currency.trim().ifEmpty { "USD" }, industryFocus = industryFocus.trim(),
                stage = stage.trim().ifEmpty { roundType }, geography = geography.trim().ifEmpty { "Global" },
                thesisSummary = thesisSummary.trim(), tractionSummary = tractionSummary.trim(),
                followUpSlaDays = followUpSlaDays.coerceIn(1L, 90L), createdAt = ts, updatedAt = ts
            )
        }
        val defs = listOf(
            Triple("Target", StageKind.OPEN, "violet"), Triple("Contacted", StageKind.OPEN, "cyan"),
            Triple("Replied", StageKind.OPEN, "amber"), Triple("Meeting", StageKind.OPEN, "violet"),
            Triple("Diligence", StageKind.OPEN, "cyan"), Triple("Committed", StageKind.WON, "green"),
            Triple("Passed", StageKind.LOST, "red")
        )
        stagesState.update { current ->
            current + defs.mapIndexed { i, (label, kind, color) ->
                PipelineStage(
                    id = newId("demo_st"), userId = DEMO_USER_ID, projectId = projId,
                    label = label, position = i.toLong(), kind = kind.name, colorToken = color,
                    createdAt = ts, updatedAt = ts
                )
            }
        }
        return Result.success(projId)
    }

    override suspend fun updateProjectMemo(projectId: String, memo: String): Result<Unit> {
        projectsState.update { list -> list.map { if (it.id == projectId) it.copy(investmentMemo = memo, updatedAt = Timestamp.now()) else it } }
        return Result.success(Unit)
    }

    override suspend fun updateProjectDetails(project: Project): Result<Unit> {
        projectsState.update { list -> list.map { if (it.id == project.id) project.copy(updatedAt = Timestamp.now()) else it } }
        return Result.success(Unit)
    }

    override suspend fun setProjectArchived(projectId: String, archived: Boolean): Result<Unit> {
        projectsState.update { list ->
            list.map { if (it.id == projectId) it.copy(archived = archived, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteProjectCascade(projectId: String): Result<Unit> {
        projectsState.update { list -> list.filterNot { it.id == projectId } }
        stagesState.update { list -> list.filterNot { it.projectId == projectId } }
        investorsState.update { list -> list.filterNot { it.projectId == projectId } }
        stageEventsState.update { list -> list.filterNot { it.projectId == projectId } }
        campaignsState.update { list -> list.filterNot { it.projectId == projectId } }
        recipientsState.update { list -> list.filterNot { it.projectId == projectId } }
        meetingsState.update { list -> list.filterNot { it.projectId == projectId } }
        tasksState.update { list -> list.filterNot { it.projectId == projectId } }
        notesState.update { list -> list.filterNot { it.projectId == projectId } }
        advisorMessagesState.update { list -> list.filterNot { it.projectId == projectId } }
        return Result.success(Unit)
    }

    override suspend fun addStage(projectId: String, label: String, position: Long, kind: StageKind, colorToken: String): Result<Unit> {
        stagesState.update {
            it + PipelineStage(
                id = newId("demo_st"), userId = DEMO_USER_ID, projectId = projectId,
                label = label.trim(), position = position, kind = kind.name, colorToken = colorToken,
                createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    override suspend fun updateStage(stageId: String, label: String, position: Long, kind: StageKind, archived: Boolean): Result<Unit> {
        stagesState.update { list ->
            list.map { if (it.id == stageId) it.copy(label = label.trim(), position = position, kind = kind.name, archived = archived, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun reorderStages(ordered: List<PipelineStage>): Result<Unit> {
        val posMap = ordered.mapIndexed { idx, s -> s.id to idx.toLong() }.toMap()
        stagesState.update { list ->
            list.map { st -> posMap[st.id]?.let { st.copy(position = it, updatedAt = Timestamp.now()) } ?: st }
        }
        return Result.success(Unit)
    }

    override suspend fun addInvestor(investor: Investor, toStageLabel: String): Result<String> {
        val id = newId("demo_inv")
        val ts = Timestamp.now()
        investorsState.update { it + investor.copy(id = id, userId = DEMO_USER_ID, createdAt = ts, updatedAt = ts) }
        stageEventsState.update {
            it + StageEvent(newId("demo_ev"), DEMO_USER_ID, investor.projectId, id, "", investor.stageId, toStageLabel, ts)
        }
        return Result.success(id)
    }

    override suspend fun moveInvestorStage(investor: Investor, toStage: PipelineStage): Result<Unit> {
        if (investor.stageId == toStage.id) return Result.success(Unit)
        val ts = Timestamp.now()
        investorsState.update { list -> list.map { if (it.id == investor.id) it.copy(stageId = toStage.id, updatedAt = ts) else it } }
        stageEventsState.update {
            it + StageEvent(newId("demo_ev"), DEMO_USER_ID, investor.projectId, investor.id, investor.stageId, toStage.id, toStage.label, ts)
        }
        return Result.success(Unit)
    }

    override suspend fun updateInvestorCommitment(investorId: String, status: CommitmentStatus, amount: Double): Result<Unit> {
        investorsState.update { list ->
            list.map { if (it.id == investorId) it.copy(commitmentStatus = status.name, commitmentAmount = amount.coerceAtLeast(0.0), updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun updateInvestorResponse(investorId: String, status: ResponseStatus): Result<Unit> {
        val isReply = status in listOf(ResponseStatus.POSITIVE, ResponseStatus.QUESTION, ResponseStatus.PASS, ResponseStatus.OOO)
        investorsState.update { list ->
            list.map {
                if (it.id == investorId) it.copy(responseStatus = status.name, repliedAt = if (isReply) Timestamp.now() else it.repliedAt, updatedAt = Timestamp.now())
                else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun updateInvestorDnc(investorId: String, email: String, dnc: Boolean): Result<Unit> {
        investorsState.update { list -> list.map { if (it.id == investorId) it.copy(doNotContact = dnc, updatedAt = Timestamp.now()) else it } }
        if (dnc && email.isNotBlank()) {
            dncState.update { it + DncEntry(newId("demo_dnc"), DEMO_USER_ID, email.lowercase(), "Marked DNC from pipeline", Timestamp.now()) }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteInvestor(investorId: String): Result<Unit> {
        investorsState.update { list -> list.filterNot { it.id == investorId } }
        return Result.success(Unit)
    }

    override suspend fun updateInvestor(investor: Investor): Result<Unit> {
        investorsState.update { list ->
            list.map { if (it.id == investor.id) investor.copy(updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun createCampaignWithRecipients(
        projectId: String, name: String, subjectTemplate: String, bodyTemplate: String,
        optOutLine: String, dailyCap: Long, drafts: List<Pair<Investor, Pair<String, String>>>, markSent: Boolean
    ): Result<String> {
        val campId = newId("demo_camp")
        val ts = Timestamp.now()
        campaignsState.update {
            it + Campaign(
                id = campId, userId = DEMO_USER_ID, projectId = projectId, name = name,
                subjectTemplate = subjectTemplate, bodyTemplate = bodyTemplate, optOutLine = optOutLine,
                status = if (markSent) CampaignStatus.SENT.name else CampaignStatus.DRAFT.name,
                dailyCap = dailyCap, recipientCount = drafts.size.toLong(),
                sentAt = if (markSent) ts else null, createdAt = ts, updatedAt = ts
            )
        }
        val newRecs = drafts.map { (inv, pair) ->
            CampaignRecipient(
                id = newId("demo_rec"), userId = DEMO_USER_ID, projectId = projectId, campaignId = campId,
                investorId = inv.id, investorName = inv.contactName.ifEmpty { inv.firmName },
                firmName = inv.firmName, email = inv.email, renderedSubject = pair.first, renderedBody = pair.second,
                deliveryStatus = if (markSent) DeliveryStatus.DELIVERED.name else DeliveryStatus.DRAFT.name,
                responseStatus = if (markSent) ResponseStatus.AWAITING.name else ResponseStatus.NONE.name,
                sentAt = if (markSent) ts else null, createdAt = ts, updatedAt = ts
            )
        }
        recipientsState.update { it + newRecs }
        if (markSent) {
            val touched = drafts.map { it.first.id }.toSet()
            investorsState.update { list ->
                list.map { if (it.id in touched) it.copy(responseStatus = ResponseStatus.AWAITING.name, lastContactedAt = ts, updatedAt = ts) else it }
            }
        }
        return Result.success(campId)
    }

    override suspend fun updateRecipientTracking(
        recipient: CampaignRecipient, deliveryStatus: DeliveryStatus?, opened: Boolean?, clicked: Boolean?, responseStatus: ResponseStatus?
    ): Result<Unit> {
        val ts = Timestamp.now()
        recipientsState.update { list ->
            list.map { r ->
                if (r.id != recipient.id) r else {
                    val isReply = responseStatus in listOf(ResponseStatus.POSITIVE, ResponseStatus.QUESTION, ResponseStatus.PASS, ResponseStatus.OOO)
                    r.copy(
                        deliveryStatus = when {
                            responseStatus == ResponseStatus.BOUNCED -> DeliveryStatus.BOUNCED.name
                            deliveryStatus != null -> deliveryStatus.name
                            else -> r.deliveryStatus
                        },
                        opened = opened ?: if (clicked == true || isReply) true else r.opened,
                        clicked = clicked ?: r.clicked,
                        replied = if (isReply) true else r.replied,
                        responseStatus = responseStatus?.name ?: r.responseStatus,
                        openedAt = if (opened == true || clicked == true || isReply) ts else r.openedAt,
                        clickedAt = if (clicked == true) ts else r.clickedAt,
                        repliedAt = if (isReply) ts else r.repliedAt,
                        updatedAt = ts
                    )
                }
            }
        }
        responseStatus?.let { st ->
            val isReply = st in listOf(ResponseStatus.POSITIVE, ResponseStatus.QUESTION, ResponseStatus.PASS, ResponseStatus.OOO)
            investorsState.update { list ->
                list.map { if (it.id == recipient.investorId) it.copy(responseStatus = st.name, repliedAt = if (isReply) ts else it.repliedAt, updatedAt = ts) else it }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun addMeeting(meeting: Meeting): Result<String> {
        val id = newId("demo_mtg")
        val ts = Timestamp.now()
        meetingsState.update { it + meeting.copy(id = id, userId = DEMO_USER_ID, createdAt = ts, updatedAt = ts) }
        return Result.success(id)
    }

    override suspend fun updateMeetingOutcome(meetingId: String, status: MeetingStatus, outcome: String, notes: String): Result<Unit> {
        meetingsState.update { list -> list.map { if (it.id == meetingId) it.copy(status = status.name, outcome = outcome, notes = notes, updatedAt = Timestamp.now()) else it } }
        return Result.success(Unit)
    }

    override suspend fun addTask(task: FollowUpTask): Result<String> {
        val id = newId("demo_task")
        val ts = Timestamp.now()
        tasksState.update { it + task.copy(id = id, userId = DEMO_USER_ID, completed = false, createdAt = ts, updatedAt = ts) }
        return Result.success(id)
    }

    override suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        tasksState.update { list -> list.map { if (it.id == taskId) it.copy(completed = completed, updatedAt = Timestamp.now()) else it } }
        return Result.success(Unit)
    }

    override suspend fun snoozeTask(taskId: String, newDueMs: Long): Result<Unit> {
        tasksState.update { list -> list.map { if (it.id == taskId) it.copy(dueAtEpochMs = newDueMs, updatedAt = Timestamp.now()) else it } }
        return Result.success(Unit)
    }

    override suspend fun updateTaskSchedule(taskId: String, dueAtEpochMs: Long, priority: TaskPriority, notes: String): Result<Unit> {
        tasksState.update { list -> list.map { if (it.id == taskId) it.copy(dueAtEpochMs = dueAtEpochMs, priority = priority.name, notes = notes, updatedAt = Timestamp.now()) else it } }
        return Result.success(Unit)
    }

    override suspend fun deleteTask(taskId: String): Result<Unit> {
        tasksState.update { list -> list.filterNot { it.id == taskId } }
        return Result.success(Unit)
    }

    override suspend fun addNote(projectId: String, investorId: String, body: String): Result<Unit> {
        val ts = Timestamp.now()
        notesState.update { it + InvestorNote(newId("demo_note"), DEMO_USER_ID, projectId, investorId, body.trim(), ts, ts) }
        return Result.success(Unit)
    }

    override suspend fun addAdvisorMessage(projectId: String, mode: AdvisorMode, role: AdvisorRole, content: String): Result<Unit> {
        advisorMessagesState.update { it + AdvisorMessage(newId("demo_msg"), DEMO_USER_ID, projectId, mode.name, role.name, content.trim(), Timestamp.now()) }
        return Result.success(Unit)
    }

    override suspend fun addDncEntry(email: String, reason: String): Result<Unit> {
        dncState.update { it + DncEntry(newId("demo_dnc"), DEMO_USER_ID, email.trim().lowercase(), reason.trim(), Timestamp.now()) }
        return Result.success(Unit)
    }

    override suspend fun removeDncEntry(dncId: String): Result<Unit> {
        dncState.update { list -> list.filterNot { it.id == dncId } }
        return Result.success(Unit)
    }

    override suspend fun bulkImportInvestors(investors: List<Investor>, entryStage: PipelineStage): Result<Int> {
        val ts = Timestamp.now()
        val mapped = investors.filter { it.firmName.isNotBlank() }.map {
            it.copy(id = newId("demo_inv"), userId = DEMO_USER_ID, stageId = entryStage.id, sourceLabel = "CSV Import", createdAt = ts, updatedAt = ts)
        }
        investorsState.update { it + mapped }
        return Result.success(mapped.size)
    }

    override suspend fun upsertProfile(profile: FounderProfile): Result<Unit> {
        profileState.value = profile.copy(
            id = "main",
            userId = DEMO_USER_ID,
            selectedCardDesignId = safeCardDesignId(profile.selectedCardDesignId),
            updatedAt = Timestamp.now()
        )
        return Result.success(Unit)
    }

    override suspend fun deleteAllUserData(): Result<Unit> {
        projectsState.value = emptyList()
        stagesState.value = emptyList()
        investorsState.value = emptyList()
        stageEventsState.value = emptyList()
        campaignsState.value = emptyList()
        recipientsState.value = emptyList()
        meetingsState.value = emptyList()
        tasksState.value = emptyList()
        notesState.value = emptyList()
        advisorMessagesState.value = emptyList()
        dncState.value = emptyList()
        profileState.value = null
        return Result.success(Unit)
    }
}
