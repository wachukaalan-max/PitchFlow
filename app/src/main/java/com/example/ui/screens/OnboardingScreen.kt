package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CardDesignCatalog
import com.example.data.FounderProfile
import com.example.ui.components.CardDesignPickerRow
import com.example.ui.components.FlippableBusinessCard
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
import com.example.ui.theme.ZestTertiary
import com.example.ui.theme.ZestTertiarySoft

data class OnboardingRoundInput(
    val name: String,
    val roundType: String,
    val targetRaise: Double,
    val currency: String,
    val industryFocus: String,
    val geography: String,
    val thesisSummary: String,
    val tractionSummary: String,
    val followUpSlaDays: Long
)

@Composable
fun OnboardingScreen(
    initialProfile: FounderProfile,
    hasExistingProject: Boolean,
    onFinish: (FounderProfile, OnboardingRoundInput?) -> Unit,
    onCancelReplay: (() -> Unit)? = null
) {
    var step by remember { mutableIntStateOf(0) } // 0..3

    // Founder profile state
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
    var selectedDesignId by remember { mutableStateOf(initialProfile.selectedCardDesignId) }
    var showQrOnCard by remember { mutableStateOf(initialProfile.showQrOnCard) }
    var nfcChipEnabled by remember { mutableStateOf(initialProfile.nfcChipEnabled) }

    // First round state
    var roundName by remember { mutableStateOf("") }
    var roundType by remember { mutableStateOf("Seed") }
    var targetRaiseText by remember { mutableStateOf("1500000") }
    var currency by remember { mutableStateOf("USD") }
    var industry by remember { mutableStateOf("") }
    var geography by remember { mutableStateOf("Global") }
    var thesis by remember { mutableStateOf("") }
    var traction by remember { mutableStateOf("") }
    var slaDaysText by remember { mutableStateOf("5") }

    val draftProfile = remember(
        fullName, title, company, email, phone, location,
        websiteUrl, pitchDeckUrl, linkedinHandle, xHandle, tagline,
        selectedDesignId, showQrOnCard, nfcChipEnabled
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
            selectedCardDesignId = selectedDesignId,
            showQrOnCard = showQrOnCard,
            nfcChipEnabled = nfcChipEnabled,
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
        // Progress Header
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit tour")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Step ${step + 1} of 4",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ZestPrimary
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (step + 1) / 4f },
                    color = ZestPrimary,
                    trackColor = ZestPrimarySoft,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
            if (step < 3) {
                TextButton(
                    onClick = { step = 3 },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Skip")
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
                1 -> IdentityStepContent(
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
                    tagline = tagline, onTaglineChange = { tagline = it }
                )
                2 -> CardDesignStepContent(
                    profile = draftProfile,
                    selectedDesignId = selectedDesignId,
                    showQrOnCard = showQrOnCard,
                    nfcChipEnabled = nfcChipEnabled,
                    onSelectDesign = { selectedDesignId = it },
                    onToggleQr = { showQrOnCard = it },
                    onToggleNfc = { nfcChipEnabled = it }
                )
                3 -> FirstRoundStepContent(
                    hasExistingProject = hasExistingProject,
                    roundName = roundName, onRoundNameChange = { roundName = it },
                    roundType = roundType, onRoundTypeChange = { roundType = it },
                    targetRaiseText = targetRaiseText, onTargetRaiseChange = { targetRaiseText = it },
                    currency = currency, onCurrencyChange = { currency = it },
                    industry = industry, onIndustryChange = { industry = it },
                    geography = geography, onGeographyChange = { geography = it },
                    thesis = thesis, onThesisChange = { thesis = it },
                    traction = traction, onTractionChange = { traction = it },
                    slaDaysText = slaDaysText, onSlaDaysChange = { slaDaysText = it }
                )
            }
        }

        // Bottom CTA Bar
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
                if (step == 3) {
                    TextButton(
                        onClick = { onFinish(draftProfile, null) },
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("onboarding_skip_round_btn")
                    ) {
                        Text(if (hasExistingProject) "Keep current" else "Skip for now")
                    }
                    Button(
                        onClick = {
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
                                    followUpSlaDays = slaDaysText.toLongOrNull()?.coerceIn(1L, 90L) ?: 5L
                                )
                            } else null
                            onFinish(draftProfile, roundInput)
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = ZestPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("onboarding_launch_btn")
                    ) {
                        Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (roundName.isNotBlank()) "Launch Round" else "Enter PitchFlow")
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
                                0 -> "Set up my founder card"
                                1 -> "Choose card design"
                                else -> "Set up fundraising round"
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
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
                text = "Your solo-founder fundraising command center — from AI investor matching to NFC business cards.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZestInk2
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureHighlightCard(
                icon = Icons.Outlined.AutoAwesome,
                tint = ZestPrimary,
                bg = ZestPrimarySoft,
                title = "AI Investor Matching",
                subtitle = "Rank investors by thesis, check size, stage, and past investments."
            )
            FeatureHighlightCard(
                icon = Icons.Outlined.MailOutline,
                tint = ZestTertiary,
                bg = ZestTertiarySoft,
                title = "Bulk Outreach & Analytics",
                subtitle = "Track opens, clicks, replies, bounces, and funds raised per round."
            )
            FeatureHighlightCard(
                icon = Icons.Outlined.NotificationsActive,
                tint = ZestSecondary,
                bg = ZestSecondarySoft,
                title = "Smart Follow-Up Reminders",
                subtitle = "Catch silent investors automatically and nudge them right on time."
            )
            FeatureHighlightCard(
                icon = Icons.Outlined.Nfc,
                tint = ZestSuccess,
                bg = ZestSuccessSoft,
                title = "12-Style Digital & NFC Card",
                subtitle = "Tap via NFC, show QR, share vCard, or export an HD PNG card."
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ZestInk
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZestInk2
                )
            }
        }
    }
}

@Composable
private fun IdentityStepContent(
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
    tagline: String, onTaglineChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Your Founder Identity",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = ZestInk
        )
        Text(
            text = "These details power your digital business card, QR code, NFC tag, and vCard.",
            style = MaterialTheme.typography.bodySmall,
            color = ZestInk2
        )
        OnboardingField("Full name", fullName, onFullNameChange)
        OnboardingField("Title / Role", title, onTitleChange)
        OnboardingField("Company / Startup", company, onCompanyChange)
        OnboardingField("Work email", email, onEmailChange, KeyboardType.Email)
        OnboardingField("Phone (optional)", phone, onPhoneChange, KeyboardType.Phone)
        OnboardingField("Pitch deck URL (optional)", pitchDeckUrl, onPitchDeckChange, KeyboardType.Uri)
        OnboardingField("Website URL (optional)", websiteUrl, onWebsiteChange, KeyboardType.Uri)
        OnboardingField("Location (e.g., San Francisco, CA)", location, onLocationChange)
        OnboardingField("LinkedIn handle (optional)", linkedinHandle, onLinkedinChange)
        OnboardingField("X / Twitter handle (optional)", xHandle, onXChange)
        OnboardingField("One-line pitch tagline", tagline, onTaglineChange, singleLine = false)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CardDesignStepContent(
    profile: FounderProfile,
    selectedDesignId: String,
    showQrOnCard: Boolean,
    nfcChipEnabled: Boolean,
    onSelectDesign: (String) -> Unit,
    onToggleQr: (Boolean) -> Unit,
    onToggleNfc: (Boolean) -> Unit
) {
    val design = remember(selectedDesignId) { CardDesignCatalog.find(selectedDesignId) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            border = BorderStroke(1.dp, ZestLine)
        ) {
            Image(
                painter = painterResource(R.drawable.img_onboarding_nfc),
                contentDescription = "Tap NFC business card illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Pick Your Card Style",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = ZestInk
            )
            Text(
                text = "12 distinct card looks — switch anytime from your Profile page.",
                style = MaterialTheme.typography.bodySmall,
                color = ZestInk2
            )
        }
        FlippableBusinessCard(
            profile = profile,
            design = design,
            showFlipHint = true
        )
        CardDesignPickerRow(
            profile = profile,
            selectedDesignId = selectedDesignId,
            onSelectDesign = onSelectDesign
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ZestSurface,
            border = BorderStroke(1.dp, ZestLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show QR on card front", fontWeight = FontWeight.SemiBold, color = ZestInk)
                        Text("Makes scanning instant in person", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                    }
                    Switch(checked = showQrOnCard, onCheckedChange = onToggleQr)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Allow NFC chip sharing", fontWeight = FontWeight.SemiBold, color = ZestInk)
                        Text("Enables writing & scanning NDEF tags", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                    }
                    Switch(checked = nfcChipEnabled, onCheckedChange = onToggleNfc)
                }
            }
        }
    }
}

@Composable
private fun FirstRoundStepContent(
    hasExistingProject: Boolean,
    roundName: String, onRoundNameChange: (String) -> Unit,
    roundType: String, onRoundTypeChange: (String) -> Unit,
    targetRaiseText: String, onTargetRaiseChange: (String) -> Unit,
    currency: String, onCurrencyChange: (String) -> Unit,
    industry: String, onIndustryChange: (String) -> Unit,
    geography: String, onGeographyChange: (String) -> Unit,
    thesis: String, onThesisChange: (String) -> Unit,
    traction: String, onTractionChange: (String) -> Unit,
    slaDaysText: String, onSlaDaysChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (hasExistingProject) "Add Another Round?" else "Launch Your First Round",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = ZestInk
        )
        Text(
            text = "Give AI investor matching context on what you're raising, or skip and create it later.",
            style = MaterialTheme.typography.bodySmall,
            color = ZestInk2
        )
        OnboardingField("Project / round name (e.g., Acme Seed)", roundName, onRoundNameChange)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OnboardingField(
                label = "Round type",
                value = roundType,
                onValueChange = onRoundTypeChange,
                modifier = Modifier.weight(1f)
            )
            OnboardingField(
                label = "Currency",
                value = currency,
                onValueChange = onCurrencyChange,
                modifier = Modifier.width(108.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OnboardingField(
                label = "Target raise",
                value = targetRaiseText,
                onValueChange = onTargetRaiseChange,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
            OnboardingField(
                label = "SLA days",
                value = slaDaysText,
                onValueChange = onSlaDaysChange,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.width(108.dp)
            )
        }
        OnboardingField("Industry focus (e.g., B2B AI SaaS)", industry, onIndustryChange)
        OnboardingField("Geography (e.g., US, EU, Global)", geography, onGeographyChange)
        OnboardingField("Thesis summary", thesis, onThesisChange, singleLine = false)
        OnboardingField("Traction highlights", traction, onTractionChange, singleLine = false)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun OnboardingField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    )
}
