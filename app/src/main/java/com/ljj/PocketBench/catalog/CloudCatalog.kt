package com.ljj.PocketBench.catalog

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * 云端目录的统一入口。
 *
 * 设计约束：
 * 1. 四路镜像并行，只接受通过结构校验且版本最高的数据；
 * 2. 云端版本低于内置/缓存版本时绝不覆盖；
 * 3. 每个进程每份目录只自动同步一次，手动刷新才再次请求；
 * 4. 页面切换只读内存快照，不再重复下载；离线时回退到带版本校验的磁盘缓存或内置资源。
 */
data class CloudCatalogSpec(
    val key: String,
    val assetName: String,
    val urls: List<String>,
    val connectTimeoutMs: Int = 5_000,
    val readTimeoutMs: Int = 7_000,
    val validate: (JSONObject) -> String?,
)

data class CatalogPayload(
    val raw: String,
    val parsed: JSONObject,
    val version: String,
    val updatedAt: String,
    val source: String,
)

data class CatalogSyncResult(
    val payload: CatalogPayload?,
    val error: String = "",
)

data class CloudCatalogUi(
    val payload: CatalogPayload?,
    val loading: Boolean,
    val error: String,
    val refresh: () -> Unit,
)

object CatalogVersion {
    fun compare(left: String, right: String): Int {
        val a = numericParts(left)
        val b = numericParts(right)
        if (a.isEmpty() || b.isEmpty()) return left.trim().compareTo(right.trim())
        for (index in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(index) { 0L }
            val y = b.getOrElse(index) { 0L }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun numericParts(value: String): List<Long> =
        Regex("[0-9]+").findAll(value).mapNotNull { it.value.toLongOrNull() }.toList()
}

object CloudCatalogStore {
    private const val CACHE_DIR = "cloud_catalog"
    private const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024
    private const val FETCH_GRACE_MS = 500L

    private val memory = mutableMapOf<String, CatalogPayload>()
    private val errors = mutableMapOf<String, String>()
    private val autoSynced = mutableSetOf<String>()
    private val locks = mutableMapOf<String, Mutex>()

    @Synchronized
    fun peek(key: String): CatalogPayload? = memory[key]

    @Synchronized
    fun lastError(key: String): String = errors[key].orEmpty()

    @Synchronized
    fun hasAutoSynced(key: String): Boolean = key in autoSynced

    // 仅用于兼容旧版本写下的 SharedPreferences 缓存，避免旧数据继续占空间。
    fun cleanupLegacy(context: Context) {
        runCatching { context.deleteSharedPreferences("root_catalog_cloud") }
        runCatching { context.deleteSharedPreferences("device_catalog_cloud") }
        runCatching { context.deleteSharedPreferences("pocketbench_remote_data") }
    }

    suspend fun prepare(context: Context, spec: CloudCatalogSpec): CatalogPayload? =
        lockFor(spec.key).withLock { prepareLocked(context, spec) }

    suspend fun sync(
        context: Context,
        spec: CloudCatalogSpec,
        force: Boolean,
    ): CatalogSyncResult = lockFor(spec.key).withLock {
        val baseline = prepareLocked(context, spec)
        if (!force && hasAutoSynced(spec.key)) {
            return@withLock CatalogSyncResult(baseline)
        }

        val best = fetchBest(spec)
        var payload = baseline
        var error = best.error

        if (best.payload != null) {
            val comparison = baseline?.let {
                CatalogVersion.compare(best.payload.version, it.version)
            } ?: 1
            if (comparison >= 0) {
                payload = best.payload
                runCatching { saveDisk(context, spec.key, best.payload.raw) }
            } else {
                error = "云端版本 ${best.payload.version} 低于当前 ${baseline?.version}，已保留当前数据"
            }
        } else if (baseline == null) {
            error = best.error.ifBlank { "云端目录不可用，且没有可用的内置数据" }
        } else if (error.isBlank()) {
            error = "云端目录不可用，已使用${baseline.source}"
        }

        payload?.let {
            synchronized(this@CloudCatalogStore) {
                memory[spec.key] = it
            }
        }
        synchronized(this@CloudCatalogStore) {
            errors[spec.key] = error
            autoSynced += spec.key
        }
        CatalogSyncResult(payload, error)
    }

    private fun lockFor(key: String): Mutex = synchronized(this) {
        locks.getOrPut(key) { Mutex() }
    }

    private suspend fun prepareLocked(context: Context, spec: CloudCatalogSpec): CatalogPayload? {
        synchronized(this) { memory[spec.key] }?.let { return it }

        val bundled = withContext(Dispatchers.IO) { loadBundled(context, spec) }
        val cached = withContext(Dispatchers.IO) { loadDisk(context, spec, bundled) }
        val selected = when {
            cached == null -> bundled
            bundled == null -> cached
            CatalogVersion.compare(cached.version, bundled.version) > 0 -> cached
            else -> bundled
        }
        selected?.let {
            synchronized(this) { memory[spec.key] = it }
        }
        return selected
    }

    private fun loadBundled(context: Context, spec: CloudCatalogSpec): CatalogPayload? =
        runCatching {
            val raw = context.assets.open(spec.assetName)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            parsePayload(raw, "内置资源") { spec.validate(it) }
        }.getOrNull()

    private fun loadDisk(
        context: Context,
        spec: CloudCatalogSpec,
        bundled: CatalogPayload?,
    ): CatalogPayload? {
        val file = cacheFile(context, spec.key)
        if (!file.isFile) return null
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
        if (raw == null) {
            runCatching { file.delete() }
            return null
        }
        val payload = parsePayload(raw, "本地缓存") { spec.validate(it) }
        if (payload == null) {
            runCatching { file.delete() }
            return null
        }
        if (bundled != null && CatalogVersion.compare(payload.version, bundled.version) < 0) {
            runCatching { file.delete() }
            return null
        }
        return payload
    }

    private fun saveDisk(context: Context, key: String, raw: String) {
        val directory = File(context.filesDir, CACHE_DIR)
        if (!directory.isDirectory && !directory.mkdirs()) return
        val target = File(directory, "$key.json")
        val temporary = File(directory, "$key.json.tmp")
        temporary.writeText(raw, Charsets.UTF_8)
        if (!temporary.renameTo(target)) {
            target.delete()
            if (!temporary.renameTo(target)) {
                temporary.delete()
            }
        }
    }

    private fun cacheFile(context: Context, key: String): File =
        File(File(context.filesDir, CACHE_DIR), "$key.json")

    private data class FetchBest(
        val payload: CatalogPayload?,
        val error: String,
    )

    private suspend fun fetchBest(spec: CloudCatalogSpec): FetchBest = coroutineScope {
        val channel = Channel<Pair<String, String?>>(Channel.UNLIMITED)
        val jobs = spec.urls.map { endpoint ->
            launch(Dispatchers.IO) {
                runCatching { channel.send(endpoint to download(endpoint, spec)) }
            }
        }
        var best: CatalogPayload? = null
        var received = 0
        var firstSuccessAt = -1L
        val failures = mutableListOf<String>()
        while (received < spec.urls.size) {
            val graceLeft = if (firstSuccessAt < 0) {
                Long.MAX_VALUE
            } else {
                (FETCH_GRACE_MS - (System.currentTimeMillis() - firstSuccessAt)).coerceAtLeast(0L)
            }
            val item = if (graceLeft == Long.MAX_VALUE) {
                channel.receive()
            } else {
                withTimeoutOrNull(graceLeft) { channel.receive() } ?: break
            }
            received += 1
            val (endpoint, raw) = item
            if (raw == null) {
                failures += "${sourceLabel(endpoint)}不可用"
                continue
            }
            val parsed = parsePayload(raw, sourceLabel(endpoint)) { spec.validate(it) }
            if (parsed == null) {
                failures += "${sourceLabel(endpoint)}数据校验失败"
                continue
            }
            if (firstSuccessAt < 0) firstSuccessAt = System.currentTimeMillis()
            val current = best
            if (current == null || CatalogVersion.compare(parsed.version, current.version) > 0) {
                best = parsed
            }
        }
        jobs.forEach { it.cancel() }
        channel.close()
        FetchBest(
            payload = best,
            error = if (best == null) {
                "云端四路均不可用：${failures.distinct().joinToString("、").ifBlank { "未知错误" }}"
            } else {
                ""
            },
        )
    }

    private fun parsePayload(
        raw: String,
        source: String,
        validate: (JSONObject) -> String?,
    ): CatalogPayload? {
        val parsed = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        if (validate(parsed) != null) return null
        val version = parsed.optString("config_version").trim()
        if (version.isBlank()) return null
        return CatalogPayload(
            raw = raw,
            parsed = parsed,
            version = version,
            updatedAt = parsed.optString("updated_at").trim(),
            source = source,
        )
    }

    private fun download(endpoint: String, spec: CloudCatalogSpec): String? = runCatching {
        val url = URL(withCacheBuster(endpoint))
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = spec.connectTimeoutMs
            readTimeout = spec.readTimeoutMs
            useCaches = false
            defaultUseCaches = false
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
            setRequestProperty("Pragma", "no-cache")
            setRequestProperty("User-Agent", "PocketBench/1.0")
        }
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            val bytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_RESPONSE_BYTES) throw IOException("目录响应过大")
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
            String(bytes, Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun withCacheBuster(endpoint: String): String =
        endpoint + (if (endpoint.contains('?')) "&" else "?") + "ts=" + System.currentTimeMillis()

    private fun sourceLabel(endpoint: String): String = when {
        endpoint.contains("ghproxy.net") -> "ghproxy.net"
        endpoint.contains("gh-proxy.com") -> "gh-proxy.com"
        endpoint.contains("raw.githubusercontent.com") -> "GitHub Raw"
        else -> "云端"
    }
}

@Composable
fun rememberCloudCatalog(spec: CloudCatalogSpec): CloudCatalogUi {
    val context = LocalContext.current
    var payload by remember(spec.key) { mutableStateOf(CloudCatalogStore.peek(spec.key)) }
    var loading by remember(spec.key) { mutableStateOf(payload == null) }
    var error by remember(spec.key) { mutableStateOf(CloudCatalogStore.lastError(spec.key)) }
    var refreshTick by remember(spec.key) { mutableIntStateOf(0) }

    LaunchedEffect(spec.key, refreshTick) {
        if (payload == null) {
            payload = CloudCatalogStore.prepare(context, spec)
            loading = payload == null
        }
        val force = refreshTick > 0
        if (!force && CloudCatalogStore.hasAutoSynced(spec.key)) {
            payload = CloudCatalogStore.peek(spec.key) ?: payload
            error = CloudCatalogStore.lastError(spec.key)
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = ""
        val result = CloudCatalogStore.sync(context, spec, force = force)
        payload = result.payload ?: payload
        error = result.error
        loading = false
    }

    return CloudCatalogUi(
        payload = payload,
        loading = loading,
        error = error,
        refresh = { refreshTick += 1 },
    )
}

private fun catalogUrls(fileName: String): List<String> = listOf(
    "https://ghproxy.net/https://raw.githubusercontent.com/liangfangfa0-afk/PocketBench/main/data/$fileName",
    "https://gh-proxy.com/https://raw.githubusercontent.com/liangfangfa0-afk/PocketBench/main/data/$fileName",
    "https://ghfast.top/https://raw.githubusercontent.com/liangfangfa0-afk/PocketBench/main/data/$fileName",
    "https://raw.githubusercontent.com/liangfangfa0-afk/PocketBench/main/data/$fileName",
)

val RootCatalogSpec = CloudCatalogSpec(
    key = "root",
    assetName = "root_catalog.json",
    urls = catalogUrls("root_catalog.json"),
    validate = ::validateRootCatalog,
)

val DeviceCatalogSpec = CloudCatalogSpec(
    key = "device",
    assetName = "device_catalog.json",
    urls = catalogUrls("device_catalog.json"),
    validate = ::validateDeviceCatalog,
)

val AdaptationCatalogSpec = CloudCatalogSpec(
    key = "adaptation",
    assetName = "device_adaptation.json",
    urls = catalogUrls("device_adaptation.json"),
    connectTimeoutMs = 6_000,
    readTimeoutMs = 10_000,
    validate = ::validateAdaptationCatalog,
)

val AnnouncementCatalogSpec = CloudCatalogSpec(
    key = "announcement",
    assetName = "announcements.json",
    urls = catalogUrls("announcements.json"),
    connectTimeoutMs = 4_000,
    readTimeoutMs = 5_000,
    validate = ::validateAnnouncementCatalog,
)

val ContributorsCatalogSpec = CloudCatalogSpec(
    key = "contributors",
    assetName = "contributors.json",
    urls = catalogUrls("contributors.json"),
    connectTimeoutMs = 4_000,
    readTimeoutMs = 6_000,
    validate = ::validateContributorsCatalog,
)

val AppUpdateCatalogSpec = CloudCatalogSpec(
    key = "app_update",
    assetName = "app_update.json",
    urls = catalogUrls("app_update.json"),
    connectTimeoutMs = 4_000,
    readTimeoutMs = 6_000,
    validate = ::validateAppUpdateCatalog,
)

private fun validateAppUpdateCatalog(parsed: JSONObject): String? {
    if (parsed.optInt("schema_version") != 1) return "不支持的更新清单版本"
    if (parsed.optString("config_version").isBlank()) return "更新清单缺少版本标识"
    if (parsed.optLong("version_code", 0L) <= 0L) return "更新清单缺少 version_code"
    if (parsed.optString("version_name").isBlank()) return "更新清单缺少 version_name"
    if (parsed.optString("changelog").isBlank()) return "更新清单缺少更新说明"
    val urls = parsed.optJSONArray("apk_urls") ?: return "更新清单缺少安装包地址"
    if (urls.length() == 0) return "更新清单没有可用的安装包地址"
    for (index in 0 until urls.length()) {
        val url = urls.optString(index).trim()
        if (!url.startsWith("https://")) return "安装包地址必须使用 HTTPS"
    }
    if (parsed.optLong("apk_size", 0L) <= 0L) return "更新清单缺少安装包大小"
    val sha = parsed.optString("apk_sha256").trim()
    if (!Regex("[0-9a-fA-F]{64}").matches(sha)) return "更新清单的 SHA-256 无效"
    return null
}

private fun validateAnnouncementCatalog(parsed: JSONObject): String? {
    if (parsed.optInt("schema_version") != 1) return "不支持的公告目录版本"
    if (parsed.optString("config_version").isBlank()) return "公告目录缺少版本号"
    if (parsed.optString("title").isBlank()) return "公告标题为空"
    if (parsed.optString("content").isBlank()) return "公告内容为空"
    return null
}

private fun validateContributorsCatalog(parsed: JSONObject): String? {
    if (parsed.optInt("schema_version") != 1) return "不支持的贡献人员目录版本"
    if (parsed.optString("config_version").isBlank()) return "贡献人员目录缺少版本号"
    if (parsed.optString("title").isBlank()) return "贡献人员目录缺少标题"
    val contributors = parsed.optJSONArray("contributors") ?: return "贡献人员数据格式错误"
    if (contributors.length() == 0) return "贡献人员数据为空"
    val ids = mutableSetOf<String>()
    for (index in 0 until contributors.length()) {
        val contributor = contributors.optJSONObject(index) ?: return "第 ${index + 1} 位贡献人员格式错误"
        val id = contributor.optString("id").trim()
        val name = contributor.optString("name").trim()
        val role = contributor.optString("role").trim()
        if (id.isBlank() || name.isBlank() || role.isBlank()) return "贡献人员的 ID、名称或职责为空"
        if (!ids.add(id)) return "贡献人员 ID 重复"
    }
    val notes = parsed.optJSONArray("notes")
    if (notes != null) {
        for (index in 0 until notes.length()) {
            if (notes.optString(index).trim().isBlank()) return "第 ${index + 1} 条说明为空"
        }
    }
    return null
}

private fun validateRootCatalog(parsed: JSONObject): String? {
    if (parsed.optInt("schema_version") != 1) return "不支持的资源目录版本"
    if (parsed.optString("config_version").isBlank()) return "资源目录缺少版本号"
    val categories = parsed.optJSONArray("categories") ?: return "分类数据格式错误"
    val resources = parsed.optJSONArray("resources") ?: return "资源数据格式错误"
    if (categories.length() == 0) return "分类数据为空"
    val categoryIds = mutableSetOf<String>()
    for (index in 0 until categories.length()) {
        val category = categories.optJSONObject(index) ?: return "第 ${index + 1} 个分类格式错误"
        val id = category.optString("id").trim()
        val name = category.optString("name").trim()
        if (id.isBlank() || name.isBlank() || !categoryIds.add(id)) return "分类 ID 或标题无效"
    }
    val resourceIds = mutableSetOf<String>()
    for (index in 0 until resources.length()) {
        val resource = resources.optJSONObject(index) ?: return "第 ${index + 1} 个资源格式错误"
        val id = resource.optString("id").trim()
        if (id.isBlank() || !resourceIds.add(id)) return "资源 ID 无效或重复"
        val categoryId = resource.optString("category_id")
        if (categoryId.isNotBlank() && categoryId !in categoryIds) return "资源引用了不存在的分类"
    }
    return null
}

private fun validateDeviceCatalog(parsed: JSONObject): String? {
    if (parsed.optInt("schema_version") != 1) return "不支持的机型目录版本"
    if (parsed.optString("config_version").isBlank()) return "机型目录缺少版本号"
    val vendors = parsed.optJSONArray("vendors") ?: return "厂商目录格式错误"
    val products = parsed.optJSONArray("products") ?: return "机型目录格式错误"
    if (vendors.length() == 0) return "厂商目录为空"
    if (products.length() == 0) return "机型目录为空"

    val vendorIds = mutableSetOf<String>()
    for (index in 0 until vendors.length()) {
        val vendor = vendors.optJSONObject(index) ?: return "第 ${index + 1} 个厂商格式错误"
        val id = vendor.optString("id").trim()
        val name = vendor.optString("name").trim()
        if (id.isBlank() || name.isBlank() || !vendorIds.add(id)) return "厂商 ID 或名称无效"
    }

    val productIds = mutableSetOf<String>()
    for (index in 0 until products.length()) {
        val product = products.optJSONObject(index) ?: return "第 ${index + 1} 个机型格式错误"
        val id = product.optString("id").trim()
        val name = product.optString("name").trim()
        val model = product.optString("model").trim()
        val series = product.optString("series").trim()
        val vendor = product.optString("vendor").trim()
        if (id.isBlank() || !productIds.add(id)) return "机型 ID 无效或重复"
        if (vendor !in vendorIds) return "机型引用了不存在的厂商"
        if (name.isBlank() || model.isBlank() || series.isBlank()) return "机型缺少名称、型号或系列"
    }
    return null
}

private fun validateAdaptationCatalog(parsed: JSONObject): String? {
    if (parsed.optInt("schema_version") != 1) return "不支持的适配目录版本"
    if (parsed.optString("config_version").isBlank()) return "适配目录缺少版本号"
    val colorOs = parsed.optJSONArray("coloros") ?: return "缺少 ColorOS 适配数据"
    val harmony = parsed.optJSONObject("harmony") ?: return "缺少 HarmonyOS 适配数据"
    val originOs = parsed.optJSONObject("originos") ?: return "缺少 OriginOS 适配数据"
    val xiaomi = parsed.optJSONObject("xiaomi") ?: return "缺少 Xiaomi 适配数据"
    val honor = parsed.optJSONObject("honor") ?: return "缺少荣耀适配数据"
    val apple = parsed.optJSONObject("apple") ?: return "缺少 Apple 适配数据"
    if (colorOs.length() == 0) return "ColorOS 适配数据为空"
    if (harmony.optString("region").isBlank()) return "HarmonyOS 缺少适用地区"
    val harmonyVersions = harmony.optJSONArray("versions")
    if (harmonyVersions == null || harmonyVersions.length() == 0) return "缺少 HarmonyOS 支持机型"
    for ((name, section) in listOf(
        "OriginOS" to originOs,
        "Xiaomi" to xiaomi,
        "荣耀" to honor,
        "Apple" to apple,
    )) {
        if (section.optString("version").isBlank()) return "$name 缺少版本信息"
        if (section.optString("region").isBlank()) return "$name 缺少适用地区"
    }
    return null
}
