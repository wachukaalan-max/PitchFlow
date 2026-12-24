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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactPage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.example.data.CardAssetHelper
import com.example.data.CardDesignCatalog
import com.example.data.CardDesignSpec
import com.example.data.CardExportHelper
import com.example.data.CardLayoutVariant
import com.example.data.FounderProfile
import com.example.data.NfcCardHelper
import com.example.data.ProjectFrameStyle
import com.example.data.ShareCardMode
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestPrimary

@Composable
fun DualSlidableCardsPager(
    profile: FounderProfile,
    personalDesign: CardDesignSpec,
    businessDesign: CardDesignSpec,
    frameStyle: ProjectFrameStyle,
    avatarBitmap: Bitmap? = null,
    logoBitmap: Bitmap? = null,
    eventTag: String = "",
    activeProjectName: String = "",
    onActiveCardChanged: (ShareCardMode) -> Unit = {},
    onShareNfc: (ShareCardMode) -> Unit = {},
    onShareQr: (ShareCardMode) -> Unit = {},
    onSharePng: (ShareCardMode) -> Unit = {},
    onShareVCard: (ShareCardMode) -> Unit = {},
    onShareText: (ShareCardMode) -> Unit = {},
    pagerState: PagerState = rememberPagerState(initialPage = 0) { 2 },
    modifier: Modifier = Modifier
) {
    val activeMode = if (pagerState.currentPage == 0) ShareCardMode.PERSONAL else ShareCardMode.BUSINESS
    var showShareGlassPopover by remember { mutableStateOf(false) }
    val pagerScope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        onActiveCardChanged(activeMode)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Card mode pills + floating glass Share hook at very end on the same row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    0 to ("Personal Card" to Icons.Rounded.Person),
                    1 to ("Business Card" to Icons.Rounded.Business)
                ).forEach { (idx, pair) ->
                    val selected = pagerState.currentPage == idx
                    Surface(
                        modifier = Modifier.clickable {
                            pagerScope.launch { pagerState.animateScrollToPage(idx) }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) ZestPrimary.copy(alpha = 0.14f) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ZestPrimary else ZestInk2.copy(alpha = 0.25f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = pair.second,
                                contentDescription = null,
                                tint = if (selected) ZestPrimary else ZestInk2,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = pair.first,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) ZestPrimary else ZestInk2
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { showShareGlassPopover = !showShareGlassPopover },
                    modifier = Modifier.testTag("card_row_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = if (activeMode == ShareCardMode.BUSINESS) "Share Business Card" else "Share Personal Card",
                        tint = if (showShareGlassPopover) ZestPrimary else ZestInk,
                        modifier = Modifier.size(21.dp)
                    )
                }

                if (showShareGlassPopover) {
                    FloatingGlassShareHookPopover(
                        activeMode = activeMode,
                        onDismiss = { showShareGlassPopover = false },
                        onShareNfc = {
                            showShareGlassPopover = false
                            onShareNfc(activeMode)
                        },
                        onShareQr = {
                            showShareGlassPopover = false
                            onShareQr(activeMode)
                        },
                        onSharePng = {
                            showShareGlassPopover = false
                            onSharePng(activeMode)
                        },
                        onShareVCard = {
                            showShareGlassPopover = false
                            onShareVCard(activeMode)
                        },
                        onShareText = {
                            showShareGlassPopover = false
                            onShareText(activeMode)
                        }
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 6.dp),
            pageSpacing = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dual_business_cards_pager")
        ) { page ->
            val mode = if (page == 0) ShareCardMode.PERSONAL else ShareCardMode.BUSINESS
            val design = if (mode == ShareCardMode.PERSONAL) personalDesign else businessDesign
            LuxuryFlippableCard(
                profile = profile,
                design = design,
                cardMode = mode,
                frameStyle = frameStyle,
                avatarBitmap = avatarBitmap,
                logoBitmap = logoBitmap,
                eventTag = eventTag,
                activeProjectName = activeProjectName
            )
        }

        // Smooth pager dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (selected) 24.dp else 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) ZestPrimary else ZestInk2.copy(alpha = 0.28f))
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Swipe to switch · Tap card to flip",
                style = MaterialTheme.typography.labelSmall,
                color = ZestInk2
            )
        }
    }
}

@Composable
fun LuxuryFlippableCard(
    profile: FounderProfile,
    design: CardDesignSpec,
    cardMode: ShareCardMode,
    frameStyle: ProjectFrameStyle = ProjectFrameStyle.TECH_CYBER,
    avatarBitmap: Bitmap? = null,
    logoBitmap: Bitmap? = null,
    eventTag: String = "",
    activeProjectName: String = "",
    modifier: Modifier = Modifier
) {
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessLow
        ),
        label = "luxury_card_flip"
    )
    val density = LocalDensity.current.density
    val interactionSource = remember { MutableInteractionSource() }

    val qrPayload = remember(profile, cardMode) {
        val url = if (cardMode == ShareCardMode.BUSINESS) {
            profile.websiteUrl.trim().ifEmpty { profile.pitchDeckUrl.trim() }
        } else {
            profile.pitchDeckUrl.trim().ifEmpty { profile.websiteUrl.trim() }
        }
        if (url.isNotEmpty()) CardExportHelper.normalizeUrl(url)
        else NfcCardHelper.buildCardVCard(profile, cardMode)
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.68f)
            .testTag(if (cardMode == ShareCardMode.PERSONAL) "personal_card_surface" else "business_card_surface")
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { flipped = !flipped }
    ) {
        if (rotation <= 90f) {
            LuxuryCardFront(
                profile = profile,
                design = design,
                cardMode = cardMode,
                frameStyle = frameStyle,
                avatarBitmap = avatarBitmap,
                logoBitmap = logoBitmap,
                eventTag = eventTag,
                activeProjectName = activeProjectName,
                miniQr = if (profile.showQrOnCard) qrBitmap else null,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LuxuryCardBack(
                profile = profile,
                design = design,
                cardMode = cardMode,
                qrBitmap = qrBitmap,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
            )
        }
    }
}

@Composable
private fun LuxuryCardFront(
    profile: FounderProfile,
    design: CardDesignSpec,
    cardMode: ShareCardMode,
    frameStyle: ProjectFrameStyle,
    avatarBitmap: Bitmap?,
    logoBitmap: Bitmap?,
    eventTag: String,
    activeProjectName: String,
    miniQr: Bitmap?,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)
    val fontFamily = if (design.useMono) FontFamily.Monospace else FontFamily.Default
    val isBusiness = cardMode == ShareCardMode.BUSINESS

    val headline = if (isBusiness) {
        profile.company.trim().ifEmpty { "Your Venture" }
    } else {
        profile.fullName.trim().ifEmpty { "Your Name" }
    }
    val subline = if (isBusiness) {
        profile.companyTagline.trim().ifEmpty { activeProjectName.ifBlank { "Venture & Innovation" } }
    } else {
        listOf(profile.title.trim().ifEmpty { "Founder & CEO" }, profile.company.trim())
            .filter { it.isNotEmpty() }.joinToString(" · ")
    }
    val badgeLabel = if (isBusiness) {
        eventTag.ifBlank { "COMPANY CARD" }
    } else {
        eventTag.ifBlank { "FOUNDER" }
    }
    val imageBitmap = if (isBusiness) logoBitmap else avatarBitmap
    val fallbackInitial = headline.firstOrNull()?.uppercaseChar()?.toString() ?: "P"

    Surface(
        modifier = modifier,
        shape = shape,
        shadowElevation = 12.dp,
        border = BorderStroke(1.2.dp, design.borderColor),
        color = design.bgStart
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LuxuryCardSurfaceBackdrop(design = design)

            // Scrim gradient on the left so typography stays razor-sharp over photography/glass
            if (design.bgDrawableRes != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to design.bgStart.copy(alpha = if (design.isDark) 0.72f else 0.78f),
                                0.58f to design.bgStart.copy(alpha = if (design.isDark) 0.35f else 0.45f),
                                1f to Color.Transparent
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top row: badge + NFC icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = design.badgeBg,
                        border = BorderStroke(0.8.dp, design.accentColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = badgeLabel.uppercase(),
                            color = design.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = fontFamily,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (profile.nfcChipEnabled) {
                            Surface(
                                shape = CircleShape,
                                color = design.badgeBg,
                                border = BorderStroke(0.8.dp, design.accentColor.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Nfc,
                                    contentDescription = "NFC Active",
                                    tint = design.accentColor,
                                    modifier = Modifier
                                        .padding(5.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Center hero row: Large borderless rounded-square image beside the name
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProjectThemedAvatarFrame(
                        bitmap = imageBitmap,
                        initial = fallbackInitial,
                        frameStyle = frameStyle,
                        accentColor = design.accentColor,
                        isDark = design.isDark,
                        size = 86.dp,
                        isRoundedLogo = isBusiness
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = headline,
                            color = design.primaryText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 21.sp,
                                lineHeight = 24.sp
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subline,
                            color = design.secondaryText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val taglineToShow = if (isBusiness) {
                            profile.companyMission.ifBlank { profile.tagline }
                        } else {
                            profile.tagline
                        }
                        if (taglineToShow.isNotBlank()) {
                            Text(
                                text = taglineToShow,
                                color = design.accentColor,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Bottom row: key contact + optional mini QR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val contactLine = if (isBusiness) {
                            profile.websiteUrl.ifBlank { profile.email }
                        } else {
                            profile.email.ifBlank { profile.websiteUrl }
                        }
                        if (contactLine.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBusiness) Icons.Rounded.Language else Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = design.accentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = contactLine,
                                    color = design.primaryText.copy(alpha = 0.92f),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        val secondaryContact = listOfNotNull(
                            profile.phone.takeIf { it.isNotBlank() },
                            profile.location.takeIf { it.isNotBlank() }
                        ).joinToString("  ·  ")
                        if (secondaryContact.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (profile.phone.isNotBlank()) Icons.Rounded.Phone else Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = design.secondaryText,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = secondaryContact,
                                    color = design.secondaryText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (miniQr != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(design.qrLight),
                            border = BorderStroke(1.dp, design.accentColor.copy(alpha = 0.6f))
                        ) {
                            Image(
                                bitmap = miniQr.asImageBitmap(),
                                contentDescription = "Mini QR code",
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(40.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LuxuryCardBack(
    profile: FounderProfile,
    design: CardDesignSpec,
    cardMode: ShareCardMode,
    qrBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val isBusiness = cardMode == ShareCardMode.BUSINESS
    val shape = RoundedCornerShape(26.dp)
    val fontFamily = if (design.useMono) FontFamily.Monospace else FontFamily.Default

    Surface(
        modifier = modifier,
        shape = shape,
        shadowElevation = 12.dp,
        border = BorderStroke(1.2.dp, design.borderColor),
        color = design.bgEnd
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LuxuryCardSurfaceBackdrop(design = design)
            // Stronger scrim for maximum readability of QR + bio/mission + links
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(design.bgStart.copy(alpha = if (design.isDark) 0.78f else 0.86f))
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left column: QR Code + NFC hint
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(design.qrLight),
                        border = BorderStroke(1.5.dp, design.accentColor)
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Card QR code",
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(96.dp)
                            )
                        } else {
                            Box(modifier = Modifier.size(112.dp))
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Nfc,
                            contentDescription = null,
                            tint = design.accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (profile.nfcChipEnabled) "NFC & QR Ready" else "Scan QR",
                            color = design.accentColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                // Right column: Bio/Mission + Key Links
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isBusiness) "MISSION & DECK" else "FOUNDER BIO & LINKS",
                            color = design.accentColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = fontFamily,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        val bodyCopy = if (isBusiness) {
                            profile.companyMission.ifBlank { profile.tagline.ifBlank { "Building high-impact venture software for the next decade." } }
                        } else {
                            profile.founderBio.ifBlank { profile.goals.ifBlank { profile.tagline.ifBlank { "Solo founder raising capital with conviction." } } }
                        }
                        Text(
                            text = bodyCopy,
                            color = design.primaryText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = fontFamily,
                                lineHeight = 16.sp
                            ),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (profile.pitchDeckUrl.isNotBlank()) {
                            BackLinkRow(Icons.Rounded.Slideshow, profile.pitchDeckUrl, design, fontFamily)
                        }
                        if (profile.websiteUrl.isNotBlank()) {
                            BackLinkRow(Icons.Rounded.Link, profile.websiteUrl, design, fontFamily)
                        }
                        if (profile.linkedinHandle.isNotBlank()) {
                            BackLinkRow(Icons.Rounded.AlternateEmail, "in/${profile.linkedinHandle.trim().removePrefix("@")}", design, fontFamily)
                        }
                        if (profile.xHandle.isNotBlank()) {
                            BackLinkRow(Icons.Rounded.AlternateEmail, profile.xHandle.trim(), design, fontFamily)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackLinkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    design: CardDesignSpec,
    fontFamily: FontFamily
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = design.accentColor, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            color = design.secondaryText,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily, fontSize = 10.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FloatingGlassShareHookPopover(
    activeMode: ShareCardMode,
    onDismiss: () -> Unit,
    onShareNfc: () -> Unit,
    onShareQr: () -> Unit,
    onSharePng: () -> Unit,
    onShareVCard: () -> Unit,
    onShareText: () -> Unit
) {
    val cardTitle = if (activeMode == ShareCardMode.BUSINESS) "Share Business Card" else "Share Personal Card"
    val density = LocalDensity.current
    val yOffsetPx = with(density) { 44.dp.roundToPx() }
    val xOffsetPx = with(density) { (-6).dp.roundToPx() }
    val glassBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f)
    val glassBorder = Color.White.copy(alpha = 0.28f)
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val popScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.82f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "share_glass_scale"
    )
    val popAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
        label = "share_glass_alpha"
    )

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(xOffsetPx, yOffsetPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .width(240.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.9f, 0f)
                    scaleX = popScale
                    scaleY = popScale
                    alpha = popAlpha
                }
        ) {
            // Curved liquid glass hook / tail pointing straight up into the Share icon
            Canvas(
                modifier = Modifier
                    .padding(end = 18.dp)
                    .size(width = 22.dp, height = 10.dp)
            ) {
                val path = Path().apply {
                    moveTo(0f, size.height)
                    quadraticTo(size.width * 0.42f, size.height * 0.35f, size.width / 2f, 0f)
                    quadraticTo(size.width * 0.58f, size.height * 0.35f, size.width, size.height)
                    close()
                }
                drawPath(path = path, color = glassBg)
                drawLine(
                    color = glassBorder,
                    start = Offset(0f, size.height),
                    end = Offset(size.width / 2f, 0f),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = glassBorder,
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        tint = MaterialTheme.colorScheme.surface,
                        accent = ZestPrimary,
                        alpha = 0.20f,
                        borderWidth = 1.dp,
                        strongRim = true,
                        animateSheen = true,
                        sheenAlpha = 0.14f,
                        elevation = 20.dp
                    )
                    .padding(vertical = 8.dp, horizontal = 8.dp)
                    .testTag("floating_glass_share_popover"),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = cardTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ZestPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
                GlassShareActionRow(
                    label = "NFC Tap",
                    icon = Icons.Outlined.Nfc,
                    testTag = "glass_share_nfc_btn",
                    onClick = onShareNfc
                )
                GlassShareActionRow(
                    label = "QR Code",
                    icon = Icons.Outlined.QrCode2,
                    testTag = "glass_share_qr_btn",
                    onClick = onShareQr
                )
                GlassShareActionRow(
                    label = "HD PNG",
                    icon = Icons.Outlined.Image,
                    testTag = "glass_share_png_btn",
                    onClick = onSharePng
                )
                GlassShareActionRow(
                    label = "vCard (.vcf)",
                    icon = Icons.Outlined.ContactPage,
                    testTag = "glass_share_vcard_btn",
                    onClick = onShareVCard
                )
                GlassShareActionRow(
                    label = "Share Sheet",
                    icon = Icons.Rounded.Share,
                    testTag = "glass_share_text_btn",
                    onClick = onShareText
                )
            }
        }
    }
}

@Composable
private fun GlassShareActionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ZestInk,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = ZestInk
            )
        }
    }
}

@Composable
private fun ProjectThemedAvatarFrame(
    bitmap: Bitmap?,
    initial: String,
    frameStyle: ProjectFrameStyle,
    accentColor: Color,
    isDark: Boolean,
    size: Dp,
    isRoundedLogo: Boolean
) {
    // Borderless, large, very rounded square (squircle) matching user spec
    val squircleShape = RoundedCornerShape(percent = 30)

    Box(
        modifier = Modifier
            .size(size)
            .clip(squircleShape)
            .background(
                if (bitmap != null) Color.Transparent
                else if (isDark) Color(0xFF1A202C) else Color(0xFFECEFF4)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = if (isRoundedLogo) "Company logo" else "Founder photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
        }
    }
}

@Composable
private fun LuxuryCardSurfaceBackdrop(design: CardDesignSpec) {
    val drawableRes = design.bgDrawableRes
    if (drawableRes != null) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
        AsyncImage(
            model = drawableRes,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(design.bgStart, design.bgEnd),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )
            if (design.layout == CardLayoutVariant.CARBON_WEAVE) {
                val step = 10.dp.toPx()
                val cols = (size.width / step).toInt() + 1
                val rows = (size.height / step).toInt() + 1
                for (r in 0..rows) {
                    for (c in 0..cols) {
                        val shade = if ((r + c) % 2 == 0) 0.09f else 0.03f
                        drawRect(
                            color = Color.White.copy(alpha = shade),
                            topLeft = Offset(c * step, r * step),
                            size = androidx.compose.ui.geometry.Size(step * 0.85f, step * 0.45f)
                        )
                    }
                }
                // Subtle diagonal metallic sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, design.bgAccent.copy(alpha = 0.14f), Color.Transparent),
                        start = Offset(size.width * 0.2f, 0f),
                        end = Offset(size.width * 0.9f, size.height)
                    )
                )
            } else {
                drawCircle(
                    color = design.bgAccent.copy(alpha = 0.16f),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.88f, size.height * 0.18f)
                )
                drawCircle(
                    color = design.accentColor.copy(alpha = 0.1f),
                    radius = size.minDimension * 0.45f,
                    center = Offset(size.width * 0.12f, size.height * 0.9f)
                )
            }
        }
    }
}

@Composable
fun LuxuryCardThemePickerRow(
    selectedDesignId: String,
    onSelectDesign: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
    ) {
        items(CardDesignCatalog.allDesigns, key = { it.id }) { spec ->
            val selected = spec.id == selectedDesignId
            Surface(
                onClick = { onSelectDesign(spec.id) },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) ZestPrimary else spec.borderColor.copy(alpha = 0.5f)
                ),
                shadowElevation = if (selected) 6.dp else 1.dp,
                modifier = Modifier
                    .width(126.dp)
                    .testTag("card_theme_${spec.id}")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        LuxuryCardSurfaceBackdrop(design = spec)
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(ZestPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = spec.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ZestInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = spec.styleTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = ZestInk2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
