package com.messmate.ai.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.messmate.ai.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class AppUpdateInfo(
    val latestVersion: String,
    val downloadUrl: String,
    val releaseNotes: String
)

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progressPercent: Int) : UpdateDownloadState
    data object ReadyToInstall : UpdateDownloadState
    data class PermissionRequired(val message: String) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _downloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val downloadState: StateFlow<UpdateDownloadState> = _downloadState.asStateFlow()

    companion object {
        private const val RELEASES_API =
            "https://api.github.com/repos/imvengeance238-dev/MessMet-/releases/latest"
        private const val FALLBACK_APK_URL =
            "https://github.com/imvengeance238-dev/MessMet-/releases/latest/download/app-release.apk"
        private const val UPDATE_APK_FILENAME = "messmate_update.apk"
    }

    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MessMateAI-Android")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val bodyStr = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(bodyStr)
                val tag = json.optString("tag_name", "").trim().removePrefix("v").removePrefix("V")
                if (tag.isBlank() || compareSemVer(tag, BuildConfig.VERSION_NAME) <= 0) {
                    return@runCatching null
                }

                var apkUrl = FALLBACK_APK_URL
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        val url = asset.optString("browser_download_url", "")
                        if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                            apkUrl = url
                            break
                        }
                    }
                }
                val rawNotes = json.optString("body", "").trim()
                val notes = rawNotes.lines()
                    .map { it.replace("**", "").replace("`", "").trim() }
                    .filter { line ->
                        line.isNotBlank() &&
                            !line.contains("http://", ignoreCase = true) &&
                            !line.contains("https://", ignoreCase = true) &&
                            !line.contains("SHA-256", ignoreCase = true) &&
                            !line.contains("Direct download", ignoreCase = true) &&
                            !line.contains("Signing cert", ignoreCase = true) &&
                            !line.startsWith("Signed release APK", ignoreCase = true)
                    }
                    .take(3)
                    .joinToString("\n")
                AppUpdateInfo(latestVersion = tag, downloadUrl = apkUrl, releaseNotes = notes)
            } finally {
                runCatching { conn.disconnect() }
            }
        }.getOrNull()
    }

    suspend fun downloadAndInstall(update: AppUpdateInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _downloadState.value = UpdateDownloadState.PermissionRequired(
                "আপডেট ইনস্টল করতে Settings থেকে 'Allow from this source' চালু করে ফিরে আসুন।"
            )
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(intent)
            }
            return
        }

        val cachedFile = File(context.cacheDir, UPDATE_APK_FILENAME)
        if (_downloadState.value is UpdateDownloadState.ReadyToInstall && cachedFile.exists() && cachedFile.length() > 0L) {
            runCatching { launchApkInstaller(cachedFile) }.onFailure { e ->
                _downloadState.value = UpdateDownloadState.Error(
                    e.localizedMessage ?: "আপডেট ইনস্টলার খোলা যায়নি, আবার চেষ্টা করুন।"
                )
            }
            return
        }

        withContext(Dispatchers.IO) {
            runCatching {
                _downloadState.value = UpdateDownloadState.Downloading(0)
                if (cachedFile.exists()) cachedFile.delete()

                val conn = (URL(update.downloadUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "MessMateAI-Android")
                }
                try {
                    if (conn.responseCode !in 200..299) {
                        error("Download failed (HTTP ${conn.responseCode})")
                    }
                    val totalBytes = conn.contentLengthLong
                    var downloaded = 0L
                    var lastPct = -1

                    conn.inputStream.use { input ->
                        FileOutputStream(cachedFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                downloaded += read
                                val pct = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                if (pct != lastPct) {
                                    lastPct = pct
                                    _downloadState.value = UpdateDownloadState.Downloading(pct)
                                }
                            }
                        }
                    }
                } finally {
                    runCatching { conn.disconnect() }
                }
                _downloadState.value = UpdateDownloadState.ReadyToInstall
                launchApkInstaller(cachedFile)
            }.onFailure { e ->
                _downloadState.value = UpdateDownloadState.Error(
                    e.localizedMessage ?: "আপডেট ডাউনলোড করা যায়নি, আবার চেষ্টা করুন।"
                )
            }
        }
    }

    private fun launchApkInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    private fun compareSemVer(remote: String, local: String): Int {
        val rParts = remote.split(".", "-", "+").mapNotNull { it.toIntOrNull() }
        val lParts = local.split(".", "-", "+").mapNotNull { it.toIntOrNull() }
        val max = maxOf(rParts.size, lParts.size)
        for (i in 0 until max) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}
