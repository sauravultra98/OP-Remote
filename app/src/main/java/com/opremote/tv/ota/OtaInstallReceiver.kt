package com.opremote.tv.ota

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class OtaInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        val prefs = context.getSharedPreferences(OtaUpdater.PREFS_NAME, Context.MODE_PRIVATE)
        if (id == -1L || id != prefs.getLong(OtaUpdater.PREF_DOWNLOAD_ID, -2L)) return

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = manager.query(DownloadManager.Query().setFilterById(id))
        val status = try {
            if (cursor != null && cursor.moveToFirst()) {
                cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            } else {
                DownloadManager.STATUS_FAILED
            }
        } finally {
            cursor?.close()
        }

        if (status != DownloadManager.STATUS_SUCCESSFUL) {
            Toast.makeText(context, "Update download failed. Please check your connection and try again.", Toast.LENGTH_LONG).show()
            prefs.edit().remove(OtaUpdater.PREF_DOWNLOAD_ID).apply()
            return
        }

        val uri = manager.getUriForDownloadedFile(id)
        if (uri == null) {
            Toast.makeText(context, "Downloaded APK could not be opened. Please retry the update.", Toast.LENGTH_LONG).show()
            prefs.edit().remove(OtaUpdater.PREF_DOWNLOAD_ID).apply()
            return
        }

        // Use the dedicated package-install action rather than generic ACTION_VIEW,
        // which may be resolved by a browser or file handler on some devices.
        val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(installIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "Android could not open the installer. Allow OP Remote to install unknown apps, then retry.", Toast.LENGTH_LONG).show()
        } finally {
            prefs.edit().remove(OtaUpdater.PREF_DOWNLOAD_ID).apply()
        }
    }
}