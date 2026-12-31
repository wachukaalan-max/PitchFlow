package com.example.ui.screens

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.nfc.NfcAdapter
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.findActivity
import com.example.data.CardAssetHelper
import com.example.data.CardDesignCatalog
import com.example.data.CardExportHelper
import com.example.data.FounderProfile
import com.example.data.NfcAvailability
import com.example.data.NfcCardHelper
import com.example.data.PreferencesManager
import com.example.data.SavedAccountSummary
import com.example.data.ScannedContact
import com.example.data.ShareCardMode
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.statusBarsPadding
import com.example.ui.components.DualSlidableCardsPager
import com.example.ui.components.ImageCropEditorDialog
import com.example.ui.components.ZestOutlinedPillButton
import com.example.ui.components.LuxuryCardThemePickerRow
import com.example.ui.theme.ZestBackground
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: FounderProfile,
    hasActiveProject: Boolean,
    activeProjectName: String,
    activeProjectIndustry: String = "",
    onBack: () -> Unit,
    onSaveProfile: (FounderProfile) -> Unit,
    onAddScannedContactToPipeline: (ScannedContact) -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    appLockEnabled: Boolean = false,
    onToggleAppLock: (Boolean) -> Unit = {},
    onLockNow: () -> Unit = {},
    themeMode: String = "SYSTEM",
    onUpdateThemeMode: (String) -> Unit = {},
    cardCustomAccentHex: String = "",
    onUpdateCardAccent: (String) -> Unit = {},
    cardEventTag: String = "",
    onUpdateCardEventTag: (String) -> Unit = {},
    founderAvatarPath: String = "",
    companyLogoPath: String = "",
    onUpdateFounderAvatarAsset: (localPath: String, thumbB64: String) -> Unit = { _, _ -> },
    onUpdateCompanyLogoAsset: (localPath: String, thumbB64: String) -> Unit = { _, _ -> },
    savedAccounts: List<SavedAccountSummary> = emptyList(),
    currentUserId: String = "",
    userEmail: String = "",
    nfcAlwaysReady: Boolean = false,
    onToggleNfcAlwaysReady: (Boolean) -> Unit = {},
    onOpenDeviceSetup: () -> Unit = {},
    onSwitchAccount: () -> Unit = {},
    onRemoveSavedAccount: (String) -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    var activeCardMode by remember { mutableStateOf(ShareCardMode.PERSONAL) }
    val frameStyle = remember(activeProjectIndustry, activeProjectName) {
        CardDesignCatalog.resolveProjectFrameStyle(activeProjectIndustry, activeProjectName)
    }

    val personalBaseDesign = remember(profile.selectedCardDesignId) {
        CardDesignCatalog.find(profile.selectedCardDesignId)
    }
    val businessBaseDesign = remember(profile.businessCardDesignId) {
        CardDesignCatalog.find(profile.businessCardDesignId)
    }
    val personalDesign = remember(personalBaseDesign, cardCustomAccentHex) {
        CardAssetHelper.applyCustomAccent(personalBaseDesign, cardCustomAccentHex)
    }
    val businessDesign = remember(businessBaseDesign, cardCustomAccentHex) {
        CardAssetHelper.applyCustomAccent(businessBaseDesign, cardCustomAccentHex)
    }
    val baseDesign = if (activeCardMode == ShareCardMode.PERSONAL) personalBaseDesign else businessBaseDesign
    val design = if (activeCardMode == ShareCardMode.PERSONAL) personalDesign else businessDesign

    val avatarBitmap = remember(founderAvatarPath, profile.founderAvatarThumbB64) {
        CardAssetHelper.loadBestBitmap(founderAvatarPath, profile.founderAvatarThumbB64)
    }
    val logoBitmap = remember(companyLogoPath, profile.companyLogoThumbB64) {
        CardAssetHelper.loadBestBitmap(companyLogoPath, profile.companyLogoThumbB64)
    }
    var eventTagDraft by remember(cardEventTag) { mutableStateOf(cardEventTag) }

    // Keep real device NFC connected while the NFC switch is ON on this screen
    val nfcAvailability = remember(context) { NfcCardHelper.checkAvailability(context) }
    DisposableEffect(profile.nfcChipEnabled, activeCardMode, profile, activity) {
        if (profile.nfcChipEnabled && nfcAvailability == NfcAvailability.AVAILABLE_ENABLED && activity != null) {
            NfcCardHelper.enableReaderMode(activity) { tag ->
                val msg = NfcCardHelper.buildNdefMessage(profile, activeCardMode)
                val res = NfcCardHelper.writeNdefToTag(tag, msg)
                activity.runOnUiThread {
                    if (res.isSuccess) {
                        val label = if (activeCardMode == ShareCardMode.BUSINESS) "Business Card" else "Personal Card"
                        onShowMessage("Written $label to NFC tag!")
                    } else {
                        val parsed = NfcCardHelper.parseContactFromTag(tag)
                        if (parsed != null) {
                            onAddScannedContactToPipeline(parsed)
                        } else {
                            onShowMessage(res.exceptionOrNull()?.message ?: "NFC tag detected.")
                        }
                    }
                }
            }
            onDispose { NfcCardHelper.disableReaderMode(activity) }
        } else {
            onDispose {}
        }
    }

    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCropTarget by remember { mutableStateOf<String?>(null) } // "founder_avatar" | "company_logo"
    var savingCroppedImage by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    CardAssetHelper.decodeOrientedBitmap(context, uri, 2048)
                }
                res.onSuccess { bmp ->
                    pendingCropBitmap?.recycle()
                    pendingCropBitmap = bmp
                    pendingCropTarget = "founder_avatar"
                }.onFailure {
                    onShowMessage("Couldn't open image. Supported: PNG, JPG, JPEG, WEBP, HEIC.")
                }
            }
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    CardAssetHelper.decodeOrientedBitmap(context, uri, 2048)
                }
                res.onSuccess { bmp ->
                    pendingCropBitmap?.recycle()
                    pendingCropBitmap = bmp
                    pendingCropTarget = "company_logo"
                }.onFailure {
                    onShowMessage("Couldn't open logo. Supported: PNG, JPG, JPEG, WEBP, HEIC.")
                }
            }
        }
    }

    var showEditSheet by remember { mutableStateOf(false) }
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showPngDialog by remember { mutableStateOf(false) }
    var showVCardDialog by remember { mutableStateOf(false) }
    var showNfcSheet by remember { mutableStateOf(false) }
    var pendingSavePng by remember { mutableStateOf<Bitmap?>(null) }

    val savePngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = pendingSavePng
        pendingSavePng = null
        if (uri != null && bmp != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    CardExportHelper.savePngToUri(context, uri, bmp)
                }
                bmp.recycle()
                if (result.isSuccess) onShowMessage("HD business card saved as PNG")
                else onShowMessage("Couldn't save PNG: ${result.exceptionOrNull()?.message ?: "unknown error"}")
            }
        } else {
            bmp?.recycle()
        }
    }

    val saveVCardLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/x-vcard")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val vCard = NfcCardHelper.buildCardVCard(profile, activeCardMode)
                val result = withContext(Dispatchers.IO) {
                    CardExportHelper.saveVCardToUri(context, uri, vCard)
                }
                if (result.isSuccess) onShowMessage("Contact card (.vcf) saved")
                else onShowMessage("Couldn't save vCard")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZestBackground)
    ) {
        // Solid Material 3 Zest header bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ZestSurface,
            contentColor = ZestInk
        ) {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("profile_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = ZestInk,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        val founderHeading = remember(profile.fullName, userEmail) {
                            profile.fullName.trim().ifBlank {
                                userEmail.substringBefore("@").replaceFirstChar { it.uppercaseChar() }.ifBlank { "Founder" }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showAccountSwitcher = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("profile_account_switcher_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = founderHeading,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Switch account",
                                    tint = ZestInk2,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "${design.name} · ${if (activeCardMode == ShareCardMode.BUSINESS) "Business" else "Personal"} Card",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZestInk2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    ZestOutlinedPillButton(
                        text = "Edit",
                        icon = Icons.Outlined.Edit,
                        onClick = { showEditSheet = true },
                        testTag = "profile_edit_btn"
                    )
                }
                HorizontalDivider(color = ZestLine, thickness = 1.dp)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dual slidable, flippable cards hero with floating glass Share hook at end of card toggle row
            item {
                DualSlidableCardsPager(
                    profile = profile,
                    personalDesign = personalDesign,
                    businessDesign = businessDesign,
                    frameStyle = frameStyle,
                    avatarBitmap = avatarBitmap,
                    logoBitmap = logoBitmap,
                    eventTag = cardEventTag,
                    activeProjectName = activeProjectName,
                    onActiveCardChanged = { activeCardMode = it },
                    onShareNfc = { mode ->
                        activeCardMode = mode
                        showNfcSheet = true
                    },
                    onShareQr = { mode ->
                        activeCardMode = mode
                        showQrDialog = true
                    },
                    onSharePng = { mode ->
                        activeCardMode = mode
                        showPngDialog = true
                    },
                    onShareVCard = { mode ->
                        activeCardMode = mode
                        showVCardDialog = true
                    },
                    onShareText = { mode ->
                        activeCardMode = mode
                        CardExportHelper.shareText(
                            context,
                            CardExportHelper.buildShareText(profile)
                        )
                    }
                )
            }

            // 12-design picker + card toggles
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ZestSurface,
                    border = BorderStroke(1.dp, ZestLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Card Designs",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ZestInk
                            )
                            Surface(
                                color = ZestPrimarySoft,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${CardDesignCatalog.allDesigns.size} styles",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = if (activeCardMode == ShareCardMode.PERSONAL) "Personal Card Theme" else "Business Card Theme",
                            style = MaterialTheme.typography.labelMedium,
                            color = ZestInk2
                        )
                        LuxuryCardThemePickerRow(
                            selectedDesignId = if (activeCardMode == ShareCardMode.PERSONAL) {
                                profile.selectedCardDesignId
                            } else {
                                profile.businessCardDesignId
                            },
                            onSelectDesign = { designId ->
                                if (activeCardMode == ShareCardMode.PERSONAL) {
                                    onSaveProfile(profile.copy(selectedCardDesignId = designId))
                                } else {
                                    onSaveProfile(profile.copy(businessCardDesignId = designId))
                                }
                            }
                        )

                        HorizontalDivider(color = ZestLine)

                        // Custom Accent Color Picker
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Custom Accent",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ZestInk
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(CardAssetHelper.accentPresets, key = { it.label }) { preset ->
                                val selected = cardCustomAccentHex.equals(preset.hex, ignoreCase = true)
                                val swatchColor = preset.color ?: baseDesign.accentColor
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onUpdateCardAccent(preset.hex) }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("card_accent_${preset.label.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (selected) Modifier.border(3.dp, ZestInk, CircleShape)
                                                else Modifier.border(1.dp, ZestLine, CircleShape)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "${preset.label} selected",
                                                tint = if (preset.hex == "#E2E8F0") Color(0xFF1A1426) else Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ZestPrimary else ZestInk2
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = ZestLine)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Show QR on card front",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ZestInk
                                )
                                Text(
                                    text = "Embeds a scannable QR code on card & HD PNG export",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZestInk2
                                )
                            }
                            Switch(
                                checked = profile.showQrOnCard,
                                onCheckedChange = { enabled ->
                                    onSaveProfile(profile.copy(showQrOnCard = enabled))
                                },
                                modifier = Modifier.testTag("profile_toggle_qr")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Allow NFC chip sharing",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ZestInk
                                )
                                Text(
                                    text = if (nfcAvailability == NfcAvailability.AVAILABLE_ENABLED && profile.nfcChipEnabled) {
                                        "Live NFC connected · ready to share ${if (activeCardMode == ShareCardMode.BUSINESS) "Business" else "Personal"} Card"
                                    } else {
                                        "Connects to device NFC for cross-brand iPhone & Android taps"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (nfcAvailability == NfcAvailability.AVAILABLE_ENABLED && profile.nfcChipEnabled) ZestSuccess else ZestInk2
                                )
                            }
                            Switch(
                                checked = profile.nfcChipEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        when (NfcCardHelper.checkAvailability(context)) {
                                            NfcAvailability.NOT_SUPPORTED -> {
                                                onSaveProfile(profile.copy(nfcChipEnabled = true))
                                                onShowMessage("No NFC hardware on this phone — QR & vCard sharing remain active.")
                                            }
                                            NfcAvailability.AVAILABLE_DISABLED -> {
                                                onSaveProfile(profile.copy(nfcChipEnabled = true))
                                                onShowMessage("Opening Android NFC settings — turn NFC ON to connect.")
                                                runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }
                                            }
                                            NfcAvailability.AVAILABLE_ENABLED -> {
                                                onSaveProfile(profile.copy(nfcChipEnabled = true))
                                                onShowMessage("Phone NFC connected! Tap a tag to write active card.")
                                            }
                                        }
                                    } else {
                                        onSaveProfile(profile.copy(nfcChipEnabled = false))
                                        onShowMessage("NFC sharing paused")
                                    }
                                },
                                modifier = Modifier.testTag("profile_toggle_nfc")
                            )
                        }
                    }
                }
            }

            // Founder contact details summary
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ZestSurface,
                    border = BorderStroke(1.dp, ZestLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Badge, contentDescription = null, tint = ZestPrimary)
                                Text(
                                    text = "Card Details",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestInk
                                )
                            }
                            TextButton(
                                onClick = { showEditSheet = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Update")
                            }
                        }
                        DetailRow("Name", profile.fullName)
                        DetailRow("Title", profile.title)
                        DetailRow("Company", profile.company)
                        DetailRow("Bio", profile.founderBio)
                        DetailRow("Goals", profile.goals)
                        DetailRow("Mission", profile.companyMission)
                        DetailRow("Email", profile.email)
                        DetailRow("Phone", profile.phone)
                        DetailRow("Pitch Deck", profile.pitchDeckUrl)
                        DetailRow("Website", profile.websiteUrl)
                        DetailRow("LinkedIn", profile.linkedinHandle)
                        DetailRow("X / Twitter", profile.xHandle)
                        DetailRow("Location", profile.location)
                        DetailRow("Tagline", profile.tagline)
                        HorizontalDivider(color = ZestLine)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Privacy & Terms", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                            Text(
                                text = if (profile.termsAccepted) "Accepted · Data for your benefit only" else "Pending review",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (profile.termsAccepted) ZestSuccess else ZestInk2
                            )
                        }
                    }
                }
            }

            // Photo, Logo & Networking Event Tag Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ZestSurface,
                    border = BorderStroke(1.dp, ZestLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = ZestPrimary)
                            Text(
                                text = "Branding & Event Tag",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ZestInk
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Founder photo picker
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ZestSurface2,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(ZestPrimarySoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (avatarBitmap != null) {
                                            Image(
                                                bitmap = avatarBitmap.asImageBitmap(),
                                                contentDescription = "Founder photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = ZestPrimary)
                                        }
                                    }
                                    Text("Founder Photo", style = MaterialTheme.typography.labelMedium, color = ZestInk)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = {
                                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("profile_pick_avatar_btn")
                                        ) { Text(if (avatarBitmap != null) "Change" else "Upload") }
                                        if (avatarBitmap != null) {
                                            IconButton(onClick = {
                                                CardAssetHelper.deleteFile(founderAvatarPath)
                                                onUpdateFounderAvatarAsset("", "")
                                            }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove photo", tint = ZestDanger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            // Company logo picker
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ZestSurface2,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(ZestSecondarySoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (logoBitmap != null) {
                                            Image(
                                                bitmap = logoBitmap.asImageBitmap(),
                                                contentDescription = "Company logo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Outlined.Image, contentDescription = null, tint = ZestSecondary)
                                        }
                                    }
                                    Text("Company Logo", style = MaterialTheme.typography.labelMedium, color = ZestInk)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = {
                                                logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("profile_pick_logo_btn")
                                        ) { Text(if (logoBitmap != null) "Change" else "Upload") }
                                        if (logoBitmap != null) {
                                            IconButton(onClick = {
                                                CardAssetHelper.deleteFile(companyLogoPath)
                                                onUpdateCompanyLogoAsset("", "")
                                            }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove logo", tint = ZestDanger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = ZestLine)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Networking Event Tag",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ZestInk
                            )
                        }
                        Text(
                            text = "Shown on your card & auto-tagged on investors scanned via NFC.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestInk2
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = eventTagDraft,
                                onValueChange = { eventTagDraft = it },
                                placeholder = { Text("e.g. TechCrunch Disrupt 2026") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("profile_event_tag_input")
                            )
                            Button(
                                onClick = {
                                    onUpdateCardEventTag(eventTagDraft.trim())
                                    onShowMessage(
                                        if (eventTagDraft.isBlank()) "Event tag cleared"
                                        else "Event tag saved: ${eventTagDraft.trim()}"
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("profile_event_tag_save_btn")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }

            // Appearance (Light / Dark / System) Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ZestSurface,
                    border = BorderStroke(1.dp, ZestLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = ZestPrimary)
                            Text(
                                text = "Appearance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ZestInk
                            )
                        }
                        val modes = listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark")
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { idx, (key, label) ->
                                SegmentedButton(
                                    selected = themeMode.equals(key, ignoreCase = true),
                                    onClick = { onUpdateThemeMode(key) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                    modifier = Modifier.testTag("profile_theme_${key.lowercase()}")
                                ) {
                                    Text(label)
                                }
                            }
                        }
                    }
                }
            }

            // Optional Biometric App Lock Security Card
            item {
                val deviceSecure = remember(context) {
                    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && (km?.isDeviceSecure == true)
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ZestSurface,
                    border = BorderStroke(1.dp, ZestLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = ZestPrimary)
                            Text(
                                text = "Security",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ZestInk
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Biometric app unlock",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ZestInk
                                )
                                Text(
                                    text = if (deviceSecure) {
                                        "Optional — require fingerprint, face, or screen lock when opening PitchFlow"
                                    } else {
                                        "Set up a screen lock or biometric on this device to enable app unlock"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZestInk2
                                )
                            }
                            Switch(
                                checked = appLockEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && !deviceSecure) {
                                        onShowMessage("Enable a device screen lock or biometric first in Android Settings.")
                                    } else {
                                        onToggleAppLock(enable)
                                        onShowMessage(
                                            if (enable) "Biometric unlock turned on for next app launch"
                                            else "Biometric unlock turned off"
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("profile_toggle_biometric_lock")
                            )
                        }
                        if (appLockEnabled && deviceSecure) {
                            OutlinedButton(
                                onClick = onLockNow,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, ZestLine),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_test_biometric_lock_btn")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Lock & Test Biometrics Now")
                            }
                        }
                        HorizontalDivider(color = ZestLine)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenDeviceSetup() }
                                .padding(vertical = 8.dp)
                                .testTag("profile_nfc_biometrics_setup_btn"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = "NFC & Biometrics Setup",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ZestInk
                                    )
                                    Text(
                                        text = if (nfcAlwaysReady) "Always-Ready NFC on · Face & Fingerprint check"
                                        else "Configure Always-Ready NFC, Face & Fingerprint",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZestInk2
                                    )
                                }
                            }
                            TextButton(
                                onClick = onOpenDeviceSetup,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Setup") }
                        }
                    }
                }
            }

            // Replay Onboarding & Sign Out
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ZestSurface,
                    border = BorderStroke(1.dp, ZestLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReplayOnboarding,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ZestLine),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_replay_onboarding_btn")
                        ) {
                            Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Review Setup & Terms")
                        }
                        Button(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZestDangerSoft,
                                contentColor = ZestDanger
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileSheet(
            profile = profile,
            avatarBitmap = avatarBitmap,
            logoBitmap = logoBitmap,
            onPickAvatar = {
                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickLogo = {
                logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = { showEditSheet = false },
            onSave = { updated ->
                onSaveProfile(updated)
                showEditSheet = false
                onShowMessage("Founder profile & logos saved")
            }
        )
    }

    if (showQrDialog) {
        QrFullscreenDialog(
            profile = profile,
            activeCardMode = activeCardMode,
            onDismiss = { showQrDialog = false }
        )
    }

    if (showPngDialog) {
        AlertDialog(
            onDismissRequest = { showPngDialog = false },
            title = { Text("Export HD PNG Card") },
            text = {
                Text("Renders ${design.name} at 2100 × 1200 px with bundled typography and crisp QR code.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPngDialog = false
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) {
                                CardExportHelper.renderCardHdPng(
                                    context = context,
                                    profile = profile,
                                    design = design,
                                    avatarBitmap = avatarBitmap,
                                    logoBitmap = logoBitmap,
                                    eventTag = cardEventTag
                                )
                            }
                            val res = withContext(Dispatchers.IO) {
                                CardExportHelper.sharePngViaProvider(context, bmp)
                            }
                            bmp.recycle()
                            if (res.isFailure) onShowMessage("Unable to share HD PNG")
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share PNG")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showPngDialog = false
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) {
                                CardExportHelper.renderCardHdPng(
                                    context = context,
                                    profile = profile,
                                    design = design,
                                    avatarBitmap = avatarBitmap,
                                    logoBitmap = logoBitmap,
                                    eventTag = cardEventTag
                                )
                            }
                            pendingSavePng = bmp
                            val safeName = profile.fullName.trim().lowercase()
                                .replace(Regex("[^a-z0-9]+"), "_").ifEmpty { "founder" }
                            savePngLauncher.launch("${safeName}_pitchflow_card.png")
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PNG")
                }
            }
        )
    }

    if (showVCardDialog) {
        AlertDialog(
            onDismissRequest = { showVCardDialog = false },
            title = { Text("Contact vCard (.vcf)") },
            text = {
                Text("Share or download an RFC-standard vCard that saves directly into any phone's contacts app.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVCardDialog = false
                        val res = CardExportHelper.shareVCardViaProvider(
                            context,
                            NfcCardHelper.buildCardVCard(profile, activeCardMode)
                        )
                        if (res.isFailure) onShowMessage("Unable to share vCard")
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Share .vcf")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showVCardDialog = false
                        val safeName = profile.fullName.trim().lowercase()
                            .replace(Regex("[^a-z0-9]+"), "_").ifEmpty { "founder" }
                        saveVCardLauncher.launch("$safeName.vcf")
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save .vcf")
                }
            }
        )
    }

    if (showNfcSheet) {
        NfcStudioSheet(
            profile = profile,
            activeCardMode = activeCardMode,
            hasActiveProject = hasActiveProject,
            activeProjectName = activeProjectName,
            onToggleNfcEnabled = { enabled ->
                onSaveProfile(profile.copy(nfcChipEnabled = enabled))
            },
            onAddScannedToPipeline = { contact ->
                onAddScannedContactToPipeline(contact)
                showNfcSheet = false
            },
            onDismiss = { showNfcSheet = false }
        )
    }
    val cropBmp = pendingCropBitmap
    val cropTarget = pendingCropTarget
    if (cropBmp != null && cropTarget != null) {
        ImageCropEditorDialog(
            title = if (cropTarget == "company_logo") "Crop Company Logo" else "Crop Founder Photo",
            sourceBitmap = cropBmp,
            saving = savingCroppedImage,
            onApply = { transform ->
                savingCroppedImage = true
                scope.launch {
                    val safeUidSuffix = currentUserId.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "default" }
                    val res = withContext(Dispatchers.IO) {
                        CardAssetHelper.applyTransformAndSave(
                            context = context,
                            sourceBitmap = cropBmp,
                            transform = transform,
                            fileName = "${cropTarget}_$safeUidSuffix",
                            hdDimensionPx = 1024
                        )
                    }
                    savingCroppedImage = false
                    pendingCropBitmap = null
                    pendingCropTarget = null
                    cropBmp.recycle()
                    res.onSuccess { processed ->
                        if (cropTarget == "company_logo") {
                            onUpdateCompanyLogoAsset(processed.localHdPath, processed.cloudThumbBase64)
                            onShowMessage("Company logo cropped & synced")
                        } else {
                            onUpdateFounderAvatarAsset(processed.localHdPath, processed.cloudThumbBase64)
                            onShowMessage("Founder photo cropped & synced")
                        }
                    }.onFailure {
                        onShowMessage("Couldn't save cropped image")
                    }
                }
            },
            onDismiss = {
                pendingCropBitmap = null
                pendingCropTarget = null
                cropBmp.recycle()
            }
        )
    }

    if (showAccountSwitcher) {
        AccountSwitcherBottomSheet(
            savedAccounts = savedAccounts,
            currentUserId = currentUserId,
            activeName = profile.fullName.ifBlank { userEmail.substringBefore("@").ifBlank { "Founder" } },
            activeEmail = userEmail,
            activeAvatarBitmap = avatarBitmap,
            onSwitchOrAdd = {
                showAccountSwitcher = false
                onSwitchAccount()
            },
            onRemoveAccount = onRemoveSavedAccount,
            onDismiss = { showAccountSwitcher = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSwitcherBottomSheet(
    savedAccounts: List<SavedAccountSummary>,
    currentUserId: String,
    activeName: String,
    activeEmail: String,
    activeAvatarBitmap: Bitmap?,
    onSwitchOrAdd: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val displayAccounts = remember(savedAccounts, currentUserId, activeName, activeEmail) {
        val base = savedAccounts.toMutableList()
        if (currentUserId.isNotBlank() && base.none { it.uid == currentUserId }) {
            base.add(
                0,
                SavedAccountSummary(
                    uid = currentUserId,
                    displayName = activeName,
                    email = activeEmail
                )
            )
        }
        base.take(PreferencesManager.MAX_SAVED_ACCOUNTS)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ZestSurface,
        scrimColor = BottomSheetDefaults.ScrimColor,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("account_switcher_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                Column {
                    Text(
                        text = "Founder Accounts",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ZestInk
                    )
                    Text(
                        text = "Saves up to ${PreferencesManager.MAX_SAVED_ACCOUNTS} Google accounts on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestInk2
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close account switcher")
                }
            }

            displayAccounts.forEach { account ->
                val isActive = account.uid == currentUserId
                val thumbBmp = remember(account.avatarThumbB64, isActive, activeAvatarBitmap) {
                    if (isActive && activeAvatarBitmap != null) {
                        activeAvatarBitmap
                    } else if (account.avatarThumbB64.isNotBlank()) {
                        runCatching {
                            val bytes = Base64.decode(account.avatarThumbB64, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }.getOrNull()
                    } else null
                }
                val initials = account.displayName.trim().split(Regex("\\s+"))
                    .filter { it.isNotEmpty() }
                    .take(2)
                    .map { it.first().uppercaseChar() }
                    .joinToString("")
                    .ifEmpty { "F" }

                Surface(
                    onClick = { if (!isActive) onSwitchOrAdd() },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isActive) ZestPrimarySoft else ZestSurface2,
                    border = BorderStroke(1.dp, if (isActive) ZestPrimary else ZestLine),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_account_row_${if (isActive) "active" else "other"}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(percent = 30))
                                .background(if (isActive) ZestPrimary.copy(alpha = 0.2f) else ZestSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumbBmp != null) {
                                Image(
                                    bitmap = thumbBmp.asImageBitmap(),
                                    contentDescription = account.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.displayName.ifBlank { "Founder" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ZestInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = account.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ZestSuccessSoft
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestSuccess,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { onRemoveAccount(account.uid) },
                                modifier = Modifier.testTag("remove_saved_account_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove saved account",
                                    tint = ZestDanger
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onSwitchOrAdd,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("switch_google_account_btn")
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (displayAccounts.size < PreferencesManager.MAX_SAVED_ACCOUNTS) "Switch / Add 2nd Google Account"
                    else "Switch Google Account"
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ZestInk2,
            modifier = Modifier.width(88.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = ZestInk,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QrFullscreenDialog(
    profile: FounderProfile,
    activeCardMode: ShareCardMode,
    onDismiss: () -> Unit
) {
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Pitch Deck/Web, 1 = Full vCard
    val payload = remember(profile, activeCardMode, modeIndex) {
        if (modeIndex == 0) {
            val link = if (activeCardMode == ShareCardMode.BUSINESS) {
                profile.websiteUrl.trim().ifEmpty { profile.pitchDeckUrl.trim() }
            } else {
                profile.pitchDeckUrl.trim().ifEmpty { profile.websiteUrl.trim() }
            }
            if (link.isNotEmpty()) CardExportHelper.normalizeUrl(link)
            else CardExportHelper.primaryQrPayload(profile)
        } else {
            NfcCardHelper.buildCardVCard(profile, activeCardMode)
        }
    }
    val qrBitmap = remember(payload) {
        runCatching {
            CardExportHelper.generateQrBitmap(
                content = payload,
                sizePx = 720,
                darkColor = 0xFF221D35.toInt(),
                lightColor = 0xFFFFFFFF.toInt()
            )
        }.getOrNull()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ZestSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = profile.fullName.ifBlank { "Founder QR Code" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ZestInk
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close QR")
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modeIndex == 0,
                        onClick = { modeIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Deck / Link") }
                    SegmentedButton(
                        selected = modeIndex == 1,
                        onClick = { modeIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Full Contact") }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ZestLine),
                    color = Color.White,
                    modifier = Modifier.size(236.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Scannable founder QR code",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                Text(
                    text = if (modeIndex == 0) "Point any phone camera to open your pitch deck or link."
                    else "Scanning saves your complete contact details directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZestInk2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NfcStudioSheet(
    profile: FounderProfile,
    activeCardMode: ShareCardMode,
    hasActiveProject: Boolean,
    activeProjectName: String,
    onToggleNfcEnabled: (Boolean) -> Unit,
    onAddScannedToPipeline: (ScannedContact) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val availability = remember(context) { NfcCardHelper.checkAvailability(context) }
    val hceSupported = remember(context) { NfcCardHelper.supportsHostCardEmulation(context) }

    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Write tag, 1 = Read / Scan
    val cardLabel = if (activeCardMode == ShareCardMode.BUSINESS) "Business Card" else "Personal Card"
    var statusText by remember { mutableStateOf("Ready to write your $cardLabel (iPhone & Android compatible). Tap an NFC tag.") }
    var statusError by remember { mutableStateOf(false) }
    var writeSuccess by remember { mutableStateOf(false) }
    var scannedContact by remember { mutableStateOf<ScannedContact?>(null) }

    val readerActive = availability == NfcAvailability.AVAILABLE_ENABLED && profile.nfcChipEnabled && activity != null

    DisposableEffect(readerActive, modeIndex, profile, activeCardMode) {
        val adapter = if (readerActive) NfcAdapter.getDefaultAdapter(context) else null
        val targetActivity = activity
        if (adapter != null && targetActivity != null && modeIndex != 2) {
            val callback = NfcAdapter.ReaderCallback { tag ->
                if (modeIndex == 0) {
                    val msg = NfcCardHelper.buildNdefMessage(profile, activeCardMode)
                    val res = NfcCardHelper.writeNdefToTag(tag, msg)
                    targetActivity.runOnUiThread {
                        if (res.isSuccess) {
                            writeSuccess = true
                            statusError = false
                            statusText = "$cardLabel written to NFC tag! Ready for iPhone & Android taps."
                        } else {
                            writeSuccess = false
                            statusError = true
                            statusText = res.exceptionOrNull()?.message ?: "Failed to write NFC tag."
                        }
                    }
                } else {
                    val parsed = NfcCardHelper.parseContactFromTag(tag)
                    targetActivity.runOnUiThread {
                        if (parsed != null) {
                            scannedContact = parsed
                            statusError = false
                            statusText = "Contact read from NFC tag!"
                        } else {
                            statusError = true
                            statusText = "No readable vCard or link found on that tag."
                        }
                    }
                }
            }
            adapter.enableReaderMode(
                targetActivity,
                callback,
                NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V,
                null
            )
            onDispose {
                runCatching { adapter.disableReaderMode(targetActivity) }
            }
        } else {
            onDispose {}
        }
    }

    // Publish only the card explicitly selected for phone-to-phone sharing.
    DisposableEffect(modeIndex, profile, activeCardMode, availability, hceSupported) {
        if (modeIndex == 2 && availability == NfcAvailability.AVAILABLE_ENABLED && hceSupported && profile.nfcChipEnabled) {
            NfcCardHelper.publishForHostCardEmulation(context, profile, activeCardMode)
        }
        onDispose { NfcCardHelper.clearHostCardEmulationPayload(context) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ZestSurface,
        scrimColor = BottomSheetDefaults.ScrimColor,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ZestPrimarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Nfc, contentDescription = null, tint = ZestPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NFC Chip Studio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ZestInk
                    )
                    Text(
                        text = "Write your card to a physical tag or scan an investor's card",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestInk2
                    )
                }
            }

            if (!profile.nfcChipEnabled) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ZestSecondarySoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "NFC sharing is currently turned off on your card.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestInk,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onToggleNfcEnabled(true) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Enable")
                        }
                    }
                }
            }

            when (availability) {
                NfcAvailability.NOT_SUPPORTED -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ZestSurface2,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ZestInk2)
                            Text(
                                text = "This device doesn't have an NFC chip. You can still share your card via QR Code, HD PNG, vCard, or Share Sheet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk
                            )
                        }
                    }
                }
                NfcAvailability.AVAILABLE_DISABLED -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ZestSecondarySoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "NFC is turned off in device settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ZestInk
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open NFC Settings")
                            }
                        }
                    }
                }
                NfcAvailability.AVAILABLE_ENABLED -> {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = modeIndex == 0,
                            onClick = {
                                modeIndex = 0
                                writeSuccess = false
                                statusError = false
                                statusText = "Ready to write your vCard + deck link. Tap a blank/writable NFC tag."
                            },
                            shape = SegmentedButtonDefaults.itemShape(0, 3)
                        ) { Text("Write Tag") }
                        SegmentedButton(
                            selected = modeIndex == 1,
                            onClick = {
                                modeIndex = 1
                                scannedContact = null
                                statusError = false
                                statusText = "Ready to read. Tap an investor's NFC business card."
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 3)
                        ) { Text("Scan Card") }
                        SegmentedButton(
                            selected = modeIndex == 2,
                            onClick = {
                                modeIndex = 2
                                scannedContact = null
                                statusError = false
                                writeSuccess = false
                                statusText = "Phone-to-phone sharing is armed. Hold this phone near another NFC reader."
                            },
                            shape = SegmentedButtonDefaults.itemShape(2, 3)
                        ) { Text("Tap to Share") }
                    }

                    if (modeIndex == 2) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ZestPrimarySoft,
                            border = BorderStroke(1.dp, ZestPrimary.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Phone-to-phone card sharing",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestInk
                                )
                                Text(
                                    text = when {
                                        !hceSupported -> "This phone does not advertise Host Card Emulation support. Use QR Code, vCard, or Share Sheet to exchange the card."
                                        availability != NfcAvailability.AVAILABLE_ENABLED -> "Turn on NFC in Android settings, then return here. The card payload is only published during this sharing session."
                                        !profile.nfcChipEnabled -> "Enable NFC card sharing above to publish this card. The payload is cleared when you leave this screen."
                                        else -> "Your selected card is available through Android Host Card Emulation while this sheet is open. Keep the screen unlocked and tap the back of this phone to a compatible NFC reader."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZestInk2
                                )
                                if (profile.nfcChipEnabled && hceSupported && availability == NfcAvailability.AVAILABLE_ENABLED) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ZestSuccess)
                                        Text("HCE sharing armed for this session", color = ZestSuccess, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Text(
                                    "While armed, a compatible nearby reader can read the card details. Close this sheet to stop sharing; use QR Code or vCard if the other phone cannot read HCE.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZestInk2
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            writeSuccess -> ZestSuccessSoft
                            statusError -> ZestDangerSoft
                            else -> ZestPrimarySoft
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    writeSuccess -> Icons.Rounded.CheckCircle
                                    statusError -> Icons.Rounded.ErrorOutline
                                    else -> Icons.Outlined.Nfc
                                },
                                contentDescription = null,
                                tint = when {
                                    writeSuccess -> ZestSuccess
                                    statusError -> ZestDanger
                                    else -> ZestPrimary
                                },
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZestInk,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    scannedContact?.let { contact ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ZestSurface2,
                            border = BorderStroke(1.dp, ZestLine),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = contact.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ZestInk
                                )
                                Text(
                                    text = listOf(contact.role, contact.firmName)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZestInk2
                                )
                                if (contact.email.isNotBlank()) {
                                    Text(contact.email, style = MaterialTheme.typography.bodySmall, color = ZestInk)
                                }
                                if (contact.websiteUrl.isNotBlank()) {
                                    Text(contact.websiteUrl, style = MaterialTheme.typography.bodySmall, color = ZestPrimary)
                                }
                                if (hasActiveProject) {
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        onClick = { onAddScannedToPipeline(contact) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Add to $activeProjectName")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    profile: FounderProfile,
    avatarBitmap: Bitmap?,
    logoBitmap: Bitmap?,
    onPickAvatar: () -> Unit,
    onPickLogo: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (FounderProfile) -> Unit
) {
    var fullName by remember { mutableStateOf(profile.fullName) }
    var title by remember { mutableStateOf(profile.title) }
    var company by remember { mutableStateOf(profile.company) }
    var founderBio by remember { mutableStateOf(profile.founderBio) }
    var goals by remember { mutableStateOf(profile.goals) }
    var companyTagline by remember { mutableStateOf(profile.companyTagline) }
    var companyMission by remember { mutableStateOf(profile.companyMission) }
    var email by remember { mutableStateOf(profile.email) }
    var phone by remember { mutableStateOf(profile.phone) }
    var location by remember { mutableStateOf(profile.location) }
    var websiteUrl by remember { mutableStateOf(profile.websiteUrl) }
    var pitchDeckUrl by remember { mutableStateOf(profile.pitchDeckUrl) }
    var linkedinHandle by remember { mutableStateOf(profile.linkedinHandle) }
    var xHandle by remember { mutableStateOf(profile.xHandle) }
    var tagline by remember { mutableStateOf(profile.tagline) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ZestSurface,
        scrimColor = BottomSheetDefaults.ScrimColor,
        dragHandle = { BottomSheetDefaults.DragHandle() },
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
            Text(
                text = "Edit Profile & Card Logos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ZestInk
            )
            // Quick HD Photo & Company Logo pickers right inside Edit Profile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickAvatar,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("edit_profile_avatar_btn")
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = "User photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(22.dp).clip(CircleShape)
                        )
                    } else {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("User Logo")
                }
                OutlinedButton(
                    onClick = onPickLogo,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("edit_profile_logo_btn")
                ) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = "Company logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Company Logo")
                }
            }
            ProfileField("About You (Founder Bio)", founderBio, singleLine = false) { founderBio = it }
            ProfileField("What You Want to Achieve (Goals)", goals, singleLine = false) { goals = it }
            ProfileField("Full name", fullName) { fullName = it }
            ProfileField("Title / Role", title) { title = it }
            ProfileField("Company / Startup", company) { company = it }
            ProfileField("Company tagline (Business Card front)", companyTagline) { companyTagline = it }
            ProfileField("Company mission (Business Card back)", companyMission, singleLine = false) { companyMission = it }
            ProfileField("Work email", email) { email = it }
            ProfileField("Phone", phone) { phone = it }
            ProfileField("Pitch deck URL", pitchDeckUrl) { pitchDeckUrl = it }
            ProfileField("Website URL", websiteUrl) { websiteUrl = it }
            ProfileField("LinkedIn handle or URL", linkedinHandle) { linkedinHandle = it }
            ProfileField("X / Twitter handle", xHandle) { xHandle = it }
            ProfileField("Location", location) { location = it }
            ProfileField("Personal card tagline", tagline, singleLine = false) { tagline = it }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onSave(
                        profile.copy(
                            fullName = fullName.trim(),
                            title = title.trim(),
                            company = company.trim(),
                            founderBio = founderBio.trim(),
                            goals = goals.trim(),
                            companyTagline = companyTagline.trim(),
                            companyMission = companyMission.trim(),
                            email = email.trim(),
                            phone = phone.trim(),
                            location = location.trim(),
                            websiteUrl = websiteUrl.trim(),
                            pitchDeckUrl = pitchDeckUrl.trim(),
                            linkedinHandle = linkedinHandle.trim(),
                            xHandle = xHandle.trim(),
                            tagline = tagline.trim()
                        )
                    )
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("profile_save_details_btn")
            ) {
                Text("Save Profile & Sync")
            }
        }
    }
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
