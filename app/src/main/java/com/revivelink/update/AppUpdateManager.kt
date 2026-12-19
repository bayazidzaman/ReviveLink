package com.revivelink.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.revivelink.BuildConfig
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

data class ReleaseInfo(
    val versionName: String,
    val appApkUrl: String?,
    val hostApkUrl: String?,
    val releaseUrl: String
)

sealed class UpdateState {
    object Idle : UpdateState()
    object Checking : UpdateState()
    object UpToDate : UpdateState()
    data class Available(val info: ReleaseInfo) : UpdateState()
    data class Downloading(val progressPercent: Int) : UpdateState()
    data class ReadyToInstall(val apkFile: File, val info: ReleaseInfo) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

class AppUpdateManager(private val context: Context) {

    companion object {
        private const val TAG = "AppUpdateManager"
        private const val LATEST_RELEASE_API = "https://api.github.com/repos/bayazidzaman/revivelink/releases/latest"
        private const val LATEST_RELEASE_WEB = "https://github.com/bayazidzaman/revivelink/releases/latest"
        private const val RELEASES_BASE_URL = "https://github.com/bayazidzaman/revivelink/releases"
        private const val PREFS_NAME = "ReviveLinkPrefs"
        private const val KEY_LAST_CHECK_TIME = "update_last_check_ms"
        private const val KEY_ETAG = "update_etag"
        private const val KEY_DISMISSED_VERSION = "update_dismissed_version"
        private const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 hours

        /**
         * Pure semantic version comparison (e.g. "1.3.1" vs "v1.4.0").
         */
        fun isNewerVersion(current: String, latest: String): Boolean {
            val curParts = parseVersionParts(current)
            val latParts = parseVersionParts(latest)
            val maxLen = maxOf(curParts.size, latParts.size)
            for (i in 0 until maxLen) {
                val c = curParts.getOrElse(i) { 0 }
                val l = latParts.getOrElse(i) { 0 }
                if (l > c) return true
                if (l < c) return false
            }
            return false
        }

        private fun parseVersionParts(version: String): List<Int> {
            return version.trim()
                .removePrefix("v")
                .removePrefix("V")
                .split(".", "-", "+")
                .takeWhile { it.all { ch -> ch.isDigit() } && it.isNotEmpty() }
                .map { it.toInt() }
        }
    }

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    fun dismissVersion(version: String) {
        prefs.edit().putString(KEY_DISMISSED_VERSION, version).apply()
        _state.value = UpdateState.Idle
    }

    fun resetState() {
        _state.value = UpdateState.Idle
    }

    suspend fun checkForUpdates(force: Boolean = false) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val lastCheck = prefs.getLong(KEY_LAST_CHECK_TIME, 0L)
        if (!force && (now - lastCheck) < CHECK_INTERVAL_MS) {
            Log.d(TAG, "Skipping auto update check; last check was less than 24h ago.")
            return@withContext
        }

        if (force) {
            _state.value = UpdateState.Checking
        }

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "ReviveLink-Android/${BuildConfig.VERSION_NAME}")
                val savedEtag = prefs.getString(KEY_ETAG, null)
                if (!force && !savedEtag.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", savedEtag)
                }
            }

            val code = conn.responseCode
            prefs.edit().putLong(KEY_LAST_CHECK_TIME, now).apply()

            if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                Log.d(TAG, "GitHub release unchanged (304 Not Modified).")
                if (force) _state.value = UpdateState.UpToDate
                return@withContext
            }

            if (code == 403 || code == 429) {
                Log.w(TAG, "GitHub API rate-limited (HTTP $code); falling back to web redirect.")
                conn.disconnect()
                conn = null
                checkLatestViaWebRedirect(force)
                return@withContext
            }

            if (code !in 200..299) {
                if (force) {
                    _state.value = UpdateState.Error("Could not check updates (HTTP $code)")
                }
                return@withContext
            }

            conn.getHeaderField("ETag")?.let { etag ->
                prefs.edit().putString(KEY_ETAG, etag).apply()
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val htmlUrl = json.optString("html_url", RELEASES_BASE_URL)
            val assets = json.optJSONArray("assets")

            var appApkUrl: String? = null
            var hostApkUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        if (name.contains("Host", ignoreCase = true)) {
                            hostApkUrl = url
                        } else {
                            appApkUrl = url
                        }
                    }
                }
            }

            applyLatestRelease(
                tagName = tagName,
                appApkUrl = appApkUrl,
                hostApkUrl = hostApkUrl,
                releaseUrl = htmlUrl,
                force = force
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Update check failed: ${t.message}")
            if (force) {
                _state.value = UpdateState.Error("Unable to reach GitHub. Try again later.")
            }
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Fallback for GitHub REST API unauthenticated rate limits (HTTP 403/429 on shared IPs).
     * Follows the public /releases/latest redirect header without consuming API quota.
     */
    private fun checkLatestViaWebRedirect(force: Boolean) {
        var webConn: HttpURLConnection? = null
        try {
            webConn = (URL(LATEST_RELEASE_WEB).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "ReviveLink-Android/${BuildConfig.VERSION_NAME}")
            }

            val code = webConn.responseCode
            val location = webConn.getHeaderField("Location").orEmpty()
            val tagMarker = "/releases/tag/"
            val tagIndex = location.indexOf(tagMarker)

            if (code !in 300..399 || tagIndex == -1) {
                if (force) {
                    _state.value = UpdateState.Error("Could not check updates (HTTP $code)")
                }
                return
            }

            val tagName = location.substring(tagIndex + tagMarker.length).trim().substringBefore("?").substringBefore("/")
            val appApkUrl = "$RELEASES_BASE_URL/download/$tagName/ReviveLink-$tagName.apk"
            val hostApkUrl = "$RELEASES_BASE_URL/download/$tagName/ReviveLink-Host-$tagName.apk"

            applyLatestRelease(
                tagName = tagName,
                appApkUrl = appApkUrl,
                hostApkUrl = hostApkUrl,
                releaseUrl = location,
                force = force
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Fallback web redirect check failed: ${t.message}")
            if (force) {
                _state.value = UpdateState.Error("Unable to reach GitHub. Try again later.")
            }
        } finally {
            webConn?.disconnect()
        }
    }

    private fun applyLatestRelease(
        tagName: String,
        appApkUrl: String?,
        hostApkUrl: String?,
        releaseUrl: String,
        force: Boolean
    ) {
        val currentVersion = BuildConfig.VERSION_NAME
        val dismissed = prefs.getString(KEY_DISMISSED_VERSION, null)
        if (tagName.isNotEmpty() && isNewerVersion(currentVersion, tagName)) {
            if (force || dismissed != tagName) {
                _state.value = UpdateState.Available(
                    ReleaseInfo(
                        versionName = tagName,
                        appApkUrl = appApkUrl,
                        hostApkUrl = hostApkUrl,
                        releaseUrl = releaseUrl
                    )
                )
            }
        } else if (force) {
            _state.value = UpdateState.UpToDate
        }
    }

    suspend fun downloadUpdate(info: ReleaseInfo) = withContext(Dispatchers.IO) {
        val urlStr = info.appApkUrl
        if (urlStr.isNullOrBlank()) {
            _state.value = UpdateState.Error("APK download link missing in release.")
            return@withContext
        }

        _state.value = UpdateState.Downloading(0)
        var conn: HttpURLConnection? = null
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "ReviveLink-${info.versionName.removePrefix("v")}.apk")

            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "ReviveLink-Android/${BuildConfig.VERSION_NAME}")
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: -1L
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    var lastPercent = -1
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            val pct = ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                _state.value = UpdateState.Downloading(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }

            _state.value = UpdateState.ReadyToInstall(outFile, info)
        } catch (t: Throwable) {
            Log.e(TAG, "APK download failed", t)
            _state.value = UpdateState.Error("Download failed: ${t.message ?: "Network error"}")
        } finally {
            conn?.disconnect()
        }
    }

    fun launchInstaller(apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}
