package com.opremote.tv.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.opremote.tv.MainActivity
import com.opremote.tv.R
import com.opremote.tv.ir.IrController
import com.opremote.tv.ir.RemoteKey
import com.opremote.tv.util.AppLogger

class RemoteWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_KEY = "com.opremote.tv.widget.ACTION_WIDGET_KEY"
        const val EXTRA_KEY_NAME = "extra_key_name"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_remote)

            val launchIntent = Intent(context, MainActivity::class.java)
            val launchPending = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, launchPending)

            val bindings = listOf(
                R.id.btn_power to RemoteKey.POWER,
                R.id.btn_mute to RemoteKey.MUTE,
                R.id.btn_vol_down to RemoteKey.VOL_DOWN,
                R.id.btn_vol_up to RemoteKey.VOL_UP,
                R.id.btn_up to RemoteKey.DPAD_UP,
                R.id.btn_down to RemoteKey.DPAD_DOWN,
                R.id.btn_left to RemoteKey.DPAD_LEFT,
                R.id.btn_right to RemoteKey.DPAD_RIGHT,
                R.id.btn_ok to RemoteKey.DPAD_OK,
                R.id.btn_back to RemoteKey.BACK,
                R.id.btn_home to RemoteKey.HOME
            )

            bindings.forEachIndexed { index, (viewId, key) ->
                val intent = Intent(context, RemoteWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_KEY
                    putExtra(EXTRA_KEY_NAME, key.name)
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    100 + index,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(viewId, pending)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_KEY) {
            val keyName = intent.getStringExtra(EXTRA_KEY_NAME) ?: return
            val key = runCatching { RemoteKey.valueOf(keyName) }.getOrNull() ?: return
            val irController = IrController(context.applicationContext)
            val sent = irController.sendKey(key)
            AppLogger.log("WIDGET", "Key=$key irSent=$sent")
        }
    }
}
