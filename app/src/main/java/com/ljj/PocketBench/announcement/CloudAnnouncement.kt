package com.ljj.PocketBench.announcement

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ljj.PocketBench.catalog.AnnouncementCatalogSpec
import com.ljj.PocketBench.catalog.CloudCatalogStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class CloudAnnouncement(
    val id: String,
    val title: String,
    val content: String,
)

/**
 * 应用进程级公告会话。
 *
 * 只在进程第一次进入时拉取一次：按 Home 退到后台再回来不会重新拉取；
 * 从最近任务划掉、进程被杀后重新打开，会重新拉取并按云端公告弹一次。
 */
object AnnouncementSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)
    private val generation = AtomicInteger(0)

    var loading by mutableStateOf(true)
        private set

    var announcement by mutableStateOf<CloudAnnouncement?>(null)
        private set

    var startupPending by mutableStateOf(false)
        private set

    var error by mutableStateOf("")
        private set

    fun resetForNewTask() {
        generation.incrementAndGet()
        started.set(false)
        loading = true
        announcement = null
        startupPending = false
        error = ""
    }

    fun start(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val currentGeneration = generation.get()
        scope.launch {
            val result = runCatching {
                CloudCatalogStore.sync(appContext, AnnouncementCatalogSpec, force = true)
            }.getOrNull()
            if (currentGeneration != generation.get()) return@launch
            val json = result?.payload?.parsed
            val versionCode = runCatching {
                appContext.packageManager.getPackageInfo(appContext.packageName, 0).longVersionCode
            }.getOrDefault(0L)

            val id = json?.optString("id")?.trim().orEmpty()
            val title = json?.optString("title")?.trim().orEmpty()
            val content = json?.optString("content")?.trim().orEmpty()
            val enabled = json?.optBoolean("enabled", true) ?: false
            val minVersion = json?.optLong("min_version_code", 0L) ?: 0L
            val maxVersion = json?.optLong("max_version_code", Long.MAX_VALUE) ?: Long.MAX_VALUE

            error = result?.error.orEmpty()
            announcement = if (id.isNotBlank() && title.isNotBlank() && content.isNotBlank()) {
                CloudAnnouncement(id = id, title = title, content = content)
            } else {
                null
            }
            startupPending = enabled && announcement != null &&
                versionCode in minVersion..maxVersion
            loading = false
        }
    }

    fun consumeStartup() {
        startupPending = false
    }
}
