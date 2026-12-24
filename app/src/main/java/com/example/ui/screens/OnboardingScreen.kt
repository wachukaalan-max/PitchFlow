package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AsyncUiState
import com.example.data.CardDesignCatalog
import com.example.data.FounderProfile
import com.example.data.ProjectAttachmentDraft
import com.example.data.ProjectFileHelper
import com.example.data.ProjectSuggestion
import com.example.data.ShareCardMode
import com.example.ui.components.DualSlidableCardsPager
import com.example.ui.components.LuxuryCardThemePickerRow
import com.example.ui.theme.ZestBackground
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OnboardingRoundInput(
    val name: String,
    val roundType: String,
    val targetRaise: Double,
    val currency: String,
    val industryFocus: String,
    val geography: String,
    val thesisSummary: String,
    val tractionSummary: String,
    val followUpSlaDays: Long,
    val attachedFileNames: String = "",
    val attachedDocsSummary: String = "",
    val attachedImageCount: Long = 0L
)

private const val TOTAL_STEPS = 5

@Composable
fun OnboardingScreen(
    initialProfile: FounderProfile,
    hasExistingProject: Boolean,
    projectSuggestionState: AsyncUiState<ProjectSuggestion> = AsyncUiState.Idle,
    onSuggestProject: (String, List<ProjectAttachmentDraft>, List<Bitmap>) -> Unit = { _, _, _ -> },
    onClearSuggestion: () -> Unit = {},
    onFinish: (FounderProfile, OnboardingRoundInput?) -> Unit,
    onCancelReplay: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) } // 0..4

    // Founder profile & bio/goals state
    var fullName by remember { mutableStateOf(initialProfile.fullName) }
    var title by remember { mutableStateOf(initialProfile.title.ifBlank { "Founder & CEO" }) }
    var company by remember { mutableStateOf(initialProfile.company) }
    var email by remember { mutableStateOf(initialProfile.email) }
    var phone by remember { mutableStateOf(initialProfile.phone) }
    var location by remember { mutableStateOf(initialProfile.location) }
    var websiteUrl by remember { mutableStateOf(initialProfile.websiteUrl) }
    var pitchDeckUrl by remember { mutableStateOf(initialProfile.pitchDeckUrl) }
    var linkedinHandle by remember { mutableStateOf(initialProfile.linkedinHandle) }
    var xHandle by remember { mutableStateOf(initialProfile.xHandle) }
    var tagline by remember { mutableStateOf(initialProfile.tagline) }
    var founderBio by remember { mutableStateOf(initialProfile.founderBio) }
    var goals by remember { mutableStateOf(initialProfile.goals) }
    var companyTagline by remember { mutableStateOf(initialProfile.companyTagline) }
    var companyMission by remember { mutableStateOf(initialProfile.companyMission) }

    // Dual cards state
    var selectedDesignId by remember { mutableStateOf(CardDesignCatalog.find(initialProfile.selectedCardDesignId).id) }
    var businessDesignId by remember { mutableStateOf(CardDesignCatalog.find(initialProfile.businessCardDesignId).id) }
    var activeCardMode by remember { mutableStateOf(ShareCardMode.PERSONAL) }
    var showQrOnCard by remember { mutableStateOf(initialProfile.showQrOnCard) }
    var nfcChipEnabled by remember { mutableStateOf(initialProfile.nfcChipEnabled) }

    // Terms & Conditions tick state
    var termsAccepted by remember { mutableStateOf(initialProfile.termsAccepted) }

    // First round + files state
    var roundName by remember { mutableStateOf("") }
    var roundType by remember { mutableStateOf("Seed") }
    var targetRaiseText by remember { mutableStateOf("1500000") }
    var currency by remember { mutableStateOf("USD") }
    var industry by remember { mutableStateOf("") }
    var geography by remember { mutableStateOf("Global") }
    var thesis by remember { mutableStateOf("") }
    var traction by remember { mutableStateOf("") }
    var docNotes by remember { mutableStateOf("") }
    var slaDaysText by remember { mutableStateOf("5") }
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
            if (s.suggestedName.isNotBlank()) roundName = s.suggestedName
            if (s.roundType.isNotBlank()) roundType = s.roundType
            if (s.industryFocus.isNotBlank() && industry.isBlank()) industry = s.industryFocus
            if (s.thesisSummary.isNotBlank() && thesis.isBlank()) thesis = s.thesisSummary
            if (s.tractionSummary.isNotBlank() && traction.isBlank()) traction = s.tractionSummary
            onClearSuggestion()
        }
    }

    val draftProfile = remember(
        fullName, title, company, email, phone, location,
        websiteUrl, pitchDeckUrl, linkedinHandle, xHandle, tagline,
        founderBio, goals, companyTagline, companyMission,
        selectedDesignId, businessDesignId, showQrOnCard, nfcChipEnabled, termsAccepted
    ) {
        initialProfile.copy(
            fullName = fullName.trim(),
            title = title.trim(),
            company = company.trim(),
            email = email.trim(),
            phone = phone.trim(),
            location = location.trim(),
            websiteUrl = websiteUrl.trim(),
            pitchDeckUrl = pitchDeckUrl.trim(),
            linkedinHandle = linkedinHandle.trim(),
            xHandle = xHandle.trim(),
            tagline = tagline.trim(),
            founderBio = founderBio.trim(),
            goals = goals.trim(),
            companyTagline = companyTagline.trim(),
            companyMission = companyMission.trim(),
            selectedCardDesignId = selectedDesignId,
            businessCardDesignId = businessDesignId,
            showQrOnCard = showQrOnCard,
            nfcChipEnabled = nfcChipEnabled,
            termsAccepted = termsAccepted,
            termsAcceptedAtMs = if (termsAccepted) System.currentTimeMillis() else 0L,
            onboardingCompleted = true
        )
    }

    BackHandler(enabled = step > 0 || onCancelReplay != null) {
        if (step > 0) step-- else onCancelReplay?.invoke()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZestBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Progress header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                IconButton(
                    onClick = { step-- },
                    modifier = Modifier.testTag("onboarding_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step")
                }
            } else if (onCancelReplay != null) {
                IconButton(onClick = onCancelReplay) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit setup")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Step ${step + 1} of $TOTAL_STEPS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ZestPrimary
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (step + 1) / TOTAL_STEPS.toFloat() },
                    color = ZestPrimary,
                    trackColor = ZestPrimarySoft,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
            if (step < TOTAL_STEPS - 1) {
                TextButton(
                    onClick = { step = TOTAL_STEPS - 1 },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Review Terms")
                }
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState >= initialState
                (slideInHorizontally { if (forward) it else -it } + fadeIn())
                    .togetherWith(slideOutHorizontally { if (forward) -it else it } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "onboarding_step_transition"
        ) { currentStep ->
            when (currentStep) {
                0 -> WelcomeStepContent()
                1 -> AboutAndGoalsStepContent(
                    fullName = fullName, onFullNameChange = { fullName = it },
                    title = title, onTitleChange = { title = it },
                    company = company, onCompanyChange = { company = it },
                    email = email, onEmailChange = { email = it },
                    phone = phone, onPhoneChange = { phone = it },
                    location = location, onLocationChange = { location = it },
                    websiteUrl = websiteUrl, onWebsiteChange = { websiteUrl = it },
                    pitchDeckUrl = pitchDeckUrl, onPitchDeckChange = { pitchDeckUrl = it },
                    linkedinHandle = linkedinHandle, onLinkedinChange = { linkedinHandle = it },
                    xHandle = xHandle, onXChange = { xHandle = it },
                    tagline = tagline, onTaglineChange = { tagline = it },
                    founderBio = founderBio, onFounderBioChange = { founderBio = it },
                    goals = goals, onGoalsChange = { goals = it },
                    companyTagline = companyTagline, onCompanyTaglineChange = { companyTagline = it },
                    companyMission = companyMission, onCompanyMissionChange = { companyMission = it }
                )
                2 -> DualCardStyleStepContent(
                    profile = draftProfile,
                    activeCardMode = activeCardMode,
                    onActiveCardModeChange = { activeCardMode = it },
                    personalDesignId = selectedDesignId,
                    businessDesignId = businessDesignId,
                    activeProjectIndustry = industry,
                    activeProjectName = roundName,
                    showQrOnCard = showQrOnCard,
                    nfcChipEnabled = nfcChipEnabled,
                    onSelectPersonalDesign = { selectedDesignId = it },
                    onSelectBusinessDesign = { businessDesignId = it },
                    onToggleQr = { showQrOnCard = it },
                    onToggleNfc = { nfcChipEnabled = it }
                )
                3 -> FirstRoundWithFilesStepContent(
                    hasExistingProject = hasExistingProject,
                    roundName = roundName, onRoundNameChange = { roundName = it },
                    roundType = roundType, onRoundTypeChange = { roundType = it },
                    targetRaiseText = targetRaiseText, onTargetRaiseChange = { targetRaiseText = it },
                    currency = currency, onCurrencyChange = { currency = it },
                    industry = industry, onIndustryChange = { industry = it },
                    geography = geography, onGeographyChange = { geography = it },
                    thesis = thesis, onThesisChange = { thesis = it },
                    traction = traction, onTractionChange = { traction = it },
                    docNotes = docNotes, onDocNotesChange = { docNotes = it },
                    slaDaysText = slaDaysText, onSlaDaysChange = { slaDaysText = it },
                    attachments = attachments,
                    onPickDocs = { docPicker.launch(arrayOf("*/*")) },
                    onPickImages = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onRemoveAttachment = { idx ->
                        if (idx in attachments.indices) attachments.removeAt(idx)
                    },
                    suggestLoading = projectSuggestionState is AsyncUiState.Loading,
                    onSuggestName = {
                        onSuggestProject(docNotes, attachments.toList(), previewBitmaps.toList())
                    }
                )
                4 -> TermsConsentStepContent(
                    termsAccepted = termsAccepted,
                    onToggleTerms = { termsAccepted = it }
                )
            }
        }

        // Bottom CTA bar
        Surface(
            color = ZestSurface,
            border = BorderStroke(1.dp, ZestLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step == TOTAL_STEPS - 1) {
                    Button(
                        onClick = {
                            val docsSummary = buildString {
                                if (docNotes.isNotBlank()) appendLine(docNotes.trim())
                                attachments.forEach { a ->
                                    if (a.extractedSnippet.isNotBlank()) {
                                        appendLine("[${a.fileName}] ${a.extractedSnippet.take(600)}")
                                    }
                                }
                            }.trim()
                            val roundInput = if (roundName.isNotBlank()) {
                                OnboardingRoundInput(
                                    name = roundName.trim(),
                                    roundType = roundType.trim().ifEmpty { "Seed" },
                                    targetRaise = targetRaiseText.replace(",", "").toDoubleOrNull() ?: 0.0,
                                    currency = currency.trim().ifEmpty { "USD" }.uppercase(),
                                    industryFocus = industry.trim(),
                                    geography = geography.trim().ifEmpty { "Global" },
                                    thesisSummary = thesis.trim(),
                                    tractionSummary = traction.trim(),
                                    followUpSlaDays = slaDaysText.toLongOrNull()?.coerceIn(1L, 90L) ?: 5L,
                                    attachedFileNames = attachments.joinToString(", ") { it.fileName },
                                    attachedDocsSummary = docsSummary.take(4000),
                                    attachedImageCount = attachments.count { it.isImage }.toLong()
                                )
                            } else null
                            onFinish(draftProfile, roundInput)
                        },
                        enabled = termsAccepted,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = ZestPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("onboarding_enter_app_btn")
                    ) {
                        Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (roundName.isNotBlank()) "Accept & Launch Round" else "Accept & Enter PitchFlow",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = { step++ },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = ZestPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("onboarding_next_btn")
                    ) {
                        Text(
                            text = when (step) {
                                0 -> "Tell us about you"
                                1 -> "Design dual NFC cards"
                                2 -> "Add your first project"
                                else -> "Review Terms & Enter"
                            },
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStepContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(195.dp),
            border = BorderStroke(1.dp, ZestLine)
        ) {
            Image(
                painter = painterResource(R.drawable.img_onboarding_welcome),
                contentDescription = "PitchFlow founder fundraising command center illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Welcome to PitchFlow",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = ZestInk
            )
            Text(
                text = "Cloud-synced fundraising command center with full-autopilot AI, live Gmail inbox tracking, and luxury dual NFC cards.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZestInk2
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureHighlightCard(
                icon = Icons.Outlined.AutoAwesome,
                tint = ZestPrimary,
                bg = ZestPrimarySoft,
                title = "Full-Autopilot AI & Web Discovery",
                subtitle = "Finds 10+ investors scored 90%+ with success rates, phone, LinkedIn, and auto-updates your pipeline."
            )
            FeatureHighlightCard(
                icon = Icons.Outlined.MarkEmailRead,
                tint = ZestTertiary,
                bg = ZestTertiarySoft,
                title = "Live Gmail OAuth Inbox Tracking",
                subtitle = "Sync investor threads directly inside PitchFlow, auto-tag replies, and send AI-crafted follow-ups."
            )
            FeatureHighlightCard(
                icon = Icons.Outlined.Nfc,
                tint = ZestSuccess,
                bg = ZestSuccessSoft,
                title = "Dual Flippable Luxury NFC Cards",
                subtitle = "Swipe between Personal & Business cards in 18 designs including Safari, Liquid Glass, Obsidian Gold, and Carbon."
            )
            FeatureHighlightCard(
                icon = Icons.Outlined.VerifiedUser,
                tint = ZestSecondary,
                bg = ZestSecondarySoft,
                title = "Saved Strictly for Your Benefit",
                subtitle = "Your bio, goals, and project files are synced solely to personalize your AI search and outreach."
            )
        }
    }
}

@Composable
private fun FeatureHighlightCard(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ZestSurface,
        border = BorderStroke(1.dp, ZestLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZestInk)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZestInk2)
            }
        }
    }
}

@Composable
private fun AboutAndGoalsStepContent(
    fullName: String, onFullNameChange: (String) -> Unit,
    title: String, onTitleChange: (String) -> Unit,
    company: String, onCompanyChange: (String) -> Unit,
    email: String, onEmailChange: (String) -> Unit,
    phone: String, onPhoneChange: (String) -> Unit,
    location: String, onLocationChange: (String) -> Unit,
    websiteUrl: String, onWebsiteChange: (String) -> Unit,
    pitchDeckUrl: String, onPitchDeckChange: (String) -> Unit,
    linkedinHandle: String, onLinkedinChange: (String) -> Unit,
    xHandle: String, onXChange: (String) -> Unit,
    tagline: String, onTaglineChange: (String) -> Unit,
    founderBio: String, onFounderBioChange: (String) -> Unit,
    goals: String, onGoalsChange: (String) -> Unit,
    companyTagline: String, onCompanyTaglineChange: (String) -> Unit,
    companyMission: String, onCompanyMissionChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "About You & Your Goals",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = ZestInk
        )
        Text(
            text = "Share a little about yourself and what you want to achieve. Everything can be updated anytime in your Profile.",
            style = MaterialTheme.typography.bodySmall,
            color = ZestInk2
        )
        OnboardingField("A little about yourself (Founder Bio)", founderBio, onFounderBioChange, singleLine = false, minLines = 3)
        OnboardingField("What do you want to achieve? (Goals)", goals, onGoalsChange, singleLine = false, minLines = 2)
        OnboardingField("Full name", fullName, onFullNameChange)
        OnboardingField("Title / Role", title, onTitleChange)
        OnboardingField("Company / Startup", company, onCompanyChange)
        OnboardingField("Company tagline (Business Card front)", companyTagline, onCompanyTaglineChange)
        OnboardingField("Company mission (Business Card back)", companyMission, onCompanyMissionChange, singleLine = false, minLines = 2)
        OnboardingField("Work email", email, onEmailChange, KeyboardType.Email)
        OnboardingField("Phone", phone, onPhoneChange, KeyboardType.Phone)
        OnboardingField("Pitch deck URL", pitchDeckUrl, onPitchDeckChange, KeyboardType.Uri)
        OnboardingField("Website URL", websiteUrl, onWebsiteChange, KeyboardType.Uri)
        OnboardingField("Location (e.g., San Francisco, CA)", location, onLocationChange)
        OnboardingField("LinkedIn handle", linkedinHandle, onLinkedinChange)
        OnboardingField("X / Twitter handle", xHandle, onXChange)
        OnboardingField("Personal card one-line tagline", tagline, onTaglineChange, singleLine = false)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun DualCardStyleStepContent(
    profile: FounderProfile,
    activeCardMode: ShareCardMode,
    onActiveCardModeChange: (ShareCardMode) -> Unit,
    personalDesignId: String,
    businessDesignId: String,
    activeProjectIndustry: String,
    activeProjectName: String,
    showQrOnCard: Boolean,
    nfcChipEnabled: Boolean,
    onSelectPersonalDesign: (String) -> Unit,
    onSelectBusinessDesign: (String) -> Unit,
    onToggleQr: (Boolean) -> Unit,
    onToggleNfc: (Boolean) -> Unit
) {
    val personalDesign = remember(personalDesignId) { CardDesignCatalog.find(personalDesignId) }
    val businessDesign = remember(businessDesignId) { CardDesignCatalog.find(businessDesignId) }
    val frameStyle = remember(activeProjectIndustry, activeProjectName) {
        CardDesignCatalog.resolveProjectFrameStyle(activeProjectIndustry, activeProjectName)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Dual Luxury Cards",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = ZestInk
        )
        Text(
            text = "Swipe between your Personal & Business cards. Tap either card to flip for QR, bio/mission, and links.",
            style = MaterialTheme.typography.bodySmall,
            color = ZestInk2
        )

        DualSlidableCardsPager(
            profile = profile,
            personalDesign = personalDesign,
            businessDesign = businessDesign,
            frameStyle = frameStyle,
            activeProjectName = activeProjectName,
            onActiveCardChanged = onActiveCardModeChange
        )

        Text(
            text = if (activeCardMode == ShareCardMode.PERSONAL) "Personal Card Style (18 designs)" else "Business Card Style (18 designs)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = ZestInk
        )
        LuxuryCardThemePickerRow(
            selectedDesignId = if (activeCardMode == ShareCardMode.PERSONAL) personalDesignId else businessDesignId,
            onSelectDesign = { id ->
                if (activeCardMode == ShareCardMode.PERSONAL) onSelectPersonalDesign(id) else onSelectBusinessDesign(id)
            }
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ZestSurface,
            border = BorderStroke(1.dp, ZestLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show QR on card front", fontWeight = FontWeight.SemiBold, color = ZestInk)
                        Text("Instant camera scan from either card", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                    }
                    Switch(checked = showQrOnCard, onCheckedChange = onToggleQr)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable NFC tap sharing", fontWeight = FontWeight.SemiBold, color = ZestInk)
                        Text("Cross-brand iPhone & Android NDEF cards", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                    }
                    Switch(checked = nfcChipEnabled, onCheckedChange = onToggleNfc)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FirstRoundWithFilesStepContent(
    hasExistingProject: Boolean,
    roundName: String, onRoundNameChange: (String) -> Unit,
    roundType: String, onRoundTypeChange: (String) -> Unit,
    targetRaiseText: String, onTargetRaiseChange: (String) -> Unit,
    currency: String, onCurrencyChange: (String) -> Unit,
    industry: String, onIndustryChange: (String) -> Unit,
    geography: String, onGeographyChange: (String) -> Unit,
    thesis: String, onThesisChange: (String) -> Unit,
    traction: String, onTractionChange: (String) -> Unit,
    docNotes: String, onDocNotesChange: (String) -> Unit,
    slaDaysText: String, onSlaDaysChange: (String) -> Unit,
    attachments: List<ProjectAttachmentDraft>,
    onPickDocs: () -> Unit,
    onPickImages: () -> Unit,
    onRemoveAttachment: (Int) -> Unit,
    suggestLoading: Boolean,
    onSuggestName: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (hasExistingProject) "Add Project Files & Round" else "Add Your First Project",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = ZestInk
        )
        Text(
            text = "Attach docs, slides, or images so AI can optionally suggest a project name and craft convincing investor emails.",
            style = MaterialTheme.typography.bodySmall,
            color = ZestInk2
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPickDocs,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Files")
            }
            OutlinedButton(
                onClick = onPickImages,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Images")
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
                            Text(att.fileName.take(24), style = MaterialTheme.typography.labelSmall, color = ZestInk)
                            IconButton(
                                onClick = { onRemoveAttachment(idx) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        OnboardingField("Project documentation / pitch notes", docNotes, onDocNotesChange, singleLine = false, minLines = 2)

        OutlinedButton(
            onClick = onSuggestName,
            enabled = !suggestLoading && (attachments.isNotEmpty() || docNotes.isNotBlank()),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, ZestPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("onboarding_ai_suggest_name_btn")
        ) {
            if (suggestLoading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ZestPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Analyzing project files…", color = ZestPrimary)
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("AI Suggest Name & Positioning", color = ZestPrimary, fontWeight = FontWeight.SemiBold)
            }
        }

        OnboardingField("Project / round name (optional)", roundName, onRoundNameChange)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OnboardingField("Round type", roundType, onRoundTypeChange, modifier = Modifier.weight(1f))
            OnboardingField("Currency", currency, onCurrencyChange, modifier = Modifier.width(108.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OnboardingField("Target raise", targetRaiseText, onTargetRaiseChange, KeyboardType.Number, modifier = Modifier.weight(1f))
            OnboardingField("SLA days", slaDaysText, onSlaDaysChange, KeyboardType.Number, modifier = Modifier.width(108.dp))
        }
        OnboardingField("Industry focus (e.g., AI, Climate, FinTech)", industry, onIndustryChange)
        OnboardingField("Geography", geography, onGeographyChange)
        OnboardingField("Thesis summary", thesis, onThesisChange, singleLine = false)
        OnboardingField("Traction highlights", traction, onTractionChange, singleLine = false)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun TermsConsentStepContent(
    termsAccepted: Boolean,
    onToggleTerms: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = ZestPrimarySoft,
            modifier = Modifier.size(60.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(32.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Terms, Privacy & Data Promise",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = ZestInk
            )
            Text(
                text = "Your trust comes first. Please review and tick below to enter your PitchFlow workspace.",
                style = MaterialTheme.typography.bodySmall,
                color = ZestInk2
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ZestSurface,
            border = BorderStroke(1.dp, ZestLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TermPointRow(
                    "Your Benefit Only",
                    "All data collected — including your bio, goals, project files, card logos, and synced Gmail threads — is used strictly for your personal benefit to power personalized investor search, personalized findings, and personalized AI outreach."
                )
                TermPointRow(
                    "Zero Selling or Third-Party Sharing",
                    "We never sell, rent, or repurpose your fundraising data or investor contacts for advertising or external training."
                )
                TermPointRow(
                    "Full AI Autopilot & Control",
                    "When enabled, PitchFlow AI reads your workspace and synced Gmail threads to score investors, track replies, draft emails, and update pipeline actions. You can toggle Autopilot, disconnect Gmail, edit your profile, or permanently delete all account data anytime."
                )
                TermPointRow(
                    "Account Saving & Security",
                    "Your account profile, logos, dual business card styles, projects, and investor records are securely saved to your private cloud account under your Google Sign-In."
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (termsAccepted) ZestSuccessSoft else ZestSurface,
            border = BorderStroke(1.5.dp, if (termsAccepted) ZestSuccess else ZestPrimary.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleTerms(!termsAccepted) }
                .testTag("onboarding_terms_checkbox_card")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = onToggleTerms,
                    modifier = Modifier.testTag("onboarding_terms_checkbox")
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "I agree to the Terms & Conditions and understand my data is collected solely for my benefit — personalized investor search, personalized findings, and personalized AI inside PitchFlow.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ZestInk,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun TermPointRow(title: String, body: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = ZestSuccess,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZestInk)
            Text(body, style = MaterialTheme.typography.bodySmall, color = ZestInk2)
        }
    }
}

@Composable
private fun OnboardingField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    )
}
