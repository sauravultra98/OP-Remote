package com.opremote.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opremote.tv.ui.theme.OpColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VolumeSliderCard(
    volumePercent: Float,
    isMuted: Boolean,
    volumeLayout: String = "horizontal",
    modifier: Modifier = Modifier,
    onVolumeStep: (delta: Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit
) {
    val safeVolume = volumePercent.coerceIn(1f, 100f)
    val accent = if (OpColors.IsGlass) OpColors.CrimsonAccent else OpColors.VibrantPurple

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = OpColors.InnerSurface,
        border = BorderStroke(1.dp, OpColors.SoftBorder),
        modifier = modifier
    ) {
        when (volumeLayout) {
            "vertical" -> VerticalVolumeContent(
                safeVolume = safeVolume,
                isMuted = isMuted,
                accent = accent,
                onVolumeStep = onVolumeStep,
                onVolumeChange = onVolumeChange,
                onVolumeChangeFinished = onVolumeChangeFinished
            )
            "circle" -> CircleVolumeContent(
                safeVolume = safeVolume,
                isMuted = isMuted,
                accent = accent,
                onVolumeStep = onVolumeStep,
                onVolumeChange = onVolumeChange,
                onVolumeChangeFinished = onVolumeChangeFinished
            )
            else -> HorizontalVolumeContent(
                safeVolume = safeVolume,
                isMuted = isMuted,
                accent = accent,
                onVolumeStep = onVolumeStep,
                onVolumeChange = onVolumeChange,
                onVolumeChangeFinished = onVolumeChangeFinished
            )
        }
    }
}

@Composable
private fun HorizontalVolumeContent(
    safeVolume: Float,
    isMuted: Boolean,
    accent: Color,
    onVolumeStep: (delta: Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isMuted) "VOLUME • MUTED" else "VOLUME",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isMuted) OpColors.CoralRed else OpColors.DeepInk
            )
            Text(
                text = "${safeVolume.roundToInt()} / 100",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onVolumeChange((1f + frac * 99f).coerceIn(1f, 100f))
                        onVolumeChangeFinished()
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { onVolumeChangeFinished() },
                        onDragCancel = { onVolumeChangeFinished() },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onVolumeChange((1f + frac * 99f).coerceIn(1f, 100f))
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val fraction = ((safeVolume - 1f) / 99f).coerceIn(0f, 1f)
            val density = LocalDensity.current
            val trackWidthPx = with(density) { maxWidth.toPx() }
            val thumbSizePx = with(density) { 22.dp.toPx() }
            val thumbOffsetX = ((trackWidthPx - thumbSizePx) * fraction).roundToInt()
            val fillWidthDp = with(density) { (thumbOffsetX + thumbSizePx / 2f).toDp() }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(OpColors.SoftBorder.copy(alpha = 0.55f))
                    .border(1.dp, OpColors.SoftBorder, RoundedCornerShape(50))
            ) {
                Box(
                    modifier = Modifier
                        .width(fillWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(accent.copy(alpha = 0.78f), accent)
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetX, 0) }
                    .size(22.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, accent, CircleShape)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepCircleButton(icon = Icons.Rounded.Remove, desc = "Volume down") { onVolumeStep(-1) }
            Text(
                text = if (isMuted) "Muted" else "Drag to adjust",
                fontSize = 11.sp,
                color = OpColors.MutedSlate
            )
            StepCircleButton(icon = Icons.Rounded.Add, desc = "Volume up") { onVolumeStep(1) }
        }
    }
}

@Composable
private fun VerticalVolumeContent(
    safeVolume: Float,
    isMuted: Boolean,
    accent: Color,
    onVolumeStep: (delta: Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = if (isMuted) "VOLUME • MUTED" else "VOLUME",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isMuted) OpColors.CoralRed else OpColors.DeepInk
            )
            Text(
                text = "${safeVolume.roundToInt()} / 100",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = if (isMuted) "Muted" else "Swipe bar up / down",
                fontSize = 11.sp,
                color = OpColors.MutedSlate
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StepCircleButton(icon = Icons.Rounded.Remove, desc = "Volume down") { onVolumeStep(-1) }
                StepCircleButton(icon = Icons.Rounded.Add, desc = "Volume up") { onVolumeStep(1) }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onVolumeChange((1f + frac * 99f).coerceIn(1f, 100f))
                        onVolumeChangeFinished()
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { onVolumeChangeFinished() },
                        onDragCancel = { onVolumeChangeFinished() },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val frac = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            onVolumeChange((1f + frac * 99f).coerceIn(1f, 100f))
                        }
                    )
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            val fraction = ((safeVolume - 1f) / 99f).coerceIn(0f, 1f)
            val density = LocalDensity.current
            val trackHeightPx = with(density) { maxHeight.toPx() }
            val thumbSizePx = with(density) { 22.dp.toPx() }
            val thumbOffsetY = -((trackHeightPx - thumbSizePx) * fraction).roundToInt()
            val fillHeightDp = with(density) { ((-thumbOffsetY) + thumbSizePx / 2f).toDp() }

            Box(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(OpColors.SoftBorder.copy(alpha = 0.55f))
                    .border(1.dp, OpColors.SoftBorder, RoundedCornerShape(50)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(fillHeightDp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(accent, accent.copy(alpha = 0.78f))
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(0, thumbOffsetY) }
                    .size(22.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, accent, CircleShape)
            )
        }
    }
}

@Composable
private fun CircleVolumeContent(
    safeVolume: Float,
    isMuted: Boolean,
    accent: Color,
    onVolumeStep: (delta: Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = if (isMuted) "VOLUME • MUTED" else "VOLUME",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isMuted) OpColors.CoralRed else OpColors.DeepInk
            )
            Text(
                text = if (isMuted) "Muted" else "Drag ring to adjust",
                fontSize = 11.sp,
                color = OpColors.MutedSlate
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StepCircleButton(icon = Icons.Rounded.Remove, desc = "Volume down") { onVolumeStep(-1) }
                StepCircleButton(icon = Icons.Rounded.Add, desc = "Volume up") { onVolumeStep(1) }
            }
        }

        val trackColor = OpColors.SoftBorder.copy(alpha = 0.55f)
        Box(
            modifier = Modifier
                .size(116.dp)
                .pointerInput(Unit) {
                    fun angleToVolume(pos: Offset): Float {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        var deg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
                        deg = (deg - 135f + 360f) % 360f
                        val frac = (deg / 270f).coerceIn(0f, 1f)
                        return (1f + frac * 99f).coerceIn(1f, 100f)
                    }
                    detectTapGestures { offset ->
                        onVolumeChange(angleToVolume(offset))
                        onVolumeChangeFinished()
                    }
                }
                .pointerInput(Unit) {
                    fun angleToVolume(pos: Offset): Float {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        var deg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
                        deg = (deg - 135f + 360f) % 360f
                        val frac = (deg / 270f).coerceIn(0f, 1f)
                        return (1f + frac * 99f).coerceIn(1f, 100f)
                    }
                    detectDragGestures(
                        onDragEnd = { onVolumeChangeFinished() },
                        onDragCancel = { onVolumeChangeFinished() },
                        onDrag = { change, _ ->
                            change.consume()
                            onVolumeChange(angleToVolume(change.position))
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val fraction = ((safeVolume - 1f) / 99f).coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val strokeWidth = 12.dp.toPx()
                val arcSize = Size(size.width, size.height)
                drawArc(
                    color = trackColor,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset.Zero,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = 135f,
                    sweepAngle = 270f * fraction,
                    useCenter = false,
                    topLeft = Offset.Zero,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                val angleRad = Math.toRadians((135f + 270f * fraction).toDouble())
                val radius = size.width / 2f
                val thumbX = (size.width / 2f + radius * cos(angleRad)).toFloat()
                val thumbY = (size.height / 2f + radius * sin(angleRad)).toFloat()
                drawCircle(color = Color.White, radius = 9.dp.toPx(), center = Offset(thumbX, thumbY))
                drawCircle(color = accent, radius = 9.dp.toPx(), center = Offset(thumbX, thumbY), style = Stroke(width = 2.dp.toPx()))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${safeVolume.roundToInt()}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = "/ 100",
                    fontSize = 10.sp,
                    color = OpColors.MutedSlate
                )
            }
        }
    }
}

@Composable
private fun StepCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = OpColors.CardWhite,
        border = BorderStroke(1.dp, OpColors.SoftBorder),
        shadowElevation = 0.dp,
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = desc,
                tint = OpColors.DeepInk,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}