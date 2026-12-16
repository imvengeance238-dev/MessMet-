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

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Failed(val reason: String) : UpdateCheckResult
}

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
        private const val RELEASES_HTML_LATEST =
            "https://github.com/imvengeance238-dev/MessMet-/releases/latest"
        private const val RELEASES_ATOM_FEED =
            "https://github.com/imvengeance238-dev/MessMet-/releases.atom"
        private const val FALLBACK_APK_URL =
            "https://github.com/imvengeance238-dev/MessMet-/releases/latest/download/app-release.apk"
        private const val UPDATE_APK_FILENAME = "messmate_update.apk"
    }

    suspend fun checkForUpdateResult(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val apiResult = runCatching {
            val urlWithBust = "$RELEASES_API?t=${System.currentTimeMillis()}"
            val conn = (URL(urlWithBust).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "MessMateAI-Android")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP $code")
                val bodyStr = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(bodyStr)
                val tag = json.optString("tag_name", "").trim().removePrefix("v").removePrefix("V")
                if (tag.isBlank()) error("Missing tag")
                if (compareSemVer(tag, BuildConfig.VERSION_NAME) <= 0) {
                    return@runCatching UpdateCheckResult.UpToDate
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
                val notes = cleanReleaseNotes(rawNotes).ifBlank { fetchRawReleaseNotes(tag) }
                UpdateCheckResult.UpdateAvailable(
                    AppUpdateInfo(latestVersion = tag, downloadUrl = apkUrl, releaseNotes = notes)
                )
            } finally {
                runCatching { conn.disconnect() }
            }
        }

        if (apiResult.isSuccess) {
            return@withContext apiResult.getOrThrow()
        }

        val redirectResult = runCatching {
            val conn = (URL(RELEASES_HTML_LATEST).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = false
                useCaches = false
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "MessMateAI-Android")
            }
            try {
                val loc = conn.getHeaderField("Location").orEmpty()
                val rawTag = loc.substringAfterLast("/tag/", "").trim()
                val cleanVer = rawTag.removePrefix("v").removePrefix("V")
                if (cleanVer.isBlank()) error("No release tag in redirect")
                if (compareSemVer(cleanVer, BuildConfig.VERSION_NAME) <= 0) {
                    UpdateCheckResult.UpToDate
                } else {
                    val directApk = "https://github.com/imvengeance238-dev/MessMet-/releases/download/$rawTag/app-release.apk"
                    val notes = fetchRawReleaseNotes(rawTag)
                    UpdateCheckResult.UpdateAvailable(
                        AppUpdateInfo(latestVersion = cleanVer, downloadUrl = directApk, releaseNotes = notes)
                    )
                }
            } finally {
                runCatching { conn.disconnect() }
            }
        }

        if (redirectResult.isSuccess) {
            return@withContext redirectResult.getOrThrow()
        }

        val atomResult = runCatching {
            val conn = (URL("$RELEASES_ATOM_FEED?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "MessMateAI-Android")
            }
            try {
                if (conn.responseCode !in 200..299) error("Atom HTTP ${conn.responseCode}")
                val xml = conn.inputStream.bufferedReader().use { it.readText() }
                val match = Regex("""<id>tag:github\.com,2008:Repository/\d+/([^<]+)</id>""").find(xml)
                    ?: Regex("""/releases/tag/([^"'<\s]+)""").find(xml)
                val rawTag = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val cleanVer = rawTag.removePrefix("v").removePrefix("V")
                if (cleanVer.isBlank()) error("No release tag in Atom feed")
                if (compareSemVer(cleanVer, BuildConfig.VERSION_NAME) <= 0) {
                    UpdateCheckResult.UpToDate
                } else {
                    val directApk = "https://github.com/imvengeance238-dev/MessMet-/releases/download/$rawTag/app-release.apk"
                    val atomNotes = extractAtomEntryNotes(xml)
                    val notes = atomNotes.ifBlank { fetchRawReleaseNotes(rawTag) }
                    UpdateCheckResult.UpdateAvailable(
                        AppUpdateInfo(latestVersion = cleanVer, downloadUrl = directApk, releaseNotes = notes)
                    )
                }
            } finally {
                runCatching { conn.disconnect() }
            }
        }

        atomResult.getOrElse { err ->
            UpdateCheckResult.Failed(err.localizedMessage ?: "আপডেট সার্ভারের সাথে সংযোগ হয়নি।")
        }
    }


    private fun cleanReleaseNotes(raw: String): String {
        return raw.lines()
            .map { line ->
                line.replace("**", "")
                    .replace("`", "")
                    .replace(Regex("""^#{1,6}\s*"""), "")
                    .trim()
            }
            .filter { line ->
                line.isNotBlank() &&
                    !line.equals("Highlights", ignoreCase = true) &&
                    !line.equals("What's Changed", ignoreCase = true) &&
                    !line.contains("Full Changelog", ignoreCase = true) &&
                    !line.contains("http://", ignoreCase = true) &&
                    !line.contains("https://", ignoreCase = true) &&
                    !line.contains("SHA-256", ignoreCase = true) &&
                    !line.contains("Direct download", ignoreCase = true) &&
                    !line.contains("Signing cert", ignoreCase = true) &&
                    !line.startsWith("Signed release APK", ignoreCase = true)
            }
            .take(6)
            .joinToString("\n")
    }

    private fun extractAtomEntryNotes(xml: String): String {
        val entry = Regex("""<entry>([\s\S]*?)</entry>""").find(xml)?.groupValues?.getOrNull(1).orEmpty()
        val content = Regex("""<content[^>]*>([\s\S]*?)</content>""").find(entry)?.groupValues?.getOrNull(1).orEmpty()
        if (content.isBlank()) return ""
        val decoded = content
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(p|li|h[1-6]|div)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "• ")
            .replace(Regex("<[^>]+>"), "")
        return cleanReleaseNotes(decoded)
    }

    private fun fetchRawReleaseNotes(tagOrRef: String): String {
        val refs = listOf(tagOrRef, "main").distinct()
        for (ref in refs) {
            val res = runCatching {
                val url = "https://raw.githubusercontent.com/imvengeance238-dev/MessMet-/$ref/RELEASE_NOTES.txt?t=${System.currentTimeMillis()}"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    useCaches = false
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("User-Agent", "MessMateAI-Android")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        cleanReleaseNotes(conn.inputStream.bufferedReader().use { it.readText() })
                    } else ""
                } finally {
                    runCatching { conn.disconnect() }
                }
            }.getOrNull()
            if (!res.isNullOrBlank()) return res
        }
        return ""
    }

    suspend fun checkForUpdate(): AppUpdateInfo? =
        (checkForUpdateResult() as? UpdateCheckResult.UpdateAvailable)?.info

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
                    useCaches = false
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
