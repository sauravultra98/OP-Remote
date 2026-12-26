package com.opremote.tv.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.opremote.tv.BuildConfig
import com.opremote.tv.ir.IrController
import com.opremote.tv.ir.RemoteKey
import com.opremote.tv.ota.OtaUpdateInfo
import com.opremote.tv.ota.OtaUpdater
import com.opremote.tv.ui.components.AboutSheet
import com.opremote.tv.ui.components.VolumeSliderCard
import com.opremote.tv.ui.components.WifiPairSheet
import com.opremote.tv.ui.theme.OpColors
import com.opremote.tv.wifi.AndroidTvRemoteManager
import com.opremote.tv.wifi.WifiConnectionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RemoteScreen(
    irController: IrController,
    wifiManager: AndroidTvRemoteManager,
    isDarkTheme: Boolean = false,
    themeMode: String = "system",
    useGlass: Boolean = true,
    pitchBlack: Boolean = false,
    swipeThreshold: Float = 115f,
    volumeLayout: String = "horizontal",
    onToggleTheme: () -> Unit = {},
    onThemeModeChange: (String) -> Unit = {},
    onUseGlassChange: (Boolean) -> Unit = {},
    onPitchBlackChange: (Boolean) -> Unit = {},
    onSwipeThresholdChange: (Float) -> Unit = {},
    onVolumeLayoutChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val wifiState by wifiManager.connectionState.collectAsState()
    val tvVolumeLevel by wifiManager.tvVolumeLevel.collectAsState()
    val tvVolumeMax by wifiManager.tvVolumeMax.collectAsState()
    val tvMuted by wifiManager.tvMuted.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    var isTvOn by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var useTrackpad by remember { mutableStateOf(false) }
    var volumePercent by remember { mutableFloatStateOf(44f) }
    var lastSentVolumePercent by remember { mutableIntStateOf(44) }
    var volumeSendJob by remember { mutableStateOf<Job?>(null) }
    var lastActionLabel by remember { mutableStateOf("Ready") }
    var irPulseActive by remember { mutableStateOf(false) }
    var showNativeKeyboard by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var showWifiPairSheet by remember { mutableStateOf(false) }
    var showAppSettingsSheet by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<OtaUpdateInfo?>(null) }

    LaunchedEffect(tvVolumeLevel, tvVolumeMax, tvMuted) {
        val level = tvVolumeLevel
        if (level != null && tvVolumeMax > 0) {
            val pct = (level * 100f / tvVolumeMax).coerceIn(0f, 100f)
            volumePercent = pct
            lastSentVolumePercent = kotlin.math.round(pct).toInt()
        }
        if (tvMuted != null) {
            isMuted = tvMuted!!
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                wifiManager.autoConnectIfPaired()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        scope.launch {
            updateInfo = OtaUpdater.checkForUpdate(context)
        }
    }

    LaunchedEffect(Unit) {
        wifiManager.autoConnectIfPaired()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                val found = OtaUpdater.checkForUpdate(context)
                updateInfo = found
                if (found != null) showAboutSheet = true
            }
        } else {
            val found = OtaUpdater.checkForUpdate(context)
            updateInfo = found
            if (found != null) showAboutSheet = true
        }
    }

    LaunchedEffect(irPulseActive) {
        if (irPulseActive) {
            delay(220)
            irPulseActive = false
        }
    }

    fun wifiKeyCodeFor(key: RemoteKey): Int? = when (key) {
        RemoteKey.POWER -> AndroidTvRemoteManager.KeyCodes.POWER
        RemoteKey.MUTE -> AndroidTvRemoteManager.KeyCodes.MUTE
        RemoteKey.VOL_UP -> AndroidTvRemoteManager.KeyCodes.VOLUME_UP
        RemoteKey.VOL_DOWN -> AndroidTvRemoteManager.KeyCodes.VOLUME_DOWN
        RemoteKey.DPAD_UP -> AndroidTvRemoteManager.KeyCodes.DPAD_UP
        RemoteKey.DPAD_DOWN -> AndroidTvRemoteManager.KeyCodes.DPAD_DOWN
        RemoteKey.DPAD_LEFT -> AndroidTvRemoteManager.KeyCodes.DPAD_LEFT
        RemoteKey.DPAD_RIGHT -> AndroidTvRemoteManager.KeyCodes.DPAD_RIGHT
        RemoteKey.DPAD_OK -> AndroidTvRemoteManager.KeyCodes.DPAD_CENTER
        RemoteKey.BACK -> AndroidTvRemoteManager.KeyCodes.BACK
        RemoteKey.HOME -> AndroidTvRemoteManager.KeyCodes.HOME
        RemoteKey.SETTINGS -> AndroidTvRemoteManager.KeyCodes.SETTINGS
        RemoteKey.SEARCH -> AndroidTvRemoteManager.KeyCodes.SEARCH
        RemoteKey.KEYBOARD_ENTER -> AndroidTvRemoteManager.KeyCodes.ENTER
        RemoteKey.KEYBOARD_BACKSPACE -> AndroidTvRemoteManager.KeyCodes.DEL
        RemoteKey.KEYBOARD_SPACE -> null
    }

    fun transmit(key: RemoteKey, label: String) {
        val wifiCode = wifiKeyCodeFor(key)
        val sentWifi = if (wifiState == WifiConnectionState.CONNECTED && wifiCode != null) {
            wifiManager.sendKeyCode(wifiCode)
        } else {
            false
        }
        val shouldSendIr = !sentWifi ||
            key == RemoteKey.POWER ||
            key == RemoteKey.VOL_UP ||
            key == RemoteKey.VOL_DOWN
        val sentIr = if (shouldSendIr) irController.sendKey(key) else false
        if (sentWifi && !sentIr) irController.triggerStepHaptic()

        lastActionLabel = label
        irPulseActive = sentWifi || sentIr
    }

    fun handleVolumeStep(delta: Int) {
        if (delta == 0) return
        val updated = (volumePercent + delta).coerceIn(0f, 100f)
        if (updated == volumePercent) return
        if (isMuted) isMuted = false
        val key = if (delta > 0) RemoteKey.VOL_UP else RemoteKey.VOL_DOWN
        val wifiCode = wifiKeyCodeFor(key)
        if (wifiState == WifiConnectionState.CONNECTED && wifiCode != null) {
            wifiManager.sendKeyCode(wifiCode)
        } else {
            irController.sendKey(key)
        }
        irController.triggerStepHaptic()
        volumePercent = updated
        lastSentVolumePercent = updated.toInt()
        lastActionLabel = "Volume ${volumePercent.toInt()}%"
        irPulseActive = true
    }

    fun commitSliderVolume() {
        val target = volumePercent.coerceIn(0f, 100f)
        val maxSteps = if (wifiState == WifiConnectionState.CONNECTED && tvVolumeMax > 0) tvVolumeMax else 100
        val targetStep = kotlin.math.round(target * maxSteps / 100f).toInt()
        val currentStep = kotlin.math.round(lastSentVolumePercent * maxSteps / 100f).toInt()
        val steps = targetStep - currentStep
        if (steps == 0) return

        volumeSendJob?.cancel()
        if (isMuted) isMuted = false
        val key = if (steps > 0) RemoteKey.VOL_UP else RemoteKey.VOL_DOWN
        val wifiCode = wifiKeyCodeFor(key)
        val count = kotlin.math.abs(steps).coerceAtMost(maxSteps)

        volumeSendJob = scope.launch {
            repeat(count) {
                val useWifi = wifiState == WifiConnectionState.CONNECTED && wifiCode != null
                val sent = if (useWifi) {
                    wifiManager.sendKeyCodeFast(wifiCode!!)
                } else {
                    irController.sendKey(key)
                }
                if (!sent) {
                    lastActionLabel = "IR unavailable"
                    return@launch
                }
                irPulseActive = true
                delay(if (useWifi) 12 else 55)
            }
            lastSentVolumePercent = kotlin.math.round(target).toInt().coerceIn(0, 100)
            irController.triggerStepHaptic()
            lastActionLabel = "Volume ${target.toInt()}%"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(OpColors.SkyTop, OpColors.SkyMid, OpColors.ScreenBottom)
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
                wifiConnected = wifiState == WifiConnectionState.CONNECTED,
                irPulseActive = irPulseActive,
                isDarkTheme = isDarkTheme,
                updateInfo = updateInfo,
                onToggleTheme = onToggleTheme,
                onDownloadUpdate = { _ ->
                    showAboutSheet = true
                },
                onOpenWifiPair = { showWifiPairSheet = true },
                onOpenAppSettings = { showAppSettingsSheet = true },
                onOpenAbout = { showAboutSheet = true }
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 2. Compact Hero Status Card
            HeroStatusCard(
                isTvOn = isTvOn,
                wifiConnected = wifiState == WifiConnectionState.CONNECTED,
                lastAction = lastActionLabel,
                versionName = BuildConfig.VERSION_NAME,
                onOpenWifiPair = { showWifiPairSheet = true }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Compact "My Remote" White Sheet
            Surface(
                shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
                color = OpColors.CardWhite,
                border = BorderStroke(1.dp, OpColors.SoftBorder),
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
                            text = "OnePlus Y1S",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OpColors.VibrantPurple,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(OpColors.VibrantPurple.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 1: Mute / Unmute + Dedicated Power Off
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
                        PowerOffPillButton(
                            modifier = Modifier.weight(1f),
                            onPowerOff = {
                                isTvOn = false
                                transmit(RemoteKey.POWER, "Power Off")
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Row 2: Volume slider with estimated 1–100 level
                    VolumeSliderCard(
                        volumePercent = volumePercent,
                        isMuted = isMuted,
                        volumeLayout = volumeLayout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (volumeLayout == "horizontal") 124.dp else 152.dp),
                        onVolumeStep = { delta -> handleVolumeStep(delta) },
                        onVolumeChange = { value -> volumePercent = value.coerceIn(1f, 100f) },
                        onVolumeChangeFinished = { commitSliderVolume() }
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // Row 3: D-Pad or Trackpad for Apps (Up/Down/Left/Right/OK + Back/Home)
                    if (useTrackpad) {
                        TrackpadNavigationCluster(
                            swipeThreshold = swipeThreshold,
                            onUp = { transmit(RemoteKey.DPAD_UP, "Swipe Up") },
                            onDown = { transmit(RemoteKey.DPAD_DOWN, "Swipe Down") },
                            onLeft = { transmit(RemoteKey.DPAD_LEFT, "Swipe Left") },
                            onRight = { transmit(RemoteKey.DPAD_RIGHT, "Swipe Right") },
                            onOk = { transmit(RemoteKey.DPAD_OK, "Tap OK") },
                            onBack = { transmit(RemoteKey.BACK, "Back") },
                            onHome = { transmit(RemoteKey.HOME, "Home") },
                            onToggleMode = { useTrackpad = false }
                        )
                    } else {
                        DpadNavigationCluster(
                            onUp = { transmit(RemoteKey.DPAD_UP, "Up") },
                            onDown = { transmit(RemoteKey.DPAD_DOWN, "Down") },
                            onLeft = { transmit(RemoteKey.DPAD_LEFT, "Left") },
                            onRight = { transmit(RemoteKey.DPAD_RIGHT, "Right") },
                            onOk = { transmit(RemoteKey.DPAD_OK, "OK") },
                            onBack = { transmit(RemoteKey.BACK, "Back") },
                            onHome = { transmit(RemoteKey.HOME, "Home") },
                            onToggleMode = { useTrackpad = true }
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.height(78.dp))
                }
            }
        }

        // 4. Floating Bottom Bar (Settings | Power On/Off | Search+Native Keyboard)
        BottomFloatingBar(
            isTvOn = isTvOn,
            onSettingsClick = { transmit(RemoteKey.SETTINGS, "TV Settings") },
            onPowerClick = {
                isTvOn = !isTvOn
                transmit(RemoteKey.POWER, if (isTvOn) "Power On" else "Power Off")
            },
            onKeyboardClick = {
                lastActionLabel = "App Search"
                showNativeKeyboard = true
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showNativeKeyboard) {
        TvSearchControlSheet(
            onDismiss = { showNativeKeyboard = false },
            onCharTyped = { ch ->
                val sentWifi = if (wifiState == WifiConnectionState.CONNECTED) {
                    wifiManager.sendText(ch.toString())
                } else {
                    false
                }
                val sentIr = if (!sentWifi) irController.sendChar(ch) else false
                lastActionLabel = if (sentWifi || sentIr) "Typed '$ch'" else "Pair Wi-Fi to type"
                irPulseActive = sentWifi || sentIr
            },
            onBackspace = { transmit(RemoteKey.KEYBOARD_BACKSPACE, "Backspace") },
            onSearchSubmit = {
                transmit(RemoteKey.KEYBOARD_ENTER, "Search")
                showNativeKeyboard = false
            },
            onOpenTvSearch = { transmit(RemoteKey.SEARCH, "TV Search") }
        )
    }

    if (showWifiPairSheet) {
        WifiPairSheet(
            wifiManager = wifiManager,
            onDismiss = { showWifiPairSheet = false }
        )
    }

    if (showAboutSheet) {
        AboutSheet(
            hasIrBlaster = irController.hasIrBlaster,
            initialUpdateInfo = updateInfo,
            onUpdateFound = { found -> updateInfo = found },
            onDismiss = { showAboutSheet = false }
        )
    }

    if (showAppSettingsSheet) {
        AppSettingsSheet(
            themeMode = themeMode,
            useGlass = useGlass,
            pitchBlack = pitchBlack,
            swipeThreshold = swipeThreshold,
            volumeLayout = volumeLayout,
            onThemeModeChange = onThemeModeChange,
            onUseGlassChange = onUseGlassChange,
            onPitchBlackChange = onPitchBlackChange,
            onSwipeThresholdChange = onSwipeThresholdChange,
            onVolumeLayoutChange = onVolumeLayoutChange,
            onDismiss = { showAppSettingsSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TvSearchControlSheet(
    onDismiss: () -> Unit,
    onCharTyped: (Char) -> Unit,
    onBackspace: () -> Unit,
    onSearchSubmit: () -> Unit,
    onOpenTvSearch: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var textValue by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        delay(180)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OpColors.CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Search & Type",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.DeepInk
                    )
                    Text(
                        text = "Type here to send characters to your TV",
                        fontSize = 11.sp,
                        color = OpColors.MutedSlate
                    )
                }
                Surface(
                    onClick = onOpenTvSearch,
                    shape = RoundedCornerShape(14.dp),
                    color = OpColors.InnerSurface,
                    border = BorderStroke(1.dp, OpColors.VibrantPurple.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Open TV Search",
                            tint = OpColors.VibrantPurple,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "TV Search",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OpColors.VibrantPurple
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = OpColors.DeepInk
                    )
                }
            }

            OutlinedTextField(
                value = textValue,
                onValueChange = { updated ->
                    if (updated.length > textValue.length) {
                        updated.substring(textValue.length).forEach(onCharTyped)
                    } else if (updated.length < textValue.length) {
                        repeat(textValue.length - updated.length) { onBackspace() }
                    } else if (updated != textValue) {
                        // Handle edits such as selecting and replacing existing text.
                        onBackspace()
                        updated.forEach(onCharTyped)
                    }
                    textValue = updated
                },
                placeholder = {
                    Text("Search YouTube, apps, movies...", color = OpColors.MutedSlate, fontSize = 14.sp)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = OpColors.VibrantPurple
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = OpColors.InnerSurface,
                    unfocusedContainerColor = OpColors.InnerSurface,
                    focusedBorderColor = OpColors.VibrantPurple,
                    unfocusedBorderColor = OpColors.SoftBorder,
                    focusedTextColor = OpColors.DeepInk,
                    unfocusedTextColor = OpColors.DeepInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tip: this sends the TV remote's character commands; compatibility depends on the TV's IR input support.",
                fontSize = 11.sp,
                color = OpColors.MutedSlate
            )
        }
    }
}


@Composable
private fun TopHeader(
    hasIr: Boolean,
    wifiConnected: Boolean,
    irPulseActive: Boolean,
    isDarkTheme: Boolean,
    updateInfo: OtaUpdateInfo?,
    onToggleTheme: () -> Unit,
    onDownloadUpdate: (OtaUpdateInfo) -> Unit,
    onOpenWifiPair: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = CircleShape,
                color = OpColors.CardWhite,
                border = BorderStroke(1.dp, OpColors.SoftBorder),
                shadowElevation = 4.dp,
                modifier = Modifier.size(38.dp)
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
                                    wifiConnected -> OpColors.BrightGreen
                                    hasIr -> OpColors.BrightGreen.copy(alpha = 0.7f)
                                    else -> OpColors.WarmAmber
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            wifiConnected && hasIr -> "IR + Wi-Fi Ready"
                            wifiConnected -> "Wi-Fi Connected"
                            hasIr -> "IR Ready • Pair Wi-Fi"
                            else -> "Demo Mode • No IR"
                        },
                        fontSize = 11.sp,
                        color = OpColors.MutedSlate
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (updateInfo != null) {
                Surface(
                    onClick = { onDownloadUpdate(updateInfo) },
                    shape = RoundedCornerShape(16.dp),
                    color = OpColors.BrightGreen,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "Update Available",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = updateInfo.versionTag,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Surface(
                onClick = onToggleTheme,
                shape = CircleShape,
                color = OpColors.CardWhite,
                border = BorderStroke(1.dp, OpColors.SoftBorder),
                shadowElevation = 0.dp,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Light Theme" else "Dark Theme",
                        tint = if (isDarkTheme) OpColors.WarmAmber else OpColors.DeepInk,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Surface(
                onClick = onOpenAppSettings,
                shape = CircleShape,
                color = OpColors.CardWhite,
                border = BorderStroke(1.dp, OpColors.SoftBorder),
                shadowElevation = 0.dp,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "App Settings",
                        tint = OpColors.DeepInk,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Surface(
                onClick = onOpenAbout,
                shape = CircleShape,
                color = OpColors.CardWhite,
                border = BorderStroke(1.dp, OpColors.SoftBorder),
                shadowElevation = 0.dp,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About & Updates",
                        tint = OpColors.DeepInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatusCard(
    isTvOn: Boolean,
    wifiConnected: Boolean,
    lastAction: String,
    versionName: String,
    onOpenWifiPair: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = OpColors.CardWhite,
            border = BorderStroke(1.dp, OpColors.SoftBorder),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = if (isTvOn) {
                                        listOf(OpColors.WarmAmber, OpColors.WarmOrange)
                                    } else {
                                        listOf(Color(0xFFD5DCE8), Color(0xFFEEF2F8))
                                    }
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isTvOn) "Active" else "Standby",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = OpColors.DeepInk,
                            maxLines = 1
                        )
                        Text(
                            text = "Last: $lastAction",
                            fontSize = 10.sp,
                            color = OpColors.MutedSlate,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OpColors.InnerSurface
                    ) {
                        Text(
                            text = "v$versionName",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OpColors.MutedSlate,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenWifiPair,
                        shape = RoundedCornerShape(12.dp),
                        color = if (wifiConnected) OpColors.BrightGreen else OpColors.VibrantPurple
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = "Wi-Fi TV Pairing",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (wifiConnected) "Wi-Fi" else "Pair",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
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
    val accent = if (isMuted) OpColors.CoralRed else OpColors.BrightGreen
    val bgColor by animateColorAsState(
        targetValue = if (OpColors.IsGlass) accent.copy(alpha = 0.20f) else accent,
        animationSpec = tween(220),
        label = "mutePillColor"
    )
    val contentColor = if (OpColors.IsGlass) accent else Color.White

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        border = if (OpColors.IsGlass) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null,
        shadowElevation = if (OpColors.IsGlass) 0.dp else 3.dp,
        modifier = modifier.height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isMuted) {
                    Icons.AutoMirrored.Rounded.VolumeOff
                } else {
                    Icons.AutoMirrored.Rounded.VolumeUp
                },
                contentDescription = if (isMuted) "Unmute" else "Mute",
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isMuted) "Unmute TV" else "Mute TV",
                color = contentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun PowerOffPillButton(
    modifier: Modifier = Modifier,
    onPowerOff: () -> Unit
) {
    val bgColor = if (OpColors.IsGlass) OpColors.CoralRed.copy(alpha = 0.16f) else OpColors.CardWhite
    val contentColor = if (OpColors.IsGlass) OpColors.CoralRed else OpColors.DeepInk

    Surface(
        onClick = onPowerOff,
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        border = BorderStroke(1.dp, OpColors.CoralRed.copy(alpha = if (OpColors.IsGlass) 0.55f else 0.35f)),
        shadowElevation = if (OpColors.IsGlass) 0.dp else 3.dp,
        modifier = modifier.height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = "Power Off TV",
                tint = OpColors.CoralRed,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Power Off",
                color = contentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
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
    onHome: () -> Unit,
    onToggleMode: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = CircleShape,
                color = OpColors.InnerSurface,
                border = BorderStroke(1.dp, OpColors.SoftBorder),
                shadowElevation = 0.dp,
                modifier = Modifier.size(176.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onUp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .size(46.dp)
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
                            .padding(bottom = 4.dp)
                            .size(46.dp)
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
                            .padding(start = 4.dp)
                            .size(46.dp)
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
                            .padding(end = 4.dp)
                            .size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Right",
                            tint = OpColors.DeepInk,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Surface(
                        onClick = onOk,
                        shape = CircleShape,
                        color = OpColors.CardWhite,
                        border = BorderStroke(1.dp, OpColors.SoftBorder),
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "OK",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (OpColors.IsGlass) OpColors.CrimsonAccent else OpColors.VibrantPurple
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = onToggleMode,
                shape = CircleShape,
                color = OpColors.CardWhite,
                border = BorderStroke(1.dp, OpColors.SoftBorder),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 10.dp, y = (-2).dp)
                    .size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = "Switch to Trackpad",
                        tint = OpColors.CrimsonAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        BackHomeRow(onBack = onBack, onHome = onHome)
    }
}

@Composable
private fun BackHomeRow(
    onBack: () -> Unit,
    onHome: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onBack,
            shape = RoundedCornerShape(18.dp),
            color = OpColors.InnerSurface,
            border = BorderStroke(1.dp, OpColors.SoftBorder),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Back",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OpColors.DeepInk
                )
            }
        }

        Surface(
            onClick = onHome,
            shape = RoundedCornerShape(18.dp),
            color = OpColors.InnerSurface,
            border = BorderStroke(1.dp, OpColors.SoftBorder),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = "Home",
                    tint = OpColors.DeepInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Home",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OpColors.DeepInk
                )
            }
        }
    }
}

@Composable
private fun TrackpadNavigationCluster(
    swipeThreshold: Float = 115f,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onToggleMode: () -> Unit
) {
    var accX by remember { mutableFloatStateOf(0f) }
    var accY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = OpColors.InnerSurface,
            border = BorderStroke(1.dp, OpColors.SoftBorder),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onOk() })
                }
                .pointerInput(swipeThreshold) {
                    detectDragGestures(
                        onDragStart = {
                            accX = 0f
                            accY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            accX += dragAmount.x
                            accY += dragAmount.y
                            if (kotlin.math.abs(accX) >= swipeThreshold) {
                                if (accX > 0) onRight() else onLeft()
                                accX = 0f
                                accY = 0f
                            } else if (kotlin.math.abs(accY) >= swipeThreshold) {
                                if (accY > 0) onDown() else onUp()
                                accX = 0f
                                accY = 0f
                            }
                        }
                    )
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TRACKPAD",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.CrimsonAccent,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Swipe • Tap OK",
                        fontSize = 11.sp,
                        color = OpColors.MutedSlate
                    )
                }

                Surface(
                    onClick = onToggleMode,
                    shape = CircleShape,
                    color = OpColors.CardWhite,
                    border = BorderStroke(1.dp, OpColors.SoftBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ControlCamera,
                            contentDescription = "Switch to D-Pad",
                            tint = OpColors.CrimsonAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        BackHomeRow(onBack = onBack, onHome = onHome)
    }
}

@Composable
private fun BottomFloatingBar(
    isTvOn: Boolean,
    onSettingsClick: () -> Unit,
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
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onSettingsClick,
                    shape = RoundedCornerShape(16.dp),
                    color = OpColors.InnerSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "TV Settings",
                            tint = OpColors.DeepInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Settings",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OpColors.DeepInk
                        )
                    }
                }

                Spacer(modifier = Modifier.width(64.dp))

                val searchAccent = if (OpColors.IsGlass) OpColors.CrimsonAccent else OpColors.VibrantPurple
                Surface(
                    onClick = onKeyboardClick,
                    shape = RoundedCornerShape(16.dp),
                    color = searchAccent.copy(alpha = 0.12f),
                    border = if (OpColors.IsGlass) BorderStroke(1.dp, searchAccent.copy(alpha = 0.35f)) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = "Search & Native Keyboard",
                            tint = searchAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Search",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = searchAccent
                        )
                    }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSettingsSheet(
    themeMode: String,
    useGlass: Boolean,
    pitchBlack: Boolean,
    swipeThreshold: Float,
    volumeLayout: String,
    onThemeModeChange: (String) -> Unit,
    onUseGlassChange: (Boolean) -> Unit,
    onPitchBlackChange: (Boolean) -> Unit,
    onSwipeThresholdChange: (Float) -> Unit,
    onVolumeLayoutChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OpColors.CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "App Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OpColors.DeepInk
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = OpColors.DeepInk
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Theme Mode",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OpColors.MutedSlate
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (key, label) ->
                        val selected = themeMode == key
                        Surface(
                            onClick = { onThemeModeChange(key) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) OpColors.CrimsonAccent.copy(alpha = 0.18f) else OpColors.InnerSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) OpColors.CrimsonAccent else OpColors.SoftBorder
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) OpColors.CrimsonAccent else OpColors.DeepInk
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Appearance Style",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OpColors.MutedSlate
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(true to "Glass", false to "Classic").forEach { (glassOpt, label) ->
                        val selected = useGlass == glassOpt
                        Surface(
                            onClick = { onUseGlassChange(glassOpt) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) OpColors.CrimsonAccent.copy(alpha = 0.18f) else OpColors.InnerSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) OpColors.CrimsonAccent else OpColors.SoftBorder
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) OpColors.CrimsonAccent else OpColors.DeepInk
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Dark Mode Background",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OpColors.MutedSlate
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(false to "Default Dark", true to "Pitch Black").forEach { (pbOpt, label) ->
                        val selected = pitchBlack == pbOpt
                        Surface(
                            onClick = { onPitchBlackChange(pbOpt) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) OpColors.CrimsonAccent.copy(alpha = 0.18f) else OpColors.InnerSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) OpColors.CrimsonAccent else OpColors.SoftBorder
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) OpColors.CrimsonAccent else OpColors.DeepInk
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Volume Layout",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OpColors.MutedSlate
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "horizontal" to "Horizontal",
                        "vertical" to "Vertical",
                        "circle" to "Circle"
                    ).forEach { (layoutKey, label) ->
                        val selected = volumeLayout == layoutKey
                        Surface(
                            onClick = { onVolumeLayoutChange(layoutKey) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) OpColors.CrimsonAccent.copy(alpha = 0.18f) else OpColors.InnerSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) OpColors.CrimsonAccent else OpColors.SoftBorder
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) OpColors.CrimsonAccent else OpColors.DeepInk
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val intensityPct = (((180f - swipeThreshold.coerceIn(45f, 180f)) / 135f) * 100f).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trackpad Swipe Intensity",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OpColors.MutedSlate
                    )
                    Text(
                        text = "$intensityPct%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.CrimsonAccent
                    )
                }
                androidx.compose.material3.Slider(
                    value = (180f - swipeThreshold.coerceIn(45f, 180f)) / 135f,
                    onValueChange = { frac ->
                        val newThreshold = 180f - (frac.coerceIn(0f, 1f) * 135f)
                        onSwipeThresholdChange(newThreshold)
                    },
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = OpColors.CrimsonAccent,
                        activeTrackColor = OpColors.CrimsonAccent,
                        inactiveTrackColor = OpColors.SoftBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
