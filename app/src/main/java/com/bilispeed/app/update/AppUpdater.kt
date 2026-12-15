package com.bilispeed.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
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
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_REDIRECTS = 6

    suspend fun checkForUpdate(
        source: String,
        proxyPrefix: String,
        currentVersionName: String,
        currentVersionCode: Int
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val endpoint = UpdateParser.resolveEndpoint(source)
            ?: return@withContext UpdateCheckResult.NotConfigured

        try {
            val json = fetchText(endpoint.url)
            val release = when (endpoint.type) {
                UpdateSourceType.GITHUB_RELEASES -> UpdateParser.parseGitHubReleaseJson(json, proxyPrefix)
                UpdateSourceType.CUSTOM_JSON -> UpdateParser.parseCustomManifestJson(json, proxyPrefix)
            } ?: return@withContext UpdateCheckResult.Error("更新信息中未找到可下载的 APK 文件")

            val hasUpdate = UpdateParser.isNewerVersion(
                remoteVersionName = release.versionName,
                remoteVersionCode = release.versionCode,
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode
            )

            if (hasUpdate) {
                UpdateCheckResult.UpdateAvailable(release)
            } else {
                UpdateCheckResult.UpToDate(release.versionName)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "检查更新失败，请检查网络或更新源地址")
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous cached APKs to avoid wasting storage
        updatesDir.listFiles()?.forEach { it.delete() }

        val safeVer = release.versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val tempFile = File(updatesDir, "BiliSpeed-$safeVer.apk.part")
        val finalFile = File(updatesDir, "BiliSpeed-$safeVer.apk")

        val connection = openConnectionFollowingRedirects(release.apkUrl)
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

            if (!isValidApkZip(tempFile)) {
                tempFile.delete()
                throw IOException("下载的文件不是有效的 APK 安装包（可能被代理拦截或链接失效）")
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(finalFile.length(), finalFile.length())
            finalFile
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        } finally {
            connection.disconnect()
        }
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

    private fun fetchText(urlString: String): String {
        val connection = openConnectionFollowingRedirects(urlString)
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val hint = if (code == 404) "（未找到 Release 或仓库地址有误）" else ""
                throw IOException("请求失败 HTTP $code$hint")
            }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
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
