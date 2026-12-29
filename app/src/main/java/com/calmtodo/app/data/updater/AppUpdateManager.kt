package com.calmtodo.app.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.calmtodo.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class UpdateInfo(
    val versionName: String,
    val tagName: String,
    val downloadUrl: String,
    val releaseNotes: String
)

sealed interface UpdateCheckResult {
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

sealed interface UpdateDownloadEvent {
    data class Progress(val fraction: Float) : UpdateDownloadEvent
    data class Completed(val apkFile: File) : UpdateDownloadEvent
    data class Failed(val message: String) : UpdateDownloadEvent
}

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Nudge-Android/${currentVersion}")
            }

            if (connection.responseCode !in 200..299) {
                return@withContext UpdateCheckResult.Failed("HTTP ${connection.responseCode}")
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            val cleanRemoteVersion = tagName.removePrefix("v").removePrefix("V")
            if (cleanRemoteVersion.isEmpty() || !isNewerVersion(cleanRemoteVersion, currentVersion)) {
                return@withContext UpdateCheckResult.UpToDate
            }

            val apkUrl = selectApkDownloadUrl(json)
                ?: return@withContext UpdateCheckResult.Failed("No APK asset found in latest release")

            UpdateCheckResult.Available(
                UpdateInfo(
                    versionName = cleanRemoteVersion,
                    tagName = tagName,
                    downloadUrl = apkUrl,
                    releaseNotes = json.optString("body").trim()
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Failed(e.localizedMessage ?: "Unable to check for updates")
        } finally {
            connection?.disconnect()
        }
    }

    fun downloadUpdate(downloadUrl: String): Flow<UpdateDownloadEvent> = flow {
        val updatesDir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val targetFile = File(updatesDir, UPDATE_APK_FILE)
        val tempFile = File(updatesDir, "$UPDATE_APK_FILE.part")
        if (tempFile.exists()) tempFile.delete()

        var connection: HttpURLConnection? = null
        try {
            connection = openWithRedirects(downloadUrl)
            if (connection.responseCode !in 200..299) {
                emit(UpdateDownloadEvent.Failed("Download failed (HTTP ${connection.responseCode})"))
                return@flow
            }

            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L
            var lastEmittedPercent = -1

            emit(UpdateDownloadEvent.Progress(0f))
            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            val fraction = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            val percent = (fraction * 100).toInt()
                            if (percent != lastEmittedPercent) {
                                lastEmittedPercent = percent
                                emit(UpdateDownloadEvent.Progress(fraction))
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            emit(UpdateDownloadEvent.Progress(1f))
            emit(UpdateDownloadEvent.Completed(targetFile))
        } catch (e: Exception) {
            tempFile.delete()
            emit(UpdateDownloadEvent.Failed(e.localizedMessage ?: "Download failed"))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    fun canInstallPackages(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun installOrRequestPermission(apkFile: File): Boolean {
        if (!canInstallPackages()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    private fun openWithRedirects(initialUrl: String): HttpURLConnection {
        var url = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "Nudge-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) error("Redirect missing Location header")
                url = location
            } else {
                return conn
            }
        }
        error("Too many redirects while downloading update")
    }

    private fun selectApkDownloadUrl(releaseJson: JSONObject): String? {
        val assets = releaseJson.optJSONArray("assets") ?: return null
        var fallbackApkUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").lowercase()
            val url = asset.optString("browser_download_url")
            if (name.endsWith(".apk") && url.isNotBlank()) {
                if (!name.contains("debug")) return url
                if (fallbackApkUrl == null) fallbackApkUrl = url
            }
        }
        return fallbackApkUrl
    }

    companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/Mugesh490/Nudge/releases/latest"
        const val UPDATE_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        private const val UPDATES_DIR = "updates"
        private const val UPDATE_APK_FILE = "nudge-update.apk"
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val MAX_REDIRECTS = 5

        fun isNewerVersion(remote: String, current: String): Boolean {
            val remoteParts = parseNumericParts(remote)
            val currentParts = parseNumericParts(current)
            if (remoteParts.isEmpty()) return false
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        private fun parseNumericParts(version: String): List<Int> =
            version.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
                .split('.')
                .mapNotNull { it.toIntOrNull() }
    }
}
