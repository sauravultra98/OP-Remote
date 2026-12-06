package com.opremote.tv.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opremote.tv.BuildConfig
import com.opremote.tv.ota.OtaUpdateInfo
import com.opremote.tv.ota.OtaUpdater
import com.opremote.tv.ui.theme.OpColors
import com.opremote.tv.util.AppLogger
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSheet(
    hasIrBlaster: Boolean,
    initialUpdateInfo: OtaUpdateInfo?,
    onUpdateFound: (OtaUpdateInfo?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isChecking by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var downloadedLabel by remember { mutableStateOf("") }
    var updateInfo by remember { mutableStateOf(initialUpdateInfo) }
    var statusMessage by remember {
        mutableStateOf(
            if (initialUpdateInfo != null) {
                "New update available: ${initialUpdateInfo.versionTag}"
            } else {
                "Tap Check Update to verify latest release"
            }
        )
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
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "About OP Remote",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = OpColors.DeepInk
                )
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

            Spacer(modifier = Modifier.height(16.dp))

            // App Info Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = OpColors.CardWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(OpColors.VibrantPurple.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = null,
                                tint = OpColors.VibrantPurple,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "OP Remote",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = OpColors.DeepInk
                            )
                            Text(
                                text = "Version v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                fontSize = 13.sp,
                                color = OpColors.MutedSlate
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    InfoRow("Target TV", "OnePlus Y1S (0x40BF + Wi-Fi)")
                    Spacer(modifier = Modifier.height(6.dp))
                    InfoRow("IR Protocol", "38 kHz NEC")
                    Spacer(modifier = Modifier.height(6.dp))
                    InfoRow("IR Hardware", if (hasIrBlaster) "Detected & Ready" else "Not Available (Demo)")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // OTA Update Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = OpColors.CardWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (updateInfo != null) Icons.Rounded.SystemUpdate else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (updateInfo != null) OpColors.BrightGreen else OpColors.VibrantPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDownloading) {
                                "Downloading update... ${downloadedLabel.ifBlank { "$downloadProgress%" }}"
                            } else {
                                statusMessage
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = OpColors.DeepInk
                        )
                    }

                    if (isDownloading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (downloadProgress / 100f).coerceIn(0f, 1f) },
                            color = OpColors.BrightGreen,
                            trackColor = OpColors.InnerSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (!isChecking && !isDownloading) {
                                    isChecking = true
                                    statusMessage = "Checking GitHub Releases..."
                                    scope.launch {
                                        val found = OtaUpdater.checkForUpdate(context)
                                        updateInfo = found
                                        onUpdateFound(found)
                                        isChecking = false
                                        statusMessage = if (found != null) {
                                            "Update available: ${found.versionTag}"
                                        } else {
                                            "You are on the latest version (v${BuildConfig.VERSION_NAME})"
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = OpColors.InnerSurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = OpColors.VibrantPurple
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = OpColors.DeepInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Check Update",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = OpColors.DeepInk
                                        )
                                    }
                                }
                            }
                        }

                        if (updateInfo != null) {
                            Surface(
                                onClick = {
                                    if (!isDownloading) {
                                        val selectedUpdate = updateInfo ?: return@Surface
                                        isDownloading = true
                                        downloadProgress = 0
                                        downloadedLabel = "0%"
                                        statusMessage = "Downloading ${selectedUpdate.versionTag}..."
                                        scope.launch {
                                            OtaUpdater.downloadAndInstallUpdate(
                                                context = context,
                                                info = selectedUpdate,
                                                onProgress = { pct, label ->
                                                    downloadProgress = pct
                                                    downloadedLabel = label
                                                },
                                                onError = { msg -> statusMessage = msg }
                                            )
                                            isDownloading = false
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = OpColors.BrightGreen,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isDownloading) "$downloadProgress%" else "Install Update",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Diagnostic Logs Card
            val logs by AppLogger.logs.collectAsState()
            val clipboard = LocalClipboardManager.current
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
                            text = "Diagnostic Logs (${logs.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = OpColors.DeepInk
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(AppLogger.exportText()))
                                    Toast.makeText(context, "Logs copied!", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = OpColors.VibrantPurple.copy(alpha = 0.1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy Logs",
                                        tint = OpColors.VibrantPurple,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Copy",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OpColors.VibrantPurple
                                    )
                                }
                            }
                            Surface(
                                onClick = { AppLogger.clear() },
                                shape = RoundedCornerShape(10.dp),
                                color = OpColors.InnerSurface
                            ) {
                                Box(modifier = Modifier.padding(5.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Clear Logs",
                                        tint = OpColors.MutedSlate,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(OpColors.InnerSurface)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (logs.isEmpty()) {
                                "No events recorded yet. Tap buttons or Pair Wi-Fi to record diagnostics."
                            } else {
                                logs.takeLast(30).joinToString("\n")
                            },
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = OpColors.DeepInk,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = OpColors.MutedSlate)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = OpColors.DeepInk)
    }
}
