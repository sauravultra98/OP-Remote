package com.opremote.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opremote.tv.ui.theme.OpColors
import kotlin.math.roundToInt

@Composable
fun VolumeSliderCard(
    volumePercent: Int,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
    onVolumeStep: (delta: Int) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onVolumeChangeFinished: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = OpColors.InnerSurface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp),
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
                    text = "$volumePercent / 100",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = OpColors.VibrantPurple
                )
            }

            Slider(
                value = volumePercent.coerceIn(1, 100).toFloat(),
                onValueChange = { onVolumeChange(it.roundToInt().coerceIn(1, 100)) },
                onValueChangeFinished = onVolumeChangeFinished,
                valueRange = 1f..100f,
                steps = 0,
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
                    modifier = Modifier.size(34.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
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
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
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
