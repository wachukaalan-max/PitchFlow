package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Widgets
import coil.compose.AsyncImage
import java.util.Calendar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.AiRepository
import com.example.data.PitchFlowRepository
import com.example.data.PreferencesManager
import com.example.notifications.NotificationHelper
import com.example.ui.MainTab
import com.example.ui.PitchFlowViewModel
import com.example.ui.components.ZestPillButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.example.core.findActivity
import com.example.ui.components.DevicePermissionsSetupSheet
import com.example.ui.components.FloatingAiCoachOverlay
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPillSurface
import com.example.ui.components.LiquidGlassPlatformBar
import com.example.ui.components.ZestToastHost
import com.example.ui.components.liquidGlassRimBrush
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.rememberLiquidBackdropBlur
import com.example.data.CardAssetHelper
import com.example.data.FounderPreferences
import com.example.data.FounderProfile
import com.example.data.NfcAvailability
import com.example.data.NfcCardHelper
import com.example.data.Project
import com.example.data.SavedAccountSummary
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateProjectSheet
import com.example.ui.screens.EditProjectSheet
import com.example.ui.screens.LiquidProjectSwitcherPopover
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OutreachScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PerksScreen
import com.example.ui.screens.PipelineScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.PitchFlowTheme
import com.example.ui.theme.resolveDarkTheme
import com.example.ui.theme.ZestBackground
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestInverse
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSecondarySoft
import com.example.ui.theme.ZestSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private data class NotificationDeepLink(
    val openTab: String? = null,
    val studioSubTab: String? = null,
    val investorId: String? = null,
    val projectId: String? = null,
    val nonce: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<NotificationDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI or ViewModels
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannels(this)
        pendingDeepLink = extractDeepLink(intent)

        enableEdgeToEdge()
        setContent {
            val rootContext = LocalContext.current
            val rootPrefsManager = remember(rootContext) { PreferencesManager(rootContext.applicationContext) }
            val rootPrefs by rootPrefsManager.preferences.collectAsStateWithLifecycle(initialValue = FounderPreferences())
            val isDark = resolveDarkTheme(rootPrefs.themeMode)
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }
            PitchFlowTheme(themeMode = rootPrefs.themeMode) {
                PitchFlowRoot(
                    deepLink = pendingDeepLink,
                    onConsumeDeepLink = { pendingDeepLink = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLink(intent)?.let { pendingDeepLink = it }
    }

    private fun extractDeepLink(intent: Intent?): NotificationDeepLink? {
        val tab = intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB) ?: return null
        return NotificationDeepLink(
            openTab = tab,
            studioSubTab = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_STUDIO_SUBTAB),
            investorId = intent.getStringExtra(NotificationHelper.EXTRA_FOCUS_INVESTOR_ID),
            projectId = intent.getStringExtra(NotificationHelper.EXTRA_FOCUS_PROJECT_ID)
        )
    }
}

@Composable
private fun PitchFlowRoot(
    deepLink: NotificationDeepLink?,
    onConsumeDeepLink: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var allowAutoSignIn by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null && !allowAutoSignIn) {
                allowAutoSignIn = true
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(
            allowAutoSignIn = allowAutoSignIn,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email ?: "Solo Founder"
        val displayName = currentUser!!.displayName.orEmpty()
        val photoUrl = currentUser!!.photoUrl?.toString().orEmpty()
        key(uid) {
            PitchFlowWorkspace(
                currentUserId = uid,
                userEmail = email,
                userDisplayName = displayName,
                userPhotoUrl = photoUrl,
                deepLink = deepLink,
                onConsumeDeepLink = onConsumeDeepLink
            )
        }
    }
}

@Composable
private fun PitchFlowWorkspace(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    userPhotoUrl: String,
    deepLink: NotificationDeepLink?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: PitchFlowViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                PitchFlowViewModel(
                    appContext = context.applicationContext,
                    repository = PitchFlowRepository(context),
                    aiRepository = AiRepository(),
                    prefsManager = PreferencesManager(context.applicationContext)
                )
            }
        }
    )

    val workspace by vm.workspace.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val profileLoaded by vm.profileLoaded.collectAsStateWithLifecycle()
    val activeProject by vm.activeProject.collectAsStateWithLifecycle()
    val selectedProjectId by vm.selectedProjectId.collectAsStateWithLifecycle()
    val analytics by vm.analytics.collectAsStateWithLifecycle()
    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val errorMessage by vm.errorMessage.collectAsStateWithLifecycle()
    val matchState by vm.matchState.collectAsStateWithLifecycle()
    val draftTemplateState by vm.draftTemplateState.collectAsStateWithLifecycle()
    val briefingState by vm.briefingState.collectAsStateWithLifecycle()
    val chatStreamingState by vm.chatStreamingState.collectAsStateWithLifecycle()
    val preCallBriefState by vm.preCallBriefState.collectAsStateWithLifecycle()
    val projectSuggestionState by vm.projectSuggestionState.collectAsStateWithLifecycle()
    val autopilotAuditState by vm.autopilotAuditState.collectAsStateWithLifecycle()
    val autopilotDrafts by vm.autopilotDrafts.collectAsStateWithLifecycle()
    val gmailSyncing by vm.gmailSyncing.collectAsStateWithLifecycle()
    val gmailDraftReplyState by vm.gmailDraftReplyState.collectAsStateWithLifecycle()
    val perkSearchState by vm.perkSearchState.collectAsStateWithLifecycle()
    val perkOutreachState by vm.perkOutreachState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.OVERVIEW) }
    var focusInvestorId by remember { mutableStateOf<String?>(null) }
    var openStudioTasksSignal by remember { mutableStateOf(0) }
    var showProjectSwitcher by remember { mutableStateOf(false) }
    var showCreateProject by remember { mutableStateOf(false) }
    var projectToEdit by remember { mutableStateOf<Project?>(null) }
    var queuedEmailIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showProfileScreen by remember { mutableStateOf(false) }
    var replayingOnboarding by remember { mutableStateOf(false) }
    var unlocked by remember { mutableStateOf(true) }
    var lockCheckedOnLaunch by remember { mutableStateOf(false) }
    var triggerPromptSignal by remember { mutableStateOf(0) }
    var showAiCoach by remember { mutableStateOf(false) }
    var showDeviceSetupSheet by remember { mutableStateOf(false) }
    var checkedDeviceSetupOnLaunch by remember { mutableStateOf(false) }
    var projectPillBottomPx by remember { mutableIntStateOf(0) }
    var projectPillCenterXPx by remember { mutableIntStateOf(0) }
    val activity = remember(context) { context.findActivity() }

    val effectiveProfile = remember(profile, currentUserId, userEmail, userDisplayName) {
        profile ?: FounderProfile(
            userId = currentUserId,
            fullName = userDisplayName.ifBlank { userEmail.substringBefore("@").replaceFirstChar { it.uppercaseChar() } },
            title = "Founder & CEO",
            email = userEmail
        )
    }

    LaunchedEffect(deepLink?.nonce) {
        if (deepLink != null) {
            if (!deepLink.projectId.isNullOrBlank()) {
                vm.selectProject(deepLink.projectId)
            }
            when (deepLink.openTab) {
                "pipeline" -> {
                    currentTab = MainTab.PIPELINE
                    focusInvestorId = deepLink.investorId
                }
                "studio" -> {
                    currentTab = MainTab.STUDIO
                    if (deepLink.studioSubTab == "tasks") openStudioTasksSignal++
                }
            }
            onConsumeDeepLink()
        }
    }

    val snackHost = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.snackMessages.collect { msg -> snackHost.showSnackbar(msg) }
    }

    LaunchedEffect(profileLoaded, preferences.appLockEnabled) {
        if (!lockCheckedOnLaunch && profileLoaded) {
            lockCheckedOnLaunch = true
            if (preferences.appLockEnabled) {
                val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                if (km?.isDeviceSecure == true && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    unlocked = false
                    triggerPromptSignal++
                }
            }
        }
    }

    // Save active Google founder account metadata (capped at 2 accounts in PreferencesManager)
    LaunchedEffect(profileLoaded, currentUserId, effectiveProfile.fullName, userEmail, effectiveProfile.founderAvatarThumbB64) {
        if (profileLoaded && currentUserId.isNotBlank() && userEmail.isNotBlank()) {
            vm.saveAccountSummary(
                SavedAccountSummary(
                    uid = currentUserId,
                    displayName = effectiveProfile.fullName.ifBlank { userDisplayName.ifBlank { userEmail.substringBefore("@") } },
                    email = userEmail,
                    avatarThumbB64 = effectiveProfile.founderAvatarThumbB64
                )
            )
        }
    }

    // Proactively guide user through Always-Ready NFC & Biometrics once after onboarding on v2.1.2
    val onboardingDone = !replayingOnboarding && profile != null && profile!!.onboardingCompleted && profile!!.termsAccepted
    LaunchedEffect(onboardingDone, unlocked, preferences.devicePermissionsPromptedV212) {
        if (onboardingDone && unlocked && !checkedDeviceSetupOnLaunch) {
            checkedDeviceSetupOnLaunch = true
            if (!preferences.devicePermissionsPromptedV212) {
                showDeviceSetupSheet = true
            }
        }
    }

    // Foreground Always-Ready NFC reader mode when enabled and ProfileScreen isn't managing NFC write mode
    val nfcAvailability = remember(context) { NfcCardHelper.checkAvailability(context) }
    DisposableEffect(preferences.nfcAlwaysReady, nfcAvailability, showProfileScreen, unlocked, activity) {
        if (preferences.nfcAlwaysReady &&
            nfcAvailability == NfcAvailability.AVAILABLE_ENABLED &&
            !showProfileScreen &&
            unlocked &&
            activity != null
        ) {
            NfcCardHelper.enableReaderMode(activity) { tag ->
                val parsed = NfcCardHelper.parseContactFromTag(tag)
                activity.runOnUiThread {
                    if (parsed != null) {
                        vm.addScannedContactToPipeline(parsed)
                    } else {
                        vm.notify("NFC tag detected — open your Founder Card to write or format tags.")
                    }
                }
            }
            onDispose { NfcCardHelper.disableReaderMode(activity) }
        } else {
            onDispose {}
        }
    }

    fun launchBiometricPrompt(onAuthenticated: () -> Unit = { unlocked = true }) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val builder = BiometricPrompt.Builder(context)
                .setTitle("Verify with Biometrics")
                .setSubtitle("Use Face, Fingerprint, or screen lock for PitchFlow")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            } else {
                builder.setNegativeButton("Cancel", context.mainExecutor) { _, _ -> }
            }
            val prompt = builder.build()
            prompt.authenticate(
                CancellationSignal(),
                context.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onAuthenticated()
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        if (unlocked && errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED) {
                            vm.notify(errString?.toString() ?: "Biometric check cancelled")
                        }
                    }
                }
            )
        } else {
            onAuthenticated()
        }
    }

    LaunchedEffect(triggerPromptSignal, unlocked) {
        if (!unlocked && triggerPromptSignal > 0) {
            launchBiometricPrompt()
        }
    }

    if (!unlocked) {
        Box(
            modifier = Modifier.fillMaxSize().background(ZestBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("PitchFlow Locked", style = MaterialTheme.typography.headlineSmall, color = ZestInk)
                Spacer(Modifier.height(16.dp))
                ZestPillButton(
                    text = "Unlock with Biometrics",
                    onClick = { launchBiometricPrompt() },
                    testTag = "biometric_unlock_button"
                )
            }
        }
        return
    }

    if (!profileLoaded) {
        Box(
            modifier = Modifier.fillMaxSize().background(ZestBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ZestPrimary)
        }
        return
    }

    if (replayingOnboarding || profile == null || !profile!!.onboardingCompleted || !profile!!.termsAccepted) {
        OnboardingScreen(
            initialProfile = effectiveProfile,
            hasExistingProject = workspace.projects.isNotEmpty(),
            projectSuggestionState = projectSuggestionState,
            onSuggestProject = { notes, attachments, bitmaps ->
                vm.suggestProjectFromAttachments(notes, attachments, bitmaps)
            },
            onClearSuggestion = { vm.clearProjectSuggestion() },
            onFinish = { updatedProfile, roundInput ->
                vm.completeOnboarding(updatedProfile, roundInput) {
                    replayingOnboarding = false
                }
            },
            onCancelReplay = if (replayingOnboarding) ({ replayingOnboarding = false }) else null
        )
        return
    }

    if (showProfileScreen) {
        Scaffold(
            containerColor = ZestBackground,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { ZestToastHost(snackHost, modifier = Modifier.navigationBarsPadding().padding(bottom = 16.dp)) }
        ) { inner ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
            ) {
                ProfileScreen(
                    profile = effectiveProfile,
                    hasActiveProject = activeProject != null,
                    activeProjectName = activeProject?.name.orEmpty(),
                    activeProjectIndustry = activeProject?.industryFocus.orEmpty(),
                    onBack = { showProfileScreen = false },
                    onSaveProfile = { vm.saveFounderProfile(it) },
                    onAddScannedContactToPipeline = { vm.addScannedContactToPipeline(it) },
                    onReplayOnboarding = {
                        showProfileScreen = false
                        replayingOnboarding = true
                    },
                    onSignOut = {
                        showProfileScreen = false
                        signOutUser(credentialManager, scope)
                    },
                    onShowMessage = { vm.notify(it) },
                    appLockEnabled = preferences.appLockEnabled,
                    onToggleAppLock = { vm.updateAppLockEnabled(it) },
                    onLockNow = {
                        unlocked = false
                        triggerPromptSignal++
                    },
                    themeMode = preferences.themeMode,
                    onUpdateThemeMode = { vm.updateThemeMode(it) },
                    cardCustomAccentHex = preferences.cardCustomAccentHex,
                    onUpdateCardAccent = { vm.updateCardCustomAccentHex(it) },
                    cardEventTag = preferences.cardEventTag,
                    onUpdateCardEventTag = { vm.updateCardEventTag(it) },
                    founderAvatarPath = preferences.founderAvatarPath,
                    companyLogoPath = preferences.companyLogoPath,
                    onUpdateFounderAvatarAsset = { localPath, thumbB64 ->
                        vm.updateFounderAvatarAsset(localPath, thumbB64, effectiveProfile)
                    },
                    onUpdateCompanyLogoAsset = { localPath, thumbB64 ->
                        vm.updateCompanyLogoAsset(localPath, thumbB64, effectiveProfile)
                    },
                    savedAccounts = preferences.savedAccounts,
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    nfcAlwaysReady = preferences.nfcAlwaysReady,
                    onToggleNfcAlwaysReady = { enabled ->
                        vm.updateNfcAlwaysReady(enabled)
                        if (enabled) vm.notify("Always-Ready NFC enabled")
                    },
                    onOpenDeviceSetup = { showDeviceSetupSheet = true },
                    onSwitchAccount = {
                        showProfileScreen = false
                        signOutUser(credentialManager, scope)
                    },
                    onRemoveSavedAccount = { uid ->
                        vm.removeSavedAccount(uid)
                        vm.notify("Removed saved account")
                    }
                )
            }
        }
        if (showDeviceSetupSheet) {
            DevicePermissionsSetupSheet(
                nfcAlwaysReady = preferences.nfcAlwaysReady,
                appLockEnabled = preferences.appLockEnabled,
                onToggleNfcAlwaysReady = { enabled ->
                    vm.updateNfcAlwaysReady(enabled)
                    if (enabled) vm.saveFounderProfile(effectiveProfile.copy(nfcChipEnabled = true))
                },
                onRequestBiometricVerification = {
                    launchBiometricPrompt {
                        vm.updateAppLockEnabled(true)
                        vm.notify("Face / Fingerprint verified — biometric unlock active")
                    }
                },
                onToggleAppLock = { vm.updateAppLockEnabled(it) },
                onDismiss = {
                    showDeviceSetupSheet = false
                    vm.markDevicePermissionsPrompted()
                }
            )
        }
        return
    }

    val scopedProjectId = selectedProjectId ?: activeProject?.id
    val scopedStages = remember(workspace.stages, scopedProjectId) {
        if (scopedProjectId == null) emptyList()
        else workspace.stages.filter { it.projectId == scopedProjectId }
    }
    val scopedInvestors = remember(workspace.investors, scopedProjectId) {
        if (scopedProjectId == null) emptyList()
        else workspace.investors.filter { it.projectId == scopedProjectId }
    }
    val scopedCampaigns = remember(workspace.campaigns, scopedProjectId) {
        if (scopedProjectId == null) emptyList()
        else workspace.campaigns.filter { it.projectId == scopedProjectId }
    }
    val scopedRecipients = remember(workspace.recipients, scopedProjectId) {
        if (scopedProjectId == null) emptyList()
        else workspace.recipients.filter { it.projectId == scopedProjectId }
    }
    val scopedMeetings = remember(workspace.meetings, scopedProjectId) {
        if (scopedProjectId == null) workspace.meetings
        else workspace.meetings.filter { it.projectId == scopedProjectId }
    }
    val scopedTasks = remember(workspace.tasks, scopedProjectId) {
        if (scopedProjectId == null) workspace.tasks
        else workspace.tasks.filter { it.projectId == scopedProjectId }
    }

    val backdropBlur = rememberLiquidBackdropBlur(isOpen = showAiCoach || showProjectSwitcher)

    Box(modifier = Modifier.fillMaxSize().background(ZestBackground)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ZestBackground)
                .then(
                    if (backdropBlur > 0.dp) {
                        Modifier.blur(
                            radius = backdropBlur,
                            edgeTreatment = BlurredEdgeTreatment.Rectangle
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
            containerColor = ZestBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                ZestToastHost(
                    hostState = snackHost,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = if (useRail) 16.dp else 94.dp, start = 16.dp, end = 16.dp)
                )
            },
            topBar = {
                LiquidGlassPlatformBar(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val firstName = remember(effectiveProfile.fullName, userDisplayName, userEmail) {
                        effectiveProfile.fullName.ifBlank { userDisplayName }
                            .trim()
                            .substringBefore(" ")
                            .ifBlank { userEmail.substringBefore("@").replaceFirstChar { it.uppercaseChar() } }
                    }
                    val (greetingText, greetingIcon) = remember {
                        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                        when (hour) {
                            in 5..11 -> "Good morning" to Icons.Rounded.WbSunny
                            in 12..16 -> "Good afternoon" to Icons.Rounded.WbSunny
                            in 17..20 -> "Good evening" to Icons.Rounded.WbTwilight
                            else -> "Good night" to Icons.Rounded.NightsStay
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Time-based greeting + liquid glass project switcher pill
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = greetingIcon,
                                    contentDescription = null,
                                    tint = ZestSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$greetingText, $firstName",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ZestInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("topbar_greeting")
                                )
                            }
                            LiquidGlassPillSurface(
                                onClick = { showProjectSwitcher = !showProjectSwitcher },
                                selected = showProjectSwitcher,
                                accent = ZestPrimary,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                testTag = "project_switcher_pill",
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    projectPillBottomPx = (pos.y + coords.size.height).toInt()
                                    projectPillCenterXPx = (pos.x + coords.size.width / 2f).toInt()
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(ZestPrimary)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            workspace.projects.isEmpty() -> "No Projects"
                                            selectedProjectId == null -> "All Projects"
                                            else -> activeProject?.name ?: "Select Project"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ZestInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = "Switch project",
                                        tint = ZestInk2,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        // Right: Glass New Project button + Glass-rimmed User Avatar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            LiquidGlassIconButton(
                                onClick = { showCreateProject = true },
                                icon = Icons.Rounded.Add,
                                contentDescription = "New project",
                                tint = ZestPrimary,
                                accent = ZestPrimary,
                                visualSize = 38.dp,
                                iconSize = 20.dp,
                                testTag = "topbar_new_project_btn"
                            )
                            val initials = remember(effectiveProfile.fullName, userEmail) {
                                val src = effectiveProfile.fullName.ifBlank { userEmail.substringBefore("@") }
                                src.trim().split(Regex("\\s+"))
                                    .filter { it.isNotEmpty() }
                                    .take(2)
                                    .map { it.first().uppercaseChar() }
                                    .joinToString("")
                                    .ifEmpty { "F" }
                            }
                            val topAvatarBitmap = remember(preferences.founderAvatarPath, effectiveProfile.founderAvatarThumbB64) {
                                CardAssetHelper.loadBestBitmap(
                                    localPath = preferences.founderAvatarPath,
                                    cloudThumbB64 = effectiveProfile.founderAvatarThumbB64
                                )
                            }
                            val avatarRim = liquidGlassRimBrush(accent = ZestPrimary, strong = true)
                            IconButton(
                                onClick = { showProfileScreen = true },
                                modifier = Modifier.testTag("topbar_profile_avatar_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, avatarRim, CircleShape)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(ZestPrimarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        topAvatarBitmap != null -> Image(
                                            bitmap = topAvatarBitmap.asImageBitmap(),
                                            contentDescription = "Open founder profile",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        userPhotoUrl.isNotBlank() -> AsyncImage(
                                            model = userPhotoUrl,
                                            contentDescription = "Open founder profile",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        else -> Text(
                                            text = initials,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ZestPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                        if (errorMessage != null) {
                            Surface(
                                onClick = { vm.clearError() },
                                shape = RoundedCornerShape(14.dp),
                                color = ZestDangerSoft,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "$errorMessage (Tap to dismiss)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZestDanger,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                }
            },
            bottomBar = {
                if (!useRail) {
                    FloatingPillNavBar(
                        currentTab = currentTab,
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ZestSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ZestPrimary,
                                    selectedTextColor = ZestPrimary,
                                    indicatorColor = ZestPrimarySoft
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = currentTab,
                        label = "main_tab_transition",
                        modifier = Modifier.fillMaxSize().testTag("main_tab_content")
                    ) { tab ->
                    when (tab) {
                        MainTab.OVERVIEW -> OverviewScreen(
                            analytics = analytics,
                            activeProject = activeProject,
                            isAllProjects = selectedProjectId == null && workspace.projects.size > 1,
                            hasProjects = workspace.projects.isNotEmpty(),
                            onCreateProject = { showCreateProject = true },
                            onSelectProject = { vm.selectProject(it) },
                            onScheduleUnresponsive = { vm.scheduleUnresponsiveFollowUp(it) },
                            onAutoScheduleAllUnresponsive = { vm.autoScheduleAllUnresponsive(it) },
                            onOpenInvestor = { projectId, invId ->
                                vm.selectProject(projectId)
                                focusInvestorId = invId
                                currentTab = MainTab.PIPELINE
                            },
                            onGoToMatch = { currentTab = MainTab.MATCH },
                            onGoToOutreach = { currentTab = MainTab.OUTREACH },
                            onGoToPipeline = { currentTab = MainTab.PIPELINE },
                            onGoToPerks = { currentTab = MainTab.PERKS },
                            onOpenAiCoach = { showAiCoach = true },
                            gmailTotal = workspace.gmailMessages.size,
                            gmailUnread = workspace.gmailMessages.count { it.unread },
                            gmailPositive = workspace.gmailMessages.count { it.sentimentTag == "POSITIVE" },
                            top90Investors = workspace.investors.count { it.fitScore >= 90L },
                            avgSuccessRatePct = workspace.investors
                                .map { it.successRatePct.toInt() }
                                .filter { it > 0 }
                                .takeIf { it.isNotEmpty() }
                                ?.average()?.toInt() ?: 0,
                            savedPerksCount = workspace.perkLeads.size,
                            requestedPerksCount = workspace.perkLeads.count { it.status == "REQUESTED" || it.status == "REPLIED" || it.status == "RECEIVED" },
                            autopilotActionsCount = workspace.autopilotActions.size,
                            autopilotEnabled = preferences.autopilotEnabled,
                            onGoToStudio = {
                                openStudioTasksSignal++
                                currentTab = MainTab.STUDIO
                            }
                        )
                        MainTab.PERKS -> PerksScreen(
                            activeProject = activeProject,
                            savedLeads = workspace.perkLeads,
                            searchState = perkSearchState,
                            outreachState = perkOutreachState,
                            gmailConnected = preferences.gmailAccessToken.isNotBlank(),
                            onSearch = { q, cat -> vm.searchFreePartsAndPerks(q, cat) },
                            onGenerateOutreach = { lead -> vm.generatePerkOutreach(lead) },
                            onClearOutreach = { vm.clearPerkOutreachState() },
                            onSaveLead = { lead -> vm.savePerkLead(lead) },
                            onUpdateStatus = { id, status -> vm.updatePerkLeadStatus(id, status) },
                            onDeleteLead = { id -> vm.deletePerkLead(id) },
                            onSendGmail = { to, subj, body -> vm.sendGmailEmail(to, subj, body) },
                            onNotify = { vm.notify(it) }
                        )
                        MainTab.PIPELINE -> PipelineScreen(
                            activeProject = activeProject,
                            stages = scopedStages,
                            investors = scopedInvestors,
                            notes = workspace.notes,
                            stageEvents = workspace.stageEvents,
                            tasks = scopedTasks,
                            unresponsiveDetails = analytics.unresponsiveDetails,
                            notificationsEnabled = preferences.notificationsEnabled,
                            focusInvestorId = focusInvestorId,
                            onConsumeFocusInvestor = { focusInvestorId = null },
                            preCallBriefState = preCallBriefState,
                            onCreateProject = { showCreateProject = true },
                            onAddInvestor = { inv, stLabel -> vm.addInvestor(inv, stLabel) },
                            onMoveInvestor = { inv, st -> vm.moveInvestorStage(inv, st) },
                            onUpdateCommitment = { id, st, amt -> vm.updateCommitment(id, st, amt) },
                            onUpdateResponse = { id, st -> vm.updateResponse(id, st) },
                            onToggleDnc = { inv, dnc -> vm.toggleInvestorDnc(inv, dnc) },
                            onDeleteInvestor = { inv, cb -> vm.deleteInvestor(inv, cb) },
                            onAddNote = { p, i, b -> vm.addNote(p, i, b) },
                            onAddTask = { p, i, n, t, due, pr, notes -> vm.addTask(p, i, n, t, due, pr, notes) },
                            onToggleTask = { vm.toggleTask(it) },
                            onSnoozeTask = { t, d -> vm.snoozeTaskByDays(t, d) },
                            onRescheduleTask = { t, due, pr, notes -> vm.rescheduleTask(t, due, pr, notes) },
                            onDeleteTask = { vm.deleteTask(it) },
                            onAutoScheduleAllUnresponsive = { vm.autoScheduleAllUnresponsive(it) },
                            onScheduleUnresponsive = { vm.scheduleUnresponsiveFollowUp(it) },
                            onGeneratePreCallBrief = { inv, p -> vm.generatePreCallBrief(inv, p) },
                            onAddStage = { p, l, k, c -> vm.addStage(p, l, k, c) },
                            onUpdateStage = { st, l, k, arch -> vm.updateStage(st, l, k, arch) },
                            onMoveStageOrder = { st, d -> vm.moveStageOrder(st, d) },
                            onBulkMoveInvestors = { invs, st -> vm.bulkMoveInvestors(invs, st) },
                            onBulkMarkDnc = { invs -> vm.bulkMarkDnc(invs) },
                            onBulkDeleteInvestors = { invs -> vm.bulkDeleteInvestors(invs) },
                            onBulkQueueEmail = { ids ->
                                queuedEmailIds = ids
                                currentTab = MainTab.OUTREACH
                            },
                            onMergeDuplicates = { primary, others -> vm.mergeDuplicateInvestors(primary, others) }
                        )
                        MainTab.MATCH -> MatchScreen(
                            activeProject = activeProject,
                            entryStage = scopedStages.filter { !it.archived }.minByOrNull { it.position },
                            matchState = matchState,
                            existingFirmNames = scopedInvestors.map { it.firmName }.toSet(),
                            onRunMatch = { n, ind, r, t, g, tr, th ->
                                vm.runInvestorMatcher(n, ind, r, t, g, tr, th)
                            },
                            onAddInvestor = { inv, stLabel -> vm.addInvestor(inv, stLabel) },
                            onCreateProject = { showCreateProject = true }
                        )
                        MainTab.OUTREACH -> OutreachScreen(
                            activeProject = activeProject,
                            investors = scopedInvestors,
                            campaigns = scopedCampaigns,
                            recipients = scopedRecipients,
                            dncEntries = workspace.dncEntries,
                            gmailMessages = workspace.gmailMessages,
                            gmailSyncing = gmailSyncing,
                            gmailDraftReplyState = gmailDraftReplyState,
                            preferences = preferences,
                            userEmail = userEmail,
                            founderName = effectiveProfile.fullName.ifBlank { userDisplayName.ifBlank { "Founder" } },
                            draftTemplateState = draftTemplateState,
                            preselectedInvestorIds = queuedEmailIds,
                            onConsumePreselected = { queuedEmailIds = emptySet() },
                            onGenerateTemplate = { p, tone -> vm.generateEmailTemplate(p, tone) },
                            onClearDraftState = { vm.clearDraftTemplateState() },
                            onConnectGmailAuthorized = { token, email -> vm.connectGmailWithAuthorizedToken(token, email) },
                            onConnectGmailToken = { token -> vm.connectGmailWithToken(token) },
                            onSyncGmail = { vm.syncGmailInbox() },
                            onDisconnectGmail = { vm.disconnectGmail() },
                            onDraftGmailReply = { msg -> vm.draftGmailReply(msg) },
                            onClearGmailReplyState = { vm.clearGmailReplyState() },
                            onSendGmailEmail = { to, subject, body, threadId ->
                                vm.sendGmailEmail(to, subject, body, threadId)
                            },
                            onLaunchCampaign = { pid, name, subj, body, opt, cap, invs, send ->
                                vm.launchCampaign(pid, name, subj, body, opt, cap, invs, send)
                            },
                            onUpdateRecipient = { rec, del, op, cl, resp ->
                                vm.updateRecipientEvent(rec, del, op, cl, resp)
                            },
                            onCreateProject = { showCreateProject = true }
                        )
                        MainTab.STUDIO -> StudioScreen(
                            activeProject = activeProject,
                            stages = scopedStages,
                            investors = scopedInvestors,
                            campaigns = scopedCampaigns,
                            recipients = scopedRecipients,
                            meetings = scopedMeetings,
                            tasks = scopedTasks,
                            unresponsiveDetails = analytics.unresponsiveDetails,
                            advisorMessages = workspace.advisorMessages,
                            dncEntries = workspace.dncEntries,
                            preferences = preferences,
                            briefingState = briefingState,
                            chatStreamingState = chatStreamingState,
                            userEmail = userEmail,
                            openTasksSignal = openStudioTasksSignal,
                            onAddTask = { p, i, n, t, due, pr, notes -> vm.addTask(p, i, n, t, due, pr, notes) },
                            onToggleTask = { vm.toggleTask(it) },
                            onSnoozeTask = { t, d -> vm.snoozeTaskByDays(t, d) },
                            onRescheduleTask = { t, due, pr, notes -> vm.rescheduleTask(t, due, pr, notes) },
                            onDeleteTask = { vm.deleteTask(it) },
                            onScheduleUnresponsive = { vm.scheduleUnresponsiveFollowUp(it) },
                            onAutoScheduleAllUnresponsive = { vm.autoScheduleAllUnresponsive(it) },
                            onScheduleMeeting = { vm.scheduleMeeting(it) },
                            onUpdateMeetingOutcome = { id, st, out, notes -> vm.updateMeetingOutcome(id, st, out, notes) },
                            onGenerateBriefing = { vm.generateBriefing() },
                            onSaveMemo = { pid, memo -> vm.saveProjectMemo(pid, memo) },
                            onSendAdvisorMessage = { p, m, msg -> vm.sendAdvisorMessage(p, m, msg) },
                            onImportCsvInvestors = { invs, pid -> vm.importCsvInvestors(invs, pid) },
                            onAddDnc = { e, r -> vm.addDnc(e, r) },
                            onRemoveDnc = { vm.removeDnc(it) },
                            onUpdateDailyLimit = { vm.updateDailySendLimit(it) },
                            onUpdateOptOut = { vm.updateOptOutLine(it) },
                            onUpdateFollowUpDays = { vm.updateFollowUpDays(it) },
                            onUpdateNotifications = { vm.updateNotificationsEnabled(it) },
                            onUpdateMeetingReminders = { vm.updateMeetingReminders(it) },
                            onUpdateQuietHours = { vm.updateQuietHoursEnabled(it) },
                            onUpdateReminderCadence = { vm.updateReminderCadenceHours(it) },
                            onUpdateAppLock = { vm.updateAppLockEnabled(it) },
                            onUpdateThemeMode = { vm.updateThemeMode(it) },
                            onSendTestReminder = { vm.sendTestReminderNotification() },
                            onCheckUnresponsiveNow = { vm.checkUnresponsiveNow() },
                            onNotify = { vm.notify(it) },
                            onOpenAiCoach = { showAiCoach = true },
                            onSignOut = { signOutUser(credentialManager, scope) },
                            onDeleteAllData = {
                                vm.deleteAllData { signOutUser(credentialManager, scope) }
                            }
                        )
                    }
                    }
                }
            }
        }
        }

        FloatingAiCoachOverlay(
            isOpen = showAiCoach,
            onOpenChange = { showAiCoach = it },
            activeProject = activeProject,
            advisorMessages = workspace.advisorMessages,
            chatStreamingState = chatStreamingState,
            briefingState = briefingState,
            onSendAdvisorMessage = { p, m, msg -> vm.sendAdvisorMessage(p, m, msg) },
            onGenerateBriefing = { vm.generateBriefing() },
            onCreateProject = { showCreateProject = true },
            onNotify = { vm.notify(it) },
            workspaceProjectsCount = workspace.projects.size,
            workspaceInvestorsCount = workspace.investors.size,
            top90Count = workspace.investors.count { it.fitScore >= 90L },
            gmailMessagesCount = workspace.gmailMessages.size,
            autopilotEnabled = preferences.autopilotEnabled,
            onToggleAutopilot = { vm.updateAutopilotEnabled(it) },
            autopilotAuditState = autopilotAuditState,
            autopilotActions = workspace.autopilotActions,
            autopilotDrafts = autopilotDrafts,
            onRunAutopilotAudit = { vm.runFullAutopilotAudit() },
            onSendAutopilotDraft = { draft ->
                vm.sendGmailEmail(draft.toEmail, draft.subject, draft.body)
            }
        )
        if (showProjectSwitcher) {
            LiquidProjectSwitcherPopover(
                anchorBottomPx = projectPillBottomPx,
                anchorCenterXPx = projectPillCenterXPx,
                summaries = analytics.projectSummaries,
                selectedProjectId = selectedProjectId,
                onSelect = { vm.selectProject(it) },
                onCreateProject = { showCreateProject = true },
                onEditProject = { projectToEdit = it },
                onToggleArchiveProject = { proj, arch -> vm.setProjectArchived(proj, arch) },
                onDeleteProject = { proj -> vm.deleteProjectCascade(proj) },
                onDismiss = { showProjectSwitcher = false }
            )
        }
    }

    projectToEdit?.let { proj ->
        EditProjectSheet(
            project = proj,
            onSave = { updated ->
                vm.updateProjectDetails(updated)
                projectToEdit = null
            },
            onDismiss = { projectToEdit = null }
        )
    }

    if (showCreateProject) {
        CreateProjectSheet(
            projectSuggestionState = projectSuggestionState,
            onSuggestProject = { notes, attachments, bitmaps ->
                vm.suggestProjectFromAttachments(notes, attachments, bitmaps)
            },
            onClearSuggestion = { vm.clearProjectSuggestion() },
            onCreate = { name, round, target, curr, ind, stage, geo, thesis, traction, sla, attachedFiles, attachedSummary, attachedImgCount ->
                vm.createProject(
                    name, round, target, curr, ind, stage, geo, thesis, traction, sla,
                    attachedFiles, attachedSummary, attachedImgCount
                )
            },
            onDismiss = { showCreateProject = false }
        )
    }

    if (showDeviceSetupSheet) {
        DevicePermissionsSetupSheet(
            nfcAlwaysReady = preferences.nfcAlwaysReady,
            appLockEnabled = preferences.appLockEnabled,
            onToggleNfcAlwaysReady = { enabled ->
                vm.updateNfcAlwaysReady(enabled)
                if (enabled) vm.saveFounderProfile(effectiveProfile.copy(nfcChipEnabled = true))
            },
            onRequestBiometricVerification = {
                launchBiometricPrompt {
                    vm.updateAppLockEnabled(true)
                    vm.notify("Face / Fingerprint verified — biometric unlock active")
                }
            },
            onToggleAppLock = { vm.updateAppLockEnabled(it) },
            onDismiss = {
                showDeviceSetupSheet = false
                vm.markDevicePermissionsPrompted()
            }
        )
    }
}

@Composable
private fun FloatingPillNavBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(
                    shape = RoundedCornerShape(32.dp),
                    tint = ZestSurface,
                    accent = ZestPrimary,
                    alpha = 0.16f,
                    borderWidth = 1.0.dp,
                    strongRim = true,
                    animateSheen = true,
                    sheenAlpha = 0.12f,
                    elevation = 18.dp
                )
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .testTag("floating_pill_nav_bar"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) ZestPrimarySoft else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_pill_bg"
                    )
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) ZestPrimary else ZestInk2,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_pill_tint"
                    )
                    val pillRadius by animateDpAsState(
                        targetValue = if (selected) 24.dp else 18.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                        label = "nav_pill_radius"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(pillRadius))
                            .background(pillBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("nav_${tab.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = tabIcon(tab, selected),
                            contentDescription = tab.label,
                            tint = contentTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    MainTab.PIPELINE -> if (selected) Icons.Rounded.Groups else Icons.Outlined.Groups
    MainTab.MATCH -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    MainTab.OUTREACH -> if (selected) Icons.Rounded.MarkEmailRead else Icons.Outlined.MarkEmailRead
    MainTab.PERKS -> if (selected) Icons.Rounded.CardGiftcard else Icons.Outlined.CardGiftcard
    MainTab.STUDIO -> if (selected) Icons.Rounded.Widgets else Icons.Outlined.Widgets
}
