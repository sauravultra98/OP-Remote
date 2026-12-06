package com.opremote.tv

import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.opremote.tv.ir.IrController
import com.opremote.tv.ota.OtaUpdater
import com.opremote.tv.ui.RemoteScreen
import com.opremote.tv.ui.theme.OPRemoteTheme
import com.opremote.tv.wifi.AndroidTvRemoteManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val irController = IrController(applicationContext)
        val wifiManager = AndroidTvRemoteManager(applicationContext)
        setContent {
            OPRemoteTheme {
                RemoteScreen(
                    irController = irController,
                    wifiManager = wifiManager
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
            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                Toast.makeText(
                    this,
                    "Signature conflict with installed app. Uninstall old version once, then install latest.",
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    ?: "Update failed (status $status)"
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            }
        }
    }
}
