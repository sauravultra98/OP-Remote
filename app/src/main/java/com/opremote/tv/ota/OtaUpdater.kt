package com.opremote.tv.ota

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.app.DownloadManager
import android.os.Environment
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.opremote.tv.BuildConfig
import com.opremote.tv.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class OtaUpdateInfo(
    val versionTag: String,
    val buildNumber: Int,
    val downloadUrl: String
)

object OtaUpdater {
    private const val CHANNEL_ID = "op_remote_ota"
    private const val NOTIFICATION_ID = 1001
    const val PREFS_NAME = "op_remote_ota"
    const val PREF_DOWNLOAD_ID = "pending_download_id"
    private const val RELEASES_API =
        "https://api.github.com/repos/sauravultra98/OP-Remote/releases/latest"

    suspend fun checkForUpdate(context: Context): OtaUpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
            }

            if (conn.responseCode != 200) return@withContext null

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "")
            val remoteBuild = parseBuildNumber(tagName)

            if (remoteBuild <= BuildConfig.VERSION_CODE) {
                return@withContext null
            }

            val assets = json.optJSONArray("assets")
            // Never fall back to the GitHub release webpage: it is HTML, not an APK.
            // DownloadManager would otherwise send that page to a browser instead of the installer.
            var apkUrl = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val assetName = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    val contentType = asset.optString("content_type", "")
                    if (
                        assetName.endsWith(".apk", ignoreCase = true) &&
                        url.startsWith("https://github.com/") &&
                        (contentType == "application/vnd.android.package-archive" || contentType.isBlank())
                    ) {
                        apkUrl = url
                        break
                    }
                }
            }

            // A release without an APK is not an installable update.
            if (apkUrl.isBlank()) return@withContext null

            val info = OtaUpdateInfo(
                versionTag = tagName,
                buildNumber = remoteBuild,
                downloadUrl = apkUrl
            )
            postUpdateNotification(context, info)
            info
        } catch (_: Exception) {
            null
        }
    }

    fun downloadUpdate(context: Context, info: OtaUpdateInfo): Long {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return -1L
        }

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val fileName = "OP-Remote-${info.versionTag}.apk"
        val request = DownloadManager.Request(Uri.parse(info.downloadUrl))
            .setTitle("OP Remote ${info.versionTag}")
            .setDescription("Downloading update inside OP Remote")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
        val id = manager.enqueue(request)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(PREF_DOWNLOAD_ID, id).apply()
        return id
    }

    private fun parseBuildNumber(tag: String): Int {
        // Supports "v1.0.5" or "v1.0.0-5"
        val lastPart = tag.substringAfterLast('.').substringAfterLast('-')
        return lastPart.toIntOrNull() ?: 0
    }

    private fun postUpdateNotification(context: Context, info: OtaUpdateInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies when a new OP Remote APK is available"
            }
            nm.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("OP Remote Update Available (${info.versionTag})")
            .setContentText("Open OP Remote to download and install the update")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
    }
}
