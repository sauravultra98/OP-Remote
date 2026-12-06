package com.opremote.tv.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opremote.tv.ir.IrController
import com.opremote.tv.ir.RemoteKey
import com.opremote.tv.ir.TvProfile
import com.opremote.tv.ui.components.AllControlsSheet
import com.opremote.tv.ui.components.FullKeyboardSheet
import com.opremote.tv.ui.components.ProfileSettingsSheet
import com.opremote.tv.ui.theme.OpColors
import kotlinx.coroutines.delay

@Composable
fun RemoteScreen(irController: IrController) {
    var isTvOn by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isSleeping by remember { mutableStateOf(false) }
    var activeProfile by remember { mutableStateOf(irController.activeProfile) }
    var lastActionLabel by remember { mutableStateOf("Ready") }
    var irPulseActive by remember { mutableStateOf(false) }

    var showKeyboardSheet by remember { mutableStateOf(false) }
    var showAllControlsSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    LaunchedEffect(irPulseActive) {
        if (irPulseActive) {
            delay(220)
            irPulseActive = false
        }
    }

    fun transmit(key: RemoteKey, label: String) {
        irController.sendKey(key)
        lastActionLabel = label
        irPulseActive = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(OpColors.SkyTop, OpColors.SkyMid, Color.White)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Top Greeting Header
            TopHeader(
                hasIr = irController.hasIrBlaster,
                irPulseActive = irPulseActive,
                onOpenProfile = { showProfileSheet = true }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Hero Status Card (Inspired by Weather Card)
            HeroStatusCard(
                isTvOn = isTvOn,
                isSleeping = isSleeping,
                lastAction = lastActionLabel,
                profile = activeProfile,
                onProfileClick = { showProfileSheet = true }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Main "My Remote" White Sheet
            Surface(
                shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
                color = OpColors.CardWhite,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Section Header: "My Remote" + •••
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = OpColors.DeepInk, fontWeight = FontWeight.Bold)) {
                                    append("My ")
                                }
                                withStyle(SpanStyle(color = OpColors.WarmAmber, fontWeight = FontWeight.Bold)) {
                                    append("Remote")
                                }
                            },
                            fontSize = 20.sp
                        )
                        IconButton(
                            onClick = { showAllControlsSheet = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "More controls",
                                tint = OpColors.MutedSlate
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bright Green Pill Bar: Mute/Unmute + Volume - / +
                    MuteAndVolumeBar(
                        isMuted = isMuted,
                        onToggleMute = {
                            isMuted = !isMuted
                            transmit(RemoteKey.MUTE, if (isMuted) "Muted" else "Unmuted")
                        },
                        onVolDown = {
                            if (isMuted) isMuted = false
                            transmit(RemoteKey.VOL_DOWN, "Volume -")
                        },
                        onVolUp = {
                            if (isMuted) isMuted = false
                            transmit(RemoteKey.VOL_UP, "Volume +")
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2-Column Feature Cards: Sleep (White) & Channel (Vibrant Purple)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SleepToggleCard(
                            isSleeping = isSleeping,
                            modifier = Modifier.weight(1f),
                            onToggle = {
                                isSleeping = !isSleeping
                                transmit(RemoteKey.SLEEP, if (isSleeping) "Sleep On" else "Wake Up")
                            }
                        )
                        ChannelControlCard(
                            modifier = Modifier.weight(1f),
                            onChannelUp = { transmit(RemoteKey.CH_UP, "Channel +") },
                            onChannelDown = { transmit(RemoteKey.CH_DOWN, "Channel -") }
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Clean Circular D-Pad + Back & Home
                    DpadNavigationCluster(
                        onUp = { transmit(RemoteKey.DPAD_UP, "Up") },
                        onDown = { transmit(RemoteKey.DPAD_DOWN, "Down") },
                        onLeft = { transmit(RemoteKey.DPAD_LEFT, "Left") },
                        onRight = { transmit(RemoteKey.DPAD_RIGHT, "Right") },
                        onOk = { transmit(RemoteKey.DPAD_OK, "OK") },
                        onBack = { transmit(RemoteKey.BACK, "Back") },
                        onHome = { transmit(RemoteKey.HOME, "Home") }
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    // Leave space for floating bottom bar
                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
        }

        // 4. Floating Bottom Bar (More | Power | Keyboard)
        BottomFloatingBar(
            isTvOn = isTvOn,
            onMoreClick = { showAllControlsSheet = true },
            onPowerClick = {
                isTvOn = !isTvOn
                if (!isTvOn) isSleeping = false
                transmit(RemoteKey.POWER, if (isTvOn) "Power On" else "Power Off")
            },
            onKeyboardClick = { showKeyboardSheet = true },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showKeyboardSheet) {
        FullKeyboardSheet(
            onDismiss = { showKeyboardSheet = false },
            onCharPressed = { ch ->
                irController.sendChar(ch)
                lastActionLabel = "Typed '$ch'"
                irPulseActive = true
            },
            onSpecialKey = { key ->
                transmit(key, key.name.replace("KEYBOARD_", ""))
            },
            onSendText = { text ->
                text.forEach { ch -> irController.sendChar(ch) }
                lastActionLabel = "Sent text (${text.length})"
                irPulseActive = true
            }
        )
    }

    if (showAllControlsSheet) {
        AllControlsSheet(
            onDismiss = { showAllControlsSheet = false },
            onSendKey = { key -> transmit(key, key.name) }
        )
    }

    if (showProfileSheet) {
        ProfileSettingsSheet(
            selectedProfile = activeProfile,
            hasIrBlaster = irController.hasIrBlaster,
            onSelectProfile = { profile ->
                activeProfile = profile
                irController.activeProfile = profile
                lastActionLabel = profile.shortName
            },
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
private fun TopHeader(
    hasIr: Boolean,
    irPulseActive: Boolean,
    onOpenProfile: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = OpColors.CardWhite,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = "OnePlus TV",
                        tint = OpColors.VibrantPurple,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = OpColors.DeepInk, fontWeight = FontWeight.Normal)) {
                            append("Hey, ")
                        }
                        withStyle(SpanStyle(color = OpColors.DeepInk, fontWeight = FontWeight.Bold)) {
                            append("OnePlus")
                        }
                    },
                    fontSize = 19.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    irPulseActive -> OpColors.BrightGreen
                                    hasIr -> OpColors.BrightGreen.copy(alpha = 0.7f)
                                    else -> OpColors.WarmAmber
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasIr) "IR Blaster Ready" else "Demo Mode • No IR",
                        fontSize = 12.sp,
                        color = OpColors.MutedSlate
                    )
                }
            }
        }

        // Top-right warm orb button (inspired by reference image)
        Surface(
            onClick = onOpenProfile,
            shape = CircleShape,
            color = OpColors.CardWhite,
            shadowElevation = 4.dp,
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(OpColors.WarmAmber, OpColors.WarmOrange)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun HeroStatusCard(
    isTvOn: Boolean,
    isSleeping: Boolean,
    lastAction: String,
    profile: TvProfile,
    onProfileClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = OpColors.CardWhite,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Pill Label
                Surface(
                    shape = RoundedCornerShape(50),
                    color = OpColors.InnerSurface
                ) {
                    Text(
                        text = "ONEPLUS TV",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.MutedSlate,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Glowing Orb Indicator
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = when {
                                        !isTvOn -> listOf(Color(0xFFD5DCE8), Color(0xFFEEF2F8))
                                        isSleeping -> listOf(OpColors.VibrantPurpleSoft, Color(0xFFE9DEFF))
                                        else -> listOf(OpColors.WarmAmber, OpColors.WarmOrange)
                                    }
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSleeping) Icons.Rounded.Bedtime else Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = when {
                                !isTvOn -> "Standby"
                                isSleeping -> "Sleep"
                                else -> "Active"
                            },
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = OpColors.DeepInk
                        )
                        Text(
                            text = "Last: $lastAction",
                            fontSize = 12.sp,
                            color = OpColors.MutedSlate
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3-Column Mini Stats Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(OpColors.InnerSurface)
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniStat("38 kHz", "Carrier")
                    MiniStat("NEC", "Protocol")
                    MiniStat(
                        value = profile.shortName,
                        label = "Profile",
                        modifier = Modifier.clickable(onClick = onProfileClick)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = OpColors.DeepInk
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = OpColors.MutedSlate
        )
    }
}

@Composable
private fun MuteAndVolumeBar(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onVolDown: () -> Unit,
    onVolUp: () -> Unit
) {
    val pillColor by animateColorAsState(
        targetValue = if (isMuted) OpColors.CoralRed else OpColors.BrightGreen,
        animationSpec = tween(220),
        label = "mutePillColor"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = OpColors.InnerSurface,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Bright Green (or Coral when muted) Mute/Unmute Pill
            Surface(
                onClick = onToggleMute,
                shape = RoundedCornerShape(18.dp),
                color = pillColor,
                modifier = Modifier.height(48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMuted) "Muted" else "Mute",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }

            // Right Volume - / + Stepper
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Surface(
                    onClick = onVolDown,
                    shape = CircleShape,
                    color = OpColors.CardWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(38.dp)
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
                    text = "VOL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = OpColors.MutedSlate,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Surface(
                    onClick = onVolUp,
                    shape = CircleShape,
                    color = OpColors.CardWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(38.dp)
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

@Composable
private fun SleepToggleCard(
    isSleeping: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(24.dp),
        color = OpColors.CardWhite,
        border = BorderStroke(1.dp, OpColors.SoftBorder),
        shadowElevation = 3.dp,
        modifier = modifier.height(118.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSleeping) "ON" else "OFF",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSleeping) OpColors.WarmAmber else OpColors.MutedSlate
                )
                // Mini pill toggle switch
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSleeping) OpColors.WarmAmber else Color(0xFFD9E1EE))
                        .padding(3.dp),
                    contentAlignment = if (isSleeping) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(OpColors.WarmAmber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep",
                        tint = OpColors.WarmAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Sleep",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.DeepInk
                    )
                    Text(
                        text = "Standby",
                        fontSize = 11.sp,
                        color = OpColors.MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelControlCard(
    modifier: Modifier = Modifier,
    onChannelUp: () -> Unit,
    onChannelDown: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = OpColors.VibrantPurple,
        shadowElevation = 6.dp,
        modifier = modifier.height(118.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CHANNEL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = "CH",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onChannelDown,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Channel Down",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Surface(
                    onClick = onChannelUp,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Channel Up",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DpadNavigationCluster(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Back Button
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = OpColors.InnerSurface,
            modifier = Modifier.size(50.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Circular D-Pad
        Box(
            modifier = Modifier
                .size(168.dp)
                .shadow(4.dp, CircleShape, ambientColor = Color(0x18000000))
                .clip(CircleShape)
                .background(OpColors.InnerSurface),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onUp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Up",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(28.dp)
                )
            }
            IconButton(
                onClick = onDown,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Down",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(28.dp)
                )
            }
            IconButton(
                onClick = onLeft,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Left",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(28.dp)
                )
            }
            IconButton(
                onClick = onRight,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Right",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Center OK Button
            Surface(
                onClick = onOk,
                shape = CircleShape,
                color = OpColors.CardWhite,
                shadowElevation = 5.dp,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "OK",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.VibrantPurple
                    )
                }
            }
        }

        // Home Button
        Surface(
            onClick = onHome,
            shape = CircleShape,
            color = OpColors.InnerSurface,
            modifier = Modifier.size(50.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = "Home",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomFloatingBar(
    isTvOn: Boolean,
    onMoreClick: () -> Unit,
    onPowerClick: () -> Unit,
    onKeyboardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = OpColors.CardWhite,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, OpColors.SoftBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMoreClick) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = "All Controls",
                        tint = OpColors.MutedSlate,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(64.dp))

                IconButton(onClick = onKeyboardClick) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = "Full Keyboard",
                        tint = OpColors.VibrantPurple,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Elevated Center Power Button (inspired by reference image)
        Surface(
            onClick = onPowerClick,
            shape = CircleShape,
            color = OpColors.CardWhite,
            shadowElevation = 10.dp,
            border = BorderStroke(
                width = 2.dp,
                color = if (isTvOn) OpColors.WarmAmber else OpColors.CoralRed
            ),
            modifier = Modifier
                .offset(y = (-8).dp)
                .size(62.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = "Power On/Off",
                    tint = if (isTvOn) OpColors.WarmAmber else OpColors.CoralRed,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
