package com.opremote.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VolumeRingCard(
    volumePercent: Int,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
    onVolumeStep: (delta: Int) -> Unit
) {
    var dragVolume by remember(volumePercent) { mutableFloatStateOf(volumePercent.toFloat()) }
    var lastEmittedStep by remember(volumePercent) { mutableIntStateOf(volumePercent / 4) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = OpColors.InnerSurface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Rotary Volume Ring
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .pointerInput(isMuted) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val mapped = angleToPercent(angleFromCenter(center, offset))
                                if (mapped != null) {
                                    val newStep = (mapped / 4f).roundToInt()
                                    if (newStep != lastEmittedStep) {
                                        val delta = newStep - lastEmittedStep
                                        lastEmittedStep = newStep
                                        dragVolume = mapped
                                        onVolumeStep(delta)
                                    }
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val mapped = angleToPercent(angleFromCenter(center, change.position))
                                if (mapped != null) {
                                    dragVolume = mapped
                                    val newStep = (mapped / 4f).roundToInt()
                                    if (newStep != lastEmittedStep) {
                                        val delta = newStep - lastEmittedStep
                                        lastEmittedStep = newStep
                                        onVolumeStep(delta)
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val displayPercent = dragVolume.roundToInt().coerceIn(0, 100)
                val sweepAngle = (displayPercent / 100f) * 270f

                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val strokeWidth = 10.dp.toPx()
                    val arcSize = Size(size.width, size.height)

                    drawArc(
                        color = Color(0xFFE0E7F2),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val activeBrush = if (isMuted) {
                        Brush.sweepGradient(listOf(OpColors.CoralRed, OpColors.CoralRed))
                    } else {
                        Brush.linearGradient(listOf(OpColors.BrightGreen, OpColors.VibrantPurple))
                    }

                    if (sweepAngle > 0f) {
                        drawArc(
                            brush = activeBrush,
                            startAngle = 135f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    val thumbAngleRad = ((135f + sweepAngle) * PI / 180.0)
                    val radius = size.width / 2f
                    val thumbCenter = Offset(
                        x = center.x + (radius * cos(thumbAngleRad)).toFloat(),
                        y = center.y + (radius * sin(thumbAngleRad)).toFloat()
                    )
                    drawCircle(color = Color.White, radius = 7.dp.toPx(), center = thumbCenter)
                    drawCircle(
                        color = if (isMuted) OpColors.CoralRed else OpColors.VibrantPurple,
                        radius = 4.dp.toPx(),
                        center = thumbCenter
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isMuted) "MUTE" else "$displayPercent%",
                        fontSize = if (isMuted) 13.sp else 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMuted) OpColors.CoralRed else OpColors.DeepInk
                    )
                    Text(
                        text = "VOLUME",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OpColors.MutedSlate
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Right: Volume Slider + Quick - / + Buttons
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Slider(
                    value = dragVolume,
                    onValueChange = { newValue ->
                        dragVolume = newValue
                        val newStep = (newValue / 4f).roundToInt()
                        if (newStep != lastEmittedStep) {
                            val delta = newStep - lastEmittedStep
                            lastEmittedStep = newStep
                            onVolumeStep(delta)
                        }
                    },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = if (isMuted) OpColors.CoralRed else OpColors.VibrantPurple,
                        activeTrackColor = if (isMuted) OpColors.CoralRed else OpColors.BrightGreen,
                        inactiveTrackColor = Color(0xFFE0E7F2)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onVolumeStep(-1) },
                        shape = CircleShape,
                        color = OpColors.CardWhite,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Volume Down",
                                tint = OpColors.DeepInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = "Slide or Tap",
                        fontSize = 11.sp,
                        color = OpColors.MutedSlate
                    )

                    Surface(
                        onClick = { onVolumeStep(1) },
                        shape = CircleShape,
                        color = OpColors.CardWhite,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Volume Up",
                                tint = OpColors.DeepInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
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

private fun angleToPercent(deg: Float): Float? {
    val adjusted = when {
        deg >= 135f -> deg - 135f
        deg <= 45f -> deg + 225f
        else -> return null
    }
    return ((adjusted / 270f) * 100f).coerceIn(0f, 100f)
}
