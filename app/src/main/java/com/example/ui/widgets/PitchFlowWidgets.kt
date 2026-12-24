package com.example.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsEngine
import com.example.ui.theme.TabularStyle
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

/**
 * Material Design 3 dashboard widgets strip showing live accumulated capital,
 * Gmail inbox pulse, 90%+ elite investor pipeline, free gear/perks, and Autopilot status.
 */
@Composable
fun M3DataWidgetsSection(
    accumulatedAmount: Double,
    targetAmount: Double,
    currency: String,
    gmailTotal: Int,
    gmailUnread: Int,
    gmailPositive: Int,
    top90Investors: Int,
    avgSuccessRatePct: Int,
    savedPerksCount: Int,
    requestedPerksCount: Int,
    autopilotActionsCount: Int,
    autopilotEnabled: Boolean,
    onOpenCapital: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenEliteMatches: () -> Unit,
    onOpenPerks: () -> Unit,
    onOpenAutopilot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pct = if (targetAmount <= 0.0) 0f else (accumulatedAmount / targetAmount).toFloat().coerceIn(0f, 1f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Live Widgets",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ZestInk
        )

        // Row 1: Accumulated Amount + Inbox Pulse
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            M3WidgetTile(
                icon = Icons.Rounded.AccountBalanceWallet,
                title = "Accumulated",
                headline = AnalyticsEngine.formatCompactMoney(accumulatedAmount, currency),
                subtitle = "${(pct * 100).toInt()}% of ${AnalyticsEngine.formatCompactMoney(targetAmount, currency)}",
                containerColor = ZestPrimarySoft,
                accentColor = ZestPrimary,
                progress = pct,
                onClick = onOpenCapital,
                testTag = "widget_accumulated",
                modifier = Modifier.weight(1f)
            )
            M3WidgetTile(
                icon = Icons.Rounded.MarkEmailUnread,
                title = "Inbox Pulse",
                headline = if (gmailUnread > 0) "$gmailUnread unread" else "$gmailTotal msgs",
                subtitle = "$gmailPositive positive replies",
                containerColor = ZestTertiarySoft,
                accentColor = ZestTertiary,
                progress = null,
                onClick = onOpenInbox,
                testTag = "widget_inbox",
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: 90%+ Pipeline + Free Parts & Gear
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            M3WidgetTile(
                icon = Icons.Rounded.TrendingUp,
                title = "90%+ Elite",
                headline = "$top90Investors deals",
                subtitle = "Avg $avgSuccessRatePct% success",
                containerColor = ZestSuccessSoft,
                accentColor = ZestSuccess,
                progress = (avgSuccessRatePct / 100f).coerceIn(0f, 1f),
                onClick = onOpenEliteMatches,
                testTag = "widget_elite_pipeline",
                modifier = Modifier.weight(1f)
            )
            M3WidgetTile(
                icon = Icons.Rounded.CardGiftcard,
                title = "Free Tech",
                headline = "$savedPerksCount leads",
                subtitle = "$requestedPerksCount requested",
                containerColor = ZestSecondarySoft,
                accentColor = ZestSecondary,
                progress = null,
                onClick = onOpenPerks,
                testTag = "widget_free_tech",
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: Full-width compact Autopilot status widget
        Surface(
            onClick = onOpenAutopilot,
            shape = RoundedCornerShape(22.dp),
            color = ZestSurface,
            border = BorderStroke(1.dp, ZestLine),
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("widget_autopilot")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (autopilotEnabled) ZestPrimarySoft else ZestLine.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (autopilotEnabled) ZestPrimary else ZestInk2,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (autopilotEnabled) "AI Autopilot · Live" else "AI Autopilot · Paused",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ZestInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$autopilotActionsCount actions applied across deals & inbox",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZestInk2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (autopilotEnabled) ZestSuccessSoft else ZestSecondarySoft
                ) {
                    Text(
                        text = if (autopilotEnabled) "ON" else "OFF",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (autopilotEnabled) ZestSuccess else ZestSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun M3WidgetTile(
    icon: ImageVector,
    title: String,
    headline: String,
    subtitle: String,
    containerColor: Color,
    accentColor: Color,
    progress: Float?,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ZestInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = headline,
                style = TabularStyle.copy(
                    fontSize = MaterialTheme.typography.titleLarge.fontSize,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = ZestInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = accentColor,
                    trackColor = Color.White.copy(alpha = 0.65f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                )
            } else {
                Spacer(Modifier.height(1.dp))
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ZestInk2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
