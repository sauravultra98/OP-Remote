package com.opremote.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opremote.tv.ui.theme.OpColors
import kotlin.math.roundToInt

@Composable
fun VolumeSliderCard(
    volumePercent: Float,
    isMuted: Boolean,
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

            // Thick Glass Pill Progress Bar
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
                            .fillMaxWidth(fraction.coerceAtLeast(0.04f))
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
                Surface(
                    onClick = { onVolumeStep(-1) },
                    shape = CircleShape,
                    color = OpColors.CardWhite,
                    border = BorderStroke(1.dp, OpColors.SoftBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Remove,
                            contentDescription = "Volume down",
                            tint = OpColors.DeepInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = if (isMuted) "Muted" else "Drag to adjust",
                    fontSize = 11.sp,
                    color = OpColors.MutedSlate
                )
                Surface(
                    onClick = { onVolumeStep(1) },
                    shape = CircleShape,
                    color = OpColors.CardWhite,
                    border = BorderStroke(1.dp, OpColors.SoftBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Volume up",
                            tint = OpColors.DeepInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}