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
        val uri = manager.getUriForDownloadedFile(id)
        if (uri == null) {
            Toast.makeText(context, "Update download failed. Please try again.", Toast.LENGTH_LONG).show()
            return
        }

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(installIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open the Android installer.", Toast.LENGTH_LONG).show()
        } finally {
            prefs.edit().remove(OtaUpdater.PREF_DOWNLOAD_ID).apply()
        }
    }
}
