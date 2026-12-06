package com.opremote.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.opremote.tv.ir.IrController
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
    }
}
