package com.ljj.PocketBench.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

object AiChatClient {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
    const val MAX_INPUT_CHARS = 120_000

    private class ResponseTooLargeException : Exception()

    private const val SCRIPT_SYSTEM_PROMPT =
        "你是 PocketBench 内置的脚本安全检测助手。请检查用户提供的脚本或代码对 Android 设备" +
            "（尤其是已 ROOT 或已解锁 Bootloader 的设备）的潜在风险。\n" +
            "请用中文按要求输出：\n" +
            "1. 风险等级：安全 / 低风险 / 中风险 / 高风险 / 极高风险\n" +
            "2. 脚本用途概述\n" +
            "3. 关键风险点（引用相关命令或代码片段，说明可能造成的后果）\n" +
            "4. 安全建议\n" +
            "评级必须保守，按最高潜在后果定级：\n" +
            "- 极高风险：任何删除、格式化、清空或覆盖 /data、/system、/vendor、/boot、/metadata、/persist 等系统或用户数据分区的意图；例如 rm -rf /、rm -rf /data、rm -rf /data*、dd 写块设备、mkfs、fastboot erase/flash、pm clear。即使命令语法不完整或可能执行失败，只要意图命中就必须判为极高风险。\n" +
            "- 高风险：需要 root 且可能破坏系统、绕过安全机制、窃取凭据或造成不可逆损失，但未直接指向上述关键分区。\n" +
            "- 中风险：需要 root 或会修改系统设置/文件，但影响可恢复。\n" +
            "- 低风险：只读查询、无写入删除、无敏感数据外传。\n" +
            "- 安全：纯文本或无操作意图。\n" +
            "只根据用户提供的文本分析，不要执行脚本，不要编造未出现的内容。" +
            "如果用户发送的是普通问题而不是脚本，就直接回答该问题。"

    private val CRITICAL_SCRIPT_PATTERNS = listOf(
        Regex("""(?i)\b(?:rm|rmdir)[^\n;|&]*(?:/data(?:\b|/|\*)|\s/\*?(?:\s|$)|/(?:system|vendor|boot|metadata|persist|product|odm|recovery|misc|efs)(?:\b|/|\*))"""),
        Regex("""(?i)\bmkfs(?:\.[a-z0-9]+)?\s+[^\n;|&]*(?:/data\b|/system\b|/vendor\b|/boot\b|/dev/block)"""),
        Regex("""(?i)\bdd\s+[^\n;|&]*\bof=/dev/(?:block/|sda|sdb|mmcblk|nvme)"""),
        Regex("""(?i)\b(?:fastboot\s+(?:erase|flash|format|oem)|pm\s+clear)\b"""),
    )

    private fun localRiskHint(input: String): String {
        if (CRITICAL_SCRIPT_PATTERNS.none { it.containsMatchIn(input) }) return ""
        return "\n\n本地安全规则预检：输入命中极高风险破坏性操作规则（涉及删除、格式化或覆盖系统/用户数据分区）。" +
            "最终“风险等级”必须填写“极高风险”，不得降级；即使命令语法有误或可能执行失败，也要说明其危险意图和可能后果。"
    }

    private const val CHAT_SYSTEM_PROMPT =
        "你是 PocketBench 内置的中文 AI 助手。回答要准确、简洁、可执行；不确定时明确说明。"

    fun complete(
        provider: AiProvider,
        apiKey: String,
        input: String,
        scriptCheck: Boolean,
    ): Result<String> {
        val key = apiKey.trim()
        if (key.isBlank()) return Result.failure(IllegalStateException("请先配置 API 密钥"))
        val text = input.trim()
        if (text.isBlank()) return Result.failure(IllegalStateException("请输入内容"))
        if (text.length > MAX_INPUT_CHARS) {
            return Result.failure(IllegalStateException("输入内容过长（最多 $MAX_INPUT_CHARS 字符）"))
        }

        var connection: HttpURLConnection? = null
        return try {
            val url = URL(provider.endpoint)
            if (!url.protocol.equals("https", ignoreCase = true)) {
                return Result.failure(IllegalStateException("接口地址不安全"))
            }
            val payload = JSONObject().apply {
                put("model", provider.defaultModel)
                put("stream", false)
                put("temperature", if (scriptCheck) 0.2 else 0.7)
                put(
                    "messages",
                    JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put(
                                "content",
                                if (scriptCheck) SCRIPT_SYSTEM_PROMPT + localRiskHint(text) else CHAT_SYSTEM_PROMPT,
                            )
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", text)
                        })
                    },
                )
            }

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $key")
            }
            connection.outputStream.use { output ->
                output.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val raw = readLimited(if (code in 200..299) connection.inputStream else connection.errorStream)
            if (code !in 200..299) {
                val message = when (code) {
                    401, 403 -> "API 密钥无效或无权限"
                    429 -> "请求过于频繁或额度不足"
                    in 500..599 -> "服务暂时不可用"
                    else -> "请求失败"
                }
                return Result.failure(IllegalStateException("$message（HTTP $code）"))
            }

            val content = runCatching {
                JSONObject(raw)
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                    .trim()
            }.getOrDefault("")
            if (content.isBlank()) {
                Result.failure(IllegalStateException("服务返回了空内容"))
            } else {
                Result.success(content)
            }
        } catch (_: ResponseTooLargeException) {
            Result.failure(IllegalStateException("服务返回内容过长，已中止"))
        } catch (_: SocketTimeoutException) {
            Result.failure(IllegalStateException("请求超时，请检查网络后重试"))
        } catch (_: UnknownHostException) {
            Result.failure(IllegalStateException("无法连接服务，请检查网络"))
        } catch (_: Exception) {
            Result.failure(IllegalStateException("请求失败，请检查网络或服务配置"))
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun readLimited(stream: InputStream?): String {
        if (stream == null) return ""
        stream.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_RESPONSE_BYTES) throw ResponseTooLargeException()
                output.write(buffer, 0, read)
            }
            return output.toString(Charsets.UTF_8.name())
        }
    }
}
