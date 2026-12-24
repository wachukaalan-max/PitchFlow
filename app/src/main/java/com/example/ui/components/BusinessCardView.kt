package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import com.example.data.CardAssetHelper
import com.example.data.CardDesignCatalog
import com.example.data.CardDesignSpec
import com.example.data.CardExportHelper
import com.example.data.CardLayoutVariant
import com.example.data.FounderProfile
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestPrimary

@Composable
fun FlippableBusinessCard(
    profile: FounderProfile,
    design: CardDesignSpec,
    modifier: Modifier = Modifier,
    showFlipHint: Boolean = true,
    avatarBitmap: Bitmap? = null,
    logoBitmap: Bitmap? = null,
    eventTag: String = ""
) {
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessLow
        ),
        label = "card_flip_rotation"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val motion = rememberTactileInteraction(
        interactionSource = interactionSource,
        hoverScale = 1.018f,
        pressedScale = 0.965f,
        idleElevation = 10.dp,
        hoverElevation = 18.dp,
        pressedElevation = 3.dp
    )
    val density = LocalDensity.current.density

    val qrPayload = remember(
        profile.pitchDeckUrl,
        profile.websiteUrl,
        profile.fullName,
        profile.email,
        profile.phone,
        profile.company,
        profile.title,
        profile.location,
        profile.tagline
    ) {
        CardExportHelper.primaryQrPayload(profile)
    }

    val qrBitmap = remember(qrPayload, design.id) {
        runCatching {
            CardExportHelper.generateQrBitmap(
                content = qrPayload,
                sizePx = 420,
                darkColor = design.qrDark,
                lightColor = design.qrLight
            )
        }.getOrNull()
    }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.75f)
                .testTag("business_card_flip_surface")
                .hoverable(interactionSource)
                .graphicsLayer {
                    scaleX = motion.scale
                    scaleY = motion.scale
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) { flipped = !flipped }
        ) {
            if (rotation <= 90f) {
                BusinessCardFront(
                    profile = profile,
                    design = design,
                    miniQr = if (profile.showQrOnCard) qrBitmap else null,
                    avatarBitmap = avatarBitmap,
                    logoBitmap = logoBitmap,
                    eventTag = eventTag,
                    shadowElevation = motion.elevation,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                BusinessCardBack(
                    profile = profile,
                    design = design,
                    qrBitmap = qrBitmap,
                    shadowElevation = motion.elevation,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                )
            }
        }
        if (showFlipHint) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Swipe,
                    contentDescription = null,
                    tint = ZestInk2,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (flipped) "Showing back · Tap to flip front" else "Tap card to flip for QR & contact details",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZestInk2
                )
            }
        }
    }
}

@Composable
fun BusinessCardFront(
    profile: FounderProfile,
    design: CardDesignSpec,
    miniQr: Bitmap?,
    modifier: Modifier = Modifier,
    compactPreview: Boolean = false,
    avatarBitmap: Bitmap? = null,
    logoBitmap: Bitmap? = null,
    eventTag: String = "",
    shadowElevation: Dp = if (compactPreview) 2.dp else 10.dp
) {
    val shape = RoundedCornerShape(if (compactPreview) 14.dp else 22.dp)
    val fontFamily = if (design.useMono) FontFamily.Monospace else FontFamily.Default
    val nameText = profile.fullName.trim().ifEmpty { "Your Name" }
    val roleText = profile.title.trim().ifEmpty { "Founder & CEO" }
    val companyText = profile.company.trim().ifEmpty { "PitchFlow" }
    val borderWidth = if (design.layout == CardLayoutVariant.BRUTALIST_GRID) {
        if (compactPreview) 2.dp else 3.dp
    } else 1.dp

    Surface(
        modifier = modifier,
        shape = shape,
        shadowElevation = shadowElevation,
        border = BorderStroke(borderWidth, design.borderColor),
        color = design.bgStart
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CardArtworkBackdrop(design = design, initial = nameText.firstOrNull()?.uppercaseChar()?.toString() ?: "P")

            when (design.layout) {
                CardLayoutVariant.TERMINAL_WINDOW -> {
                    TerminalCardContent(profile, design, companyText, nameText, roleText, miniQr, compactPreview)
                }
                CardLayoutVariant.BRUTALIST_GRID -> {
                    BrutalistCardContent(profile, design, companyText, nameText, roleText, miniQr, compactPreview)
                }
                else -> {
                    val leftPad = if (design.layout == CardLayoutVariant.EDITORIAL_SPLIT) {
                        if (compactPreview) 12.dp else 26.dp
                    } else {
                        if (compactPreview) 10.dp else 20.dp
                    }
                    val padV = if (compactPreview) 9.dp else 18.dp
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = leftPad, end = if (compactPreview) 10.dp else 20.dp, top = padV, bottom = padV),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top bar: company badge + NFC indicator
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(design.badgeBg)
                                    .padding(
                                        horizontal = if (compactPreview) 6.dp else 10.dp,
                                        vertical = if (compactPreview) 2.dp else 4.dp
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 3.dp else 6.dp)
                                ) {
                                    if (logoBitmap != null) {
                                        Image(
                                            bitmap = logoBitmap.asImageBitmap(),
                                            contentDescription = "Company logo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(if (compactPreview) 10.dp else 18.dp)
                                                .clip(RoundedCornerShape(if (compactPreview) 3.dp else 5.dp))
                                        )
                                    }
                                    Text(
                                        text = companyText.uppercase(),
                                        color = design.badgeText,
                                        fontFamily = fontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (compactPreview) 7.sp else 10.sp,
                                        letterSpacing = 0.8.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (profile.nfcChipEnabled) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Nfc,
                                        contentDescription = "NFC chip enabled",
                                        tint = design.accentColor,
                                        modifier = Modifier.size(if (compactPreview) 11.dp else 16.dp)
                                    )
                                    if (!compactPreview) {
                                        Text(
                                            text = "NFC",
                                            color = design.accentColor,
                                            fontFamily = fontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.8.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Middle identity block
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(end = if (miniQr != null && !compactPreview) 78.dp else 0.dp)
                        ) {
                            if (avatarBitmap != null && !compactPreview) {
                                Image(
                                    bitmap = avatarBitmap.asImageBitmap(),
                                    contentDescription = "Founder photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, design.accentColor, CircleShape)
                                )
                            }
                            Column {
                                Text(
                                    text = nameText,
                                    color = design.primaryText,
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (compactPreview) 12.sp else 22.sp,
                                    lineHeight = if (compactPreview) 14.sp else 25.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(if (compactPreview) 1.dp else 2.dp))
                                Text(
                                    text = roleText,
                                    color = design.accentColor,
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (compactPreview) 8.sp else 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!compactPreview && eventTag.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = eventTag.trim(),
                                        color = design.secondaryText,
                                        fontFamily = fontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (!compactPreview && profile.tagline.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = profile.tagline.trim(),
                                        color = design.secondaryText,
                                        fontFamily = fontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Bottom contact row + optional mini QR
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(if (compactPreview) 1.dp else 3.dp)
                            ) {
                                val email = profile.email.trim().ifEmpty { "founder@startup.com" }
                                Text(
                                    text = email,
                                    color = design.secondaryText,
                                    fontFamily = fontFamily,
                                    fontSize = if (compactPreview) 7.sp else 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!compactPreview) {
                                    val subLine = listOfNotNull(
                                        profile.location.trim().takeIf { it.isNotEmpty() },
                                        profile.websiteUrl.trim().takeIf { it.isNotEmpty() }
                                            ?: profile.phone.trim().takeIf { it.isNotEmpty() }
                                    ).joinToString(" · ")
                                    if (subLine.isNotEmpty()) {
                                        Text(
                                            text = subLine,
                                            color = design.secondaryText.copy(alpha = 0.88f),
                                            fontFamily = fontFamily,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (miniQr != null && !compactPreview) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(design.qrLight))
                                        .padding(4.dp)
                                ) {
                                    Image(
                                        bitmap = miniQr.asImageBitmap(),
                                        contentDescription = "Business card QR code",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else if (profile.showQrOnCard && compactPreview) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = null,
                                    tint = design.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalCardContent(
    profile: FounderProfile,
    design: CardDesignSpec,
    companyText: String,
    nameText: String,
    roleText: String,
    miniQr: Bitmap?,
    compactPreview: Boolean
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Window chrome bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF21262D))
                .padding(horizontal = if (compactPreview) 7.dp else 14.dp, vertical = if (compactPreview) 4.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 3.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(if (compactPreview) 5.dp else 9.dp).clip(CircleShape).background(Color(0xFFFF5F56)))
                Box(Modifier.size(if (compactPreview) 5.dp else 9.dp).clip(CircleShape).background(Color(0xFFFFBD2E)))
                Box(Modifier.size(if (compactPreview) 5.dp else 9.dp).clip(CircleShape).background(Color(0xFF27C93F)))
                Spacer(Modifier.width(if (compactPreview) 4.dp else 8.dp))
                Text(
                    text = "founder@pitchflow:~/${companyText.lowercase().replace(" ", "-")}",
                    color = Color(0xFF8B949E),
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (compactPreview) 6.sp else 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (profile.nfcChipEnabled) {
                Icon(
                    imageVector = Icons.Outlined.Nfc,
                    contentDescription = "NFC chip enabled",
                    tint = design.accentColor,
                    modifier = Modifier.size(if (compactPreview) 9.dp else 14.dp)
                )
            }
        }
        // Body CLI lines
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compactPreview) 8.dp else 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compactPreview) 2.dp else 5.dp)
            ) {
                Text(
                    text = "$ whoami",
                    color = design.accentColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (compactPreview) 7.sp else 11.sp
                )
                Text(
                    text = nameText,
                    color = design.primaryText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compactPreview) 11.sp else 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "role: \"$roleText\"",
                    color = design.secondaryText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (compactPreview) 7.sp else 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compactPreview) {
                    Text(
                        text = "mail: \"${profile.email.ifBlank { "founder@startup.com" }}\"",
                        color = Color(0xFF79C0FF),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.pitchDeckUrl.isNotBlank() || profile.websiteUrl.isNotBlank()) {
                        Text(
                            text = "deck: \"${profile.pitchDeckUrl.ifBlank { profile.websiteUrl }}\"",
                            color = Color(0xFFD2A8FF),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (miniQr != null && !compactPreview) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(design.qrLight))
                        .padding(4.dp)
                ) {
                    Image(bitmap = miniQr.asImageBitmap(), contentDescription = "QR code", modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun BrutalistCardContent(
    profile: FounderProfile,
    design: CardDesignSpec,
    companyText: String,
    nameText: String,
    roleText: String,
    miniQr: Bitmap?,
    compactPreview: Boolean
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101010))
                .padding(horizontal = if (compactPreview) 7.dp else 16.dp, vertical = if (compactPreview) 3.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "// ${companyText.uppercase()}",
                color = design.bgStart,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = if (compactPreview) 7.sp else 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (profile.nfcChipEnabled) {
                Text(
                    text = "[NFC]",
                    color = design.bgStart,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compactPreview) 6.sp else 10.sp
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compactPreview) 8.dp else 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = nameText.uppercase(),
                    color = design.primaryText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = if (compactPreview) 11.sp else 21.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(if (compactPreview) 2.dp else 4.dp))
                Box(
                    modifier = Modifier
                        .background(Color(0xFF101010))
                        .padding(horizontal = if (compactPreview) 4.dp else 8.dp, vertical = if (compactPreview) 1.dp else 3.dp)
                ) {
                    Text(
                        text = roleText.uppercase(),
                        color = design.bgStart,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compactPreview) 6.sp else 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!compactPreview) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = profile.email.ifBlank { "founder@startup.com" },
                        color = design.primaryText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (miniQr != null && !compactPreview) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .border(2.dp, Color(0xFF101010))
                        .background(Color(design.qrLight))
                        .padding(3.dp)
                ) {
                    Image(bitmap = miniQr.asImageBitmap(), contentDescription = "QR code", modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun CardArtworkBackdrop(design: CardDesignSpec, initial: String) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(design.bgStart, design.bgEnd),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )
        when (design.layout) {
            CardLayoutVariant.SIGNATURE_PILL -> {
                drawCircle(
                    color = design.bgAccent.copy(alpha = 0.42f),
                    radius = size.minDimension * 0.56f,
                    center = Offset(size.width * 0.92f, size.height * 0.12f)
                )
                drawCircle(
                    color = design.accentColor.copy(alpha = 0.25f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.08f, size.height * 0.98f)
                )
            }
            CardLayoutVariant.METAL_BRUSHED -> {
                var y = 6f
                while (y < size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y - 16f),
                        strokeWidth = 1.4f
                    )
                    y += 10f
                }
                drawRect(
                    color = design.accentColor.copy(alpha = 0.35f),
                    topLeft = Offset(0f, size.height - 8f),
                    size = Size(size.width, 8f)
                )
            }
            CardLayoutVariant.EDITORIAL_SPLIT -> {
                drawRect(
                    color = design.bgAccent,
                    topLeft = Offset.Zero,
                    size = Size(size.width * 0.025f, size.height)
                )
                drawLine(
                    color = design.borderColor,
                    start = Offset(size.width * 0.08f, size.height * 0.65f),
                    end = Offset(size.width * 0.92f, size.height * 0.65f),
                    strokeWidth = 1.5f
                )
            }
            CardLayoutVariant.GLASS_STACK -> {
                drawCircle(
                    color = design.bgAccent.copy(alpha = 0.48f),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.85f, size.height * 0.85f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.13f),
                    topLeft = Offset(size.width * 0.035f, size.height * 0.06f),
                    size = Size(size.width * 0.93f, size.height * 0.88f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
            }
            CardLayoutVariant.SUNSET_BAND -> {
                drawCircle(
                    color = design.bgAccent.copy(alpha = 0.42f),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.80f, size.height * 0.22f)
                )
                drawRect(
                    color = Color(0xFF1D0814).copy(alpha = 0.26f),
                    topLeft = Offset(0f, size.height * 0.71f),
                    size = Size(size.width, size.height * 0.29f)
                )
            }
            CardLayoutVariant.LEDGER_RULE -> {
                drawRoundRect(
                    color = design.accentColor.copy(alpha = 0.75f),
                    topLeft = Offset(18f, 18f),
                    size = Size(size.width - 36f, size.height - 36f),
                    cornerRadius = CornerRadius(22f, 22f),
                    style = Stroke(width = 2.2f)
                )
            }
            CardLayoutVariant.BRUTALIST_GRID -> {
                val step = size.minDimension / 5f
                var gx = step
                while (gx < size.width) {
                    drawLine(Color.Black.copy(alpha = 0.14f), Offset(gx, 0f), Offset(gx, size.height), 1.4f)
                    gx += step
                }
                var gy = step
                while (gy < size.height) {
                    drawLine(Color.Black.copy(alpha = 0.14f), Offset(0f, gy), Offset(size.width, gy), 1.4f)
                    gy += step
                }
            }
            CardLayoutVariant.AURORA_WAVE -> {
                drawCircle(
                    color = design.bgAccent.copy(alpha = 0.34f),
                    radius = size.minDimension * 0.62f,
                    center = Offset(size.width * 0.2f, size.height * 0.14f)
                )
                drawCircle(
                    color = Color(0xFFCB6CE6).copy(alpha = 0.34f),
                    radius = size.minDimension * 0.7f,
                    center = Offset(size.width * 0.85f, size.height * 0.88f)
                )
            }
            CardLayoutVariant.TERMINAL_WINDOW -> Unit
            CardLayoutVariant.KEYNOTE_STRIPE -> {
                val sash = Path().apply {
                    moveTo(size.width * 0.62f, 0f)
                    lineTo(size.width * 0.78f, 0f)
                    lineTo(size.width * 0.56f, size.height)
                    lineTo(size.width * 0.40f, size.height)
                    close()
                }
                drawPath(sash, color = Color.White.copy(alpha = 0.16f))
            }
            CardLayoutVariant.ARCTIC_WATERMARK -> {
                drawCircle(
                    color = design.accentColor.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.58f,
                    center = Offset(size.width * 0.92f, size.height * 0.82f)
                )
                drawRect(
                    color = design.accentColor,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, 8f)
                )
            }
            CardLayoutVariant.ROYAL_FOIL -> {
                drawRect(
                    color = design.accentColor.copy(alpha = 0.22f),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 10f)
                )
                drawRect(
                    color = design.accentColor.copy(alpha = 0.22f),
                    topLeft = Offset(0f, size.height - 10f),
                    size = Size(size.width, 10f)
                )
                drawRoundRect(
                    color = design.accentColor.copy(alpha = 0.7f),
                    topLeft = Offset(16f, 16f),
                    size = Size(size.width - 32f, size.height - 32f),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 2.4f)
                )
            }
            CardLayoutVariant.IMAGE_BACKDROP -> {
                drawRoundRect(
                    color = design.accentColor.copy(alpha = 0.35f),
                    topLeft = Offset(14f, 14f),
                    size = Size(size.width - 28f, size.height - 28f),
                    cornerRadius = CornerRadius(22f, 22f),
                    style = Stroke(width = 1.6f)
                )
            }
            CardLayoutVariant.CARBON_WEAVE -> {
                val cell = 14f
                var row = 0
                var y = 0f
                while (y < size.height) {
                    var x = if (row % 2 == 0) 0f else cell / 2f
                    while (x < size.width) {
                        drawRect(
                            color = Color.White.copy(alpha = 0.055f),
                            topLeft = Offset(x, y),
                            size = Size(cell * 0.55f, cell * 0.55f)
                        )
                        x += cell
                    }
                    row++
                    y += cell
                }
                drawRect(
                    color = design.accentColor.copy(alpha = 0.32f),
                    topLeft = Offset(0f, size.height - 6f),
                    size = Size(size.width, 6f)
                )
            }
        }
    }
    if (design.layout == CardLayoutVariant.ARCTIC_WATERMARK) {
        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = initial,
                color = design.accentColor.copy(alpha = 0.09f),
                fontWeight = FontWeight.Black,
                fontSize = 132.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp)
            )
        }
    }
}

@Composable
fun BusinessCardBack(
    profile: FounderProfile,
    design: CardDesignSpec,
    qrBitmap: Bitmap?,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 10.dp
) {
    val fontFamily = if (design.useMono) FontFamily.Monospace else FontFamily.Default
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = shadowElevation,
        border = BorderStroke(
            width = if (design.layout == CardLayoutVariant.BRUTALIST_GRID) 3.dp else 1.dp,
            color = design.borderColor
        ),
        color = design.bgEnd
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CardArtworkBackdrop(
                design = design,
                initial = profile.company.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(design.qrLight))
                        .border(1.dp, design.borderColor, RoundedCornerShape(16.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Scan to open pitch deck or save contact",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = null,
                            tint = Color(design.qrDark),
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SCAN OR TAP",
                        color = design.accentColor,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp
                    )
                    if (profile.email.isNotBlank()) {
                        CardBackMetaRow(Icons.Rounded.Email, profile.email, design, fontFamily)
                    }
                    if (profile.phone.isNotBlank()) {
                        CardBackMetaRow(Icons.Rounded.Phone, profile.phone, design, fontFamily)
                    }
                    val web = profile.pitchDeckUrl.trim().ifEmpty { profile.websiteUrl.trim() }
                    if (web.isNotBlank()) {
                        CardBackMetaRow(Icons.Rounded.Language, web, design, fontFamily)
                    }
                    if (profile.location.isNotBlank()) {
                        CardBackMetaRow(Icons.Rounded.LocationOn, profile.location, design, fontFamily)
                    }
                    val socials = listOf(profile.linkedinHandle.trim(), profile.xHandle.trim())
                        .filter { it.isNotEmpty() }
                        .joinToString(" · ")
                    if (socials.isNotEmpty()) {
                        Text(
                            text = socials,
                            color = design.secondaryText.copy(alpha = 0.9f),
                            fontFamily = fontFamily,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardBackMetaRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    design: CardDesignSpec,
    fontFamily: FontFamily
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = design.accentColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            color = design.primaryText,
            fontFamily = fontFamily,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CardDesignPickerRow(
    profile: FounderProfile,
    selectedDesignId: String,
    onSelectDesign: (String) -> Unit,
    modifier: Modifier = Modifier,
    customAccentHex: String = "",
    logoBitmap: Bitmap? = null
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(CardDesignCatalog.allDesigns, key = { it.id }) { rawSpec ->
            val spec = remember(rawSpec, customAccentHex) {
                CardAssetHelper.applyCustomAccent(rawSpec, customAccentHex)
            }
            val selected = spec.id == selectedDesignId
            val optionInteraction = remember { MutableInteractionSource() }
            val motion = rememberTactileInteraction(
                interactionSource = optionInteraction,
                hoverScale = 1.045f,
                pressedScale = 0.945f,
                idleElevation = if (selected) 5.dp else 2.dp,
                hoverElevation = 9.dp,
                pressedElevation = 1.dp
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(136.dp)
                    .testTag("card_design_option_${spec.id}")
                    .hoverable(optionInteraction)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = optionInteraction,
                        indication = null
                    ) { onSelectDesign(spec.id) }
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.7f)
                        .graphicsLayer {
                            scaleX = motion.scale
                            scaleY = motion.scale
                        }
                        .then(
                            if (selected) Modifier.border(2.5.dp, ZestPrimary, RoundedCornerShape(15.dp)).padding(2.dp)
                            else Modifier
                        )
                ) {
                    BusinessCardFront(
                        profile = profile,
                        design = spec,
                        miniQr = null,
                        compactPreview = true,
                        logoBitmap = logoBitmap,
                        shadowElevation = motion.elevation,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(ZestPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected design",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = spec.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) ZestPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.styleTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = ZestInk2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
