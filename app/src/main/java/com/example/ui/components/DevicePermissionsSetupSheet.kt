package com.example.ui.components

import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NfcAvailability
import com.example.data.NfcCardHelper
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestSuccessSoft
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestSurface2

/**
 * Proactive setup sheet for Always-Ready NFC and Biometrics (Face & Fingerprint).
 * Note: Android grants NFC and USE_BIOMETRIC at install time rather than via OS popups,
 * so this sheet checks real hardware status, opens system NFC/security settings if needed,
 * and triggers an actual BiometricPrompt verification.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicePermissionsSetupSheet(
    nfcAlwaysReady: Boolean,
    appLockEnabled: Boolean,
    onToggleNfcAlwaysReady: (Boolean) -> Unit,
    onRequestBiometricVerification: () -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val nfcAvailability = remember(context) { NfcCardHelper.checkAvailability(context) }

    val biometricStatusLabel = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val bm = context.getSystemService(BiometricManager::class.java)
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                bm?.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
            } else {
                @Suppress("DEPRECATION")
                bm?.canAuthenticate()
            }
            when (result) {
                BiometricManager.BIOMETRIC_SUCCESS -> "Face / Fingerprint ready"
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "No face or fingerprint enrolled yet"
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "No biometric sensor on this device"
                else -> "Check device lock settings"
            }
        } else {
            "Supported on Android 9+"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ZestSurface,
        scrimColor = androidx.compose.material3.BottomSheetDefaults.ScrimColor,
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() },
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "NFC & Biometrics Setup",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = ZestInk
                )
                Text(
                    text = "Keep tap-to-share NFC ready across PitchFlow and enable Face & Fingerprint unlock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZestInk2
                )
            }

            // NFC Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ZestSurface2,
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Nfc, contentDescription = null, tint = ZestPrimary)
                            Column {
                                Text("Always-Ready NFC", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZestInk)
                                Text(
                                    text = when (nfcAvailability) {
                                        NfcAvailability.AVAILABLE_ENABLED -> "NFC is ON · Ready for tap-to-share"
                                        NfcAvailability.AVAILABLE_DISABLED -> "NFC hardware found · Currently OFF"
                                        NfcAvailability.NOT_SUPPORTED -> "This phone doesn't include NFC hardware"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (nfcAvailability == NfcAvailability.AVAILABLE_ENABLED) ZestSuccess else ZestInk2
                                )
                            }
                        }
                        Switch(
                            checked = nfcAlwaysReady && nfcAvailability != NfcAvailability.NOT_SUPPORTED,
                            enabled = nfcAvailability != NfcAvailability.NOT_SUPPORTED,
                            onCheckedChange = onToggleNfcAlwaysReady,
                            modifier = Modifier.testTag("setup_nfc_always_ready_switch")
                        )
                    }
                    if (nfcAvailability == NfcAvailability.AVAILABLE_DISABLED) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("setup_open_nfc_settings_btn")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Turn On NFC in Settings")
                        }
                    }
                }
            }

            // Biometrics Card (Face + Fingerprint)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ZestSurface2,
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(20.dp))
                                Icon(Icons.Rounded.Face, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Face & Fingerprint Lock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZestInk)
                                Text(
                                    text = biometricStatusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (appLockEnabled) ZestSuccess else ZestInk2
                                )
                            }
                        }
                        Switch(
                            checked = appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) onRequestBiometricVerification() else onToggleAppLock(false)
                            },
                            modifier = Modifier.testTag("setup_biometric_lock_switch")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onRequestBiometricVerification,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("setup_verify_biometrics_btn")
                        ) {
                            Text("Verify Now")
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    Intent(Settings.ACTION_BIOMETRIC_ENROLL)
                                } else {
                                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Enroll Face/Print")
                        }
                    }
                }
            }

            ZestStatusBadge(
                label = "Android grants NFC & Biometric access at install — toggle above to keep them active.",
                bgColor = if (nfcAlwaysReady || appLockEnabled) ZestSuccessSoft else ZestPrimarySoft,
                fgColor = if (nfcAlwaysReady || appLockEnabled) ZestSuccess else ZestPrimary
            )

            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("setup_device_permissions_done_btn")
            ) {
                Text("Done")
            }
        }
    }
}
