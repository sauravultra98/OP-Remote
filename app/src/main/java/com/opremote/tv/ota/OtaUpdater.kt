package com.opremote.tv.ota

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.opremote.tv.BuildConfig
import com.opremote.tv.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class OtaUpdateInfo(
    val versionTag: String,
    val buildNumber: Int,
    val downloadUrl: String
)

object OtaUpdater {
    const val ACTION_INSTALL_STATUS = "com.opremote.tv.OTA_INSTALL_STATUS"
    private const val CHANNEL_ID = "op_remote_ota"
    private const val NOTIFICATION_ID = 1001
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

    suspend fun downloadAndInstallUpdate(
        context: Context,
        info: OtaUpdateInfo,
        onProgress: (percent: Int, label: String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            onError("Allow 'Install unknown apps' for OP Remote, then tap Install Update again.")
            return
        }

        val apkFile = File(context.cacheDir, "op_remote_update.apk")

        val success = withContext(Dispatchers.IO) {
            try {
                if (apkFile.exists()) apkFile.delete()

                var currentUrl = info.downloadUrl
                var conn: HttpURLConnection
                var redirects = 0
                while (true) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 15000
                        readTimeout = 30000
                    }
                    val code = conn.responseCode
                    if (code in 300..399 && redirects < 6) {
                        val location = conn.getHeaderField("Location") ?: break
                        conn.disconnect()
                        currentUrl = location
                        redirects++
                    } else {
                        break
                    }
                }

                if (conn.responseCode != 200) {
                    return@withContext false
                }

                val totalBytes = conn.contentLength.toLong()
                var downloaded = 0L
                var lastPct = -1

                conn.inputStream.use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buffer = ByteArray(16384)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    val dlMb = String.format("%.1f", downloaded / (1024f * 1024f))
                                    val totalMb = String.format("%.1f", totalBytes / (1024f * 1024f))
                                    withContext(Dispatchers.Main) {
                                        onProgress(pct, "$pct% ($dlMb / $totalMb MB)")
                                    }
                                }
                            }
                        }
                    }
                }
                true
            } catch (_: Exception) {
                false
            }
        }

        if (!success || !apkFile.exists() || apkFile.length() == 0L) {
            onError("Download failed. Please check your connection and retry.")
            return
        }

        try {
            withContext(Dispatchers.IO) {
                val installer = context.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(
                    PackageInstaller.SessionParams.MODE_FULL_INSTALL
                ).apply {
                    setAppPackageName(context.packageName)
                }
                val sessionId = installer.createSession(params)
                installer.openSession(sessionId).use { session ->
                    session.openWrite("base.apk", 0, apkFile.length()).use { out ->
                        FileInputStream(apkFile).use { input ->
                            input.copyTo(out)
                        }
                        session.fsync(out)
                    }
                    val callbackIntent = Intent(context, MainActivity::class.java).apply {
                        action = ACTION_INSTALL_STATUS
                    }
                    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                    } else {
                        PendingIntent.FLAG_UPDATE_CURRENT
                    }
                    val statusIntent = PendingIntent.getActivity(context, sessionId, callbackIntent, flags)
                    session.commit(statusIntent.intentSender)
                }
            }
        } catch (e: Exception) {
            onError("Installer error: ${e.message ?: "unknown error"}")
        }
    }

    private fun parseBuildNumber(tag: String): Int {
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
            .setContentText("Tap to open OP Remote and install the update")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
    }
}
