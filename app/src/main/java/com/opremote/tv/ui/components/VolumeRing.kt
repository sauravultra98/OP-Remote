package com.opremote.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opremote.tv.ui.theme.OpColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VolumeRingCard(
    isMuted: Boolean,
    modifier: Modifier = Modifier,
    onVolumeStep: (delta: Int) -> Unit
) {
    var dialAngle by remember { mutableFloatStateOf(180f) }
    var lastAngle by remember { mutableFloatStateOf(180f) }
    var accumulatedDelta by remember { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = OpColors.InnerSurface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Volume Down (-)
            Surface(
                onClick = { onVolumeStep(-1) },
                shape = CircleShape,
                color = OpColors.CardWhite,
                shadowElevation = 3.dp,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Volume Down",
                        tint = OpColors.DeepInk,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Center: Tactile Rotary Volume Ring (relative steps, no fake %)
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .pointerInput(isMuted) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                lastAngle = angleFromCenter(center, offset)
                                accumulatedDelta = 0f
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val current = angleFromCenter(center, change.position)
                                var diff = current - lastAngle
                                if (diff > 180f) diff -= 360f
                                if (diff < -180f) diff += 360f
                                lastAngle = current

                                dialAngle = (dialAngle + diff + 360f) % 360f
                                accumulatedDelta += diff

                                val stepThreshold = 24f
                                if (accumulatedDelta >= stepThreshold) {
                                    accumulatedDelta -= stepThreshold
                                    onVolumeStep(1)
                                } else if (accumulatedDelta <= -stepThreshold) {
                                    accumulatedDelta += stepThreshold
                                    onVolumeStep(-1)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    val strokeWidth = 10.dp.toPx()
                    val arcSize = Size(size.width, size.height)

                    drawArc(
                        color = Color(0xFFE0E7F2),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val activeBrush = if (isMuted) {
                        Brush.sweepGradient(listOf(OpColors.CoralRed, OpColors.CoralRed))
                    } else {
                        Brush.sweepGradient(listOf(OpColors.BrightGreen, OpColors.VibrantPurple, OpColors.BrightGreen))
                    }

                    drawArc(
                        brush = activeBrush,
                        startAngle = dialAngle - 60f,
                        sweepAngle = 120f,
                        useCenter = false,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val thumbRad = (dialAngle * PI / 180.0)
                    val radius = size.width / 2f
                    val thumbCenter = Offset(
                        x = center.x + (radius * cos(thumbRad)).toFloat(),
                        y = center.y + (radius * sin(thumbRad)).toFloat()
                    )
                    drawCircle(color = Color.White, radius = 7.dp.toPx(), center = thumbCenter)
                    drawCircle(
                        color = if (isMuted) OpColors.CoralRed else OpColors.VibrantPurple,
                        radius = 4.dp.toPx(),
                        center = thumbCenter
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (isMuted) OpColors.CoralRed else OpColors.VibrantPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isMuted) "MUTED" else "VOL",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMuted) OpColors.CoralRed else OpColors.DeepInk
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Volume Up (+)
            Surface(
                onClick = { onVolumeStep(1) },
                shape = CircleShape,
                color = OpColors.CardWhite,
                shadowElevation = 3.dp,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Volume Up",
                        tint = OpColors.DeepInk,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private fun angleFromCenter(center: Offset, point: Offset): Float {
    val dx = point.x - center.x
    val dy = point.y - center.y
    var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
    if (deg < 0f) deg += 360f
    return deg
}
