package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.core.content.ContextCompat
import com.example.data.AdvisorMessage
import com.example.data.AdvisorMode
import com.example.data.AdvisorRole
import com.example.data.AsyncUiState
import com.example.data.Project
import com.example.ui.theme.ZestDanger
import com.example.ui.theme.ZestDangerSoft
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSecondary
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestSurface2
import com.example.ui.theme.ZestTertiary
import com.example.ui.theme.ZestThemeState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CoachSheetTab(val label: String) {
    COACH("Pitch Coach"),
    DILIGENCE("Diligence"),
    BRIEFING("Briefing")
}

private val coachQuickPrompts = listOf(
    "Roast my 30s pitch",
    "Sharpen our moat",
    "Top partner objection?",
    "Coach my close"
)

private val diligenceQuickPrompts = listOf(
    "Frame our valuation",
    "Defend our NRR",
    "Use of funds slide",
    "Key risk to preempt"
)

/**
 * Computes the animated backdrop blur radius for Android 12+ (API 31+) full-focus mode.
 * Returns 0.dp when closed or on pre-Android 12 devices (where the scrim still focuses cleanly).
 */
@Composable
fun rememberCoachBackdropBlur(isOpen: Boolean): androidx.compose.ui.unit.Dp {
    val target = if (isOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 20.dp else 0.dp
    val animated by animateDpAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "coach_backdrop_blur"
    )
    return animated
}

/**
 * Draggable liquid AI Coach bubble that expands with a fluid spring morph into a hovering,
 * non-fullscreen chat card while the entire app behind it is blurred into full focus.
 */
@Composable
fun FloatingAiCoachOverlay(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    activeProject: Project?,
    advisorMessages: List<AdvisorMessage>,
    chatStreamingState: AsyncUiState<String>,
    briefingState: AsyncUiState<String>,
    onSendAdvisorMessage: (Project, AdvisorMode, String) -> Unit,
    onGenerateBriefing: () -> Unit,
    onCreateProject: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = isOpen) {
        focusManager.clearFocus()
        onOpenChange(false)
    }

    var sheetTab by remember { mutableStateOf(CoachSheetTab.COACH) }
    var prompt by remember { mutableStateOf("") }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }

    val activeMode = if (sheetTab == CoachSheetTab.DILIGENCE) AdvisorMode.DILIGENCE else AdvisorMode.COACH

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    LaunchedEffect(isOpen) {
        if (!isOpen) {
            tts.stop()
            speakingMessageId = null
            focusManager.clearFocus()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) prompt = spoken
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            runCatching {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Deliver your pitch or ask your AI Coach")
                }
                speechLauncher.launch(i)
            }.onFailure { onNotify("Speech recognition is not available on this device.") }
        } else {
            onNotify("Microphone permission is needed for voice pitch practice.")
        }
    }

    fun launchVoiceInput() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            runCatching {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Deliver your pitch or ask your AI Coach")
                }
                speechLauncher.launch(i)
            }.onFailure { onNotify("Speech recognizer unavailable.") }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun speakText(id: String, text: String) {
        if (speakingMessageId == id) {
            tts.stop()
            speakingMessageId = null
        } else {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "coach_$id")
            speakingMessageId = id
        }
    }

    // Living liquid animation clock shared by bubble aura & hovering card border/blobs.
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_coach_clock")
    val liquidPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "liquid_phase"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (chatStreamingState is AsyncUiState.Streaming || chatStreamingState is AsyncUiState.Loading) 950 else 2400,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liquid_pulse"
    )

    // Smooth open/close liquid morph progress (with slight elastic overshoot for fluid feel).
    val morphScaleX by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0.14f,
        animationSpec = spring(
            dampingRatio = 0.70f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquid_morph_scale_x"
    )
    val morphScaleY by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0.11f,
        animationSpec = spring(
            dampingRatio = 0.64f,
            stiffness = 280f
        ),
        label = "liquid_morph_scale_y"
    )
    val morphAlpha by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isOpen) 260 else 190,
            easing = FastOutSlowInEasing
        ),
        label = "liquid_morph_alpha"
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (isOpen) (if (ZestThemeState.isDark) 0.56f else 0.40f) else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "coach_focus_scrim_alpha"
    )
    val cardCornerRadius by animateDpAsState(
        targetValue = if (isOpen) 30.dp else 140.dp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "liquid_corner_radius"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        val bubbleSizeDp = 60.dp
        val bubblePx = with(density) { bubbleSizeDp.toPx() }
        val edgeMarginPx = with(density) { 16.dp.toPx() }
        val topSafePx = with(density) { 78.dp.toPx() }
        val bottomSafePx = with(density) { 102.dp.toPx() }

        val defaultX = (containerW - bubblePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val defaultY = (containerH - bubblePx - bottomSafePx).coerceAtLeast(topSafePx)

        var hasDragged by remember { mutableStateOf(false) }
        var targetX by remember { mutableFloatStateOf(defaultX) }
        var targetY by remember { mutableFloatStateOf(defaultY) }
        var isDragging by remember { mutableStateOf(false) }

        LaunchedEffect(containerW, containerH) {
            if (!hasDragged) {
                targetX = defaultX
                targetY = defaultY
            } else {
                targetX = targetX.coerceIn(edgeMarginPx, (containerW - bubblePx - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                targetY = targetY.coerceIn(topSafePx, (containerH - bubblePx - bottomSafePx).coerceAtLeast(topSafePx))
            }
        }

        val animatedBubbleX by animateFloatAsState(
            targetValue = targetX,
            animationSpec = if (isDragging) spring(stiffness = Spring.StiffnessHigh) else spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "bubble_snap_x"
        )
        val animatedBubbleY by animateFloatAsState(
            targetValue = targetY,
            animationSpec = if (isDragging) spring(stiffness = Spring.StiffnessHigh) else spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "bubble_snap_y"
        )

        // Focus scrim blocking background interactions while everything behind is blurred.
        if (scrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1B1035).copy(alpha = scrimAlpha * 0.85f),
                                Color(0xFF0A0614).copy(alpha = scrimAlpha * 1.15f)
                            )
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        focusManager.clearFocus()
                        onOpenChange(false)
                    }
                    .testTag("ai_coach_focus_scrim")
            )
        }

        // Hovering liquid chat box (big enough for deep coaching, NOT full page).
        if (morphAlpha > 0.01f) {
            val bubbleCenterXFraction = ((animatedBubbleX + bubblePx / 2f) / containerW.coerceAtLeast(1f)).coerceIn(0.1f, 0.9f)
            val bubbleCenterYFraction = ((animatedBubbleY + bubblePx / 2f) / containerH.coerceAtLeast(1f)).coerceIn(0.1f, 0.9f)

            val translateX = lerp(
                start = (animatedBubbleX + bubblePx / 2f - containerW / 2f).dp / density.density,
                stop = 0.dp,
                fraction = morphAlpha
            )
            val translateY = lerp(
                start = (animatedBubbleY + bubblePx / 2f - containerH / 2f).dp / density.density,
                stop = 0.dp,
                fraction = morphAlpha
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                val shape = RoundedCornerShape(cardCornerRadius)
                val primaryColor = ZestPrimary
                val tertiaryColor = ZestTertiary
                val secondaryColor = ZestSecondary
                val surfaceColor = ZestSurface
                val isBusy = chatStreamingState is AsyncUiState.Loading || chatStreamingState is AsyncUiState.Streaming

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 500.dp)
                        .fillMaxHeight(0.72f)
                        .heightIn(min = 380.dp, max = 660.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(
                                pivotFractionX = 0.5f + (bubbleCenterXFraction - 0.5f) * (1f - morphAlpha) * 0.4f,
                                pivotFractionY = 0.5f + (bubbleCenterYFraction - 0.5f) * (1f - morphAlpha) * 0.4f
                            )
                            scaleX = morphScaleX
                            scaleY = morphScaleY
                            translationX = with(density) { translateX.toPx() } * 0.25f
                            translationY = with(density) { translateY.toPx() } * 0.25f
                            alpha = morphAlpha
                        }
                        .shadow(
                            elevation = 28.dp,
                            shape = shape,
                            ambientColor = primaryColor.copy(alpha = 0.45f),
                            spotColor = tertiaryColor.copy(alpha = 0.35f)
                        )
                        .clip(shape)
                        .background(surfaceColor.copy(alpha = if (ZestThemeState.isDark) 0.94f else 0.97f))
                        .drawBehind {
                            // Ambient liquid gradient blobs floating gently behind the chat content.
                            val w = size.width
                            val h = size.height
                            val b1x = w * (0.20f + 0.14f * cos(liquidPhase))
                            val b1y = h * (0.14f + 0.08f * sin(liquidPhase * 1.1f))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primaryColor.copy(alpha = 0.14f), Color.Transparent),
                                    center = Offset(b1x, b1y),
                                    radius = w * 0.58f
                                ),
                                center = Offset(b1x, b1y),
                                radius = w * 0.58f
                            )
                            val b2x = w * (0.82f + 0.12f * sin(liquidPhase * 0.9f))
                            val b2y = h * (0.84f + 0.09f * cos(liquidPhase * 1.2f))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(tertiaryColor.copy(alpha = 0.13f), Color.Transparent),
                                    center = Offset(b2x, b2y),
                                    radius = w * 0.52f
                                ),
                                center = Offset(b2x, b2y),
                                radius = w * 0.52f
                            )
                            // Flowing liquid iridescent rim around the hovering card.
                            val rimStroke = if (isBusy) 3.2.dp.toPx() else 2.2.dp.toPx()
                            val shift = (liquidPhase / (2f * PI.toFloat())) * w
                            val borderBrush = Brush.linearGradient(
                                colors = listOf(primaryColor, tertiaryColor, secondaryColor.copy(alpha = 0.85f), primaryColor),
                                start = Offset(-w * 0.5f + shift, 0f),
                                end = Offset(w * 0.8f + shift, h)
                            )
                            drawRoundRect(
                                brush = borderBrush,
                                topLeft = Offset(rimStroke / 2f, rimStroke / 2f),
                                size = Size(w - rimStroke, h - rimStroke),
                                cornerRadius = CornerRadius(cardCornerRadius.toPx(), cardCornerRadius.toPx()),
                                style = Stroke(width = rimStroke)
                            )
                        }
                        // Absorb taps inside the card so they don't dismiss the scrim.
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .testTag("ai_coach_hover_panel")
                ) {
                    CoachHoverPanelContent(
                        activeProject = activeProject,
                        sheetTab = sheetTab,
                        onSelectTab = { sheetTab = it },
                        activeMode = activeMode,
                        advisorMessages = advisorMessages,
                        chatStreamingState = chatStreamingState,
                        briefingState = briefingState,
                        prompt = prompt,
                        onPromptChange = { prompt = it },
                        liquidPhase = liquidPhase,
                        speakingMessageId = speakingMessageId,
                        onSpeakText = ::speakText,
                        onVoiceClick = ::launchVoiceInput,
                        onSend = { textToSend ->
                            if (activeProject != null && textToSend.isNotBlank() && chatStreamingState !is AsyncUiState.Loading) {
                                onSendAdvisorMessage(activeProject, activeMode, textToSend)
                                prompt = ""
                            }
                        },
                        onGenerateBriefing = onGenerateBriefing,
                        onCreateProject = {
                            onOpenChange(false)
                            onCreateProject()
                        },
                        onClose = {
                            focusManager.clearFocus()
                            onOpenChange(false)
                        }
                    )
                }
            }
        }

        // Draggable Floating Liquid Bubble (hidden while expanded).
        AnimatedVisibility(
            visible = !isOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
            modifier = Modifier
                .offset { IntOffset(animatedBubbleX.roundToInt(), animatedBubbleY.roundToInt()) }
        ) {
            LiquidCoachBubble(
                bubbleSize = bubbleSizeDp,
                liquidPhase = liquidPhase,
                pulseScale = pulseScale,
                isBusy = chatStreamingState is AsyncUiState.Loading || chatStreamingState is AsyncUiState.Streaming,
                hasUnreadError = chatStreamingState is AsyncUiState.Error,
                onClick = { onOpenChange(true) },
                modifier = Modifier
                    .pointerInput(containerW, containerH) {
                        detectDragGestures(
                            onDragStart = {
                                hasDragged = true
                                isDragging = true
                            },
                            onDragEnd = {
                                isDragging = false
                                val centerX = targetX + bubblePx / 2f
                                targetX = if (centerX < containerW / 2f) {
                                    edgeMarginPx
                                } else {
                                    (containerW - bubblePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                targetX = (targetX + dragAmount.x).coerceIn(
                                    edgeMarginPx,
                                    (containerW - bubblePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                                )
                                targetY = (targetY + dragAmount.y).coerceIn(
                                    topSafePx,
                                    (containerH - bubblePx - bottomSafePx).coerceAtLeast(topSafePx)
                                )
                            }
                        )
                    }
            )
        }
    }
}

@Composable
private fun LiquidCoachBubble(
    bubbleSize: androidx.compose.ui.unit.Dp,
    liquidPhase: Float,
    pulseScale: Float,
    isBusy: Boolean,
    hasUnreadError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()

    val tactileScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.88f
            hovered -> 1.09f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "coach_bubble_tactile_scale"
    )

    val primaryColor = ZestPrimary
    val tertiaryColor = ZestTertiary
    val secondaryColor = ZestSecondary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(bubbleSize)
            .hoverable(interactionSource)
            .graphicsLayer {
                scaleX = tactileScale
                scaleY = tactileScale
            }
    ) {
        // Liquid pulsing outer halo.
        Canvas(modifier = Modifier.size(bubbleSize + 18.dp)) {
            val r = (size.minDimension / 2f) * (0.82f + 0.14f * (pulseScale - 0.96f) / 0.11f)
            val wobbleX = 2.5.dp.toPx() * cos(liquidPhase * 1.4f)
            val wobbleY = 2.5.dp.toPx() * sin(liquidPhase * 1.1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (isBusy) 0.42f else 0.28f),
                        tertiaryColor.copy(alpha = if (isBusy) 0.26f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(center.x + wobbleX, center.y + wobbleY),
                    radius = r
                ),
                center = Offset(center.x + wobbleX, center.y + wobbleY),
                radius = r
            )
        }

        // Core liquid orb button.
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = if (hovered) 18.dp else 12.dp,
            modifier = Modifier
                .size(bubbleSize)
                .testTag("ai_coach_floating_bubble")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        val offsetX = w * 0.18f * cos(liquidPhase)
                        val offsetY = h * 0.18f * sin(liquidPhase * 1.2f)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(primaryColor, Color(0xFF6B2EF5), tertiaryColor),
                                start = Offset(offsetX, offsetY),
                                end = Offset(w - offsetX, h - offsetY)
                            )
                        )
                        // Specular liquid gloss droplet highlight.
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.48f), Color.Transparent),
                                center = Offset(w * 0.32f, h * 0.26f),
                                radius = w * 0.42f
                            ),
                            center = Offset(w * 0.32f, h * 0.26f),
                            radius = w * 0.42f
                        )
                        // Warm liquid shimmer rim.
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.65f),
                                    tertiaryColor.copy(alpha = 0.4f),
                                    secondaryColor.copy(alpha = 0.55f),
                                    Color.White.copy(alpha = 0.65f)
                                )
                            ),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Open AI Coach",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        if (isBusy || hasUnreadError) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (hasUnreadError) ZestDanger else secondaryColor)
            )
        }
    }
}

@Composable
private fun CoachHoverPanelContent(
    activeProject: Project?,
    sheetTab: CoachSheetTab,
    onSelectTab: (CoachSheetTab) -> Unit,
    activeMode: AdvisorMode,
    advisorMessages: List<AdvisorMessage>,
    chatStreamingState: AsyncUiState<String>,
    briefingState: AsyncUiState<String>,
    prompt: String,
    onPromptChange: (String) -> Unit,
    liquidPhase: Float,
    speakingMessageId: String?,
    onSpeakText: (String, String) -> Unit,
    onVoiceClick: () -> Unit,
    onSend: (String) -> Unit,
    onGenerateBriefing: () -> Unit,
    onCreateProject: () -> Unit,
    onClose: () -> Unit
) {
    val thread = remember(advisorMessages, activeProject?.id, activeMode) {
        if (activeProject == null) emptyList()
        else advisorMessages
            .filter { it.projectId == activeProject.id && it.mode == activeMode.name }
            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
    }
    val listState = rememberLazyListState()
    val streamingText = (chatStreamingState as? AsyncUiState.Streaming)?.text.orEmpty()

    LaunchedEffect(thread.size, streamingText.length, sheetTab) {
        if (sheetTab != CoachSheetTab.BRIEFING) {
            val count = thread.size + if (chatStreamingState is AsyncUiState.Streaming || chatStreamingState is AsyncUiState.Loading) 1 else 0
            if (count > 0) {
                runCatching { listState.animateScrollToItem(count - 1) }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header row with living mini orb, project chip, and close action.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                val primaryColor = ZestPrimary
                val tertiaryColor = ZestTertiary
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .drawBehind {
                            val shift = 0.2f * cos(liquidPhase) * size.width
                            drawRect(
                                Brush.linearGradient(
                                    colors = listOf(primaryColor, tertiaryColor),
                                    start = Offset(shift, 0f),
                                    end = Offset(size.width - shift, size.height)
                                )
                            )
                        }
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Coach",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ZestInk,
                        maxLines = 1
                    )
                    Text(
                        text = activeProject?.let { "${it.name} · Focus mode" } ?: "Select or create a project",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZestInk2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("ai_coach_close_btn")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close AI Coach", tint = ZestInk2)
            }
        }

        // Mode switcher pills.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CoachSheetTab.entries.forEach { tab ->
                ZestFilterPill(
                    label = tab.label,
                    selected = sheetTab == tab,
                    onClick = { onSelectTab(tab) },
                    testTag = "ai_coach_tab_${tab.name.lowercase()}"
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (sheetTab == CoachSheetTab.BRIEFING) {
            BriefingPanelContent(
                briefingState = briefingState,
                isSpeaking = speakingMessageId == "briefing",
                onGenerate = onGenerateBriefing,
                onToggleSpeak = { text -> onSpeakText("briefing", text) },
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        if (activeProject == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ZestPrimary, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Create a project to unlock AI Coach", style = MaterialTheme.typography.titleMedium, color = ZestInk)
                    Spacer(Modifier.height(6.dp))
                    Text("Coaching adapts to your active round, thesis, and traction.", style = MaterialTheme.typography.bodySmall, color = ZestInk2)
                    Spacer(Modifier.height(16.dp))
                    ZestPillButton(text = "Create Project", onClick = onCreateProject, testTag = "ai_coach_create_project_btn")
                }
            }
            return@Column
        }

        // Conversation message feed.
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (thread.isEmpty() && chatStreamingState !is AsyncUiState.Loading && chatStreamingState !is AsyncUiState.Streaming) {
                item(key = "welcome_hint") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ZestPrimarySoft.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, ZestPrimary.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (activeMode == AdvisorMode.COACH) "Live Pitch Rehearsal" else "Diligence War Room",
                                style = MaterialTheme.typography.titleSmall,
                                color = ZestPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (activeMode == AdvisorMode.COACH) {
                                    "Pitch ${activeProject.name} out loud or type your opening. I'll push back like a Seed partner and tighten your delivery."
                                } else {
                                    "Pressure-test your memo, valuation, metrics, or toughest investor objections for ${activeProject.name}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ZestInk
                            )
                        }
                    }
                }
            }

            items(thread, key = { it.id.ifBlank { "${it.createdAt?.seconds}_${it.content.hashCode()}" } }) { msg ->
                val isUser = msg.role == AdvisorRole.USER.name
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isUser) 20.dp else 6.dp,
                            bottomEnd = if (isUser) 6.dp else 20.dp
                        ),
                        color = if (isUser) ZestPrimary else ZestSurface2,
                        border = if (isUser) null else BorderStroke(1.dp, ZestLine),
                        modifier = Modifier.widthIn(max = 340.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isUser) "You" else "AI Coach",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUser) Color.White.copy(alpha = 0.85f) else ZestPrimary
                                )
                                if (!isUser) {
                                    val msgKey = msg.id.ifBlank { msg.content.hashCode().toString() }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { onSpeakText(msgKey, msg.content) }
                                            .padding(2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (speakingMessageId == msgKey) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                            contentDescription = if (speakingMessageId == msgKey) "Stop speaking" else "Read reply aloud",
                                            tint = ZestPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) Color.White else ZestInk
                            )
                        }
                    }
                }
            }

            if (chatStreamingState is AsyncUiState.Streaming) {
                item(key = "streaming_bubble") {
                    Surface(
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp),
                        color = ZestSurface2,
                        border = BorderStroke(1.dp, ZestPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier.widthIn(max = 340.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text("AI Coach", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ZestPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(chatStreamingState.text, style = MaterialTheme.typography.bodyMedium, color = ZestInk)
                        }
                    }
                }
            } else if (chatStreamingState is AsyncUiState.Loading) {
                item(key = "thinking_bubble") {
                    LiquidThinkingDots(liquidPhase = liquidPhase)
                }
            } else if (chatStreamingState is AsyncUiState.Error) {
                item(key = "error_bubble") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ZestDangerSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = chatStreamingState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZestDanger,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Quick coaching starter chips.
        val starters = if (activeMode == AdvisorMode.COACH) coachQuickPrompts else diligenceQuickPrompts
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(starters) { starter ->
                Surface(
                    onClick = { onSend(starter) },
                    enabled = chatStreamingState !is AsyncUiState.Loading,
                    shape = RoundedCornerShape(50),
                    color = ZestSurface2,
                    border = BorderStroke(1.dp, ZestLine),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = starter,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZestInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Bottom input dock.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onVoiceClick,
                modifier = Modifier.testTag("ai_coach_mic_btn")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = "Voice pitch input", tint = ZestPrimary)
            }
            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                placeholder = {
                    Text(
                        text = if (activeMode == AdvisorMode.COACH) "Deliver your pitch…" else "Ask diligence question…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend(prompt) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZestPrimary,
                    unfocusedBorderColor = ZestLine,
                    focusedContainerColor = ZestSurface2.copy(alpha = 0.65f),
                    unfocusedContainerColor = ZestSurface2.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_coach_input_field")
            )
            val canSend = prompt.isNotBlank() && chatStreamingState !is AsyncUiState.Loading
            Surface(
                onClick = { onSend(prompt) },
                enabled = canSend,
                shape = CircleShape,
                color = if (canSend) ZestPrimary else ZestSurface2,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_coach_send_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = if (canSend) Color.White else ZestInk2,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidThinkingDots(liquidPhase: Float) {
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp),
        color = ZestSurface2,
        border = BorderStroke(1.dp, ZestPrimary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { idx ->
                val wave = ((sin(liquidPhase * 3f + idx * 1.1f) + 1f) / 2f)
                val dotColor = if (idx == 1) ZestTertiary else ZestPrimary
                Box(
                    modifier = Modifier
                        .size((7 + wave * 3f).dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = 0.45f + wave * 0.55f))
                )
            }
            Spacer(Modifier.width(4.dp))
            Text("Thinking…", style = MaterialTheme.typography.labelSmall, color = ZestInk2)
        }
    }
}

@Composable
private fun BriefingPanelContent(
    briefingState: AsyncUiState<String>,
    isSpeaking: Boolean,
    onGenerate: () -> Unit,
    onToggleSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ZestInverseCard {
                Text("Spoken Daily Briefing", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text(
                    "60-second executive recap of capital raised, open/CTR/reply metrics, and stalled investors.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f)
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZestPillButton(
                        text = if (briefingState is AsyncUiState.Loading) "Writing…" else "Generate Briefing",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = briefingState !is AsyncUiState.Loading,
                        onClick = onGenerate,
                        testTag = "ai_coach_generate_briefing_btn"
                    )
                    if (briefingState is AsyncUiState.Success) {
                        ZestPillButton(
                            text = if (isSpeaking) "Stop" else "Play",
                            icon = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            containerColor = Color.White,
                            contentColor = ZestInk,
                            onClick = { onToggleSpeak(briefingState.data) },
                            testTag = "ai_coach_play_briefing_btn"
                        )
                    }
                }
            }
        }
        if (briefingState is AsyncUiState.Success) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ZestSurface2,
                    border = BorderStroke(1.dp, ZestLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = briefingState.data,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZestInk,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else if (briefingState is AsyncUiState.Error) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ZestDangerSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = briefingState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZestDanger,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
