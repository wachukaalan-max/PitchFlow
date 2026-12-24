package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.GmailAuthHelper
import com.example.core.GmailAuthOutcome
import com.example.core.findActivity
import com.example.data.AsyncUiState
import com.example.data.Campaign
import com.example.data.CampaignRecipient
import com.example.data.DeliveryStatus
import com.example.data.DncEntry
import com.example.data.FounderPreferences
import com.example.data.GmailMessageRecord
import kotlinx.coroutines.launch
import com.example.data.Investor
import com.example.data.Project
import com.example.data.ResponseStatus
import com.example.data.safeDeliveryStatus
import com.example.data.safeResponseStatus
import com.example.ui.components.LiquidGlassSheetDefaults
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestEmptyState
import com.example.ui.components.ZestFilterPill
import com.example.ui.components.ZestOutlinedPillButton
import com.example.ui.components.ZestPillButton
import com.example.ui.components.ZestStatusBadge
import com.example.ui.components.responseStatusVisuals
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestSuccessSoft
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestSurface2

private data class QueueDraft(
    val investor: Investor,
    val subject: String,
    val body: String
)

private enum class QueueItemState { QUEUED, SENT, SKIPPED }
private enum class OutreachSubTab { TRACKING, SEND_QUEUE, LIVE_GMAIL }

private fun stripLegacyTokens(raw: String): String = raw
    .replace("{{first_name}}", "")
    .replace("{{firm}}", "your firm")
    .replace("{{project_name}}", "our venture")
    .replace("{{thesis_hook}}", "your recent focus")
    .replace(Regex("\\s{2,}"), " ")
    .trim()

private fun assemblePersonalizedBody(
    greeting: String,
    hook: String,
    useAutoInvestorHook: Boolean,
    pitch: String,
    cta: String,
    signOff: String,
    inv: Investor,
    project: Project
): String {
    val firstName = inv.contactName.trim().substringBefore(" ").ifEmpty { "there" }
    val autoHook = inv.pastInvestments.split(",").firstOrNull()?.trim()
        ?.takeIf { it.isNotEmpty() }?.let { "I noticed your backing of $it" }
        ?: "I noticed your focus on ${inv.industryFocus.ifEmpty { project.industryFocus.ifEmpty { "our space" } }}"
    val greetingLine = "${greeting.trim().ifEmpty { "Hi" }} $firstName,"
    val effectiveHook = if (useAutoInvestorHook || hook.isBlank()) autoHook else hook.trim()
    val effectivePitch = pitch.trim().ifEmpty {
        "We're building ${project.name} and believe it's a strong fit for ${inv.firmName}."
    }
    return buildList {
        add(greetingLine)
        add("")
        add(listOf(effectiveHook.trimEnd('.') + ".", effectivePitch).filter { it.isNotBlank() }.joinToString(" "))
        if (cta.isNotBlank()) {
            add("")
            add(cta.trim())
        }
        if (signOff.isNotBlank()) {
            add("")
            add(signOff.trim())
        }
    }.joinToString("\n")
}

private fun launchSingleEmailDraft(context: Context, email: String, subject: String, body: String) {
    val gmailIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:${Uri.encode(email)}")
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        setPackage("com.google.android.gm")
    }
    val openedGmail = runCatching { context.startActivity(gmailIntent) }.isSuccess
    if (!openedGmail) {
        val fallback = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(email)}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching { context.startActivity(Intent.createChooser(fallback, "Open Draft in Email App")) }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun OutreachScreen(
    activeProject: Project?,
    investors: List<Investor>,
    campaigns: List<Campaign>,
    recipients: List<CampaignRecipient>,
    dncEntries: List<DncEntry>,
    gmailMessages: List<GmailMessageRecord> = emptyList(),
    gmailSyncing: Boolean = false,
    gmailDraftReplyState: AsyncUiState<Pair<String, String>> = AsyncUiState.Idle,
    preferences: FounderPreferences,
    userEmail: String = "",
    founderName: String = "Founder",
    draftTemplateState: AsyncUiState<Pair<String, String>>,
    preselectedInvestorIds: Set<String> = emptySet(),
    onConsumePreselected: () -> Unit = {},
    onGenerateTemplate: (Project, String) -> Unit,
    onClearDraftState: () -> Unit,
    onConnectGmailAuthorized: (token: String, email: String) -> Unit = { _, _ -> },
    onConnectGmailToken: (String) -> Unit = {},
    onSyncGmail: () -> Unit = {},
    onDisconnectGmail: () -> Unit = {},
    onDraftGmailReply: (GmailMessageRecord) -> Unit = {},
    onClearGmailReplyState: () -> Unit = {},
    onSendGmailEmail: (to: String, subject: String, body: String, threadId: String) -> Unit = { _, _, _, _ -> },
    onLaunchCampaign: (
        projectId: String,
        name: String,
        subjectTemplate: String,
        bodyTemplate: String,
        optOutLine: String,
        dailyCap: Long,
        targetInvestors: List<Investor>,
        markSent: Boolean
    ) -> Unit,
    onUpdateRecipient: (
        recipient: CampaignRecipient,
        deliveryStatus: DeliveryStatus?,
        opened: Boolean?,
        clicked: Boolean?,
        responseStatus: ResponseStatus?
    ) -> Unit,
    onCreateProject: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(if (campaigns.isEmpty()) OutreachSubTab.SEND_QUEUE else OutreachSubTab.TRACKING) }
    var replyTargetMessage by remember { mutableStateOf<GmailMessageRecord?>(null) }
    var gmailAuthBusy by remember { mutableStateOf(false) }
    var gmailAuthError by remember { mutableStateOf<String?>(null) }

    val loginEmail = userEmail.trim().ifBlank { preferences.gmailConnectedEmail }
    val gmailResolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { res ->
        gmailAuthBusy = false
        if (res.resultCode == Activity.RESULT_OK && activity != null) {
            when (val parsed = GmailAuthHelper.parseAuthorizationResult(activity, res.data, loginEmail)) {
                is GmailAuthOutcome.Authorized -> {
                    gmailAuthError = null
                    onConnectGmailAuthorized(parsed.accessToken, parsed.email)
                }
                is GmailAuthOutcome.Failed -> gmailAuthError = parsed.message
                is GmailAuthOutcome.ResolutionRequired -> gmailAuthError = "Additional Gmail consent required."
            }
        } else {
            gmailAuthError = "Gmail access was cancelled."
        }
    }

    fun startGoogleGmailAuth() {
        val act = activity ?: run {
            gmailAuthError = "Unable to start Gmail authorization without an Activity."
            return
        }
        gmailAuthBusy = true
        gmailAuthError = null
        scope.launch {
            when (val outcome = GmailAuthHelper.authorizeForAccount(act, loginEmail)) {
                is GmailAuthOutcome.Authorized -> {
                    gmailAuthBusy = false
                    onConnectGmailAuthorized(outcome.accessToken, outcome.email)
                }
                is GmailAuthOutcome.ResolutionRequired -> {
                    runCatching {
                        gmailResolutionLauncher.launch(IntentSenderRequest.Builder(outcome.pendingIntent).build())
                    }.onFailure { err ->
                        gmailAuthBusy = false
                        gmailAuthError = err.localizedMessage ?: "Couldn't open Google Gmail consent."
                    }
                }
                is GmailAuthOutcome.Failed -> {
                    gmailAuthBusy = false
                    gmailAuthError = outcome.message
                }
            }
        }
    }

    var campaignName by remember(activeProject?.id) {
        mutableStateOf("${activeProject?.name ?: "Raise"} Wave ${campaigns.size + 1}")
    }
    var subject by remember(activeProject?.id) {
        mutableStateOf("Quick intro — ${activeProject?.name ?: "Pitch"}")
    }
    var greeting by remember { mutableStateOf("Hi") }
    var useAutoInvestorHook by remember { mutableStateOf(true) }
    var hook by remember { mutableStateOf("") }
    var pitch by remember(activeProject?.id) {
        val projName = activeProject?.name ?: "our startup"
        val summary = activeProject?.thesisSummary?.trim().orEmpty()
        mutableStateOf(
            if (summary.isNotBlank()) "We're building $projName — $summary"
            else "I'm building $projName and think it could be a strong fit for your fund."
        )
    }
    var cta by remember {
        mutableStateOf("Would love to share our 6-slide deck if you're taking a look.")
    }
    var signOff by remember(founderName) {
        mutableStateOf("Best,\n${founderName.trim().ifBlank { "Founder" }}")
    }

    var selectedIds by remember(investors.size) {
        val dncEmails = dncEntries.map { it.email.lowercase() }.toSet()
        mutableStateOf(
            investors
                .filter { !it.doNotContact && it.email.lowercase() !in dncEmails && safeResponseStatus(it.responseStatus) == ResponseStatus.NONE }
                .take(preferences.dailySendLimit)
                .map { it.id }
                .toSet()
        )
    }
    var showSendQueueSheet by remember { mutableStateOf(false) }

    LaunchedEffect(preselectedInvestorIds) {
        if (preselectedInvestorIds.isNotEmpty()) {
            selectedIds = preselectedInvestorIds
            activeTab = OutreachSubTab.SEND_QUEUE
            onConsumePreselected()
        }
    }

    LaunchedEffect(draftTemplateState) {
        if (draftTemplateState is AsyncUiState.Success) {
            val cleanSubj = draftTemplateState.data.first
                .replace("{{project_name}}", activeProject?.name ?: "our startup")
                .trim()
            subject = cleanSubj.ifBlank { subject }
            val paragraphs = draftTemplateState.data.second
                .split(Regex("\\n\\s*\\n"))
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val contentParagraphs = paragraphs.filterNot { p ->
                p.startsWith("Hi ", ignoreCase = true) ||
                    p.startsWith("Hello ", ignoreCase = true) ||
                    p.startsWith("Best", ignoreCase = true) ||
                    p.startsWith("Thanks", ignoreCase = true) ||
                    p.startsWith("Cheers", ignoreCase = true)
            }
            if (contentParagraphs.isNotEmpty()) {
                pitch = stripLegacyTokens(contentParagraphs.first())
                if (contentParagraphs.size >= 2) {
                    cta = stripLegacyTokens(contentParagraphs.last())
                }
            }
            onClearDraftState()
        }
    }

    if (activeProject == null) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
            ZestEmptyState(
                icon = Icons.Rounded.MarkEmailRead,
                title = "Create a project to launch outreach",
                description = "Set up your fundraising project to draft AI 1-to-1 email queues and track opens, clicks, and replies.",
                actionText = "Create Project",
                onAction = onCreateProject
            )
        }
        return
    }

    val dncSet = remember(dncEntries) { dncEntries.map { it.email.lowercase() }.toSet() }
    val eligibleCount = investors.count { it.id in selectedIds && !it.doNotContact && it.email.lowercase() !in dncSet }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZestFilterPill("Tracking (${recipients.size})", activeTab == OutreachSubTab.TRACKING, { activeTab = OutreachSubTab.TRACKING })
            ZestFilterPill("1:1 Send Queue", activeTab == OutreachSubTab.SEND_QUEUE, { activeTab = OutreachSubTab.SEND_QUEUE })
            ZestFilterPill(
                label = "Live Gmail (${gmailMessages.size})",
                selected = activeTab == OutreachSubTab.LIVE_GMAIL,
                onClick = { activeTab = OutreachSubTab.LIVE_GMAIL },
                testTag = "outreach_live_gmail_tab"
            )
        }

        if (activeTab == OutreachSubTab.LIVE_GMAIL) {
            val isConnected = preferences.gmailAccessToken.isNotBlank()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ZestCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isConnected) "Gmail Connected" else "Connect Live Gmail Inbox",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ZestInk
                                )
                                Text(
                                    text = if (isConnected) {
                                        preferences.gmailConnectedEmail.ifBlank { loginEmail.ifBlank { "Google account linked" } }
                                    } else if (loginEmail.isNotBlank()) {
                                        "Connect your login account ($loginEmail) to sync replies live & let AI Autopilot score threads."
                                    } else {
                                        "Authorize your signed-in Google account to sync investor replies live."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZestInk2
                                )
                            }
                            if (isConnected) {
                                ZestStatusBadge("LIVE", ZestSuccessSoft, ZestSuccess)
                            }
                        }
                        if (gmailAuthError != null) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ZestDangerSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = gmailAuthError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZestDanger,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (isConnected) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ZestPillButton(
                                    text = if (gmailSyncing) "Syncing…" else "Sync Inbox",
                                    icon = Icons.Rounded.Refresh,
                                    enabled = !gmailSyncing,
                                    onClick = onSyncGmail,
                                    modifier = Modifier.weight(1.2f),
                                    testTag = "gmail_sync_now_btn"
                                )
                                ZestOutlinedPillButton(
                                    text = "Disconnect",
                                    icon = Icons.Rounded.LinkOff,
                                    onClick = onDisconnectGmail,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            ZestPillButton(
                                text = when {
                                    gmailAuthBusy -> "Authorizing…"
                                    loginEmail.isNotBlank() -> "Connect $loginEmail"
                                    else -> "Connect Login Gmail"
                                },
                                icon = Icons.Rounded.Email,
                                enabled = !gmailAuthBusy,
                                onClick = { startGoogleGmailAuth() },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "connect_gmail_oauth_btn"
                            )
                        }
                    }
                }

                if (gmailMessages.isEmpty()) {
                    item {
                        ZestEmptyState(
                            icon = Icons.Rounded.Email,
                            title = if (isConnected) "No synced messages yet" else "Your live inbox appears here",
                            description = if (isConnected) "Tap Sync Inbox to pull your latest Gmail threads and match investor replies."
                            else "Connect Gmail OAuth above so both you and PitchFlow AI can track replies live."
                        )
                    }
                } else {
                    items(gmailMessages.sortedByDescending { it.receivedAtMs }, key = { it.id }) { msg ->
                        val sentimentColor = when (msg.sentimentTag) {
                            "POSITIVE" -> ZestSuccessSoft to ZestSuccess
                            "PASS" -> ZestDangerSoft to ZestDanger
                            "QUESTION" -> ZestPrimarySoft to ZestPrimary
                            else -> ZestSurface2 to ZestInk2
                        }
                        ZestCard(
                            onClick = {
                                replyTargetMessage = msg
                                onDraftGmailReply(msg)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (msg.direction == "OUTBOUND") "To: ${msg.toEmail}" else msg.fromName.ifBlank { msg.fromEmail },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (msg.unread) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = ZestInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = msg.subject,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = ZestInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ZestStatusBadge(msg.sentimentTag, sentimentColor.first, sentimentColor.second)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = msg.snippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (msg.matchedInvestorName.isNotBlank()) {
                                    ZestStatusBadge("Investor: ${msg.matchedInvestorName}", ZestPrimarySoft, ZestPrimary)
                                } else {
                                    Text(msg.direction, style = MaterialTheme.typography.labelSmall, color = ZestInk2)
                                }
                                TextButton(
                                    onClick = {
                                        replyTargetMessage = msg
                                        onDraftGmailReply(msg)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("AI Reply")
                                }
                            }
                        }
                    }
                }
            }
        } else if (activeTab == OutreachSubTab.SEND_QUEUE) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ZestCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                buildString {
                                    append("1:1 Gmail drafts · ${preferences.dailySendLimit}/day cap · ${dncSet.size} DNC")
                                    if (activeProject.attachedFileNames.isNotBlank()) append(" · Uses project files")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ZestPrimary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = campaignName,
                            onValueChange = { campaignName = it },
                            label = { Text("Campaign Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("send_queue_campaign_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject Line") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("send_queue_subject_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = greeting,
                                onValueChange = { greeting = it },
                                label = { Text("Greeting") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).testTag("send_queue_greeting_input")
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ZestPrimarySoft,
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Text(
                                    text = "+ First Name",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Use investor's AI thesis hook automatically",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZestInk2
                            )
                            Switch(
                                checked = useAutoInvestorHook,
                                onCheckedChange = { useAutoInvestorHook = it },
                                modifier = Modifier.testTag("send_queue_auto_hook_switch")
                            )
                        }
                        if (!useAutoInvestorHook) {
                            OutlinedTextField(
                                value = hook,
                                onValueChange = { hook = it },
                                label = { Text("Opening Hook") },
                                placeholder = { Text("e.g. Loved your recent Seed investment in...") },
                                minLines = 2,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("send_queue_hook_input")
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = pitch,
                            onValueChange = { pitch = it },
                            label = { Text("Pitch") },
                            minLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("send_queue_pitch_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cta,
                            onValueChange = { cta = it },
                            label = { Text("Call to Action") },
                            minLines = 2,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("send_queue_cta_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = signOff,
                            onValueChange = { signOff = it },
                            label = { Text("Sign-off") },
                            minLines = 2,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("send_queue_signoff_input")
                        )
                        val previewInvestor = investors.firstOrNull { it.id in selectedIds } ?: investors.firstOrNull()
                        if (previewInvestor != null) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ZestSurface2,
                                border = BorderStroke(1.dp, ZestLine),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Preview for ${previewInvestor.contactName.ifBlank { previewInvestor.firmName }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ZestPrimary
                                    )
                                    Text(
                                        text = assemblePersonalizedBody(
                                            greeting, hook, useAutoInvestorHook, pitch, cta, signOff, previewInvestor, activeProject
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZestInk2
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ZestOutlinedPillButton(
                                text = if (draftTemplateState is AsyncUiState.Loading) "Drafting…" else "AI Draft",
                                icon = Icons.Rounded.AutoAwesome,
                                enabled = draftTemplateState !is AsyncUiState.Loading,
                                onClick = { onGenerateTemplate(activeProject, "concise, warm, confident") },
                                modifier = Modifier.weight(1f)
                            )
                            ZestPillButton(
                                text = "Open Queue ($eligibleCount)",
                                icon = Icons.Rounded.Queue,
                                enabled = eligibleCount > 0 && campaignName.isNotBlank(),
                                onClick = { showSendQueueSheet = true },
                                modifier = Modifier.weight(1.3f),
                                testTag = "open_send_queue_btn"
                            )
                        }
                        if (draftTemplateState is AsyncUiState.Error) {
                            Spacer(Modifier.height(8.dp))
                            Text(draftTemplateState.message, style = MaterialTheme.typography.bodySmall, color = ZestDanger)
                        }
                        if (draftTemplateState is AsyncUiState.Loading) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(color = ZestPrimary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Generating personalized template with Gemini…", style = MaterialTheme.typography.labelSmall, color = ZestInk2)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Select Recipients (${investors.size})", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                selectedIds = investors.filter { !it.doNotContact && it.email.lowercase() !in dncSet }
                                    .take(preferences.dailySendLimit).map { it.id }.toSet()
                            }) { Text("Select Eligible") }
                            TextButton(onClick = { selectedIds = emptySet() }) { Text("Clear") }
                        }
                    }
                }

                if (investors.isEmpty()) {
                    item {
                        ZestEmptyState(
                            icon = Icons.Rounded.Email,
                            title = "No investors in pipeline yet",
                            description = "Add investors via AI Match, manual entry, or CSV import before launching outreach."
                        )
                    }
                } else {
                    items(investors, key = { it.id }) { inv ->
                        val isBlocked = inv.doNotContact || inv.email.lowercase() in dncSet
                        val checked = inv.id in selectedIds && !isBlocked
                        ZestCard(
                            onClick = if (!isBlocked) {
                                {
                                    selectedIds = if (checked) selectedIds - inv.id else selectedIds + inv.id
                                }
                            } else null,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    enabled = !isBlocked,
                                    onCheckedChange = { on ->
                                        selectedIds = if (on) selectedIds + inv.id else selectedIds - inv.id
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.firmName, style = MaterialTheme.typography.titleSmall, color = ZestInk)
                                    Text(
                                        "${inv.contactName.ifEmpty { "Partner" }} · ${inv.email.ifEmpty { "No email yet" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZestInk2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isBlocked) {
                                    ZestStatusBadge("DNC", ZestDangerSoft, ZestDanger)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (recipients.isEmpty()) {
                    item {
                        ZestEmptyState(
                            icon = Icons.Rounded.MarkEmailRead,
                            title = "No tracked sends yet",
                            description = "Prepare a 1-to-1 personalized send queue to track open rates, click-through rates, bounces, and response sentiments per investor.",
                            actionText = "Open Send Queue",
                            onAction = { activeTab = OutreachSubTab.SEND_QUEUE }
                        )
                    }
                } else {
                    items(campaigns.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }, key = { it.id }) { camp ->
                        val campRecs = recipients.filter { it.campaignId == camp.id }
                        val delivered = campRecs.count { safeDeliveryStatus(it.deliveryStatus) != DeliveryStatus.BOUNCED && safeDeliveryStatus(it.deliveryStatus) != DeliveryStatus.DRAFT }
                        val opened = campRecs.count { it.opened }
                        val clicked = campRecs.count { it.clicked }
                        val replied = campRecs.count { it.replied }
                        ZestCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(camp.name, style = MaterialTheme.typography.titleMedium, color = ZestInk)
                                    Text("${campRecs.size} recipients · ${camp.status}", style = MaterialTheme.typography.labelSmall, color = ZestInk2)
                                }
                                ZestStatusBadge("Open $opened/$delivered", ZestPrimarySoft, ZestPrimary)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Clicked $clicked/$delivered · Replied $replied/$delivered",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZestInk2
                            )
                        }
                    }

                    item {
                        Text("Recipient Events (Tap to log Open / Click / Reply)", style = MaterialTheme.typography.titleSmall, color = ZestInk)
                    }

                    items(recipients.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }, key = { it.id }) { r ->
                        val (rLabel, rBg, rFg) = responseStatusVisuals(safeResponseStatus(r.responseStatus))
                        ZestCard(contentPadding = PaddingValues(18.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.firmName, style = MaterialTheme.typography.titleSmall, color = ZestInk)
                                    Text("${r.investorName} · ${r.email.ifEmpty { "no email" }}", style = MaterialTheme.typography.labelSmall, color = ZestInk2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                ZestStatusBadge(rLabel, rBg, rFg)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(r.renderedSubject, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = ZestInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            HorizontalDivider(color = ZestLine.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ZestFilterPill(
                                    label = if (r.opened) "Opened ✓" else "Opened",
                                    selected = r.opened,
                                    onClick = { onUpdateRecipient(r, null, !r.opened, null, null) }
                                )
                                ZestFilterPill(
                                    label = if (r.clicked) "Clicked ✓" else "Clicked",
                                    selected = r.clicked,
                                    onClick = { onUpdateRecipient(r, null, null, !r.clicked, null) }
                                )
                                ZestFilterPill(
                                    label = "Positive",
                                    selected = safeResponseStatus(r.responseStatus) == ResponseStatus.POSITIVE,
                                    onClick = { onUpdateRecipient(r, null, null, null, ResponseStatus.POSITIVE) }
                                )
                                ZestFilterPill(
                                    label = "Question",
                                    selected = safeResponseStatus(r.responseStatus) == ResponseStatus.QUESTION,
                                    onClick = { onUpdateRecipient(r, null, null, null, ResponseStatus.QUESTION) }
                                )
                                ZestFilterPill(
                                    label = "Pass",
                                    selected = safeResponseStatus(r.responseStatus) == ResponseStatus.PASS,
                                    onClick = { onUpdateRecipient(r, null, null, null, ResponseStatus.PASS) }
                                )
                                ZestFilterPill(
                                    label = "Bounce",
                                    selected = safeDeliveryStatus(r.deliveryStatus) == DeliveryStatus.BOUNCED,
                                    onClick = { onUpdateRecipient(r, DeliveryStatus.BOUNCED, null, null, ResponseStatus.BOUNCED) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSendQueueSheet) {
        val targets = investors
            .filter { it.id in selectedIds && !it.doNotContact && it.email.lowercase() !in dncSet }
            .take(preferences.dailySendLimit)
        val queueDrafts = remember(targets, subject, greeting, hook, useAutoInvestorHook, pitch, cta, signOff, activeProject, preferences.defaultOptOutLine) {
            targets.map { inv ->
                val renderedBodyBase = assemblePersonalizedBody(
                    greeting, hook, useAutoInvestorHook, pitch, cta, signOff, inv, activeProject
                )
                val fullBody = if (preferences.defaultOptOutLine.isNotBlank()) {
                    "$renderedBodyBase\n\n—\n${preferences.defaultOptOutLine}"
                } else renderedBodyBase
                QueueDraft(inv, subject.trim(), fullBody)
            }
        }
        val combinedBodySummary = remember(greeting, hook, useAutoInvestorHook, pitch, cta, signOff) {
            listOf(greeting, if (useAutoInvestorHook) "Auto thesis hook" else hook, pitch, cta, signOff)
                .filter { it.isNotBlank() }
                .joinToString("\n\n")
        }
        PersonalizedSendQueueSheet(
            campaignName = campaignName,
            drafts = queueDrafts,
            onFinish = { sentInvestors, markAsSent ->
                showSendQueueSheet = false
                if (sentInvestors.isNotEmpty()) {
                    onLaunchCampaign(
                        activeProject.id,
                        campaignName,
                        subject,
                        combinedBodySummary,
                        preferences.defaultOptOutLine,
                        preferences.dailySendLimit.toLong(),
                        sentInvestors,
                        markAsSent
                    )
                    activeTab = OutreachSubTab.TRACKING
                }
            },
            onDismiss = { showSendQueueSheet = false }
        )
    }

    replyTargetMessage?.let { msg ->
        var subjDraft by remember(msg.id) { mutableStateOf("Re: ${msg.subject.removePrefix("Re: ").trim()}") }
        var bodyDraft by remember(msg.id) { mutableStateOf("") }
        LaunchedEffect(gmailDraftReplyState) {
            if (gmailDraftReplyState is AsyncUiState.Success) {
                subjDraft = gmailDraftReplyState.data.first
                bodyDraft = gmailDraftReplyState.data.second
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                replyTargetMessage = null
                onClearGmailReplyState()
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("AI Reply to ${msg.fromName.ifBlank { msg.fromEmail }}", style = MaterialTheme.typography.titleLarge, color = ZestInk)
                Text("Original: ${msg.snippet}", style = MaterialTheme.typography.bodySmall, color = ZestInk2, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (gmailDraftReplyState is AsyncUiState.Loading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Drafting convincing reply from project docs…", style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedTextField(subjDraft, { subjDraft = it }, label = { Text("Subject") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bodyDraft, { bodyDraft = it }, label = { Text("Reply Body") }, minLines = 5, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZestOutlinedPillButton(
                        text = "Open Gmail",
                        onClick = {
                            launchSingleEmailDraft(context, msg.fromEmail, subjDraft, bodyDraft)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ZestPillButton(
                        text = "Send Live",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        enabled = bodyDraft.isNotBlank() && preferences.gmailAccessToken.isNotBlank(),
                        onClick = {
                            onSendGmailEmail(msg.fromEmail, subjDraft, bodyDraft, msg.gmailThreadId)
                            replyTargetMessage = null
                            onClearGmailReplyState()
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonalizedSendQueueSheet(
    campaignName: String,
    drafts: List<QueueDraft>,
    onFinish: (List<Investor>, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val itemStates = remember(drafts) {
        mutableStateMapOf<String, QueueItemState>().apply {
            drafts.forEach { put(it.investor.id, QueueItemState.QUEUED) }
        }
    }
    var expandedId by remember { mutableStateOf(drafts.firstOrNull()?.investor?.id) }

    val sentCount = itemStates.values.count { it == QueueItemState.SENT }
    val skippedCount = itemStates.values.count { it == QueueItemState.SKIPPED }
    val total = drafts.size.coerceAtLeast(1)
    val nextDraft = drafts.firstOrNull { itemStates[it.investor.id] == QueueItemState.QUEUED }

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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "1:1 Gmail Send Queue",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ZestInk
                )
                Text(
                    text = "$campaignName · $sentCount sent, $skippedCount skipped of ${drafts.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZestInk2
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (sentCount + skippedCount).toFloat() / total.toFloat() },
                    color = ZestPrimary,
                    trackColor = ZestPrimarySoft,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                )
            }

            if (nextDraft != null) {
                ZestPillButton(
                    text = "Open Next in Gmail (${nextDraft.investor.contactName.ifBlank { nextDraft.investor.firmName }})",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    onClick = {
                        launchSingleEmailDraft(context, nextDraft.investor.email, nextDraft.subject, nextDraft.body)
                        itemStates[nextDraft.investor.id] = QueueItemState.SENT
                        expandedId = drafts.firstOrNull { itemStates[it.investor.id] == QueueItemState.QUEUED }?.investor?.id
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "send_queue_next_gmail_btn"
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                drafts.forEach { d ->
                    val st = itemStates[d.investor.id] ?: QueueItemState.QUEUED
                    val expanded = expandedId == d.investor.id
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = when (st) {
                            QueueItemState.SENT -> ZestSuccessSoft.copy(alpha = 0.7f)
                            QueueItemState.SKIPPED -> ZestSurface2.copy(alpha = 0.7f)
                            QueueItemState.QUEUED -> ZestSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (st == QueueItemState.SENT) ZestSuccess.copy(alpha = 0.4f) else ZestLine
                        ),
                        onClick = { expandedId = if (expanded) null else d.investor.id },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${d.investor.contactName.ifBlank { "Partner" }} · ${d.investor.firmName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ZestInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = d.investor.email.ifBlank { "No email on file" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZestInk2
                                    )
                                }
                                if (st == QueueItemState.SENT) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Sent", tint = ZestSuccess, modifier = Modifier.size(20.dp))
                                } else {
                                    ZestStatusBadge(
                                        label = if (st == QueueItemState.SKIPPED) "Skipped" else "Queued",
                                        bgColor = ZestPrimarySoft,
                                        fgColor = ZestPrimary
                                    )
                                }
                            }
                            Text(
                                text = "Subj: ${d.subject}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = ZestInk,
                                maxLines = if (expanded) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (expanded) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ZestSurface2,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = d.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZestInk2,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        launchSingleEmailDraft(context, d.investor.email, d.subject, d.body)
                                        itemStates[d.investor.id] = QueueItemState.SENT
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, ZestLine),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Gmail Draft")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("PitchFlow Email", "Subject: ${d.subject}\n\n${d.body}"))
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, ZestLine),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                ZestFilterPill(
                                    label = if (st == QueueItemState.SENT) "Sent ✓" else "Mark Sent",
                                    selected = st == QueueItemState.SENT,
                                    onClick = {
                                        itemStates[d.investor.id] = if (st == QueueItemState.SENT) QueueItemState.QUEUED else QueueItemState.SENT
                                    }
                                )
                                ZestFilterPill(
                                    label = "Skip",
                                    selected = st == QueueItemState.SKIPPED,
                                    onClick = {
                                        itemStates[d.investor.id] = if (st == QueueItemState.SKIPPED) QueueItemState.QUEUED else QueueItemState.SKIPPED
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ZestOutlinedPillButton(
                    text = "Save as Draft",
                    onClick = {
                        val nonSkipped = drafts.filter { itemStates[it.investor.id] != QueueItemState.SKIPPED }.map { it.investor }
                        onFinish(nonSkipped, false)
                    },
                    modifier = Modifier.weight(1f)
                )
                ZestPillButton(
                    text = if (sentCount > 0) "Finish ($sentCount Sent)" else "Log All Sent",
                    onClick = {
                        val toLog = if (sentCount > 0) {
                            drafts.filter { itemStates[it.investor.id] == QueueItemState.SENT }.map { it.investor }
                        } else {
                            drafts.filter { itemStates[it.investor.id] != QueueItemState.SKIPPED }.map { it.investor }
                        }
                        onFinish(toLog, true)
                    },
                    modifier = Modifier.weight(1.2f),
                    testTag = "finish_send_queue_btn"
                )
            }
        }
    }
}
