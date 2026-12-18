package com.bilispeed.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val latestVersion: String) : UpdateCheckResult()
    data object NotConfigured : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

data class DownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long = 0L,
    val activeHost: String = "",
    val statusHint: String = ""
)

object AppUpdater {
    private const val CHECK_CONNECT_TIMEOUT_MS = 4_500
    private const val CHECK_READ_TIMEOUT_MS = 6_000
    private const val PROBE_CONNECT_TIMEOUT_MS = 3_200
    private const val PROBE_READ_TIMEOUT_MS = 3_500
    private const val PROBE_OVERALL_CAP_MS = 4_200L
    private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 5_500
    private const val DOWNLOAD_READ_TIMEOUT_MS = 8_500
    private const val SLOW_SPEED_THRESHOLD_BPS = 45L * 1024L // 45 KB/s
    private const val SLOW_STALL_LIMIT_MS = 5_000L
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

        // Race the top 4 mirror candidates concurrently so the fastest healthy node wins immediately
        val fastBatch = candidates.take(4)
        val fastRelease = raceCheckBatch(fastBatch)
        if (fastRelease != null) {
            return@withContext evaluateRelease(fastRelease, currentVersionName, currentVersionCode)
        }

        // Sequential fallback through remaining candidates (direct / GitHub API)
        for ((url, type) in candidates.drop(fastBatch.size)) {
            currentCoroutineContext().ensureActive()
            try {
                val json = fetchText(url)
                val release = parseRelease(json, type)
                if (release != null) {
                    return@withContext evaluateRelease(release, currentVersionName, currentVersionCode)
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
        onProgress: (DownloadProgress) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { it.delete() }

        val safeVer = release.versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val tempFile = File(updatesDir, "BiliSpeed-$safeVer.apk.part")
        val finalFile = File(updatesDir, "BiliSpeed-$safeVer.apk")

        val rawCandidates = UpdateParser.buildDownloadCandidates(release.apkUrl, customProxyPrefix)

        onProgress(
            DownloadProgress(
                downloadedBytes = 0L,
                totalBytes = -1L,
                statusHint = "正在并发测速，自动优选最快下载线路..."
            )
        )

        val orderedCandidates = rankDownloadCandidates(rawCandidates, hasCustomProxy = customProxyPrefix.isNotBlank())
        var lastError: Exception? = null

        for ((idx, candidateUrl) in orderedCandidates.withIndex()) {
            currentCoroutineContext().ensureActive()
            val hasFallback = idx < orderedCandidates.lastIndex
            val host = UpdateParser.extractHostLabel(candidateUrl)
            onProgress(
                DownloadProgress(
                    downloadedBytes = 0L,
                    totalBytes = -1L,
                    activeHost = host,
                    statusHint = if (idx == 0) "已选定最快线路：$host" else "切换高速备用线路：$host"
                )
            )
            try {
                downloadSingleUrl(
                    urlString = candidateUrl,
                    hostLabel = host,
                    tempFile = tempFile,
                    abortOnSlowSpeed = hasFallback,
                    onProgress = onProgress
                )
                if (!isValidApkZip(tempFile)) {
                    tempFile.delete()
                    throw IOException("当前线路返回的不是有效 APK，切换下一条线路")
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
                val finalSize = finalFile.length()
                onProgress(
                    DownloadProgress(
                        downloadedBytes = finalSize,
                        totalBytes = finalSize,
                        activeHost = host,
                        statusHint = "下载完成"
                    )
                )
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

    fun openExternalDownload(context: Context, release: ReleaseInfo, customProxyPrefix: String = "") {
        val bestUrl = UpdateParser.buildDownloadCandidates(release.apkUrl, customProxyPrefix)
            .firstOrNull() ?: release.apkUrl
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(bestUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private suspend fun raceCheckBatch(
        batch: List<Pair<String, UpdateSourceType>>
    ): ReleaseInfo? = coroutineScope {
        if (batch.isEmpty()) return@coroutineScope null
        val channel = Channel<ReleaseInfo?>(batch.size)
        val jobs = batch.map { (url, type) ->
            launch(Dispatchers.IO) {
                val parsed = try {
                    parseRelease(fetchText(url), type)
                } catch (_: Exception) {
                    null
                }
                channel.trySend(parsed)
            }
        }

        var winner: ReleaseInfo? = null
        repeat(batch.size) {
            val res = channel.receive()
            if (res != null && winner == null) {
                winner = res
                jobs.forEach { it.cancel() }
                return@coroutineScope winner
            }
        }
        null
    }

    private data class MirrorProbeResult(
        val url: String,
        val bytesPerSec: Long
    )

    /**
     * Concurrently probes candidate mirrors with a small 64 KB Range request and returns
     * candidates sorted by real measured throughput (fastest live mirror first).
     */
    private suspend fun rankDownloadCandidates(
        candidates: List<String>,
        hasCustomProxy: Boolean
    ): List<String> {
        if (candidates.size <= 1) return candidates
        val pinnedFirst = if (hasCustomProxy) listOf(candidates.first()) else emptyList()
        val toProbe = (if (hasCustomProxy) candidates.drop(1) else candidates).take(5)
        if (toProbe.isEmpty()) return candidates

        // Collect completed probes incrementally so 1 stalled mirror never discards fast results on timeout
        val collected = Collections.synchronizedList(mutableListOf<MirrorProbeResult>())
        withTimeoutOrNull(PROBE_OVERALL_CAP_MS) {
            coroutineScope {
                toProbe.forEach { url ->
                    launch(Dispatchers.IO) {
                        probeMirrorThroughput(url)?.let { collected.add(it) }
                    }
                }
            }
        }
        val scored = synchronized(collected) { collected.toList() }

        val sortedFast = scored
            .sortedByDescending { it.bytesPerSec }
            .map { it.url }

        val merged = LinkedHashSet<String>()
        merged.addAll(pinnedFirst)
        merged.addAll(sortedFast)
        merged.addAll(candidates)
        return merged.toList()
    }

    private fun probeMirrorThroughput(urlString: String): MirrorProbeResult? {
        var conn: HttpURLConnection? = null
        return try {
            val startNs = System.nanoTime()
            conn = openConnectionFollowingRedirects(
                initialUrl = urlString,
                connectTimeoutMs = PROBE_CONNECT_TIMEOUT_MS,
                readTimeoutMs = PROBE_READ_TIMEOUT_MS,
                extraHeaders = mapOf("Range" to "bytes=0-65535")
            )
            val code = conn.responseCode
            if (code !in 200..299 && code != 206) return null

            val buf = ByteArray(16 * 1024)
            var total = 0L
            conn.inputStream.use { input ->
                val deadlineMs = System.currentTimeMillis() + 1_800L
                while (total < 65_536L && System.currentTimeMillis() < deadlineMs) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    if (total == 0L && read >= 4) {
                        // Reject HTML error / rate-limit pages immediately
                        if (buf[0] != 0x50.toByte() || buf[1] != 0x4B.toByte()) {
                            return null
                        }
                    }
                    total += read
                }
            }
            if (total < 4 * 1024) return null
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            val bps = (total * 1000L) / elapsedMs
            MirrorProbeResult(url = urlString, bytesPerSec = bps)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun evaluateRelease(
        release: ReleaseInfo,
        currentVersionName: String,
        currentVersionCode: Int
    ): UpdateCheckResult {
        val hasUpdate = UpdateParser.isNewerVersion(
            remoteVersionName = release.versionName,
            remoteVersionCode = release.versionCode,
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode
        )
        return if (hasUpdate) {
            UpdateCheckResult.UpdateAvailable(release)
        } else {
            UpdateCheckResult.UpToDate(release.versionName)
        }
    }

    private fun parseRelease(json: String, type: UpdateSourceType): ReleaseInfo? = when (type) {
        UpdateSourceType.GITHUB_RELEASES -> UpdateParser.parseGitHubReleaseJson(json)
        UpdateSourceType.CUSTOM_JSON -> UpdateParser.parseCustomManifestJson(json)
    }

    private suspend fun downloadSingleUrl(
        urlString: String,
        hostLabel: String,
        tempFile: File,
        abortOnSlowSpeed: Boolean,
        onProgress: (DownloadProgress) -> Unit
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
            var windowStartMs = System.currentTimeMillis()
            var windowStartBytes = 0L
            var currentSpeedBps = 0L
            var slowSinceMs = 0L
            var lastReportMs = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        if (downloadedBytes == 0L && read >= 4) {
                            if (buffer[0] != 0x50.toByte() || buffer[1] != 0x4B.toByte()) {
                                throw IOException("当前线路返回内容异常，切换下一条线路")
                            }
                        }
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        val nowMs = System.currentTimeMillis()
                        val windowElapsed = nowMs - windowStartMs
                        if (windowElapsed >= 700L) {
                            val deltaBytes = downloadedBytes - windowStartBytes
                            currentSpeedBps = (deltaBytes * 1000L) / windowElapsed.coerceAtLeast(1L)
                            windowStartMs = nowMs
                            windowStartBytes = downloadedBytes

                            if (abortOnSlowSpeed && (totalBytes <= 0L || downloadedBytes < totalBytes)) {
                                if (currentSpeedBps < SLOW_SPEED_THRESHOLD_BPS) {
                                    if (slowSinceMs == 0L) {
                                        slowSinceMs = nowMs
                                    } else if (nowMs - slowSinceMs >= SLOW_STALL_LIMIT_MS) {
                                        throw IOException("线路 $hostLabel 速度过慢，正在切换更快线路")
                                    }
                                } else {
                                    slowSinceMs = 0L
                                }
                            }
                        }

                        if (nowMs - lastReportMs >= 250L || (totalBytes > 0 && downloadedBytes == totalBytes)) {
                            lastReportMs = nowMs
                            onProgress(
                                DownloadProgress(
                                    downloadedBytes = downloadedBytes,
                                    totalBytes = totalBytes,
                                    speedBytesPerSec = currentSpeedBps,
                                    activeHost = hostLabel
                                )
                            )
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
        readTimeoutMs: Int,
        extraHeaders: Map<String, String> = emptyMap()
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
                extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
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
