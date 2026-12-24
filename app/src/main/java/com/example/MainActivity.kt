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
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Widgets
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
import com.example.ui.components.FloatingAiCoachOverlay
import com.example.ui.components.rememberCoachBackdropBlur
import com.example.data.CardAssetHelper
import com.example.data.DemoPitchFlowDataSource
import com.example.data.FounderPreferences
import com.example.data.FounderProfile
import com.example.data.Project
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateProjectSheet
import com.example.ui.screens.EditProjectSheet
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OutreachScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PipelineScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProjectSwitcherSheet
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
    var isDemoMode by remember { mutableStateOf(false) }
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

    if (currentUser == null && !isDemoMode) {
        AuthScreen(
            allowAutoSignIn = allowAutoSignIn,
            onAuthSuccess = {
                isDemoMode = false
                currentUser = Firebase.auth.currentUser
            },
            onEnterDemoMode = { isDemoMode = true }
        )
    } else {
        val uid = if (isDemoMode) DemoPitchFlowDataSource.DEMO_USER_ID else currentUser!!.uid
        val email = if (isDemoMode) DemoPitchFlowDataSource.DEMO_EMAIL else (currentUser!!.email ?: "Solo Founder")
        val displayName = if (isDemoMode) DemoPitchFlowDataSource.DEMO_DISPLAY_NAME else currentUser!!.displayName.orEmpty()
        key(if (isDemoMode) "demo_account_session" else uid) {
            PitchFlowWorkspace(
                currentUserId = uid,
                userEmail = email,
                userDisplayName = displayName,
                isDemoMode = isDemoMode,
                onEnterDemoMode = { isDemoMode = true },
                onExitDemoMode = {
                    isDemoMode = false
                    allowAutoSignIn = false
                },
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
    isDemoMode: Boolean,
    onEnterDemoMode: () -> Unit,
    onExitDemoMode: () -> Unit,
    deepLink: NotificationDeepLink?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: PitchFlowViewModel = viewModel(
        key = if (isDemoMode) "demo_account_vm" else currentUserId,
        factory = viewModelFactory {
            initializer {
                PitchFlowViewModel(
                    appContext = context.applicationContext,
                    repository = if (isDemoMode) DemoPitchFlowDataSource() else PitchFlowRepository(context),
                    aiRepository = AiRepository(),
                    prefsManager = PreferencesManager(context.applicationContext),
                    isDemoMode = isDemoMode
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

    fun launchBiometricPrompt() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val builder = BiometricPrompt.Builder(context)
                .setTitle("Unlock PitchFlow")
                .setSubtitle("Verify your identity to open your workspace")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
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
                        unlocked = true
                    }
                }
            )
        } else {
            unlocked = true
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

    if (replayingOnboarding || profile == null || !profile!!.onboardingCompleted) {
        OnboardingScreen(
            initialProfile = effectiveProfile,
            hasExistingProject = workspace.projects.isNotEmpty(),
            onFinish = { updatedProfile, roundInput ->
                vm.completeOnboarding(updatedProfile, roundInput) {
                    replayingOnboarding = false
                }
            },
            onCancelReplay = when {
                replayingOnboarding -> ({ replayingOnboarding = false })
                isDemoMode -> onExitDemoMode
                else -> null
            }
        )
        return
    }

    if (showProfileScreen) {
        Scaffold(
            containerColor = ZestBackground,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(snackHost) }
        ) { inner ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(inner)
            ) {
                ProfileScreen(
                    profile = effectiveProfile,
                    hasActiveProject = activeProject != null,
                    activeProjectName = activeProject?.name.orEmpty(),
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
                    isDemoMode = isDemoMode,
                    onToggleDemoMode = {
                        showProfileScreen = false
                        if (isDemoMode) onExitDemoMode() else onEnterDemoMode()
                    },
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
                    onUpdateFounderAvatarPath = { vm.updateFounderAvatarPath(it) },
                    onUpdateCompanyLogoPath = { vm.updateCompanyLogoPath(it) }
                )
            }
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

    val backdropBlur = rememberCoachBackdropBlur(isOpen = showAiCoach)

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
                SnackbarHost(
                    hostState = snackHost,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = if (useRail) 16.dp else 94.dp, start = 16.dp, end = 16.dp)
                )
            },
            topBar = {
                Surface(
                    color = ZestBackground,
                    modifier = Modifier.fillMaxWidth().statusBarsPadding()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(ZestPrimary, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Surface(
                                    onClick = { showProjectSwitcher = true },
                                    shape = RoundedCornerShape(50),
                                    color = ZestSurface,
                                    border = BorderStroke(1.dp, ZestLine),
                                    modifier = Modifier.testTag("project_switcher_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when {
                                                workspace.projects.isEmpty() -> "No Projects"
                                                selectedProjectId == null -> "All Projects"
                                                else -> activeProject?.name ?: "Select Project"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ZestInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Rounded.ExpandMore, contentDescription = "Switch project", tint = ZestInk2, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showCreateProject = true },
                                    modifier = Modifier.testTag("topbar_new_project_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "New project", tint = ZestPrimary)
                                }
                                val initials = remember(effectiveProfile.fullName, userEmail) {
                                    val src = effectiveProfile.fullName.ifBlank { userEmail.substringBefore("@") }
                                    src.trim().split(Regex("\\s+"))
                                        .filter { it.isNotEmpty() }
                                        .take(2)
                                        .map { it.first().uppercaseChar() }
                                        .joinToString("")
                                        .ifEmpty { "F" }
                                }
                                val topAvatarBitmap = remember(preferences.founderAvatarPath) {
                                    CardAssetHelper.loadBitmap(preferences.founderAvatarPath)
                                }
                                IconButton(
                                    onClick = { showProfileScreen = true },
                                    modifier = Modifier.testTag("topbar_profile_avatar_btn")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ZestInverse),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (topAvatarBitmap != null) {
                                            Image(
                                                bitmap = topAvatarBitmap.asImageBitmap(),
                                                contentDescription = "Open founder profile",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isDemoMode) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ZestSecondarySoft,
                                border = BorderStroke(1.dp, ZestSecondary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("demo_mode_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Demo Account · Sample data (local only)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ZestInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onExitDemoMode,
                                        modifier = Modifier.testTag("exit_demo_banner_btn")
                                    ) {
                                        Text(
                                            text = "Exit Demo",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ZestPrimary
                                        )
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
                    when (currentTab) {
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
                            onGoToStudio = {
                                openStudioTasksSignal++
                                currentTab = MainTab.STUDIO
                            }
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
                            preferences = preferences,
                            draftTemplateState = draftTemplateState,
                            preselectedInvestorIds = queuedEmailIds,
                            onConsumePreselected = { queuedEmailIds = emptySet() },
                            onGenerateTemplate = { p, tone -> vm.generateEmailTemplate(p, tone) },
                            onClearDraftState = { vm.clearDraftTemplateState() },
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
                            onSignOut = {
                                if (isDemoMode) onExitDemoMode()
                                else signOutUser(credentialManager, scope)
                            },
                            onDeleteAllData = {
                                if (isDemoMode) {
                                    vm.deleteAllData { onExitDemoMode() }
                                } else {
                                    vm.deleteAllData { signOutUser(credentialManager, scope) }
                                }
                            }
                        )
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
            onNotify = { vm.notify(it) }
        )
    }

    if (showProjectSwitcher) {
        ProjectSwitcherSheet(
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
            onCreate = { name, round, target, curr, ind, stage, geo, thesis, traction, sla ->
                vm.createProject(name, round, target, curr, ind, stage, geo, thesis, traction, sla)
            },
            onDismiss = { showCreateProject = false }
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
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = ZestSurface.copy(alpha = 0.96f),
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, ZestLine),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("floating_pill_nav_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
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
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    MainTab.PIPELINE -> if (selected) Icons.Rounded.Groups else Icons.Outlined.Groups
    MainTab.MATCH -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    MainTab.OUTREACH -> if (selected) Icons.Rounded.MarkEmailRead else Icons.Outlined.MarkEmailRead
    MainTab.STUDIO -> if (selected) Icons.Rounded.Widgets else Icons.Outlined.Widgets
}
