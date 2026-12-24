package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestThemeState

/**
 * Shared animated liquid backdrop blur radius for Android 12+ (API 31+).
 * Falls back cleanly to 0.dp on older APIs while preserving rich frosted layers & scrims.
 */
@Composable
fun rememberLiquidBackdropBlur(
    isOpen: Boolean,
    maxBlur: Dp = 20.dp
): Dp {
    val target = if (isOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) maxBlur else 0.dp
    val animated by animateDpAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquid_backdrop_blur"
    )
    return animated
}

/**
 * Continuous gentle specular sweep progress used to animate drifting light across liquid glass surfaces.
 */
@Composable
fun rememberLiquidSheenProgress(durationMillis: Int = 5600): Float {
    val transition = rememberInfiniteTransition(label = "liquid_glass_sheen")
    val progress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "liquid_sheen_progress"
    )
    return progress
}

/**
 * Computes theme-adaptive liquid glass colors directly from MaterialTheme.colorScheme
 * (never hardcoding hex strings).
 */
@Composable
fun liquidGlassRimBrush(
    accent: Color = ZestPrimary,
    strong: Boolean = false
): Brush {
    val highlight = MaterialTheme.colorScheme.onSurface
    val topAlpha = if (strong) 0.40f else 0.26f
    val accentAlpha = if (strong) 0.24f else 0.10f
    val bottomAlpha = if (strong) 0.12f else 0.06f
    return Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = topAlpha),
            accent.copy(alpha = accentAlpha),
            highlight.copy(alpha = bottomAlpha),
            accent.copy(alpha = accentAlpha * 0.65f)
        )
    )
}

@Composable
fun liquidGlassFillBrush(
    tint: Color = MaterialTheme.colorScheme.surface,
    accent: Color = ZestPrimary,
    alpha: Float = 0.16f
): Brush {
    return Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (ZestThemeState.isDark) 0.10f else 0.22f).compositeOverSafe(tint.copy(alpha = alpha.coerceIn(0.06f, 0.30f))),
            tint.copy(alpha = alpha.coerceIn(0.06f, 0.30f)),
            accent.copy(alpha = if (ZestThemeState.isDark) 0.035f else 0.025f).compositeOverSafe(tint.copy(alpha = (alpha * 0.72f).coerceIn(0.04f, 0.22f)))
        )
    )
}

private fun Color.compositeOverSafe(background: Color): Color {
    val fgA = this.alpha
    val bgA = background.alpha
    val outA = fgA + bgA * (1f - fgA)
    if (outA <= 0f) return Color.Transparent
    return Color(
        red = (this.red * fgA + background.red * bgA * (1f - fgA)) / outA,
        green = (this.green * fgA + background.green * bgA * (1f - fgA)) / outA,
        blue = (this.blue * fgA + background.blue * bgA * (1f - fgA)) / outA,
        alpha = outA
    )
}

/**
 * Reusable liquid glass modifier adding frosted translucent gradient fill, animated drifting sheen,
 * and specular refractive rim border.
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tint: Color = MaterialTheme.colorScheme.surface,
    accent: Color = ZestPrimary,
    alpha: Float = 0.16f,
    borderWidth: Dp = 1.dp,
    strongRim: Boolean = false,
    animateSheen: Boolean = true,
    sheenAlpha: Float = 0.11f,
    elevation: Dp = 0.dp
): Modifier {
    val sheen = if (animateSheen) rememberLiquidSheenProgress() else -1f
    val fillBrush = liquidGlassFillBrush(tint = tint, accent = accent, alpha = alpha)
    val rimBrush = liquidGlassRimBrush(accent = accent, strong = strongRim)

    return this
        .then(if (elevation > 0.dp) Modifier.shadow(elevation = elevation, shape = shape, clip = false) else Modifier)
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        .drawWithContent {
            drawContent()
            if (animateSheen && sheen >= -0.35f) {
                val bandWidth = size.width * 0.42f
                val startX = sheen * (size.width + bandWidth) - bandWidth
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = sheenAlpha),
                            accent.copy(alpha = sheenAlpha * 0.7f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + bandWidth, size.height)
                    )
                )
            }
            // Top inner specular highlight line
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (strongRim) 0.42f else 0.24f),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.08f, 1.dp.toPx()),
                end = Offset(size.width * 0.92f, 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }
        .border(width = borderWidth, brush = rimBrush, shape = shape)
}

/**
 * Full-width edge-to-edge frosted liquid glass top bar platform with a crisp refractive bottom rim
 * and live ambient light sheen. Content scrolled beneath visibly tints and softens the platform.
 */
@Composable
fun LiquidGlassPlatformBar(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheen = rememberLiquidSheenProgress(durationMillis = 6800)
    val surface = MaterialTheme.colorScheme.surface
    val bg = MaterialTheme.colorScheme.background
    val onSurface = MaterialTheme.colorScheme.onSurface

    val platformGradient = Brush.verticalGradient(
        colors = listOf(
            surface.copy(alpha = 0.18f).compositeOverSafe(bg.copy(alpha = 0.10f)),
            surface.copy(alpha = 0.12f).compositeOverSafe(bg.copy(alpha = 0.08f))
        )
    )

    val bottomRimBrush = Brush.horizontalGradient(
        colors = listOf(
            accent.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.24f),
            accent.copy(alpha = 0.28f),
            Color.White.copy(alpha = 0.24f),
            accent.copy(alpha = 0.20f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, ambientColor = accent.copy(alpha = 0.25f), spotColor = onSurface.copy(alpha = 0.14f))
            .background(brush = platformGradient)
            .drawBehind {
                // Soft ambient liquid tint pool drifting slowly inside the top bar platform
                val orbCenterX = (sheen.coerceIn(-0.2f, 1.2f)) * size.width
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(orbCenterX, size.height * 0.45f),
                        radius = size.width * 0.42f
                    ),
                    radius = size.width * 0.42f,
                    center = Offset(orbCenterX, size.height * 0.45f)
                )
                // Subtle diagonal glass gleam
                val band = size.width * 0.35f
                val gx = sheen * (size.width + band) - band
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        start = Offset(gx, 0f),
                        end = Offset(gx + band, size.height)
                    )
                )
                // Crisp luminous bottom refractive rim
                val rimHeight = 1.25.dp.toPx()
                drawRect(
                    brush = bottomRimBrush,
                    topLeft = Offset(0f, size.height - rimHeight),
                    size = androidx.compose.ui.geometry.Size(size.width, rimHeight)
                )
            }
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/**
 * Tactile liquid glass circular icon button with 48.dp minimum touch target, specular rim,
 * translucent frosted body, and spring press physics.
 */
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.90f
            hovered -> 1.06f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "glass_icon_btn_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .hoverable(interactionSource)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .liquidGlassSurface(
                    shape = CircleShape,
                    tint = if (pressed) accent.copy(alpha = 0.24f).compositeOverSafe(MaterialTheme.colorScheme.surface)
                    else MaterialTheme.colorScheme.surface,
                    accent = accent,
                    alpha = if (pressed) 0.22f else 0.13f,
                    borderWidth = if (pressed || hovered) 1.25.dp else 1.dp,
                    strongRim = pressed || hovered,
                    animateSheen = false,
                    elevation = if (pressed) 2.dp else 6.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.42f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Tactile liquid glass pill chip/button with flexible content slot (great for top bar project switcher pill,
 * quick actions, and anchored popover triggers).
 */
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.94f
            hovered -> 1.03f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "glass_pill_scale"
    )
    val shape = RoundedCornerShape(50)
    val baseTint = if (selected) {
        accent.copy(alpha = 0.28f).compositeOverSafe(MaterialTheme.colorScheme.surface)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                shape = shape,
                tint = baseTint,
                accent = accent,
                alpha = if (selected) 0.22f else 0.14f,
                borderWidth = if (selected || pressed) 1.25.dp else 1.dp,
                strongRim = selected || pressed || hovered,
                animateSheen = selected,
                elevation = if (selected) 8.dp else 4.dp
            )
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Primary or translucent glass pill action button with animated liquid sheen, specular rim,
 * and spring press feedback. Used app-wide via ZestPillButton and directly in pop-outs.
 */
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            pressed -> 0.955f
            hovered -> 1.02f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMedium),
        label = "liquid_glass_btn_scale"
    )
    val shape = RoundedCornerShape(50)
    val effectiveTint = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant
    val effectiveFg = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                shape = shape,
                tint = effectiveTint,
                accent = if (enabled) containerColor else MaterialTheme.colorScheme.outline,
                alpha = if (enabled) 0.22f else 0.12f,
                borderWidth = 1.dp,
                strongRim = enabled && (pressed || hovered),
                animateSheen = enabled,
                sheenAlpha = 0.16f,
                elevation = if (enabled && !pressed) 10.dp else 2.dp
            )
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveFg) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = effectiveFg)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = effectiveFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Frosted glass dialog surface wrapper for confirmation dialogs and QR/export modals.
 */
@Composable
fun LiquidGlassDialogSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = shape,
                tint = MaterialTheme.colorScheme.surface,
                accent = MaterialTheme.colorScheme.primary,
                alpha = 0.24f,
                borderWidth = 1.25.dp,
                strongRim = true,
                animateSheen = true,
                sheenAlpha = 0.08f,
                elevation = 22.dp
            )
            .padding(20.dp),
        content = content
    )
}

/**
 * Unified glass visual tokens for ModalBottomSheets so every sheet across PitchFlow shares
 * consistent frosted translucency, backdrop scrim, and luminous drag handle.
 */
object LiquidGlassSheetDefaults {
    @Composable
    fun containerColor(): Color = MaterialTheme.colorScheme.surface.copy(alpha = if (ZestThemeState.isDark) 0.18f else 0.22f)

    @Composable
    fun scrimColor(): Color = MaterialTheme.colorScheme.background.copy(alpha = 0.42f)

    @Composable
    fun DragHandle() {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                            )
                        )
                    )
            )
        }
    }
}
