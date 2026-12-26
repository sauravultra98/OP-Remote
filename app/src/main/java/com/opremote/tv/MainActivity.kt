package com.opremote.tv

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.opremote.tv.ir.IrController
import com.opremote.tv.ota.OtaUpdater
import com.opremote.tv.ui.RemoteScreen
import com.opremote.tv.ui.theme.OPRemoteTheme
import com.opremote.tv.util.AppLogger
import com.opremote.tv.wifi.AndroidTvRemoteManager
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val irController = IrController(applicationContext)
        val wifiManager = AndroidTvRemoteManager(applicationContext)
        val themePrefs = getSharedPreferences("op_remote_theme", Context.MODE_PRIVATE)
        setContent {
            val systemDark = isSystemInDarkTheme()
            var themeMode by remember {
                mutableStateOf(themePrefs.getString("theme_mode", "system") ?: "system")
            }
            var useGlass by remember {
                mutableStateOf(themePrefs.getBoolean("use_glass", true))
            }
            var pitchBlack by remember {
                mutableStateOf(themePrefs.getBoolean("pitch_black", false))
            }
            var swipeThreshold by remember {
                mutableStateOf(themePrefs.getFloat("swipe_threshold", 115f))
            }
            var volumeLayout by remember {
                mutableStateOf(themePrefs.getString("volume_layout", "horizontal") ?: "horizontal")
            }
            val isDarkTheme = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDarkTheme
                    controller.isAppearanceLightNavigationBars = !isDarkTheme
                }
            }
            OPRemoteTheme(darkTheme = isDarkTheme, useGlass = useGlass, pitchBlack = pitchBlack) {
                RemoteScreen(
                    irController = irController,
                    wifiManager = wifiManager,
                    isDarkTheme = isDarkTheme,
                    themeMode = themeMode,
                    useGlass = useGlass,
                    pitchBlack = pitchBlack,
                    swipeThreshold = swipeThreshold,
                    volumeLayout = volumeLayout,
                    onToggleTheme = {
                        val next = if (isDarkTheme) "light" else "dark"
                        themeMode = next
                        themePrefs.edit().putString("theme_mode", next).apply()
                    },
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        themePrefs.edit().putString("theme_mode", mode).apply()
                    },
                    onUseGlassChange = { glass ->
                        useGlass = glass
                        themePrefs.edit().putBoolean("use_glass", glass).apply()
                    },
                    onPitchBlackChange = { pb ->
                        pitchBlack = pb
                        themePrefs.edit().putBoolean("pitch_black", pb).apply()
                    },
                    onSwipeThresholdChange = { threshold ->
                        swipeThreshold = threshold
                        themePrefs.edit().putFloat("swipe_threshold", threshold).apply()
                    },
                    onVolumeLayoutChange = { layout ->
                        volumeLayout = layout
                        themePrefs.edit().putString("volume_layout", layout).apply()
                    }
                )
            }
        }
        handlePackageInstallerIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePackageInstallerIntent(intent)
    }

    private fun handlePackageInstallerIntent(intent: Intent?) {
        if (intent?.action != OtaUpdater.ACTION_INSTALL_STATUS) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        AppLogger.log("OTA", "PackageInstaller status=$status msg=$msg")
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    startActivity(confirmIntent)
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Toast.makeText(this, "OP Remote updated!", Toast.LENGTH_SHORT).show()
            }
            else -> {
                Toast.makeText(this, msg ?: "Installer status $status", Toast.LENGTH_LONG).show()
                launchFallbackFileProviderInstall()
            }
        }
    }

    private fun launchFallbackFileProviderInstall() {
        val apkFile = File(cacheDir, "op_remote_update.apk")
        if (!apkFile.exists()) return
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", apkFile)
            val fallback = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(fallback)
        } catch (_: Exception) {
            // Ignore if fallback cannot be launched
        }
    }
}
