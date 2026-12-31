package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.CommitmentStatus
import com.example.data.ResponseStatus
import com.example.ui.theme.TabularStyle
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
import com.example.ui.theme.ZestSuccess
import com.example.ui.theme.ZestSuccessSoft
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestSurface2
import com.example.ui.theme.ZestTertiary
import com.example.ui.theme.ZestTertiarySoft
import com.example.ui.theme.ZestWarning
import com.example.ui.theme.ZestWarningSoft

@Immutable
data class TactileCardMotion(
    val scale: Float,
    val elevation: Dp
)

/**
 * Smooth spring-driven scale and elevation response for pointer hover and touch press.
 */
@Composable
fun rememberTactileInteraction(
    interactionSource: MutableInteractionSource,
    idleScale: Float = 1f,
    hoverScale: Float = 1.015f,
    pressedScale: Float = 0.972f,
    idleElevation: Dp = 2.dp,
    hoverElevation: Dp = 8.dp,
    pressedElevation: Dp = 1.dp
): TactileCardMotion {
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()

    val targetScale = when {
        pressed -> pressedScale
        hovered -> hoverScale
        else -> idleScale
    }
    val targetElevation = when {
        pressed -> pressedElevation
        hovered -> hoverElevation
        else -> idleElevation
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tactile_card_scale"
    )
    val animatedElevation by animateDpAsState(
        targetValue = targetElevation,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tactile_card_elevation"
    )

    return TactileCardMotion(scale = animatedScale, elevation = animatedElevation)
}

@Composable
fun ZestCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ZestSurface,
    borderColor: Color = ZestLine,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(22.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val motion = rememberTactileInteraction(interactionSource = interactionSource)
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier
                .fillMaxWidth()
                .hoverable(interactionSource)
                .graphicsLayer {
                    scaleX = motion.scale
                    scaleY = motion.scale
                },
            shape = shape,
            color = containerColor,
            shadowElevation = motion.elevation,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun ZestInverseCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = ZestInverse,
        contentColor = Color.White
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun ZestPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = ZestPrimary,
    contentColor: Color = Color.White,
    testTag: String? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = ZestSurface2,
            disabledContentColor = ZestInk2
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ZestOutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, ZestLine),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ZestSurface,
            contentColor = ZestInk
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ZestFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) ZestPrimarySoft else ZestSurface2,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else ZestInk,
        border = BorderStroke(1.dp, if (selected) ZestPrimary else ZestLine),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
fun ZestStatusBadge(
    label: String,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        contentColor = fgColor,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ZestKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    badgeLabel: String? = null
) {
    ZestCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = ZestInk2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = TabularStyle.copy(
                fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                lineHeight = MaterialTheme.typography.headlineMedium.lineHeight,
                fontWeight = FontWeight.ExtraBold
            ),
            color = ZestInk,
            maxLines = 1
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ZestInk2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeLabel != null) {
                ZestStatusBadge(badgeLabel, ZestWarningSoft, ZestWarning)
            }
        }
    }
}

@Composable
fun ZestSectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = ZestInk)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZestInk2)
            }
        }
        if (actionLabel != null && onAction != null) {
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                color = ZestPrimarySoft,
                contentColor = ZestPrimary,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun ZestEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    ZestCard(
        modifier = modifier,
        containerColor = ZestSurface,
        contentPadding = PaddingValues(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ZestPrimarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = ZestInk, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(description, style = MaterialTheme.typography.bodySmall, color = ZestInk2, textAlign = TextAlign.Center)
            if (actionText != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                ZestPillButton(text = actionText, onClick = onAction)
            }
        }
    }
}

fun responseStatusVisuals(status: ResponseStatus): Triple<String, Color, Color> = when (status) {
    ResponseStatus.NONE -> Triple("Not Sent", ZestSurface2, ZestInk2)
    ResponseStatus.AWAITING -> Triple("Awaiting", ZestWarningSoft, ZestWarning)
    ResponseStatus.POSITIVE -> Triple("Positive", ZestSuccessSoft, ZestSuccess)
    ResponseStatus.QUESTION -> Triple("Question", ZestTertiarySoft, ZestTertiary)
    ResponseStatus.PASS -> Triple("Pass", ZestDangerSoft, ZestDanger)
    ResponseStatus.OOO -> Triple("OOO", ZestSecondarySoft, ZestWarning)
    ResponseStatus.BOUNCED -> Triple("Bounced", ZestDangerSoft, ZestDanger)
}

fun commitmentStatusVisuals(status: CommitmentStatus): Triple<String, Color, Color> = when (status) {
    CommitmentStatus.NONE -> Triple("No Commit", ZestSurface2, ZestInk2)
    CommitmentStatus.SOFT -> Triple("Soft-Circled", ZestSecondarySoft, ZestWarning)
    CommitmentStatus.COMMITTED -> Triple("Committed", ZestPrimarySoft, ZestPrimary)
    CommitmentStatus.WIRED -> Triple("Wired", ZestSuccessSoft, ZestSuccess)
}

fun stageColor(token: String): Color = when (token.lowercase()) {
    "cyan" -> ZestTertiary
    "amber" -> ZestSecondary
    "green" -> ZestSuccess
    "red" -> ZestDanger
    else -> ZestPrimary
}
