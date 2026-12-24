package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.theme.ZestLine
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.ui.components.ZestCard
import com.example.ui.components.ZestPillButton
import com.example.ui.theme.ZestBackground
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestTertiary

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onEnterDemoMode: () -> Unit,
    allowAutoSignIn: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(allowAutoSignIn) {
        if (allowAutoSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZestBackground)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ZestPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.RocketLaunch,
                        contentDescription = "PitchFlow logo",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text("PitchFlow", style = MaterialTheme.typography.headlineSmall, color = ZestInk)
            }

            Spacer(Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ZestPrimarySoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_auth_hero),
                    contentDescription = "PitchFlow fundraising momentum illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Raise faster as a solo founder.",
                style = MaterialTheme.typography.displayLarge,
                color = ZestInk
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Discover high-fit investors with AI, launch safeguarded bulk email outreach, and track opens, clicks, replies, and total funds raised across every project.",
                style = MaterialTheme.typography.bodyLarge,
                color = ZestInk2
            )

            Spacer(Modifier.height(20.dp))

            ZestCard(contentPadding = PaddingValues(16.dp)) {
                AuthHighlightRow(Icons.Rounded.AutoAwesome, ZestPrimary, "AI Investor Matching Engine", "Ranked by thesis, stage & past investments")
                Spacer(Modifier.height(12.dp))
                AuthHighlightRow(Icons.Rounded.MarkEmailRead, ZestTertiary, "Bulk Email & Response Tracking", "Open rates, CTR, replies & DNC safeguards")
                Spacer(Modifier.height(12.dp))
                AuthHighlightRow(Icons.Rounded.ShowChart, ZestSecondary, "Multi-Project Capital Rollups", "Soft-circled, committed & wired totals")
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ZestDangerSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestDanger,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZestPrimary)
                }
            } else {
                ZestPillButton(
                    text = "Sign in with Google",
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    testTag = "google_sign_in_button"
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onEnterDemoMode,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ZestLine),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("demo_account_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = null,
                    tint = ZestPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Try Demo Account",
                    color = ZestInk,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Sign in with Google for synced cloud data, or explore the demo account locally with sample projects, investors, and cards.",
                style = MaterialTheme.typography.labelSmall,
                color = ZestInk2
            )
        }
    }
}

@Composable
private fun AuthHighlightRow(icon: ImageVector, tint: Color, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ZestInk)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZestInk2)
        }
    }
}
