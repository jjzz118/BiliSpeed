package com.bilispeed.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val latestVersion: String) : UpdateCheckResult()
    data object NotConfigured : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdater {
    private const val CHECK_CONNECT_TIMEOUT_MS = 7_000
    private const val CHECK_READ_TIMEOUT_MS = 10_000
    private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 10_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 20_000
    private const val MAX_REDIRECTS = 6

    suspend fun checkForUpdate(
        source: String,
        proxyPrefix: String,
        currentVersionName: String,
        currentVersionCode: Int
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val endpoint = UpdateParser.resolveEndpoint(source)
            ?: return@withContext UpdateCheckResult.NotConfigured

        val candidates = UpdateParser.buildCheckCandidates(endpoint, proxyPrefix)
        var lastError: String? = null

        for ((url, type) in candidates) {
            currentCoroutineContext().ensureActive()
            try {
                val json = fetchText(url)
                val release = when (type) {
                    UpdateSourceType.GITHUB_RELEASES -> UpdateParser.parseGitHubReleaseJson(json)
                    UpdateSourceType.CUSTOM_JSON -> UpdateParser.parseCustomManifestJson(json)
                }
                if (release != null) {
                    val hasUpdate = UpdateParser.isNewerVersion(
                        remoteVersionName = release.versionName,
                        remoteVersionCode = release.versionCode,
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode
                    )
                    return@withContext if (hasUpdate) {
                        UpdateCheckResult.UpdateAvailable(release)
                    } else {
                        UpdateCheckResult.UpToDate(release.versionName)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.message ?: e.javaClass.simpleName
            }
        }

        UpdateCheckResult.Error(lastError ?: "所有更新线路均连接失败，请稍后重试")
    }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        customProxyPrefix: String = "",
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { it.delete() }

        val safeVer = release.versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val tempFile = File(updatesDir, "BiliSpeed-$safeVer.apk.part")
        val finalFile = File(updatesDir, "BiliSpeed-$safeVer.apk")

        val candidates = UpdateParser.buildDownloadCandidates(release.apkUrl, customProxyPrefix)
        var lastError: Exception? = null

        for (candidateUrl in candidates) {
            currentCoroutineContext().ensureActive()
            try {
                downloadSingleUrl(candidateUrl, tempFile, onProgress)
                if (!isValidApkZip(tempFile)) {
                    tempFile.delete()
                    throw IOException("当前线路返回的不是有效 APK，切换下一条线路")
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(finalFile.length(), finalFile.length())
                return@withContext finalFile
            } catch (e: CancellationException) {
                tempFile.delete()
                throw e
            } catch (e: Exception) {
                tempFile.delete()
                lastError = e
            }
        }

        throw IOException(lastError?.message ?: "所有下载线路均失败，请检查网络后重试", lastError)
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun installApk(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private suspend fun downloadSingleUrl(
        urlString: String,
        tempFile: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ) {
        val connection = openConnectionFollowingRedirects(
            initialUrl = urlString,
            connectTimeoutMs = DOWNLOAD_CONNECT_TIMEOUT_MS,
            readTimeoutMs = DOWNLOAD_READ_TIMEOUT_MS
        )
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("下载失败（HTTP $code）")
            }

            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L
            var lastReportedBytes = -1L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (downloadedBytes - lastReportedBytes >= 64 * 1024 || downloadedBytes == totalBytes) {
                            lastReportedBytes = downloadedBytes
                            onProgress(downloadedBytes, totalBytes)
                        }
                    }
                    output.flush()
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchText(urlString: String): String {
        val connection = openConnectionFollowingRedirects(
            initialUrl = urlString,
            connectTimeoutMs = CHECK_CONNECT_TIMEOUT_MS,
            readTimeoutMs = CHECK_READ_TIMEOUT_MS
        )
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code")
            }
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val trimmed = text.trimStart()
            if (!trimmed.startsWith("{")) {
                throw IOException("返回的不是 JSON 格式")
            }
            return text
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(
        initialUrl: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                requestMethod = "GET"
                setRequestProperty("User-Agent", "BiliSpeed-Android-Updater")
                setRequestProperty("Accept", "application/vnd.github+json, application/json, */*")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("重定向缺少目标地址")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IOException("重定向次数过多")
    }

    private fun isValidApkZip(file: File): Boolean {
        if (!file.exists() || file.length() < 1024) return false
        val header = ByteArray(4)
        file.inputStream().use { input ->
            if (input.read(header) < 4) return false
        }
        return header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
    }
}
