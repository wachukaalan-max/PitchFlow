package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestInverse
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestTertiary

/**
 * Condenses any verbose app toast into a punchy, straight-to-the-point summary.
 */
fun summarizeToastMessage(raw: String): String {
    val clean = raw
        .replace(Regex("\\s+"), " ")
        .replace("successfully", "", ignoreCase = true)
        .replace("Please ", "", ignoreCase = true)
        .replace("Tap to dismiss", "", ignoreCase = true)
        .replace("  ", " ")
        .trim()
        .trimEnd('.', '!')
    val firstSentence = clean.split(Regex("[.!?]\\s+")).firstOrNull()?.trim().orEmpty()
    val candidate = firstSentence.ifBlank { clean }
    return if (candidate.length > 44) candidate.take(42).trimEnd() + "…" else candidate
}

private data class ToastVisual(val icon: ImageVector, val tint: Color)

private fun resolveToastVisual(message: String): ToastVisual {
    val lower = message.lowercase()
    return when {
        "fail" in lower || "error" in lower || "couldn't" in lower || "unable" in lower || "missing" in lower ->
            ToastVisual(Icons.Rounded.ErrorOutline, ZestDanger)
        "copied" in lower || "copy" in lower ->
            ToastVisual(Icons.Rounded.ContentCopy, ZestTertiary)
        "nfc" in lower || "tap" in lower ->
            ToastVisual(Icons.Rounded.Nfc, ZestTertiary)
        "gmail" in lower || "email" in lower || "sent" in lower || "inbox" in lower || "sync" in lower ->
            ToastVisual(Icons.Rounded.MarkEmailRead, ZestPrimary)
        "autopilot" in lower || "ai " in lower || "suggested" in lower || "generated" in lower || "drafted" in lower ->
            ToastVisual(Icons.Rounded.AutoAwesome, ZestPrimary)
        "perk" in lower || "gear" in lower || "part" in lower || "sample" in lower || "gift" in lower ->
            ToastVisual(Icons.Rounded.CardGiftcard, ZestSecondary)
        "delete" in lower || "removed" in lower || "disconnect" in lower ->
            ToastVisual(Icons.Rounded.DeleteOutline, ZestSecondary)
        "remind" in lower || "schedule" in lower || "snooz" in lower || "alert" in lower ->
            ToastVisual(Icons.Rounded.NotificationsActive, ZestSecondary)
        else -> ToastVisual(Icons.Rounded.CheckCircle, ZestSuccess)
    }
}

@Composable
fun ZestToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        val raw = data.visuals.message
        val summary = summarizeToastMessage(raw)
        val visual = resolveToastVisual(raw)
        val actionLabel = data.visuals.actionLabel

        Surface(
            shape = RoundedCornerShape(50),
            color = ZestInverse,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .testTag("zest_toast_pill")
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = if (actionLabel != null) 6.dp else 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(visual.tint.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (actionLabel != null) {
                    TextButton(onClick = { data.performAction() }) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = visual.tint
                        )
                    }
                }
            }
        }
    }
}
