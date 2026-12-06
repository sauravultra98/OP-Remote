package com.opremote.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opremote.tv.ir.RemoteKey
import com.opremote.tv.ui.theme.OpColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllControlsSheet(
    onDismiss: () -> Unit,
    onSendKey: (RemoteKey) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OpColors.SkyMid,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "More Controls",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.DeepInk
                    )
                    Text(
                        text = "Numpad, media & quick TV actions",
                        fontSize = 12.sp,
                        color = OpColors.MutedSlate
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(OpColors.CardWhite)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = OpColors.DeepInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Quick TV Actions (Source, Menu, Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(
                    icon = Icons.Rounded.Input,
                    label = "Input",
                    modifier = Modifier.weight(1f),
                    onClick = { onSendKey(RemoteKey.SOURCE) }
                )
                QuickActionPill(
                    icon = Icons.Rounded.Menu,
                    label = "Menu",
                    modifier = Modifier.weight(1f),
                    onClick = { onSendKey(RemoteKey.MENU) }
                )
                QuickActionPill(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    modifier = Modifier.weight(1f),
                    onClick = { onSendKey(RemoteKey.SETTINGS) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Media Playback Controls
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = OpColors.CardWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaButton(Icons.Rounded.FastRewind, "Rewind") {
                        onSendKey(RemoteKey.REWIND)
                    }
                    Surface(
                        onClick = { onSendKey(RemoteKey.PLAY_PAUSE) },
                        shape = CircleShape,
                        color = OpColors.VibrantPurple,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    MediaButton(Icons.Rounded.Stop, "Stop") {
                        onSendKey(RemoteKey.STOP)
                    }
                    MediaButton(Icons.Rounded.FastForward, "Fast Forward") {
                        onSendKey(RemoteKey.FAST_FORWARD)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Number Pad (1-9, 0)
            val rows = listOf(
                listOf("1" to RemoteKey.NUM_1, "2" to RemoteKey.NUM_2, "3" to RemoteKey.NUM_3),
                listOf("4" to RemoteKey.NUM_4, "5" to RemoteKey.NUM_5, "6" to RemoteKey.NUM_6),
                listOf("7" to RemoteKey.NUM_7, "8" to RemoteKey.NUM_8, "9" to RemoteKey.NUM_9)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { (label, key) ->
                            NumButton(
                                label = label,
                                modifier = Modifier.weight(1f),
                                onClick = { onSendKey(key) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    NumButton(
                        label = "0",
                        modifier = Modifier.weight(1f),
                        onClick = { onSendKey(RemoteKey.NUM_0) }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Color Keys
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColorKeyButton(Color(0xFFFF5252), Modifier.weight(1f)) { onSendKey(RemoteKey.RED) }
                ColorKeyButton(Color(0xFF22D866), Modifier.weight(1f)) { onSendKey(RemoteKey.GREEN) }
                ColorKeyButton(Color(0xFFF5A623), Modifier.weight(1f)) { onSendKey(RemoteKey.YELLOW) }
                ColorKeyButton(Color(0xFF448AFF), Modifier.weight(1f)) { onSendKey(RemoteKey.BLUE) }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = OpColors.CardWhite,
        modifier = modifier.height(52.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = OpColors.VibrantPurple,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = OpColors.DeepInk
            )
        }
    }
}

@Composable
private fun MediaButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(OpColors.InnerSurface)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = OpColors.DeepInk,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun NumButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = OpColors.CardWhite,
        modifier = modifier.height(50.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = OpColors.DeepInk
            )
        }
    }
}

@Composable
private fun ColorKeyButton(
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.18f),
        modifier = modifier.height(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
