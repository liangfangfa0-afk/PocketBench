package com.ljj.PocketBench.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.ljj.PocketBench.catalog.AppUpdateCatalogSpec
import com.ljj.PocketBench.catalog.CloudCatalogStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val title: String,
    val changelog: String,
    val apkUrls: List<String>,
    val apkSize: Long,
    val apkSha256: String,
    val allowReinstall: Boolean,
)

data class AppUpdateCheck(
    val info: AppUpdateInfo?,
    val error: String = "",
)

data class AppDownloadResult(
    val file: File?,
    val error: String = "",
)

data class CachedUpdatePackage(
    val file: File,
    val size: Long,
    val versionCode: Long,
)

data class AppInstallResult(
    val started: Boolean,
    val error: String = "",
)

object AppUpdateRepository {
    private const val MAX_APK_BYTES = 200L * 1024L * 1024L

    suspend fun fetch(context: Context): AppUpdateCheck = withContext(Dispatchers.IO) {
        val result = runCatching {
            CloudCatalogStore.sync(context.applicationContext, AppUpdateCatalogSpec, force = true)
        }.getOrNull()
        val payload = result?.payload
        if (payload == null || payload.source == "内置资源") {
            return@withContext AppUpdateCheck(null, result?.error?.ifBlank { "云端更新清单不可用" } ?: "云端更新清单不可用")
        }
        val json = payload.parsed
        val info = runCatching { parseInfo(json) }.getOrNull()
        AppUpdateCheck(info, if (info == null) "云端更新清单格式错误" else "")
    }

    private fun parseInfo(json: JSONObject): AppUpdateInfo {
        val urls = buildList {
            val array = json.optJSONArray("apk_urls") ?: error("缺少安装包地址")
            for (index in 0 until array.length()) {
                add(array.optString(index).trim())
            }
        }.filter { it.startsWith("https://") }
        require(urls.isNotEmpty()) { "没有可用的安装包地址" }
        val size = json.optLong("apk_size", 0L)
        require(size in 1..MAX_APK_BYTES) { "安装包大小无效" }
        val sha = json.optString("apk_sha256").trim().lowercase()
        require(Regex("[0-9a-f]{64}").matches(sha)) { "SHA-256 无效" }
        val versionCode = json.optLong("version_code", 0L)
        require(versionCode > 0L) { "versionCode 无效" }
        val versionName = json.optString("version_name").trim()
        val changelog = json.optString("changelog").trim()
        require(versionName.isNotBlank() && changelog.isNotBlank()) { "更新信息不完整" }
        return AppUpdateInfo(
            versionCode = versionCode,
            versionName = versionName,
            title = json.optString("title").trim().ifBlank { "PocketBench $versionName" },
            changelog = changelog,
            apkUrls = urls,
            apkSize = size,
            apkSha256 = sha,
            allowReinstall = json.optBoolean("allow_reinstall", false),
        )
    }

    fun currentVersionCode(context: Context): Long =
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        }.getOrDefault(0L)

    fun currentVersionName(context: Context): String =
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "未知" }

    fun cachedUpdatePackage(context: Context): CachedUpdatePackage? {
        val directory = File(context.cacheDir, "updates")
        val files = directory.listFiles { file ->
            file.isFile && file.name.startsWith("PocketBench-") && file.name.endsWith(".apk")
        }.orEmpty()
        val newest = files.maxWithOrNull(compareBy<File> { cachedVersionCode(it.name) }.thenBy { it.lastModified() })
            ?: return null
        return CachedUpdatePackage(
            file = newest,
            size = newest.length(),
            versionCode = cachedVersionCode(newest.name),
        )
    }

    fun deleteCachedUpdatePackages(context: Context): Int {
        val directory = File(context.cacheDir, "updates")
        val files = directory.listFiles { file ->
            file.isFile && file.name.startsWith("PocketBench-") &&
                (file.name.endsWith(".apk") || file.name.endsWith(".apk.part"))
        }.orEmpty()
        var deleted = 0
        files.forEach { file ->
            if (runCatching { file.delete() }.getOrDefault(false)) deleted++
        }
        return deleted
    }

    private fun cachedVersionCode(name: String): Long =
        name.removePrefix("PocketBench-").removeSuffix(".apk").toLongOrNull() ?: 0L

    suspend fun download(
        context: Context,
        info: AppUpdateInfo,
        forceRedownload: Boolean = false,
        onProgress: (Long, Long) -> Unit,
    ): AppDownloadResult = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        val finalFile = File(directory, "PocketBench-${info.versionCode}.apk")
        val partFile = File(directory, "PocketBench-${info.versionCode}.apk.part")
        directory.listFiles()?.forEach { old ->
            if (old.isFile && old.name.startsWith("PocketBench-") && old.name != finalFile.name && old.name != partFile.name) {
                runCatching { old.delete() }
            }
        }

        if (!forceRedownload && finalFile.isFile && finalFile.length() == info.apkSize && sha256(finalFile) == info.apkSha256) {
            onProgress(info.apkSize, info.apkSize)
            return@withContext AppDownloadResult(finalFile)
        }
        finalFile.delete()
        if (forceRedownload) partFile.delete()

        val initialPartLength = if (partFile.isFile) partFile.length() else 0L
        if (initialPartLength >= info.apkSize) {
            if (initialPartLength == info.apkSize && sha256(partFile) == info.apkSha256) {
                if (partFile.renameTo(finalFile)) {
                    onProgress(info.apkSize, info.apkSize)
                    return@withContext AppDownloadResult(finalFile)
                }
            }
            partFile.delete()
        }

        var lastError = ""
        val orderedUrls = runCatching { rankUrls(info.apkUrls) }.getOrDefault(info.apkUrls)
        for (url in orderedUrls) {
            val ok = runCatching {
                downloadOne(url, partFile, info, onProgress)
            }.getOrElse { error ->
                lastError = error.message ?: "下载中断"
                false
            }
            if (ok) break
            if (partFile.isFile && partFile.length() >= info.apkSize && sha256(partFile) != info.apkSha256) {
                partFile.delete()
            }
        }

        if (!partFile.isFile || partFile.length() != info.apkSize) {
            return@withContext AppDownloadResult(null, lastError.ifBlank { "安装包下载不完整" })
        }
        if (sha256(partFile) != info.apkSha256) {
            partFile.delete()
            return@withContext AppDownloadResult(null, "安装包校验失败，已删除损坏文件")
        }
        if (!partFile.renameTo(finalFile)) {
            runCatching { partFile.copyTo(finalFile, overwrite = true) }
            partFile.delete()
        }
        if (!finalFile.isFile || finalFile.length() != info.apkSize || sha256(finalFile) != info.apkSha256) {
            finalFile.delete()
            return@withContext AppDownloadResult(null, "安装包保存失败")
        }
        AppDownloadResult(finalFile)
    }

    private suspend fun rankUrls(urls: List<String>): List<String> {
        if (urls.size <= 1) return urls
        return coroutineScope {
            urls.map { url -> async(Dispatchers.IO) { url to probeUrl(url) } }
                .awaitAll()
                .sortedBy { it.second ?: Long.MAX_VALUE }
                .map { it.first }
        }
    }

    private fun probeUrl(url: String): Long? {
        val started = System.nanoTime()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4_000
            readTimeout = 4_000
            instanceFollowRedirects = true
            useCaches = false
            setRequestProperty("Range", "bytes=0-0")
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "PocketBench/1.0")
        }
        return try {
            val code = connection.responseCode
            if (code in 200..299) (System.nanoTime() - started) / 1_000_000L else null
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadOne(
        url: String,
        partFile: File,
        info: AppUpdateInfo,
        onProgress: (Long, Long) -> Unit,
    ): Boolean {
        var existing = if (partFile.isFile) partFile.length() else 0L
        if (existing > info.apkSize) {
            partFile.delete()
            existing = 0L
        }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            useCaches = false
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("Accept-Encoding", "identity")
            setRequestProperty("User-Agent", "PocketBench/1.0")
            if (existing > 0L) setRequestProperty("Range", "bytes=$existing-")
        }
        try {
            val code = connection.responseCode
            if (code == 416) {
                partFile.delete()
                throw IOException("HTTP $code")
            }
            if (code !in 200..299) {
                throw IOException("HTTP $code")
            }
            val append = code == 206 && existing > 0L
            if (!append) {
                partFile.delete()
                existing = 0L
            }
            val contentLength = connection.contentLengthLong
            if (contentLength > 0L && existing + contentLength > MAX_APK_BYTES) {
                throw IOException("安装包超过大小限制")
            }
            var written = existing
            var lastPercent = -1
            FileOutputStream(partFile, append).use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (written > MAX_APK_BYTES) throw IOException("安装包超过大小限制")
                        val percent = ((written * 100L) / info.apkSize).toInt()
                        if (percent != lastPercent || written >= info.apkSize) {
                            lastPercent = percent
                            onProgress(written.coerceAtMost(info.apkSize), info.apkSize)
                        }
                    }
                }
            }
            return partFile.length() == info.apkSize
        } finally {
            connection.disconnect()
        }
    }

    fun verifyApk(context: Context, info: AppUpdateInfo, file: File): String? {
        val pm = context.packageManager
        val archive = pm.getPackageArchiveInfo(
            file.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES,
        ) ?: return "无法解析安装包"
        if (archive.packageName != context.packageName) return "安装包包名不一致"
        if (archive.longVersionCode != info.versionCode) return "安装包版本号不一致"
        val newHashes = signerHashes(archive.signingInfo)
        if (newHashes.isEmpty()) return "安装包没有签名"
        val installed = runCatching {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        }.getOrNull() ?: return "无法读取当前应用签名"
        val installedHashes = signerHashes(installed.signingInfo)
        if (installedHashes.isEmpty()) return "无法读取当前应用签名"
        if (newHashes != installedHashes) return "安装包签名与当前应用不一致，不能覆盖安装"
        return null
    }

    fun canRequestInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context): Boolean {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
        }
    }

    fun install(context: Context, file: File): AppInstallResult {
        if (!canRequestInstall(context)) {
            return AppInstallResult(false, "尚未允许 PocketBench 安装应用")
        }
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrElse {
            return AppInstallResult(false, "无法生成安装包地址：${it.message ?: "未知错误"}")
        }
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            AppInstallResult(true)
        }.getOrElse {
            AppInstallResult(false, "无法拉起系统安装器：${it.message ?: "未知错误"}")
        }
    }

    private fun signerHashes(signingInfo: android.content.pm.SigningInfo?): List<String> =
        signingInfo?.apkContentsSigners
            ?.map { sha256(it.toByteArray()) }
            ?.sorted()
            .orEmpty()

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun sha256(file: File): String = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrElse { "" }
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class Available(val info: AppUpdateInfo, val currentVersion: String) : AppUpdateState
    data class Latest(val info: AppUpdateInfo, val currentVersion: String) : AppUpdateState
    data class Downloading(val downloaded: Long, val total: Long) : AppUpdateState
    data object Verifying : AppUpdateState
    data class Error(val message: String, val needsInstallPermission: Boolean = false) : AppUpdateState
}

object AppUpdateSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    var state by mutableStateOf<AppUpdateState>(AppUpdateState.Idle)
        private set

    private var launchChecked = false

    fun checkOnLaunch(context: Context) {
        if (launchChecked) return
        launchChecked = true
        check(context)
    }

    fun check(context: Context) {
        if (state is AppUpdateState.Downloading || state is AppUpdateState.Verifying) return
        job?.cancel()
        state = AppUpdateState.Checking
        job = scope.launch {
            val result = AppUpdateRepository.fetch(context.applicationContext)
            val info = result.info
            if (info == null) {
                state = AppUpdateState.Error(result.error.ifBlank { "检查更新失败" })
                return@launch
            }
            val currentVersion = AppUpdateRepository.currentVersionName(context)
            state = if (info.versionCode > AppUpdateRepository.currentVersionCode(context)) {
                AppUpdateState.Available(info, currentVersion)
            } else {
                AppUpdateState.Latest(info, currentVersion)
            }
        }
    }

    fun downloadAndInstall(context: Context, info: AppUpdateInfo) {
        if (state is AppUpdateState.Downloading || state is AppUpdateState.Verifying) return
        if (info.versionCode < AppUpdateRepository.currentVersionCode(context)) {
            state = AppUpdateState.Error("云端清单版本低于当前版本，已阻止降级安装")
            return
        }
        job?.cancel()
        startDownload(context, info, forceRedownload = false)
    }

    fun redownload(context: Context) {
        if (state is AppUpdateState.Downloading || state is AppUpdateState.Verifying) return
        job?.cancel()
        state = AppUpdateState.Checking
        job = scope.launch {
            val result = AppUpdateRepository.fetch(context.applicationContext)
            val info = result.info
            if (info == null) {
                state = AppUpdateState.Error(result.error.ifBlank { "检查更新失败" })
                return@launch
            }
            if (info.versionCode < AppUpdateRepository.currentVersionCode(context)) {
                state = AppUpdateState.Error("云端清单版本低于当前版本，已阻止降级下载")
                return@launch
            }
            startDownload(context, info, forceRedownload = true)
        }
    }

    private fun startDownload(context: Context, info: AppUpdateInfo, forceRedownload: Boolean) {
        state = AppUpdateState.Downloading(0L, info.apkSize)
        job = scope.launch {
            val result = AppUpdateRepository.download(
                context.applicationContext,
                info,
                forceRedownload = forceRedownload,
            ) { downloaded, total ->
                state = AppUpdateState.Downloading(downloaded, total)
            }
            val file = result.file
            if (file == null) {
                state = AppUpdateState.Error(result.error.ifBlank { "下载安装包失败" })
                return@launch
            }
            state = AppUpdateState.Verifying
            val verifyError = AppUpdateRepository.verifyApk(context.applicationContext, info, file)
            if (verifyError != null) {
                state = AppUpdateState.Error(verifyError)
                return@launch
            }
            if (!AppUpdateRepository.canRequestInstall(context.applicationContext)) {
                state = AppUpdateState.Error("需要允许 PocketBench 安装未知应用", needsInstallPermission = true)
                return@launch
            }
            val install = AppUpdateRepository.install(context.applicationContext, file)
            state = if (install.started) {
                AppUpdateState.Idle
            } else {
                AppUpdateState.Error(install.error.ifBlank { "无法拉起系统安装器" })
            }
        }
    }

    fun dismiss() {
        if (state is AppUpdateState.Downloading || state is AppUpdateState.Verifying || state is AppUpdateState.Checking) return
        state = AppUpdateState.Idle
    }
}
