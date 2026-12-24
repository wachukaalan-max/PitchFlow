package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ImageTransformSpec
import com.example.ui.theme.ZestInk
import com.example.ui.theme.ZestInk2
import com.example.ui.theme.ZestLine
import com.example.ui.theme.ZestPrimary
import com.example.ui.theme.ZestPrimarySoft
import com.example.ui.theme.ZestSurface
import com.example.ui.theme.ZestSurface2
import kotlin.math.roundToInt

/**
 * Interactive image crop & transform modal supporting PNG, JPEG, JPG, WEBP, and HEIC images.
 * Mirrors the exact borderless very-rounded-square (squircle) card image silhouette and applies
 * identical Matrix math when saving to HD PNG.
 */
@Composable
fun ImageCropEditorDialog(
    title: String,
    sourceBitmap: Bitmap,
    saving: Boolean = false,
    onApply: (ImageTransformSpec) -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var offsetXFraction by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var offsetYFraction by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var rotation90Steps by remember(sourceBitmap) { mutableIntStateOf(0) }
    var fineAngleDeg by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var flipH by remember(sourceBitmap) { mutableStateOf(false) }
    var flipV by remember(sourceBitmap) { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }

    val totalRotation = ((rotation90Steps % 4) * 90f) + fineAngleDeg
    val squircleShape = RoundedCornerShape(percent = 30)

    fun resetAll() {
        scale = 1f
        offsetXFraction = 0f
        offsetYFraction = 0f
        rotation90Steps = 0
        fineAngleDeg = 0f
        flipH = false
        flipV = false
    }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ZestSurface,
            border = BorderStroke(1.dp, ZestLine),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .testTag("image_crop_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ZestInk
                        )
                        Text(
                            text = "Drag to position · Pinch or slide to adjust",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZestInk2
                        )
                    }
                    IconButton(
                        onClick = { if (!saving) onDismiss() },
                        modifier = Modifier.testTag("crop_editor_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close editor", tint = ZestInk2)
                    }
                }

                // Live borderless rounded-square preview matching the card slot pixel-for-pixel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(squircleShape)
                        .background(ZestSurface2)
                        .pointerInput(sourceBitmap) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                                scale = nextScale
                                val side = size.width.toFloat().coerceAtLeast(1f)
                                offsetXFraction = (offsetXFraction + pan.x / side).coerceIn(-0.85f, 0.85f)
                                offsetYFraction = (offsetYFraction + pan.y / side).coerceIn(-0.85f, 0.85f)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val outSize = size.minDimension
                        val baseCoverScale = maxOf(
                            outSize / sourceBitmap.width.toFloat().coerceAtLeast(1f),
                            outSize / sourceBitmap.height.toFloat().coerceAtLeast(1f)
                        )
                        val matrix = android.graphics.Matrix().apply {
                            postTranslate(-sourceBitmap.width / 2f, -sourceBitmap.height / 2f)
                            val fx = if (flipH) -1f else 1f
                            val fy = if (flipV) -1f else 1f
                            postScale(fx * baseCoverScale * scale, fy * baseCoverScale * scale)
                            postRotate(totalRotation)
                            postTranslate(
                                size.width / 2f + offsetXFraction * outSize,
                                size.height / 2f + offsetYFraction * outSize
                            )
                        }
                        val paint = android.graphics.Paint(
                            android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
                        )
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawBitmap(sourceBitmap, matrix, paint)
                        }

                        if (showGrid) {
                            val gridColor = Color.White.copy(alpha = 0.28f)
                            val thirdW = size.width / 3f
                            val thirdH = size.height / 3f
                            drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), 1.dp.toPx())
                            drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), 1.dp.toPx())
                            drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), 1.dp.toPx())
                            drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), 1.dp.toPx())
                        }
                    }
                }

                // Quick orientation, flip & auto-crop toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CropToolChip(
                        label = "Auto Crop",
                        icon = Icons.Rounded.Crop,
                        selected = offsetXFraction == 0f && offsetYFraction == 0f && scale == 1f,
                        onClick = {
                            scale = 1f
                            offsetXFraction = 0f
                            offsetYFraction = 0f
                        },
                        testTag = "crop_auto_btn"
                    )
                    CropToolChip(
                        label = "-90°",
                        icon = Icons.AutoMirrored.Rounded.RotateLeft,
                        selected = false,
                        onClick = { rotation90Steps = (rotation90Steps + 3) % 4 },
                        testTag = "crop_rotate_left_btn"
                    )
                    CropToolChip(
                        label = "+90°",
                        icon = Icons.AutoMirrored.Rounded.RotateRight,
                        selected = false,
                        onClick = { rotation90Steps = (rotation90Steps + 1) % 4 },
                        testTag = "crop_rotate_right_btn"
                    )
                    CropToolChip(
                        label = "Flip H",
                        icon = Icons.Rounded.Flip,
                        selected = flipH,
                        onClick = { flipH = !flipH },
                        testTag = "crop_flip_h_btn"
                    )
                    CropToolChip(
                        label = "Flip V",
                        icon = Icons.Rounded.Flip,
                        selected = flipV,
                        onClick = { flipV = !flipV },
                        testTag = "crop_flip_v_btn"
                    )
                    CropToolChip(
                        label = "Reset",
                        icon = Icons.Rounded.RestartAlt,
                        selected = false,
                        onClick = { resetAll() },
                        testTag = "crop_reset_btn"
                    )
                }

                // Zoom & Fine Angle sliders
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Zoom", style = MaterialTheme.typography.labelSmall, color = ZestInk2)
                        Text("${((scale * 100f).roundToInt())}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ZestPrimary)
                    }
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 1f..3.5f,
                        modifier = Modifier.testTag("crop_zoom_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Angle", style = MaterialTheme.typography.labelSmall, color = ZestInk2)
                        Text("${fineAngleDeg.roundToInt()}°", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ZestPrimary)
                    }
                    Slider(
                        value = fineAngleDeg,
                        onValueChange = {
                            fineAngleDeg = if (kotlin.math.abs(it) < 1.5f) 0f else it
                        },
                        valueRange = -45f..45f,
                        modifier = Modifier.testTag("crop_angle_slider")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = { showGrid = !showGrid },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (showGrid) "Hide Grid" else "Show Grid")
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onApply(
                                ImageTransformSpec(
                                    scale = scale,
                                    offsetXFraction = offsetXFraction,
                                    offsetYFraction = offsetYFraction,
                                    rotation90Steps = rotation90Steps,
                                    fineAngleDeg = fineAngleDeg,
                                    flipHorizontal = flipH,
                                    flipVertical = flipV
                                )
                            )
                        },
                        enabled = !saving,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("crop_apply_btn")
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (saving) "Saving…" else "Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun CropToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) ZestPrimarySoft else ZestSurface2,
        border = BorderStroke(1.dp, if (selected) ZestPrimary else ZestLine),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) ZestPrimary else ZestInk,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) ZestPrimary else ZestInk
            )
        }
    }
}
