package com.opremote.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.SliderDefaults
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
    volumePercent: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
    onVolumeStep: (delta: Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit
) {
    val safeVolume = volumePercent.coerceIn(1f, 100f)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = OpColors.InnerSurface,
        border = BorderStroke(1.dp, OpColors.SoftBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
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
                    color = OpColors.CrimsonAccent
                )
            }
            Slider(
                value = safeVolume,
                onValueChange = onVolumeChange,
                onValueChangeFinished = onVolumeChangeFinished,
                valueRange = 1f..100f,
                steps = 0,
                colors = SliderDefaults.colors(
                    thumbColor = OpColors.CrimsonAccent,
                    activeTrackColor = OpColors.CrimsonAccent,
                    inactiveTrackColor = OpColors.SoftBorder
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
                    border = BorderStroke(1.dp, OpColors.SoftBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Volume down", tint = OpColors.DeepInk, modifier = Modifier.size(18.dp))
                    }
                }
                Text(if (isMuted) "Muted" else "Drag to adjust", fontSize = 11.sp, color = OpColors.MutedSlate)
                Surface(
                    onClick = { onVolumeStep(1) },
                    shape = CircleShape,
                    color = OpColors.CardWhite,
                    border = BorderStroke(1.dp, OpColors.SoftBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Volume up", tint = OpColors.DeepInk, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}