package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestSurface

/**
 * Glass effects have been removed app-wide in favor of crisp, opaque Material 3 Zest surfaces.
 * These lightweight helpers remain strictly as solid M3 wrappers for compatibility.
 */
@Composable
fun rememberLiquidBackdropBlur(
    isOpen: Boolean,
    maxBlur: Dp = 0.dp
): Dp = 0.dp

@Composable
fun rememberLiquidSheenProgress(durationMillis: Int = 0): Float = 0f

@Composable
fun liquidGlassRimBrush(
    accent: Color = ZestPrimary,
    strong: Boolean = false
): Brush = SolidColor(if (strong) accent else ZestLine)

@Composable
fun liquidGlassFillBrush(
    tint: Color = MaterialTheme.colorScheme.surface,
    accent: Color = ZestPrimary,
    alpha: Float = 1f
): Brush = SolidColor(tint)

@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tint: Color = MaterialTheme.colorScheme.surface,
    accent: Color = ZestPrimary,
    alpha: Float = 1f,
    borderWidth: Dp = 1.dp,
    strongRim: Boolean = false,
    animateSheen: Boolean = false,
    sheenAlpha: Float = 0f,
    elevation: Dp = 0.dp
): Modifier {
    val borderColor = if (strongRim) accent.copy(alpha = 0.40f) else ZestLine
    val solidSurface = if (tint == Color.Transparent) ZestSurface else tint
    var result = this
    if (elevation > 0.dp) {
        result = result.shadow(elevation = elevation, shape = shape, clip = false)
    }
    result = result
        .clip(shape)
        .background(color = solidSurface, shape = shape)
    if (borderWidth > 0.dp) {
        result = result.border(width = borderWidth, color = borderColor, shape = shape)
    }
    return result
}

@Composable
fun LiquidGlassPlatformBar(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ZestSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            content()
            HorizontalDivider(color = ZestLine, thickness = 1.dp)
        }
    }
}

@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    accent: Color = MaterialTheme.colorScheme.primary,
    visualSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
    testTag: String? = null
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun LiquidGlassPillSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, if (selected) accent else ZestLine),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = ZestPrimary,
    contentColor: Color = Color.White,
    testTag: String? = null
) {
    val isSurfaceNeutral = containerColor == MaterialTheme.colorScheme.surface || containerColor == ZestSurface
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = if (isSurfaceNeutral) BorderStroke(1.dp, ZestLine) else null,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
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
}

@Composable
fun LiquidGlassDialogSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = ZestSurface,
        border = BorderStroke(1.dp, ZestLine),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            content = content
        )
    }
}

object LiquidGlassSheetDefaults {
    @Composable
    fun containerColor(): Color = ZestSurface

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun scrimColor(): Color = BottomSheetDefaults.ScrimColor

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun DragHandle() {
        BottomSheetDefaults.DragHandle()
    }
}
