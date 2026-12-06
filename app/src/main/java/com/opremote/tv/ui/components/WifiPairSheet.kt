package com.opremote.tv.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.opremote.tv.ui.theme.OpColors
import com.opremote.tv.wifi.AndroidTvRemoteManager
import com.opremote.tv.wifi.WifiConnectionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiPairSheet(
    wifiManager: AndroidTvRemoteManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val connectionState by wifiManager.connectionState.collectAsState()
    val discoveredTvs by wifiManager.discoveredTvs.collectAsState()
    val pairedName by wifiManager.pairedTvName.collectAsState()
    val statusMsg by wifiManager.statusMessage.collectAsState()

    var manualIp by remember { mutableStateOf(wifiManager.savedTvIp ?: "") }
    var pinInput by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showScanner = true
    }

    DisposableEffect(Unit) {
        wifiManager.startDiscovery()
        onDispose { wifiManager.stopDiscovery() }
    }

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
                .imePadding()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Wi-Fi TV Control",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.DeepInk
                    )
                    Text(
                        text = "Enables Mute, D-Pad, App Search & Keyboard",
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

            Spacer(modifier = Modifier.height(14.dp))

            statusMsg?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OpColors.CardWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        color = OpColors.VibrantPurple,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            when (connectionState) {
                WifiConnectionState.CONNECTED -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = OpColors.CardWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = OpColors.BrightGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = pairedName ?: "OnePlus TV",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OpColors.DeepInk
                                    )
                                    Text(
                                        text = "Connected via Wi-Fi (${wifiManager.savedTvIp ?: ""})",
                                        fontSize = 12.sp,
                                        color = OpColors.BrightGreen
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                onClick = { wifiManager.unpair() },
                                shape = RoundedCornerShape(14.dp),
                                color = OpColors.CoralRed.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Unpair TV",
                                        color = OpColors.CoralRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                WifiConnectionState.AWAITING_PIN -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = OpColors.CardWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Enter TV Pairing Code",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OpColors.DeepInk
                                )
                                Surface(
                                    onClick = {
                                        if (showScanner) {
                                            showScanner = false
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.CAMERA
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                showScanner = true
                                            } else {
                                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = OpColors.VibrantPurple.copy(alpha = 0.1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = "Scan TV Code",
                                            tint = OpColors.VibrantPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (showScanner) "Close Cam" else "Scan TV",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = OpColors.VibrantPurple
                                        )
                                    }
                                }
                            }

                            if (showScanner) {
                                Spacer(modifier = Modifier.height(10.dp))
                                PinScannerView(
                                    onCodeDetected = { code ->
                                        pinInput = code
                                        showScanner = false
                                        wifiManager.submitPairingPin(code)
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { if (it.length <= 6) pinInput = it.uppercase() },
                                placeholder = { Text("e.g. A1B2C3") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = OpColors.InnerSurface,
                                    unfocusedContainerColor = OpColors.InnerSurface,
                                    focusedBorderColor = OpColors.VibrantPurple,
                                    unfocusedBorderColor = OpColors.SoftBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                onClick = { wifiManager.submitPairingPin(pinInput) },
                                shape = RoundedCornerShape(16.dp),
                                color = OpColors.VibrantPurple,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Pair Now",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }

                WifiConnectionState.CONNECTING -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = OpColors.CardWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = OpColors.VibrantPurple
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Connecting to TV...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = OpColors.DeepInk
                            )
                        }
                    }
                }

                WifiConnectionState.DISCONNECTED -> {
                    if (discoveredTvs.isNotEmpty()) {
                        Text(
                            text = "Discovered on Wi-Fi",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OpColors.MutedSlate
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            discoveredTvs.forEach { tv ->
                                Surface(
                                    onClick = { wifiManager.startPairing(tv.hostIp, tv.name) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = OpColors.CardWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tv,
                                                contentDescription = null,
                                                tint = OpColors.VibrantPurple,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = tv.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = OpColors.DeepInk
                                                )
                                                Text(
                                                    text = tv.hostIp,
                                                    fontSize = 11.sp,
                                                    color = OpColors.MutedSlate
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Pair",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = OpColors.VibrantPurple
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Manual IP Fallback
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = OpColors.CardWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Or Enter TV IP Address",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OpColors.DeepInk
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = manualIp,
                                    onValueChange = { manualIp = it },
                                    placeholder = { Text("192.168.1.x") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = OpColors.InnerSurface,
                                        unfocusedContainerColor = OpColors.InnerSurface,
                                        focusedBorderColor = OpColors.VibrantPurple,
                                        unfocusedBorderColor = OpColors.SoftBorder
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    onClick = {
                                        if (manualIp.isNotBlank()) {
                                            wifiManager.startPairing(manualIp.trim(), "OnePlus TV")
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = OpColors.VibrantPurple,
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Wifi,
                                            contentDescription = "Pair",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
