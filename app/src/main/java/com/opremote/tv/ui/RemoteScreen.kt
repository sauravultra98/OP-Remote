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
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.opremote.tv.ui.components.FullKeyboardSheet
import com.opremote.tv.ui.components.ProfileSettingsSheet
import com.opremote.tv.ui.components.VolumeRingCard
import com.opremote.tv.ui.theme.OpColors
import kotlinx.coroutines.delay

@Composable
fun RemoteScreen(irController: IrController) {
    var isTvOn by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isSleeping by remember { mutableStateOf(false) }
    var volumePercent by remember { mutableIntStateOf(44) }
    var activeProfile by remember { mutableStateOf(irController.activeProfile) }
    var lastActionLabel by remember { mutableStateOf("Ready") }
    var irPulseActive by remember { mutableStateOf(false) }

    var showKeyboardSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    LaunchedEffect(irPulseActive) {
        if (irPulseActive) {
            delay(220)
            irPulseActive = false
        }
    }

    fun transmit(key: RemoteKey, label: String, profile: TvProfile = activeProfile) {
        irController.sendKey(key, profile)
        lastActionLabel = label
        irPulseActive = true
    }

    fun handleVolumeStep(delta: Int) {
        if (delta == 0) return
        if (isMuted) isMuted = false
        val steps = kotlin.math.abs(delta).coerceAtMost(3)
        val key = if (delta > 0) RemoteKey.VOL_UP else RemoteKey.VOL_DOWN
        repeat(steps) {
            irController.sendKey(key)
            irController.triggerStepHaptic()
        }
        volumePercent = (volumePercent + delta * 4).coerceIn(0, 100)
        lastActionLabel = "Volume $volumePercent%"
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
            // 1. Compact Top Header
            TopHeader(
                hasIr = irController.hasIrBlaster,
                irPulseActive = irPulseActive,
                onOpenProfile = { showProfileSheet = true }
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 2. Compact Hero Status Card (No weather)
            HeroStatusCard(
                isTvOn = isTvOn,
                isSleeping = isSleeping,
                lastAction = lastActionLabel,
                profile = activeProfile,
                onProfileClick = { showProfileSheet = true }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Compact "My Remote" White Sheet
            Surface(
                shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
                color = OpColors.CardWhite,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Section Header: "My Remote"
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
                            fontSize = 19.sp
                        )
                        Text(
                            text = activeProfile.shortName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OpColors.VibrantPurple,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(OpColors.VibrantPurple.copy(alpha = 0.08f))
                                .clickable { showProfileSheet = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 1: Mute/Unmute Pill + Sleep Toggle Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MutePillButton(
                            isMuted = isMuted,
                            modifier = Modifier.weight(1f),
                            onToggle = {
                                isMuted = !isMuted
                                transmit(RemoteKey.MUTE, if (isMuted) "Muted" else "Unmuted")
                            }
                        )
                        SleepPillButton(
                            isSleeping = isSleeping,
                            modifier = Modifier.weight(1f),
                            onToggle = {
                                isSleeping = !isSleeping
                                transmit(RemoteKey.SLEEP, if (isSleeping) "Sleep On" else "Wake Up")
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Row 2: Compact Volume Ring with Haptic Feedback
                    VolumeRingCard(
                        volumePercent = volumePercent,
                        isMuted = isMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp),
                        onVolumeStep = { delta -> handleVolumeStep(delta) }
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // Row 3: Compact D-Pad for Apps (Up/Down/Left/Right/OK + Back/Home)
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
                    // Generous clearance above floating bottom bar so nothing overlaps
                    Spacer(modifier = Modifier.height(78.dp))
                }
            }
        }

        // 4. Floating Bottom Bar (IR Profile | Power On/Off | Full Keyboard)
        BottomFloatingBar(
            isTvOn = isTvOn,
            onProfileClick = { showProfileSheet = true },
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

    if (showProfileSheet) {
        ProfileSettingsSheet(
            selectedProfile = activeProfile,
            hasIrBlaster = irController.hasIrBlaster,
            onSelectProfile = { profile ->
                activeProfile = profile
                irController.activeProfile = profile
                lastActionLabel = profile.shortName
            },
            onTestPower = { profile ->
                transmit(RemoteKey.POWER, "Test ${profile.shortName}", profile)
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
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = OpColors.CardWhite,
                shadowElevation = 4.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = "OnePlus TV",
                        tint = OpColors.VibrantPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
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
                    fontSize = 18.sp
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
                        fontSize = 11.sp,
                        color = OpColors.MutedSlate
                    )
                }
            }
        }

        Surface(
            onClick = onOpenProfile,
            shape = CircleShape,
            color = OpColors.CardWhite,
            shadowElevation = 4.dp,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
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
            shape = RoundedCornerShape(24.dp),
            color = OpColors.CardWhite,
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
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
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = when {
                                !isTvOn -> "Standby"
                                isSleeping -> "Sleep"
                                else -> "Active"
                            },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = OpColors.DeepInk
                        )
                        Text(
                            text = "Last: $lastAction",
                            fontSize = 11.sp,
                            color = OpColors.MutedSlate
                        )
                    }
                }

                Surface(
                    onClick = onProfileClick,
                    shape = RoundedCornerShape(14.dp),
                    color = OpColors.InnerSurface
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = profile.shortName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = OpColors.DeepInk
                        )
                        Text(
                            text = "NEC • 38kHz",
                            fontSize = 10.sp,
                            color = OpColors.MutedSlate
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MutePillButton(
    isMuted: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    val pillColor by animateColorAsState(
        targetValue = if (isMuted) OpColors.CoralRed else OpColors.BrightGreen,
        animationSpec = tween(220),
        label = "mutePillColor"
    )

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = pillColor,
        shadowElevation = 3.dp,
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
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
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = if (isMuted) "Unmute" else "Mute",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = if (isMuted) "Audio Off" else "Audio On",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun SleepPillButton(
    isSleeping: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = OpColors.CardWhite,
        border = BorderStroke(1.dp, OpColors.SoftBorder),
        shadowElevation = 3.dp,
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(OpColors.WarmAmber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep",
                        tint = OpColors.WarmAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Sleep",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.DeepInk
                    )
                    Text(
                        text = if (isSleeping) "Active" else "Standby",
                        fontSize = 10.sp,
                        color = OpColors.MutedSlate
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isSleeping) OpColors.WarmAmber else Color(0xFFD9E1EE))
                    .padding(2.dp),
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
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = OpColors.InnerSurface,
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(144.dp)
                .shadow(4.dp, CircleShape, ambientColor = Color(0x18000000))
                .clip(CircleShape)
                .background(OpColors.InnerSurface),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onUp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Up",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(26.dp)
                )
            }
            IconButton(
                onClick = onDown,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Down",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(26.dp)
                )
            }
            IconButton(
                onClick = onLeft,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Left",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(26.dp)
                )
            }
            IconButton(
                onClick = onRight,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Right",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(26.dp)
                )
            }

            Surface(
                onClick = onOk,
                shape = CircleShape,
                color = OpColors.CardWhite,
                shadowElevation = 4.dp,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "OK",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.VibrantPurple
                    )
                }
            }
        }

        Surface(
            onClick = onHome,
            shape = CircleShape,
            color = OpColors.InnerSurface,
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = "Home",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomFloatingBar(
    isTvOn: Boolean,
    onProfileClick: () -> Unit,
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
                .height(58.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onProfileClick) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "TV IR Profile",
                        tint = OpColors.MutedSlate,
                        modifier = Modifier.size(22.dp)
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
                .size(60.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = "Power On/Off",
                    tint = if (isTvOn) OpColors.WarmAmber else OpColors.CoralRed,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
